package com.metrolist.music.repository

import android.content.Context
import android.util.AtomicFile
import com.metrolist.innertube.OfflineAwareOkHttp
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartMarkets
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber

/** Android adapters for atomic storage, OkHttp policy, country locale, and daily-chart fetches. */
@Singleton
class ChartDirectoryRepository @Inject constructor(
    @ApplicationContext context: Context,
    dailyCharts: DailyChartRepository,
) {
    private val cache = AtomicFile(File(context.filesDir, "daily_charts/directory.json"))
    private val client = HttpClient(OfflineAwareOkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 12_000
            connectTimeoutMillis = 5_000
            socketTimeoutMillis = 12_000
        }
    }
    private val engine = ChartDirectoryEngine(
        cache = object : ChartDirectoryCache {
            override suspend fun read(): String? = runCatching {
                cache.openRead().bufferedReader().use { it.readText() }
            }.getOrNull()

            override suspend fun write(encoded: String) {
                cache.baseFile.parentFile?.mkdirs()
                val stream = cache.startWrite()
                try {
                    stream.write(encoded.toByteArray(Charsets.UTF_8))
                    cache.finishWrite(stream)
                } catch (error: Exception) {
                    cache.failWrite(stream)
                    throw error
                }
            }
        },
        isoCountries = isoCountries,
        fetchDirectory = {
            val response = client.get(SOURCE_URL)
            check(response.status.value == 200) { "Chart directory HTTP ${response.status.value}" }
            response.bodyAsText()
        },
        checkChart = { market, force -> dailyCharts.refresh(market, force) },
        now = System::currentTimeMillis,
        onCacheWriteFailure = { error -> Timber.w(error, "Could not cache chart directory") },
        onRefreshFailure = { error -> Timber.w(error, "Chart directory refresh failed") },
    )

    val state: StateFlow<ChartDirectoryState> get() = engine.state

    suspend fun refresh(force: Boolean = false) = withContext(Dispatchers.IO) {
        engine.refresh(force)
    }

    /** Only cards entering the viewport request a chart; directory browsing never fetches every country. */
    suspend fun checkMarket(market: ChartMarket, force: Boolean = false) =
        engine.checkMarket(market, force)

    companion object {
        const val SOURCE_URL = ChartMarkets.INDEX_URL

        internal fun parseSource(html: String): List<String> =
            ChartDirectoryPolicy.parseSource(html, isoCountries)

        private val isoCountries = Locale.getISOCountries().map { it.lowercase(Locale.ROOT) }.toSet()
    }
}
