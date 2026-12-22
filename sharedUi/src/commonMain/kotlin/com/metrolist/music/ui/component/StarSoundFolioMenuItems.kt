package com.metrolist.music.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.utils.LocalReducedMotion

@Composable
fun StarSoundFolioMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(
            horizontal = IrideDesignTokens.FolioMenuSectionHorizontalPadding,
            vertical = IrideDesignTokens.FolioMenuSectionVerticalPadding,
        ),
        color = MaterialTheme.colorScheme.strokeCard,
        thickness = IrideDesignTokens.FolioMenuDividerThickness,
    )
}

@Composable
fun IrideSharedFolioMenuItem(
    text: @Composable () -> Unit,
    contentColor: Color,
    selectedIcon: @Composable (Color) -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    itemHeight: Dp = IrideDesignTokens.FolioMenuItemHeight,
    onClick: () -> Unit,
) {
    val opacity = remember { Animatable(IrideDesignTokens.FolioMenuEnabledOpacity) }
    val reducedMotion = LocalReducedMotion.current
    LaunchedEffect(enabled, reducedMotion) {
        val target = if (enabled) {
            IrideDesignTokens.FolioMenuEnabledOpacity
        } else {
            IrideDesignTokens.FolioMenuDisabledOpacity
        }
        if (reducedMotion) opacity.snapTo(target) else {
            opacity.animateTo(target, tween(IrideDesignTokens.FolioMenuDisabledFadeDurationMillis))
        }
    }
    DropdownMenuItem(
        enabled = enabled,
        text = text,
        leadingIcon = leadingIcon,
        trailingIcon = if (selected) ({ selectedIcon(contentColor) }) else null,
        onClick = onClick,
        colors = MenuDefaults.itemColors(
            textColor = contentColor,
            leadingIconColor = contentColor,
            trailingIconColor = contentColor,
            disabledTextColor = contentColor,
            disabledLeadingIconColor = contentColor,
            disabledTrailingIconColor = contentColor,
        ),
        modifier = Modifier.height(itemHeight)
            .graphicsLayer { alpha = opacity.value }
            .semantics { this.selected = selected },
    )
}
