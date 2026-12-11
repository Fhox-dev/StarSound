package com.metrolist.music.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class GenreProviderPolicyTest {
    @Test
    fun canonicalizesHipHopVariantsAndKeepsUnknownLabels() {
        assertEquals("Rap/Hip Hop", canonicalizeGenre("hip-hop"))
        assertEquals("Rap/Hip Hop", canonicalizeGenre("rap / hip hop"))
        assertEquals("Phonk", canonicalizeGenre("  phonk  "))
        assertEquals(" ", canonicalizeGenre(" "))
    }

    @Test
    fun filtersBlacklistedTagsSortsByCountAndLimitsLastFmResults() {
        val tags = listOf(
            LastFmGenreTag("seen live", 100),
            LastFmGenreTag("indie rock", 8),
            LastFmGenreTag("phonk", 12),
            LastFmGenreTag("dream pop", 4),
            LastFmGenreTag("jazz", 2),
            LastFmGenreTag("metal", 1),
            LastFmGenreTag(null, 50),
        )

        assertEquals(listOf("Phonk", "Indie Rock", "Dream Pop"), canonicalizeLastFmGenres(tags))
    }

    @Test
    fun combinesSourcesWithoutCaseInsensitiveDuplicatesAndCapsAtSix() {
        assertEquals(
            listOf("Rap/Hip Hop", "Alternative", "Indie", "Pop", "Jazz", "Rock"),
            combineGenreSources(
                listOf("Rap/Hip Hop", "Alternative", "Indie", "Pop", "Jazz", "Rock"),
                "alternative",
            ),
        )
    }
}
