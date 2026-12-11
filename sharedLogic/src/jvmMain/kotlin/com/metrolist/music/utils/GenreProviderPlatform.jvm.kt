package com.metrolist.music.utils

import java.io.File
import java.util.logging.Level
import java.util.logging.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

private val genreProviderLogger = Logger.getLogger("GenreProvider")
internal actual val genreProviderIoDispatcher: CoroutineDispatcher = Dispatchers.IO

internal actual fun readGenreProviderFile(directory: String, fileName: String): String? =
    File(directory, fileName).takeIf(File::exists)?.readText()

internal actual fun writeGenreProviderFile(directory: String, fileName: String, contents: String): Boolean {
    File(directory, fileName).writeText(contents)
    return true
}

internal actual fun genreProviderCurrentTimeMillis(): Long = System.currentTimeMillis()

internal actual fun logGenreProviderError(message: String, error: Throwable?) {
    if (error == null) genreProviderLogger.fine(message) else genreProviderLogger.log(Level.FINE, message, error)
}
