package com.metrolist.music.utils

/** Keeps started media and playlist queues in most-recent-first order. */
internal object RecentPlaybackOrder {
    private const val MAX_ENTRIES = 5_000

    fun record(previous: String, keys: Collection<String>): String {
        val newKeys = keys.filter(String::isNotBlank).distinct()
        if (newKeys.isEmpty()) return previous
        return (newKeys + previous.lineSequence().filter { it.isNotBlank() && it !in newKeys }.toList())
            .take(MAX_ENTRIES)
            .joinToString("\n")
    }

    fun <T> sort(
        items: List<T>,
        order: String,
        descending: Boolean = true,
        key: (T) -> String,
    ): List<T> {
        val rank = order.lineSequence().filter { it.isNotBlank() }
            .withIndex()
            .associate { it.value to it.index }
        val (played, unplayed) = items.partition { key(it) in rank }
        val sortedPlayed = played.sortedBy { rank.getValue(key(it)) }
        return (if (descending) sortedPlayed else sortedPlayed.asReversed()) + unplayed
    }
}
