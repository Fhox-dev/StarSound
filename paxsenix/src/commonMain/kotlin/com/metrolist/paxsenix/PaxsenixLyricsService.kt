package com.metrolist.paxsenix

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Shared Paxsenix service; platform entry points provide version and HTTP engine. */
class PaxsenixLyricsService(appVersion: String = "Unknown") {
    private val httpClient = HttpClient(paxsenixHttpClientEngine) {
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = paxsenixConnectTimeoutMillis
        }
        install(ContentNegotiation) {
            json(Json { isLenient = true; ignoreUnknownKeys = true })
        }
        defaultRequest {
            url("https://lyrics.paxsenix.org")
            header("User-Agent", "Iride/$appVersion (${paxsenixPlatformName}; lyrics-client)")
        }
        expectSuccess = false
    }

    private val lyricsClient = PaxsenixLyricsClient(httpClient)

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

    fun close() = httpClient.close()
}
