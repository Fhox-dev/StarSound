/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SpotifyTrackCandidateScoringTest {
    @Test
    fun rewardsAnExactAlbumWithoutChangingTheCandidateThreshold() {
        val source = SpotifyExportTrack("Night Drive", listOf("Artist"), 180, "spotify:track:1")

        assertEquals(
            1.08,
            SpotifyTrackCandidateScoring.score(
                source = source,
                sourceAlbum = "Night Drive",
                title = "Night Drive",
                artists = listOf("Artist"),
                durationSeconds = 180,
                album = "Night Drive",
            ),
        )
        assertNull(
            SpotifyTrackCandidateScoring.score(
                source = source,
                sourceAlbum = null,
                title = "Night Drive",
                artists = listOf("Artist"),
                durationSeconds = 180,
                album = "Night Drive Deluxe",
            ),
        )
    }

    @Test
    fun acceptsMatchingRemasterMarkersAndRejectsMismatchedVersions() {
        val source = SpotifyExportTrack("Night Drive", listOf("Artist"), 180, "spotify:track:1")

        assertEquals(
            1.08,
            SpotifyTrackCandidateScoring.score(
                source = source,
                sourceAlbum = "Night Drive Remastered",
                title = "Night Drive",
                artists = listOf("Artist"),
                durationSeconds = 180,
                album = "Night Drive Remastered",
            ),
        )
        assertNull(
            SpotifyTrackCandidateScoring.score(
                source = source,
                sourceAlbum = "Night Drive Remastered",
                title = "Night Drive",
                artists = listOf("Artist"),
                durationSeconds = 180,
                album = "Night Drive",
            ),
        )
    }
}
