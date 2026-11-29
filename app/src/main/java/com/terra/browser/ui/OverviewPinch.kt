package com.terra.browser.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toSize
import com.terra.browser.model.BrowserTab

internal fun overviewPinchPose(
    page: Size, cardWidth: Float, origin: Offset, center: Offset, span: Float, initialSpan: Float, slop: Float,
): OverviewPagePose {
    val scale = (span / (initialSpan - slop).coerceAtLeast(1f)).coerceIn(0.32f, 1f)
    val travel = (1f - cardWidth / page.width.coerceAtLeast(1f)).coerceAtLeast(0.30f)
    val progress = ((1f - scale) / travel).coerceIn(0f, 0.98f)
    val offset = if (scale == 1f) Offset.Zero else center - origin * scale
    return OverviewPagePose(Rect(offset, page * scale), overviewPageCorner(progress, 18f), progress)
}

// Safari returns a quarter-span pinch to the page and commits a third-span pinch to its grid slot.
internal fun opensOverviewFromPinch(span: Float, initialSpan: Float): Boolean = span <= initialSpan * 0.70f

private suspend fun AwaitPointerEventScope.awaitTouchPair(): List<PointerInputChange>? {
    val pass = PointerEventPass.Initial
    if (awaitFirstDown(requireUnconsumed = false, pass = pass).type != PointerType.Touch) return null
    var event = awaitPointerEvent(pass)
    while (event.changes.count { it.pressed } == 1) event = awaitPointerEvent(pass)
    return event.changes.filter { it.pressed }.takeIf { it.size == 2 && it.all { p -> p.type == PointerType.Touch } }
}

private fun naturalLift(a: PointerInputChange, b: PointerInputChange): Boolean =
    a.pressed || b.pressed || (!a.isConsumed && !b.isConsumed)

@Composable
internal fun Modifier.pinchToOverview(
    tabId: String,
    url: String,
    canStart: () -> Boolean,
    checkPage: ((Boolean?) -> Unit) -> Unit,
    cardWidth: () -> Float,
    onMove: (OverviewPagePose) -> Unit,
    onEnd: (Boolean) -> Unit,
): Modifier {
    val eligible by rememberUpdatedState(canStart)
    val check by rememberUpdatedState(checkPage)
    val targetWidth by rememberUpdatedState(cardWidth)
    val move by rememberUpdatedState(onMove)
    val end by rememberUpdatedState(onEnd)
    return pointerInput(tabId, url) {
        awaitEachGesture {
            val pass = PointerEventPass.Initial
            val pair = awaitTouchPair() ?: return@awaitEachGesture
            if (!eligible()) return@awaitEachGesture
            val origin = (pair[0].position + pair[1].position) / 2f
            val initialSpan = (pair[0].position - pair[1].position).getDistance()
            val slop = viewConfiguration.touchSlop
            if (initialSpan <= slop * 3f) return@awaitEachGesture
            val width = targetWidth()
            var allowed: Boolean? = null
            var checking = false
            var queries = 0
            var claimed = false
            var commit = false
            try {
                while (true) {
                    val event = awaitPointerEvent(pass)
                    if (event.changes.size != 2) break
                    val a = event.changes.firstOrNull { it.id == pair[0].id } ?: break
                    val b = event.changes.firstOrNull { it.id == pair[1].id } ?: break
                    val span = (a.position - b.position).getDistance()
                    val center = (a.position + b.position) / 2f
                    if (!a.pressed || !b.pressed) {
                        // A cancelled Compose pointer stream synthesizes consumed ups for all fingers.
                        commit = naturalLift(a, b) && opensOverviewFromPinch(span, initialSpan)
                        if (claimed) event.changes.forEach { it.consume() }
                        break
                    }
                    if (!claimed) {
                        val shrink = initialSpan - span
                        if (shrink < -slop || allowed == false) break
                        if (shrink <= slop) continue
                        if (!checking && allowed == null && queries < 3) {
                            queries++
                            checking = true
                            check { allowed = it; checking = false }
                        }
                        if (allowed != true || !eligible()) continue
                        claimed = true
                    }
                    event.changes.forEach { it.consume() }
                    move(overviewPinchPose(size.toSize(), width, origin, center, span, initialSpan, slop))
                }
            } finally {
                if (claimed) end(commit)
            }
        }
    }
}

