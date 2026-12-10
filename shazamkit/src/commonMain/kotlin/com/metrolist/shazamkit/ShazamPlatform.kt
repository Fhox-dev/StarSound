package com.metrolist.shazamkit

import io.ktor.client.engine.HttpClientEngineFactory
import kotlinx.coroutines.CoroutineDispatcher

internal expect val shazamHttpClientEngine: HttpClientEngineFactory<*>

internal expect val shazamCoroutineDispatcher: CoroutineDispatcher
