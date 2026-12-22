/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.IrideShapes
import com.metrolist.music.ui.theme.strokeHairline
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.textTertiary
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A Material 3 Expressive style settings group component
 * @param title The title of the settings group
 * @param items List of settings items to display
 */
@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
    useLowContrast: Boolean = false,
    showPanelBorder: Boolean = false,
    showDividers: Boolean = true,
    modifier: Modifier = Modifier
) {
    IrideSettingsGroup(
        title = title,
        items = items,
        showPanelBorder = showPanelBorder,
        showDividers = showDividers,
        modifier = modifier,
    )
}

/** Joined destination rows share one Folio panel per settings group. */
@Composable
fun StarSoundFolioSettingsNavigationGroup(
    items: List<Material3SettingsItem>,
    showPanelBorder: Boolean = false,
    showDividers: Boolean = true,
    modifier: Modifier = Modifier,
) {
    IrideSettingsGroup(
        title = null,
        items = items,
        showPanelBorder = showPanelBorder,
        showDividers = showDividers,
        modifier = modifier,
    )
}

/** An inline panel uses a subtle fill shared by its rows. */
@Composable
fun StarSoundFolioSettingsPanel(
    modifier: Modifier = Modifier,
    showBorder: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = IrideShapes.Controls
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.fillSubtle)
            .then(if (showBorder) Modifier.starSoundFolioPanelBorder(shape) else Modifier),
        content = content,
    )
}

/** Section labels stay outside the shared panel; joined rows retain individual touch targets. */
@Composable
private fun IrideSettingsGroup(
    title: String?,
    items: List<Material3SettingsItem>,
    showPanelBorder: Boolean = false,
    showDividers: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    letterSpacing = IrideDesignTokens.SettingsItemTitleLetterSpacing,
                ),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.textSecondary,
                modifier = Modifier.padding(bottom = IrideDesignTokens.SettingsTitleBottomSpacing, top = IrideDesignTokens.SettingsGroupTitleTopPadding)
            )
        }

        if (items.isEmpty()) return@Column
        StarSoundFolioSettingsPanel(showBorder = showPanelBorder) {
            items.forEachIndexed { index, item ->
                IrideSettingsItemRow(item = item)
                item.bottomContent?.invoke()
                if (showDividers && index != items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = IrideDesignTokens.SettingsGroupDividerHorizontalPadding),
                        color = MaterialTheme.colorScheme.strokeHairline,
                        thickness = IrideDesignTokens.PanelBorderWidth,
                    )
                }
            }
        }
    }
}

@Composable
private fun IrideSettingsItemRow(
    item: Material3SettingsItem,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = IrideDesignTokens.SettingsRowHorizontalPadding,
        vertical = IrideDesignTokens.SettingsRowVerticalPadding,
    ),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = item.enabled && item.onClick != null,
                onClick = { item.onClick?.invoke() }
            )
            .alpha(if (item.enabled) 1f else IrideDesignTokens.SettingsDisabledOpacity)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.leadingContent != null) {
            item.leadingContent.invoke()
            Spacer(modifier = Modifier.width(IrideDesignTokens.SettingsLeadingContentGap))
        } else if (item.icon != null) {
            val iconTint = MaterialTheme.colorScheme.textPrimary.copy(alpha = if (item.isHighlighted) 1f else IrideDesignTokens.SettingsItemIconOpacity)
            val icon: @Composable () -> Unit = {
                Icon(
                    painter = item.icon,
                    contentDescription = null,
                    tint = if (item.iconContainerColor != null) Color.White else iconTint,
                    modifier = Modifier.size(IrideDesignTokens.SettingsIconSize)
                )
            }
            if (item.iconContainerColor != null) {
                IrideIconTile(color = item.iconContainerColor) {
                    if (item.showBadge) {
                        BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.textPrimary) }) {
                            icon()
                        }
                    } else {
                        icon()
                    }
                }
            } else if (item.showBadge) {
                BadgedBox(
                    badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }
                ) {
                    Icon(
                        painter = item.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(IrideDesignTokens.SettingsIconSize)
                    )
                }
            } else {
                Icon(
                    painter = item.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(IrideDesignTokens.SettingsIconSize)
                )
            }
            Spacer(modifier = Modifier.width(IrideDesignTokens.SettingsLeadingContentGap))
        }

        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontSize = IrideDesignTokens.SettingsItemTitleFontSize,
                    letterSpacing = IrideDesignTokens.SettingsItemTitleLetterSpacing,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.textPrimary,
                )
            ) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(IrideDesignTokens.SettingsDescriptionTopGap))
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.textSecondary)
                ) {
                    desc()
                }
            }
        }

        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(IrideDesignTokens.SettingsTrailingContentGap))
            trailing()
        }
    }
}

/**
 * Data class for Material 3 settings item
 */
data class Material3SettingsItem(
    val icon: Painter? = null,
    val leadingContent: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val enabled: Boolean = true,
    val onClick: (() -> Unit)? = null,
    val iconContainerColor: Color? = null,
    val bottomContent: (@Composable () -> Unit)? = null,
)
