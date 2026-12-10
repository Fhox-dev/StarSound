package com.metrolist.music.ui.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import java.util.Locale

internal fun String.homeSentenceCase(): String =
    lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }

@Composable
internal fun IrideFolioDisplayHeadings(menuState: MenuState, content: @Composable () -> Unit) {
    val typography = MaterialTheme.typography.homeTypewriter()
    val headings = createFolioDisplayHeadings(typography)
    val entranceOrder = remember { IrideFolioSectionEntranceOrder() }
    DisposableEffect(menuState, typography) {
        val previous = menuState.sourceTypography
        menuState.sourceTypography = typography
        onDispose { menuState.sourceTypography = previous }
    }
    MaterialTheme(typography = typography) {
        CompositionLocalProvider(
            LocalFolioDisplayHeadings provides headings,
            LocalFolioTypewriterFont provides IBMPlexMonoFontFamily,
            LocalFolioSectionEntranceOrder provides entranceOrder,
            LocalTextStyle provides typography.bodyLarge,
        ) {
            content()
        }
    }
}
