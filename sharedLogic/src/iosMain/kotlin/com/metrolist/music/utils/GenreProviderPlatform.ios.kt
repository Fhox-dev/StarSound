package com.metrolist.music.utils

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

internal actual val genreProviderIoDispatcher: CoroutineDispatcher = Dispatchers.Default

private fun genreProviderPath(directory: String, fileName: String): Path = "$directory/$fileName".toPath()

internal actual fun readGenreProviderFile(directory: String, fileName: String): String? {
    val path = genreProviderPath(directory, fileName)
    if (!FileSystem.SYSTEM.exists(path)) return null
    return FileSystem.SYSTEM.read(path) { readUtf8() }
}

internal actual fun writeGenreProviderFile(directory: String, fileName: String, contents: String): Boolean {
    FileSystem.SYSTEM.write(genreProviderPath(directory, fileName)) { writeUtf8(contents) }
    return true
}

internal actual fun genreProviderCurrentTimeMillis(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()

internal actual fun logGenreProviderError(message: String, error: Throwable?) {
    println("GenreProvider: $message${error?.message?.let { ": $it" }.orEmpty()}")
}
