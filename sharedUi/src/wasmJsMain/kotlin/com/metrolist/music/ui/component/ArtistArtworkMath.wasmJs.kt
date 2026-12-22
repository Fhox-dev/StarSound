package com.metrolist.music.ui.component

import kotlin.math.pow

internal actual fun artistArtworkCubeRoot(value: Double): Double =
    if (value < 0.0) -(-value).pow(1.0 / 3.0) else value.pow(1.0 / 3.0)