internal data class ExpandingTab(val tab: BrowserTab, val slot: Rect, val pose: OverviewPagePose)

internal fun expandingTabPose(page: Size, slot: Rect, origin: Offset, center: Offset, ratio: Float): OverviewPagePose {
    if (ratio <= 1f) return OverviewPagePose(slot, 18f, 1f)
    val width = slot.width * ratio
    // Keep the touched grid item placed until lift, including the full-screen pose.
    if (width >= page.width) return OverviewPagePose(Rect(Offset.Zero, page), 0f, 0.01f)
    val opened = ((width - slot.width) / (page.width - slot.width)).coerceIn(0f, 1f)
    val underFingers = center + (slot.topLeft - origin) * ratio
    val topLeft = lerp(underFingers, Offset.Zero, opened * opened)
    val height = androidx.compose.ui.util.lerp(slot.height, page.height, opened)
    val progress = (1f - opened).coerceAtLeast(0.01f)
    return OverviewPagePose(Rect(topLeft, Size(width, height)), overviewPageCorner(1f - opened, 18f), progress)
}

@Composable
internal fun Modifier.spreadToOpenTab(
    groupId: String,
    cardAt: (Offset) -> Pair<BrowserTab, Rect>?,
    onMove: (ExpandingTab) -> Unit,
    onEnd: (Boolean) -> Unit,
): Modifier {
    val resolve by rememberUpdatedState(cardAt)
    val move by rememberUpdatedState(onMove)
    val end by rememberUpdatedState(onEnd)
    return pointerInput(groupId) {
        awaitEachGesture {
            val pair = awaitTouchPair() ?: return@awaitEachGesture
            val (tab, slot) = resolve(pair[0].position) ?: return@awaitEachGesture
            val origin = (pair[0].position + pair[1].position) / 2f
            val initial = (pair[0].position - pair[1].position).getDistance()
            val slop = viewConfiguration.touchSlop
            if (initial <= slop || slot.width <= 0f) return@awaitEachGesture
            val sameCard = resolve(pair[1].position)?.first?.id == tab.id
            pair.forEach { it.consume() }
            var expanded = false
            var open = false
            var fingersRemain: Boolean
            try {
                do {
                    val touches = awaitPointerEvent(PointerEventPass.Initial).changes
                    fingersRemain = touches.any { it.pressed }
                    val a = touches.firstOrNull { it.id == pair[0].id }
                    val b = touches.firstOrNull { it.id == pair[1].id }
                    if (sameCard && touches.size == 2 && a != null && b != null) {
                        val span = (a.position - b.position).getDistance()
                        if (a.pressed && b.pressed && (expanded || span > initial + slop)) {
                            expanded = true
                            val center = (a.position + b.position) / 2f
                            move(ExpandingTab(tab, slot, expandingTabPose(size.toSize(), slot, origin, center, span / initial)))
                        } else if (!a.pressed || !b.pressed) {
                            open = expanded && naturalLift(a, b) && span > initial + slop / 2f
                        }
                    }
                    touches.forEach { it.consume() }
                    if (touches.size != 2 || touches.any { !it.pressed }) break
                } while (true)
            } finally {
                if (expanded) end(open)
            }
            // A third finger can land on another tab. Its eventual up is part of
            // this gesture too and must not become a tap on that card.
            while (fingersRemain) {
                val rest = awaitPointerEvent(PointerEventPass.Initial).changes
                fingersRemain = rest.any { it.pressed }
                rest.forEach { it.consume() }
            }
        }
    }
}
