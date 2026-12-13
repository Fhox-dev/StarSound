/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import android.content.res.Resources
import androidx.annotation.StringRes
import com.metrolist.music.R

object WrappedRepository {
    private data class MessageResources(
        @StringRes val tease: Int,
        @StringRes val reveal: Int,
    )

    private val messages = listOf(
        MessageResources(R.string.wrapped_listening_01_tease, R.string.wrapped_listening_01_reveal),
        MessageResources(R.string.wrapped_listening_02_tease, R.string.wrapped_listening_02_reveal),
        MessageResources(R.string.wrapped_listening_03_tease, R.string.wrapped_listening_03_reveal),
        MessageResources(R.string.wrapped_listening_04_tease, R.string.wrapped_listening_04_reveal),
        MessageResources(R.string.wrapped_listening_05_tease, R.string.wrapped_listening_05_reveal),
        MessageResources(R.string.wrapped_listening_06_tease, R.string.wrapped_listening_06_reveal),
        MessageResources(R.string.wrapped_listening_07_tease, R.string.wrapped_listening_07_reveal),
        MessageResources(R.string.wrapped_listening_08_tease, R.string.wrapped_listening_08_reveal),
        MessageResources(R.string.wrapped_listening_09_tease, R.string.wrapped_listening_09_reveal),
        MessageResources(R.string.wrapped_listening_10_tease, R.string.wrapped_listening_10_reveal),
        MessageResources(R.string.wrapped_listening_11_tease, R.string.wrapped_listening_11_reveal),
        MessageResources(R.string.wrapped_listening_12_tease, R.string.wrapped_listening_12_reveal),
        MessageResources(R.string.wrapped_listening_13_tease, R.string.wrapped_listening_13_reveal),
        MessageResources(R.string.wrapped_listening_14_tease, R.string.wrapped_listening_14_reveal),
        MessageResources(R.string.wrapped_listening_15_tease, R.string.wrapped_listening_15_reveal),
        MessageResources(R.string.wrapped_listening_16_tease, R.string.wrapped_listening_16_reveal),
        MessageResources(R.string.wrapped_listening_17_tease, R.string.wrapped_listening_17_reveal),
        MessageResources(R.string.wrapped_listening_18_tease, R.string.wrapped_listening_18_reveal),
        MessageResources(R.string.wrapped_listening_19_tease, R.string.wrapped_listening_19_reveal),
        MessageResources(R.string.wrapped_listening_20_tease, R.string.wrapped_listening_20_reveal),
        MessageResources(R.string.wrapped_listening_21_tease, R.string.wrapped_listening_21_reveal),
    )

    fun getMessage(minutes: Long, resources: Resources): MessagePair {
        val choice = WrappedMessagePolicy.choose(minutes)
        val message = messages[choice.index - 1]
        return MessagePair(
            range = choice.range,
            tease = resources.getString(message.tease),
            reveal = resources.getString(message.reveal, minutes),
        )
    }
}
