package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.db.entities.SongWithStats

@Composable
fun WrappedTop5SongsScreen(topSongs: List<SongWithStats>, isVisible: Boolean) {
    SharedWrappedTop5SongsScreen(
        topSongs = topSongs,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_top_5_songs_title),
        albumArtDescription = stringResource(R.string.album_art),
        artwork = { url, description, modifier ->
            AsyncImage(
                model = url,
                contentDescription = description,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        },
    )
}
