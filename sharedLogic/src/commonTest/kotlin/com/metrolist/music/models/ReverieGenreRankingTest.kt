package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertEquals

class ReverieGenreRankingTest {
    @Test
    fun genreNamesDeduplicatePerSongKeepRepresentativeSpellingAndRankTopFour() {
        val songs = listOf(
            ReverieGenreSong("one", 100),
            ReverieGenreSong("two", 250),
            ReverieGenreSong("three", 50),
        )
        val result = rankReverieGenreAssignments(
            songs,
            mapOf(
                "one" to listOf("Rock", "rock", "   ", "Jazz"),
                "two" to listOf("ROCK", "Ambient", "Classical"),
                "three" to listOf("Jazz", "World", "Ambient"),
            ),
        )

        assertEquals(listOf("ROCK", "Ambient", "Classical", "Jazz"), result.map { it.name })
        assertEquals(350L, result.first().milliseconds)
        assertEquals(2, result.first().songCount)
        assertEquals("two", result.first().representativeSongId)
        assertEquals(300L, result[1].milliseconds)
    }

    @Test
    fun equalDurationsKeepFirstRepresentativeAndAlphabeticalTieOrdering() {
        val result = rankReverieGenreAssignments(
            listOf(ReverieGenreSong("first", 10), ReverieGenreSong("second", 10)),
            mapOf("first" to listOf("zeta", "alpha"), "second" to listOf("ZETA", "ALPHA")),
        )
        assertEquals(listOf("alpha", "zeta"), result.map { it.name })
        assertEquals(listOf("first", "first"), result.map { it.representativeSongId })
    }

    @Test
    fun chapterTimingClampsNegativeAndPastEndPositions() {
        assertEquals(0, reverieChapterAt(-1, chapterCount = 9))
        assertEquals(0, reverieChapterAt(0, chapterCount = 9))
        assertEquals(1, reverieChapterAt(REVERIE_CHAPTER_MILLIS, chapterCount = 9))
        assertEquals(8, reverieChapterAt(Long.MAX_VALUE, chapterCount = 9))
        assertEquals(0, reverieChapterAt(Long.MAX_VALUE, chapterCount = 0))
        assertEquals(800L, REVERIE_DISSOLVE_MILLIS)
    }
}
