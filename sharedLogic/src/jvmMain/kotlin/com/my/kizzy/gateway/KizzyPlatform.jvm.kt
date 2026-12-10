package com.my.kizzy.gateway

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import java.util.logging.Logger

internal actual val kizzyWebSocketEngine: HttpClientEngineFactory<*> = CIO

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
