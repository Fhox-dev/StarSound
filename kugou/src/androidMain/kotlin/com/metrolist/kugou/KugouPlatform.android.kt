package com.metrolist.kugou

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val kugouHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp

internal actual val kugouConnectTimeoutMillis: Long? = 10_000
