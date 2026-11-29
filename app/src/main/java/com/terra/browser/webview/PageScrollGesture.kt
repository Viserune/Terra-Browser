package com.terra.browser.webview

import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import kotlin.math.abs

interface PageScrollObserver {
    fun dragBy(deltaPx: Float)
    fun release(velocityPxPerSecond: Float?, atTop: Boolean)
    fun discreteScroll(dy: Int, scrollY: Int)
}

/** Observes a single-finger pan without consuming or synthesizing WebView input. */
internal class PageScrollGesture(private val view: TerraWebView) {
    var observer: PageScrollObserver? = null
        set(value) {
            if (field !== value) cancel()
            field = value
        }
    private val slop = ViewConfiguration.get(view.context).scaledTouchSlop.toFloat()
    private var velocity: VelocityTracker? = null
    private var startX = 0f
    private var startY = 0f
    private var lastY = 0f
    private var rawY = 0f
    private var startScroll = 0
    private var startInset = 0f
    private var lastMotionTime = 0L
    private var vertical = false
    private var dragging = false

    fun beforeTouch(event: MotionEvent) {
        if (observer == null) return
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cancel()
                if (!view.canScrollVertically(1) && !view.canScrollVertically(-1)) return
                startX = event.rawX
                startY = event.rawY
                rawY = startY
                lastY = startY
                startScroll = view.scrollY
                startInset = view.currentTopSafeOffsetPx
                lastMotionTime = event.eventTime
                velocity = VelocityTracker.obtain()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> { cancel(); return }
        }
        val tracker = velocity ?: return
        if (rawY != event.rawY) lastMotionTime = event.eventTime
        rawY = event.rawY
        if (!vertical) {
            val dx = abs(event.rawX - startX)
            val dy = abs(rawY - startY)
            if (dx > slop && dx > dy * 1.3f) { cancel(); return }
            if (dy > slop && dy > dx) {
                vertical = true
                lastY = startY + if (rawY > startY) slop else -slop
            }
        }
        // The content inset can translate the WebView under a stationary finger.
        val screenEvent = MotionEvent.obtain(event)
        screenEvent.offsetLocation(event.rawX - event.x, event.rawY - event.y)
        tracker.addMovement(screenEvent)
        screenEvent.recycle()
    }

    fun contentMoved() {
        if (!vertical || velocity == null) return
        if (!dragging && view.scrollY == startScroll && abs(view.currentTopSafeOffsetPx - startInset) < 1f) return
        if (view.scrollY != startScroll && !view.isVerticalScrollBarEnabled) view.isVerticalScrollBarEnabled = true
        val dy = lastY - rawY
        if (dy != 0f) {
            dragging = true
            lastY = rawY
            observer?.dragBy(dy)
        }
    }

    fun afterTouch(event: MotionEvent) {
        val tracker = velocity ?: return
        contentMoved()
        if (event.actionMasked != MotionEvent.ACTION_UP) return
        if (dragging) {
            tracker.computeCurrentVelocity(1000)
            val speed = if (event.eventTime - lastMotionTime > 80L) 0f else -tracker.yVelocity
            val atTop = !view.canScrollVertically(-1) && rawY > startY &&
                view.currentTopSafeOffsetPx >= view.topSafeInsetPx - 1f
            observer?.release(speed, atTop)
        }
        clear()
    }

    private fun cancel() {
        if (dragging) observer?.release(null, false)
        clear()
    }

    private fun clear() {
        velocity?.recycle()
        velocity = null
        dragging = false
        vertical = false
    }
}
