package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.ViewportAnimation
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViewportAnimationTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun readyVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) break
            Thread.sleep(30)
        }
        return vm
    }

    @Test
    fun interpolateUsesGeometricZoomAndDerivedPanWeightAndExactEnds() {
        val from = CanvasViewport(panX = 0f, panY = 0f, zoom = 1f)
        val to = CanvasViewport(panX = 30f, panY = -30f, zoom = 4f)
        val mid = ViewportAnimation.interpolate(from, to, 0.5f)
        assertEquals(2f, mid.zoom, 0.0001f)
        // Pan weight is (2 - 1) / (4 - 1) = 1/3.
        assertEquals(10f, mid.panX, 0.0001f)
        assertEquals(-10f, mid.panY, 0.0001f)
        assertEquals(from, ViewportAnimation.interpolate(from, to, -1f))
        assertEquals(to, ViewportAnimation.interpolate(from, to, 2f))
        // Pure zoom keeps the same pan.
        val pure = ViewportAnimation.interpolate(CanvasViewport(panX = 12f, zoom = 1f), CanvasViewport(panX = 12f, zoom = 2f), 0.5f)
        assertEquals(12f, pure.panX, 0.0001f)
        assertEquals(1.4142f, pure.zoom, 0.001f)
    }

    @Test
    fun zoomToFitOrSelectionAnimatesAndLandsExactlyOnTheTarget() {
        val vm = readyVm()
        val node = SceneNode(
            id = "vp-node", name = "Zoom target", type = NodeType.RECT,
            x = 40f, y = 60f, width = 120f, height = 90f
        )
        vm.addNode(node)
        vm.selectNodes(listOf("vp-node"))
        val start = CanvasViewport(panX = 99f, panY = 88f, zoom = 0.5f)
        vm.setViewport(start)
        val s = vm.uiState.value
        val metrics = app.resources.displayMetrics
        val expected = CanvasViewportMath.zoomToSelection(
            metrics.widthPixels / metrics.density,
            metrics.heightPixels / metrics.density,
            s.artboard, s.nodes, listOf("vp-node")
        )
        vm.zoomToFitOrSelection()
        // The viewport does not jump; the animation starts from the old viewport.
        assertEquals(start, vm.uiState.value.viewport)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))
        assertEquals(expected, vm.uiState.value.viewport)
        assertNotEquals(start, vm.uiState.value.viewport)
    }
}
