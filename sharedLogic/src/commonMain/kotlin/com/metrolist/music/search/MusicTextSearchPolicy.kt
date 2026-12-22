package com.metrolist.music.search

/** Case-insensitive title/artist matching used by local and remote history screens. */
fun <T> filterMusicTextSearch(
    items: List<T>,
    query: String,
    title: (T) -> String,
    artistMatches: (T, String) -> Boolean,
): List<T> {
    if (query.isEmpty()) return items
    if (query.isBlank()) return emptyList()
    return items.filter { item ->
        title(item).contains(query, ignoreCase = true) ||
            artistMatches(item, query)
    }
}
