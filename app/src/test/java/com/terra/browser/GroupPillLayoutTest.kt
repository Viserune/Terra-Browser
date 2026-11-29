package com.terra.browser

import com.terra.browser.ui.computeGroupPillLayout
import com.terra.browser.ui.sampleGroupPillPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupPillLayoutTest {

    @Test
    fun twoGroupsFillPillWithZeroBlankSpaceAndGlideThroughCenter() {
        val restingW = 252f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(110f, 130f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 64f,
        )

        assertEquals(0f, layout.maxScroll, 0.01f)
        assertEquals(restingW, layout.slotWidths.sum(), 0.01f)
        assertEquals(0f, layout.slotLefts[0], 0.01f)

        val p0 = sampleGroupPillPosition(layout, position = 0f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p0.scrollX, 0.01f)
        assertEquals(0f, p0.lensLeft, 0.01f)
        assertEquals(0f, p0.leftFadeFraction, 0.01f)
        assertEquals(0f, p0.rightFadeFraction, 0.01f)

        val pHalf = sampleGroupPillPosition(layout, position = 0.5f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        val expectedMidCenter = (
            layout.slotLefts[0] + layout.slotWidths[0] * 0.5f +
                layout.slotLefts[1] + layout.slotWidths[1] * 0.5f
            ) * 0.5f
        assertEquals(expectedMidCenter, pHalf.lensLeft + pHalf.lensWidth * 0.5f, 0.5f)
        assertTrue(pHalf.lensLeft > 0f && pHalf.lensLeft + pHalf.lensWidth < restingW)
        assertEquals(0f, pHalf.leftFadeFraction, 0.01f)
        assertEquals(0f, pHalf.rightFadeFraction, 0.01f)

        val p1 = sampleGroupPillPosition(layout, position = 1f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(restingW, p1.lensLeft + p1.lensWidth, 0.01f)
    }

    @Test
    fun threeGroupsKeepFirstTwoStrictlyTwoColumnAndShowAllThreeColumnsAtThird() {
        val restingW = 252f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 94f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 64f,
        )

        // Index 0 ("无痕浏览"): 2-column ONLY, slot 2 off-screen right, zero fade
        val p0 = sampleGroupPillPosition(layout, position = 0f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p0.scrollX, 0.01f)
        assertTrue(p0.slotLefts[2] >= restingW - 0.5f)
        assertEquals(0f, p0.lensLeft, 0.01f)
        assertEquals(0f, p0.leftFadeFraction, 0.01f)
        assertEquals(0f, p0.rightFadeFraction, 0.01f)

        // Index 1 ("1个标签页"): STILL 2-column ONLY, slot 2 off-screen right, zero fade
        val p1 = sampleGroupPillPosition(layout, position = 1f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p1.scrollX, 0.01f)
        assertTrue(p1.slotLefts[2] >= restingW - 0.5f)
        assertEquals(restingW, p1.lensLeft + p1.lensWidth, 0.01f)
        assertEquals(0f, p1.leftFadeFraction, 0.01f)
        assertEquals(0f, p1.rightFadeFraction, 0.01f)

        // Index 2 ("标签页组 2"): compact 3-column layout where ALL 3 items fit cleanly across restingW!
        val p2 = sampleGroupPillPosition(layout, position = 2f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p2.scrollX, 0.01f)
        assertEquals(0f, p2.slotLefts[0], 0.01f)
        assertTrue(p2.slotLefts[1] > 0f && p2.slotLefts[1] < p2.lensLeft)
        assertEquals(restingW, p2.slotLefts[2] + p2.slotWidths[2], 0.01f)
        assertEquals(restingW, p2.lensLeft + p2.lensWidth, 0.01f)
    }

    @Test
    fun fourGroupsKeepFirstTwoTwoColumnAndShowThreeColumnsForThirdAndFlushRightForFourth() {
        val restingW = 252f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 94f, 66f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = restingW,
            minCustomSlotWidthPx = 64f,
        )

        val p0 = sampleGroupPillPosition(layout, position = 0f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p0.scrollX, 0.01f)
        assertTrue(p0.slotLefts[2] >= restingW - 0.5f)
        assertEquals(0f, p0.lensLeft, 0.01f)

        // Index 1 STILL stays strictly 2-column ([无痕浏览 | (1个标签页)])
        val p1 = sampleGroupPillPosition(layout, position = 1f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(0f, p1.scrollX, 0.01f)
        assertTrue(p1.slotLefts[2] >= restingW - 0.5f)
        assertEquals(restingW, p1.lensLeft + p1.lensWidth, 0.01f)

        // Index 2 ("标签页组 2"): 3-column ([1个标签页 | (标签页组 2) | work]) with zero blank trailing gap
        val p2 = sampleGroupPillPosition(layout, position = 2f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertTrue(p2.scrollX > 0f)
        assertTrue(p2.slotLefts[1] - p2.scrollX < p2.lensLeft)
        assertTrue(p2.lensLeft + p2.lensWidth < restingW)
        assertTrue(p2.slotLefts[3] - p2.scrollX < restingW)
        assertTrue(p2.slotLefts[3] + p2.slotWidths[3] - p2.scrollX >= restingW - 0.5f)
        assertTrue(p2.leftFadeFraction > 0f)

        // Index 3 ("work"): flush against right edge, slot 1 & slot 2 visible on left, zero right fade
        val p3 = sampleGroupPillPosition(layout, position = 3f, currentInnerWidthPx = restingW, fadeRampPx = 26f)
        assertEquals(restingW, p3.lensLeft + p3.lensWidth, 0.01f)
        assertTrue(p3.slotLefts[2] - p3.scrollX < p3.lensLeft)
        assertEquals(0f, p3.rightFadeFraction, 0.01f)
    }

    @Test
    fun expandedPillWithFourShortGroupsFillsExpandedWidthWithoutRightGap() {
        val restingW = 252f
        val expandedW = 368f
        val layout = computeGroupPillLayout(
            naturalWidthsPx = floatArrayOf(82f, 92f, 68f, 66f),
            restingInnerWidthPx = restingW,
            currentInnerWidthPx = expandedW,
            minCustomSlotWidthPx = 64f,
        )

        val pLast = sampleGroupPillPosition(layout, position = 3f, currentInnerWidthPx = expandedW, fadeRampPx = 26f)
        assertEquals(expandedW, pLast.lensLeft + pLast.lensWidth, 0.5f)
    }
}
