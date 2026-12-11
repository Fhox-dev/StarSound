package com.metrolist.music.lyrics

import timber.log.Timber

internal actual val lyricsPlusConnectTimeoutMillis: Long? = 4_000

internal actual fun logLyricsPlusFailure(url: String, error: Throwable) {
    Timber.tag("LyricsPlus").d(error, "Failed to fetch from %s", url)
}
