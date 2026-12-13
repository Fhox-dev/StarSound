/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.LocalIrideFolioScrimColor
import com.metrolist.music.ui.component.LocalSharedTopGradient
import com.metrolist.music.ui.component.SharedTopScreenGradient
import com.metrolist.music.ui.component.rememberIrideExpansionCornerRadius
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.rememberReducedMotion

private const val SettingsPageHandoffMillis = 80
private const val SettingsPageOpenMillis = 140
private const val SettingsPageTransitionScale = 0.985f

internal fun String?.isSettingsRoute(): Boolean =
    this == Screens.Account.route || this?.startsWith("settings/") == true

private fun <T> settingsPageMotion(entering: Boolean) = if (entering) {
    tween<T>(
        durationMillis = SettingsPageOpenMillis,
        delayMillis = SettingsPageHandoffMillis,
        easing = IrideExpansionMotion.OpeningEasing,
    )
} else {
    tween<T>(SettingsPageHandoffMillis, easing = IrideExpansionMotion.ClosingEasing)
}

// Switch both panels' visibility at the same instant, with fully opaque frames on either side.
internal fun settingsPageEnter() =
    scaleIn(settingsPageMotion(entering = true), initialScale = SettingsPageTransitionScale) +
        fadeIn(snap(delayMillis = SettingsPageHandoffMillis))

internal fun settingsPageExit() =
    scaleOut(settingsPageMotion(entering = false), targetScale = SettingsPageTransitionScale) +
        fadeOut(snap(delayMillis = SettingsPageHandoffMillis))

@Composable
internal fun AnimatedVisibilityScope.SettingsNavigationPanel(content: @Composable () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val clipping = if (reducedMotion) {
        Modifier
    } else {
        val deviceRadius = rememberIrideExpansionCornerRadius()
        val radius by transition.animateDp(
            transitionSpec = { settingsPageMotion(entering = targetState == EnterExitState.Visible) },
            label = "settingsPanelCorners",
        ) { if (it == EnterExitState.Visible) 0.dp else deviceRadius }
        Modifier.graphicsLayer {
            val corner = radius
            shape = if (corner > 0.dp) FolioShape(corner) else RectangleShape
            clip = corner > 0.dp
        }
    }

    val gradientEnabled = LocalSharedTopGradient.current
    val baseColor = if (gradientEnabled) Color.Black else MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize().then(clipping).background(baseColor)) {
        if (gradientEnabled) SharedTopScreenGradient(LocalIrideFolioScrimColor.current)
        content()
    }
}
