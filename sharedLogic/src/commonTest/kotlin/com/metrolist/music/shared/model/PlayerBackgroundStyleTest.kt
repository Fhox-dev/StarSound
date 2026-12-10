package com.metrolist.music.shared.model

import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerBackgroundStyleTest {
    @Test
    fun persistedNamesRemainStable() {
        assertEquals(
            listOf("DEFAULT", "GRADIENT", "ANIMATED_GRADIENT", "BLUR", "BETTER_ANIMATED_GRADIENT"),
            PlayerBackgroundStyle.entries.map { it.name },
        )
    }
}