package com.metrolist.music.playback

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedPlaybackPolicyTest {
    @Test
    fun rapidSelectionWindowStartsWhenAudioStarts() {
        assertTrue(isRapidDissolveSelection(10_000, playbackStartedAtMillis = null))
        assertTrue(isRapidDissolveSelection(11_999, playbackStartedAtMillis = 10_000))
        assertFalse(isRapidDissolveSelection(12_000, playbackStartedAtMillis = 10_000))
    }

    @Test
    fun sleepTimerFadeKeepsExistingBoundaries() {
        assertEquals(1f, SleepTimerPolicy.volumeMultiplierForRemainingTime(60_000))
        assertEquals(0.5f, SleepTimerPolicy.volumeMultiplierForRemainingTime(30_000))
        assertEquals(0f, SleepTimerPolicy.volumeMultiplierForRemainingTime(0))
        assertEquals(0f, SleepTimerPolicy.volumeMultiplierForRemainingTime(-1))
        assertEquals(1_000L, SleepTimerPolicy.TICK_INTERVAL_MILLIS)
    }

    @Test
    fun fadeEnvelopeRetainsItsExistingShapeAndBounds() {
        assertEquals(0f, playbackFadeInGain(0f))
        assertEquals(1f, playbackFadeInGain(1f))
        assertEquals(0f, playbackFadeInGain(-1f))
        assertEquals(1f, playbackFadeInGain(2f))

        var previous = 0f
        for (step in 0..100) {
            val progress = step / 100f
            val incoming = playbackFadeInGain(progress)
            val outgoing = (1 - progress) * (1 - progress)
            assertEquals(1f, incoming + outgoing, 0.00001f)
            assertTrue(incoming >= previous)
            previous = incoming
        }
    }

    @Test
    fun reverieCrossfadePreservesExistingEndpoints() {
        val start = reverieCrossfadeGains(0f, incomingStart = 0.35f, outgoingStart = 0.8f)
        val end = reverieCrossfadeGains(1f, incomingStart = 0.35f, outgoingStart = 0.8f)
        assertEquals(0.35f, start.incoming, 0.00001f)
        assertEquals(0.8f, start.outgoing, 0.00001f)
        assertEquals(1f, end.incoming, 0.00001f)
        assertEquals(0f, end.outgoing, 0.00001f)
    }

    @Test
    fun outgoingEndCompletesFadeEvenIfIncomingIsBuffering() = runBlocking {
        val started = CompletableDeferred<Unit>()
        var outgoingEnded = false
        var progress = -1f
        val dissolve = launch {
            runPlaybackDissolve(5_000, isPlaying = { false }, isComplete = { outgoingEnded }) {
                progress = it
                started.complete(Unit)
            }
        }

        withTimeout(2_000) {
            started.await()
            assertEquals(0f, progress)
            outgoingEnded = true
            dissolve.join()
        }
        assertEquals(1f, progress)
    }

    @Test
    fun silentIncomingDeckDoesNotConsumeFadeDuration() = runBlocking {
        var sounding = false
        var progress = -1f
        val dissolve = launch {
            runPlaybackDissolve(60, { sounding }) { progress = it }
        }
        delay(90)
        assertEquals(0f, progress)
        sounding = true
        dissolve.join()
        assertEquals(1f, progress)
    }

    @Test
    fun cancellingWhileLoadingStopsTheOldEnvelope() = runBlocking {
        val started = CompletableDeferred<Unit>()
        var progress = -1f
        val dissolve = launch {
            runPlaybackDissolve(100, { false }) {
                progress = it
                started.complete(Unit)
            }
        }
        withTimeout(2_000) { started.await() }
        assertEquals(0f, progress)
        dissolve.cancelAndJoin()
        progress = 1f
        delay(50)
        assertEquals(1f, progress)
    }

    @Test
    fun cancellingAnAudibleFadeStopsFurtherVolumeWrites() = runBlocking {
        val audible = CompletableDeferred<Unit>()
        var writes = 0
        val dissolve = launch {
            runPlaybackDissolve(5_000, { true }) {
                writes++
                if (it > 0f) audible.complete(Unit)
            }
        }
        withTimeout(2_000) { audible.await() }
        dissolve.cancelAndJoin()
        val stoppedWrites = writes
        delay(50)
        assertEquals(stoppedWrites, writes)
    }
}
