package com.metrolist.music.ui.screens.search

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.discovery.SearchDiscovery

internal const val MAIN_SEARCH_RESULT_LIMIT = 7

internal fun YTItem.isSearchMusic(): Boolean = when (this) {
    is PodcastItem, is EpisodeItem -> false
    is SongItem -> !isVideoSong && !isEpisode
    is ArtistItem -> !isProfile
    else -> true
}

/** Place the primary artist before matching tracks, while keeping similar artists out. */
internal fun rankSearchSuggestions(
    query: String,
    personal: List<YTItem>,
    remote: List<YTItem>,
    limit: Int = 5,
): List<YTItem> {
    val candidates = (remote + personal).filter { it.isSearchMusic() }.distinctBy { it.id }
    if (query.isBlank()) return emptyList()
    val familiarIds = personal.mapTo(hashSetOf()) { it.id }
    val matches = candidates.mapNotNull { item ->
        val credits = when (item) {
            is SongItem -> item.artists.joinToString(" ") { it.name }
            is AlbumItem -> item.artists.orEmpty().joinToString(" ") { it.name }
            else -> ""
        }
        searchPredictionScore(query, item.title, credits)?.let { score ->
            val priority = if (item is ArtistItem) {
                if (item.id in familiarIds) {
                    if (score == 0) -2 else if (score == 1) -1 else 1
                } else if (score <= 1) 1 else score
            } else if (item is AlbumItem && score > 0) score + 2 else score
            Triple(item, priority, if (item.id in familiarIds) 0 else 1)
        }
    }.sortedWith(compareBy({ it.second }, { it.third }, { if (it.first is ArtistItem) 0 else 1 }))
        .map { it.first }

    fun artistFor(song: SongItem): ArtistItem? {
        val credit = song.artists.firstOrNull { it.id?.startsWith("UC") == true } ?: return null
        return candidates.filterIsInstance<ArtistItem>().firstOrNull { it.id == credit.id }
            ?: ArtistItem(requireNotNull(credit.id), credit.name, null, shuffleEndpoint = null, radioEndpoint = null)
    }

    val artistIntent = matches.filterIsInstance<ArtistItem>().minWithOrNull(
        compareBy<ArtistItem>(
            { artist ->
                val score = searchPredictionScore(query, artist.title) ?: Int.MAX_VALUE
                when {
                    artist.id in familiarIds && artist.title.trim().equals(query.trim(), ignoreCase = true) -> -2
                    artist.id in familiarIds && score == 3 -> -1
                    artist.title.trim().equals(query.trim(), ignoreCase = true) -> 0
                    artist.id in familiarIds -> 1
                    else -> score + 1
                }
            },
            { kotlin.math.abs(it.title.length - query.length) },
            { if (it.id in familiarIds) 0 else 1 },
        ),
    )
    val exactSong = matches.filterIsInstance<SongItem>().firstOrNull {
        it.title.trim().equals(query.trim(), ignoreCase = true)
    }
    val creditMatch = matches.filterIsInstance<SongItem>().firstOrNull { song ->
        song.artists.any { searchPredictionScore(query, it.name) != null }
    }
    val primaryArtist = artistIntent ?: exactSong?.let(::artistFor) ?: creditMatch?.let(::artistFor)

    fun sharesPrimaryArtist(item: YTItem): Boolean = when (item) {
        is SongItem -> item.artists.any {
            it.id == primaryArtist?.id || it.name.equals(primaryArtist?.title, ignoreCase = true)
        }
        is AlbumItem -> item.artists.orEmpty().any {
            it.id == primaryArtist?.id || it.name.equals(primaryArtist?.title, ignoreCase = true)
        }
        is ArtistItem -> item.id == primaryArtist?.id || item.title.equals(primaryArtist?.title, ignoreCase = true)
        else -> false
    }

    val ranked = (listOfNotNull(primaryArtist) + matches + remote)
        .filter { it.isSearchMusic() }
        .filter { item ->
            primaryArtist == null || when (item) {
                is ArtistItem -> sharesPrimaryArtist(item)
                else -> sharesPrimaryArtist(item) || searchPredictionScore(query, item.title) != null
            }
        }
        .distinctBy { it.id }
    return ranked.take(limit.coerceAtLeast(0))
}

/** One vertical group only; selected playback stays first. */
internal fun searchTopItems(
    pinned: List<YTItem>,
    promoted: List<YTItem>,
    results: List<YTItem>,
    limit: Int = MAIN_SEARCH_RESULT_LIMIT,
): List<YTItem> =
    (pinned + promoted + results)
        .filter { it.isSearchMusic() }
        .distinctBy { it.id }
        .take(limit.coerceAtLeast(0))

/** Playback establishes intent, even when the draft was an ambiguous fragment of the title. */
internal fun searchSongContextItems(
    seed: SongItem,
    artists: List<ArtistItem>,
    familiar: List<SongItem>,
    matches: List<SongItem>,
    recommendations: List<SongItem>,
): List<YTItem> {
    fun sharesArtist(song: SongItem) = song.artists.any { credit ->
        seed.artists.any { author ->
            (author.id != null && author.id == credit.id) || author.name.equals(credit.name, ignoreCase = true)
        }
    }
    val authors = artists.filter { artist -> seed.artists.any { it.id == artist.id || it.name.equals(artist.title, ignoreCase = true) } }
    return (listOf(seed) + authors.take(1) + familiar.filter(::sharesArtist) + matches.filter(::sharesArtist) + recommendations)
        .filter { it.isSearchMusic() }
        .distinctBy { item ->
            if (item is SongItem) {
                "song:${SearchDiscovery.songKey(item)}"
            } else item.id
        }.take(MAIN_SEARCH_RESULT_LIMIT)
}
