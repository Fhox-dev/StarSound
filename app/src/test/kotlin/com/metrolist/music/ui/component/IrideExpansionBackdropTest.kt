package com.metrolist.music.ui.component

import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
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
    fun restoringHomeAtReleaseKeepsThePreviewBlurUntilTheDetailStartsClosing() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val backdrop = backdrop(scope)
        try {
            val gesture = IridePanelGestureMotion()
            backdrop.show("home")
            backdrop.previewGesture = gesture
            assertEquals(1f, backdrop.blurProgress, 0f)
            backdrop.attach("home")
            backdrop.show("home")
            backdrop.beginFlight("album", returning = true)
            backdrop.endGesturePreview(gesture)
            backdrop.bindProgress("home", mutableStateOf(0f))
            assertEquals(1f, backdrop.blurProgress, 0f)
            val progress = mutableStateOf(1f)
            backdrop.bindProgress("album", progress)
            for (step in 100 downTo 0) {
                progress.value = step / 100f
                assertEquals(progress.value, backdrop.blurProgress, 0f)
            }
        } finally {
            backdrop.dispose()
            scope.cancel()
        }
    }

    private fun album(id: String = "album", key: String = "tile", entry: String = "home") =
        CollectionExpansionSource(
            CollectionExpansionKind.Album, id, entry, key = key, bounds = Rect(36f, 450f, 156f, 570f),
        )

    @Test
    fun missingOrSyntheticAlbumTileFadesAtTheReleasedFrameOnBothEdges() {
        for (id in listOf("", "album")) for (edge in listOf(-1f, 1f)) {
            val source = album(id)
            val progress = mutableStateOf(1f)
            val gesture = IridePanelGestureMotion().apply {
                backActive = true
                amount = 0.26f
                horizontal = edge * amount
                verticalTravel = 21f
                backProgress = 0.45f
            }
            val motion = IrideExpansionContentMotion(source.anchor, progress, gesture, false, source.heldFraction)
            motion.frame = Rect(0f, 0f, 400f, 900f)
            val released = motion.aperture
            val detail = motion.detail
            source.beginReturn(null)
            if (id.isEmpty()) assertFalse(source.restoreTile(album(id), 1f))
            for (step in 100 downTo 0) {
                progress.value = step / 100f
                assertEquals(released, motion.aperture)
                assertEquals(detail, motion.detail, 0f)
                assertEquals(progress.value, motion.pageAlpha, 0f)
            }
        }
    }

    @Test
    fun onlyTheVisibleOriginalAlbumOccurrenceCanStartTheReturn() {
        val source = album()
        source.beginReturn(null)
        assertFalse(source.restoreTile(album(id = "other"), 1f))
        assertFalse(source.restoreTile(album(entry = "library"), 1f))
        assertFalse(source.restoreTile(album(key = "duplicate"), 1f))
        assertFalse(source.restoreTile(album().apply { visibleBounds = Rect.Zero }, 1f))
        assertFalse(source.restoreTile(album(), 0.95f))
        assertEquals(1f, source.heldFraction.value)
        source.beginReturn(null)
        assertTrue(source.restoreTile(album(), 1f))
        assertEquals(null, source.heldFraction.value)
    }

    @Test
    fun interruptedSyntheticOpeningFadesWithoutFinishingOrReversingItsPath() {
        val source = album(id = "")
        val progress = mutableStateOf(0.6f)
        val motion = IrideExpansionContentMotion(
            source.anchor, progress, IridePanelGestureMotion(), false, source.heldFraction,
        )
        motion.frame = Rect(0f, 0f, 400f, 900f)
        val released = motion.aperture
        source.beginReturn(progress.value)
        assertEquals(1f, motion.pageAlpha, 0f)
        progress.value = 0.3f
        assertEquals(released, motion.aperture)
        assertEquals(0.5f, motion.pageAlpha, 0f)
        val real = album()
        real.beginReturn(0.6f)
        assertEquals(null, real.heldFraction.value)
    }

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
