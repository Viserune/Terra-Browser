package com.terra.browser

import com.terra.browser.ui.tabCardReleaseVelocity
import com.terra.browser.ui.tabCardShouldDismiss
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabCardSwipeTest {
    @Test fun releaseOutcomesMatchTheSameGesturesAtDifferentDisplayDensities() {
        for (density in listOf(1f, 2.625f, 3.5f)) {
            fun closes(travel: Float, speed: Float) =
                tabCardShouldDismiss(-travel * density, 177f * density, speed * density, density)
            assertFalse(closes(100f, 0f))
            assertTrue(closes(126f, 0f))
            assertTrue(closes(38f, -1250f))
            assertFalse(closes(125f, 650f))
            assertFalse(closes(9f, -1900f))
        }
    }

    @Test fun pausingDiscardsTheSpeedFromEarlierInTheDrag() {
        assertEquals(0f, tabCardReleaseVelocity(-1600f, -90f, 610L, 540L), 0f)
        assertEquals(720f, tabCardReleaseVelocity(720f, -90f, 310L, 5L), 0f)
    }

    @Test fun shortFlicksCanFinishBetweenDisplayFrames() {
        assertEquals(-1250f, tabCardReleaseVelocity(0f, -40f, 32L, 0L), 0.01f)
        assertEquals(-900f, tabCardReleaseVelocity(-80f, -90f, 100L, 0L), 0.01f)
        assertEquals(320f, tabCardReleaseVelocity(320f, -90f, 100L, 0L), 0.01f)
        assertEquals(0f, tabCardReleaseVelocity(0f, -40f, 320L, 0L), 0f)
    }
}
