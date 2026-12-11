package com.metrolist.music.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.metrolist.music.R
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.isActive

internal val LocalExperienceVisible = staticCompositionLocalOf { true }

@Composable
internal fun rememberNavigationIllustrationPhase(key: Any? = null): Animatable<Float, *> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reducedMotion = rememberReducedMotion()
    val visible = LocalExperienceVisible.current
    val phase = remember(key) { Animatable(0f) }
    LaunchedEffect(key, reducedMotion, lifecycle, visible) {
        if (reducedMotion || !visible) phase.snapTo(0.52f)
        else lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                phase.snapTo(0f)
                phase.animateTo(1f, tween(5200, easing = LinearEasing))
            }
        }
    }
    return phase
}

/** One gesture per composition; motion pauses when the screen is no longer visible. */
@Composable
internal fun NavigationMotionIllustration(demo: NavigationDemo) {
    val phase = rememberNavigationIllustrationPhase(demo)
    val description = stringResource(when (demo) {
        NavigationDemo.Account -> R.string.experience_diagram_account
        NavigationDemo.Back -> R.string.experience_diagram_back
        NavigationDemo.Settings -> R.string.experience_diagram_settings
    })
    Box(
        Modifier.fillMaxSize().clipToBounds()
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        when (demo) {
            NavigationDemo.Account -> SharedNavigationIdentityIllustration(phase.value) { artwork, tint, modifier ->
                val icon = when (artwork) {
                    NavigationIdentityArtwork.Iride -> R.drawable.ic_logo
                    NavigationIdentityArtwork.YouTubeMusic -> R.drawable.youtube_music_logo
                    NavigationIdentityArtwork.Spotify -> R.drawable.spotify_logo
                }
                Icon(painterResource(icon), contentDescription = null, modifier = modifier, tint = tint)
            }
            else -> SharedGestureCutaway(demo, phase.value)
        }
    }
}
