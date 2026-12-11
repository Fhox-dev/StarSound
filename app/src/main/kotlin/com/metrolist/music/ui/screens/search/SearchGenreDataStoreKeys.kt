package com.metrolist.music.ui.screens.search

import androidx.datastore.preferences.core.stringPreferencesKey

/** Android DataStore keys remain platform-owned; stored preference names stay unchanged. */
internal object SearchGenreDataStoreKeys {
    val listeningScores = stringPreferencesKey("search_genre_listening_scores")
    val tapScores = stringPreferencesKey("search_genre_tap_scores")
}
