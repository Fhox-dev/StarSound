package com.metrolist.music.ui.screens.search

import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen

internal actual fun LayoutCoordinates.screenWindowOffsetY(): Float =
    positionOnScreen().y - positionInWindow().y
