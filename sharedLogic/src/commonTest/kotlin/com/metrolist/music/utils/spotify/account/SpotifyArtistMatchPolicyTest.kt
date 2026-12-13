/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpotifyArtistMatchPolicyTest {
    @Test
    fun normalizesDiacriticsAndSelectsExactName() {
        val candidate = SpotifyArtistNameCandidate("artist-1", "Beyoncé")

        assertEquals("beyonce", SpotifyArtistMatchPolicy.normalizeLibraryTitle(candidate.title))
        assertEquals(candidate, SpotifyArtistMatchPolicy.select("Beyonce", listOf(candidate)))
    }

    @Test
    fun allowsOnlyShortUnambiguousEdits() {
        val candidate = SpotifyArtistNameCandidate("artist-1", "The Artist")

        assertEquals(
            candidate,
            SpotifyArtistMatchPolicy.select("The Artst", listOf(candidate)),
        )
        assertNull(SpotifyArtistMatchPolicy.select("Queen", listOf(SpotifyArtistNameCandidate("q", "Queens"))))
        assertNull(
            SpotifyArtistMatchPolicy.select(
                "The Artst",
                listOf(candidate, SpotifyArtistNameCandidate("artist-2", "The Artost")),
            ),
        )
    }
}
