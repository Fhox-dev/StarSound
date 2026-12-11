package com.metrolist.music.lyrics

internal actual val lyricsPlusConnectTimeoutMillis: Long? = null

internal actual fun logLyricsPlusFailure(url: String, error: Throwable) {
    println("D/LyricsPlus: Failed to fetch from $url: ${error.message}")
}
