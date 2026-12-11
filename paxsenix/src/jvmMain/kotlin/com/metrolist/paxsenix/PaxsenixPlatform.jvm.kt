package com.metrolist.paxsenix

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val paxsenixHttpClientEngine: HttpClientEngineFactory<*> = CIO
internal actual val paxsenixConnectTimeoutMillis: Long? = 10_000
internal actual val paxsenixPlatformName: String = "Desktop"
