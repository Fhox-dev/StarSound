package com.metrolist.music.shared.logic

/** Platform-independent performance decisions for the Folio interface. */
object FolioPerformancePolicy {
    fun recommendsLightweightMode(lowRamDevice: Boolean, supportsFullMotion: Boolean): Boolean =
        lowRamDevice || !supportsFullMotion

    fun shouldUseLightweightMode(
        userSelectedLightweight: Boolean,
        automaticPowerSaveMode: Boolean,
        systemPowerSaveEnabled: Boolean,
    ): Boolean = userSelectedLightweight || (automaticPowerSaveMode && systemPowerSaveEnabled)
}
