/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import android.content.Context
import com.metrolist.lastfm.LastFM

/** Android adapter for the shared genre lookup and cache policy. */
object GenreProvider {
    private val delegate = SharedGenreProvider(::fetchLastFmTags)

    fun init(context: Context) = delegate.init(context.filesDir.absolutePath)

    fun getSavedOrder(key: String): List<String>? = delegate.getSavedOrder(key)

    fun saveOrder(key: String, order: List<String>) = delegate.saveOrder(key, order)

    fun cachedGenres(songId: String): List<String>? = delegate.cachedGenres(songId)

    suspend fun getGenres(songId: String, title: String, artist: String?): List<String> =
        delegate.getGenres(songId, title, artist)

    private suspend fun fetchLastFmTags(artist: String, title: String): List<LastFmGenreTag> {
        if (!LastFM.isInitialized()) return emptyList()
        return LastFM.getTopTags(artist, title)
            .getOrNull()
            ?.toptags
            ?.tag
            .orEmpty()
            .map { LastFmGenreTag(it.name, it.count) }
    }
}
