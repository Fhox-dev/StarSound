package com.metrolist.music.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UpdateNetworkDecisionTest {
    @Test
    fun invalidConnectionAlwaysBlocksAutomaticUpdate() {
        assertEquals(
            UpdateNetworkStatus.NO_CONNECTION,
            classifyUpdateNetworkStatus(false, true, true, true, "it", "fr"),
        )
    }

    @Test
    fun unmeteredNetworksRemainAutomaticEvenIfCarrierReportsRoaming() {
        assertEquals(
            UpdateNetworkStatus.AUTOMATIC,
            classifyUpdateNetworkStatus(true, false, true, true, "it", "fr"),
        )
    }

    @Test
    fun meteredCellularNetworkRequiresConfirmationForRoamingOrCountryChange() {
        assertEquals(
            UpdateNetworkStatus.ROAMING_CONFIRMATION_REQUIRED,
            classifyUpdateNetworkStatus(true, true, true, true, "it", "it"),
        )
        assertEquals(
            UpdateNetworkStatus.ROAMING_CONFIRMATION_REQUIRED,
            classifyUpdateNetworkStatus(true, true, true, false, "it", "fr"),
        )
        assertEquals(
            UpdateNetworkStatus.AUTOMATIC,
            classifyUpdateNetworkStatus(true, true, true, false, "it", "IT"),
        )
    }

    @Test
    fun countryCodesAreNormalizedAndInvalidValuesAreIgnored() {
        assertEquals("it", normalizeUpdateCountryCode(" IT "))
        assertNull(normalizeUpdateCountryCode("USA"))
        assertNull(normalizeUpdateCountryCode("1!"))
        assertEquals(
            UpdateNetworkStatus.AUTOMATIC,
            classifyUpdateNetworkStatus(true, true, false, false, "it", "fr"),
        )
    }
}
