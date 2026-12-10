package com.metrolist.paxsenix

import kotlin.test.Test
import kotlin.test.assertEquals

class PaxsenixSearchPolicyTest {
    @Test
    fun removesExistingTitleTagsAndSeparatesArtists() {
        assertEquals("Song", PaxsenixSearchPolicy.cleanTitle(" Song (Official Video) "))
        assertEquals("Artist", PaxsenixSearchPolicy.cleanArtist("Artist & Guest"))
    }

    @Test
    fun ranksExactTitleArtistAndDurationBeforePartialTitle() {
        val exact = SpotifySearchResult(trackId = "exact", name = "Song", artistName = "Artist", duration_ms = 100_000)
        val partial = SpotifySearchResult(trackId = "partial", name = "Song Live", artistName = "Artist", duration_ms = 100_000)

        val ranked = PaxsenixSearchPolicy.rankForLyrics(
            results = listOf(partial, exact),
            title = "Song (Official Video)",
            artist = "Artist",
            durationMs = 100_000,
        )

        assertEquals(listOf("exact", "partial"), ranked.map { it.first.trackId })
    }
}
