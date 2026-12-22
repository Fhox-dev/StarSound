package com.metrolist.music.ui.component

import com.metrolist.music.utils.PlatformLock
import kotlin.time.TimeSource

/** A tile and its detail page share one artwork source while either remains visible. */
class ArtistArtworkPresentation(now: (() -> Long)? = null) {
    private data class Entry(val url: String, var users: Int, var expiresAt: Long)

    private val lock = PlatformLock()
    private val monotonicStart = TimeSource.Monotonic.markNow()
    private val clockNow = now ?: { monotonicStart.elapsedNow().inWholeNanoseconds }
    private val entries = linkedMapOf<String, Entry>()
    private val retention = 10_000_000_000L

    /** Promote a provisional fallback to the persisted choice, keeping visible surfaces in sync. */
    fun select(id: String, url: String): Unit = lock.withLock {
        if (touch(id)?.url == url) return@withLock
        entries[id] = Entry(url, 0, clockNow() + retention)
    }

    fun current(id: String): String? = lock.withLock { currentLocked(id) }

    fun choose(id: String, suggested: String?): String? = lock.withLock {
        currentLocked(id)?.let { current ->
            if (!current.contains(".mzstatic.com/")) return@withLock current
            entries.remove(id)
        }
        if (suggested == null) return@withLock null
        entries[id] = Entry(suggested, 0, clockNow() + retention)
        if (entries.size > 128) entries.entries.firstOrNull { it.value.users == 0 }?.let { entries.remove(it.key) }
        suggested
    }

    fun retain(id: String, url: String): Unit = lock.withLock {
        val entry = touch(id)
        if (entry?.url == url) entry.users++
        else if (entry == null || entry.users == 0) entries[id] = Entry(url, 1, clockNow() + retention)
    }

    fun release(id: String, url: String): Unit = lock.withLock {
        touch(id)?.takeIf { it.url == url }?.let {
            it.users = (it.users - 1).coerceAtLeast(0)
            it.expiresAt = clockNow() + retention
        }
    }

    private fun currentLocked(id: String): String? {
        val entry = touch(id) ?: return null
        if (entry.users == 0 && entry.expiresAt <= clockNow()) {
            entries.remove(id)
            return null
        }
        return entry.url
    }

    private fun touch(id: String): Entry? = entries.remove(id)?.also { entries[id] = it }
}
