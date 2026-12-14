/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.IrideExpansionMotion
import com.metrolist.music.ui.component.LocalAnimatedVisibilityScope
import com.metrolist.music.ui.component.LocalPageTitleTransition
import com.metrolist.music.ui.component.LocalSharedTransitionScope
import com.metrolist.music.ui.component.rememberIrideExpansionCornerRadius
import com.metrolist.music.ui.screens.Screens
import com.metrolist.music.ui.theme.FolioShape
import com.metrolist.music.ui.utils.rememberReducedMotion

private const val SettingsPageHandoffMillis = 80
private const val SettingsPageOpenMillis = 140
private const val SettingsPageTransitionScale = 0.985f
private const val TileExpansionMillis = 320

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

// Keep the mosaic behind the expanding card. Other settings pages retain the standard handoff.
internal fun settingsPageEnter(showMosaic: Boolean) =
    if (showMosaic) {
        fadeIn(snap())
    } else {
        scaleIn(settingsPageMotion(entering = true), initialScale = SettingsPageTransitionScale) +
            fadeIn(snap(delayMillis = SettingsPageHandoffMillis))
    }

internal fun settingsPageExit(keepMosaic: Boolean) =
    if (keepMosaic) {
        fadeOut(snap(delayMillis = TileExpansionMillis))
    } else {
        scaleOut(settingsPageMotion(entering = false), targetScale = SettingsPageTransitionScale) +
            fadeOut(snap(delayMillis = SettingsPageHandoffMillis))
    }

@Composable
internal fun settingsSharedBounds(route: String, reducedMotion: Boolean, title: Boolean = false): Modifier {
    if (reducedMotion) return Modifier
    val shared = LocalSharedTransitionScope.current ?: return Modifier
    val visibility = LocalAnimatedVisibilityScope.current ?: return Modifier
    return with(shared) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState("settings-tile:$route:$title"),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> tween(TileExpansionMillis, easing = IrideExpansionMotion.OpeningEasing) },
            resizeMode = if (title) {
                SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit, Alignment.CenterStart)
            } else {
                SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.Center)
            },
            clipInOverlayDuringTransition = OverlayClip(if (title) RectangleShape else FolioShape(18.dp)),
            zIndexInOverlay = if (title) 1f else 0f,
            enter = fadeIn(tween(190, delayMillis = 70)),
            exit = fadeOut(tween(170)),
        )
    }
}

@Composable
internal fun AnimatedVisibilityScope.SettingsNavigationPanel(route: String, content: @Composable () -> Unit) {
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

    val tile = route.isSettingsTileRoute()
    val expansion = if (tile) settingsSharedBounds(route, reducedMotion) else Modifier
    val heading = if (tile) settingsSharedBounds(route, reducedMotion, title = true) else Modifier
    Box(Modifier.fillMaxSize().then(expansion).then(clipping).background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(LocalPageTitleTransition provides heading) { content() }
    }
}
