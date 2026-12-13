package com.metrolist.music.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.IrideMotion

/** Shared row structure; platform adapters supply artwork, indicators, and action slots. */
@Composable
fun SharedMediaListItemLayout(
    modifier: Modifier = Modifier,
    title: String,
    titleFontWeight: FontWeight = FontWeight.Bold,
    titleTextStyle: TextStyle? = null,
    subtitle: (@Composable RowScope.() -> Unit)? = null,
    thumbnailContent: @Composable () -> Unit,
    trailingContent: @Composable RowScope.() -> Unit = {},
    leadingContent: @Composable RowScope.() -> Unit = {},
    unavailableIndicatorContent: @Composable BoxScope.() -> Unit = {},
    trackLikedIndicatorContent: @Composable BoxScope.() -> Unit = {},
    isSelected: Boolean? = false,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    activeBackgroundColor: Color? = null,
    selectedBackgroundColor: Color? = null,
    isAvailable: Boolean = true,
    showDivider: Boolean = true,
    trackLiked: Boolean? = null,
    horizontalItemPadding: Boolean = true,
    thumbnailSize: Dp = IrideDesignTokens.ListThumbnailSize,
    rowMinHeight: Dp = IrideDesignTokens.ListItemHeight,
) {
    val highlightShape = FolioShape(IrideDesignTokens.ThumbnailCornerRadius)
    val horizontalInset = if (horizontalItemPadding) IrideDesignTokens.SongRowHorizontalPadding else 0.dp
    val thumbnailStartPadding =
        if (trackLiked != null && !horizontalItemPadding) IrideDesignTokens.CompactTrackArtworkInset
        else IrideDesignTokens.ListThumbnailPadding
    val pausedTrackProgress by
        animateFloatAsState(
            targetValue = if (trackLiked != null && isActive && !isPlaying && isSelected != true) 1f else 0f,
            animationSpec = tween(IrideMotion.Medium, easing = IrideMotion.EaseOutQuart),
            label = "pausedTrackCompactness",
        )

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.animateContentSize(
                    animationSpec = tween(IrideMotion.Medium, easing = IrideMotion.EaseOutQuart),
                ).graphicsLayer {
                    val compactScale = 1f - IrideDesignTokens.ListItemPausedScaleDelta * pausedTrackProgress
                    scaleX = compactScale
                    scaleY = compactScale
                }.then(
                    when {
                        isActive ->
                            Modifier.padding(horizontal = horizontalInset)
                                .heightIn(min = rowMinHeight - IrideDesignTokens.ListItemPausedHeightDelta * pausedTrackProgress)
                        isSelected == true ->
                            Modifier.padding(horizontal = horizontalInset, vertical = IrideDesignTokens.ListItemSelectedVerticalInset)
                                .clip(highlightShape)
                                .background(
                                    selectedBackgroundColor
                                        ?: MaterialTheme.colorScheme.inversePrimary.copy(alpha = IrideDesignTokens.ListItemSelectedBackgroundOpacity),
                                )
                                .heightIn(min = rowMinHeight)
                        else ->
                            Modifier.padding(horizontal = horizontalInset, vertical = 0.dp)
                                .heightIn(min = rowMinHeight - IrideDesignTokens.ListItemPausedHeightDelta * pausedTrackProgress)
                    },
                ),
        ) {
            Box(
                modifier = Modifier.padding(
                    start = thumbnailStartPadding,
                    top = IrideDesignTokens.ListThumbnailPadding,
                    end = IrideDesignTokens.ListThumbnailPadding,
                    bottom = IrideDesignTokens.ListThumbnailPadding,
                ),
                contentAlignment = Alignment.Center,
            ) {
                thumbnailContent()
                if (!isAvailable) {
                    Box(
                        modifier = Modifier.size(thumbnailSize)
                            .align(Alignment.Center)
                            .background(Color.Black.copy(alpha = IrideDesignTokens.ListItemUnavailableOverlayOpacity), FolioShape(IrideDesignTokens.ThumbnailCornerRadius)),
                    ) {
                        unavailableIndicatorContent()
                    }
                }
            }
            leadingContent()
            Column(modifier = Modifier.weight(1f).padding(horizontal = IrideDesignTokens.ListItemTextHorizontalPadding)) {
                Text(
                    text = title,
                    style = titleTextStyle ?: MaterialTheme.typography.bodyMedium,
                    fontWeight = titleFontWeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        subtitle()
                    }
                }
            }
            trailingContent()
        }

        if (trackLiked == true) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).width(horizontalInset + thumbnailStartPadding),
                contentAlignment = Alignment.Center,
            ) {
                trackLikedIndicatorContent()
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = horizontalInset + thumbnailStartPadding + thumbnailSize + IrideDesignTokens.ListRowDividerGap, end = horizontalInset),
                thickness = IrideDesignTokens.ListRowDividerThickness,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = IrideDesignTokens.ListRowDividerOpacity),
            )
        }
    }
}
