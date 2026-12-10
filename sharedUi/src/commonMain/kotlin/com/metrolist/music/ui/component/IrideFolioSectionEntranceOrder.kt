package com.metrolist.music.ui.component

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

internal data class IrideFolioEntranceSlot(
    val top: Float,
    val visible: Boolean,
    val ready: Boolean,
)

internal data class IrideFolioEntranceCandidate(
    val key: String,
    val slot: IrideFolioEntranceSlot,
)

internal fun nextIrideFolioEntrance(
    slots: List<IrideFolioEntranceCandidate>,
    started: Set<String>,
): IrideFolioEntranceCandidate? =
    slots
        .asSequence()
        .filter { it.slot.visible && it.key !in started }
        .minWithOrNull(compareBy({ it.slot.top }, { it.key }))

val LocalFolioSectionEntranceOrder =
    staticCompositionLocalOf<IrideFolioSectionEntranceOrder?> { null }

/** Order only visible blocks: a fast fling never waits for sections already above the viewport. */
class IrideFolioSectionEntranceOrder {
    private val slots = mutableStateMapOf<String, IrideFolioEntranceSlot>()
    private val started = mutableStateMapOf<String, Boolean>()

    fun position(key: String, top: Float, visible: Boolean, ready: Boolean) {
        if (started[key] == true) return
        slots[key] = IrideFolioEntranceSlot(top, visible, ready)
    }

    fun readiness(key: String, ready: Boolean) {
        slots[key]?.let { slots[key] = it.copy(ready = ready) }
    }

    fun presented(key: String) {
        started[key] = true
    }

    fun remove(key: String) {
        slots.remove(key)
        started.remove(key)
    }

    private fun canStart(key: String): Boolean {
        if (started[key] == true) return true
        val next =
            nextIrideFolioEntrance(
                slots = slots.map { (slotKey, slot) -> IrideFolioEntranceCandidate(slotKey, slot) },
                started = started.keys,
            )
        return next?.key == key && next.slot.ready
    }

    suspend fun awaitTurn(key: String) {
        // Collect all layout positions before choosing the first block, not callback arrival order.
        withFrameNanos {}
        while (true) {
            snapshotFlow { canStart(key) }.first { it }
            if (started[key] == true) return
            delay(32)
            // Scroll or new content may have changed the visible order during this short stagger.
            if (canStart(key)) {
                started[key] = true
                return
            }
        }
    }
}
