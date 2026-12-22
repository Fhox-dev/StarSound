package com.metrolist.music.ui.screens.search

import androidx.compose.ui.layout.LayoutCoordinates

/** Platform correction from Compose window coordinates to the gesture callback's screen space. */
internal expect fun LayoutCoordinates.screenWindowOffsetY(): Float
