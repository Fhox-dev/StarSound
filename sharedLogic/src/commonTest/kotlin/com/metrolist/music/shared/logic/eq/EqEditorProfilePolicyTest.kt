package com.metrolist.music.shared.logic.eq

import com.metrolist.music.eq.data.EQPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EqEditorProfilePolicyTest {
    private val baseBands = EQPreset.defaultBands()
    private val base = EqEditorWorkingProfile(id = "p1", name = "Studio", bands = baseBands)

    @Test
    fun profileConversionPreservesBandsAndSelectsMatchingPreset() {
        val saved = EqEditorProfilePolicy.toSavedProfile(base, "Studio")

        assertEquals(base.id, saved.id)
        assertEquals(base.bands, saved.bands)
        assertEquals(EQPreset.PRESET_STANDARD, EqEditorProfilePolicy.fromProfile(saved).presetId)
    }

    @Test
    fun mergeRefreshesCleanProfilesAndPreservesEditedProfiles() {
        val edited = base.copy(name = "Local edit", modified = true)
        val freshEdited = base.copy(name = "Remote edit")
        val freshAdded = base.copy(id = "p2", name = "New")

        val merged = EqEditorProfilePolicy.mergePreservingEdits(
            current = mapOf("edited" to edited, "clean" to base),
            fresh = mapOf("edited" to freshEdited, "clean" to freshEdited, "new" to freshAdded),
        )

        assertEquals(edited, merged.getValue("edited"))
        assertEquals(freshEdited, merged.getValue("clean"))
        assertEquals(freshAdded, merged.getValue("new"))
    }

    @Test
    fun bandSelectionAndGainKeepExistingBoundsAndSnapping() {
        assertEquals(base.bands.lastIndex, EqEditorProfilePolicy.selectBand(base, 99).selectedBand)

        val changed = EqEditorProfilePolicy.setBandGain(base, 0, 6.4, baseBands)

        assertEquals(6.0, changed.bands[0].gain)
        assertTrue(changed.modified)
    }

    @Test
    fun frequencyAndQAreClampedToEditorRanges() {
        val frequency = EqEditorProfilePolicy.setBandFrequency(base, 0, -100.0, baseBands)
        val q = EqEditorProfilePolicy.setBandQ(base, 0, 100.0, baseBands)

        assertEquals(EQPreset.MIN_FREQUENCY, frequency.bands[0].frequency)
        assertEquals(EQPreset.MAX_Q, q.bands[0].q)
    }

    @Test
    fun resetRestoresDefaultBandParameters() {
        val changedBands = baseBands.toMutableList().also {
            it[0] = it[0].copy(frequency = 80.0, gain = 4.0, q = 2.0)
        }
        val changed = EqEditorProfilePolicy.resetBand(base.copy(bands = changedBands), 0, baseBands)

        assertEquals(baseBands[0], changed.bands[0])
        assertFalse(changed.modified)
    }

    @Test
    fun boostValuesAndStepsStayClampedAndStable() {
        assertEquals(0.85f, EqEditorProfilePolicy.bassBoostForStep(99))
        assertEquals(1f, EqEditorProfilePolicy.setBassBoost(base, 2f).bassBoost)
        assertEquals(0f, EqEditorProfilePolicy.setTransientStrength(base, -1f).transientStrength)
    }

    @Test
    fun bandComparisonKeepsLegacyToleranceAndIgnoresFilterFlags() {
        val close = baseBands.toMutableList().also { it[0] = it[0].copy(gain = 0.009, enabled = false) }
        val outside = baseBands.toMutableList().also { it[0] = it[0].copy(gain = 0.011) }

        assertTrue(EqEditorProfilePolicy.sameBands(baseBands, close))
        assertFalse(EqEditorProfilePolicy.sameBands(baseBands, outside))
    }

    @Test
    fun frequencyAndQTrimMappingsRoundTripOnLogarithmicScales() {
        val frequencyBounds = EQPreset.frequencyBounds(3)
        val frequency = frequencyBounds.start * 1.7
        val frequencyFraction = EqEditorProfilePolicy.frequencyFraction(3, frequency)
        val q = 1.3
        val qFraction = EqEditorProfilePolicy.qFraction(q)

        assertTrue(kotlin.math.abs(EqEditorProfilePolicy.frequencyAtFraction(3, frequencyFraction) - frequency) < 0.001)
        assertTrue(kotlin.math.abs(EqEditorProfilePolicy.qAtFraction(qFraction) - q) < 0.001)
        assertEquals(0f, EqEditorProfilePolicy.frequencyFraction(3, frequencyBounds.start))
        assertEquals(1f, EqEditorProfilePolicy.qFraction(EQPreset.MAX_Q))
    }

    @Test
    fun standardPresetResetsBoostsWhileOtherPresetsKeepThem() {
        val edited = base.copy(bassBoost = 0.5f, transientStrength = 0.75f, modified = true)
        val balanced = EqEditorProfilePolicy.applyPreset(edited, EQPreset.PRESET_BALANCED)!!
        val standard = EqEditorProfilePolicy.applyPreset(edited, EQPreset.PRESET_STANDARD)!!

        assertEquals(0.5f, balanced.workingProfile.bassBoost)
        assertEquals(0.75f, balanced.workingProfile.transientStrength)
        assertEquals(false, balanced.workingProfile.modified)
        assertEquals(0f, standard.workingProfile.bassBoost)
        assertEquals(0f, standard.workingProfile.transientStrength)
        assertEquals(standard.workingProfile.bands, standard.baseBands)
    }

    @Test
    fun customAndUnknownPresetHandlingKeepExistingBehavior() {
        val edited = base.copy(modified = false)
        val custom = EqEditorProfilePolicy.applyPreset(edited, EQPreset.PRESET_CUSTOM)!!

        assertEquals(EQPreset.PRESET_CUSTOM, custom.workingProfile.presetId)
        assertTrue(custom.workingProfile.modified)
        assertEquals(edited.bands, custom.baseBands)
        assertEquals(null, EqEditorProfilePolicy.applyPreset(edited, "missing"))
    }
}
