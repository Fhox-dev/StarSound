package com.metrolist.music.betterlyrics

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory
import timber.log.Timber

internal actual val lyricsHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
internal actual val lyricsConnectTimeoutMillis: Long? = 10_000

internal actual fun logLyricsDebug(tag: String, message: String) {
    Timber.tag(tag).d(message)
}

internal actual fun logLyricsWarning(tag: String, message: String, error: Throwable?) {
    if (error == null) Timber.tag(tag).w(message) else Timber.tag(tag).w(error, message)
}

internal actual fun logLyricsError(tag: String, message: String, error: Throwable) {
    Timber.tag(tag).e(error, message)
}
