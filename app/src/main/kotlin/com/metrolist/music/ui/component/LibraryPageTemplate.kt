/** Metrolist Project (C) 2026 Licensed under GPL-3.0 | See git history for contributors */
package com.metrolist.music.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R
import com.metrolist.music.ui.theme.SatoshiFontFamily
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily

object LibraryPageDefaults {
    val SidePadding = StarSoundFolio.HorizontalPadding
    val HeroToControlsGap = IridePageLayoutDefaults.TitleBottomSpacing
    val GridSpacing = 12.dp
}

@Composable
fun LibrarySectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 12.dp,
    useHomeTitleFont: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(vertical = verticalPadding),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = if (useHomeTitleFont) SatoshiFontFamily else IBMPlexMonoFontFamily,
                fontSize = if (useHomeTitleFont) {
                    StarSoundFolio.ShelfSectionFontSize * StarSoundFolio.SatoshiTextHeightScale
                } else {
                    13.sp
                },
                letterSpacing = 0.2.sp,
            ),
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun LibraryPlaybackActions(
    onShuffle: () -> Unit,
    onRotation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        LibraryPlaybackAction(
            label = stringResource(R.string.shuffle),
            icon = R.drawable.shuffle,
            onClick = onShuffle,
            modifier = Modifier.weight(1f),
        )
        LibraryPlaybackAction(
            label = stringResource(R.string.in_rotation),
            icon = R.drawable.graphic_eq,
            onClick = onRotation,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LibraryPlaybackAction(
    label: String,
    icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StarSoundFolioSecondaryButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            modifier = Modifier.padding(start = 8.dp),
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun LibraryCollapsibleSectionLabel(
    text: String,
    collapsed: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by
        animateFloatAsState(
            targetValue = if (collapsed) 180f else 0f,
            label = "librarySectionCollapse",
        )
    LibrarySectionLabel(
        text = text,
        modifier = modifier,
        trailing = {
            Icon(
                painter = painterResource(R.drawable.expand_more),
                contentDescription = null,
                tint = Color.White,
                modifier =
                    Modifier.rotate(rotation)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggle,
                        ),
            )
        },
    )
}

@Composable
fun LibraryFooterCount(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
    }
}

@Composable
fun LibrarySyncMessage(minHeight: Dp) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.library_sync_in_progress),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = IBMPlexMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
