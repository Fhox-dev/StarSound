package com.my.kizzy.rpc

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val kizzyRpcHttpClientEngine: HttpClientEngineFactory<*>
