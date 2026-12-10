package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IrideFolioMotionCommonTest {
    @Test
    fun panelBlurAndOpacityKeepTheirLegacyEndpoints() {
        assertEquals(1f, IrideFolioContextMotionSpec.panelBlurProgress(0f))
        assertEquals(0f, IrideFolioContextMotionSpec.panelBlurProgress(1f))
        assertEquals(0f, IrideFolioContextMotionSpec.panelOpacity(0f))
        assertEquals(1f, IrideFolioContextMotionSpec.panelOpacity(1f))
    }

    @Test
    fun panelValuesClampProgressOutsideTheirRange() {
        assertEquals(IrideFolioContextMotionSpec.panelBlurProgress(0f), IrideFolioContextMotionSpec.panelBlurProgress(-2f))
        assertEquals(IrideFolioContextMotionSpec.panelOpacity(1f), IrideFolioContextMotionSpec.panelOpacity(2f))
    }

    @Test
    fun backTranslationUsesEdgeProximityAndDirection() {
        val near = irideFolioBackTranslationX(50f, 40f, 60f, 1f, 0.5f, 50f, 100f)
        val far = irideFolioBackTranslationX(50f, 40f, 60f, 1f, 0.5f, 50f, 100f, travelScale = 2f)
        val reverse = irideFolioBackTranslationX(50f, 40f, 60f, -1f, 0.5f, 50f, 100f)

        assertTrue(near > 0f)
        assertEquals(near * 2f, far)
        assertEquals(-near, reverse)
    }
}
