package com.terra.browser.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun tabCardReleaseVelocity(tracked: Float, travel: Float, elapsedMs: Long, idleMs: Long): Float {
    if (idleMs >= 65L) return 0f
    if (elapsedMs !in 1L..110L || idleMs > 20L) return tracked
    // A short flick can arrive as one batch. Keep its measured travel and a genuine reversal at lift-off.
    val average = travel * 1000f / elapsedMs
    return if (tracked * average >= 0f && abs(average) > abs(tracked)) average else tracked
}

internal fun tabCardShouldDismiss(offsetPx: Float, widthPx: Float, velocityPxPerSecond: Float, density: Float): Boolean {
    if (widthPx <= 0f || -offsetPx < 16f * density) return false
    // Project the last part of the finger's motion. A paused drag needs about two thirds of the card.
    return -offsetPx - velocityPxPerSecond * 0.14f >= widthPx * (2f / 3f)
}

internal class TabCardSwipe(private val scope: CoroutineScope) {
    var offset by mutableFloatStateOf(0f)
        private set
    var dragging by mutableStateOf(false)
        private set
    var returning by mutableStateOf(false)
        private set
    private var origin = 0f
    private var landing: Job? = null

    fun grab() {
        landing?.cancel()
        origin = offset
        returning = false
        dragging = true
    }

    fun move(travel: Float) {
        offset = (origin + travel).coerceAtMost(0f)
    }

    fun returnToRest(velocity: Float) {
        dragging = false
        returning = true
        landing = scope.launch {
            animate(offset, 0f, velocity, spring(dampingRatio = 0.98f, stiffness = 180f)) { x, _ ->
                offset = x.coerceAtMost(0f)
            }
            returning = false
        }
    }
}
