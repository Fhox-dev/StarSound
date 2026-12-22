/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.shimmer.ShimmerHost

@Composable
fun LibraryGridLoadingItem(
    modifier: Modifier = Modifier,
    isArtist: Boolean = false,
) {
    val artworkShape = if (isArtist) CircleShape else RoundedCornerShape(6.dp)

    ShimmerHost(
        modifier = modifier.fillMaxWidth(),
        showGradient = false,
        shimmerEnabled = false,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artworkShape)
                .background(IrideArtworkPlaceholderColor),
        )
        Spacer(Modifier.height(6.dp))
        PlaceholderTextLines()
    }
}

@Composable
fun LibraryRowLoadingItem(modifier: Modifier = Modifier) {
    ShimmerHost(
        modifier = modifier.fillMaxWidth(),
        showGradient = false,
        shimmerEnabled = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(IrideArtworkPlaceholderColor),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                PlaceholderTextLines()
            }
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(IrideSubtitlePlaceholderColor),
            )
        }
    }
}
