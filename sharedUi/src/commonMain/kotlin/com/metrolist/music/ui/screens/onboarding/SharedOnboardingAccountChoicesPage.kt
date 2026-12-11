package com.metrolist.music.ui.screens.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.screens.experience.SharedExperiencePage
import com.metrolist.music.ui.theme.textSecondary

@Composable
fun SharedOnboardingAccountChoicesPage(
    title: String,
    spotifyConnected: Boolean,
    youtubeConnected: Boolean,
    enabled: Boolean,
    reducedMotion: Boolean,
    connectedDescription: String,
    continueLabel: String,
    saveFailedMessage: String?,
    illustration: @Composable () -> Unit,
    onSpotifyClick: () -> Unit,
    onYouTubeClick: () -> Unit,
    onContinue: () -> Unit,
    accountButton: @Composable (
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable RowScope.() -> Unit,
    ) -> Unit,
    connectedIcon: @Composable (modifier: Modifier, tint: Color) -> Unit,
    continueButton: @Composable (label: String, enabled: Boolean, onClick: () -> Unit) -> Unit,
) {
    SharedExperiencePage(
        title = title,
        illustration = illustration,
        applyInsets = false,
        actions = {
            Column(
                Modifier.fillMaxWidth().then(if (reducedMotion) Modifier else Modifier.animateContentSize()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SharedOnboardingServiceButton(
                    name = "Spotify",
                    connected = spotifyConnected,
                    connectedDescription = connectedDescription,
                    enabled = enabled,
                    onClick = onSpotifyClick,
                    actionButton = accountButton,
                    connectedIcon = connectedIcon,
                )
                SharedOnboardingServiceButton(
                    name = "YouTube Music",
                    connected = youtubeConnected,
                    connectedDescription = connectedDescription,
                    enabled = enabled,
                    onClick = onYouTubeClick,
                    actionButton = accountButton,
                    connectedIcon = connectedIcon,
                )
                continueButton(continueLabel, enabled, onContinue)
                if (saveFailedMessage != null) {
                    Text(saveFailedMessage, color = MaterialTheme.colorScheme.textSecondary)
                }
            }
        },
    )
}
