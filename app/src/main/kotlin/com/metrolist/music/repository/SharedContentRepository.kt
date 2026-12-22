/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.repository

import com.metrolist.innertube.YouTube
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedContentRepository @Inject constructor() {
    private val store = MoodAndGenresStore()
    val moodAndGenres = store.items

    suspend fun fetchMoodAndGenres() {
        if (store.items.value != null) return
        YouTube.moodAndGenres().onSuccess {
            store.replace(it)
        }
    }
}
