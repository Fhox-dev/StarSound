package com.metrolist.music.betterlyrics

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

internal expect val lyricsHttpClientEngine: HttpClientEngineFactory<*>
internal expect val lyricsConnectTimeoutMillis: Long?

internal expect fun logLyricsDebug(tag: String, message: String)
internal expect fun logLyricsWarning(tag: String, message: String, error: Throwable?)
internal expect fun logLyricsError(tag: String, message: String, error: Throwable)

internal fun createLyricsHttpClient(
    baseUrl: String,
    requestTimeoutMillis: Long,
    socketTimeoutMillis: Long,
): HttpClient {
    val connectTimeout = lyricsConnectTimeoutMillis
    return HttpClient(lyricsHttpClientEngine) {
        install(ContentNegotiation) {
            json(
                Json {
                    isLenient = true
                    ignoreUnknownKeys = true
                },
            )
        }

        install(HttpTimeout) {
            this.requestTimeoutMillis = requestTimeoutMillis
            this.socketTimeoutMillis = socketTimeoutMillis
            if (connectTimeout != null) this.connectTimeoutMillis = connectTimeout
        }

        defaultRequest {
            url(baseUrl)
            headers.append("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            headers.append("Accept", "application/json")
        }

        expectSuccess = false
    }
}
