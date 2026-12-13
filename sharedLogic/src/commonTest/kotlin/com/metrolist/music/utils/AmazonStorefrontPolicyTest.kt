/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class AmazonStorefrontPolicyTest {
    @Test
    fun resolvesSpecificAndRegionalAmazonDomains() {
        assertEquals("amazon.com.au", AmazonStorefrontPolicy.domain("AU", "en"))
        assertEquals("amazon.co.uk", AmazonStorefrontPolicy.domain("GB", "en"))
        assertEquals("amazon.it", AmazonStorefrontPolicy.domain("IT", "it"))
        assertEquals("amazon.com", AmazonStorefrontPolicy.domain("", "en"))
    }

    @Test
    fun italianLanguageUsesItalianStoreWhenCountryIsUnavailable() {
        assertEquals("amazon.it", AmazonStorefrontPolicy.domain("", "it"))
    }
}
