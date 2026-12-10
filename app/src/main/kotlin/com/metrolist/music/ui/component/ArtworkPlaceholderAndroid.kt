package com.metrolist.music.ui.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.component.ArtworkPlaceholder as SharedArtworkPlaceholder

@Composable
internal fun ArtworkPlaceholder(modifier: Modifier = Modifier) {
    SharedArtworkPlaceholder(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
}
