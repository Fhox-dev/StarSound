package com.metrolist.music.shared.logic

import com.metrolist.music.constants.AudioQuality

enum class PerformanceOption(val key: String, val defaultEnabled: Boolean = true) {
    Glass("simplifyGlass"),
    Animations("simplifyNavigation"),
    Cards("simplifyCards"),
    Images("limitImagePreviews"),
    OnlineQuality("reduceOnlineQuality"),
    PlayerCover("playerLowResolutionCovers", defaultEnabled = false),
    Background("reduceBackgroundActivity"),
    Downloads("automaticDownloadsOnWifi"),
}

data class PerformanceProfiles(
    val lowPerformance: Boolean = false,
    val batterySaver: Boolean = false,
    val dataSaver: Boolean = false,
) {
    fun appliesTo(option: PerformanceOption): Boolean = when (option) {
        PerformanceOption.Glass, PerformanceOption.Animations, PerformanceOption.Cards -> lowPerformance
        PerformanceOption.Images -> lowPerformance || batterySaver || dataSaver
        PerformanceOption.Background -> batterySaver || dataSaver
        PerformanceOption.OnlineQuality, PerformanceOption.PlayerCover, PerformanceOption.Downloads -> dataSaver
    }
}

/** A saved switch selects a compromise. Only the matching profiles can activate it. */
data class PerformanceState(
    val profiles: PerformanceProfiles = PerformanceProfiles(),
    val selected: Set<PerformanceOption> = PerformanceOption.entries.filterTo(mutableSetOf()) { it.defaultEnabled },
) {
    fun active(option: PerformanceOption) = option in selected && profiles.appliesTo(option)

    val glass = active(PerformanceOption.Glass)
    val animations = active(PerformanceOption.Animations)
    val cards = active(PerformanceOption.Cards)
    val limitImages = active(PerformanceOption.Images)
    val lowerOnlineQuality = active(PerformanceOption.OnlineQuality)
    val smallerPlayerCover = active(PerformanceOption.PlayerCover)
    val limitBackground = active(PerformanceOption.Background)
    val wifiDownloads = active(PerformanceOption.Downloads)

    // The player keeps its own motion, backdrop and lyrics. Its cover has a separate data preference.
    fun copyForPlayer() = if (profiles.lowPerformance) copy(profiles = profiles.copy(lowPerformance = false)) else this

    fun streamingQuality(preferred: AudioQuality) = if (lowerOnlineQuality) AudioQuality.LOW else preferred
}

object FolioPerformancePolicy {
    fun recommendsLightweightMode(lowRamDevice: Boolean, supportsFullMotion: Boolean): Boolean =
        lowRamDevice || !supportsFullMotion
}
