package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalItemModelsTest {
    @Test
    fun wrappersExposeTheirExistingLocalItemFields() {
        val artistEntity = ArtistEntity(id = "artist-id", name = "Artist", thumbnailUrl = "artist-cover")
        val artist = Artist(artist = artistEntity, songCount = 3)
        assertEquals("artist-id", artist.id)
        assertEquals("Artist", artist.title)
        assertEquals("artist-cover", artist.thumbnailUrl)

        val songEntity = SongEntity(id = "song-id", title = "Song", thumbnailUrl = "song-cover")
        val song = Song(song = songEntity, artists = listOf(artistEntity))
        assertEquals("song-id", song.id)
        assertEquals("Song", song.title)
        assertEquals("song-cover", song.thumbnailUrl)
        assertEquals(listOf(artistEntity), song.orderedArtists)

        val album = Album(
            album = AlbumEntity(id = "album-id", title = "Album", songCount = 2, duration = 300),
        )
        assertEquals("album-id", album.id)
        assertEquals("Album", album.title)

        val playlist = Playlist(
            playlist = PlaylistEntity(id = "playlist-id", name = "Playlist", thumbnailUrl = "playlist-cover"),
            songCount = 1,
            songThumbnails = listOf("song-cover"),
        )
        assertEquals("playlist-id", playlist.id)
        assertEquals("Playlist", playlist.title)
        assertEquals(listOf("playlist-cover"), playlist.thumbnails)
    }

    @Test
    fun albumReleaseClassificationPreservesTypeAndCountRules() {
        fun album(type: String?, songCount: Int) =
            AlbumEntity(id = "album", title = "Album", albumType = type, songCount = songCount, duration = 0)

        assertFalse(album("EP", songCount = 1).isSingleRelease())
        assertFalse(album("Extended Play", songCount = 1).isSingleRelease())
        assertTrue(album("Single", songCount = 8).isSingleRelease())
        assertTrue(album("Singolo", songCount = 8).isSingleRelease())
        assertTrue(album("Album", songCount = 1).isSingleRelease())
        assertFalse(album(null, songCount = 0).isSingleRelease())
        assertTrue(album(null, songCount = 1).isSingleRelease())
        assertFalse(album(null, songCount = 2).isSingleRelease())
    }
}
