package com.metrolist.music.repository

import android.content.Context
import android.util.AtomicFile
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.data.remote.ChartBackendPolicy
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.data.remote.DailyChartSearchPolicy
import com.metrolist.music.db.entities.Playlist
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class CachedChartSong(val song: SongItem, val savedAt: Long)

@Singleton
class DailyChartRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val savedPlaylists: SavedChartPlaylistRepository,
) {
    private val directory = File(context.filesDir, "daily_charts")
    private val songDirectory = File(context.cacheDir, "daily_chart_tracks")
    private val json = Json { ignoreUnknownKeys = true }
    private val client = createCatalogHttpClient()
    private val chartEngine = DailyChartEngine(
        cache = object : DailyChartCache {
            override suspend fun readAll(): List<CachedDailyChart> = directory.listFiles().orEmpty()
                .filter { it.name.matches(Regex("(?:global|[a-z]{2})\\.json")) }
                .mapNotNull { file ->
                    this@DailyChartRepository.read<DailyChart>(file)?.let {
                        CachedDailyChart(file.nameWithoutExtension, it)
                    }
                }

            override suspend fun read(market: ChartMarket): DailyChart? =
                this@DailyChartRepository.read(File(directory, "${market.code}.json"))

            override suspend fun write(chart: DailyChart) {
                this@DailyChartRepository.write(File(directory, "${chart.marketCode}.json"), chart)
            }
        },
        fetchChart = { market ->
            val response = client.get(market.url)
            com.metrolist.music.repository.ChartFetchResponse(
                statusCode = response.status.value,
                body = if (response.status.value == 200) response.bodyAsText() else null,
            )
        },
        now = System::currentTimeMillis,
        synchronizeSaved = ::synchronizeSaved,
        onCacheWriteFailure = { error, _ -> Timber.w(error, "Could not cache daily chart") },
        onRefreshFailure = { error, market -> Timber.w(error, "Daily chart refresh failed: %s", market.code) },
        onSavedSyncFailure = { error, _ -> Timber.w(error, "Could not update saved chart playlist") },
    )
    private val trackLocks = Array(64) { Mutex() }
    private fun trackLock(id: String): Mutex = trackLocks[(id.hashCode() and Int.MAX_VALUE) % trackLocks.size]
    private val requests = Semaphore(8)
    private val mutableTracks = MutableStateFlow<Map<String, ChartTrackState>>(emptyMap())
    val charts: StateFlow<Map<String, ChartState>> get() = chartEngine.charts
    val tracks: StateFlow<Map<String, ChartTrackState>> = mutableTracks.asStateFlow()

    suspend fun loadCachedCharts() = withContext(Dispatchers.IO) {
        chartEngine.loadCachedCharts()
    }

    suspend fun refresh(market: ChartMarket, force: Boolean = false) = withContext(Dispatchers.IO) {
        chartEngine.refresh(market, force)
    }

    /** Both detail and Library follow the source's UTC day, including across midnight. */
    suspend fun watchCharts(markets: Set<ChartMarket>) {
        if (markets.isEmpty()) return
        while (true) {
            for (market in markets) refresh(market)
            val now = System.currentTimeMillis()
            val untilTomorrow = ChartBackendPolicy.millisUntilNextDay(now)
            val retry = markets.any { market ->
                val state = charts.value[market.code]
                state?.sourceMissing != true && (state?.refreshFailed == true ||
                    state?.chart?.let { ChartBackendPolicy.needsRefresh(it.checkedAt, now) } != false)
            }
            delay(if (retry) minOf(untilTomorrow, DailyChartEngine.FAILURE_RETRY_MILLIS) else untilTomorrow)
        }
    }

    /** Publish local rows immediately. Only bookmark changes restart the refresh loop. */
    fun withChartUpdates(source: Flow<List<Playlist>>): Flow<List<Playlist>> = channelFlow {
        val markets = MutableStateFlow(emptySet<ChartMarket>())
        val refreshJob = launch {
            markets.collectLatest { saved -> watchCharts(saved) }
        }
        source.collect { rows ->
            send(rows)
            markets.value = rows.mapNotNull { ChartPlaylistIdentity.market(it.id) }.toSet()
        }
        refreshJob.cancel()
    }

    suspend fun resolve(
        track: ChartTrack,
        retry: Boolean = false,
        cacheOnly: Boolean = false,
    ): SongItem? = withContext(Dispatchers.IO) {
        require(track.spotifyId.matches(Regex("[A-Za-z0-9]{22}")))
        trackLock(track.spotifyId).withLock {
            val now = System.currentTimeMillis()
            val previous = mutableTracks.value[track.spotifyId]
            previous?.freshSong(now)?.let { return@withLock it }
            if (!cacheOnly && !retry && previous != null && previous.status != ChartTrackStatus.LOADING &&
                now - previous.checkedAt < 60_000) {
                if (previous.status == ChartTrackStatus.FAILED) error("Track search temporarily unavailable")
                return@withLock null
            }
            val file = File(songDirectory, "${track.spotifyId}.json")
            val saved = read<CachedChartSong>(file)?.takeIf {
                now - it.savedAt in 0..30L * 86_400_000 &&
                    DailyChartSearchPolicy.match(track, listOf(it.song)) != null
            }
            if (saved != null) {
                publish(track, ChartTrackState(ChartTrackStatus.READY, saved.song, saved.savedAt))
                saveResolved(track, saved.song)
                return@withLock saved.song
            }
            if (cacheOnly) return@withLock null
            publish(track, ChartTrackState(ChartTrackStatus.LOADING))
            try {
                val song = findSong(track)
                publish(track, ChartTrackState(if (song == null) ChartTrackStatus.UNAVAILABLE else ChartTrackStatus.READY, song))
                if (song != null) {
                    try {
                        write(file, CachedChartSong(song, now))
                    } catch (error: Exception) {
                        Timber.w(error, "Could not cache chart track")
                    }
                }
                if (song != null) saveResolved(track, song)
                song
            } catch (error: TimeoutCancellationException) {
                publish(track, ChartTrackState(ChartTrackStatus.FAILED))
                throw IllegalStateException("Chart track search timed out", error)
            } catch (error: CancellationException) {
                mutableTracks.update { it - track.spotifyId }
                throw error
            } catch (error: Exception) {
                publish(track, ChartTrackState(ChartTrackStatus.FAILED))
                throw error
            }
        }
    }

    private suspend fun findSong(track: ChartTrack): SongItem? {
        var failure: Exception? = null
        var consecutiveFailures = 0
        suspend fun lookup(block: suspend () -> List<SongItem>): List<SongItem> {
            if (consecutiveFailures >= 2) throw checkNotNull(failure)
            return try {
                requests.withPermit {
                    val results = withTimeout(8_000) { block() }
                    consecutiveFailures = 0
                    results
                }
            } catch (error: TimeoutCancellationException) {
                consecutiveFailures++
                failure = error
                emptyList()
            } catch (cancelled: CancellationException) {
                // A cancelled HTTP call can leave the row's parent scope active.
                currentCoroutineContext().ensureActive()
                consecutiveFailures++
                failure = IllegalStateException("Chart search request interrupted", cancelled)
                emptyList()
            } catch (error: Exception) {
                consecutiveFailures++
                failure = error
                emptyList()
            }
        }
        val match = DailyChartSearchPolicy.findSong(
            track,
            songs = { query ->
                lookup {
                    YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                        .getOrThrow().items.filterIsInstance<SongItem>()
                }
            },
            summary = { query ->
                lookup {
                    YouTube.searchSummary(query).getOrThrow().summaries
                        .flatMap { it.items }.filterIsInstance<SongItem>()
                }
            },
            suggestions = { query ->
                lookup {
                    YouTube.searchSuggestions(query).getOrThrow().recommendedItems.filterIsInstance<SongItem>()
                }
            },
        )
        if (match == null) failure?.let { throw it }
        return match
    }

    private fun publish(track: ChartTrack, state: ChartTrackState) {
        mutableTracks.update {
            val updated = it + (track.spotifyId to state)
            if (updated.size <= 1_000) updated
            else updated.entries.sortedByDescending { entry -> entry.value.checkedAt }
                .take(1_000).associate { entry -> entry.toPair() }
        }
    }

    private suspend fun synchronizeSaved(chart: DailyChart) {
        savedPlaylists.synchronize(
            chart,
            mutableTracks.value.mapNotNull { (id, state) -> state.song?.let { id to it } }.toMap(),
        )
    }

    private suspend fun saveResolved(track: ChartTrack, song: SongItem) {
        try {
            savedPlaylists.resolved(track, song, chartEngine.charts.value.values.mapNotNull { it.chart })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.w(error, "Could not save resolved chart song")
        }
    }

    private inline fun <reified T> read(file: File): T? = try {
        AtomicFile(file).openRead().bufferedReader().use { json.decodeFromString<T>(it.readText()) }
    } catch (_: Exception) { null }

    private inline fun <reified T> write(file: File, value: T) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(json.encodeToString(value).toByteArray(Charsets.UTF_8))
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            atomic.failWrite(stream)
            throw error
        }
    }

    companion object {
        fun needsRefresh(checkedAt: Long, now: Long): Boolean = ChartBackendPolicy.needsRefresh(checkedAt, now)
    }
}
