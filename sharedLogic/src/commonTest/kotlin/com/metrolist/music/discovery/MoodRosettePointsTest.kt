/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.math.sqrt

class MoodRosettePointsTest {
    @Test
    fun softRosetteProducesClosedContourSamplesAtRequestedCenter() {
        val points = FloatArray(480)
        val count = writeMoodRosettePoints(10f, 20f, 100f, 12, .35f, .4f, points)

        assertEquals(240, count)
        assertEquals(10f + 100f * kotlin.math.cos(.4f), points[0], .001f)
        assertEquals(20f + 100f * kotlin.math.sin(.4f), points[1], .001f)
        assertTrue(points[(count - 1) * 2].isFinite())
        assertTrue(points[(count - 1) * 2 + 1].isFinite())
    }

    @Test
    fun sharpRosetteUsesAlternatingPetalTipAndValleyRadii() {
        val points = FloatArray(480)
        val count = writeMoodRosettePoints(0f, 0f, 100f, 8, .8f, 0f, points)

        assertEquals(16, count)
        assertEquals(100f, points[0])
        assertEquals(42f, sqrt(points[2] * points[2] + points[3] * points[3]), .001f)
    }
}
