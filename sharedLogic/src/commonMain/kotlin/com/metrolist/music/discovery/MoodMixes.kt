package com.metrolist.music.discovery

import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.innertube.pages.HomePage

/** Pure discovery rules for mood chips and curated mix shelves. */
object MoodMixes {
    private val mixTitle = Regex("(?<!\\p{L})(?:super\\s*)?mix(?:es)?(?!\\p{L})", RegexOption.IGNORE_CASE)
    private val mixNumber = Regex("\\p{Nd}+")
    private val excludedCategories = setOf(
        "home", "podcast", "podcasts", "travel", "commute", "wellness", "viaggio", "viaggi", "benessere",
    )

    fun hasMixTitle(title: String): Boolean = mixTitle.containsMatchIn(title)

    fun isAllowedCategory(title: String?): Boolean = !title.isNullOrBlank() &&
        title.trim().lowercase() !in excludedCategories

    fun chips(chips: List<HomePage.Chip>?): List<HomePage.Chip> = chips.orEmpty()
        .filter { isAllowedCategory(it.title) && !it.endpoint?.params.isNullOrBlank() }
        .map { chip -> chip.copy(title = MixMood.fromChip(chip.title)?.label ?: chip.title) }
        .distinctBy { it.endpoint?.params }

    fun select(items: List<YTItem>): List<PlaylistItem> = items.filterIsInstance<PlaylistItem>()
        // RDCLAK also identifies curated playlists and RD artist radio: neither alone proves a mix.
        .filter { !it.isPodcast && (it.id.startsWith("RDTMA") || hasMixTitle(it.title)) }
        .distinctBy { it.id }
        .sortedBy { mixOrder(it.title) }
        .take(10)

    private fun mixOrder(title: String): Int {
        val digits = mixNumber.findAll(title).lastOrNull()?.value ?: return Int.MAX_VALUE
        return digits.fold(0L) { value, digit ->
            (value * 10 + digit.digitToInt()).coerceAtMost(Int.MAX_VALUE.toLong())
        }.toInt()
    }
}
