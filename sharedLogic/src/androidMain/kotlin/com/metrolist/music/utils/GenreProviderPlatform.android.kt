package com.metrolist.music.utils

import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import timber.log.Timber

internal actual val genreProviderIoDispatcher: CoroutineDispatcher = Dispatchers.IO

internal actual fun readGenreProviderFile(directory: String, fileName: String): String? =
    File(directory, fileName).takeIf(File::exists)?.readText()

internal actual fun writeGenreProviderFile(directory: String, fileName: String, contents: String): Boolean {
    File(directory, fileName).writeText(contents)
    return true
}

internal actual fun genreProviderCurrentTimeMillis(): Long = System.currentTimeMillis()

internal actual fun logGenreProviderError(message: String, error: Throwable?) {
    if (error == null) Timber.tag("GenreProvider").d(message) else Timber.tag("GenreProvider").d(error, message)
}
