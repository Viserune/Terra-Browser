package com.terra.browser.ui

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.terra.browser.model.BrowserLayoutProfile
import com.terra.browser.state.TerraBrowserState
import kotlin.math.floor
import kotlin.math.roundToInt

internal data class OverviewCardPosition(val bounds: Rect, val itemIndex: Int, val scrollOffset: Int)

internal data class OverviewGridLayout(
    val profile: BrowserLayoutProfile,
    val width: Float,
    val height: Float,
    val density: Float,
    val topInset: Float,
    val bottomInset: Float,
    val leftInset: Float,
    val rightInset: Float,
    val rtl: Boolean,
    val labelHeight: Float,
) {
    private val usableWidth = (width - leftInset - rightInset).coerceAtLeast(1f)
    val columns = overviewGridCols(profile, width / density, height / density)
    val aspect = overviewCardAspectRatio(profile, width / density, height / density)
    val gapX = if (profile == BrowserLayoutProfile.PHONE_PORTRAIT) 16f else 14f
    val topPadding = topInset + density * when (profile) {
        BrowserLayoutProfile.PHONE_PORTRAIT -> 70f
        BrowserLayoutProfile.PHONE_LANDSCAPE -> 58f
        BrowserLayoutProfile.TABLET_LANDSCAPE -> 72f
    }
    val bottomPadding = when (profile) {
        BrowserLayoutProfile.PHONE_PORTRAIT -> bottomInset + 70f * density
        BrowserLayoutProfile.PHONE_LANDSCAPE -> bottomInset + 60f * density
        BrowserLayoutProfile.TABLET_LANDSCAPE -> 36f * density
    }
    private val gapY = 16f * density
    // Compose distributes leftover physical pixels one by one among the first columns.
    private val cellsWidth = (usableWidth.roundToInt() - 2 * (16f * density).roundToInt() -
        (columns - 1) * (gapX * density).roundToInt()).coerceAtLeast(columns)

    fun singleCard(count: Int, pins: Int) =
        profile == BrowserLayoutProfile.PHONE_PORTRAIT && count == 1 && pins == 0

    fun cardWidth(column: Int, single: Boolean): Float =
        if (single) (usableWidth * (2f / 3f)).roundToInt().toFloat()
        else (cellsWidth / columns + if (column < cellsWidth % columns) 1 else 0).toFloat()

    val singleInset get() = ((usableWidth - cardWidth(0, true)) / 2f - (16f * density).roundToInt()).coerceAtLeast(0f)

    fun position(
        regularCount: Int,
        pinnedCount: Int,
        index: Int,
        pinned: Boolean,
        hasHeading: Boolean,
    ): OverviewCardPosition {
        val single = !pinned && singleCard(regularCount, pinnedCount)
        val column = index % columns
        val cardWidth = cardWidth(column, single)
        val chipHeight = (30f * density).roundToInt().toFloat()
        val regularHeight = (cardWidth(0, single) / aspect).roundToInt() + (7f * density).roundToInt() + labelHeight
        val rows = (regularCount + columns - 1) / columns
        val pinRows = (pinnedCount + columns - 1) / columns
        val headingHeight = if (hasHeading) 50f * density else 0f
        val start = topPadding + headingHeight
        val regularStart = start + pinRows * (chipHeight + gapY)
        val row = index / columns
        val naturalTop = if (pinned) start + row * (chipHeight + gapY) else regularStart + row * (regularHeight + gapY)
        val contentEnd = regularStart + rows * (regularHeight + gapY) - gapY
        val maxScroll = (contentEnd + bottomPadding - height).coerceAtLeast(0f)

        // Safari frames as many complete rows as fit, starting with the active row. The
        // first and last rows stop at the content edges. Pinned chips live above that grid.
        val available = (height - topPadding - bottomPadding).coerceAtLeast(0f)
        val fullRows = floor((available + gapY) / (regularHeight + gapY)).toInt().coerceAtLeast(1)
        val rowBlock = fullRows * (regularHeight + gapY) - gapY
        val focusTop = if (pinned) topPadding else topPadding + ((available - rowBlock) / 2f).coerceAtLeast(0f)
        val scroll = (naturalTop - focusTop).coerceIn(0f, maxScroll)
        val y = naturalTop - scroll

        val fromStart = if (single) (usableWidth - cardWidth) / 2f else
            (16f * density).roundToInt() + column * (cellsWidth / columns + (gapX * density).roundToInt()) +
                minOf(column, cellsWidth % columns).toFloat()
        val x = if (rtl) width - rightInset - fromStart - cardWidth else leftInset + fromStart
        val previewHeight = if (pinned) chipHeight else (cardWidth / aspect).roundToInt().toFloat()
        val prefix = (if (hasHeading) 1 else 0) + (if (pinned) 0 else pinnedCount)
        return OverviewCardPosition(Rect(x, y, x + cardWidth, y + previewHeight), prefix + index, (topPadding - focusTop).roundToInt())
    }

    fun positionFor(state: TerraBrowserState, tabId: String): OverviewCardPosition? {
        val tab = state.tabs.firstOrNull { it.id == tabId } ?: return null
        val group = state.tabGroups.firstOrNull { it.id == tab.groupId } ?: return null
        val (pins, regular) = state.tabsInGroup(group.id, includeSearchFilter = true).partition { it.isPinned }
        val index = (if (tab.isPinned) pins else regular).indexOfFirst { it.id == tabId }
        if (index < 0) return null
        return position(regular.size, pins.size, index, tab.isPinned, !group.isDefault)
    }
}

internal class OverviewGridViewport {
    private val grids = mutableMapOf<String, LazyGridState>()
    private var trackingId: String? = null
    private var landing by mutableStateOf<Rect?>(null)

    fun landingFor(id: String) = landing.takeIf { trackingId == id }

    fun grid(state: TerraBrowserState, groupId: String, layout: OverviewGridLayout) = grids.getOrPut(groupId) {
        val target = state.activeTabIdByGroup[groupId]?.let { layout.positionFor(state, it) }
        LazyGridState().also { if (target != null) it.requestScrollToItem(target.itemIndex, target.scrollOffset) }
    }

    fun isVisible(groupId: String, tabId: String) =
        grids[groupId]?.layoutInfo?.visibleItemsInfo?.any { it.key == tabId } == true

    fun retainGroups(ids: Set<String>) { grids.keys.retainAll(ids) }

    fun prepare(state: TerraBrowserState, tabId: String, layout: OverviewGridLayout): Rect? {
        finish()
        val tab = state.tabs.firstOrNull { it.id == tabId } ?: return null
        val target = layout.positionFor(state, tabId) ?: return null
        trackingId = tabId
        landing = target.bounds
        grids.getOrPut(tab.groupId) { LazyGridState() }.requestScrollToItem(target.itemIndex, target.scrollOffset)
        return target.bounds
    }

    fun measured(id: String, rect: Rect) {
        if (trackingId == id && !rect.isEmpty) landing = rect
    }

    fun finish() {
        trackingId = null
        landing = null
    }
}
