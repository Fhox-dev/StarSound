package com.metrolist.music.utils

/** Wasm UI state runs on the browser event thread; critical sections cannot interleave. */
actual class PlatformLock actual constructor() {
    actual fun <T> withLock(block: () -> T): T = block()
}
