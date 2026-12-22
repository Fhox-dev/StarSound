package com.metrolist.music.utils

import kotlinx.browser.localStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val genreProviderIoDispatcher: CoroutineDispatcher = Dispatchers.Default

private fun key(directory: String, fileName: String): String =
    "iride.genre-provider:$directory/$fileName"

internal actual fun readGenreProviderFile(directory: String, fileName: String): String? =
    runCatching { localStorage.getItem(key(directory, fileName)) }.getOrNull()

internal actual fun writeGenreProviderFile(directory: String, fileName: String, contents: String): Boolean =
    runCatching { localStorage.setItem(key(directory, fileName), contents) }.isSuccess

internal actual fun genreProviderCurrentTimeMillis(): Long =
    kotlin.time.Clock.System.now().toEpochMilliseconds()

internal actual fun logGenreProviderError(message: String, error: Throwable?) {
    println("GenreProvider: $message${error?.message?.let { ": $it" }.orEmpty()}")
}
