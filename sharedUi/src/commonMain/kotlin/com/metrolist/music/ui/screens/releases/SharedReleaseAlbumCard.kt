package com.metrolist.music.ui.screens.releases

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.LocalFolioTypewriterFont
import com.metrolist.music.ui.component.folioTypewriterFontFamily
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily

/** Shared metadata and sizing around the Android artwork and gesture adapters. */
@Composable
fun SharedReleaseAlbumCard(
    title: String,
    artist: String,
    kindLabel: String,
    subtitleColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    badges: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val size = ReleaseSpotlightMetrics.AlbumTileSize
    val fontFamily = folioTypewriterFontFamily()
    val titleWeight = if (LocalFolioTypewriterFont.current != null) FontWeight.Normal else FontWeight.Bold
    Column(Modifier.width(size)) {
        Column(modifier.padding(vertical = 4.dp).width(size)) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.height(size).aspectRatio(1f),
            ) {
                thumbnailContent()
            }
            AnimatedVisibility(
                visible = true,
                enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(140)) + fadeOut(tween(120)),
            ) {
                Column {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = fontFamily),
                                fontWeight = titleWeight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        badges()
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = fontFamily),
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Text(
            text = kindLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = IBMPlexMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
