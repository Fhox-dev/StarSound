package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.component.shimmer.ListItemPlaceHolder
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.shared.ui.IrideDesignTokens

/** A loading section reserves its heading and final content format as one indivisible block. */
@Composable
fun StarSoundFolioSectionSkeleton(
    thumbnailSize: Dp,
    songs: Boolean = false,
    mosaic: Boolean = false,
    controls: Boolean = false,
    hero: Boolean = false,
    songRows: Int = 4,
) {
    Column(Modifier.fillMaxWidth()) {
        ShimmerHost(showGradient = false, shimmerEnabled = false) {
            Box(
                Modifier.padding(
                        start = IrideDesignTokens.FolioHorizontalPadding,
                        top = IrideDesignTokens.FolioShelfTopPadding,
                        bottom = IrideDesignTokens.FolioShelfBottomPadding,
                    )
                    .width(IrideDesignTokens.FolioSectionSkeletonHeadingWidth)
                    .background(
                        IrideTitlePlaceholderColor,
                        FolioShape(IrideDesignTokens.FolioShelfSkeletonCaptionCorner),
                    )
            ) {
                Text(
                    text = " ",
                    style =
                        LocalFolioDisplayHeadings.current?.shelf
                            ?: MaterialTheme.typography.titleLarge.copy(
                                fontFamily = folioTypewriterFontFamily(),
                                fontSize = IrideDesignTokens.FolioShelfTitleFontSize,
                                lineHeight = IrideDesignTokens.FolioShelfTitleFontSize * 1.35f,
                            ),
                    modifier = Modifier.alpha(0f),
                )
            }
            if (controls) Spacer(Modifier.height(IrideDesignTokens.FolioSectionSkeletonControlsHeight))
            if (songs) {
                repeat(songRows.coerceIn(1, IrideDesignTokens.FolioSectionSkeletonMaximumSongRows)) {
                    ListItemPlaceHolder(
                        Modifier.padding(
                            horizontal = IrideDesignTokens.FolioHorizontalPadding - IrideDesignTokens.FolioSectionSkeletonSongInset
                        )
                    )
                }
                Spacer(Modifier.height(IrideDesignTokens.FolioShelfPagerFooterHeight))
            } else if (hero) {
                ArtworkPlaceholder(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = IrideDesignTokens.FolioHorizontalPadding)
                        .height(IrideDesignTokens.FolioSectionSkeletonHeroHeight)
                        .clip(FolioShape(IrideDesignTokens.FolioSectionSkeletonHeroCorner)),
                )
                Spacer(Modifier.height(IrideDesignTokens.FolioShelfPagerFooterHeight))
            }
        }
        if (!songs && !hero) {
            if (controls) {
                Box(
                    Modifier.fillMaxWidth()
                        .height(thumbnailSize + IrideDesignTokens.FolioSectionSkeletonControlsHeightOffset)
                ) {
                    StarSoundFolioShelfSkeleton(thumbnailSize)
                }
            } else {
                StarSoundFolioShelfSkeleton(thumbnailSize, tilesPerSide = if (mosaic) 2 else 1)
                if (!mosaic) {
                    Text(
                        text = " ",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.alpha(0f).padding(
                            vertical = IrideDesignTokens.TextPlaceholderVerticalPadding
                        ),
                    )
                }
            }
        }
    }
}
