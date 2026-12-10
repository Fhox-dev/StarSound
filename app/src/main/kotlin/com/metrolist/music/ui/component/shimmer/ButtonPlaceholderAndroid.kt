package com.metrolist.music.ui.component.shimmer

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.metrolist.music.ui.component.shimmer.ButtonPlaceholder as SharedButtonPlaceholder

@Composable
fun ButtonPlaceholder(modifier: Modifier = Modifier) {
    SharedButtonPlaceholder(
        modifier = modifier,
        height = ButtonDefaults.MinHeight,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    )
}
