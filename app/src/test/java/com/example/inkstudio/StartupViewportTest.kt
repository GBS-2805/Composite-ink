package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.TypedSceneStream
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * The cold-start canvas bug: the old app fitted twice from the full display size
 * (before and after the async board load), so the canvas jumped seconds after launch.
 * Now the canvas draws nothing until the board and viewport are ready, fits exactly
 * once from the measured canvas box, and restores the saved viewport on the next open.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class StartupViewportTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun awaitState(vm: StudioViewModel, pred: (StudioUiState) -> Boolean): StudioUiState {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (pred(s)) return s
            Thread.sleep(30)
        }
        val s = vm.uiState.value
        throw AssertionError("ViewModel state did not load in time: board=${s.activeBoardId} ready=${s.viewportReady} nodes=${s.nodes.size}")
    }

    @Test
    fun coldStartWaitsForTheCanvasThenFitsOnceFromTheMeasuredBox() {
        StarterFixture.pin(app)
        val vm = StudioViewModel(app)
        val loaded = awaitState(vm) {
            it.activeBoardId.isNotBlank() && it.catalogueItems.isNotEmpty()
        }
        // The board is loaded, but no canvas box has been measured yet: nothing is drawn
        // and no fit has run, so there is no default-viewport flash.
        assertFalse(loaded.viewportReady)
        assertEquals(CanvasViewport(), loaded.viewport)

        vm.setCanvasSize(430f, 900f)
        val fitted = awaitState(vm) { it.viewportReady }
        val single = fitted.pages.size <= 1
        val target = if (single) fitted.artboard else {
            val peek = fitted.artboard.width * 0.24f
            fitted.artboard.copy(x = fitted.artboard.x - peek, width = fitted.artboard.width + peek * 2f)
        }
        assertEquals(CanvasViewportMath.fitBoard(430f, 900f, target), fitted.viewport)
        assertTrue(fitted.viewport.zoom > 0.1f)

        // The fitted viewport is saved with the board.
        var saved: CanvasViewport? = null
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val id = BoardStore.readIndex(app)?.activeId
            saved = id?.let { BoardStore.loadBoard(app, it) }?.project?.viewport
            if (saved != null) break
            Thread.sleep(30)
        }
        assertNotNull("the viewport is saved with the board", saved)
        assertEquals(fitted.viewport, saved)

        // A fresh open restores that viewport and does not fit again when the box is measured.
        val again = StudioViewModel(app)
        val reopened = awaitState(again) { it.viewportReady && it.activeBoardId.isNotBlank() }
        assertEquals(fitted.viewport, reopened.viewport)
        again.setCanvasSize(500f, 1000f)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(120))
        assertEquals("a saved viewport is not overwritten on open", fitted.viewport, again.uiState.value.viewport)
    }

    @Test
    fun viewportSurvivesTheTypedBoardRoundTrip() {
        val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)
        val viewport = CanvasViewport(panX = -12.5f, panY = 34f, zoom = 0.42f, rotation = 0f)
        val file = BoardFile(
            id = "vp000001",
            name = "With viewport",
            savedAt = 1L,
            project = ProjectSnapshot(
                nodes = emptyList(),
                artboards = listOf(Artboard(id = "ab-1", name = "Page", width = 390f, height = 700f)),
                activeArtboardId = "ab-1",
                tokens = tokens,
                viewport = viewport
            )
        )
        val decoded = BoardStore.decodeBoard(TypedSceneStream.encode(file))
        assertNotNull(decoded)
        assertEquals(viewport, decoded!!.project.viewport)
    }
}
