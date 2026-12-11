package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import kotlin.random.Random

fun <T> selectWithAgeSplit(
    pool: List<T>,
    count: Int,
    currentYear: Int,
    random: Random,
    yearOf: (T) -> Int?,
): List<T> {
    if (count <= 0 || pool.isEmpty()) return emptyList()
    val (recent, older) = pool.partition { (currentYear - (yearOf(it) ?: 0)) <= 3 }
    val recentCount = count * 90 / 100
    val olderCount = count - recentCount
    val chosenRecent = recent.shuffled(random).take(recentCount)
    val chosenOlder = older.shuffled(random).take(olderCount)
    val chosen = (chosenRecent + chosenOlder).toMutableList()
    if (chosen.size < count) {
        val remaining = (recent + older).filterNot { it in chosen }.shuffled(random)
        chosen += remaining.take(count - chosen.size)
    }
    return chosen
}

fun <T> selectWithAgeSplitPreferringFresh(
    pool: List<T>,
    count: Int,
    currentYear: Int,
    random: Random,
    recentlySuggestedIds: Set<String>,
    idOf: (T) -> String,
    yearOf: (T) -> Int?,
): List<T> {
    if (count <= 0 || pool.isEmpty()) return emptyList()
    val (fresh, cooled) = pool.partition { idOf(it) !in recentlySuggestedIds }
    val chosen = selectWithAgeSplit(fresh, count, currentYear, random, yearOf).toMutableList()
    if (chosen.size < count) {
        chosen += selectWithAgeSplit(cooled, count - chosen.size, currentYear, random, yearOf)
    }
    return chosen
}

fun <T> selectPreferringFresh(
    pool: List<T>,
    count: Int,
    recentlySuggestedIds: Set<String>,
    random: Random,
    idOf: (T) -> String,
): List<T> {
    if (count <= 0 || pool.isEmpty()) return emptyList()
    val (fresh, cooled) = pool.partition { idOf(it) !in recentlySuggestedIds }
    val chosen = fresh.shuffled(random).take(count).toMutableList()
    if (chosen.size < count) {
        chosen += cooled.shuffled(random).take(count - chosen.size)
    }
    return chosen
}

private val singleReleaseLabels = setOf("single", "singolo")

fun AlbumItem.isSingleRelease(): Boolean = albumType?.trim()?.lowercase() in singleReleaseLabels
