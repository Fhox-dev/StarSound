package com.metrolist.music.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.music.constants.ListThumbnailSize
import com.metrolist.music.ui.utils.LocalReducedMotion

@Composable
internal fun TrackAssociationPlaceholder(
    modifier: Modifier = Modifier,
    showFavoriteStar: Boolean = false,
    title: String? = null,
    artist: String? = null,
) {
    val pulse = if (LocalReducedMotion.current) null else {
        rememberInfiniteTransition(label = "trackAssociationPlaceholder").animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "trackAssociationPlaceholderPulse",
        )
    }
    val trackTitle = cleanTrackTitle(title.orEmpty())
    val credit = artist.orEmpty()

    ListItem(
        modifier = modifier.clearAndSetSemantics { },
        trackLiked = showFavoriteStar,
        trackLikedIndicatorAlpha = 0.30f,
        title = trackTitle,
        titleFontWeight = FontWeight.Normal,
        titleModifier = Modifier.trackPlaceholderLine(trackTitle, isTitle = true, pulse = pulse),
        subtitle = {
            Text(
                text = credit,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.trackPlaceholderLine(credit, isTitle = false, pulse = pulse),
            )
        },
        thumbnailContent = {
            Box(
                Modifier.size(ListThumbnailSize)
                    .background(IrideArtworkPlaceholderColor, SongThumbnailShape)
                    .starSoundFolioArtworkBorder(SongThumbnailShape, subtle = true),
            )
        },
        trailingContent = {
            StarSoundFolioMenuButton(expanded = false, enabled = false, onClick = {}) {
                TrackOverflowIcon(contentDescription = null)
            }
        },
    )
}
