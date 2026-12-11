package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlbumRecommendationSelectionTest {
    @Test
    fun prefersFreshIdsAndFallsBackToRecentlySuggestedItemsOnlyWhenNeeded() {
        val pool = (1..8).toList()
        val result = selectPreferringFresh(pool, 3, setOf("1", "2", "3"), Random(12), Int::toString)
        assertEquals(3, result.size)
        assertTrue(result.none { it.toString() in setOf("1", "2", "3") })

        val fallback = selectPreferringFresh(pool.take(4), 4, setOf("1", "2", "3"), Random(12), Int::toString)
        assertEquals(pool.take(4).toSet(), fallback.toSet())
    }

    @Test
    fun ageSplitUsesNinetyTenWhenBothBucketsCanFillAndTopsUpSmallBuckets() {
        val recent = (1..20).map { AlbumChoice("r$it", 2026) }
        val older = (1..20).map { AlbumChoice("o$it", 2018) }
        val result = selectWithAgeSplit(recent + older, 10, 2026, Random(5), AlbumChoice::year)
        assertEquals(10, result.size)
        assertEquals(9, result.count { it.year == 2026 })
        assertEquals(1, result.count { it.year == 2018 })

        val onlyRecent = selectWithAgeSplit(recent, 10, 2026, Random(5), AlbumChoice::year)
        assertEquals(10, onlyRecent.size)
        assertEquals(10, onlyRecent.map { it.id }.toSet().size)
    }

    @Test
    fun ageSplitFreshnessIsPreferredBeforeUsingCooledIds() {
        val pool = (1..12).map { AlbumChoice("a$it", if (it <= 6) 2026 else 2018) }
        val result = selectWithAgeSplitPreferringFresh(
            pool, 5, 2026, Random(8), recentlySuggestedIds = setOf("a1", "a2", "a3", "a4", "a5", "a6"),
            idOf = AlbumChoice::id, yearOf = AlbumChoice::year,
        )
        assertEquals(5, result.size)
        assertTrue(result.none { it.id in setOf("a1", "a2", "a3", "a4", "a5", "a6") })
    }

    @Test
    fun singleReleaseLabelsAreTrimmedAndCaseInsensitive() {
        assertTrue(album(" SINGLE ").isSingleRelease())
        assertTrue(album("Singolo").isSingleRelease())
        assertTrue(!album("Album").isSingleRelease())
        assertTrue(!album(null).isSingleRelease())
    }

    private data class AlbumChoice(val id: String, val year: Int?)

    private fun album(type: String?) = AlbumItem(
        browseId = "album",
        playlistId = "",
        title = "Album",
        artists = emptyList(),
        thumbnail = "",
        albumType = type,
    )
}
