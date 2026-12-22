package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem

/** Extract distinct YouTube artists from library candidates for onboarding choices. */
fun List<YTItem>.artistSuggestions(): List<ArtistItem> {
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