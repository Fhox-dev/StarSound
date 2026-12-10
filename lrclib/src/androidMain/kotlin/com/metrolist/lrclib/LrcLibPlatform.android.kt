package com.metrolist.lrclib

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val lrcLibHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp

internal actual val lrcLibConnectTimeoutMillis: Long? = 10_000
