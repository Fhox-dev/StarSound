package com.metrolist.music.viewmodels

import com.metrolist.music.utils.DeferredHomeContent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Refresh jobs keep running; only publication to Home is deferred. Access on the main thread. */
class HomeContentSnapshot(private val scope: CoroutineScope) {
    private class Binding<T>(
        initial: T,
        hasContent: (T) -> Boolean,
        identity: (T) -> Any?,
        mergeWhileVisible: (T, T) -> T,
        applyPendingWhenHidden: Boolean,
    ) {
        val content = DeferredHomeContent(initial, hasContent, identity, mergeWhileVisible, applyPendingWhenHidden)
        val displayed = MutableStateFlow(initial)

        fun setVisible(visible: Boolean, returningFromDetail: Boolean = false) {
            displayed.value = content.setVisible(visible, returningFromDetail)
        }
    }

    private val bindings = mutableMapOf<String, Binding<*>>()
    private var visible = true
    private var retained = false

    /** A detail's back preview still shows this exact feed, even after Home leaves composition. */
    fun retainForDetail() {
        retained = true
    }

    fun setVisible(value: Boolean) {
        visible = value
        bindings.values.forEach { it.setVisible(value, returningFromDetail = retained) }
        retained = false
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> state(
        key: String,
        source: StateFlow<T>,
        hasContent: (T) -> Boolean,
        identity: (T) -> Any? = { Unit },
        mergeWhileVisible: (T, T) -> T = { current, _ -> current },
        applyPendingWhenHidden: Boolean = true,
    ): StateFlow<T> {
        bindings[key]?.let { return (it as Binding<T>).displayed.asStateFlow() }
        val binding = Binding(source.value, hasContent, identity, mergeWhileVisible, applyPendingWhenHidden)
        binding.setVisible(visible)
        bindings[key] = binding
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            source.collect { binding.displayed.value = binding.content.update(it, retained) }
        }
        return binding.displayed.asStateFlow()
    }
}
