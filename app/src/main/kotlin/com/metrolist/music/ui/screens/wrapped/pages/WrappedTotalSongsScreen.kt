package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R

@Composable
fun WrappedTotalSongsScreen(uniqueSongCount: Int, isVisible: Boolean) {
    SharedWrappedTotalSongsScreen(
        uniqueSongCount = uniqueSongCount,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_total_songs_title),
        subtitle = stringResource(R.string.wrapped_total_songs_subtitle),
    )
}
