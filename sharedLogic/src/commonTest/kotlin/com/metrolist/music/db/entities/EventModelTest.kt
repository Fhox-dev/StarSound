package com.metrolist.music.db.entities

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class EventModelTest {
    @Test
    fun eventAndStatisticsModelsKeepTheirFields() {
        val timestamp = LocalDateTime(2026, 12, 11, 12, 30)
        val event = Event(songId = "song", timestamp = timestamp, playTime = 120_000L)

        assertEquals(0L, event.id)
        assertEquals("song", event.songId)
        assertEquals(timestamp, event.timestamp)
        assertEquals(120_000L, event.playTime)

        val rotation = RotationSongStats("song", 120_000L)
        assertEquals("song", rotation.songId)
        assertEquals(120_000L, rotation.playTime)

        val albumEvent = AlbumPlayEvent("song", 2, timestamp)
        assertEquals(2, albumEvent.songIndex)
        assertEquals(timestamp, albumEvent.timestamp)

        val globalEvent = GlobalAlbumPlayEvent("song", "album", timestamp)
        assertEquals("album", globalEvent.albumId)
        assertEquals(timestamp, globalEvent.timestamp)
    }
}
