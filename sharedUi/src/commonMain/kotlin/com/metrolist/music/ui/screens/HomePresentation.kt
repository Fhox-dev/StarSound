package com.metrolist.music.ui.screens

/** Bound server-provided headings without splitting a word. */
fun compactHomeTitle(title: String, maxWords: Int = 6): String {
    val words = title.trim().split(Regex("\\s+")).filter(String::isNotBlank)
    return words.take(maxWords).joinToString(" ") + if (words.size > maxWords) "…" else ""
}

/** Empty categories never count as separators between two four-row shelves. */
class HomeShelfOrder {
    var count = 0
        private set
    private var previousHasFourRows = false

    fun canAdd(hasFourRows: Boolean): Boolean = !hasFourRows || !previousHasFourRows

    fun added(hasFourRows: Boolean) {
        count++
        previousHasFourRows = hasFourRows
    }
}

/** Positions count content categories, excluding the hero and loading placeholders. */
fun <T> planHomeCharts(
    shelves: List<T>,
    fixedCount: Int,
    preferredPosition: Int,
    charts: T,
    isAlbumRecommendation: (T) -> Boolean,
    isPending: (T) -> Boolean,
): List<T> = planHomePlaylistShelves(
    shelves, fixedCount, listOf(preferredPosition to charts), isAlbumRecommendation, isPending,
)

/** Reserve each position once. Only album suggestions may give up their slot. */
fun <T> planHomePlaylistShelves(
    shelves: List<T>,
    fixedCount: Int,
    featured: List<Pair<Int, T>>,
    isAlbumRecommendation: (T) -> Boolean,
    isPending: (T) -> Boolean,
): List<T> {
    if (featured.isEmpty()) return shelves
    val result = shelves.toMutableList()
    val content = shelves.indices.filterNot { isPending(shelves[it]) }
    val total = fixedCount + content.size
    val albums = content.withIndex().filter { isAlbumRecommendation(shelves[it.value]) }.toMutableList()
    val reserved = mutableSetOf<Int>()
    val removals = mutableListOf<Int>()
    val placements = featured.map { (preferred, shelf) ->
        var position = if (preferred == 7 && total < 7) 5 else preferred
        while (!reserved.add(position)) position += 2
        val target = (position - fixedCount - 1).coerceAtLeast(0)
        if (total >= position || featured.size > 1) {
            albums.minByOrNull { kotlin.math.abs(it.index - target) }?.let {
                albums.remove(it)
                removals.add(it.value)
            }
        }
        target to shelf
    }
    removals.sortedDescending().forEach { result.removeAt(it) }
    for ((target, shelf) in placements.sortedBy { it.first }) {
        val slot = result.indices.filterNot { isPending(result[it]) }.getOrNull(target) ?: result.size
        result.add(slot, shelf)
    }
    return result
}
