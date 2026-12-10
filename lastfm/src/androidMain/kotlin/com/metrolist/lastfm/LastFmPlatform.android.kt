package com.metrolist.lastfm

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val lastFmHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
