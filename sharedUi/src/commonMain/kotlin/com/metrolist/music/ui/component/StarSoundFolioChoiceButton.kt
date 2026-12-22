package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IrideShapes
import com.metrolist.music.ui.theme.fillSelected
import com.metrolist.music.ui.theme.fillSubtle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.pressScale

/** Playlist filters can use the compact shape without changing other filter rows. */
@Composable
fun StarSoundFolioFilter(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indicator: androidx.compose.ui.graphics.Color? = null,
    compact: Boolean = false,
) {
    StarSoundFolioChoiceButton(selected = selected, onClick = onClick, modifier = modifier, compact = compact) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (indicator != null) {
                Box(Modifier.size(6.dp).background(indicator, CircleShape))
            }
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Choice controls share the same fills at both sizes. */
@Composable
fun StarSoundFolioChoiceButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fill = if (selected) colors.fillSelected else colors.fillSubtle
    val shape = if (compact) IrideShapes.CompactButton else IrideShapes.Controls
    val ink = LocalArtworkContentColor.current ?: colors.textPrimary
    val interactions = remember { MutableInteractionSource() }
    val opacity = if (enabled) 1f else IrideDesignTokens.FolioChoiceDisabledOpacity
    Row(
        modifier
            .heightIn(min = if (compact) IrideDesignTokens.FolioCompactChoiceMinHeight else IrideDesignTokens.FolioChoiceMinHeight)
            .pressScale(interactions, pressedScale = IrideDesignTokens.FolioChoicePressedScale)
            .clip(shape)
            .background(ink.copy(alpha = fill.alpha * opacity))
            .selectable(
                selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interactions,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = if (compact) IrideDesignTokens.FolioCompactChoiceHorizontalPadding else IrideDesignTokens.FolioChoiceHorizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides ink.copy(alpha = opacity)) {
            val typography = MaterialTheme.typography
            ProvideTextStyle(
                (if (compact) typography.labelSmall else typography.labelLarge).copy(
                    fontFamily = IBMPlexMonoFontFamily,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                content = { content() },
            )
        }
    }
}
