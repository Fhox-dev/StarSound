package com.metrolist.music.eq.audio

import platform.Foundation.NSLock

internal actual class PlatformDouble actual constructor(initialValue: Double) {
    private val lock = NSLock()
    private var storedValue = initialValue

    actual var value: Double
        get() {
            lock.lock()
            return try { storedValue } finally { lock.unlock() }
        }
        set(newValue) {
            lock.lock()
            try { storedValue = newValue } finally { lock.unlock() }
        }
}