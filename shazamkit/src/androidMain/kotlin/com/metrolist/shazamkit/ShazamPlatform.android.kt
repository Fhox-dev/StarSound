package com.metrolist.shazamkit

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val shazamHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp

internal actual val shazamCoroutineDispatcher: CoroutineDispatcher = Dispatchers.IO
