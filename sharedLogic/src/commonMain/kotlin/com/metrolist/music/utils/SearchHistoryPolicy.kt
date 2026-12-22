package com.metrolist.music.utils

import com.metrolist.music.db.entities.SearchHistory

fun List<SearchHistory>.distinctSearchHistoryEntries(): List<SearchHistory> = distinctBy { entry ->
    when {
        entry.itemType == "artist" && !entry.itemId.isNullOrBlank() -> "artist:${entry.itemId}"
        entry.itemType == "artist" -> "artist:${entry.title ?: entry.query}"
        else -> "query:${entry.query}"
    }
}
