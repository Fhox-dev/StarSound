package com.metrolist.music.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion

@Immutable
internal data class PlaylistPageCapabilities(
    val showHeader: Boolean = true,
    val showPlaybackControls: Boolean = true,
    val showSecondaryControls: Boolean = false,
    val showFilters: Boolean = false,
)

// Keep the controls composed while the cover scrolls away so the editor retains focus.
internal fun LazyListScope.playlistPageSections(
    capabilities: PlaylistPageCapabilities,
    header: @Composable LazyItemScope.() -> Unit,
    playbackControls: @Composable LazyItemScope.() -> Unit,
    secondaryControls: (@Composable LazyItemScope.() -> Unit)? = null,
    filters: (@Composable LazyItemScope.() -> Unit)? = null,
    filterKey: String = "genre_pills",
    secondaryControlsKey: String = "playlist_secondary_controls",
) {
    item(key = "playlist_header") {
        val scope = this
        val simple = rememberReducedMotion() || LocalPerformance.current.animations
        Column {
            if (simple) {
                if (capabilities.showHeader) header(scope)
            } else {
                AnimatedVisibility(
                    visible = capabilities.showHeader,
                    enter = expandVertically(tween(360, easing = IrideMotion.EaseOutQuart), Alignment.Bottom) + fadeIn(tween(230)),
                    exit = shrinkVertically(tween(330, easing = IrideMotion.EaseOutQuart), Alignment.Bottom) + fadeOut(tween(165)),
                ) { header(scope) }
            }
            if (capabilities.showPlaybackControls) playbackControls(scope)
        }
    }
    if (capabilities.showSecondaryControls && secondaryControls != null) {
        item(key = secondaryControlsKey) { secondaryControls() }
    }
    if (capabilities.showFilters && filters != null) {
        item(key = filterKey) { filters() }
    }
}
