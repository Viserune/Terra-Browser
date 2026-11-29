package com.terra.browser

import com.terra.browser.ui.computeGroupPillLayout
import com.terra.browser.ui.sampleGroupPillPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupPillLayoutTest {

    @Test
    fun unequalLabelCentersTrackTheFingerThroughAReversal() {
        val layout = computeGroupPillLayout(floatArrayOf(110f, 125f, 66f, 180f), 256f, 360f, 64f)
        fun center(position: Float): Float {
            val sample = sampleGroupPillPosition(layout, position, 360f, 26f, twoColumnFraction = 0f)
            return sample.scrollX + 180f
        }
        val start = 0.85f
        val advance = layout.positionAfterDrag(start, -153f)
        assertEquals(center(start) + 153f, center(advance), 0.01f)
        assertEquals(start, layout.positionAfterDrag(advance, 153f), 0.001f)
        assertEquals(0f, layout.positionAfterDrag(start, 2000f), 0f)
        assertEquals(3f, layout.positionAfterDrag(start, -2000f), 0f)
    }

    @Test
    fun narrowTrackWithCustomGroupsKeepsPositiveSlots() {
        val layout = computeGroupPillLayout(floatArrayOf(86f, 102f, 150f), 96f, 96f, 72f)
        assertTrue(layout.slotWidths.all { it > 0f && it <= 96f })
    }

    @Test
    fun twoGroupsStayInPlaceWhileTheSelectionFollowsTheFinger() {
        val restingW = 252f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(110f, 130f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 72f,
        )

        assertEquals(restingW, layout.slotWidths.sum(), 0.01f)
        assertEquals(0f, layout.slotLefts[0], 0.01f)

        // At rest (twoColumnFraction = 1f), fills 100% with zero blank space and glides 0 -> 1
        val p0 = sampleGroupPillPosition(
            layout = layout,
            position = 0f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(0f, p0.scrollX, 0.01f)
        assertEquals(0f, p0.lensLeft, 0.01f)
        assertEquals(0f, p0.leftFadeFraction, 0.01f)
        assertEquals(0f, p0.rightFadeFraction, 0.01f)

        val pHalf = sampleGroupPillPosition(
            layout = layout,
            position = 0.5f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        val expectedMidCenter = (
            layout.slotLefts[0] + layout.slotWidths[0] * 0.5f +
                layout.slotLefts[1] + layout.slotWidths[1] * 0.5f
            ) * 0.5f
        assertEquals(expectedMidCenter, pHalf.lensLeft + pHalf.lensWidth * 0.5f, 0.5f)
        assertTrue(pHalf.lensLeft > 0f && pHalf.lensLeft + pHalf.lensWidth < restingW)

        val p1 = sampleGroupPillPosition(
            layout = layout,
            position = 1f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(0f, p1.scrollX, 0.01f)
        assertEquals(restingW, p1.lensLeft + p1.lensWidth, 0.01f)

        val mid = layout.positionAfterDrag(0f, restingW / 4f)
        assertEquals(0.5f, mid, 0.001f)
        val held = sampleGroupPillPosition(layout, mid, restingW, 26f)
        assertEquals(0f, held.scrollX, 0f)
        assertEquals(1f, layout.positionAfterDrag(mid, restingW / 4f), 0.001f)
        assertEquals(0f, layout.positionAfterDrag(1f, -restingW / 2f), 0.001f)
    }

    @Test
    fun threeAndFourGroupsKeepFirstTwoTwoColumnAtRestAndCenterCapsuleFromThirdOnward() {
        val restingW = 252f

        // 3 groups case
        val layout3 = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 94f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 72f,
        )
        val p3Last = sampleGroupPillPosition(
            layout = layout3,
            position = 2f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(restingW * 0.5f, p3Last.lensLeft + p3Last.lensWidth * 0.5f, 0.5f)
        assertTrue(p3Last.leftFadeFraction > 0f)
        assertEquals(0f, p3Last.rightFadeFraction, 0.01f)

        // 4 groups case ("标签页组 3" at index 3 overflows right edge when centered at index 2)
        val layout4 = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 94f, 90f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 72f,
        )

        // pos = 0 & pos = 1 (twoColumnFraction = 1f): strict 2-column, slot 2 off-screen right, zero fade
        val p0 = sampleGroupPillPosition(
            layout = layout4,
            position = 0f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(0f, p0.scrollX, 0.01f)
        assertTrue(p0.slotLefts[2] >= restingW - 0.5f)
        assertEquals(0f, p0.lensLeft, 0.01f)
        assertEquals(0f, p0.leftFadeFraction, 0.01f)
        assertEquals(0f, p0.rightFadeFraction, 0.01f)

        val p1 = sampleGroupPillPosition(
            layout = layout4,
            position = 1f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(0f, p1.scrollX, 0.01f)
        assertTrue(p1.slotLefts[2] >= restingW - 0.5f)
        assertEquals(restingW, p1.lensLeft + p1.lensWidth, 0.01f)
        assertEquals(0f, p1.leftFadeFraction, 0.01f)
        assertEquals(0f, p1.rightFadeFraction, 0.01f)

        // pos = 2 (middle group of 4): capsule dead center, slot 1 peeking left, slot 3 peeking right
        val p2 = sampleGroupPillPosition(
            layout = layout4,
            position = 2f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(restingW * 0.5f, p2.lensLeft + p2.lensWidth * 0.5f, 0.5f)
        assertTrue(p2.slotLefts[1] - p2.scrollX < p2.lensLeft)
        assertTrue(p2.slotLefts[3] - p2.scrollX < restingW)
        assertTrue(p2.leftFadeFraction > 0f)
        assertTrue(p2.rightFadeFraction > 0f)

        // pos = 3 (last group of 4): capsule STILL dead center, slot 2 peeking left, empty glass on right
        val p3 = sampleGroupPillPosition(
            layout = layout4,
            position = 3f,
            currentInnerWidthPx = restingW,
            fadeRampPx = 26f,
            twoColumnFraction = 1f,
        )
        assertEquals(restingW * 0.5f, p3.lensLeft + p3.lensWidth * 0.5f, 0.5f)
        assertTrue(p3.slotLefts[2] - p3.scrollX < p3.lensLeft)
        assertTrue(p3.leftFadeFraction > 0f)
        assertEquals(0f, p3.rightFadeFraction, 0.01f)
    }

    @Test
    fun scrubbingAcrossAllFourGroupsKeepsCapsuleCenteredAndScrollsTrackMonotonically() {
        val restingW = 252f
        val expandedW = 368f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 94f, 66f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = expandedW,
            minCustomSlotWidthPx = 72f,
        )

        var prevScroll = Float.NEGATIVE_INFINITY
        for (step in 0..12) {
            val pos = step * 0.25f
            val s = sampleGroupPillPosition(
                layout = layout,
                position = pos,
                currentInnerWidthPx = expandedW,
                fadeRampPx = 26f,
                twoColumnFraction = 0f,
            )
            assertEquals(expandedW * 0.5f, s.lensLeft + s.lensWidth * 0.5f, 0.5f)
            assertTrue(s.scrollX > prevScroll)
            prevScroll = s.scrollX
        }
    }
}
