package com.metrolist.music.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsTimingTest {
    @Test
    fun keepsExplicitWordGapsAndSustainedDurations() {
        val line = LyricsUtils.parseLyrics(
            "[00:01.00]Stay here\n<Stay:1.00:1.20|here:1.65:3.25>",
        ).single()

        assertEquals(listOf(1000L to 1200L, 1650L to 3250L), line.words?.map { it.startMs to it.endMs })
    }

    @Test
    fun keepsBothLinesActiveUntilTheirOwnLastSungWordEnds() {
        val lines = LyricsUtils.parseLyrics(
            """
            [00:01.00]Hold on
            <Hold:1.00:2.40|on:1.45:1.60>
            [00:01.80]Come back
            <Come:1.80:2.10|back:2.10:2.90>
            """.trimIndent(),
        )

        assertEquals(setOf(0, 1), LyricsUtils.findActiveLineIndices(lines, 2000L))
        assertEquals(setOf(1), LyricsUtils.findActiveLineIndices(lines, 2401L))
    }

    @Test
    fun keepsExplicitEndOfEnhancedLrcWhenTheNextLineStartsEarlier() {
        val lines = LyricsUtils.parseLyrics(
            """
            [00:01.00]<00:01.00>hold<00:02.30>
            [00:01.90]<00:01.90>on<00:02.50>
            """.trimIndent(),
        )

        assertEquals(setOf(0, 1), LyricsUtils.findActiveLineIndices(lines, 2200L))
        assertEquals(setOf(1), LyricsUtils.findActiveLineIndices(lines, 2301L))
    }
}
