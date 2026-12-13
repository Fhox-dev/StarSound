package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R
import com.metrolist.music.ui.screens.wrapped.LocalWrappedManager
import com.metrolist.music.ui.screens.wrapped.PlaylistCreationState
import com.metrolist.music.ui.screens.wrapped.WrappedConstants
import kotlin.random.Random

@Composable
fun PlaylistPage() {
    val manager = LocalWrappedManager.current
    val state by manager.state.collectAsState()
    val playlistCreationState = state.playlistCreationState
    val (playlistImageRes, playlistImageName) = remember {
        if (Random.nextBoolean()) {
            Pair(R.drawable.wrapped_playlistv1, "wrapped_playlistv1")
        } else {
            Pair(R.drawable.wrapped_playlistv2, "wrapped_playlistv2")
        }
    }
    val creationUiState = when (playlistCreationState) {
        is PlaylistCreationState.Idle -> WrappedPlaylistCreationUiState.Idle
        is PlaylistCreationState.Creating -> WrappedPlaylistCreationUiState.Creating
        is PlaylistCreationState.Success -> WrappedPlaylistCreationUiState.Success
    }

    SharedWrappedPlaylistPage(
        readyText = stringResource(R.string.wrapped_playlist_ready),
        playlistTitle = stringResource(R.string.wrapped_playlist_title, WrappedConstants.YEAR),
        createLabel = stringResource(R.string.wrapped_create_playlist),
        savedLabel = stringResource(R.string.wrapped_playlist_saved),
        artworkDescription = stringResource(R.string.album_cover_desc),
        creationState = creationUiState,
        artwork = { modifier, description ->
            Image(
                painter = painterResource(id = playlistImageRes),
                contentDescription = description,
                modifier = modifier,
            )
        },
        onCreate = { manager.createPlaylist(playlistImageName) },
    )
}
