/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.AlbumEntity
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WrappedTrackPolicyTest {
    private val topSongIds = listOf("top", "second", "end-1", "end-2", "end-3", "intro-1", "intro-2")

    @Test
    fun introAndEndSelectionsKeepTheirOriginalCandidateRanges() {
        assertTrue(WrappedTrackPolicy.selectIntroSong(topSongIds, Random(0)) in setOf("intro-1", "intro-2"))
        assertTrue(WrappedTrackPolicy.selectEndSong(topSongIds, Random(0)) in setOf("end-1", "end-2", "end-3"))
    }

    @Test
    fun albumAndArtistSelectionsKeepTheirFallbacks() {
        assertEquals("top", WrappedTrackPolicy.selectAlbumSong("top", emptyList(), Random(0)))
        assertEquals("top", WrappedTrackPolicy.selectArtistSong("top", emptyList(), Random(0)))
        assertEquals("artist-1", WrappedTrackPolicy.selectArtistSong("top", listOf("artist-1", "artist-2"), Random(0)))
        assertEquals("artist-2", WrappedTrackPolicy.selectArtistSong("top", listOf("top", "artist-2"), Random(0)))
    }

    @Test
    fun trackMapPreservesPageToTrackAssignments() {
        val map = WrappedTrackPolicy.createTrackMap(
            introSongId = "intro",
            topSongId = "top",
            albumSongId = "album",
            artistSongId = "artist",
            endSongId = "end",
        )

        assertEquals(14, map.size)
        assertEquals("intro", map[WrappedScreenType.Welcome])
        assertEquals("intro", map[WrappedScreenType.MinutesReveal])
        assertEquals("top", map[WrappedScreenType.Top5Songs])
        assertEquals("album", map[WrappedScreenType.Top5Albums])
        assertEquals("artist", map[WrappedScreenType.Top5Artists])
        assertEquals("end", map[WrappedScreenType.Playlist])
        assertEquals("2-p9DM2Xvsc", map[WrappedScreenType.Conclusion])
    }

    @Test
    fun storySequenceKeepsWrappedPageOrder() {
        assertEquals(14, WrappedScreenSequence.pages.size)
        assertEquals(WrappedScreenType.Welcome, WrappedScreenSequence.pages.first())
        assertEquals(WrappedScreenType.MinutesTease, WrappedScreenSequence.pages[1])
        assertEquals(WrappedScreenType.Playlist, WrappedScreenSequence.pages[12])
        assertEquals(WrappedScreenType.Conclusion, WrappedScreenSequence.pages.last())
    }

    @Test
    fun statsSnapshotKeepsTopAlbumAndWholeMinuteConversion() {
        val topAlbum = Album(
            album = AlbumEntity(id = "album", title = "Top album", songCount = 1, duration = 0),
        )
        val state = WrappedState().withStats(
            WrappedStatsSnapshot(
                accountInfo = null,
                topSongs = emptyList(),
                topArtists = emptyList(),
                topAlbums = listOf(topAlbum),
                uniqueSongCount = 8,
                uniqueArtistCount = 3,
                totalAlbumCount = 4,
                totalPlayTimeMs = 3_599_999,
            ),
        )

        assertEquals(59, state.totalMinutes)
        assertEquals(8, state.uniqueSongCount)
        assertEquals(3, state.uniqueArtistCount)
        assertEquals(4, state.totalAlbums)
        assertEquals(topAlbum, state.topAlbum)
    }
}
