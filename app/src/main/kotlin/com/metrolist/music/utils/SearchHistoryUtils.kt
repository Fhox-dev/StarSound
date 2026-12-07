/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.SearchHistory

fun MusicDatabase.recordSearchHistoryOpen(searchQuery: String, item: YTItem) {
    if (item is ArtistItem) {
        recordArtistSearchHistoryOpen(item.id, item.title, item.thumbnail)
        return
    }
    if (searchQuery.isBlank()) return
    val type = when (item) {
        is SongItem, is EpisodeItem -> "song"
        is AlbumItem -> "album"
        is ArtistItem -> "artist"
        is PlaylistItem, is PodcastItem -> "playlist"
    }
    query {
        insert(
            SearchHistory(
                query = searchQuery,
                itemId = item.id,
                itemType = type,
                title = item.title,
                thumbnailUrl = item.thumbnail,
            ),
        )
    }
}

fun MusicDatabase.recordArtistSearchHistoryOpen(artistId: String, artistName: String, thumbnailUrl: String?) {
    val canonicalName = artistName.trim()
    if (canonicalName.isBlank()) return
    query {
        deleteSearchHistoryForItem(artistId, "artist")
        insert(
            SearchHistory(
                query = canonicalName,
                itemId = artistId,
                itemType = "artist",
                title = canonicalName,
                thumbnailUrl = thumbnailUrl,
            ),
        )
    }
}

fun List<SearchHistory>.distinctSearchHistoryEntries(): List<SearchHistory> =
    distinctBy { entry ->
        when {
            entry.itemType == "artist" && !entry.itemId.isNullOrBlank() -> "artist:${entry.itemId}"
            entry.itemType == "artist" -> "artist:${entry.title ?: entry.query}"
            else -> "query:${entry.query}"
        }
    }
