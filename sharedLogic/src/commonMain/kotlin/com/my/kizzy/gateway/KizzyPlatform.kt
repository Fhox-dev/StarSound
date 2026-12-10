package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val kizzyWebSocketEngine: HttpClientEngineFactory<*>

internal expect fun logKizzyInfo(message: String)
internal expect fun logKizzyWarning(message: String)
internal expect fun logKizzyError(message: String)
