package com.metrolist.shazamkit

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val shazamHttpClientEngine: HttpClientEngineFactory<*> = CIO

internal actual val shazamCoroutineDispatcher: CoroutineDispatcher = Dispatchers.IO
