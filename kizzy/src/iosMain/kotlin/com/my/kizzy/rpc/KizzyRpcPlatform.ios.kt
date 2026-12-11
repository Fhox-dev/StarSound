package com.my.kizzy.rpc

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val kizzyRpcHttpClientEngine: HttpClientEngineFactory<*> = Darwin
