package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.music.data.remote.SearchGenreCardsEntryPoint
import com.metrolist.music.ui.component.irideBackgroundGrain
import dagger.hilt.android.EntryPointAccessors

internal fun LazyListScope.searchGenreGrid(onGenreClick: (SearchGenre) -> Unit) {
    SearchGenrePersonalization.featured.chunked(SearchGenreGridBlockSize).forEachIndexed { index, genres ->
        item(key = "search_genre_grid_$index") {
            SearchGenreGridBlock(genres, onGenreClick)
        }
    }
}

@Composable
private fun SearchGenreGridBlock(genres: List<SearchGenre>, onGenreClick: (SearchGenre) -> Unit) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) {
        EntryPointAccessors.fromApplication(context, SearchGenreCardsEntryPoint::class.java).searchGenreCards()
    }
    val artwork by repository.artwork.collectAsStateWithLifecycle()

    SharedSearchGenreGridBlock(
        genres = genres,
        artwork = artwork,
        onGenreClick = onGenreClick,
        backgroundDecoration = Modifier.irideBackgroundGrain(),
    )
}
