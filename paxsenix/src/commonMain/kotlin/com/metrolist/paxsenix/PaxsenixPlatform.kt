package com.metrolist.paxsenix

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val paxsenixHttpClientEngine: HttpClientEngineFactory<*>
internal expect val paxsenixConnectTimeoutMillis: Long?
internal expect val paxsenixPlatformName: String
