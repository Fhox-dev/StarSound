package com.metrolist.music.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.textPrimary

@Composable
fun SharedOnboardingServiceButton(
    name: String,
    connected: Boolean,
    connectedDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    actionButton: @Composable (
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        content: @Composable RowScope.() -> Unit,
    ) -> Unit,
    connectedIcon: @Composable (modifier: Modifier, tint: Color) -> Unit,
) {
    val green = IrideDesignTokens.OnboardingConnectedAccount
    actionButton(onClick, modifier, enabled) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (connected) {
                Box(
                    Modifier.align(Alignment.CenterStart)
                        .size(IrideDesignTokens.OnboardingConnectedIndicatorSize)
                        .background(green.copy(alpha = IrideDesignTokens.OnboardingConnectedIndicatorBackgroundOpacity), CircleShape)
                        .border(IrideDesignTokens.OnboardingConnectedIndicatorBorderWidth, green, CircleShape)
                        .semantics { contentDescription = connectedDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    connectedIcon(Modifier.size(IrideDesignTokens.OnboardingConnectedIconSize), green)
                }
            }
            Text(name, color = MaterialTheme.colorScheme.textPrimary)
        }
    }
}
