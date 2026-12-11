/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.lyrics

import android.content.Context
import com.metrolist.music.constants.EnableLyricsPlus
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.get

object LyricsPlusProvider : LyricsProvider {
    override val name = "LyricsPlus"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableLyricsPlus] ?: false

    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = runCatching {
        val lrc = LyricsPlusClient.getLyrics(title, artist, duration, album)
        if (lrc.isNullOrBlank()) {
            throw IllegalStateException("Lyrics unavailable")
        }
        lrc
    }

    override suspend fun getAllLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
        callback: (String) -> Unit,
    ) {
        getLyrics(context, id, title, artist, duration, album)
            .onSuccess { lrcString -> callback(lrcString) }
    }
}
