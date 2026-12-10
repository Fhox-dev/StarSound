package com.metrolist.lastfm

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val lastFmHttpClientEngine: HttpClientEngineFactory<*> = Darwin
