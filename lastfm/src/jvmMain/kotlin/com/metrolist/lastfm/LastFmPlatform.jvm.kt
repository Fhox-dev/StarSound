package com.metrolist.lastfm

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val lastFmHttpClientEngine: HttpClientEngineFactory<*> = CIO
