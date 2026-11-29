package com.terra.browser

import com.terra.browser.ui.toolbarSettlesMinimized
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolbarScrollMotionTest {
    @Test fun pausedDragSettlesAccordingToDistance() {
        assertFalse(toolbarSettlesMinimized(0.20f, 0f))
        assertTrue(toolbarSettlesMinimized(0.38f, 0f))
    }

    @Test fun briskReversalCanOpenTheBarBeforeTheSlowDragThreshold() {
        assertTrue(toolbarSettlesMinimized(0.76f, 0f))
        assertFalse(toolbarSettlesMinimized(0.76f, -580f))
        assertTrue(toolbarSettlesMinimized(0.10f, 360f))
    }
}
