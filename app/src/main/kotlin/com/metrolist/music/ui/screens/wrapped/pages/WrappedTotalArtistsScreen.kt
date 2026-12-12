package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R

@Composable
fun WrappedTotalArtistsScreen(uniqueArtistCount: Int, isVisible: Boolean) {
    SharedWrappedTotalArtistsScreen(
        uniqueArtistCount = uniqueArtistCount,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_total_artists_title),
        subtitle = stringResource(R.string.wrapped_total_artists_subtitle),
    )
}
