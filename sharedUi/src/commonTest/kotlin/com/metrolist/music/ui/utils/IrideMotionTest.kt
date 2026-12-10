package com.metrolist.music.ui.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IrideMotionTest {
    @Test
    fun motionDurationsRetainExistingAndroidValues() {
        assertEquals(160, IrideMotion.Quick)
        assertEquals(240, IrideMotion.Short)
        assertEquals(300, IrideMotion.Medium)
        assertEquals(420, IrideMotion.Long)
        assertEquals(520, IrideMotion.PageEntrance)
        assertEquals(120, IrideMotion.ProgressPlayback)
    }

    @Test
    fun easingCurvesStayBoundedAtTheirEndpoints() {
        for (easing in listOf(IrideMotion.EaseOutExpo, IrideMotion.EaseOutQuart)) {
            assertEquals(0f, easing.transform(0f), 0.0001f)
            assertEquals(1f, easing.transform(1f), 0.0001f)
            for (step in 0..100) {
                assertTrue(easing.transform(step / 100f) in 0f..1f)
            }
        }
    }
}
