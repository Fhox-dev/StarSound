package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class HomeChartPolicyTest {
    @Test
    fun humanitarianNoticeIsLimitedToFourMarkets() {
        val codes = ('a'..'z').flatMap { a -> ('a'..'z').map { b -> "$a$b" } } + "global"
        val markets = setOf("ru", "il", "us", "sd")
        assertEquals(markets, codes.filter(HomeChartPolicy::showHumanitarianNotice).toSet())
        assertEquals(markets, markets.filter(ChartBackendPolicy::supportsMarket).toSet())
    }

    @Test
    fun mapsTheApplicationLanguageAndRespectsRegionalVariants() {
        assertEquals("it", HomeChartPolicy.preferredMarket("it", "US"))
        assertEquals("gb", HomeChartPolicy.preferredMarket("en", "GB"))
        assertEquals("us", HomeChartPolicy.preferredMarket("en", ""))
        assertEquals("jp", HomeChartPolicy.preferredMarket("ja", ""))
        assertEquals("br", HomeChartPolicy.preferredMarket("pt", "BR"))
        assertEquals("kr", HomeChartPolicy.preferredMarket("ko", ""))
        assertNull(HomeChartPolicy.preferredMarket("xx", "XX"))
    }

    @Test
    fun pinsGlobalAndLanguageBeforeListeningTimeAndKeepsStableTies() {
        val markets = listOf("fr", "it", "gb", "zz", "us", "jp", "fr", "global").map(::ChartMarket)
        val times = mapOf("us" to 8000L, "jp" to 6000L, "it" to 1L)
        assertEquals(
            listOf("global", "it", "us", "jp", "fr", "gb"),
            HomeChartPolicy.ordered(markets, "it", times).map { it.code },
        )
        assertEquals(
            listOf("global", "fr", "it", "gb", "us", "jp"),
            HomeChartPolicy.ordered(markets, null, emptyMap()).map { it.code },
        )
    }

    @Test
    fun neverAdvertisesAnEmptyMissingMismatchedOrStaleChart() {
        val today = "2026-12-19"
        val track = ChartTrack(1, "1".repeat(22), "Song", listOf("Artist"), 12L)
        val chart = DailyChart("it", today, listOf(track), 123, 1)
        fun check(candidate: DailyChart?, missing: Boolean = false) =
            HomeChartPolicy.checkedCard(ChartMarket.Italy, candidate, missing, today)
        assertEquals(1, check(chart)?.trackCount)
        assertNull(check(null))
        assertNull(check(chart, true))
        assertNull(check(chart.copy(tracks = emptyList(), sourceTrackCount = 0)))
        assertNull(check(chart.copy(marketCode = "fr")))
        assertNull(check(chart.copy(date = "2026-12-01")))
        assertNull(check(chart.copy(tracks = listOf(track.copy(title = "")))))
        assertFailsWith<IllegalArgumentException> { HomeChart(ChartMarket.Italy, 0) }
    }
}
