package com.metrolist.music.shared.logic.eq

import com.metrolist.music.eq.data.EQPreset
import com.metrolist.music.eq.data.ParametricEQBand
import kotlinx.serialization.Serializable

/** Persistable EQ profile model shared by platform repositories and UI. */
@Serializable
data class SavedEQProfile(
    val id: String,
    val name: String,
    val deviceModel: String,
    val bands: List<ParametricEQBand>,
    val preamp: Double = 0.0,
    val isCustom: Boolean = false,
    val isActive: Boolean = false,
    val addedTimestamp: Long = currentEpochMillis(),
    /** 0..1 low-shelf boost intensity around 90 Hz */
    val bassBoostIntensity: Double = 0.0,
    /** 0..1 transient-shaping strength (advanced "duration" parameter) */
    val transientStrength: Double = 0.0,
) {
    fun bassBoostDb(): Double = bassBoostIntensity * EQPreset.MAX_BASS_BOOST_DB
}

private fun currentEpochMillis(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()
