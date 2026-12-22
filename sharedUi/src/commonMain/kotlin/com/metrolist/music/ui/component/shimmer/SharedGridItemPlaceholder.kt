package com.metrolist.music.ui.component.shimmer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.ArtworkPlaceholder
import com.metrolist.music.ui.component.PlaceholderTextLines
import com.metrolist.music.ui.theme.FolioShape

/** Platform adapters resolve the selected grid size; artwork and captions share one renderer. */
@Composable
fun SharedGridItemPlaceholder(
    gridHeight: Dp,
    modifier: Modifier = Modifier,
    thumbnailShape: Shape = FolioShape(IrideDesignTokens.ThumbnailCornerRadius),
    fillMaxWidth: Boolean = false,
) {
    Column(
        modifier = if (fillMaxWidth) {
            modifier
                .padding(IrideDesignTokens.GridPlaceholderOuterPadding)
                .fillMaxWidth()
        } else {
            modifier
                .padding(IrideDesignTokens.GridPlaceholderOuterPadding)
                .width(gridHeight)
        },
    ) {
        ArtworkPlaceholder(
            modifier =
                (if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.height(gridHeight))
                    .aspectRatio(1f)
                    .clip(thumbnailShape),
        )
        Spacer(
            Modifier.height(IrideDesignTokens.GridPlaceholderCaptionGap),
        )
        PlaceholderTextLines()
    }
}
