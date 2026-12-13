package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Android artwork adapter for the shared generated-playlist header. */
@Composable
fun IrideGeneratedPlaylistHeader(
    title: String,
    metadataLine: String,
    modifier: Modifier = Modifier,
    playlistId: String? = null,
    thumbnails: List<String> = emptyList(),
    hasItems: Boolean = false,
    artwork: (@Composable (Modifier) -> Unit)? = null,
) {
    SharedGeneratedPlaylistHeader(
        title = title,
        metadataLine = metadataLine,
        artwork = { coverModifier ->
            if (artwork != null) {
                artwork(coverModifier)
            } else {
                PlaylistArtwork(
                    title = title,
                    playlistId = playlistId,
                    thumbnails = thumbnails,
                    hasItems = hasItems,
                    modifier = coverModifier,
                    expansionTarget = true,
                )
            }
        },
        modifier = modifier,
    )
}
