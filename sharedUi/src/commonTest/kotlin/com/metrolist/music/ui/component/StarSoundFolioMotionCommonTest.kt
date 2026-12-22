package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StarSoundFolioMotionCommonTest {
    @Test
    fun panelBlurAndOpacityKeepTheirLegacyEndpoints() {
        assertEquals(1f, StarSoundFolioContextMotionSpec.panelBlurProgress(0f))
        assertEquals(0f, StarSoundFolioContextMotionSpec.panelBlurProgress(1f))
        assertEquals(0f, StarSoundFolioContextMotionSpec.panelOpacity(0f))
        assertEquals(1f, StarSoundFolioContextMotionSpec.panelOpacity(1f))
    }

    @Test
    fun panelValuesClampProgressOutsideTheirRange() {
        assertEquals(StarSoundFolioContextMotionSpec.panelBlurProgress(0f), StarSoundFolioContextMotionSpec.panelBlurProgress(-2f))
        assertEquals(StarSoundFolioContextMotionSpec.panelOpacity(1f), StarSoundFolioContextMotionSpec.panelOpacity(2f))
    }

    @Test
    fun backTranslationUsesEdgeProximityAndDirection() {
        val near = starSoundFolioBackTranslationX(50f, 40f, 60f, 1f, 0.5f, 50f, 100f)
        val far = starSoundFolioBackTranslationX(50f, 40f, 60f, 1f, 0.5f, 50f, 100f, travelScale = 2f)
        val reverse = starSoundFolioBackTranslationX(50f, 40f, 60f, -1f, 0.5f, 50f, 100f)

        assertTrue(near > 0f)
        assertEquals(near * 2f, far)
        assertEquals(-near, reverse)
    }
}
