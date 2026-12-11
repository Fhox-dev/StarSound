package com.metrolist.music.ui.component

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Host-resolved foreground color used over artwork surfaces. */
val LocalArtworkContentColor = staticCompositionLocalOf<Color?> { null }
