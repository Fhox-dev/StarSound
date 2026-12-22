package com.metrolist.music.repository

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val catalogHttpClientEngine: HttpClientEngineFactory<*> = Darwin
