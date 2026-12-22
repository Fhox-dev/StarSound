package com.metrolist.music.repository

import com.fleeksoft.ksoup.Ksoup
import com.metrolist.innertube.models.SongItem
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import com.metrolist.music.utils.sharedIoDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Shared Kworb fetch and YouTube Music matching used by the global chart screen. */
class GlobalTop50Service(
    private val resolveSong: suspend (artist: String, title: String) -> SongItem?,
    private val client: HttpClient = createGlobalTop50HttpClient(),
    private val log: (String, Throwable?) -> Unit = { _, _ -> },
) {
    suspend fun fetchGlobalTop50(): List<Pair<String, String>> = withContext(sharedIoDispatcher) {
        try {
            val html = client.get(KWORB_URL) {
                header(
                    HttpHeaders.UserAgent,
                    USER_AGENT,
                )
            }.bodyAsText()
            Ksoup.parse(html).select("table tbody tr").take(50).mapNotNull { row ->
                val textCell = row.select("td.text a").firstOrNull()?.text()
                if (textCell != null && textCell.contains(" - ")) {
                    val parts = textCell.split(" - ", limit = 2)
                    parts[0].trim() to parts[1].trim()
                } else {
                    null
                }
            }
        } catch (error: Exception) {
            log("GlobalTop50: Error fetching Kworb", error)
            emptyList()
        }
    }

    suspend fun searchOnYouTubeMusic(artist: String, title: String): SongItem? {
        val query = "$artist - $title"
        log("GlobalTop50: Searching YT for $query", null)
        return resolveSong(artist, title)
    }

    suspend fun fetchAndSearchGlobalTop50(): List<SongItem> = coroutineScope {
        fetchGlobalTop50().map { (artist, title) ->
            async(sharedIoDispatcher) { searchOnYouTubeMusic(artist, title) }
        }.mapNotNull { it.await() }
    }

    private companion object {
        const val KWORB_URL = "https://kworb.net/spotify/country/global_daily.html"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}

private fun createGlobalTop50HttpClient(): HttpClient = HttpClient(globalTop50HttpClientEngine) {
    expectSuccess = true
    install(HttpTimeout) {
        requestTimeoutMillis = 10_000
        connectTimeoutMillis = 10_000
        socketTimeoutMillis = 10_000
    }
}

internal expect val globalTop50HttpClientEngine: io.ktor.client.engine.HttpClientEngineFactory<*>
