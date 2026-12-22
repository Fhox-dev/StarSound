package com.metrolist.music.ui.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.metrolist.music.ui.screens.Screens

internal val LocalHomeEntrance = staticCompositionLocalOf<HomeEntrance?> { null }

internal class HomeEntrance(val reduced: Boolean, val welcome: TabWelcome) {
    val play get() = welcome.play
    var heroPresented = false
}

@Composable
internal fun rememberHomeEntrance(list: LazyListState, reduced: Boolean): HomeEntrance {
    val welcome = rememberTabWelcome(Screens.Home, reduced) {
        list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0
    }
    return remember(welcome) { HomeEntrance(reduced, welcome) }
}
