package com.terra.browser

import com.terra.browser.ui.addressBarPageTravel
import com.terra.browser.ui.addressBarTabDelta
import org.junit.Assert.assertEquals
import org.junit.Test

class AddressBarSwipeTest {
    @Test
    fun reversingAFlickReturnsToTheCurrentTab() {
        assertEquals(0, addressBarTabDelta(-300f, 1800f, 1000f, 390f))
        assertEquals(0, addressBarTabDelta(300f, -1800f, 1000f, 390f))
        assertEquals(0, addressBarTabDelta(-60f, 2800f, 1000f, 390f))
    }

    @Test
    fun aCompactBarCanPreviewAQuarterScreenOrCommitAShortFlick() {
        for (density in listOf(1f, 2.625f, 3f)) {
            val width = 402f * density
            val pageStride = width + 40f * density
            fun release(fingerFraction: Float, velocity: Float, barWidthDp: Float = 224f): Int {
                val gain = pageStride / ((barWidthDp + 40f) * density)
                val pageTravel = addressBarPageTravel(fingerFraction * width, 12f * density, gain)
                return addressBarTabDelta(pageTravel, velocity * width * gain, pageStride, width * 0.25f * gain)
            }
            assertEquals(0, release(0.24f, 0f))
            assertEquals(-1, release(0.34f, 0f))
            assertEquals(1, release(-0.34f, 0f))
            assertEquals(-1, release(0.09f, 2f))
            assertEquals(0, release(0.075f, 2f))
            assertEquals(0, release(0.34f, -2f))
            assertEquals(0, release(0.24f, 0f, 380f))
            assertEquals(-1, release(0.30f, 0f, 380f))
            assertEquals(0, release(0.10f, 2f, 380f))
            assertEquals(-1, release(0.16f, 2f, 380f))
        }
    }
}
