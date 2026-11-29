package com.terra.browser

import com.terra.browser.model.BrowserLayoutProfile
import com.terra.browser.ui.OverviewGridLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OverviewGridLayoutTest {
    private fun portrait(density: Float = 3f) = OverviewGridLayout(
        profile = BrowserLayoutProfile.PHONE_PORTRAIT, width = 402f * density, height = 874f * density,
        density = density, topInset = 52f * density, bottomInset = 28f * density,
        leftInset = 0f, rightInset = 0f, rtl = false, labelHeight = 16f * density,
    )

    @Test
    fun aLoneRegularTabUsesTheCenteredTwoThirdsPreview() {
        for (density in listOf(1f, 1.5f, 3f)) {
            val layout = portrait(density)
            val card = layout.position(1, 0, 0, pinned = false, hasHeading = false).bounds
            assertEquals(67f, card.left / density, 0.5f)
            assertEquals(122f, card.top / density, 0.5f)
            assertEquals(268f, card.width / density, 0.5f)
            assertEquals(377.46f, card.height / density, 0.5f)
        }
    }

    @Test
    fun middleAndEndRowsReopenInsideTheToolbarInsets() {
        val layout = portrait()
        fun target(index: Int) = layout.position(12, 0, index, pinned = false, hasHeading = false)
        assertEquals(122f, target(0).bounds.top / 3f, 0.5f)
        for (index in listOf(2, 5, 6)) {
            assertEquals(168.6f, target(index).bounds.top / 3f, 0.5f)
            assertEquals(index, target(index).itemIndex)
        }
        val last = target(11).bounds
        assertEquals(209f, last.left / 3f, 0.1f)
        assertEquals(177f, last.width / 3f, 0.1f)
        assertEquals(503.6f, last.top / 3f, 0.5f)
        assertEquals(776f, (last.bottom + 23f * 3f) / 3f, 0.5f)
    }

    @Test
    fun oddPinnedCountEndsItsRowBeforeTheRegularGrid() {
        val layout = portrait()
        assertFalse(layout.singleCard(1, 3))
        val pin = layout.position(1, 3, 2, pinned = true, hasHeading = true)
        val regular = layout.position(1, 3, 0, pinned = false, hasHeading = true)
        assertEquals(3, pin.itemIndex)
        assertEquals(4, regular.itemIndex)
        assertEquals(30f, pin.bounds.height / 3f, 0.1f)
        assertEquals(16f, (regular.bounds.top - pin.bounds.bottom) / 3f, 0.1f)
        assertEquals(pin.bounds.left, regular.bounds.left, 0f)
        assertEquals(177f, regular.bounds.width / 3f, 0.1f)
    }

    @Test
    fun asymmetricCutoutsAndRtlUseTheSameMeasuredCellWidths() {
        val layout = portrait(1f).copy(width = 413f, leftInset = 5f, rightInset = 15f)
        val rtl = layout.copy(rtl = true)
        val left = layout.position(2, 0, 0, false, false).bounds
        val right = layout.position(2, 0, 1, false, false).bounds
        assertEquals(16f, right.left - left.right, 0f)
        assertEquals(1f, left.width - right.width, 0f)
        val mirrored = rtl.position(2, 0, 0, false, false).bounds
        assertEquals(left.width, mirrored.width, 0f)
        assertEquals(16f, rtl.width - rtl.rightInset - mirrored.right, 0f)
    }
}
