package com.metrolist.music.lyrics

import java.util.logging.Level
import java.util.logging.Logger

internal actual val lyricsPlusConnectTimeoutMillis: Long? = 4_000

internal actual fun logLyricsPlusFailure(url: String, error: Throwable) {
    Logger.getLogger("LyricsPlus").log(Level.FINE, "Failed to fetch from $url", error)
}
