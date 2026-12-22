/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.utils

import com.metrolist.music.utils.resizeYouTubeArtworkUrl

fun String.resize(
    width: Int? = null,
    height: Int? = null,
): String = resizeYouTubeArtworkUrl(width, height)
