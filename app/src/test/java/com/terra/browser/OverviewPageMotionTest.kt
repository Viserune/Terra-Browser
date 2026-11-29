package com.terra.browser

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import com.terra.browser.ui.overviewPinchPose
import com.terra.browser.ui.opensOverviewFromPinch
import com.terra.browser.ui.expandingTabPose
import com.terra.browser.ui.overviewPageBounds
import com.terra.browser.ui.OverviewForeground
import com.terra.browser.ui.overviewForeground
import org.junit.Assert.assertEquals
import org.junit.Test

class OverviewPageMotionTest {
    private val page = Rect(0f, 0f, 402f, 874f)
    private val card = Rect(209f, 503.6f, 386f, 752.9f)

    @Test
    fun closingKeepsEitherThePickedCardOrItsPageInFrontThroughTheLastFrame() {
        for (progress in listOf(1f, 0.994f, 0.01f, 0.0031f)) {
            assertEquals(OverviewForeground.MovingCard, overviewForeground(false, progress, false))
        }
        for (progress in listOf(0.003f, 0.0025f, 0.002f, 0f)) {
            assertEquals(OverviewForeground.Page, overviewForeground(false, progress, false))
            assertEquals(OverviewForeground.MovingCard, overviewForeground(false, progress, true))
        }
        assertEquals(OverviewForeground.MovingCard, overviewForeground(true, 0f, false))
        assertEquals(OverviewForeground.Grid, overviewForeground(true, 1f, false))
    }

    @Test
    fun pageCropFollowsTheMeasuredWidthInsteadOfContractingEarly() {
        // The left edge, top edge and height come from the same frames of a six-tab Safari transition.
        val samples = listOf(Triple(68f, 168f, 661f), Triple(130f, 316f, 473f), Triple(172f, 415f, 350f))
        for ((left, top, height) in samples) {
            val bounds = overviewPageBounds(page, card, left / card.left)
            assertEquals(top, bounds.top, 5f)
            assertEquals(height, bounds.height, 6f)
        }
    }

    @Test
    fun boundsEndAtTheActualSlotIncludingPinsAndPartiallyScrolledRows() {
        for (target in listOf(card, Rect(16f, 122f, 193f, 152f), Rect(16f, -40f, 193f, 209f))) {
            assertEquals(page, overviewPageBounds(page, target, -0.1f))
            val end = overviewPageBounds(page, target, 1.1f)
            assertEquals(target.left, end.left, 0.001f)
            assertEquals(target.top, end.top, 0.001f)
            assertEquals(target.right, end.right, 0.001f)
            assertEquals(target.bottom, end.bottom, 0.001f)
        }
    }

    @Test
    fun inwardPinchKeepsTheDocumentPointUnderBothFingersAsTheyMove() {
        val origin = Offset(201f, 340f)
        val moved = Offset(229f, 352f)
        val frame = overviewPinchPose(page.size, card.width, origin, moved, 210f, 260f, 8f)
        val scale = frame.bounds.width / page.width
        assertEquals(moved.x, frame.bounds.left + origin.x * scale, 0.01f)
        assertEquals(moved.y, frame.bounds.top + origin.y * scale, 0.01f)
        assertEquals(page.height * scale, frame.bounds.height, 0.01f)
        assertEquals(page, overviewPinchPose(page.size, card.width, origin, moved, 260f, 260f, 8f).bounds)
    }

    @Test
    fun lightPinchesCancelAndFirmOnesOpenAcrossDifferentInitialFingerDistances() {
        for (span in listOf(155f, 260f, 682f)) {
            assertEquals(false, opensOverviewFromPinch(span * 0.75f, span))
            assertEquals(true, opensOverviewFromPinch(span * 0.65f, span))
        }
    }

    @Test
    fun spreadingThePickedCardStartsAtItsOwnSlotAndReachesTheWholePage() {
        val center = card.center
        assertEquals(card, expandingTabPose(page.size, card, center, center, 1f).bounds)
        val middle = expandingTabPose(page.size, card, center, center, 1.6f)
        assertEquals(card.width * 1.6f, middle.bounds.width, 0.01f)
        assertEquals(true, middle.bounds.height > card.height && middle.bounds.height < page.height)
        val full = expandingTabPose(page.size, card, center, center + Offset(23f, -16f), 4f)
        assertEquals(page, full.bounds)
    }
}
