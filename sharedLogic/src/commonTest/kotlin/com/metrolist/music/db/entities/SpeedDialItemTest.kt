package com.metrolist.music.db.entities

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpeedDialItemTest {
    @Test
    fun songProjectionPreservesPinnedSongFields() {
        val stored =
            SpeedDialItem.fromYTItem(
                SongItem(
                    id = "song-id",
                    title = "Song title",
                    artists = listOf(Artist("First", "artist-1"), Artist("Second", "artist-2")),
                    thumbnail = "cover-url",
                    explicit = true,
                ),
            )

        assertEquals("song-id", stored.id)
        assertEquals("First, Second", stored.subtitle)
        assertEquals("SONG", stored.type)
        assertEquals(true, stored.explicit)
        val restored = stored.toYTItem() as SongItem
        assertEquals("Song title", restored.title)
        assertEquals(listOf("First", "Second"), restored.artists.map(Artist::name))
        assertEquals("cover-url", restored.thumbnail)
        assertEquals(true, restored.explicit)
    }

    @Test
    fun albumProjectionPreservesSecondaryPlaylistId() {
        val stored =
            SpeedDialItem.fromYTItem(
                AlbumItem(
                    browseId = "album-id",
                    playlistId = "playlist-id",
                    title = "Album title",
                    artists = listOf(Artist("Artist", null)),
                    thumbnail = "cover-url",
                    explicit = true,
                ),
            )

        assertEquals("ALBUM", stored.type)
        assertEquals("playlist-id", stored.secondaryId)
        val restored = stored.toYTItem() as AlbumItem
        assertEquals("album-id", restored.browseId)
        assertEquals("playlist-id", restored.playlistId)
        assertEquals("Artist", restored.artists?.single()?.name)
    }

    @Test
    fun playlistProjectionRestoresStoredAuthor() {
        val stored =
            SpeedDialItem.fromYTItem(
                PlaylistItem(
                    id = "playlist-id",
                    title = "Playlist title",
                    author = Artist("Creator", null),
                    songCountText = "10 songs",
                    thumbnail = "cover-url",
                    playEndpoint = null,
                    shuffleEndpoint = null,
                    radioEndpoint = null,
                ),
            )

        assertEquals("PLAYLIST", stored.type)
        val restored = stored.toYTItem() as PlaylistItem
        assertEquals("Creator", restored.author?.name)
        assertEquals("cover-url", restored.thumbnail)
    }

    @Test
    fun unknownStoredTypeStillFailsExplicitly() {
        assertFailsWith<IllegalArgumentException> {
            SpeedDialItem(id = "item", title = "Unknown", type = "UNKNOWN").toYTItem()
        }
    }
}
