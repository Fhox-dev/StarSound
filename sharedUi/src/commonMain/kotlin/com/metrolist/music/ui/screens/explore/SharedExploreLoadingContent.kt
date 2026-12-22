package com.metrolist.music.ui.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.shimmer.SharedGridItemPlaceholder
import com.metrolist.music.ui.component.shimmer.ShimmerHost
import com.metrolist.music.ui.component.shimmer.TextPlaceholder
import com.metrolist.music.ui.component.IrideArtworkPlaceholderColor
import com.metrolist.music.ui.component.IrideTitlePlaceholderColor
import com.metrolist.music.ui.component.IrideSubtitlePlaceholderColor
import com.metrolist.music.ui.theme.FolioShape

/** Explore's original loading silhouette, shared without changing its Android data adapters. */
@Composable
fun SharedExploreLoadingContent(
    gridItemHeight: Dp,
    modifier: Modifier = Modifier,
) {
    ShimmerHost(modifier = modifier) {
        TextPlaceholder(
            height = IrideDesignTokens.ExploreSkeletonHeadingHeight,
            modifier = Modifier
                .padding(IrideDesignTokens.ExploreSkeletonHeadingPadding)
                .fillMaxWidth(IrideDesignTokens.ExploreSkeletonHeadingWidthFraction),
        )

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val itemWidthFraction =
                if (maxWidth * IrideDesignTokens.ExploreSkeletonWideItemWidthFraction >=
                    IrideDesignTokens.ExploreSkeletonWideItemThreshold.dp
                ) {
                    IrideDesignTokens.ExploreSkeletonWideItemWidthFraction
                } else {
                    IrideDesignTokens.ExploreSkeletonNarrowItemWidthFraction
                }
            val itemWidth = maxWidth * itemWidthFraction

            LazyHorizontalGrid(
                rows = GridCells.Fixed(IrideDesignTokens.ExploreSkeletonCatalogRows),
                contentPadding = PaddingValues(
                    start = IrideDesignTokens.ExploreSkeletonListItemStartPadding,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IrideDesignTokens.ListItemHeight * IrideDesignTokens.ExploreSkeletonCatalogRows),
            ) {
                items(IrideDesignTokens.ExploreSkeletonCatalogItems) {
                    Row(
                        modifier = Modifier
                            .width(itemWidth)
                            .padding(IrideDesignTokens.ExploreSkeletonListItemHorizontalPadding),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(IrideDesignTokens.ListItemHeight - IrideDesignTokens.ExploreSkeletonArtworkInset)
                                .clip(FolioShape(IrideDesignTokens.ExploreSkeletonArtworkCorner))
                                .background(IrideArtworkPlaceholderColor),
                        )
                        Spacer(Modifier.width(IrideDesignTokens.ExploreSkeletonListTextGap))
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier
                                    .height(IrideDesignTokens.ExploreSkeletonPrimaryTextHeight)
                                    .width(IrideDesignTokens.ExploreSkeletonPrimaryTextWidth)
                                    .background(IrideTitlePlaceholderColor, FolioShape(3.dp)),
                            )
                            Spacer(Modifier.height(IrideDesignTokens.ExploreSkeletonListTextGap))
                            Box(
                                Modifier
                                    .height(IrideDesignTokens.ExploreSkeletonSecondaryTextHeight)
                                    .width(IrideDesignTokens.ExploreSkeletonSecondaryTextWidth)
                                    .background(IrideSubtitlePlaceholderColor, FolioShape(3.dp)),
                            )
                        }
                    }
                }
            }
        }

        repeat(2) {
            exploreSectionHeadingPlaceholder()
            Row {
                repeat(IrideDesignTokens.ExploreSkeletonGenreColumns) {
                    SharedGridItemPlaceholder(gridHeight = gridItemHeight)
                }
            }
        }

        exploreSectionHeadingPlaceholder()
        repeat(IrideDesignTokens.ExploreSkeletonGenreRows) {
            Row {
                repeat(IrideDesignTokens.ExploreSkeletonGenreColumns) {
                    TextPlaceholder(
                        height = IrideDesignTokens.ExploreSkeletonGenreButtonHeight,
                        modifier = Modifier
                            .padding(horizontal = IrideDesignTokens.ExploreSkeletonGenreButtonHorizontalPadding)
                            .width(IrideDesignTokens.ExploreSkeletonGenreButtonWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun exploreSectionHeadingPlaceholder() {
    TextPlaceholder(
        height = IrideDesignTokens.ExploreSkeletonHeadingHeight,
        modifier = Modifier
            .padding(
                vertical = IrideDesignTokens.ExploreSkeletonHeadingPadding,
                horizontal = IrideDesignTokens.ExploreSkeletonHeadingPadding,
            )
            .width(IrideDesignTokens.ExploreSkeletonSectionHeadingWidth),
    )
}

