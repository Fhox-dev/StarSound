package com.metrolist.music.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsGlyphMotionTest {
    @Test
    fun letterWaveOverlapsAdjacentLettersAndLeavesTheLastLettersAtRestBeforeItReachesThem() {
        val first = lyricsLetterWave(0.44f, 0.1f)
        val middle = lyricsLetterWave(0.44f, 0.5f)
        val last = lyricsLetterWave(0.44f, 0.9f)

        assertTrue(first > middle && middle > 0f)
        assertEquals(0f, last, 0f)
        assertTrue(lyricsLetterWave(0.62f, 0.9f) > last)
    }

    @Test
    fun leadingLetterSettlesAsTheCrestReachesTheEndOfTheWord() {
        assertTrue(lyricsLetterWave(0.95f, 0.1f) < lyricsLetterWave(0.62f, 0.1f))
        assertTrue(lyricsLetterWave(0.95f, 0.9f) > lyricsLetterWave(0.95f, 0.1f))
    }

    @Test
    fun sustainedUpPeaksBelowMaximumAndSettlesSmoothly() {
        val startMs = 13_375L
        val endMs = 14_875L
        val duration = endMs - startMs

        val peak = lyricsWordDepth(endMs, startMs, endMs, duration)
        assertEquals(0f, lyricsWordDepth(startMs - 1, startMs, endMs, duration), 0f)
        assertTrue(lyricsWordDepth(endMs - 400, startMs, endMs, duration) < peak)
        assertTrue(peak in 0.45f..0.65f)
        assertEquals(peak / 2f, lyricsWordDepth(endMs + 130, startMs, endMs, duration), 0f)
        assertEquals(0f, lyricsWordDepth(endMs + 260, startMs, endMs, duration), 0f)
    }

    @Test
    fun onlyHeldWordsLiftInAFastPhrase() {
        val durations = listOf(180L, 280L, 370L, 600L, 820L)
        val threshold = lyricsAccentThreshold(durations)
        val depths = durations.map { lyricsWordDepth(it, 0, it, it, threshold) }

        assertTrue(depths.dropLast(1).all { it == 0f })
        assertTrue(depths.last() in 0.20f..0.30f)
        assertEquals(1f, lyricsWordDepth(2_000, 0, 2_000, 2_000), 0f)
    }

    @Test
    fun aSlowCadenceDoesNotAccentuateEveryWord() {
        val durations = listOf(660L, 740L, 800L, 860L, 1_440L)
        val threshold = lyricsAccentThreshold(durations)
        val depths = durations.map { lyricsWordDepth(it, 0, it, it, threshold) }

        assertTrue(depths.dropLast(1).all { it == 0f })
        assertTrue(depths.last() > 0.40f)
    }

    @Test
    fun silenceDoesNotIncreaseTheAccent() {
        assertEquals(0f, lyricsWordDepth(1_750, 0, 1_750, 540), 0f)
        assertEquals(lyricsWordDepth(780, 0, 780, 780), lyricsWordDepth(1_750, 0, 1_750, 780), 0f)
    }

}
