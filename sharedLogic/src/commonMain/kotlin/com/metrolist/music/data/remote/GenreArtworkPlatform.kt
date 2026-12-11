package com.metrolist.music.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout

internal expect val genreArtworkHttpClientEngine: HttpClientEngineFactory<*>
internal expect val genreArtworkConnectTimeoutMillis: Long?

internal fun createGenreArtworkHttpClient(): HttpClient {
    val connectTimeout = genreArtworkConnectTimeoutMillis
    return HttpClient(genreArtworkHttpClientEngine) {
        install(HttpTimeout) {
            requestTimeoutMillis = 10_000
            if (connectTimeout != null) connectTimeoutMillis = connectTimeout
        }
    }
}
