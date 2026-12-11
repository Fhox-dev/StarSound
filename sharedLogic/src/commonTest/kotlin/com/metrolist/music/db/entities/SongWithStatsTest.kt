package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SongWithStatsTest {
    @Test
    fun keepsStatisticsAndDefaultVideoFlag() {
        val song = SongWithStats(
            id = "song-id",
            title = "Song title",
            artists = emptyList(),
            thumbnailUrl = "https://example.test/thumbnail",
            artistName = "Artist",
            songCountListened = 4,
            timeListened = 120_000L,
        )

        assertEquals("song-id", song.id)
        assertEquals("Song title", song.title)
        assertEquals(emptyList(), song.artists)
        assertEquals("https://example.test/thumbnail", song.thumbnailUrl)
        assertEquals("Artist", song.artistName)
        assertEquals(4, song.songCountListened)
        assertEquals(120_000L, song.timeListened)
        assertFalse(song.isVideo)
    }
}
