package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.shared.ui.IrideDesignTokens

/** Folio loading uses the final artwork footprint and a font-scaled caption, never a spinner. */
@Composable
fun StarSoundFolioShelfSkeleton(
    thumbnailSize: Dp,
    modifier: Modifier = Modifier,
    contentPadding: Dp = IrideDesignTokens.FolioHorizontalPadding,
    tilesPerSide: Int = 1,
) {
    require(tilesPerSide in 1..2)
    val color = IrideTitlePlaceholderColor
    ShimmerHost(modifier = modifier.fillMaxWidth(), showGradient = false, shimmerEnabled = false) {
        Row(
            Modifier.fillMaxWidth().clipToBounds().padding(start = contentPadding),
            horizontalArrangement = Arrangement.spacedBy(IrideDesignTokens.FolioShelfItemSpacing),
        ) {
            repeat(IrideDesignTokens.FolioShelfSkeletonTileCount) {
                Column(Modifier.width(thumbnailSize)) {
                    val gap = if (tilesPerSide == 2) IrideDesignTokens.FolioShelfMosaicGap else 0.dp
                    val side = (thumbnailSize - gap * (tilesPerSide - 1)) / tilesPerSide
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(tilesPerSide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                repeat(tilesPerSide) {
                                    ArtworkPlaceholder(
                                        modifier = Modifier.size(side).clip(
                                            FolioShape(IrideDesignTokens.FolioShelfSkeletonArtworkCorner)
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(IrideDesignTokens.FolioShelfSkeletonCaptionGap))
                    Box(
                        Modifier.fillMaxWidth(IrideDesignTokens.FolioShelfSkeletonCaptionWidthFraction)
                            .background(color, FolioShape(IrideDesignTokens.FolioShelfSkeletonCaptionCorner))
                    ) {
                        Text(
                            text = " ",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = IBMPlexMonoFontFamily),
                            maxLines = 1,
                            modifier = Modifier.alpha(0f),
                        )
                    }
                }
            }
        }
    }
}
