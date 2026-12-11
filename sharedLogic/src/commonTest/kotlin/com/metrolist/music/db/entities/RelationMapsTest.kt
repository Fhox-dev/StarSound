package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class RelationMapsTest {
    @Test
    fun relationMapFieldsAndDefaultsRemainStable() {
        val playlistSong = PlaylistSongMap(playlistId = "playlist", songId = "song")
        assertEquals(0, playlistSong.id)
        assertEquals(0, playlistSong.position)
        assertEquals(null, playlistSong.setVideoId)

        val categorySong = PlaylistCategorySongMap(categoryId = "category", songId = "song")
        assertEquals(0, categorySong.id)

        val relatedSong = RelatedSongMap(songId = "song", relatedSongId = "related")
        assertEquals(0L, relatedSong.id)

        val songAlbum = SongAlbumMap(songId = "song", albumId = "album", index = 2)
        assertEquals(2, songAlbum.index)

        val songArtist = SongArtistMap(songId = "song", artistId = "artist", position = 3)
        assertEquals(3, songArtist.position)

        val albumArtist = AlbumArtistMap(albumId = "album", artistId = "artist", order = 4)
        assertEquals(4, albumArtist.order)
    }
}
