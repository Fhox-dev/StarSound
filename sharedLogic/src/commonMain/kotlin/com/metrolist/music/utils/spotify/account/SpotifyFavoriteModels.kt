/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.utils.spotify.SpotifyExportTrack
import kotlinx.serialization.Serializable

data class SpotifyFavoriteTrack(
    val uri: String,
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int?,
    val album: String?,
    val artwork: String? = null,
)

fun SpotifyFavoriteTrack.asExportTrack(): SpotifyExportTrack =
    SpotifyExportTrack(title, artists, durationSeconds, uri)

data class SpotifyPlaylistContents(
    val tracks: List<String>,
    val artwork: String?,
    val total: Int,
    val embedded: Map<String, SpotifyFavoriteTrack> = emptyMap(),
    val complete: Boolean = true,
    val title: String? = null,
)

@Serializable
data class FavoriteSnapshot(
    val importPriority: String? = null,
    val importedSources: Set<String> = emptySet(),
    val firstImportAt: Long? = null,
    val spotifyOwner: String? = null,
    val spotifyTracks: Map<String, SpotifyLike> = emptyMap(),
    val spotifyTrackBaseline: Long? = null,
    val spotifyTrackInfo: Map<String, SpotifyTrackInfo> = emptyMap(),
    val spotifyLibrary: List<SpotifyLibraryItem> = emptyList(),
    val spotifyAlbumMatches: Map<String, String> = emptyMap(),
    val seededSpotifyAlbums: Set<String> = emptySet(),
    val spotifyImportedKinds: Set<String> = emptySet(),
    val youtubeArtists: Set<String> = emptySet(),
    val youtubeArtistOwner: String? = null,
    val hasYouTubeArtistSnapshot: Boolean = false,
    val youtubePlaylistOwner: String? = null,
    val pendingSpotifyAlbums: Map<String, PendingLike> = emptyMap(),
    val spotifyMatches: Map<String, String> = emptyMap(),
    val pendingSpotify: Map<String, PendingLike> = emptyMap(),
    val youtubeOwner: String? = null,
    val hasYouTubeSnapshot: Boolean = false,
    val youtubeOrder: List<String> = emptyList(),
    val youtubeTrackAddedAt: Map<String, Long> = emptyMap(),
    val youtubeAlbumOwner: String? = null,
    val hasYouTubeAlbumSnapshot: Boolean = false,
    val youtubeAlbumOrder: List<String> = emptyList(),
    val youtubeAlbumAddedAt: Map<String, Long> = emptyMap(),
    val pendingYouTube: Map<String, PendingLike> = emptyMap(),
    val localLikes: Map<String, LocalLike> = emptyMap(),
)

@Serializable
data class SpotifyLike(val addedAt: Long?)

@Serializable
data class SpotifyTrackInfo(
    val title: String,
    val artist: String,
    val artwork: String? = null,
    val durationSeconds: Int? = null,
    val album: String? = null,
    val artists: List<String> = emptyList(),
) {
    fun track(uri: String): SpotifyFavoriteTrack? {
        // Earlier snapshots stored only a comma-separated display credit.
        val names = artists.ifEmpty { artist.split(", ") }.filter(String::isNotBlank)
        if (title.isBlank() || names.isEmpty()) return null
        return SpotifyFavoriteTrack(uri, title, names, durationSeconds, album, artwork)
    }
}

fun SpotifyFavoriteTrack.toTrackInfo() =
    SpotifyTrackInfo(title, artists.joinToString(", "), artwork, durationSeconds, album, artists)

@Serializable
data class LocalLike(
    val liked: Boolean,
    val at: Long,
    val localFile: Boolean = false,
    val youtubeOwner: String? = null,
    // Null on older snapshots, where only the Spotify import baseline is available.
    val spotifyConnected: Boolean? = null,
)

@Serializable
data class PendingLike(val liked: Boolean, val at: Long)

@Serializable
data class SpotifyMatchedArtist(val id: String, val name: String, val position: Int)

@Serializable
data class SpotifyLibraryItem(
    val uri: String,
    val title: String,
    val subtitle: String? = null,
    val artwork: String? = null,
    val songCount: Int? = null,
    val youtubeId: String? = null,
    val youtubeTitle: String? = null,
    val youtubeSubtitle: String? = null,
    val youtubeArtwork: String? = null,
    val savedAt: Long? = null,
    val youtubePlaylistId: String? = null,
    val youtubeChannelId: String? = null,
    val youtubeArtists: List<SpotifyMatchedArtist> = emptyList(),
    val youtubeAlbumType: String? = null,
    val youtubeAlbumYear: Int? = null,
    val youtubeAlbumReleaseDate: String? = null,
    val youtubeAlbumExplicit: Boolean = false,
) {
    val kind: String get() = uri.split(':')[1]
    val id: String get() = uri.substringAfterLast(':')
    val link: String get() = "https://open.spotify.com/$kind/$id"
}

data class UnmatchedSpotifyLike(val uri: String, val title: String?, val artist: String?)

data class SpotifySyncState(
    val connected: Boolean = false,
    val syncing: Boolean = false,
    val synced: Boolean = false,
    val unmatched: Int = 0,
    val failed: Boolean = false,
    val writeFailed: Boolean = false,
)
