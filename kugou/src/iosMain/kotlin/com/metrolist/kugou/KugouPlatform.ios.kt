package com.metrolist.kugou

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val kugouHttpClientEngine: HttpClientEngineFactory<*> = Darwin

internal actual val kugouConnectTimeoutMillis: Long? = null
