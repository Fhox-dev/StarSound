package com.metrolist.music.ui.screens.wrapped.pages

import androidx.compose.runtime.Composable
import com.metrolist.music.ui.component.SHOW_FOLIO_TOP_END_EXTRAS
import com.metrolist.music.ui.screens.wrapped.MessagePair

@Composable
fun WrappedMinutesScreen(messagePair: MessagePair?, totalMinutes: Long, isVisible: Boolean) {
    SharedWrappedMinutesScreen(
        tease = messagePair?.tease.orEmpty(),
        reveal = messagePair?.reveal.orEmpty(),
        totalMinutes = totalMinutes,
        isVisible = isVisible,
        showTopEndExtras = SHOW_FOLIO_TOP_END_EXTRAS,
    )
}
