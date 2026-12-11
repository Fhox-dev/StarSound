package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
internal fun HttpClientConfig<*>.configureInnerTubeCommonClient() {
    expectSuccess = true

    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
                encodeDefaults = true
            },
        )
    }

    install(ContentEncoding) {
        gzip(0.9F)
        deflate(0.8F)
    }

    install(HttpTimeout) {
        requestTimeoutMillis = 20000
        connectTimeoutMillis = 10000
        socketTimeoutMillis = 15000
    }

    defaultRequest {
        url(YouTubeClient.API_URL_YOUTUBE_MUSIC)
        header("Accept", "application/json")
        header("Accept-Language", "en-US,en;q=0.9")
        header("Cache-Control", "no-cache")
    }
}
