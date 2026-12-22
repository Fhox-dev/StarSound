package com.metrolist.music.utils

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

internal actual val sharedIoDispatcher: CoroutineDispatcher = Dispatchers.Default
