/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.db.entities.Album
import com.metrolist.music.ui.utils.resize

@Composable
fun WrappedTotalAlbumsScreen(uniqueAlbumCount: Int, isVisible: Boolean) {
    SharedWrappedTotalAlbumsScreen(
        uniqueAlbumCount = uniqueAlbumCount,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_total_albums_title),
        subtitle = stringResource(R.string.wrapped_total_albums_subtitle),
    )
}

@Composable
fun WrappedTopAlbumScreen(topAlbum: Album?, isVisible: Boolean) {
    SharedWrappedTopAlbumScreen(
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_top_album_title),
        albumTitle = topAlbum?.title,
        noDataLabel = stringResource(R.string.wrapped_no_data),
        artworkDescription = stringResource(R.string.album_art_for, topAlbum?.title ?: ""),
        listeningTimeLabel = stringResource(
            R.string.wrapped_album_listening_time,
            topAlbum?.timeListened?.div(60000) ?: 0,
        ),
        thumbnailUrl = topAlbum?.thumbnailUrl?.resize(512, 512),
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

@Composable
fun WrappedTop5AlbumsScreen(topAlbums: List<Album>, isVisible: Boolean) {
    val items = remember(topAlbums) {
        topAlbums.map { album ->
            WrappedAlbumItem(
                title = album.title,
                thumbnailUrl = album.thumbnailUrl?.resize(128, 128),
                listeningTimeMinutes = album.timeListened?.div(60000) ?: 0,
            )
        }
    }
    SharedWrappedTop5AlbumsScreen(
        topAlbums = items,
        isVisible = isVisible,
        title = stringResource(R.string.wrapped_top_5_albums_title),
        artworkDescription = { title -> stringResource(R.string.album_art_for, title) },
        listeningTimeLabel = { minutes -> stringResource(R.string.wrapped_album_listening_time_minutes, minutes) },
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
