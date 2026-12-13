/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Keeps the existing DataStore JSON shape and malformed-value fallback in shared logic. */
object FavoriteSnapshotCodec {
    fun encode(snapshot: FavoriteSnapshot): String = Json.encodeToString(snapshot)

    fun decode(raw: String?): FavoriteSnapshot = raw?.let {
        runCatching { Json.decodeFromString<FavoriteSnapshot>(it) }.getOrNull()
    } ?: FavoriteSnapshot()
}
