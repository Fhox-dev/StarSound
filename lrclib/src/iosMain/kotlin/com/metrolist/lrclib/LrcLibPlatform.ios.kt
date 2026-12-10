package com.metrolist.lrclib

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val lrcLibHttpClientEngine: HttpClientEngineFactory<*> = Darwin

internal actual val lrcLibConnectTimeoutMillis: Long? = null
