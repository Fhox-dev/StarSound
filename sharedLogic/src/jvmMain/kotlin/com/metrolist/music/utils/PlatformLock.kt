package com.metrolist.music.utils

actual class PlatformLock actual constructor() {
    private val guard = Any()

    actual fun <T> withLock(block: () -> T): T = synchronized(guard, block)
}
