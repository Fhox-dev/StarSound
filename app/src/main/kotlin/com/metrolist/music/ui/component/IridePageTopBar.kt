package com.metrolist.music.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.utils.rememberReducedMotion

internal val LocalTopBarLowPerformanceSurfaceColor = staticCompositionLocalOf<Color?> { null }

/**
 * Folio controls only. Legacy title/background arguments remain source-compatible, but never
 * recreate a compact page title or a full-width surface. titleContent is for search/selection.
 */
@Composable
fun IridePageTopBar(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    backgroundColor: Color = IridePageLayoutDefaults.BarColor,
    strokeColor: Color = Color.White.copy(alpha = 0.08f),
    titleProgress: Float = progress,
    navigationIcon: (@Composable () -> Unit)? = null,
    detachedAction: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    menuSections: List<List<StarSoundFolioMenuAction>> = emptyList(),
    titleContent: (@Composable () -> Unit)? = null,
    reducedMotion: Boolean = rememberReducedMotion(),
) {
    val backdrop = LocalScreenFrostBackdrop.current
    val lowPerformanceSurface = LocalTopBarLowPerformanceSurfaceColor.current
    val surfaceProgress = if (LocalArtistControlMotion.current != null) 1f else progress
    IridePageTopBar(progress = progress, modifier = modifier) {
        if (navigationIcon != null) {
            StarSoundFolioCompactControls {
                CompositionLocalProvider(LocalRippleConfiguration provides null) {
                    Box(
                        Modifier.size(StarSoundFolio.ControlSurfaceSize)
                            .trackArtistSourceControl("back")
                            .artistControlMotion("back")
                            .starSoundFolioControlSurface(
                                surfaceProgress,
                                backdrop,
                                lowPerformanceSurface = lowPerformanceSurface,
                            )
                    ) {
                        navigationIcon()
                    }
                }
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            titleContent?.invoke()
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            detachedAction?.let { action ->
                Box(
                    modifier = Modifier.size(StarSoundFolio.ControlSurfaceSize)
                        .starSoundFolioControlSurface(
                            surfaceProgress,
                            backdrop,
                            shape = CircleShape,
                            lowPerformanceSurface = lowPerformanceSurface,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    StarSoundFolioCompactControls {
                        CompositionLocalProvider(LocalRippleConfiguration provides null) { action() }
                    }
                }
            }
            Row(
                modifier = Modifier.trackArtistSourceControl("menu", menuSections.isNotEmpty())
                    .artistControlMotion("menu").starSoundFolioControlSurface(
                        surfaceProgress,
                        backdrop,
                        lowPerformanceSurface = lowPerformanceSurface,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StarSoundFolioCompactControls(normalizeHeaderActionIcons = true) {
                    CompositionLocalProvider(LocalRippleConfiguration provides null) {
                        Row(content = actions)
                    }
                }
                StarSoundFolioOverflowMenu(menuSections)
            }
        }
    }
}

@Composable
private fun Modifier.trackArtistSourceControl(kind: String, enabled: Boolean = true): Modifier {
    val navigation = LocalArtistPortraitNavigation.current
    val tracking = enabled && navigation != null && LocalArtistControlMotion.current == null
    val key = remember { Any() }
    DisposableEffect(navigation, tracking) {
        onDispose { navigation?.removeControl(key) }
    }
    return if (tracking) onGloballyPositioned { navigation.updateControl(key, kind, it.boundsInWindow()) } else this
}

/**
 * Transparent geometry for contextual bars. The caller supplies control groups; page-wide scrims,
 * elevation and divider backgrounds are deliberately excluded by the Folio protocol.
 */
@Composable
fun IridePageTopBar(
    progress: Float,
    modifier: Modifier = Modifier,
    backgroundColor: Color = IridePageLayoutDefaults.BarColor,
    strokeColor: Color = Color.White.copy(alpha = 0.08f),
    horizontalPadding: androidx.compose.ui.unit.Dp = IridePageLayoutDefaults.HorizontalPadding,
    content: @Composable RowScope.() -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides (LocalArtworkContentColor.current ?: Color.White),
        LocalMinimumInteractiveComponentSize provides 0.dp,
        LocalPageControlsProgress provides progress,
    ) {
        Row(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(top = iridePageStatusBarTopPadding() + StarSoundFolio.ControlsTopSpacing)
                    .height(StarSoundFolio.ControlsHeight)
                    .padding(horizontal = horizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
