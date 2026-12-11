package com.metrolist.music.utils

import kotlinx.coroutines.CoroutineDispatcher

internal expect fun readGenreProviderFile(directory: String, fileName: String): String?
internal expect fun writeGenreProviderFile(directory: String, fileName: String, contents: String): Boolean
internal expect fun genreProviderCurrentTimeMillis(): Long
internal expect fun logGenreProviderError(message: String, error: Throwable?)
internal expect val genreProviderIoDispatcher: CoroutineDispatcher
