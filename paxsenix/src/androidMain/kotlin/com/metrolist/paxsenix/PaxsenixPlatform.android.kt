package com.metrolist.paxsenix

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val paxsenixHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
internal actual val paxsenixConnectTimeoutMillis: Long? = 10_000
internal actual val paxsenixPlatformName: String = "Android"
