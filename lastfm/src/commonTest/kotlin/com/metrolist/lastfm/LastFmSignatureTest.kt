package com.metrolist.lastfm

import kotlin.test.Test
import kotlin.test.assertEquals

class LastFmSignatureTest {
    @Test
    fun signatureUsesLastFmConcatenationAndMd5Hex() {
        assertEquals("e2fc714c4727ee9395f324cd2e7f331f", mapOf("a" to "bc").lastFmApiSignature("d"))
    }

    @Test
    fun signatureSortsParametersBeforeHashing() {
        val first = linkedMapOf("z" to "1", "a" to "2")
        val second = linkedMapOf("a" to "2", "z" to "1")

        assertEquals(first.lastFmApiSignature("secret"), second.lastFmApiSignature("secret"))
    }
}
