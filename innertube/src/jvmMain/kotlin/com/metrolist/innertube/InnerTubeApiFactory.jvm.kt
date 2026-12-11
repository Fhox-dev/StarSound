package com.metrolist.innertube

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import kotlinx.io.IOException

private class CioInnerTubeApi : InnerTubeApi(
    httpClient = HttpClient(CIO) {
        configureInnerTubeCommonClient()
    },
    shouldRetryRequest = { it is IOException },
    onRetry = {},
)

actual fun createInnerTubeApi(): InnerTubeApi = CioInnerTubeApi()
