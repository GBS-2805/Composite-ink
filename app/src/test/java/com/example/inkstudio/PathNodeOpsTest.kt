package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.NodeDeleteMode
import com.example.inkstudio.engine.PathNodeOps
import com.example.inkstudio.engine.PathNodeType
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PathNodeOpsTest {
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

    private fun path() = listOf(
        PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.SMOOTH),
        PathAnchor("b", 40f, 0f, 20f, 0f, 50f, 0f, AnchorMode.CORNER),
        PathAnchor("c", 80f, 0f, 70f, 0f, 80f, 0f, AnchorMode.SMOOTH)
    )

    @Test
    fun convertMakesSharpSmoothAndSmartHandles() {
        val anchors = path()
        val sharp = PathNodeOps.convert(anchors, 1, PathNodeType.SHARP, false)[1]
        assertEquals(AnchorMode.CORNER, sharp.mode)
        assertEquals(sharp.x, sharp.inX, 0f)
        assertEquals(sharp.y, sharp.outY, 0f)

        val smooth = PathNodeOps.convert(anchors, 1, PathNodeType.SMOOTH, false)[1]
        assertEquals(AnchorMode.SMOOTH, smooth.mode)
        // Smooth keeps the two handle lengths but puts them on one line.
        val inLen = abs(smooth.inX - smooth.x)
        val outLen = abs(smooth.outX - smooth.x)
        assertNotEquals(inLen, outLen, 0.01f)
        assertEquals(0f, (smooth.inY - smooth.y), 0.01f)

        val smart = PathNodeOps.convert(anchors, 1, PathNodeType.SMART, false)[1]
        assertEquals(AnchorMode.SYMMETRIC, smart.mode)
        assertEquals(abs(smart.inX - smart.x), abs(smart.outX - smart.x), 0.01f)
        assertEquals(abs(smart.inY - smart.y), abs(smart.outY - smart.y), 0.01f)
        assertTrue(PathNodeOps.typeOf(smart) == PathNodeType.SMART)
    }

    @Test
    fun deleteKeepGeometryAndFitCurveDifferAtNeighbours() {
        val anchors = path()
        val (keep, _) = PathNodeOps.delete(anchors, 1, false, NodeDeleteMode.KEEP_GEOMETRY)
        val (fit, _) = PathNodeOps.delete(anchors, 1, false, NodeDeleteMode.FIT_TO_CURVE)
        assertEquals(listOf("a", "c"), keep.map { it.id })
        assertEquals(listOf("a", "c"), fit.map { it.id })
        // Keep leaves neighbour handles untouched.
        assertEquals(0f, keep[0].outX, 0f)
        assertEquals(70f, keep[1].inX, 0f)
        // Fit pulls the neighbours toward the removed point (40, 0).
        assertNotEquals(keep[0].outX, fit[0].outX, 0.01f)
        assertNotEquals(keep[1].inX, fit[1].inX, 0.01f)
        assertEquals(20f, fit[0].outX, 0.01f)
        assertEquals(60f, fit[1].inX, 0.01f)
    }

    @Test
    fun viewModelConvertsAndDeletesSelectedAnchorWithModes() {
        val vm = readyVm()
        vm.addNode(SceneNode(
            id = "path-node", name = "Curve", type = NodeType.PATH,
            x = 0f, y = 0f, width = 80f, height = 20f,
            anchors = path(), anchorsModified = true, closed = false
        ))
        vm.selectNodes(listOf("path-node"))
        vm.selectAnchor(1)
        vm.convertSelectedAnchor(PathNodeType.SMART)
        val converted = vm.uiState.value.nodes.first { it.id == "path-node" }.anchors!![1]
        assertEquals(AnchorMode.SYMMETRIC, converted.mode)
        assertTrue(vm.uiState.value.canUndo)

        vm.deleteSelectedAnchor(NodeDeleteMode.FIT_TO_CURVE)
        val afterFit = vm.uiState.value.nodes.first { it.id == "path-node" }.anchors!!
        assertEquals(listOf("a", "c"), afterFit.map { it.id })
        assertEquals(20f, afterFit[0].outX, 0.01f)
    }
}
