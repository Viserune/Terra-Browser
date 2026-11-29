package com.terra.browser.ui

import androidx.compose.animation.core.animate
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import com.terra.browser.model.BrowserScrollCollapseTracker
import com.terra.browser.webview.PageScrollObserver
import io.liquidkit.LiquidKitSpring
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val ToolbarTravelDp = 120f

internal fun toolbarSettlesMinimized(progress: Float, velocityDpPerSecond: Float): Boolean =
    progress + (velocityDpPerSecond / ToolbarTravelDp).coerceIn(-6f, 6f) * 0.23f >= 0.28f

internal class ToolbarScrollMotion(
    initiallyMinimized: Boolean,
    private val density: Float,
    private val scope: CoroutineScope,
    private val onSettle: (Boolean) -> Unit,
) : PageScrollObserver, State<Float> {
    private val progress = mutableFloatStateOf(if (initiallyMinimized) 1f else 0f)
    override val value get() = progress.floatValue
    private val wheel = BrowserScrollCollapseTracker()
    private var minimized = initiallyMinimized
    private var dragging = false
    private var reverseSlop = 0f
    private var landing: Job? = null

    override fun dragBy(deltaPx: Float) {
        if (!dragging) {
            landing?.cancel()
            dragging = true
            reverseSlop = if (value >= 0.99f && deltaPx < 0f) 8f else 0f
            wheel.reset()
        }
        val delta = deltaPx / density
        val slop = if (delta < 0f) minOf(-delta, reverseSlop) else 0f
        reverseSlop = if (delta > 0f) 0f else reverseSlop - slop
        progress.floatValue = (value + (delta + slop) / ToolbarTravelDp).coerceIn(0f, 1f)
    }

    override fun release(velocityPxPerSecond: Float?, atTop: Boolean) {
        if (!dragging) return
        dragging = false
        val speed = (velocityPxPerSecond ?: 0f) / density
        val target = when {
            velocityPxPerSecond == null -> minimized
            atTop -> false
            else -> toolbarSettlesMinimized(value, speed)
        }
        settle(target, speed)
        onSettle(target)
    }

    override fun discreteScroll(dy: Int, scrollY: Int) {
        if (dragging) return
        val next = wheel.onScroll(dy, scrollY, density, minimized)
        if (next != minimized) {
            settle(next)
            onSettle(next)
        }
    }

    fun sync(target: Boolean) {
        if (target != minimized) {
            dragging = false
            wheel.reset()
            settle(target)
        }
    }

    private fun settle(target: Boolean, speed: Float = 0f) {
        minimized = target
        landing?.cancel()
        val end = if (target) 1f else 0f
        if (abs(value - end) < 0.001f) {
            progress.floatValue = end
            return
        }
        landing = scope.launch {
            animate(value, end, (speed / ToolbarTravelDp).coerceIn(-6f, 6f), LiquidKitSpring.swiftUI(0.30f, 0.90f).spec) { frame, _ ->
                progress.floatValue = frame.coerceIn(0f, 1f)
            }
        }
    }

    fun dispose() { landing?.cancel() }
}
