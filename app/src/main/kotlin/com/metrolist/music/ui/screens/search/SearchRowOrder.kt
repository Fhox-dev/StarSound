package com.metrolist.music.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// LazyRow follows the first visible key when a provider prepends results.
// Keep existing keys in display order, using the latest metadata for each card.
internal fun <T : Any> orderedSearchItems(previous: List<String>, items: List<T>, id: (T) -> String): List<T> {
    val pending = items.associateByTo(linkedMapOf(), id)
    return buildList {
        previous.forEach { key -> pending.remove(key)?.let { add(it) } }
        addAll(pending.values)
    }
}

@Composable
internal fun <T : Any> rememberSearchRowItems(items: List<T>, id: (T) -> String): List<T> {
    var previous by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val ordered = orderedSearchItems(previous, items, id)
    val ids = ordered.mapTo(arrayListOf(), id)
    if (previous != ids) SideEffect { previous = ids }
    return ordered
}
