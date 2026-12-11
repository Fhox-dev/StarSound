package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import java.util.logging.Logger

internal actual val kizzyWebSocketEngine: HttpClientEngineFactory<*> = CIO
actual val defaultDiscordClientIdentity = DiscordClientIdentity(
    os = System.getProperty("os.name", "Desktop").let { systemName ->
        when {
            systemName.startsWith("Windows", ignoreCase = true) -> "Windows"
            systemName.contains("mac", ignoreCase = true) -> "Mac OS X"
            systemName.contains("linux", ignoreCase = true) -> "Linux"
            else -> "Desktop"
        }
    },
    browser = "Iride Desktop",
    device = "Desktop Device",
    userAgent = "Iride/1.0 (Desktop; Discord RPC)",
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
