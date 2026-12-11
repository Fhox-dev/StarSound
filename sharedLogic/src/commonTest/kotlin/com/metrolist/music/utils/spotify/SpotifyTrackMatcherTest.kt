package com.metrolist.music.utils.spotify

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpotifyTrackMatcherTest {
    @Test
    fun scoresExactTrackAndCanonicalUnicodeMatch() {
        val source = track("Déjà Vu", "Beyoncé", duration = 210)
        val exact = SpotifyTrackMatcher.score(source, "Déjà Vu", listOf("Beyoncé"), 210)
        val normalized = requireNotNull(SpotifyTrackMatcher.score(source, "Deja Vu", listOf("Beyonce"), 210))

        assertEquals(1.0, exact)
        assertTrue(normalized > 0.9)
    }

    @Test
    fun rejectsVersionMismatchesAndLargeDurationDifferences() {
        val live = track("Song (Live)", "Artist", duration = 200)
        assertNull(SpotifyTrackMatcher.score(live, "Song", listOf("Artist"), 200))
        assertNull(SpotifyTrackMatcher.score(track("Song", "Artist", 200), "Song", listOf("Artist"), 240))
    }

    @Test
    fun requiresMatchingTitleAndArtist() {
        val source = track("One More Time", "Daft Punk")
        assertNull(SpotifyTrackMatcher.score(source, "Harder Better Faster Stronger", listOf("Daft Punk"), null))
        assertNull(SpotifyTrackMatcher.score(source, "One More Time", listOf("Justice"), null))
        assertNull(SpotifyTrackMatcher.score(source.copy(artists = emptyList()), "One More Time", listOf("Daft Punk"), null))
    }

    @Test
    fun cacheKeysIgnoreCanonicalDiacriticsAndPunctuation() {
        val source = track("Déjà Vu!", "Beyoncé", duration = 210)
        val candidate = track("Deja Vu", "Beyonce", duration = 210)
        assertEquals(SpotifyTrackMatcher.cacheKey(source), SpotifyTrackMatcher.cacheKey(candidate))
    }

    private fun track(title: String, artist: String, duration: Int? = null) = SpotifyExportTrack(
        title = title,
        artists = listOf(artist),
        durationSeconds = duration,
        spotifyUri = "spotify:track:example",
    )
}
