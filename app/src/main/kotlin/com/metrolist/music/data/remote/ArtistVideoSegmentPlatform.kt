package com.metrolist.music.data.remote

import java.net.URI

internal fun firstArtistVideoSegment(playlist: String, playlistUrl: String): ArtistVideoSegment? =
    firstArtistVideoSegment(playlist, playlistUrl, ::resolveArtistVideoUrl)

internal fun resolveArtistVideoUrl(baseUrl: String, reference: String): String? = runCatching {
    URI(baseUrl).resolve(reference).takeIf { it.scheme == "https" && it.host != null && it.userInfo == null }?.toString()
}.getOrNull()
