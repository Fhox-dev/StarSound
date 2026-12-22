package com.metrolist.music.repository

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val catalogHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
