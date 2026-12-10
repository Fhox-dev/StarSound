/** Iride Project (C) 2026 | GPL-3.0 */
package com.metrolist.music.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.metrolist.music.shared.ui.IrideDesignTokens

/** Android resource adapter for the shared outline button. */
@Composable
fun IrideOutlineIconButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    loading: Boolean = false,
    size: Dp = IrideDesignTokens.OutlineIconButtonSize,
    iconSize: Dp = IrideDesignTokens.OutlineIconSize,
    pressEffect: IridePressEffect = IridePressEffect.None,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    iconOffsetY: Dp = IrideDesignTokens.OutlineIconOffsetY,
) {
    IrideSharedOutlineIconButton(
        onClick = onClick,
        icon = { description, iconTint, iconModifier ->
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = iconTint,
                modifier = iconModifier,
            )
        },
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint,
        loading = loading,
        size = size,
        iconSize = iconSize,
        pressEffect = pressEffect,
        enabled = enabled,
        interactionSource = interactionSource,
        iconOffsetY = iconOffsetY,
    )
}
