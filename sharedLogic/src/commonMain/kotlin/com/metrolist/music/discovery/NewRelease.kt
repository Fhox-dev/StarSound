package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.PlaylistItem
import kotlinx.serialization.Serializable

/** Platform-neutral catalog entry; platform repositories resolve it on interaction. */
@Serializable
data class NewRelease(
    val id: String,
    val title: String,
    val artistName: String,
    val artistId: String? = null,
    val artworkUrl: String,
    val releaseDate: String,
    val kind: NewReleaseKind,
    val genre: String? = null,
    val country: String,
    val followed: Boolean = false,
    val explicit: Boolean = false,
    val artistArtworkUrl: String? = null,
    val appleArtistId: String? = null,
    val catalogUrl: String? = null,
    val trackCount: Int? = null,
    val collectionId: String? = null,
    val isTrack: Boolean = false,
    val collectionTitle: String? = null,
    val sourceArtistNames: Set<String> = emptySet(),
    val playable: Boolean = false,
)

data class NewReleaseSection(val id: String, val subject: String, val releases: List<NewRelease>)

/** Platform-neutral catalog snapshot; repositories still resolve remote and database state. */
data class NewReleasePage(
    val hero: List<NewRelease> = emptyList(),
    val followedAlbums: List<NewRelease> = emptyList(),
    val followedSingles: List<NewRelease> = emptyList(),
    val albums: List<NewRelease> = emptyList(),
    val songs: List<NewRelease> = emptyList(),
    val sections: List<NewReleaseSection> = emptyList(),
    val playlists: List<PlaylistItem> = emptyList(),
    val artists: List<ArtistItem> = emptyList(),
    val newAlbums: List<AlbumItem> = emptyList(),
    val checkedAt: Long = 0,
) {
    val hasContent: Boolean get() = hero.isNotEmpty() || followedAlbums.isNotEmpty() ||
        followedSingles.isNotEmpty() || albums.isNotEmpty() || songs.isNotEmpty() ||
        sections.any { it.releases.isNotEmpty() } || playlists.isNotEmpty() || artists.isNotEmpty() || newAlbums.isNotEmpty()
}

/** Inputs from Android data sources that influence pure release ranking. */
data class NewReleaseProfile(
    val artistWeights: Map<String, Double> = emptyMap(),
    val genreWeights: Map<String, Double> = emptyMap(),
    val mood: MixMood? = null,
    val localChartArtists: Set<String> = emptySet(),
)
