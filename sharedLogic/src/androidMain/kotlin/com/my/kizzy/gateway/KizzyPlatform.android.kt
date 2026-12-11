package com.my.kizzy.gateway

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory
import java.util.logging.Logger

internal actual val kizzyWebSocketEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
actual val defaultDiscordClientIdentity = DiscordClientIdentity(
    os = "Android",
    browser = "Discord Android",
    device = "Generic Android Device",
    userAgent = "Discord-Android/314013;RNA",
)

private val logger = Logger.getLogger("com.my.kizzy.gateway.DiscordWebSocket")

internal actual fun logKizzyInfo(message: String) {
    logger.info(message)
}

internal actual fun logKizzyWarning(message: String) {
    logger.warning(message)
}

internal actual fun logKizzyError(message: String) {
    logger.severe(message)
}
