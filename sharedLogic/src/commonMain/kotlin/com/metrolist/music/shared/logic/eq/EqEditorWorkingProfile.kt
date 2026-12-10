package com.metrolist.music.shared.logic.eq

import com.metrolist.music.eq.data.EQPreset
import com.metrolist.music.eq.data.ParametricEQBand
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.round
import kotlin.math.pow

/** Editable, in-memory EQ state for one output device. */
data class EqEditorWorkingProfile(
    val id: String,
    val name: String,
    val bands: List<ParametricEQBand> = EQPreset.defaultBands(),
    val selectedBand: Int = 0,
    val bassBoost: Float = 0f,
    val transientStrength: Float = 0f,
    val presetId: String = EQPreset.PRESET_STANDARD,
    val modified: Boolean = false,
)

data class EqPresetApplication(
    val workingProfile: EqEditorWorkingProfile,
    val baseBands: List<ParametricEQBand>,
)

/** Pure state transformations used by the Android editor and future shared UI. */
object EqEditorProfilePolicy {
    fun applyPreset(
        profile: EqEditorWorkingProfile,
        presetId: String,
    ): EqPresetApplication? {
        if (presetId == EQPreset.PRESET_CUSTOM) {
            return EqPresetApplication(
                workingProfile = profile.copy(presetId = EQPreset.PRESET_CUSTOM, modified = true),
                baseBands = profile.bands,
            )
        }
        val bands = EQPreset.bandsForPreset(presetId) ?: return null
        val isStandard = presetId == EQPreset.PRESET_STANDARD
        return EqPresetApplication(
            workingProfile = profile.copy(
                bands = bands,
                presetId = presetId,
                modified = false,
                bassBoost = if (isStandard) 0f else profile.bassBoost,
                transientStrength = if (isStandard) 0f else profile.transientStrength,
            ),
            baseBands = bands,
        )
    }

    fun fromProfile(profile: SavedEQProfile): EqEditorWorkingProfile = EqEditorWorkingProfile(
        id = profile.id,
        name = profile.name,
        bands = profile.bands,
        bassBoost = profile.bassBoostIntensity.toFloat(),
        transientStrength = profile.transientStrength.toFloat(),
        presetId = EQPreset.matchPreset(profile.bands) ?: EQPreset.PRESET_CUSTOM,
        modified = false,
    )

    fun mergePreservingEdits(
        current: Map<String, EqEditorWorkingProfile>,
        fresh: Map<String, EqEditorWorkingProfile>,
    ): Map<String, EqEditorWorkingProfile> {
        if (current.isEmpty()) return fresh
        val merged = current.toMutableMap()
        fresh.forEach { (key, profile) ->
            val existing = current[key]
            if (existing == null || !existing.modified) merged[key] = profile
        }
        return merged
    }

    fun selectBand(profile: EqEditorWorkingProfile, index: Int): EqEditorWorkingProfile =
        profile.copy(selectedBand = index.coerceIn(0, profile.bands.lastIndex))

    fun setBandGain(
        profile: EqEditorWorkingProfile,
        index: Int,
        gainDb: Double,
        baseBands: List<ParametricEQBand>,
    ): EqEditorWorkingProfile {
        val bands = profile.bands.toMutableList().also {
            it[index] = it[index].copy(
                gain = (round(gainDb / EQPreset.GAIN_STEP) * EQPreset.GAIN_STEP)
                    .coerceIn(-EQPreset.MAX_GAIN_DB, EQPreset.MAX_GAIN_DB),
            )
        }
        return profile.copy(bands = bands, modified = !sameBands(bands, baseBands))
    }

    fun setBandFrequency(
        profile: EqEditorWorkingProfile,
        index: Int,
        frequency: Double,
        baseBands: List<ParametricEQBand>,
    ): EqEditorWorkingProfile {
        val bounds = EQPreset.frequencyBounds(index)
        val bands = profile.bands.toMutableList().also {
            it[index] = it[index].copy(frequency = frequency.coerceIn(bounds.start, bounds.endInclusive))
        }
        return profile.copy(bands = bands, modified = !sameBands(bands, baseBands))
    }

    fun setBandQ(
        profile: EqEditorWorkingProfile,
        index: Int,
        q: Double,
        baseBands: List<ParametricEQBand>,
    ): EqEditorWorkingProfile {
        val bands = profile.bands.toMutableList().also {
            it[index] = it[index].copy(q = q.coerceIn(EQPreset.MIN_Q, EQPreset.MAX_Q))
        }
        return profile.copy(bands = bands, modified = !sameBands(bands, baseBands))
    }

    fun resetBand(
        profile: EqEditorWorkingProfile,
        index: Int,
        baseBands: List<ParametricEQBand>,
    ): EqEditorWorkingProfile {
        val bands = profile.bands.toMutableList().also {
            it[index] = it[index].copy(
                gain = 0.0,
                frequency = EQPreset.DEFAULT_BAND_FREQUENCIES[index],
                q = EQPreset.DEFAULT_Q,
            )
        }
        return profile.copy(bands = bands, modified = !sameBands(bands, baseBands))
    }

    fun setBassBoost(profile: EqEditorWorkingProfile, value: Float): EqEditorWorkingProfile =
        profile.copy(bassBoost = value.coerceIn(0f, 1f), modified = true)

    fun setTransientStrength(profile: EqEditorWorkingProfile, value: Float): EqEditorWorkingProfile =
        profile.copy(transientStrength = value.coerceIn(0f, 1f), modified = true)

    fun bassBoostForStep(step: Int): Float = when (step) {
        0 -> 0f
        1 -> 0.25f
        2 -> 0.5f
        else -> 0.85f
    }

    fun frequencyFraction(index: Int, frequency: Double): Float {
        val bounds = EQPreset.frequencyBounds(index)
        return (ln(frequency / bounds.start) / ln(bounds.endInclusive / bounds.start))
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun frequencyAtFraction(index: Int, fraction: Float): Double {
        val bounds = EQPreset.frequencyBounds(index)
        return bounds.start * (bounds.endInclusive / bounds.start).pow(fraction.toDouble())
    }

    fun qFraction(q: Double): Float =
        ((ln(q) - ln(EQPreset.MIN_Q)) / (ln(EQPreset.MAX_Q) - ln(EQPreset.MIN_Q)))
            .toFloat()
            .coerceIn(0f, 1f)

    fun qAtFraction(fraction: Float): Double =
        EQPreset.MIN_Q * (EQPreset.MAX_Q / EQPreset.MIN_Q).pow(fraction.toDouble())

    fun toSavedProfile(profile: EqEditorWorkingProfile, displayName: String): SavedEQProfile {
        val bassBoostDb = profile.bassBoost.toDouble() * EQPreset.MAX_BASS_BOOST_DB
        return SavedEQProfile(
            id = profile.id,
            name = displayName,
            deviceModel = displayName,
            bands = profile.bands,
            preamp = EQPreset.autoPreampDb(profile.bands, bassBoostDb),
            isCustom = true,
            bassBoostIntensity = profile.bassBoost.toDouble(),
            transientStrength = profile.transientStrength.toDouble(),
        )
    }

    fun sameBands(a: List<ParametricEQBand>, b: List<ParametricEQBand>): Boolean {
        if (a.size != b.size) return false
        a.forEachIndexed { index, band ->
            val other = b[index]
            if (abs(band.gain - other.gain) > 0.01 ||
                abs(band.frequency - other.frequency) > 0.01 ||
                abs(band.q - other.q) > 0.01
            ) return false
        }
        return true
    }
}
