package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory

internal expect val kizzyWebSocketEngine: HttpClientEngineFactory<*>

data class DiscordClientIdentity(
    val os: String,
    val browser: String,
    val device: String,
    val userAgent: String,
)

expect val defaultDiscordClientIdentity: DiscordClientIdentity

internal expect fun logKizzyInfo(message: String)
internal expect fun logKizzyWarning(message: String)
internal expect fun logKizzyError(message: String)
