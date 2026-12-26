package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.model.NodeType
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

/** Phase D wiring: live round corners and outline stroke through the ViewModel. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhaseDTest {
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

    // The lilac pebble blob: a plain shape with no corner radius of its own.
    private fun shape(vm: StudioViewModel) = vm.uiState.value.nodes.first { it.type == NodeType.BLOB }

    @Test
    fun cornerEditsRespectLinkAndAreOneUndoStepEach() {
        val vm = readyVm()
        val n = shape(vm)
        vm.selectNodes(listOf(n.id))
        // Linked (default): one edit sets all four corners.
        vm.setCornerLink(true)
        vm.setCornerRadius(1, 15f, true)
        var cur = vm.uiState.value.nodes.first { it.id == n.id }
        assertEquals(listOf(15f, 15f, 15f, 15f), cur.cornerRadii)
        assertTrue(cur.cornerLink)
        // One undo takes the whole edit back.
        vm.undo()
        cur = vm.uiState.value.nodes.first { it.id == n.id }
        assertEquals(null, cur.cornerRadii)

        // Unlinked: a single corner edit leaves the other three alone.
        vm.setCornerLink(false)
        vm.setCornerRadius(0, 6f, true)
        vm.setCornerRadius(1, 22f, true)
        cur = vm.uiState.value.nodes.first { it.id == n.id }
        // Only the edited corners change; the untouched BR and BL keep their own values.
        assertEquals(listOf(6f, 22f, 0f, 0f), cur.cornerRadii)
        assertFalse(cur.cornerLink)
        vm.setCornerRadius(3, 9f, true)
        cur = vm.uiState.value.nodes.first { it.id == n.id }
        assertEquals(listOf(6f, 22f, 0f, 9f), cur.cornerRadii)
        // Clamp: half the shorter edge at most.
        vm.setCornerRadius(2, 9999f, true)
        cur = vm.uiState.value.nodes.first { it.id == n.id }
        val maxR = CornerMath.maxRadius(cur.width, cur.height)
        assertEquals(maxR, cur.cornerRadii!![2], 0.001f)
        // Smooth mode is a preference only: no undo step of its own.
        vm.setCornerMode("smooth")
        assertEquals("smooth", vm.uiState.value.nodes.first { it.id == n.id }.cornerMode)
        vm.undo()
        cur = vm.uiState.value.nodes.first { it.id == n.id }
        assertEquals("smooth", cur.cornerMode)
        // The one undo reverted the last geometry change (the clamped BR radius).
        assertEquals(listOf(6f, 22f, 0f, 9f), cur.cornerRadii)
        assertFalse(cur.cornerLink)
    }

    @Test
    fun roundedShapeSavesReopensAndKeepsItsRadii() {
        val vm = readyVm()
        val n = shape(vm)
        vm.selectNodes(listOf(n.id))
        vm.setCornerLink(false)
        vm.setCornerRadius(0, 4f, true)
        vm.setCornerRadius(1, 12f, true)
        vm.setCornerRadius(2, 24f, true)
        vm.setCornerRadius(3, 8f, true)
        vm.setCornerMode("smooth")
        val boardId = vm.uiState.value.activeBoardId
        val saved = awaitSaved(boardId) { f ->
            f.project.nodes.firstOrNull { it.id == n.id }?.cornerRadii == listOf(4f, 12f, 24f, 8f) &&
                f.project.nodes.firstOrNull { it.id == n.id }?.cornerMode == "smooth"
        }
        val reopened = BoardStore.decodeBoard(BoardStore.encodeBoard(saved))
        assertNotNull(reopened)
        val node = reopened!!.project.nodes.first { it.id == n.id }
        assertEquals(listOf(4f, 12f, 24f, 8f), node.cornerRadii)
        assertEquals(listOf(4f, 12f, 24f, 8f), CornerMath.radiiOf(node).list)
        assertFalse(node.cornerLink)
        assertEquals("smooth", node.cornerMode)
    }

    @Test
    fun batchOutlineOfThreeStrokesIsOneUndoStepWithToast() {
        val vm = readyVm()
        val base = shape(vm)
        vm.selectNodes(listOf(base.id))
        vm.duplicateSelected()
        val copy1 = vm.uiState.value.selectedIds.single()
        vm.selectNodes(listOf(base.id))
        vm.duplicateSelected()
        val copy2 = vm.uiState.value.selectedIds.single()
        val ids = listOf(base.id, copy1, copy2)
        vm.selectNodes(ids)
        // Give all three the same visible stroke.
        vm.batchStrokeSelected(strokeWidth = 5f, strokeHex = "#FF4D1A")
        val before = vm.uiState.value.nodes
        val countBefore = before.size
        vm.setOutlineOptions(join = "round", cap = "round", removeStroke = true, keepOriginal = false)
        vm.outlineSelection()

        val after = vm.uiState.value
        assertEquals(countBefore, after.nodes.size) // three strokes replaced in place
        val outlined = after.nodes.filter { it.id in after.selectedIds }
        assertEquals(3, outlined.size)
        assertTrue(outlined.all { it.type == NodeType.PATH })
        assertTrue(outlined.all { it.strokeWidth == 0f && it.strokeHex == "transparent" })
        assertTrue(outlined.all { it.fill.solidHex.equals("#FF4D1A", true) })
        assertTrue(outlined.all { !it.anchors.isNullOrEmpty() })
        // The outline takes the stacking slot of the original.
        val orderBefore = before.map { if (it.id in ids) "OUTLINE" else it.id }
        val orderAfter = after.nodes.map { if (it.id in after.selectedIds) "OUTLINE" else it.id }
        assertEquals(orderBefore, orderAfter)
        assertEquals("3 strokes outlined", after.announcement)
        assertTrue(after.announcementUndoable)

        // One undo restores the three stroked originals.
        vm.undo()
        val undone = vm.uiState.value
        assertEquals(countBefore, undone.nodes.size)
        assertEquals(ids.toSet(), undone.selectedIds.toSet())
        val originals = undone.nodes.filter { it.id in ids }
        assertEquals(3, originals.size)
        assertTrue(originals.all { it.type != NodeType.PATH || it.id in ids })
        assertTrue(originals.all { it.strokeWidth == 5f })
    }

    @Test
    fun outlineSkipsHairlinesWithAMessageAndKeepsOriginalsOption() {
        val vm = readyVm()
        val base = shape(vm)
        vm.selectNodes(listOf(base.id))
        // No stroke: clear message, nothing changes.
        vm.updateSelectedNode(true) { it.copy(strokeWidth = 0f, strokeHex = "transparent") }
        val count = vm.uiState.value.nodes.size
        vm.outlineSelection()
        assertEquals(count, vm.uiState.value.nodes.size)
        assertTrue(vm.uiState.value.announcement.contains("No stroke"))
        // Hairline: clear message.
        vm.updateSelectedNode(true) { it.copy(strokeWidth = 0.2f, strokeHex = "#FF4D1A") }
        vm.outlineSelection()
        assertEquals(count, vm.uiState.value.nodes.size)
        assertTrue(vm.uiState.value.announcement.lowercase().contains("hairline"))
        // Keep original: adds a copy under the original.
        vm.updateSelectedNode(true) { it.copy(strokeWidth = 6f, strokeHex = "#FF4D1A") }
        vm.setOutlineOptions(keepOriginal = true, removeStroke = true)
        vm.outlineSelection()
        assertEquals(count + 1, vm.uiState.value.nodes.size)
        assertEquals("1 stroke outlined", vm.uiState.value.announcement)
    }
}
