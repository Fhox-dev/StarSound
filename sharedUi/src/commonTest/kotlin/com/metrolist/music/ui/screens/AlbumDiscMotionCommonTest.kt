package com.metrolist.music.ui.screens

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals

class AlbumDiscMotionCommonTest {
    @Test
    fun keepsVinylMotionParametersShared() {
        assertEquals(0.30f, AlbumDiscPeekFraction)
        assertEquals(0.12f, AlbumCoverShiftFraction)
        assertEquals(100f, AlbumDiscDegreesPerSecond)
        assertEquals(900, AlbumDiscRevealMs)
    }

    @Test
    fun calculatesTouchAngleInDegrees() {
        val center = Offset(0f, 0f)

        assertEquals(0f, angleOfTouch(Offset(1f, 0f), center), 0.001f)
        assertEquals(90f, angleOfTouch(Offset(0f, 1f), center), 0.001f)
        assertEquals(180f, angleOfTouch(Offset(-1f, 0f), center), 0.001f)
        assertEquals(-90f, angleOfTouch(Offset(0f, -1f), center), 0.001f)
    }
}
