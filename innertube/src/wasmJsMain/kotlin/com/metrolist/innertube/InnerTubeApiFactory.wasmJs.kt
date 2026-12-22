package com.metrolist.innertube

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import kotlinx.io.IOException

private class BrowserInnerTubeApi : InnerTubeApi(
    httpClient = HttpClient(Js) {
        configureInnerTubeCommonClient()
    },
    shouldRetryRequest = { it is IOException },
    onRetry = {},
)

actual fun createInnerTubeApi(): InnerTubeApi = BrowserInnerTubeApi()
