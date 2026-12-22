/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.screens.applyAccountTileMotion
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textSecondary

data class AboutAcknowledgedApp(
    val name: String,
    val icon: Painter,
    val repository: String,
    val needsIconPadding: Boolean = false,
)

/** Body for the host page's scrolling column. */
@Composable
fun SharedAboutContent(
    modifier: Modifier = Modifier,
    contentInsets: WindowInsets,
    wordmark: Painter,
    wordmarkDescription: String,
    releaseLabel: String,
    updateStatus: @Composable () -> Unit,
    repository: String,
    monthlyDropSectionTitle: String? = null,
    monthlyDropTitle: String? = null,
    monthlyDropIcon: Painter? = null,
    navigateNextIcon: Painter,
    leadDeveloperSectionTitle: String,
    leadDeveloperName: String,
    leadDeveloperIcon: Painter,
    licenseTitle: String,
    licenseDescription: String,
    licenseIcon: Painter,
    specialThanksTitle: String,
    acknowledgedApps: List<AboutAcknowledgedApp>,
    diagnosticCopyTitle: String? = null,
    reducedMotion: Boolean,
    tileMotionPhase: Float,
    onMonthlyDropClick: () -> Unit = {},
    onLeadDeveloperClick: () -> Unit,
    onLicenseClick: () -> Unit,
    onDiagnosticCopy: () -> Unit = {},
    onOpenRepository: (String) -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(contentInsets.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 28.dp),
        ) {
            Image(
                painter = wordmark,
                contentDescription = wordmarkDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.widthIn(max = 288.dp).fillMaxWidth().height(88.dp),
            )
            Text(
                text = releaseLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            updateStatus()
        }

        if (monthlyDropSectionTitle != null && monthlyDropTitle != null && monthlyDropIcon != null) {
            Material3SettingsGroup(
                title = monthlyDropSectionTitle,
                items = listOf(
                    Material3SettingsItem(
                        icon = monthlyDropIcon,
                        iconContainerColor = Color(0xFF7549D5),
                        title = { Text(monthlyDropTitle) },
                        trailingContent = {
                            Icon(
                                painter = navigateNextIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = onMonthlyDropClick,
                    ),
                ),
            )
            Spacer(Modifier.height(12.dp))
        }

        Material3SettingsGroup(
            title = leadDeveloperSectionTitle,
            items = listOf(
                Material3SettingsItem(
                    icon = leadDeveloperIcon,
                    title = { Text(leadDeveloperName) },
                    trailingContent = {
                        Icon(
                            painter = navigateNextIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = onLeadDeveloperClick,
                ),
            ),
        )

        Spacer(Modifier.height(12.dp))

        Material3SettingsGroup(
            items = listOf(
                Material3SettingsItem(
                    icon = leadDeveloperIcon,
                    title = { Text("StarSound") },
                    description = { Text(repository.removePrefix("https://")) },
                    onClick = { onOpenRepository(repository) },
                ),
                Material3SettingsItem(
                    icon = licenseIcon,
                    title = { Text(licenseTitle) },
                    description = { Text(licenseDescription) },
                    onClick = onLicenseClick,
                ),
            ),
        )

        Spacer(Modifier.height(16.dp))

        if (diagnosticCopyTitle != null) {
            Material3SettingsGroup(
                items = listOf(
                    Material3SettingsItem(
                        title = { Text(diagnosticCopyTitle) },
                        onClick = onDiagnosticCopy,
                    ),
                ),
            )
            Spacer(Modifier.height(16.dp))
        }

        SharedAboutAcknowledgements(
            title = specialThanksTitle,
            apps = acknowledgedApps,
            navigateNextIcon = navigateNextIcon,
            reducedMotion = reducedMotion,
            phase = tileMotionPhase,
            onOpenRepository = onOpenRepository,
        )
    }
}

@Composable
private fun SharedAboutAcknowledgements(
    title: String,
    apps: List<AboutAcknowledgedApp>,
    navigateNextIcon: Painter,
    reducedMotion: Boolean,
    phase: Float,
    onOpenRepository: (String) -> Unit,
) {
    val tileShape = FolioShape(17.dp)
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontFamily = IBMPlexMonoFontFamily),
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.textSecondary,
        modifier = Modifier.padding(top = 4.dp),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        apps.forEachIndexed { index, app ->
            Surface(
                onClick = { onOpenRepository(app.repository) },
                modifier = Modifier.width(92.dp).height(100.dp).graphicsLayer {
                    if (!reducedMotion) applyAccountTileMotion(phase, index)
                },
                shape = tileShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Image(
                        painter = app.icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(FolioShape(8.dp))
                            .background(Color(0xFF161616))
                            .padding(if (app.needsIconPadding) 4.dp else 0.dp),
                        contentScale = ContentScale.Crop,
                    )
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = navigateNextIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}
