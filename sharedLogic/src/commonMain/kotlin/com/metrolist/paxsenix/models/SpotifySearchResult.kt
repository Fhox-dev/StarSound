package com.metrolist.paxsenix

import kotlinx.serialization.Serializable

@Serializable
data class SpotifySearchResult(
    val trackId: String? = null,
    val id: String? = null,
    val name: String? = null,
    val duration: String? = null,
    val duration_ms: Int? = null,
    val artistName: String? = null,
)
