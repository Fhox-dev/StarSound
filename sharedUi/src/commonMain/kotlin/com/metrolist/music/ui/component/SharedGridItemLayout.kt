package com.metrolist.music.ui.component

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import androidx.compose.runtime.Composable

/** Shared metadata and artwork layout for platform-specific media grid cards. */
@Composable
fun SharedGridItemLayout(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    subtitle: @Composable () -> Unit,
    badges: @Composable RowScope.() -> Unit = {},
    titleBadges: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable BoxWithConstraintsScope.() -> Unit,
    thumbnailRatio: Float = 1f,
    fillMaxWidth: Boolean = false,
    size: Dp,
    showMetadata: Boolean = true,
    showSubtitle: Boolean = true,
    horizontalInset: Dp = 0.dp,
) {
    Column(
        modifier = if (fillMaxWidth) {
            modifier
                .padding(
                    horizontal = horizontalInset,
                    vertical = if (showMetadata && showSubtitle) IrideDesignTokens.GridCardMetadataVerticalInset else 0.dp,
                )
                .fillMaxWidth()
        } else {
            modifier
                .padding(
                    horizontal = horizontalInset,
                    vertical = if (showMetadata && showSubtitle) IrideDesignTokens.GridCardMetadataVerticalInset else 0.dp,
                )
                .width(size * thumbnailRatio)
        },
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = (if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.height(size))
                .aspectRatio(thumbnailRatio),
        ) {
            thumbnailContent()
        }

        AnimatedVisibility(
            visible = showMetadata,
            enter =
                expandVertically(tween(IrideDesignTokens.GridCardMetadataEnterMillis)) +
                    fadeIn(tween(IrideDesignTokens.GridCardMetadataEnterMillis)),
            exit =
                shrinkVertically(tween(IrideDesignTokens.GridCardMetadataExitExpandMillis)) +
                    fadeOut(tween(IrideDesignTokens.GridCardMetadataExitFadeMillis)),
        ) {
            Column {
                Spacer(
                    Modifier.height(
                        if (showSubtitle) IrideDesignTokens.GridCardTitleGapWithSubtitle
                        else IrideDesignTokens.GridCardTitleGapWithoutSubtitle,
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { title() }
                    titleBadges()
                }
                if (showSubtitle) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        badges()
                        subtitle()
                    }
                }
            }
        }
    }
}
