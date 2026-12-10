package com.metrolist.lrclib

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val lrcLibHttpClientEngine: HttpClientEngineFactory<*>

/** Darwin Ktor engine does not support a separate connect timeout; request timeout still applies. */
internal expect val lrcLibConnectTimeoutMillis: Long?
