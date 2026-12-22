package com.metrolist.music.repository

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory

internal actual val globalTop50HttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
