/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpotifyFavoriteModelsTest {
    @Test
    fun playlistContentsPreservesEmbeddedMetadataAndDefaults() {
        val track = SpotifyFavoriteTrack(
            uri = "spotify:track:1",
            title = "Song",
            artists = listOf("Artist"),
            durationSeconds = 210,
            album = "Album",
        )
        val contents = SpotifyPlaylistContents(
            tracks = listOf(track.uri),
            artwork = null,
            total = 1,
            embedded = mapOf(track.uri to track),
        )

        assertEquals(track, contents.embedded[track.uri])
        assertTrue(contents.complete)
        assertEquals(null, contents.title)
    }

    @Test
    fun favoriteTrackConvertsToSharedExportModelWithoutChangingFields() {
        val track = SpotifyFavoriteTrack(
            uri = "spotify:track:1",
            title = "Song",
            artists = listOf("Artist", "Featured Artist"),
            durationSeconds = 210,
            album = "Album",
            artwork = "https://example.test/cover.jpg",
        )

        assertEquals(
            com.metrolist.music.utils.spotify.SpotifyExportTrack(
                title = track.title,
                artists = track.artists,
                durationSeconds = track.durationSeconds,
                spotifyUri = track.uri,
            ),
            track.asExportTrack(),
        )
    }

    @Test
    fun snapshotKeepsPersistedNamesDefaultsAndNestedFavoriteData() {
        val snapshot = FavoriteSnapshot(
            spotifyOwner = "spotify-user",
            spotifyTracks = mapOf("spotify:track:1" to SpotifyLike(123L)),
            spotifyLibrary = listOf(
                SpotifyLibraryItem(
                    uri = "spotify:album:2",
                    title = "Album",
                    youtubeId = "youtube-album",
                    youtubeArtists = listOf(SpotifyMatchedArtist("artist", "Artist", 0)),
                ),
            ),
            localLikes = mapOf("song" to LocalLike(liked = true, at = 456L, localFile = true)),
        )
        val encoded = FavoriteSnapshotCodec.encode(snapshot)

        assertTrue("\"spotifyOwner\"" in encoded)
        assertFalse("\"youtubeAlbumOrder\"" in encoded)
        assertTrue("\"youtubeArtists\"" in encoded)
        assertEquals(snapshot, FavoriteSnapshotCodec.decode(encoded))
    }

    @Test
    fun favoriteSnapshotCodecRoundTripsAndIgnoresMalformedStoredJson() {
        val snapshot = FavoriteSnapshot(
            spotifyOwner = "spotify-user",
            spotifyTracks = mapOf("spotify:track:1" to SpotifyLike(123L)),
            localLikes = mapOf("song" to LocalLike(liked = true, at = 456L, localFile = true)),
        )

        assertEquals(snapshot, FavoriteSnapshotCodec.decode(FavoriteSnapshotCodec.encode(snapshot)))
        assertEquals(FavoriteSnapshot(), FavoriteSnapshotCodec.decode("{"))
        assertEquals(FavoriteSnapshot(), FavoriteSnapshotCodec.decode(null))
    }

    @Test
    fun libraryItemRetainsSpotifyUriDerivedFields() {
        val item = SpotifyLibraryItem(uri = "spotify:playlist:playlist-id", title = "Mix")

        assertEquals("playlist", item.kind)
        assertEquals("playlist-id", item.id)
        assertEquals("https://open.spotify.com/playlist/playlist-id", item.link)
    }
}
