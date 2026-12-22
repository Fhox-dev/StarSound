package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.js.Js
import kotlinx.browser.window

internal actual val kizzyWebSocketEngine: HttpClientEngineFactory<*> = Js

actual val defaultDiscordClientIdentity: DiscordClientIdentity
    get() = DiscordClientIdentity(
        os = "Web",
        browser = "Browser",
        device = "Web Browser",
        userAgent = window.navigator.userAgent,
    )

internal actual fun logKizzyInfo(message: String) {
    println("I/Kizzy: $message")
}

internal actual fun logKizzyWarning(message: String) {
    println("W/Kizzy: $message")
}

internal actual fun logKizzyError(message: String) {
    println("E/Kizzy: $message")
}
