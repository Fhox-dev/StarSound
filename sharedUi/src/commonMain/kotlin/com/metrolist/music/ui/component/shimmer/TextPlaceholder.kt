/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component.shimmer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random
import com.metrolist.music.shared.ui.IrideDesignTokens

@Composable
fun TextPlaceholder(
    modifier: Modifier = Modifier,
    height: Dp = IrideDesignTokens.TextPlaceholderHeight,
    shape: CornerBasedShape = FolioShape(IrideDesignTokens.TextPlaceholderCorner)
) {
    Box(
        modifier = modifier
            .padding(vertical = IrideDesignTokens.TextPlaceholderVerticalPadding)
            .height(height)
            .fillMaxWidth(remember {
                IrideDesignTokens.TextPlaceholderMinimumWidthFraction +
                    Random.nextFloat() * IrideDesignTokens.TextPlaceholderWidthVariance
            })
            .clip(shape)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = IrideDesignTokens.TextPlaceholderOpacity))
    )
}
