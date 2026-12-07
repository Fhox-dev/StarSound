package com.metrolist.music.ui.component

import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrideExpansionBackdropTest {
    private val graphics = object : GraphicsContext {
        override fun createGraphicsLayer(): GraphicsLayer = error("Capture scheduling must not allocate GPU layers")
        override fun releaseGraphicsLayer(layer: GraphicsLayer) = Unit
    }
    private fun backdrop(scope: CoroutineScope) =
        IrideExpansionBackdrop(graphics, scope, Density(1f), LayoutDirection.Ltr)

    @Test
    fun thumbnailRemainsVisibleUntilTheFlightStartsAndAtItsReturnEndpoint() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        val progress = mutableStateOf(0f)
        try {
            backdrop.beginFlight("destination", returning = false)
            assertFalse(backdrop.artworkInFlight)
            backdrop.bindProgress("destination", progress)
            assertFalse(backdrop.artworkInFlight)
            progress.value = 0.01f
            assertTrue(backdrop.artworkInFlight)
            progress.value = 0f
            assertFalse(backdrop.artworkInFlight)
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    @Test
    fun captureCannotFreezeTheSourceBeforeItsThumbnailIsHidden() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        val progress = mutableStateOf(0f)
        try {
            backdrop.beginFlight("destination", returning = false)
            backdrop.bindProgress("destination", progress)
            backdrop.capture("source")
            backdrop.recorded("source")
            assertTrue(backdrop.capturePending("source"))
            progress.value = 0.01f
            backdrop.recorded("source")
            assertFalse(backdrop.capturePending("source"))
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    @Test
    fun blurFollowsTheReturningPageThroughInterruptionAndLanding() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        val progress = mutableStateOf(0.6f)
        try {
            backdrop.beginFlight("detail", returning = false)
            backdrop.bindProgress("detail", progress)
            assertEquals(0.6f, backdrop.blurProgress, 0f)

            backdrop.beginFlight("detail", returning = true)
            backdrop.bindProgress("source", mutableStateOf(1f))
            assertEquals(0.6f, backdrop.blurProgress, 0f)

            progress.value = 0f
            assertEquals(0f, backdrop.blurProgress, 0f)
            backdrop.endFlight()
            backdrop.beginFlight("next", returning = false)
            backdrop.bindProgress("detail", mutableStateOf(1f))
            assertEquals(0f, backdrop.blurProgress, 0f)
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    @Test
    fun aReturnBeforeTheFirstOpeningFrameKeepsTheSourceTileVisible() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        try {
            backdrop.beginFlight("detail", returning = false)
            backdrop.beginFlight("detail", returning = true)
            assertFalse(backdrop.artworkInFlight)
            assertEquals(0f, backdrop.blurProgress, 0f)

            backdrop.endFlight()
            backdrop.beginFlight("detail", returning = true)
            assertTrue(backdrop.artworkInFlight)
            backdrop.bindProgress("detail", mutableStateOf(0f))
            assertFalse(backdrop.artworkInFlight)
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    @Test
    fun sourceCaptureWaitsForItsOwnDrawBeforeReadingBack() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        try {
            backdrop.capture("source")
            assertTrue(backdrop.capturePending("source"))
            backdrop.recorded("destination")
            assertTrue(backdrop.capturePending("source"))
            backdrop.recorded("source")
            assertFalse(backdrop.capturePending("source"))
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    @Test
    fun aNewOpeningRequestsAFreshCaptureAndDisposalClearsIt() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        try {
            backdrop.capture("source")
            backdrop.recorded("source")
            backdrop.capture("source")
            assertTrue(backdrop.capturePending("source"))
            backdrop.dispose()
            assertFalse(backdrop.capturePending("source"))
        } finally {
            scope.cancel()
        }
    }
}
