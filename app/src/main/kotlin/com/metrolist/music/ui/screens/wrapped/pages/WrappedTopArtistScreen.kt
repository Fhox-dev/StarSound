package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.metrolist.music.R
import com.metrolist.music.db.entities.Artist

@Composable
fun WrappedTopArtistScreen(topArtist: Artist?, isVisible: Boolean) {
    SharedWrappedTopArtistScreen(
        topArtist = topArtist,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_top_artist_title),
        imageDescription = stringResource(R.string.wrapped_top_artist_image_content_description),
        noDataLabel = { stringResource(R.string.wrapped_no_data) },
        listeningTimeLabel = { minutes -> stringResource(R.string.wrapped_top_artist_listening_time, minutes) },
        artwork = { url, description, modifier ->
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).build(),
                contentDescription = description,
                modifier = modifier,
                contentScale = ContentScale.Crop,
            )
        },
    )
}
