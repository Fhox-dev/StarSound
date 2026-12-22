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
        titleModifier = LocalPageTitleTransition.current.detailItemEntrance(EntrancePart.Heading),
        metadataModifier = Modifier.detailItemEntrance(EntrancePart.Heading),
        artwork = { coverModifier ->
            if (artwork != null) {
                artwork(coverModifier.detailCoverEntrance())
            } else {
                PlaylistArtwork(
                    title = title,
                    playlistId = playlistId,
                    thumbnails = thumbnails,
                    hasItems = hasItems,
                    modifier = coverModifier.detailCoverEntrance(),
                    expansionTarget = true,
                )
            }
        },
        modifier = modifier,
    )
}
