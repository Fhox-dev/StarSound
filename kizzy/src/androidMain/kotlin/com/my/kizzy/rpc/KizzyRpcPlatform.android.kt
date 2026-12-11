package com.my.kizzy.rpc

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val kizzyRpcHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
