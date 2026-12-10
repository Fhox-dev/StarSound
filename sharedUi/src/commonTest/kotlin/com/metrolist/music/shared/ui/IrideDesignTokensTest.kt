package com.metrolist.music.shared.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class IrideDesignTokensTest {
    @Test
    fun folioLowPerformanceSurfaceRetainsExistingArgb() {
        assertEquals(Color(0xFF101012), IrideDesignTokens.FolioLowPerformanceSurface)
    }
}
