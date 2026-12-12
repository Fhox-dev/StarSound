package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.db.entities.Artist

@Composable
fun WrappedTop5ArtistsScreen(topArtists: List<Artist>, isVisible: Boolean) {
    SharedWrappedTop5ArtistsScreen(
        topArtists = topArtists,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_top_5_artists_title),
        artistPhotoDescription = stringResource(R.string.artist_photo),
        artistTimeLabel = { minutes -> stringResource(R.string.wrapped_artist_listening_time, minutes) },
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
