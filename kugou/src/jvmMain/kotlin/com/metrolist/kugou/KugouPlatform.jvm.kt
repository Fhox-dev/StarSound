package com.metrolist.kugou

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val kugouHttpClientEngine: HttpClientEngineFactory<*> = CIO

internal actual val kugouConnectTimeoutMillis: Long? = 10_000
