package com.metrolist.paxsenix

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val paxsenixHttpClientEngine: HttpClientEngineFactory<*> = Darwin
internal actual val paxsenixConnectTimeoutMillis: Long? = null
internal actual val paxsenixPlatformName: String = "iOS"
