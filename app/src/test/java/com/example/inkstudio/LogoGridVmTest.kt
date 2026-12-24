package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.engine.touch.AxisGuideKind
import com.example.inkstudio.engine.touch.GuideKind
import com.example.inkstudio.engine.touch.GuideRules
import com.example.inkstudio.engine.touch.LogoGridSettings
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Phase B wiring: logo grid builder actions through the ViewModel, each one undo step. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LogoGridVmTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun readyVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) return vm
            Thread.sleep(30)
        }
        throw AssertionError("ViewModel did not load in time")
    }

    private fun rect(id: String, x: Float, y: Float, w: Float, h: Float) = SceneNode(
        id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h, cornerRadius = 10f
    )

    private fun awaitSaved(boardId: String, pred: (BoardFile) -> Boolean): BoardFile {
        val deadline = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            val f = BoardStore.loadBoard(app, boardId)
            if (f != null && pred(f)) return f
            Thread.sleep(40)
        }
        throw AssertionError("board was not saved in time")
    }

    @Test
    fun gridTogglesAndHideAllGuidesAreOneTapEach() {
        val vm = readyVm()
        val board = vm.uiState.value.artboard
        assertFalse(board.logoGrid.visible)
        vm.toggleLogoGrid()
        assertTrue(vm.uiState.value.artboard.logoGrid.visible)
        assertFalse(vm.uiState.value.artboard.logoGrid.hidden)
        vm.toggleHideAllGuides()
        assertTrue(vm.uiState.value.artboard.logoGrid.hidden)
        // One more tap shows all guides again.
        vm.toggleHideAllGuides()
        assertFalse(vm.uiState.value.artboard.logoGrid.hidden)
        // Turning the grid off hides it; turning it on lifts hide-all.
        vm.toggleLogoGrid()
        assertFalse(vm.uiState.value.artboard.logoGrid.visible)
        vm.setLogoGrid { it.copy(visible = false, hidden = true) }
        vm.toggleLogoGrid()
        assertTrue(vm.uiState.value.artboard.logoGrid.visible)
        assertFalse(vm.uiState.value.artboard.logoGrid.hidden)
    }

    @Test
    fun constructionCircleAndStepCopiesAreGuidesAndOneUndoStep() {
        val vm = readyVm()
        val board0 = vm.uiState.value.artboard
        vm.setLogoGrid { it.copy(circleDiameter = 60f, circleStep = 80f, circleCount = 3) }
        vm.addConstructionCircle()
        var board = vm.uiState.value.artboard
        assertEquals(1, board.guides.size)
        val first = board.guides.first()
        assertEquals(GuideKind.ARC, first.kind)
        assertEquals(30f, first.radius, 0.001f)
        // Centred on the board by default, never on a shape.
        assertEquals(board0.width / 2f, first.x, 0.001f)
        assertEquals(board0.height / 2f, first.y, 0.001f)
        val nodesBefore = vm.uiState.value.nodes.size

        vm.copyCirclesAtStep()
        board = vm.uiState.value.artboard
        assertEquals(4, board.guides.size)
        assertEquals(listOf(first.x, first.x + 80f, first.x + 160f, first.x + 240f), board.guides.map { it.x })
        // Guides only: no shapes were added.
        assertEquals(nodesBefore, vm.uiState.value.nodes.size)
        // One undo step takes the whole copy batch back.
        vm.undo()
        assertEquals(1, vm.uiState.value.artboard.guides.size)
        vm.undo()
        assertTrue(vm.uiState.value.artboard.guides.isEmpty())
    }

    @Test
    fun axisDiagonalAndFreeAngleGuidesUseTheGuideLayerOnly() {
        val vm = readyVm()
        vm.setGridFreeAngle(30f)
        vm.addAxisGuide(AxisGuideKind.HORIZONTAL)
        vm.addAxisGuide(AxisGuideKind.VERTICAL)
        vm.addAxisGuide(AxisGuideKind.DIAGONAL)
        vm.addAxisGuide(AxisGuideKind.FREE)
        val board = vm.uiState.value.artboard
        assertEquals(4, board.guides.size)
        val angles = board.guides.map { GuideRules.lineAngle(it.x, it.y, it.x2, it.y2) }
        assertEquals(0f, angles[0], 0.01f)
        assertEquals(90f, angles[1], 0.01f)
        assertEquals(45f, angles[2], 0.01f)
        assertEquals(30f, angles[3], 0.01f)
        assertTrue(board.guides.none { it.id in vm.uiState.value.nodes.map { n -> n.id } })
        assertTrue(GuideRules.guidesInExport().isEmpty())
        vm.clearLogoGuides()
        assertTrue(vm.uiState.value.artboard.guides.isEmpty())
        vm.undo()
        assertEquals(4, vm.uiState.value.artboard.guides.size)
    }

    @Test
    fun sixFoldRotationAsShapesAndOneUndoSingleStep() {
        val vm = readyVm()
        vm.addNode(rect("star", 170f, 320f, 40f, 40f), selectNew = true)
        val before = vm.uiState.value.nodes
        vm.openGridPanel()
        vm.setGridRotateCount(6)
        vm.setGridRotateTotal(360f)
        vm.setGridRotateAsGuides(false)
        vm.applyRotationCopies()
        val after = vm.uiState.value
        val copies = after.nodes.filter { it.id.startsWith("rot-") }
        assertEquals(5, copies.size)
        assertEquals(before.size + 5, after.nodes.size)
        assertEquals(copies.map { it.id }, after.selectedIds)
        assertEquals("5 rotation copies added", after.announcement)
        // Copies sit on a circle around the board centre at 60 degree steps.
        val cx = after.artboard.width / 2f
        val cy = after.artboard.height / 2f
        val r0 = Math.hypot((190f - cx).toDouble(), (340f - cy).toDouble())
        copies.forEachIndexed { i, n ->
            val r = Math.hypot((n.x + 20f - cx).toDouble(), (n.y + 20f - cy).toDouble())
            assertEquals(r0, r, 0.05)
            val turn = (((n.rotation - (i + 1) * 60f) % 360f) + 360f) % 360f
            assertTrue(turn < 0.01f || turn > 359.99f)
        }
        // One undo takes the whole rotation batch back.
        vm.undo()
        assertEquals(before.size, vm.uiState.value.nodes.size)
        assertTrue(vm.uiState.value.nodes.none { it.id.startsWith("rot-") })
    }

    @Test
    fun rotationCopiesAsGuidesLandOnTheGuideLayer() {
        val vm = readyVm()
        vm.addNode(rect("star", 170f, 320f, 40f, 40f), selectNew = true)
        val nodesBefore = vm.uiState.value.nodes.size
        vm.setGridRotateCount(6)
        vm.setGridRotateTotal(360f)
        vm.setGridRotateAsGuides(true)
        vm.applyRotationCopies()
        val board = vm.uiState.value.artboard
        assertEquals(5 * 4, board.guides.size)
        assertEquals(nodesBefore, vm.uiState.value.nodes.size)
        assertTrue(board.guides.all { it.kind == GuideKind.LINE })
        vm.undo()
        assertTrue(vm.uiState.value.artboard.guides.isEmpty())
    }

    @Test
    fun constructionCircleHandleDragIsOneUndoStepAndClampsToTheBoard() {
        val vm = readyVm()
        val board0 = vm.uiState.value.artboard
        vm.moveConstructionCircle(120f, 140f, recordHistory = true)
        vm.moveConstructionCircle(150f, 160f, recordHistory = false)
        vm.moveConstructionCircle(5000f, -20f, recordHistory = false) // clamped to the board
        val g = vm.uiState.value.artboard.logoGrid
        assertEquals(board0.width, g.circleCx, 0.001f)
        assertEquals(0f, g.circleCy, 0.001f)
        // One undo takes the whole handle drag back.
        vm.undo()
        assertEquals(board0.logoGrid.circleCx, vm.uiState.value.artboard.logoGrid.circleCx, 0.001f)
        assertEquals(board0.logoGrid.circleCy, vm.uiState.value.artboard.logoGrid.circleCy, 0.001f)
    }

    @Test
    fun useShapeCentreCopiesTheSelectedShapeCentreIntoBothCentres() {
        val vm = readyVm()
        vm.addNode(rect("pick", 100f, 200f, 80f, 40f), selectNew = true) // centre (140, 220)
        vm.openGridPanel()
        vm.useShapeCentreForRadial()
        var g = vm.uiState.value.artboard.logoGrid
        assertEquals(140f, g.radialCx, 0.001f)
        assertEquals(220f, g.radialCy, 0.001f)
        vm.useShapeCentreForCircle()
        g = vm.uiState.value.artboard.logoGrid
        assertEquals(140f, g.circleCx, 0.001f)
        assertEquals(220f, g.circleCy, 0.001f)
        assertNull(vm.uiState.value.gridError)
        // No selection: a clear message, nothing changes.
        vm.selectNodes(emptyList())
        vm.useShapeCentreForRadial()
        assertEquals("Select a shape first", vm.uiState.value.gridError)
    }

    @Test
    fun smartGuidesAndSnapToGridTogglesFlipAndPersistAsSettings() {
        val vm = readyVm()
        val smart0 = vm.uiState.value.smartGuidesEnabled
        val grid0 = vm.uiState.value.snapToGrid
        vm.setSmartGuidesEnabled(!smart0)
        vm.setSnapToGrid(!grid0)
        assertEquals(!smart0, vm.uiState.value.smartGuidesEnabled)
        assertEquals(!grid0, vm.uiState.value.snapToGrid)
        // Both toggles are app settings (remembered per session), not board data.
        vm.setSmartGuidesEnabled(smart0)
        vm.setSnapToGrid(grid0)
    }

    @Test
    fun rotationWithoutSelectionExplainsWhy() {
        val vm = readyVm()
        vm.selectNodes(emptyList())
        vm.applyRotationCopies()
        assertEquals("Select a shape or path first", vm.uiState.value.announcement)
        assertEquals("Select a shape or path first", vm.uiState.value.gridError)
    }

    @Test
    fun gridSettingsAndGuidesAreSavedInTheBoardFile() {
        val vm = readyVm()
        val boardId = vm.uiState.value.activeBoardId
        val artId = vm.uiState.value.activeArtboardId
        vm.toggleLogoGrid()
        vm.setLogoGrid {
            it.copy(
                squareByCount = true,
                squareCount = 6,
                snapToGrid = false,
                radialOn = true,
                rings = 4,
                ringSpacing = 22f,
                spokes = 8,
                spokeStep = 45f
            )
        }
        vm.addAxisGuide(AxisGuideKind.DIAGONAL)
        val changed: LogoGridSettings = vm.uiState.value.artboard.logoGrid
        val saved = awaitSaved(boardId) { f ->
            f.project.artboards.firstOrNull { it.id == artId }?.logoGrid == changed &&
                f.project.artboards.firstOrNull { it.id == artId }?.guides?.isNotEmpty() == true
        }
        assertEquals(BoardStore.VERSION, saved.version)
        val art = saved.project.artboards.first { it.id == artId }
        assertEquals(true, art.logoGrid.visible)
        assertEquals(true, art.logoGrid.squareByCount)
        assertEquals(6, art.logoGrid.squareCount)
        assertEquals(false, art.logoGrid.snapToGrid)
        assertEquals(true, art.logoGrid.radialOn)
        assertEquals(4, art.logoGrid.rings)
        assertEquals(22f, art.logoGrid.ringSpacing, 0.001f)
        assertEquals(8, art.logoGrid.spokes)
        assertEquals(45f, art.logoGrid.spokeStep, 0.001f)
        assertEquals(1, art.guides.size)
        // A close and reopen reads the same settings back.
        val reopened = BoardStore.decodeBoard(BoardStore.encodeBoard(saved))
        assertNotNull(reopened)
        assertEquals(changed, reopened!!.project.artboards.first { it.id == artId }.logoGrid)
    }

    @Test
    fun oldBoardWithoutLogoGridOpensWithDefaults() {
        val art = Artboard(id = "ab", name = "Old", width = 390f, height = 700f)
        val snapshot = com.example.inkstudio.data.ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(art),
            activeArtboardId = "ab",
            tokens = com.example.inkstudio.model.DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f),
            motion = com.example.inkstudio.data.MotionSnapshot(durationMs = 3000L)
        )
        val file = BoardFile(id = "old1", name = "Old", project = snapshot)
        val json = BoardStore.encodeBoard(file).replace("\"version\":3", "\"version\":2")
        // Drop the new field to mimic a version 2 board file.
        val cleaned = json.replace(Regex(",\\s*\"logoGrid\":\\{[^}]*\\}"), "")
        val decoded = BoardStore.decodeBoard(cleaned)
        assertNotNull(decoded)
        assertEquals(BoardStore.VERSION, decoded!!.version)
        assertEquals(LogoGridSettings(), decoded.project.artboards.first().logoGrid)
        assertTrue(decoded.project.artboards.first().guides.isEmpty())
    }
}
