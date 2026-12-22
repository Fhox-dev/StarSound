@file:JvmName("AndroidSearchBackPullKt")

package com.metrolist.music.ui.screens.search

import android.os.Build
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect

/** The open editor owns Back so the IME cannot finish the gesture before the scene sees it. */
@Composable
internal fun SearchEditorPredictiveBack(
    enabled: Boolean,
    revision: Int,
    onStart: () -> Unit,
    onProgress: (Float, Int, Float) -> Unit,
    onCancel: () -> Unit,
    onCommit: () -> Unit,
) {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
    val view = LocalView.current
    val start by rememberUpdatedState(onStart)
    val sample by rememberUpdatedState(onProgress)
    val cancel by rememberUpdatedState(onCancel)
    val commit by rememberUpdatedState(onCommit)
    LifecycleResumeEffect(view, revision) {
        val dispatcher = view.findOnBackInvokedDispatcher()
        var gestureInProgress = false
        val callback = object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) {
                gestureInProgress = true
                start()
                onBackProgressed(backEvent)
            }

            override fun onBackProgressed(backEvent: BackEvent) {
                if (gestureInProgress) sample(backEvent.touchY, backEvent.swipeEdge, backEvent.progress)
            }

            override fun onBackCancelled() {
                if (!gestureInProgress) return
                gestureInProgress = false
                cancel()
            }

            override fun onBackInvoked() {
                if (!gestureInProgress) return
                gestureInProgress = false
                commit()
            }
        }
        dispatcher?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
        onPauseOrDispose {
            dispatcher?.unregisterOnBackInvokedCallback(callback)
            if (gestureInProgress) {
                gestureInProgress = false
                cancel()
            }
        }
    }
}
