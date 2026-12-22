package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.viewmodels.HomeContentSnapshot
import kotlinx.coroutines.flow.StateFlow

val LocalHomeContentSnapshot = staticCompositionLocalOf<HomeContentSnapshot?> { null }

/** Observe from the host, whose lifetime includes the entire detail stack. */
@Composable
internal fun ObserveHomeContent(snapshot: HomeContentSnapshot, stack: List<NavBackStackEntry>) {
    val host = LocalLifecycleOwner.current.lifecycle
    val index = stack.indexOfLast { it.destination.route == AppRoutes.Home }
    val home = stack.getOrNull(index)
    val covered = home != null && stack.getOrNull(index + 1)?.isIrideArtworkDetailPage() == true
    val current = home != null && index == stack.lastIndex
    DisposableEffect(snapshot, host, home, covered, current) {
        fun update() {
            when {
                covered -> snapshot.retainForDetail()
                !current || !host.currentState.isAtLeast(Lifecycle.State.STARTED) -> snapshot.setVisible(false)
                home.lifecycle.currentState == Lifecycle.State.RESUMED -> snapshot.setVisible(true)
            }
        }
        val observer = LifecycleEventObserver { _, _ -> update() }
        host.addObserver(observer)
        home?.lifecycle?.addObserver(observer)
        update()
        onDispose {
            host.removeObserver(observer)
            home?.lifecycle?.removeObserver(observer)
        }
    }
}

@Composable
fun <T> StateFlow<T>.collectDeferredHomeState(
    key: String,
    identity: (T) -> Any? = { Unit },
    mergeWhileVisible: (T, T) -> T = { current, _ -> current },
    applyPendingWhenHidden: Boolean = true,
    hasContent: (T) -> Boolean = { value ->
        when (value) {
            null -> false
            is Collection<*> -> value.isNotEmpty()
            is Map<*, *> -> value.isNotEmpty()
            else -> true
        }
    },
): State<T> {
    val snapshot = LocalHomeContentSnapshot.current
    val displayed = remember(snapshot, key, this) {
        snapshot?.state(key, this, hasContent, identity, mergeWhileVisible, applyPendingWhenHidden) ?: this
    }
    return displayed.collectAsStateWithLifecycle()
}
