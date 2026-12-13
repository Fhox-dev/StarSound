package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartMarket
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Platform storage adapter for the cached chart source directory. */
interface ChartDirectoryCache {
    suspend fun read(): String?
    suspend fun write(encoded: String)
}

/** Common refresh, retry, concurrency, and cache coordination for chart market discovery. */
class ChartDirectoryEngine(
    private val cache: ChartDirectoryCache,
    private val isoCountries: Set<String>,
    private val fetchDirectory: suspend () -> String,
    private val checkChart: suspend (ChartMarket, Boolean) -> Unit,
    private val now: () -> Long,
    private val wait: suspend (Long) -> Unit = { delay(it) },
    private val onCacheWriteFailure: (Exception) -> Unit = {},
    private val onRefreshFailure: (Exception) -> Unit = {},
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshLock = Mutex()
    private val chartRequests = Semaphore(2)
    private val mutableState = MutableStateFlow(ChartDirectoryState())
    val state: StateFlow<ChartDirectoryState> = mutableState.asStateFlow()

    private var loadedDisk = false
    private var checkedAt = 0L
    private var retryAt = 0L

    suspend fun refresh(force: Boolean = false) = refreshLock.withLock {
        loadCachedDirectory()
        val refreshedAt = now()
        if (!force && (refreshedAt in checkedAt until checkedAt + DIRECTORY_TTL_MILLIS || refreshedAt < retryAt)) {
            return@withLock
        }

        mutableState.value = mutableState.value.copy(refreshing = true, refreshFailed = false)
        try {
            var codes: List<String>? = null
            var failure: Exception? = null
            repeat(2) { attempt ->
                if (codes == null) {
                    try {
                        codes = ChartDirectoryPolicy.parseSource(fetchDirectory(), isoCountries)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        failure = error
                        if (attempt == 0) wait(RETRY_DELAY_MILLIS)
                    }
                }
            }
            val fresh = checkNotNull(codes) { failure?.message ?: "Missing chart directory" }
            try {
                cache.write(json.encodeToString(CachedChartDirectory(fresh, refreshedAt)))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                runCatching { onCacheWriteFailure(error) }
            }
            checkedAt = refreshedAt
            retryAt = 0L
            mutableState.value = ChartDirectoryState(fresh.map(::ChartMarket), hasSourceCatalog = true)
        } catch (cancelled: CancellationException) {
            mutableState.value = mutableState.value.copy(refreshing = false)
            throw cancelled
        } catch (error: Exception) {
            retryAt = refreshedAt + FAILURE_RETRY_MILLIS
            mutableState.value = mutableState.value.copy(refreshing = false, refreshFailed = true)
            runCatching { onRefreshFailure(error) }
        }
    }

    suspend fun checkMarket(market: ChartMarket, force: Boolean = false) {
        chartRequests.withPermit { checkChart(market, force) }
    }

    private suspend fun loadCachedDirectory() {
        if (loadedDisk) return
        loadedDisk = true
        val cached = try {
            val encoded = cache.read() ?: return
            json.decodeFromString<CachedChartDirectory>(encoded)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return
        }
        cached.takeIf {
            ChartDirectoryPolicy.validCodes(it.codes, isoCountries) && it.savedAt >= 0
        }?.let { cached ->
            checkedAt = cached.savedAt
            mutableState.value = ChartDirectoryState(cached.codes.map(::ChartMarket), hasSourceCatalog = true)
        }
    }

    private companion object {
        const val DIRECTORY_TTL_MILLIS = 24 * 60 * 60_000L
        const val RETRY_DELAY_MILLIS = 500L
        const val FAILURE_RETRY_MILLIS = 5 * 60_000L
    }
}
