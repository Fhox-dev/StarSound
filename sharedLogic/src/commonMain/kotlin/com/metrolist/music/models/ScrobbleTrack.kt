package com.metrolist.music.models

/** Platform-neutral track fields required by Last.fm scrobble and now-playing calls. */
data class ScrobbleTrack(
    val artists: List<String>,
    val title: String,
    val durationSeconds: Int,
    val album: String?,
)
