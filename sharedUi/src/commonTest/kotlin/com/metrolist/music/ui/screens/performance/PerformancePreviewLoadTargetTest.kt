package com.metrolist.music.ui.screens.performance

import kotlin.test.Test
import kotlin.test.assertEquals

class PerformancePreviewLoadTargetTest {
    @Test
    fun lightweightModeUsesExistingPreviewLoad() {
        assertEquals(0.28f, performancePreviewLoadTarget(fullMotion = false, lowRam = true))
        assertEquals(0.28f, performancePreviewLoadTarget(fullMotion = false, lowRam = false))
    }

    @Test
    fun fullMotionUsesDeviceSpecificPreviewLoad() {
        assertEquals(0.94f, performancePreviewLoadTarget(fullMotion = true, lowRam = true))
        assertEquals(0.66f, performancePreviewLoadTarget(fullMotion = true, lowRam = false))
    }
}
