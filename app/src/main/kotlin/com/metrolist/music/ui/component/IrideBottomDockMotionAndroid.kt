package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import com.metrolist.music.ui.utils.rememberReducedMotion

/** Supplies Iride and system reduced-motion settings to the shared animation. */
@Composable
internal fun rememberIrideBottomDockMotion(): IrideBottomDockMotion =
    rememberIrideBottomDockMotion(reducedMotion = rememberReducedMotion())
