package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.YTItem
import kotlinx.serialization.Serializable

/** Serialized cache records shared by the Android, iOS, and desktop release repositories. */
@Serializable
data class ArtistReleaseCache(
    val name: String,
    val appleId: String? = null,
    val checkedAt: Long = 0,
    val releases: List<NewRelease> = emptyList(),
    val genre: String? = null,
    val originalDates: Map<String, String> = emptyMap(),
    val nextAttemptAt: Long = 0,
    val failures: Int = 0,
    val editionComparisonVersion: Int = 0,
    val tracklistScanVersion: Int = 0,
    val reissuedTrackIds: Set<String> = emptySet(),
)

@Serializable
data class ReleaseCache(
    val country: String,
    val checkedAt: Long = 0,
    val discovery: List<NewRelease> = emptyList(),
    val trendingIds: Set<String> = emptySet(),
    val artists: Map<String, ArtistReleaseCache> = emptyMap(),
    val artistIds: Map<String, String> = emptyMap(),
    val localChartArtists: Set<String> = emptySet(),
    val feedCheckedAt: Map<String, Long> = emptyMap(),
    val recommendationsCheckedAt: Long = 0,
    val playlists: List<PlaylistItem> = emptyList(),
    val recommendedArtists: List<ArtistItem> = emptyList(),
    val newAlbums: List<AlbumItem> = emptyList(),
    val albumsCheckedAt: Long = 0,
)

@Serializable
data class CachedReleaseTarget(val release: NewRelease, val target: YTItem, val checkedAt: Long)
