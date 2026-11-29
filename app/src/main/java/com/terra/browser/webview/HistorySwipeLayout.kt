package com.terra.browser.webview

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.PathInterpolator
import android.webkit.WebView
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class HistoryPage(val tabId: String, val index: Int, val url: String)

internal data class HistoryFrame(
    val bitmap: Bitmap,
    val topOffsetOverWidth: Float,
    val topColor: Int,
    val bottomColor: Int,
    val scrollX: Int,
    val scrollY: Int,
    val viewportWidth: Int,
    val viewportHeight: Int,
    val capturedAtMs: Long = SystemClock.uptimeMillis(),
)

internal data class HistorySwipe(
    val from: HistoryPage,
    val to: HistoryPage,
    val title: String,
    val sourceFrame: HistoryFrame?,
    val targetFrame: HistoryFrame?,
) {
    val step: Int get() = to.index - from.index
}

internal fun shouldFinishHistorySwipe(progress: Float, widthsPerSecond: Float, stationaryMs: Long): Boolean {
    if (progress < 0.025f || stationaryMs >= 400L) return false
    val speed = if (stationaryMs <= 100L) widthsPerSecond.coerceIn(-4f, 4f) else 0f
    return progress + speed * 0.18f >= 0.5f
}

internal class HistorySwipeLayout(context: Context, private val pool: TerraWebViewPool) : FrameLayout(context) {
    private enum class Phase { Idle, Touch, System, Settling, WaitingForPage }

    private val density = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val edgeWidth = 36f * density
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowWidth = 12f * density
    private val shadow = Paint().apply {
        shader = LinearGradient(-shadowWidth, 0f, 0f, 0f, Color.TRANSPARENT, 0x35000000, Shader.TileMode.CLAMP)
    }
    private val destinationRect = RectF()
    private val frontClip = Path()
    private val windowLocation = IntArray(2)
    private val easing = PathInterpolator(0.2f, 0.8f, 0.25f, 1f)
    private val uncover = Runnable { resetTransition() }

    private var pageView: TerraWebView? = null
    private var tabId: String? = null
    private var back = false
    private var forward = false
    private var paper = Color.WHITE
    private var phase = Phase.Idle
    private var swipe: HistorySwipe? = null
    private var progress = 0f
    private var sign = 1
    private var animation: ValueAnimator? = null
    private var navigationStarted = false
    private var destinationReady = false
    private var contentOffset = 0f
    private var candidate = 0
    private var downX = 0f
    private var downY = 0f
    private var tracker: VelocityTracker? = null
    private var lastX = 0f
    private var lastMoveMs = 0L
    private var systemSpeed = 0f
    val inTransition: Boolean get() = phase != Phase.Idle
    var transitionGeneration: Long = 0
        private set

    fun bind(id: String, view: TerraWebView, enabled: Boolean, canBack: Boolean, canForward: Boolean, background: Int) {
        if (pageView !== view || !enabled) {
            clearTracking()
            resetTransition()
        }
        pageView = view
        view.translationY = contentOffset
        tabId = id
        paper = background
        val nextBack = enabled && canBack
        val nextForward = enabled && canForward
        if (back != nextBack || forward != nextForward) {
            back = nextBack
            forward = nextForward
            updateExclusions()
        }
    }

    fun setContentOffset(offset: Float) {
        contentOffset = offset
        pageView?.let { if (it.translationY != offset) it.translationY = offset }
    }

