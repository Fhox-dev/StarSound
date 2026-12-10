package com.metrolist.music.betterlyrics

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.cio.CIO
import java.util.logging.Level
import java.util.logging.Logger

internal actual val lyricsHttpClientEngine: HttpClientEngineFactory<*> = CIO
internal actual val lyricsConnectTimeoutMillis: Long? = 10_000

private fun logger(tag: String) = Logger.getLogger(tag)

internal actual fun logLyricsDebug(tag: String, message: String) {
    logger(tag).fine(message)
}

internal actual fun logLyricsWarning(tag: String, message: String, error: Throwable?) {
    if (error == null) logger(tag).warning(message) else logger(tag).log(Level.WARNING, message, error)
}

internal actual fun logLyricsError(tag: String, message: String, error: Throwable) {
    logger(tag).log(Level.SEVERE, message, error)
}
