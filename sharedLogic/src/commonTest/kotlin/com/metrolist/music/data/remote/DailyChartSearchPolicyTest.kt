package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals

class DailyChartSearchPolicyTest {
    private val tracks = listOf(
        ChartTrack(1, "1234567890123456789012", "Silver Lines", listOf("North Star"), 120L),
        ChartTrack(2, "1234567890123456789013", "Quiet Night", listOf("The Silver Keys"), 90L),
    )

    @Test
    fun blankQueryRetainsChartOrder() {
        assertEquals(tracks, DailyChartSearchPolicy.filter(tracks, "  "))
    }

    @Test
    fun queryMatchesTitlesAndArtistsWithoutCaseSensitivity() {
        assertEquals(listOf(tracks[0]), DailyChartSearchPolicy.filter(tracks, "SILVER LINES"))
        assertEquals(listOf(tracks[1]), DailyChartSearchPolicy.filter(tracks, "silver keys"))
    }
}
