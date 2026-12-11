package com.metrolist.music.ui.screens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlbumDiscScratchPolicyCommonTest {
    @Test
    fun wrapsTouchAngleAcrossTheZeroBoundary() {
        assertEquals(2f, AlbumDiscScratchPolicy.shortestAngleDelta(179f, -179f))
        assertEquals(-2f, AlbumDiscScratchPolicy.shortestAngleDelta(-179f, 179f))
    }

    @Test
    fun clampsAndSmoothsScratchVelocity() {
        assertEquals(1.8, AlbumDiscScratchPolicy.scratchVelocity(18f, 100L), 0.0001)
        assertEquals(-1.8, AlbumDiscScratchPolicy.scratchVelocity(-18f, 100L), 0.0001)
        assertEquals(12.0, AlbumDiscScratchPolicy.scratchVelocity(180f, 100L))
        assertEquals(1.28, AlbumDiscScratchPolicy.smoothVelocity(1.0, 1.8), 0.0001)
    }

    @Test
    fun appliesExistingCoastCurveAndRotationRate() {
        assertTrue(AlbumDiscScratchPolicy.isCoasting(1.1))
        assertFalse(AlbumDiscScratchPolicy.isCoasting(1.0))
        assertEquals(100f, AlbumDiscScratchPolicy.coastRotationDelta(1.0, 1.0), 0.0001f)
        assertEquals(
            1.726149,
            AlbumDiscScratchPolicy.coastVelocity(2.0, 0.1),
            0.000001,
        )
        assertEquals(11f, AlbumDiscScratchPolicy.rotationAfterDelta(359f, 12f))
    }
}
