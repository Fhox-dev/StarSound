package com.metrolist.music.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

class IrideTypographyTest {
    @Test
    fun keepsProvidedFontFamiliesAndDesignSizes() {
        val display = FontFamily.SansSerif
        val body = FontFamily.Monospace
        val typography = createIrideTypography(display, body)

        assertEquals(display, typography.displayLarge.fontFamily)
        assertEquals(display, typography.titleMedium.fontFamily)
        assertEquals(body, typography.bodyMedium.fontFamily)
        assertEquals(body, typography.labelSmall.fontFamily)
        assertEquals(57.sp, typography.displayLarge.fontSize)
        assertEquals(20.sp, typography.titleSmall.lineHeight)
        assertEquals(14.sp, typography.bodyMedium.fontSize)
    }
}