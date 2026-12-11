/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import com.metrolist.innertube.models.YTItem
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.SearchHistory

suspend fun MusicDatabase.recordSearchHistoryOpen(searchQuery: String, item: YTItem) =
    searchHistoryRepository.recordSearchOpen(searchQuery, item)

suspend fun MusicDatabase.recordArtistSearchHistoryOpen(artistId: String, artistName: String, thumbnailUrl: String?) =
    searchHistoryRepository.recordArtistOpen(artistId, artistName, thumbnailUrl)

fun List<SearchHistory>.distinctSearchHistoryEntries(): List<SearchHistory> =
    distinctBy { entry ->
        when {
            entry.itemType == "artist" && !entry.itemId.isNullOrBlank() -> "artist:${entry.itemId}"
            entry.itemType == "artist" -> "artist:${entry.title ?: entry.query}"
            else -> "query:${entry.query}"
        }
    }
