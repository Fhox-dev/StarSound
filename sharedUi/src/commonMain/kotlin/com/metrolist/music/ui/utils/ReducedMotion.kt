package com.metrolist.music.ui.utils

import androidx.compose.runtime.staticCompositionLocalOf

/** Platform hosts provide app and system motion preferences to shared UI. */
val LocalReducedMotion = staticCompositionLocalOf { false }