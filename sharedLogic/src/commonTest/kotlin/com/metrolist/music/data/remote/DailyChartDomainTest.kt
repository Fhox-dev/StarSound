package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DailyChartDomainTest {
    private fun html(date: String = "2026/10/05") = """
        <html><span class="pagetitle">Spotify Daily Chart - Italy - $date | Totals</span>
        <table id="spotifydaily"><tbody>
        <tr><td>1</td><td>=</td><td><a href="../artist/one.html">Beyoncé</a> - <a href="../track/0000000000000000000001.html">Halo</a></td><td>5</td><td>1</td><td>x2</td><td>123,456</td></tr>
        <tr><td>2</td><td>=</td><td><a href="../artist/two.html">Guest</a> - <a href="../track/0000000000000000000002.html">Song &amp; More</a></td><td>5</td><td>1</td><td>x2</td><td>45,678</td></tr>
        </tbody></table></html>
    """.trimIndent()

    @Test
    fun parsesSmallCountryChartAndNormalizesDate() {
        val chart = DailyChartDocumentParser.parse(
            html(),
            marketCode = "it",
            marketUrl = "https://kworb.net/spotify/country/it_daily.html",
            checkedAt = 123L,
        )

        assertEquals("2026-10-05", chart.date)
        assertEquals(123L, chart.checkedAt)
        assertEquals(2, chart.sourceTrackCount)
        assertEquals(listOf("Halo", "Song & More"), chart.tracks.map { it.title })
        assertEquals(listOf("Beyoncé", "Guest"), chart.tracks.map { it.artists.single() })
        assertEquals(listOf(123456L, 45678L), chart.tracks.map { it.streams })
        assertTrue(chart.isUsableFor("it"))
    }

    @Test
    fun usesPublishedDailyChangesWithoutYesterdayAndIgnoresOlderRanks() {
        val daily = html().replaceFirst("<td>=</td>", "<td>+2</td>")
            .replaceFirst("<td>=</td>", "<td>-1</td>")
        val chart = DailyChartDocumentParser.parse(daily, "it", "https://example.test/it", 123)
        val moves = listOf(ChartRankMovement.UP, ChartRankMovement.DOWN)
        assertEquals(moves, chart.withRankMovements(null).tracks.map { it.movement })
        assertEquals(moves, chart.withRankMovements(chart.copy(date = "2026-10-03")).tracks.map { it.movement })
        val entries = DailyChartDocumentParser.parse(
            html().replaceFirst("<td>=</td>", "<td>NEW</td>"), "it", "https://example.test/it", 123,
        )
        assertEquals(listOf(ChartRankMovement.NEW, null), entries.withRankMovements(null).tracks.map { it.movement })
    }

    @Test
    fun rejectsInvalidDatesAndIncompleteGlobalCharts() {
        assertFailsWith<InvalidChartDateException> {
            DailyChartDocumentParser.parse(html("2026/02/30"), "it", "https://example.test/it", 0)
        }
        assertFailsWith<IllegalArgumentException> {
            DailyChartDocumentParser.parse(html(), "global", "https://example.test/global", 0)
        }
        assertFailsWith<IllegalArgumentException> {
            DailyChartDocumentParser.parse(html().removeSuffix("</html>"), "it", "https://example.test/it", 0)
        }
    }

    @Test
    fun datePolicyMatchesUtcHistoryBoundariesAndLeapYears() {
        val chart = DailyChartDocumentParser.parse(html(), "it", "https://example.test/it", 123)
        assertFalse(chart.isHistoricalOn("2026-10-12"))
        assertTrue(chart.isHistoricalOn("2026-10-13"))
        assertTrue(chart.isCurrentForCode("it", "2026-10-07"))
        assertFalse(chart.isCurrentForCode("us", "2026-10-07"))
        assertFalse(chart.isCurrentForCode("it", "2026-10-03"))
        assertTrue(chart.copy(date = "2024-02-29").isUsableFor("it"))
        assertFalse(chart.copy(date = "2026-02-29").isUsableFor("it"))
    }

    @Test
    fun rankMovementsUseOnlyComparableMarketsAndNonFutureSnapshots() {
        val current = DailyChartDocumentParser.parse(html(), "it", "https://example.test/it", 123)
        val previous = current.copy(
            date = "2026-10-04",
            tracks = listOf(
                current.tracks[0].copy(rank = 2),
                current.tracks[1].copy(rank = 1),
            ),
        )

        assertEquals(
            listOf(ChartRankMovement.UP, ChartRankMovement.DOWN),
            current.withRankMovements(previous).tracks.map { it.movement },
        )
        assertEquals(listOf(null, null), current.withRankMovements(previous.copy(marketCode = "us")).tracks.map { it.movement })
        assertEquals(listOf(null, null), current.withRankMovements(previous.copy(date = "2026-10-06")).tracks.map { it.movement })
    }
}
