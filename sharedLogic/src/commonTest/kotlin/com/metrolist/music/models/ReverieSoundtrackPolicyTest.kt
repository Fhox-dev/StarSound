package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReverieSoundtrackPolicyTest {
    @Test
    fun spotlightsPreferTheirMatchingSongArtistAndAlbumAndGenreMayUseItsOwnTrack() {
        val tracks = listOf(
            candidate("s0", "song-0", artists = setOf("a0"), album = "album-0"),
            candidate("s1", "song-1", artists = setOf("a1"), album = "album-1"),
            candidate("s2", "song-2", artists = setOf("a2"), album = "album-2"),
            candidate("s3", "song-3", artists = setOf("a3"), album = "album-3"),
            candidate("s4", "song-4", artists = setOf("a4"), album = "album-4"),
            candidate("s5", "song-5", artists = setOf("a5"), album = "album-5"),
            candidate("s6", "song-6", artists = setOf("a6"), album = "album-6"),
            candidate("s7", "song-7", artists = setOf("a7"), album = "album-7"),
            candidate("s8", "song-8", artists = setOf("a8"), album = "album-8"),
        )
        val genre = candidate("genre", "genre-track", artists = setOf("genre-artist"))
        val chapters = ReverieChapter.entries
        val result = assignReverieSoundtracks(chapters, tracks, genre, artistId = "a1", albumId = "album-2")

        assertEquals("song-0", result.getValue(ReverieChapter.SONG).id)
        assertEquals("song-1", result.getValue(ReverieChapter.ARTIST).id)
        assertEquals("song-2", result.getValue(ReverieChapter.ALBUM).id)
        assertEquals("genre-track", result.getValue(ReverieChapter.GENRES).id)
        assertTrue(result.keys.containsAll(chapters))
    }

    @Test
    fun pairedEditorialChaptersReuseOneTrackAndDuplicateIdsAreOnlyUsedOnce() {
        val tracks = listOf(
            candidate("first", "same-id", artists = setOf("a")),
            candidate("duplicate", "same-id", artists = setOf("b")),
            candidate("second", "next-id", artists = setOf("c")),
        )
        val chapters = listOf(ReverieChapter.OVERTURE, ReverieChapter.TIME, ReverieChapter.RHYTHM, ReverieChapter.COLOURS)
        val result = assignReverieSoundtracks(chapters, tracks, null, null, null)
        assertEquals(result.getValue(ReverieChapter.OVERTURE), result.getValue(ReverieChapter.TIME))
        assertEquals(result.getValue(ReverieChapter.RHYTHM), result.getValue(ReverieChapter.COLOURS))
        assertEquals("first", result.getValue(ReverieChapter.OVERTURE).key)
    }

    @Test
    fun emptyPoolLeavesChaptersWithoutSoundtrackAndNullArtistIdsKeepLegacyMatching() {
        assertEquals(emptyMap(), assignReverieSoundtracks(ReverieChapter.entries, emptyList(), null, null, null))
        val track = candidate("null-artist", "track", artistIds = setOf(null))
        val result = assignReverieSoundtracks(listOf(ReverieChapter.ARTIST), listOf(track), null, null, null)
        assertEquals(track, result.getValue(ReverieChapter.ARTIST))
    }

    private fun candidate(
        key: String,
        id: String,
        artists: Set<String> = emptySet(),
        artistIds: Set<String?> = artists,
        album: String? = null,
    ) = ReverieSoundtrackCandidate(key, id, artistIds, artists, album)
}
