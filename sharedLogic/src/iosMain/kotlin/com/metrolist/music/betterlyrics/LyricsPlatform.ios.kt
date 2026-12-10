package com.metrolist.music.betterlyrics

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin

internal actual val lyricsHttpClientEngine: HttpClientEngineFactory<*> = Darwin
internal actual val lyricsConnectTimeoutMillis: Long? = null

internal actual fun logLyricsDebug(tag: String, message: String) {
    println("D/$tag: $message")
}

internal actual fun logLyricsWarning(tag: String, message: String, error: Throwable?) {
    println("W/$tag: $message${error?.message?.let { ": $it" }.orEmpty()}")
}

internal actual fun logLyricsError(tag: String, message: String, error: Throwable) {
    println("E/$tag: $message: ${error.message}")
}
