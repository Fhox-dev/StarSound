/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import com.metrolist.music.ui.utils.rememberReducedMotion

/** Android adapter keeps the current app and system reduced-motion settings in control. */
@Composable
internal fun rememberIridePunchAnimation(scaleAmount: Float = 0.28f): IridePunchAnimation =
    rememberIridePunchAnimation(
        reducedMotion = rememberReducedMotion(),
        scaleAmount = scaleAmount,
    )
