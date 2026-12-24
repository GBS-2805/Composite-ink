package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingBox
import com.example.inkstudio.engine.touch.SpacingFrom
import com.example.inkstudio.engine.touch.SpacingMath
import com.example.inkstudio.engine.touch.SpacingMode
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

/** Phase A wiring: Even spacing and Step and repeat through the ViewModel (one undo step each). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhaseASpacingTest {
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

    private fun addFour(vm: StudioViewModel) {
        // Mixed sizes, unordered positions: selection order is t1, t2, t3, t4.
        vm.addNode(rect("t1", 20f, 400f, 60f, 40f), selectNew = false)
        vm.addNode(rect("t2", 150f, 420f, 90f, 30f), selectNew = false)
        vm.addNode(rect("t3", 60f, 380f, 50f, 50f), selectNew = false)
        vm.addNode(rect("t4", 260f, 410f, 70f, 44f), selectNew = false)
        vm.selectNodes(listOf("t1", "t2", "t3", "t4"))
    }

    @Test
    fun spacingNeedsTwoOrMoreAndExplainsWhy() {
        val vm = readyVm()
        vm.addNode(rect("solo", 100f, 100f, 60f, 60f), selectNew = true)
        vm.openSpacingPanel()
        val s = vm.uiState.value
        assertFalse(s.spacingOpen)
        assertEquals("Select 2 or more", s.announcement)
    }

    @Test
    fun spacingAppliesGap24WithOneUndoAndToast() {
        val vm = readyVm()
        addFour(vm)
        val before = vm.uiState.value.nodes.associateBy { it.id }
        vm.openSpacingPanel()
        var s = vm.uiState.value
        assertTrue(s.spacingOpen)
        assertEquals(listOf("t1", "t2", "t3", "t4"), s.spacingOrder)
        // Four boxes with mixed sizes default to the axis with the larger span (horizontal here).
        assertEquals(SpacingAxis.HORIZONTAL, SpacingMath.defaultAxis(
            listOf("t1", "t2", "t3", "t4").map { id ->
                val n = before.getValue(id)
                SpacingBox(id, n.x, n.y, n.width, n.height)
            }
        ))
        vm.setSpacingFrom(SpacingFrom.FIRST)
        vm.setSpacingGap(24f)
        s = vm.uiState.value
        assertNull(s.spacingError)
        // Expected positions come from the same pure function.
        val boxes = listOf("t1", "t2", "t3", "t4").map { id ->
            val n = before.getValue(id)
            SpacingBox(id, n.x, n.y, n.width, n.height)
        }
        val expected = SpacingMath.spaceEvenly(boxes, s.spacingAxis, 24f, s.spacingMode, s.spacingFrom, s.spacingAlign)
        for (id in listOf("t1", "t2", "t3", "t4")) {
            val n = s.nodes.first { it.id == id }
            assertEquals(expected.positions.getValue(id).first, n.x, 0.01f)
            assertEquals(expected.positions.getValue(id).second, n.y, 0.01f)
        }
        // Live preview keeps sizes.
        for (id in listOf("t1", "t2", "t3", "t4")) {
            assertEquals(before.getValue(id).width, s.nodes.first { it.id == id }.width, 0.001f)
            assertEquals(before.getValue(id).height, s.nodes.first { it.id == id }.height, 0.001f)
        }
        vm.applySpacing()
        s = vm.uiState.value
        assertFalse(s.spacingOpen)
        assertEquals("4 objects spaced, gap 24", s.announcement)
        assertTrue(s.announcementUndoable)
        // One undo puts all four back.
        vm.undo()
        s = vm.uiState.value
        for (id in listOf("t1", "t2", "t3", "t4")) {
            val n = s.nodes.first { it.id == id }
            assertEquals(before.getValue(id).x, n.x, 0.001f)
            assertEquals(before.getValue(id).y, n.y, 0.001f)
        }
    }

    @Test
    fun spacingRemembersLastGapAndModeForTheSession() {
        val vm = readyVm()
        addFour(vm)
        vm.openSpacingPanel()
        vm.setSpacingMode(SpacingMode.FIXED_STEP)
        vm.setSpacingGap(30f)
        vm.applySpacing()
        // New pair, panel reopens with the last gap and mode.
        vm.addNode(rect("p1", 40f, 620f, 50f, 50f), selectNew = false)
        vm.addNode(rect("p2", 200f, 630f, 50f, 50f), selectNew = false)
        vm.selectNodes(listOf("p1", "p2"))
        vm.openSpacingPanel()
        val s = vm.uiState.value
        assertTrue(s.spacingOpen)
        assertEquals(30f, s.spacingGap, 0.001f)
        assertEquals(SpacingMode.FIXED_STEP, s.spacingMode)
        vm.cancelSpacing()
    }

    @Test
    fun openPreviewIsNeverSavedAndApplySavesTheCommittedState() {
        val vm = readyVm()
        addFour(vm)
        val before = vm.uiState.value.nodes.associateBy { it.id }
        val boardId = vm.uiState.value.activeBoardId
        // Wait until the pre-preview state has been auto-saved.
        awaitSaved(boardId) { f -> f.project.nodes.any { it.id == "t2" && kotlin.math.abs(it.x - before.getValue("t2").x) < 0.01f } }
        vm.openSpacingPanel()
        vm.setSpacingGap(60f)
        val previewX = vm.uiState.value.nodes.first { it.id == "t2" }.x
        assertTrue(previewX != before.getValue("t2").x)
        // Give the auto-save more than its 250 ms delay while the panel stays open.
        repeat(12) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100)); Thread.sleep(30) }
        val during = com.example.inkstudio.data.BoardStore.loadBoard(app, boardId)
        assertNotNull(during)
        assertEquals(before.getValue("t2").x, during!!.project.nodes.first { it.id == "t2" }.x, 0.01f)
        // Apply closes the panel; the committed state is saved then.
        vm.applySpacing()
        val spacedX = vm.uiState.value.nodes.first { it.id == "t2" }.x
        assertTrue(spacedX != before.getValue("t2").x)
        awaitSaved(boardId) { f -> kotlin.math.abs(f.project.nodes.first { it.id == "t2" }.x - spacedX) < 0.01f }
    }

    private fun awaitSaved(
        boardId: String,
        pred: (com.example.inkstudio.data.BoardFile) -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            val f = com.example.inkstudio.data.BoardStore.loadBoard(app, boardId)
            if (f != null && pred(f)) return
            Thread.sleep(40)
        }
        throw AssertionError("board was not saved in time")
    }

    @Test
    fun cancelSpacingRestoresTheOriginalPositions() {
        val vm = readyVm()
        addFour(vm)
        val before = vm.uiState.value.nodes.associateBy { it.id }
        vm.openSpacingPanel()
        vm.setSpacingGap(60f)
        assertTrue(vm.uiState.value.nodes.first { it.id == "t2" }.x != before.getValue("t2").x)
        vm.cancelSpacing()
        val s = vm.uiState.value
        assertFalse(s.spacingOpen)
        assertEquals(before.getValue("t2").x, s.nodes.first { it.id == "t2" }.x, 0.001f)
        assertEquals(before.getValue("t3").x, s.nodes.first { it.id == "t3" }.x, 0.001f)
    }

    @Test
    fun stepAndRepeatGridPreviewApplyAndOneUndo() {
        val vm = readyVm()
        val square = rect("r1", 80f, 80f, 48f, 48f)
        vm.addNode(square, selectNew = true)
        val baseCount = vm.uiState.value.nodes.size
        vm.openRepeatPanel()
        assertTrue(vm.uiState.value.repeatOpen)
        vm.setRepeatGrid(true)
        vm.setRepeatCountX(3)
        vm.setRepeatCountY(4)
        vm.setRepeatDx(64f)
        vm.setRepeatDy(64f)
        var s = vm.uiState.value
        assertNull(s.repeatError)
        // 3 x 4 grid including the original = 11 copies live on the board.
        assertEquals(11, s.repeatAppliedCopies)
        assertEquals(baseCount + 11, s.nodes.size)
        // Preview keeps the original in place and copies inherit its corner radius.
        assertEquals(80f, s.nodes.first { it.id == "r1" }.x, 0.001f)
        assertTrue(s.nodes.filter { it.id != "r1" && it.id.startsWith("rep-") }.all { it.cornerRadius == 10f && it.width == 48f })
        vm.applyRepeat()
        s = vm.uiState.value
        assertFalse(s.repeatOpen)
        assertEquals(baseCount + 11, s.nodes.size)
        assertEquals(11, s.selectedIds.size)
        assertTrue(s.selectedIds.none { it == "r1" })
        assertEquals("11 copies added", s.announcement)
        assertTrue(s.announcementUndoable)
        // One undo removes every copy and restores the selection.
        vm.undo()
        s = vm.uiState.value
        assertEquals(baseCount, s.nodes.size)
        assertEquals(listOf("r1"), s.selectedIds)
    }

    @Test
    fun stepAndRepeatRejectsZeroOffset() {
        val vm = readyVm()
        vm.addNode(rect("z1", 80f, 80f, 40f, 40f), selectNew = true)
        val baseCount = vm.uiState.value.nodes.size
        vm.openRepeatPanel()
        vm.setRepeatDx(0f)
        vm.setRepeatDy(0f)
        var s = vm.uiState.value
        assertEquals("Offset cannot be 0, 0", s.repeatError)
        assertEquals(0, s.repeatAppliedCopies)
        assertEquals(baseCount, s.nodes.size)
        vm.applyRepeat()
        s = vm.uiState.value
        assertEquals(baseCount, s.nodes.size)
        assertTrue(s.repeatOpen)
        assertEquals("Offset cannot be 0, 0", s.announcement)
    }

    @Test
    fun stepAndRepeatCapsLiveCopiesAt200WithANote() {
        val vm = readyVm()
        vm.addNode(rect("c1", 20f, 20f, 24f, 24f), selectNew = true)
        val baseCount = vm.uiState.value.nodes.size
        vm.openRepeatPanel()
        vm.setRepeatGrid(true)
        vm.setRepeatCountX(21)
        vm.setRepeatCountY(21)
        vm.setRepeatDx(8f)
        vm.setRepeatDy(8f)
        val s = vm.uiState.value
        assertNull(s.repeatError)
        assertEquals(200, s.repeatAppliedCopies)
        assertEquals(baseCount + 200, s.nodes.size)
        assertEquals("Limited to 200 live copies", s.repeatNote)
        vm.cancelRepeat()
        assertEquals(baseCount, vm.uiState.value.nodes.size)
    }

    @Test
    fun liveDragOnBoardSetsOffsetAndCopiesFollowWithoutHistory() {
        val vm = readyVm()
        vm.addNode(rect("d1", 100f, 100f, 50f, 50f), selectNew = true)
        vm.openRepeatPanel()
        // Row count 3 -> 2 copies at the remembered default offsets.
        val s0 = vm.uiState.value
        val baseCount = s0.nodes.size - s0.repeatAppliedCopies
        val canUndoBefore = s0.canUndo
        val snap = s0.nodes
        vm.commitLiveNodeMutation(true) { _ ->
            snap.map { if (it.id == "d1") it.copy(x = 160f, y = 126f) else it }
        }
        val s = vm.uiState.value
        assertEquals(60f, s.repeatDx, 0.001f)
        assertEquals(26f, s.repeatDy, 0.001f)
        // The original stays at its place; the copies moved to the new offset.
        assertEquals(100f, s.nodes.first { it.id == "d1" }.x, 0.001f)
        assertEquals(100f, s.nodes.first { it.id == "d1" }.y, 0.001f)
        assertEquals(baseCount + s.repeatAppliedCopies, s.nodes.size)
        // Row copies now sit at (dx, 0) and (2*dx, 0) from the original.
        assertTrue(s.nodes.any { it.id.startsWith("prev-") && it.x == 160f && it.y == 100f })
        assertTrue(s.nodes.any { it.id.startsWith("prev-") && it.x == 220f && it.y == 100f })
        assertTrue(s.nodes.none { it.id.startsWith("prev-") && (it.x == 140f || it.x == 180f) })
        // Live preview copies are marked as previews, never as saved copies.
        assertTrue(s.nodes.none { it.id.startsWith("rep-") })
        // No undo step is recorded while the live preview is still open.
        assertEquals(canUndoBefore, s.canUndo)
        vm.cancelRepeat()
        assertEquals(baseCount, vm.uiState.value.nodes.size)
    }
}
