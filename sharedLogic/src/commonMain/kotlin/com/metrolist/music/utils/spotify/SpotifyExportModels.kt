package com.metrolist.music.utils.spotify

data class SpotifyExportTrack(
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int?,
    val spotifyUri: String,
    val albumArtworkUrl: String? = null,
)

data class SpotifyExportPlaylist(
    val name: String,
    val tracks: List<SpotifyExportTrack>,
    val fingerprint: String,
    val invalid: Boolean = false,
)

data class SpotifyExportResult(
    val playlists: List<SpotifyExportPlaylist>,
)

class SpotifyExportTooLargeException : IllegalArgumentException()
