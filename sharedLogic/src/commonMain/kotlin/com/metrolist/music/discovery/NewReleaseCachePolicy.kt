package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.data.remote.ChartTrackMatcher

/** Platform independent rules used while restoring, refreshing, and pruning the release cache. */
object NewReleaseCachePolicy {
    fun catalogAlbumId(release: NewRelease): String? {
        if (release.isTrack || !release.country.matches(Regex("[a-z]{2}"))) return null
        val collectionId = release.collectionId ?: release.id.removePrefix("apple:album:")
        return collectionId.takeIf { it.matches(Regex("[0-9]+")) }
            ?.let { "itunes:${release.country}:$it" }
    }

    fun matches(release: NewRelease, item: YTItem, catalogAlbumId: String?): Boolean = when (item) {
        is SongItem -> release.isTrack && songMatch(release, listOf(item)) != null
        is AlbumItem -> !release.isTrack &&
            (!item.id.startsWith("itunes:") || item.id == catalogAlbumId) &&
            NewReleaseCatalogPolicy.albumMatch(release, listOf(item)) != null
        else -> false
    }

    fun isStale(checkedAt: Long, ttl: Long, now: Long): Boolean =
        checkedAt <= 0 || now < checkedAt || now - checkedAt >= ttl

    /** Preserve cache limits and never evict a followed or protected artist. */
    fun retainFreshEntries(
        snapshot: ReleaseCache,
        followed: Set<String>,
        protectedArtists: Set<String>,
        today: String,
    ): ReleaseCache {
        val weekStart = NewReleaseSchedulePolicy.weekStart(today)
        fun isFresh(release: NewRelease): Boolean =
            NewReleaseCatalogPolicy.isFresh(release, today, weekStart)

        val retained = snapshot.artists.entries
            .sortedByDescending { it.value.checkedAt }
            .filterIndexed { index, entry ->
                entry.key in followed || entry.key in protectedArtists || index < MAX_CACHED_ARTISTS
            }
            .associate { it.toPair() }
            .mapValues { (_, artist) ->
                artist.copy(releases = artist.releases.filter(::isFresh))
            }
        return snapshot.copy(
            artists = retained,
            discovery = snapshot.discovery.filter(::isFresh),
        )
    }

    /** Merge recommendations restored from a Home snapshot, keeping cached entries first. */
    fun restoreRecommendations(cache: ReleaseCache, homeItems: List<YTItem>): ReleaseCache {
        val playlists = homeItems.filterIsInstance<PlaylistItem>()
            .filter { !it.isPodcast && !it.thumbnail.isNullOrBlank() }
        val artists = homeItems.filterIsInstance<ArtistItem>()
            .filter { !it.isProfile && !it.thumbnail.isNullOrBlank() }
        return cache.copy(
            playlists = (cache.playlists + playlists).distinctBy { it.id }.take(MAX_CACHED_PLAYLISTS),
            recommendedArtists = (cache.recommendedArtists + artists)
                .distinctBy { it.id }
                .take(MAX_CACHED_RECOMMENDED_ARTISTS),
        )
    }

    /** Merge a newly fetched Home page, preferring its fresh items over older cached entries. */
    fun storeRecommendations(cache: ReleaseCache, homeItems: List<YTItem>, complete: Boolean, now: Long): ReleaseCache {
        val playlists = homeItems.filterIsInstance<PlaylistItem>()
            .filter { !it.isPodcast && !it.thumbnail.isNullOrBlank() }
        val artists = homeItems.filterIsInstance<ArtistItem>()
            .filter { !it.isProfile && !it.thumbnail.isNullOrBlank() }
        return cache.copy(
            playlists = (playlists + cache.playlists).distinctBy { it.id }.take(MAX_CACHED_PLAYLISTS),
            recommendedArtists = (artists + cache.recommendedArtists)
                .distinctBy { it.id }
                .take(MAX_CACHED_RECOMMENDED_ARTISTS),
            recommendationsCheckedAt = if (complete) now else cache.recommendationsCheckedAt,
        )
    }

    fun visibleRecommendations(cache: ReleaseCache, hideExplicit: Boolean): Pair<List<PlaylistItem>, List<ArtistItem>> =
        (cache.playlists.filter { !hideExplicit || !it.explicit }) to
            cache.recommendedArtists.filter { !hideExplicit || !it.explicit }

    private fun songMatch(release: NewRelease, candidates: List<SongItem>): SongItem? =
        ChartTrackMatcher.bestMatch(
            ChartTrack(
                rank = 1,
                spotifyId = "0000000000000000000000",
                title = release.title,
                artists = release.artistName.split(Regex("\\s*(?:,|&| x )\\s*")).filter(String::isNotBlank),
                streams = 0,
            ),
            candidates.filterNot { it.isEpisode },
        )

    private const val MAX_CACHED_ARTISTS = 120
    private const val MAX_CACHED_PLAYLISTS = 36
    private const val MAX_CACHED_RECOMMENDED_ARTISTS = 20
}
