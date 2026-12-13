package com.metrolist.music.repository

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaylistDraftRecommendationPolicyTest {
    @Test
    fun ranksArtistAndDraftTitleMatchesAndFiltersSelectedEpisodesAndDuplicateIds() {
        val selected = song("selected", artists = listOf("Nova"))
        val candidates = listOf(
            song("low", "Neutral title"),
            song("artist", "Neutral title", listOf("Nova")),
            song("title", "Summer Sunrise"),
            song("combined", "Summer Sunrise", listOf("Nova")),
            song("selected"),
            song("episode", "Summer Sunrise", listOf("Nova"), isEpisode = true),
            song("duplicate", "Neutral title"),
            song("duplicate", "Summer Sunrise", listOf("Nova")),
        )

        val result = PlaylistDraftRecommendationPolicy.recommendations(
            candidates = candidates,
            selected = listOf(selected),
            title = "Summer Sunrise",
            page = 0,
        )

        assertEquals(listOf("combined", "artist", "title", "low", "duplicate"), result.map { it.id })
        assertEquals("Neutral title", result.last().title)
    }

    @Test
    fun rotatesEightResultsPerPageAndCapsEachPageAtTwelve() {
        val candidates = (0 until 20).map { song("track_$it") }

        val result = PlaylistDraftRecommendationPolicy.recommendations(
            candidates = candidates,
            selected = emptyList(),
            title = "",
            page = 1,
        )

        assertEquals((8 until 20).map { "track_$it" }, result.map { it.id })
    }

    private fun song(
        id: String,
        title: String = id,
        artists: List<String> = emptyList(),
        isEpisode: Boolean = false,
    ) = PlaylistDraftSong(id, title, artists, isEpisode)
}
