package com.metrolist.music.ui.screens.charts

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.metrolist.music.ui.theme.CollectionArtworkShape

/** Shared square chart-card geometry; artwork and expansion gestures stay with platform adapters. */
@Composable
fun SharedChartMarketCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
) {
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).then(coverModifier)
                .clip(CollectionArtworkShape)
                .semantics { contentDescription = title }
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            artwork(Modifier.fillMaxSize())
        }
    }
}
