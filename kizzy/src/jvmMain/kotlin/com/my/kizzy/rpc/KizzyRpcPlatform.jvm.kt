package com.my.kizzy.rpc

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO

internal actual val kizzyRpcHttpClientEngine: HttpClientEngineFactory<*> = CIO
