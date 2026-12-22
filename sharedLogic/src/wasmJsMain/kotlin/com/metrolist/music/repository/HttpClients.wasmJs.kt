package com.metrolist.music.repository

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js

internal actual val catalogHttpClientEngine: HttpClientEngineFactory<*> = Js
internal actual val globalTop50HttpClientEngine: HttpClientEngineFactory<*> = Js
