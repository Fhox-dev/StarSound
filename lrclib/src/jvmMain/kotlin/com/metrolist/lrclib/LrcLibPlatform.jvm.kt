package com.metrolist.lrclib

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val lrcLibHttpClientEngine: HttpClientEngineFactory<*> = CIO

internal actual val lrcLibConnectTimeoutMillis: Long? = 10_000
