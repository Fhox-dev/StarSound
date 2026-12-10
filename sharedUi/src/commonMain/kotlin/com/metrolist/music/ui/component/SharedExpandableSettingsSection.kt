package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary
import com.metrolist.music.ui.theme.textTertiary

/** Common settings section renderer; platform wrappers provide expansion indicators. */
@Composable
fun SharedExpandableSettingsSection(
    title: String,
    expandedIndicator: Painter,
    collapsedIndicator: Painter,
    modifier: Modifier = Modifier,
    defaultExpanded: Boolean = false,
    icon: Painter? = null,
    description: String = "",
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(defaultExpanded) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = IrideDesignTokens.ExpandableSettingsHeaderVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.textPrimary.copy(
                        alpha = IrideDesignTokens.ExpandableSettingsHeaderIconOpacity,
                    ),
                    modifier = Modifier.size(IrideDesignTokens.ExpandableSettingsHeaderIconSize),
                )
                Spacer(modifier = Modifier.width(IrideDesignTokens.ExpandableSettingsLeadingGap))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = IBMPlexMonoFontFamily,
                        fontSize = IrideDesignTokens.ExpandableSettingsTitleFontSize,
                        letterSpacing = IrideDesignTokens.ExpandableSettingsTitleLetterSpacing,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.textPrimary,
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.textSecondary,
                    )
                }
            }
            Icon(
                painter = if (expanded) expandedIndicator else collapsedIndicator,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.textTertiary,
                modifier = Modifier.size(IrideDesignTokens.ExpandableSettingsIndicatorSize),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = IrideDesignTokens.ExpandableSettingsContentTopPadding),
                verticalArrangement = Arrangement.spacedBy(
                    IrideDesignTokens.ExpandableSettingsContentItemSpacing,
                ),
            ) {
                content()
            }
        }
    }
}
