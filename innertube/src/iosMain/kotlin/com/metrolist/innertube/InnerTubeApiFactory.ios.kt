package com.metrolist.innertube

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.io.IOException

private class DarwinInnerTubeApi : InnerTubeApi(
    httpClient = HttpClient(Darwin) {
        configureInnerTubeCommonClient()
    },
    shouldRetryRequest = { it is IOException },
    onRetry = {},
)

actual fun createInnerTubeApi(): InnerTubeApi = DarwinInnerTubeApi()
