package com.terra.browser

import com.terra.browser.webview.shouldFinishHistorySwipe
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySwipeTest {
    @Test
    fun aShortFlickNeedsInwardReleaseSpeed() {
        assertTrue(shouldFinishHistorySwipe(0.2f, 2f, 0L))
        assertFalse(shouldFinishHistorySwipe(0.2f, 0.1f, 0L))
        assertFalse(shouldFinishHistorySwipe(0.2f, 2f, 150L))
        assertFalse(shouldFinishHistorySwipe(0.01f, 8f, 0L))
    }

    @Test
    fun reversingAfterCrossingHalfwayCanCancel() {
        assertTrue(shouldFinishHistorySwipe(0.65f, 0.4f, 0L))
        assertFalse(shouldFinishHistorySwipe(0.65f, -1.8f, 0L))
    }

    @Test
    fun pausingBrieflyKeepsTravelButHoldingThePreviewCancels() {
        assertTrue(shouldFinishHistorySwipe(0.73f, 0f, 120L))
        assertFalse(shouldFinishHistorySwipe(0.73f, 0f, 600L))
        assertFalse(shouldFinishHistorySwipe(0.94f, 2f, 600L))
    }
}
