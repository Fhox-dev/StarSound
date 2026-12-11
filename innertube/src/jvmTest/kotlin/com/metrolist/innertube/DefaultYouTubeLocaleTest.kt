package com.metrolist.innertube

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultYouTubeLocaleTest {
    @Test
    fun matchesJvmDefaultLocale() {
        val platformLocale = Locale.getDefault()
        val youtubeLocale = defaultYouTubeLocale()

        assertEquals(platformLocale.country, youtubeLocale.gl)
        assertEquals(platformLocale.toLanguageTag(), youtubeLocale.hl)
    }
}
