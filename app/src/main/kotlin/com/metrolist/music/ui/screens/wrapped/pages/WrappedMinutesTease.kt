/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import com.metrolist.music.ui.screens.wrapped.MessagePair
import com.metrolist.music.ui.theme.bbh_bartle

@Composable
fun WrappedMinutesTease(
    messagePair: MessagePair?,
    onNavigateForward: () -> Unit,
    isDataReady: Boolean,
) {
    SharedWrappedMinutesTease(
        message = messagePair?.tease ?: "",
        isVisible = messagePair != null && isDataReady,
        fontFamily = bbh_bartle,
        onNavigateForward = onNavigateForward,
    )
}
