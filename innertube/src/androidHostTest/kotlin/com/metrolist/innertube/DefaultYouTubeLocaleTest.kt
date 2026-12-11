package com.metrolist.innertube

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultYouTubeLocaleTest {
    @Test
    fun matchesAndroidDefaultLocale() {
        val platformLocale = Locale.getDefault()
        val youtubeLocale = defaultYouTubeLocale()

        assertEquals(platformLocale.country, youtubeLocale.gl)
        assertEquals(platformLocale.toLanguageTag(), youtubeLocale.hl)
    }
}
