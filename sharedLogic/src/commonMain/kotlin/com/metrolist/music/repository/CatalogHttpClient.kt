package com.metrolist.music.repository

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/** Platform engine and timeout policy for fetching the shared chart-market catalog. */
fun createCatalogHttpClient(): HttpClient = HttpClient(catalogHttpClientEngine) {
    install(HttpTimeout) {
        requestTimeoutMillis = 12_000
        connectTimeoutMillis = 5_000
        socketTimeoutMillis = 12_000
    }
}

internal expect val catalogHttpClientEngine: io.ktor.client.engine.HttpClientEngineFactory<*>
