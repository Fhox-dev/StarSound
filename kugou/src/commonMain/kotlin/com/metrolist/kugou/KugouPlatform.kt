package com.metrolist.kugou

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val kugouHttpClientEngine: HttpClientEngineFactory<*>

/** Darwin Ktor engine does not support a separate connect timeout; request timeout still applies. */
internal expect val kugouConnectTimeoutMillis: Long?
