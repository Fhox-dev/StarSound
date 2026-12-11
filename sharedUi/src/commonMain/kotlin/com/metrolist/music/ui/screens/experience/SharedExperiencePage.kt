package com.metrolist.music.ui.screens.experience

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.theme.textPrimary
import com.metrolist.music.ui.theme.textSecondary

@Composable
fun SharedExperiencePage(
    title: String,
    description: String? = null,
    illustration: @Composable () -> Unit,
    applyInsets: Boolean = true,
    details: @Composable ColumnScope.() -> Unit = {},
    actions: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .then(if (applyInsets) Modifier.safeDrawingPadding() else Modifier),
    ) {
        val compact = maxHeight < 640.dp ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f
        val illustrationHeight = (maxHeight * 0.42f).coerceIn(270.dp, 350.dp)
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxSize().align(Alignment.TopCenter)
                .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 28.dp, vertical = 24.dp),
        ) {
            Text(
                title,
                style = iridePageTitleTextStyle().copy(fontSize = 46.sp, lineHeight = 48.sp, letterSpacing = (-1.4).sp),
                color = MaterialTheme.colorScheme.textPrimary,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() },
            )
            Box(
                Modifier.fillMaxWidth().then(
                    if (compact) Modifier.height(illustrationHeight).padding(vertical = 24.dp)
                    else Modifier.weight(1f).padding(vertical = 28.dp),
                ),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.fillMaxWidth().heightIn(max = 360.dp).fillMaxHeight()) { illustration() }
            }
            if (description != null) {
                SharedExperienceBody(description)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                details()
            }
            Column(Modifier.fillMaxWidth().padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                actions()
            }
        }
    }
}

@Composable
fun SharedExperienceBody(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp, letterSpacing = 0.sp),
        color = MaterialTheme.colorScheme.textSecondary,
    )
}
