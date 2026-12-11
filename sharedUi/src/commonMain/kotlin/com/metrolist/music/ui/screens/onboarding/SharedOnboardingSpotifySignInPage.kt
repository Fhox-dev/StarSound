package com.metrolist.music.ui.screens.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.theme.textSecondary

@Composable
fun BoxScope.SharedOnboardingSpotifySignInPage(
    title: String,
    description: String,
    codeSentMessage: String?,
    value: String,
    onValueChange: (String) -> Unit,
    fieldLabel: String,
    keyboardType: KeyboardType,
    fieldEnabled: Boolean,
    onSubmit: () -> Unit,
    errorMessage: String?,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.widthIn(max = 520.dp).fillMaxWidth().align(Alignment.TopCenter)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(title, style = iridePageTitleTextStyle())
        Text(description, color = MaterialTheme.colorScheme.textSecondary)
        if (codeSentMessage != null) {
            Text(
                codeSentMessage,
                color = MaterialTheme.colorScheme.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SharedOnboardingAccountField(
            value = value,
            onValueChange = onValueChange,
            label = fieldLabel,
            keyboardType = keyboardType,
            enabled = fieldEnabled,
            submit = onSubmit,
        )
        if (errorMessage != null) {
            Text(
                errorMessage,
                color = MaterialTheme.colorScheme.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        actions()
    }
}