    private fun stepFor(edge: Int): Int = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) edge else -edge
    private fun available(edge: Int): Boolean = if (stepFor(edge) < 0) back else forward

    private fun updateExclusions() {
        if (Build.VERSION.SDK_INT < 29 || width == 0 || height == 0) return
        val half = minOf(height / 2, (100f * density).roundToInt())
        val top = height / 2 - half
        val bottom = height / 2 + half
        val edge = minOf(width / 2, edgeWidth.roundToInt())
        systemGestureExclusionRects = buildList {
            if (available(1)) add(Rect(0, top, edge, bottom))
            if (available(-1)) add(Rect(width - edge, top, width, bottom))
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resetTransition()
        updateExclusions()
    }

    private fun start(edge: Int, next: Phase): Boolean {
        if (!available(edge) || width <= 0 || navigationStarted) return false
        if (inTransition && sign == edge && phase != Phase.Settling) {
            phase = next
            return true
        }
        resetTransition()
        swipe = pool.prepareHistorySwipe(tabId ?: return false, stepFor(edge)) ?: return false
        transitionGeneration++
        sign = edge
        phase = next
        return true
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                clearTracking()
                if (inTransition) return true
                downX = event.x
                downY = event.y
                lastX = downX
                lastMoveMs = event.eventTime
                candidate = when {
                    downX <= edgeWidth && available(1) -> 1
                    downX >= width - edgeWidth && available(-1) -> -1
                    else -> 0
                }
                if (candidate != 0) tracker = VelocityTracker.obtain().also { it.addMovement(event) }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val claimed = phase == Phase.Touch
                clearTracking()
                if (claimed) {
                    settle(false)
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> if (phase == Phase.Touch || candidate != 0) {
                tracker?.addMovement(event)
                val dx = event.x - downX
                val dy = event.y - downY
                if (phase != Phase.Touch && (abs(dx) > slop || abs(dy) > slop)) {
                    if (dx * candidate > slop && abs(dx) > abs(dy) * 1.25f && start(candidate, Phase.Touch)) {
                        MotionEvent.obtain(event).also { cancel ->
                            cancel.action = MotionEvent.ACTION_CANCEL
                            super.dispatchTouchEvent(cancel)
                            cancel.recycle()
                        }
                        parent?.requestDisallowInterceptTouchEvent(true)
                    } else clearTracking()
                }
                if (phase == Phase.Touch) {
                    recordTouchPosition(event)
                    moveTo(dx * sign / width)
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                if (phase == Phase.Touch) {
                    tracker?.addMovement(event)
                    tracker?.computeCurrentVelocity(1000)
                    val speed = (tracker?.xVelocity ?: 0f) * sign / width
                    val lifted = event.actionMasked == MotionEvent.ACTION_UP
                    if (lifted) {
                        recordTouchPosition(event)
                        moveTo((event.x - downX) * sign / width)
                    }
                    settle(lifted && shouldFinishHistorySwipe(progress, speed, event.eventTime - lastMoveMs))
                    clearTracking()
                    return true
                }
                clearTracking()
            }
        }
        if (inTransition) return true
        return super.dispatchTouchEvent(event)
    }

    private fun recordTouchPosition(event: MotionEvent) {
        if (abs(event.x - lastX) < density) return
        lastX = event.x
        lastMoveMs = event.eventTime
    }

    fun beginSystem(fromLeft: Boolean): Boolean {
        val edge = if (fromLeft) 1 else -1
        clearTracking()
        if (!start(edge, Phase.System)) return false
        systemSpeed = 0f
        lastMoveMs = 0L
        lastX = 0f
        return true
    }

    fun moveSystem(windowX: Float, platformProgress: Float) {
        if (phase != Phase.System) return
        getLocationInWindow(windowLocation)
        val x = windowX - windowLocation[0]
        val next = if (windowX.isFinite() && windowX > 0f) {
            (if (sign > 0) x else width - x) / width
        } else platformProgress
        val now = SystemClock.uptimeMillis()
        val travel = next * width
        if (lastMoveMs == 0L || abs(travel - lastX) >= density) {
            if (lastMoveMs > 0L && now > lastMoveMs) {
                systemSpeed = (travel - lastX) * 1000f / (width * (now - lastMoveMs))
            }
            lastMoveMs = now
            lastX = travel
        }
        moveTo(next)
    }

    fun endSystem(completed: Boolean) {
        if (phase != Phase.System) return
        settle(completed && shouldFinishHistorySwipe(progress, systemSpeed, SystemClock.uptimeMillis() - lastMoveMs))
    }

    private fun moveTo(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    private fun settle(requested: Boolean) {
        val target = swipe ?: return
        phase = Phase.Settling
        // Once the outgoing frame is available, Chromium can load the destination during the slide.
        val commit = requested && (target.sourceFrame == null || beginNavigation(target))
        val end = if (commit) 1f else 0f
        animation = ValueAnimator.ofFloat(progress, end).apply {
            duration = (100 + 175 * abs(end - progress)).toLong()
            interpolator = easing
            addUpdateListener { moveTo(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(anim: Animator) {
                    if (swipe !== target || phase != Phase.Settling) return
                    if (commit && (navigationStarted || beginNavigation(target)) && !destinationReady) {
                        phase = Phase.WaitingForPage
                        postDelayed(uncover, 1800L)
                        invalidate()
                        return
                    }
                    resetTransition()
                }
            })
            start()
        }
    }

    private fun beginNavigation(target: HistorySwipe): Boolean {
        navigationStarted = true
        if (!pool.commitHistorySwipe(target)) navigationStarted = false
        return navigationStarted
    }

    fun onDocumentStarted(view: WebView?) {
        if (view === pageView && !navigationStarted) {
            clearTracking()
            resetTransition()
        }
    }

    fun onDocumentVisible(view: WebView?) {
        val target = swipe ?: return
        if (!navigationStarted || view == null || view !== pageView) return
        if (view.copyBackForwardList().currentIndex != target.to.index) return
        view.postVisualStateCallback(0L, object : WebView.VisualStateCallback() {
            override fun onComplete(requestId: Long) {
                if (swipe === target) {
                    destinationReady = true
                    if (phase == Phase.WaitingForPage) resetTransition()
                }
            }
        })
    }

    private fun clearTracking() {
        candidate = 0
        tracker?.recycle()
        tracker = null
    }

    private fun resetTransition() {
        if (phase == Phase.Idle && animation == null) return
        removeCallbacks(uncover)
        animation?.removeAllListeners()
        animation?.cancel()
        animation = null
        swipe = null
        phase = Phase.Idle
        navigationStarted = false
        destinationReady = false
        progress = 0f
        invalidate()
    }

    override fun onDetachedFromWindow() {
        clearTracking()
        resetTransition()
        super.onDetachedFromWindow()
    }

    override fun dispatchDraw(canvas: Canvas) {
        val target = swipe ?: return super.dispatchDraw(canvas)
        val saved = canvas.save()
        canvas.clipRect(0, 0, width, height)
        if (phase == Phase.WaitingForPage) {
            super.dispatchDraw(canvas)
            drawPage(canvas, target.targetFrame, target.title)
        } else {
            val goingBack = target.step < 0
            val frontX = if (goingBack) sign * progress * width else -sign * (1f - progress) * width
            val rearX = if (goingBack) -sign * (1f - progress) * width * 0.3f else sign * progress * width * 0.3f
            if (navigationStarted) super.dispatchDraw(canvas)
            canvas.save()
            canvas.translate(rearX, 0f)
            if (goingBack) drawPage(canvas, target.targetFrame, target.title) else drawSource(canvas, target)
            canvas.restore()
            val shade = 0.10f * if (goingBack) 1f - progress else progress
            canvas.drawColor(Color.argb((shade * 255).roundToInt(), 0, 0, 0))
            canvas.save()
            canvas.translate(frontX, 0f)
            canvas.save()
            if (frontX < 0f) {
                canvas.translate(width.toFloat(), 0f)
                canvas.scale(-1f, 1f)
            }
            canvas.drawRect(-shadowWidth, 0f, 0f, height.toFloat(), shadow)
            canvas.restore()
            canvas.clipRect(0, 0, width, height)
            val corner = minOf(56f * density, width * 0.145f) * (abs(frontX) / (width * 0.08f)).coerceIn(0f, 1f)
            frontClip.rewind()
            frontClip.addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), corner, corner, Path.Direction.CW)
            canvas.clipPath(frontClip)
            if (goingBack) drawSource(canvas, target) else drawPage(canvas, target.targetFrame, target.title)
            canvas.restore()
        }
        canvas.restoreToCount(saved)
    }

    private fun drawSource(canvas: Canvas, target: HistorySwipe) {
        if (navigationStarted && target.sourceFrame != null) {
            drawPage(canvas, target.sourceFrame, "")
        } else {
            canvas.drawColor(target.sourceFrame?.topColor ?: paper)
            super.dispatchDraw(canvas)
        }
    }

    private fun drawPage(canvas: Canvas, frame: HistoryFrame?, title: String) {
        if (frame == null) {
            canvas.drawColor(paper)
            fill.color = if (Color.luminance(paper) > 0.5f) Color.DKGRAY else Color.LTGRAY
            fill.textAlign = Paint.Align.CENTER
            fill.textSize = 16f * density
            val count = fill.breakText(title, true, width * 0.82f, null)
            canvas.drawText(title, 0, count, width * 0.5f, height * 0.5f, fill)
            return
        }
        val top = frame.topOffsetOverWidth * width
        val scaledHeight = frame.bitmap.height * (width.toFloat() / frame.bitmap.width)
        canvas.drawColor(frame.bottomColor)
        fill.color = frame.topColor
        canvas.drawRect(0f, 0f, width.toFloat(), top, fill)
        destinationRect.set(0f, top, width.toFloat(), top + scaledHeight)
        canvas.drawBitmap(frame.bitmap, null, destinationRect, bitmapPaint)
    }
}
