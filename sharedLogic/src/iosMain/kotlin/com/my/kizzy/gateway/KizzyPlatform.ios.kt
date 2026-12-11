package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val kizzyWebSocketEngine: HttpClientEngineFactory<*> = Darwin
actual val defaultDiscordClientIdentity = DiscordClientIdentity(
    os = "iOS",
    browser = "Iride iOS",
    device = "iOS Device",
    userAgent = "Iride/1.0 (iOS; Discord RPC)",
)

internal actual fun logKizzyInfo(message: String) {
    println("I/DiscordWebSocket: $message")
}

internal actual fun logKizzyWarning(message: String) {
    println("W/DiscordWebSocket: $message")
}

internal actual fun logKizzyError(message: String) {
    println("E/DiscordWebSocket: $message")
}
