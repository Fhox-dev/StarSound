package com.metrolist.paxsenix

import android.content.Context
import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Android entry point that retains the existing HTTP engine and public API. */
object Paxsenix {
    @Volatile
    private var client: PaxsenixLyricsClient? = null

    private var appVersion: String = "Unknown"

    fun init(context: Context) {
        if (client != null) return
        synchronized(this) {
            if (client != null) return
            appVersion = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
            } catch (_: Exception) {
                "Unknown"
            }

            val httpClient = HttpClient(OfflineAwareOkHttp) {
                install(HttpTimeout) {
                    requestTimeoutMillis = 15000
                    connectTimeoutMillis = 10000
                }
                install(ContentNegotiation) {
                    json(Json { isLenient = true; ignoreUnknownKeys = true })
                }
                defaultRequest {
                    url("https://lyrics.paxsenix.org")
                    header("User-Agent", "Iride/$appVersion (Android; lyrics-client)")
                }
                expectSuccess = false
            }
            client = PaxsenixLyricsClient(httpClient)
        }
    }

    private val lyricsClient: PaxsenixLyricsClient
        get() = client ?: throw IllegalStateException("Paxsenix.init() must be called first")

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
    ): Result<String> = lyricsClient.getLyrics(title, artist, duration, album)

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        callback: (String) -> Unit,
    ) = lyricsClient.getAllLyrics(title, artist, duration, album, callback)
}
