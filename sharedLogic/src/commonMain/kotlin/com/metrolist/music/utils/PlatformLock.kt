package com.metrolist.music.utils

/** Synchronous lock used for small process-level state transitions. */
expect class PlatformLock() {
    fun <T> withLock(block: () -> T): T
}
