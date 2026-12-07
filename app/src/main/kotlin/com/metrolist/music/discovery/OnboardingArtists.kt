package com.metrolist.music.discovery

import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.pages.ArtistPage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal fun List<YTItem>.artistSuggestions(): List<ArtistItem> {
    val artists = filterIsInstance<ArtistItem>()
    val credits = flatMap { item ->
        when (item) {
            is SongItem -> if (item.isEpisode) emptyList() else item.artists
            is AlbumItem -> item.artists.orEmpty()
            else -> emptyList()
        }
    }.mapNotNull { credit ->
        val id = credit.id ?: return@mapNotNull null
        ArtistItem(id, credit.name, thumbnail = null, shuffleEndpoint = null, radioEndpoint = null)
    }
    return (artists + credits).filter { it.id.startsWith("UC") && !it.isProfile }.distinctBy { it.id }
}

// Adapted from OpenTune's GPL-3.0 ArtistChain by justshivv and contributors.
// https://github.com/justshivv/Opentune/blob/main/app/src/main/java/com/opentune/ui/welcome/ArtistChain.kt
internal suspend fun ArtistPage.onboardingRelatedArtists(): List<ArtistItem> {
    val (artistRows, otherRows) = sections.partition { row -> row.items.all { it is ArtistItem } }
    val related = (artistRows + otherRows).flatMap { it.items }.filterIsInstance<ArtistItem>()
        .filter { it.id != artist.id && it.id.startsWith("UC") && !it.isProfile }
        .distinctBy { it.id }
    if (related.size >= 3) return related

    val lead = sections.asSequence().flatMap { it.items.asSequence() }.filterIsInstance<SongItem>()
        .firstOrNull { !it.isVideoSong && !it.isEpisode } ?: return related
    val radio = YouTube.next(artist.radioEndpoint ?: WatchEndpoint(videoId = lead.id))
        .getOrNull()?.items.orEmpty()
    val known = related.mapTo(mutableSetOf(artist.id)) { it.id }
    val heard = radio.flatMap { it.artists }
        .filter { it.id?.startsWith("UC") == true && it.id !in known }
        .groupBy { it.id }
        .values.sortedByDescending { it.size }.take(6 - related.size)
    return related + coroutineScope {
        heard.map { credits ->
            async {
                withTimeoutOrNull(4_000) {
                    YouTube.artist(requireNotNull(credits.first().id)).getOrNull()?.artist
                }
            }
        }.awaitAll().filterNotNull()
    }
}
