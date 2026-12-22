package com.metrolist.music.repository

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val globalTop50HttpClientEngine: HttpClientEngineFactory<*> = CIO
