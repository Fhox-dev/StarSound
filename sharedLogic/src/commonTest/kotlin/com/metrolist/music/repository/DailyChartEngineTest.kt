package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.data.remote.ChartTrack
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class DailyChartEngineTest {
    private val market = ChartMarket.Italy
    private val now = Instant.parse("2026-12-12T12:00:00Z").toEpochMilliseconds()

    @Test
    fun openingOneCountryReadsOnlyThatCountryFromDisk() = runTest {
        val cached = DailyChart("it", "2026-12-12", listOf(
            ChartTrack(1, "1234567890123456789012", "Track", listOf("Artist"), 100L),
        ), now, sourceTrackCount = 1)
        val cache = object : DailyChartCache {
            override suspend fun readAll(): List<CachedDailyChart> = error("Unrelated markets")
            override suspend fun read(market: ChartMarket) = cached
            override suspend fun write(chart: DailyChart) = error("Unexpected write")
        }
        val engine = DailyChartEngine(cache, { error("Unexpected network call") }, now = { now })
        engine.refresh(market)
        assertEquals(ChartState(cached), engine.charts.value["it"])
    }

    @Test
    fun parsesCachesAndPublishesChartBeforeSynchronizingSavedPlaylist() = runTest {
        val cache = MemoryDailyChartCache()
        val synchronized = mutableListOf<DailyChart>()
        lateinit var engine: DailyChartEngine
        engine = DailyChartEngine(
            cache = cache,
            fetchChart = { ChartFetchResponse(200, dailyChartHtml("2026/12/12")) },
            now = { now },
            synchronizeSaved = { chart ->
                assertEquals(chart, engine.charts.value["it"]?.chart)
                synchronized += chart
            },
        )

        engine.refresh(market, force = true)

        val chart = engine.charts.value.getValue("it").chart
        assertEquals("2026-12-12", chart?.date)
        assertEquals(1, chart?.tracks?.size)
        assertEquals(chart, cache.documents["it"])
        assertEquals(listOf(chart), synchronized)
        assertFalse(engine.charts.value.getValue("it").refreshing)
    }

    @Test
    fun keepsValidCachedChartOnNotFoundAndBacksOffForOneDay() = runTest {
        val cached = DailyChart(
            marketCode = "it",
            date = "2026-12-12",
            tracks = listOf(ChartTrack(1, "1234567890123456789012", "Track", listOf("Artist"), 100L)),
            checkedAt = now - 86_400_000L,
            sourceTrackCount = 1,
        )
        val cache = MemoryDailyChartCache(listOf(CachedDailyChart("it", cached)))
        var fetches = 0
        val engine = DailyChartEngine(
            cache = cache,
            fetchChart = { fetches++; ChartFetchResponse(404) },
            now = { now },
        )

        engine.refresh(market, force = true)
        assertEquals(1, fetches)
        assertEquals(cached, engine.charts.value.getValue("it").chart)
        assertTrue(engine.charts.value.getValue("it").sourceMissing)
        assertTrue(engine.charts.value.getValue("it").refreshFailed)

        engine.refresh(market)
        assertEquals(1, fetches)
    }

    @Test
    fun emptyPublicationHidesACachedChartUntilAnotherValidPublication() = runTest {
        val cache = MemoryDailyChartCache()
        val full = dailyChartHtml("2026/12/12")
        var html = full
        val engine = DailyChartEngine(
            cache = cache,
            fetchChart = { ChartFetchResponse(200, html) },
            now = { now },
        )
        engine.refresh(market)
        html = full.substringBefore("<tr>") + full.substringAfter("</tr>")
        engine.refresh(market, force = true)
        engine.refresh(market)
        assertTrue(engine.charts.value.getValue("it").sourceMissing)
        assertEquals(1, cache.documents.getValue("it").tracks.size)
        html = full
        engine.refresh(market, force = true)
        assertFalse(engine.charts.value.getValue("it").sourceMissing)
    }

    @Test
    fun doesNotCommitAChartWithAnInvalidDate() = runTest {
        val cache = MemoryDailyChartCache()
        val engine = DailyChartEngine(
            cache = cache,
            fetchChart = { ChartFetchResponse(200, dailyChartHtml("2026/13/45")) },
            now = { now },
        )

        engine.refresh(market, force = true)

        assertNull(engine.charts.value["it"]?.chart)
        assertTrue(engine.charts.value.getValue("it").refreshFailed)
        assertTrue(cache.documents.isEmpty())
    }

    private fun dailyChartHtml(date: String) = """
        <html>
          <div class="pagetitle">Spotify Daily Chart - Italy - $date</div>
          <table id="spotifydaily"><tbody>
            <tr>
              <td>1</td><td>Cover</td>
              <td><a href="/track/1234567890123456789012.html">Track</a><a href="/artist/artist.html">Artist</a></td>
              <td>Album</td><td>Peak</td><td>Streak</td><td>1,234</td>
            </tr>
          </tbody></table>
        </html>
    """.trimIndent()

    private class MemoryDailyChartCache(
        initial: List<CachedDailyChart> = emptyList(),
    ) : DailyChartCache {
        val documents = initial.associate { it.marketCode to it.chart }.toMutableMap()
        override suspend fun readAll(): List<CachedDailyChart> =
            documents.map { (marketCode, chart) -> CachedDailyChart(marketCode, chart) }
        override suspend fun read(market: ChartMarket): DailyChart? = documents[market.code]
        override suspend fun write(chart: DailyChart) { documents[chart.marketCode] = chart }
    }
}
