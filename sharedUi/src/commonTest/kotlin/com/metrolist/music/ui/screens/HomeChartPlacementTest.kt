package com.metrolist.music.ui.screens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeChartPlacementTest {
    private fun plan(items: List<String>, position: Int) = planHomeCharts(
        shelves = items, fixedCount = 2, preferredPosition = position, charts = "charts",
        isAlbumRecommendation = { it.startsWith("album") },
        isPending = { it == "loading" },
    )

    @Test
    fun keepsEveryArtistAndOnlyReplacesOneAlbumInEitherSlot() {
        val items = listOf("artist1", "album1", "artist2", "loading", "playlist", "album2", "artist3")
        for (slot in listOf(5, 7)) {
            val result = plan(items, slot)
            assertEquals(slot, result.filterNot { it == "loading" }.indexOf("charts") + 3)
            assertEquals(1, result.count { it == "charts" })
            assertEquals(1, result.count { it.startsWith("album") })
            assertEquals(items.filterNot { it.startsWith("album") }, result.filterNot { it.startsWith("album") || it == "charts" })
        }
    }

    @Test
    fun chartsRadiosAndTopTracksShareOneOpeningAndLeaveArtistsUntouched() {
        val shelves = listOf("album1", "artist1", "loading", "playlist", "album2", "artist2", "album3", "artist3")
        for (slot in listOf(5, 7)) {
            val result = planHomePlaylistShelves(
                shelves, 2, listOf(slot to "charts", (12 - slot) to "radio", 9 to "top"),
                { it.startsWith("album") }, { it == "loading" },
            )
            val visible = result.filterNot { it == "loading" }
            assertEquals("charts", visible[slot - 3])
            assertEquals("radio", visible[12 - slot - 3])
            assertEquals("top", visible[6])
            assertEquals(listOf("artist1", "loading", "playlist", "artist2", "artist3"),
                result.filterNot { it in listOf("charts", "radio", "top") })
        }
    }

    @Test
    fun shortHomeStillIncludesAllAvailablePlaylists() {
        val result = planHomePlaylistShelves(
            listOf("artist", "album"), 1, listOf(7 to "charts", 5 to "radio", 9 to "top"),
            { it == "album" }, { false },
        )
        assertEquals(listOf("artist", "charts", "radio", "top"), result)
    }

    @Test
    fun fallsBackToFiveOrTheEndAndDoesNotDiscardOtherContent() {
        val short = listOf("artist1", "album1")
        assertEquals(short + "charts", plan(short, 7))
        val artists = (1..4).map { "artist$it" }
        val result = plan(artists, 7)
        assertEquals("charts", result[2])
        assertTrue(result.containsAll(artists))
    }
}
