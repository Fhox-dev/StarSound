package com.metrolist.lrclib.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrackMatchingTest {
    @Test
    fun durationMatchKeepsTwoSecondTolerance() {
        val close = track(id = 1, duration = 182.0)
        assertEquals(close, listOf(close).bestMatchingFor(duration = 180))
        assertNull(listOf(track(id = 2, duration = 183.0)).bestMatchingFor(duration = 180))
    }

    @Test
    fun unknownDurationUsesBestTitleAndArtistMatch() {
        val expected = track(id = 1, trackName = "Song", artistName = "Artist", syncedLyrics = "synced")
        val unrelated = track(id = 2, trackName = "Another Song", artistName = "Other Artist", syncedLyrics = "synced")

        assertEquals(expected, listOf(unrelated, expected).bestMatchingFor(-1, "song", "artist"))
    }

    @Test
    fun relaxedMatchKeepsArtistFilterAndSyncedPreference() {
        val plain = track(id = 1, duration = 180.0, artistName = "Artist", plainLyrics = "plain")
        val synced = track(id = 2, duration = 184.0, artistName = "Artist", syncedLyrics = "synced")
        val wrongArtist = track(id = 3, duration = 180.0, artistName = "Different", syncedLyrics = "wrong")

        assertEquals(synced, listOf(plain, wrongArtist, synced).bestMatchingForRelaxed(180, "Artist"))
        assertNull(listOf(synced.copy(duration = 186.0)).bestMatchingForRelaxed(180, "Artist"))
    }

    @Test
    fun unknownDurationWithoutNamesPrefersFirstSynchronizedTrack() {
        val plain = track(id = 1, plainLyrics = "plain")
        val synced = track(id = 2, syncedLyrics = "synced")

        assertEquals(synced, listOf(plain, synced).bestMatchingFor(-1))
    }

    private fun track(
        id: Int,
        trackName: String = "Song",
        artistName: String = "Artist",
        duration: Double = 180.0,
        plainLyrics: String? = null,
        syncedLyrics: String? = null,
    ) = Track(id, trackName, artistName, duration, plainLyrics, syncedLyrics)
}
