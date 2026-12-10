package com.metrolist.music.ui.component

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One vector animation transfers the press into the source rebound and panel reveal. */
internal class IrideFolioContextMotion {
    val frame = Animatable(FolioContextFrame(), IrideFolioContextFrameConverter)
    var retainMenu by mutableStateOf(false)
        private set
    var panelReady by mutableStateOf(false)
        private set
    var sourceBounds: Rect? = null
    var touchPoint: Offset? = null
        private set
    var awaitingMenu = false
        private set
    private var downTime = 0L
    private var committed = false
    private var pressJob: Job? = null
    private var sourceScope: CoroutineScope? = null
    private var sourceReducedMotion = false

    fun recordDown(uptimeMillis: Long, position: Offset) {
        downTime = uptimeMillis
        touchPoint = sourceBounds?.topLeft?.plus(position)
    }

    fun press(scope: CoroutineScope, timeoutMillis: Long, reducedMotion: Boolean) {
        sourceScope = scope
        sourceReducedMotion = reducedMotion
        if (committed || reducedMotion) return
        pressJob?.cancel()
        // Scrollable clickables defer PressInteraction; finish at the real long-press deadline.
        val elapsed = if (downTime > 0L) SystemClock.uptimeMillis() - downTime else 0L
        val remaining = (timeoutMillis - elapsed).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        pressJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            frame.animateTo(
                FolioContextFrame(pressure = 1f),
                tween(remaining, easing = IrideFolioContextMotionSpec.AnticipationEasing),
            )
        }
    }

    fun commit() {
        pressJob?.cancel()
        committed = true
    }

    fun reserveForMenu() {
        awaitingMenu = true
    }

    fun attachMenu() {
        commit()
        awaitingMenu = false
        panelReady = false
        retainMenu = true
    }

    fun markPanelReady() {
        panelReady = true
    }

    fun abandon() {
        retainMenu = false
        awaitingMenu = false
        sourceScope?.let { release(it, sourceReducedMotion, force = true) }
    }

    fun release(scope: CoroutineScope, reducedMotion: Boolean, force: Boolean = false) {
        // Popup focus cancels the pointer; presentation owns the animation after recognition.
        if (committed && !force) return
        committed = false
        awaitingMenu = false
        pressJob?.cancel()
        pressJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (reducedMotion) frame.snapTo(FolioContextFrame())
            else frame.animateTo(FolioContextFrame(), IrideFolioContextMotionSpec.ReturnSpring)
        }
    }

    suspend fun present(visible: Boolean, reducedMotion: Boolean, lightweightMode: Boolean = false) {
        pressJob?.cancel()
        val target = FolioContextFrame(reveal = if (visible) 1f else 0f)
        if (reducedMotion) frame.snapTo(target)
        else frame.animateTo(
            target,
            when {
                lightweightMode -> IrideFolioContextMotionSpec.LightweightTween
                visible -> IrideFolioContextMotionSpec.OpenSpring
                else -> IrideFolioContextMotionSpec.CloseTween
            },
        )
        if (!visible) {
            committed = false
            awaitingMenu = false
            retainMenu = false
        }
    }
}
