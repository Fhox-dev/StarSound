package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartBackendPolicy
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.data.remote.DailyChartDocumentParser
import com.metrolist.music.data.remote.EmptyChartException
import com.metrolist.music.data.remote.isCurrentForCode
import com.metrolist.music.data.remote.isUsableFor
import com.metrolist.music.data.remote.withRankMovements
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class ChartFetchResponse(val statusCode: Int, val body: String? = null)
data class CachedDailyChart(val marketCode: String, val chart: DailyChart)

/** Platform cache adapter for the durable chart documents. */
interface DailyChartCache {
    suspend fun readAll(): List<CachedDailyChart>
    suspend fun read(market: ChartMarket): DailyChart?
    suspend fun write(chart: DailyChart)
}

/** Common chart refresh, validation, rank movement, and saved-playlist coordination. */
class DailyChartEngine(
    private val cache: DailyChartCache,
    private val fetchChart: suspend (ChartMarket) -> ChartFetchResponse,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val synchronizeSaved: suspend (DailyChart) -> Unit = {},
    private val onCacheWriteFailure: (Exception, ChartMarket) -> Unit = { _, _ -> },
    private val onRefreshFailure: (Exception, ChartMarket) -> Unit = { _, _ -> },
    private val onSavedSyncFailure: (Exception, ChartMarket) -> Unit = { _, _ -> },
) {
    private val chartLocks = mutableMapOf<String, Mutex>()
    private val lockRegistry = Mutex()
    private val requests = Semaphore(3)
    private val mutableCharts = MutableStateFlow<Map<String, ChartState>>(emptyMap())
    val charts: StateFlow<Map<String, ChartState>> = mutableCharts.asStateFlow()

    private val cacheLoadLock = Mutex()
    private var loadedCache = false
    private val nextChartAttempt = mutableMapOf<String, Long>()

    suspend fun loadCachedCharts() {
        cacheLoadLock.withLock {
            if (loadedCache) return
            cache.readAll().forEach { entry ->
                val market = runCatching { ChartMarket(entry.marketCode) }.getOrNull() ?: return@forEach
                chartLock(market.code).withLock {
                    if (entry.chart.isUsableFor(market.code)) {
                        mutableCharts.update { states ->
                            if (states[market.code]?.chart != null) states
                            else states + (market.code to ChartState(entry.chart))
                        }
                    }
                }
            }
            loadedCache = true
        }
    }

    suspend fun refresh(market: ChartMarket, force: Boolean = false) {
        chartLock(market.code).withLock {
            val oldState = mutableCharts.value[market.code]
            val cached = (oldState?.chart ?: cache.read(market))?.takeIf { it.isUsableFor(market.code) }
            val refreshedAt = now()
            val nextAttempt = nextChartAttempt[market.code] ?: 0L
            if (!force && oldState?.sourceMissing == true && refreshedAt < nextAttempt) return@withLock
            if (!force && oldState?.sourceMissing != true && cached != null &&
                !ChartBackendPolicy.needsRefresh(cached.checkedAt, refreshedAt)
            ) {
                mutableCharts.update { it + (market.code to ChartState(cached)) }
                syncSaved(cached, market)
                return@withLock
            }
            if (!force && refreshedAt < nextAttempt) return@withLock

            mutableCharts.update { it + (market.code to ChartState(cached, refreshing = true)) }
            try {
                val response = requests.withPermit { fetchChart(market) }
                if (response.statusCode == 404) {
                    nextChartAttempt[market.code] = refreshedAt + MISSING_SOURCE_RETRY_MILLIS
                    mutableCharts.update {
                        it + (market.code to ChartState(cached, refreshFailed = true, sourceMissing = true))
                    }
                    return@withLock
                }
                check(response.statusCode == 200) { "Chart HTTP ${response.statusCode}" }
                val fresh = DailyChartDocumentParser.parse(
                    html = response.body.orEmpty(),
                    marketCode = market.code,
                    marketUrl = market.url,
                    checkedAt = refreshedAt,
                ).withRankMovements(cached)
                val today = Instant.fromEpochMilliseconds(refreshedAt)
                    .toLocalDateTime(TimeZone.UTC).date.toString()
                require(fresh.isCurrentForCode(market.code, today)) { "Chart has no current valid output" }
                require(cached == null || fresh.date >= cached.date) { "Chart date moved backwards" }
                try {
                    cache.write(fresh)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    runCatching { onCacheWriteFailure(error, market) }
                }
                mutableCharts.update { it + (market.code to ChartState(fresh)) }
                syncSaved(fresh, market)
                nextChartAttempt.remove(market.code)
            } catch (cancelled: CancellationException) {
                mutableCharts.update { it + (market.code to ChartState(cached)) }
                throw cancelled
            } catch (error: Exception) {
                runCatching { onRefreshFailure(error, market) }
                nextChartAttempt[market.code] = refreshedAt + FAILURE_RETRY_MILLIS
                mutableCharts.update {
                    it + (market.code to ChartState(
                        cached, refreshFailed = true, sourceMissing = error is EmptyChartException || oldState?.sourceMissing == true,
                    ))
                }
            }
        }
    }

    private suspend fun syncSaved(chart: DailyChart, market: ChartMarket) {
        try {
            synchronizeSaved(chart)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            runCatching { onSavedSyncFailure(error, market) }
        }
    }

    private suspend fun chartLock(code: String): Mutex = lockRegistry.withLock {
        chartLocks.getOrPut(code, ::Mutex)
    }

    companion object {
        const val MISSING_SOURCE_RETRY_MILLIS = 86_400_000L
        const val FAILURE_RETRY_MILLIS = 5 * 60_000L
    }
}
