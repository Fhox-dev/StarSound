package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class RoomViewModelTest {
    @Test
    fun databaseViewModelsKeepExistingFieldAndDefaultValues() {
        val artistMap = SortedSongArtistMap(songId = "song", artistId = "artist", position = 2)
        assertEquals("song", artistMap.songId)
        assertEquals("artist", artistMap.artistId)
        assertEquals(2, artistMap.position)

        val albumMap = SortedSongAlbumMap(songId = "song", albumId = "album", index = 3)
        assertEquals("song", albumMap.songId)
        assertEquals("album", albumMap.albumId)
        assertEquals(3, albumMap.index)

        val playlistPreview = PlaylistSongMapPreview(playlistId = "playlist", songId = "song")
        assertEquals("playlist", playlistPreview.playlistId)
        assertEquals("song", playlistPreview.songId)
        assertEquals(0, playlistPreview.idInPlaylist)
    }
}
