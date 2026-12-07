package com.metrolist.music.ui.player

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.toSize

@Stable
class IrideBridgeState {
    var miniPlayerAlpha by mutableStateOf(1f)
    var miniArt by mutableStateOf<Rect?>(null)
    var playerArt by mutableStateOf<Rect?>(null)
    var miniInfo by mutableStateOf<Rect?>(null)
    var playerInfo by mutableStateOf<Rect?>(null)

    // Live playback fraction, reported every frame by the mini pill's own ring (PillPlayButton) —
    // lets the bridge overlay's ring (drawn on the moving cover, see IrideMiniPlayerBridgeOverlay)
    // start already in sync instead of snapping from 0 the instant the expand begins.
    var progress by mutableStateOf(0f)

    var panelActive by mutableStateOf(false)
    // Keep curtain controls disabled through the fullscreen exit animation.
    var mp3FullscreenActive by mutableStateOf(false)
}

internal fun Modifier.irideReportRect(target: (Rect) -> Unit): Modifier =
    this.onGloballyPositioned { target(Rect(it.positionInWindow(), it.size.toSize())) }
