package com.metrolist.shazamkit

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val shazamHttpClientEngine: HttpClientEngineFactory<*> = Darwin

internal actual val shazamCoroutineDispatcher: CoroutineDispatcher = Dispatchers.Default
