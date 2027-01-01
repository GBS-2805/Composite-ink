package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Phase E: offset path and blend through the ViewModel, plus the Phase D preference-only fixes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhaseETest {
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

    // The lilac pebble blob: a plain shape with no corner radius of its own.
    private fun sh(vm: StudioViewModel) = vm.uiState.value.nodes.first { it.type == NodeType.BLOB }

    @Test
    fun offsetPreviewCopyAndReplaceAreOneUndoStepEach() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        assertNotNull("preview is ready for a selected rect", vm.uiState.value.offsetPreview)
        assertEquals("", vm.uiState.value.offsetMessage)

        vm.setOffsetDelta(20f)
        val preview = vm.uiState.value.offsetPreview!!
        // A +20 offset grows outside the shape's own box and gets wider.
        assertTrue("grew left: ${preview.x} vs ${rect.x}", preview.x < rect.x)
        assertTrue("grew up: ${preview.y} vs ${rect.y}", preview.y < rect.y)
        assertTrue("grew wider: ${preview.width} vs ${rect.width}", preview.width > rect.width)
        assertEquals(rect.fill.solidHex, preview.fill.solidHex)
        assertTrue(preview.strokeHex.equals("#FF4D1A", true))
        // The preview is not in the layer list and not in the undo stack.
        assertTrue(vm.uiState.value.nodes.none { it.id == "offset_preview" })
        val count = vm.uiState.value.nodes.size

        // Make offset copy: one new layer right after the original, selected.
        vm.offsetMakeCopy()
        val afterCopy = vm.uiState.value
        assertEquals(count + 1, afterCopy.nodes.size)
        val copyIndex = afterCopy.nodes.indexOfFirst { it.id == rect.id }
        val copy = afterCopy.nodes[copyIndex + 1]
        assertEquals(NodeType.PATH, copy.type)
        assertTrue(copy.x < rect.x)
        assertTrue(copy.width > rect.width)
        assertEquals(rect.fill.solidHex, copy.fill.solidHex)
        assertEquals(listOf(copy.id), afterCopy.selectedIds)
        assertNull(afterCopy.offsetPreview)
        assertEquals("Offset copy made", afterCopy.announcement)
        assertTrue(afterCopy.announcementUndoable)
        vm.undo()
        assertEquals(count, vm.uiState.value.nodes.size)
        assertEquals(listOf(rect.id), vm.uiState.value.selectedIds)

        // Replace: the selected shape becomes its offset path in the same slot.
        vm.selectNodes(listOf(rect.id))
        vm.setOffsetDelta(15f)
        val preview15 = vm.uiState.value.offsetPreview!!
        vm.offsetReplace()
        val replaced = vm.uiState.value
        assertEquals(count, replaced.nodes.size)
        val atSlot = replaced.nodes[copyIndex]
        assertEquals(NodeType.PATH, atSlot.type)
        // Replaced in place by the same shape the preview showed.
        assertEquals(preview15.x, atSlot.x, 0.5f)
        assertEquals(preview15.width, atSlot.width, 0.5f)
        assertEquals("Offset applied", replaced.announcement)
        assertTrue(replaced.announcementUndoable)
        vm.undo()
        val undone = vm.uiState.value.nodes[copyIndex]
        assertEquals(rect.id, undone.id)
        assertEquals(rect.type, undone.type)
    }

    @Test
    fun offsetPreviewFollowsAMoveAndUndo() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        val before = vm.uiState.value.offsetPreview!!
        // Drag-style move of the selected shape: the preview must move with it.
        vm.commitLiveNodeMutation(true) { nodes ->
            nodes.map { if (it.id == rect.id) it.copy(x = it.x + 120f, y = it.y + 90f) else it }
        }
        val movedPreview = vm.uiState.value.offsetPreview!!
        assertEquals(before.x + 120f, movedPreview.x, 0.01f)
        assertEquals(before.y + 90f, movedPreview.y, 0.01f)
        // Undo restores the layer and rebuilds the preview at the old place.
        vm.undo()
        val undone = vm.uiState.value.nodes.first { it.id == rect.id }
        assertEquals(rect.x, undone.x, 0.01f)
        val undonePreview = vm.uiState.value.offsetPreview!!
        assertEquals(before.x, undonePreview.x, 0.01f)
        assertEquals(before.y, undonePreview.y, 0.01f)
    }

    @Test
    fun offsetClampsAtATinyShapeWithMessage() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        vm.updateSelectedNode(true) { it.copy(width = 20f, height = 20f) }
        vm.setOffsetDelta(-50f)
        val s = vm.uiState.value
        assertTrue("clamp message is shown", s.offsetMessage.contains("clamped"))
        assertNotNull("a clamped preview still exists", s.offsetPreview)
        // No geometry change yet: one undo goes back to the 20 px rect, not an offset node.
        val count = s.nodes.size
        vm.offsetMakeCopy()
        assertEquals(count + 1, vm.uiState.value.nodes.size)
        assertTrue(vm.uiState.value.announcement.contains("clamped"))
        assertTrue(vm.uiState.value.announcementUndoable)
    }

    @Test
    fun blendAddsAGroupOfThreeAndUndoesInOneStep() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        vm.duplicateSelected()
        val dupId = vm.uiState.value.selectedIds.single()
        vm.updateSelectedNode(true) { it.copy(x = rect.x + 220f, fill = FillValue("#0000FF")) }
        val count = vm.uiState.value.nodes.size
        vm.selectNodes(listOf(rect.id, dupId))
        // Live preview appears for exactly two selected shapes.
        val preview = vm.uiState.value.blendPreview
        assertNotNull(preview)
        assertEquals(3, preview!!.size)
        assertTrue(preview[0].x < preview[1].x && preview[1].x < preview[2].x)
        // Middle step sits halfway between the two ends (x + 110 for a 220 px shift).
        assertTrue("mid x ${preview[1].x}", preview[1].x > rect.x + 95f && preview[1].x < rect.x + 135f)

        vm.blendSelection()
        val s = vm.uiState.value
        assertEquals(count + 3, s.nodes.size)
        val added = s.nodes.filter { it.id in s.selectedIds }
        assertEquals(3, added.size)
        val gid = added.first().groupId
        assertNotNull(gid)
        assertTrue(added.all { it.groupId == gid })
        // Both ends stay and join the same group.
        val a = s.nodes.first { it.id == rect.id }
        val b = s.nodes.first { it.id == dupId }
        assertEquals(gid, a.groupId)
        assertEquals(gid, b.groupId)
        assertEquals("3 shapes blended", s.announcement)
        assertTrue(s.announcementUndoable)
        // The three intermediates sit after the second end.
        val idxB = s.nodes.indexOfFirst { it.id == dupId }
        assertEquals(gid, s.nodes[idxB + 1].groupId)
        assertEquals(gid, s.nodes[idxB + 3].groupId)
        assertNull(s.blendPreview)

        vm.undo()
        val undone = vm.uiState.value
        assertEquals(count, undone.nodes.size)
        assertNull(undone.nodes.first { it.id == rect.id }.groupId)
        assertEquals(setOf(rect.id, dupId), undone.selectedIds.toSet())
    }

    @Test
    fun blendAsAnimationWritesMorphKeyframesAcrossTheBoardDuration() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        vm.duplicateSelected()
        val dupId = vm.uiState.value.selectedIds.single()
        vm.updateSelectedNode(true) { it.copy(x = rect.x + 200f) }
        vm.selectNodes(listOf(rect.id, dupId))
        vm.setBlendSteps(4)
        val dur = vm.uiState.value.motion.durationMs
        val count = vm.uiState.value.nodes.size
        vm.blendAsAnimation()
        val s = vm.uiState.value
        assertEquals(count, s.nodes.size)
        val a = s.nodes.first { it.id == rect.id }
        val track = a.keyframes[KeyframeProperty.MORPH]
        assertNotNull(track)
        assertEquals(6, track!!.size)
        assertEquals(0L, track.first().timeMs)
        assertEquals(dur, track.last().timeMs)
        assertTrue(track.all { it.morphAnchors != null && it.morphAnchors!!.size == com.example.inkstudio.engine.BlendMath.SAMPLE_POINTS })
        assertTrue(s.announcement.contains("Blend as animation"))
        assertTrue(s.announcementUndoable)
        vm.undo()
        val after = vm.uiState.value.nodes.first { it.id == rect.id }
        // The morph track is gone; other tracks the shape already had stay.
        assertNull(after.keyframes[KeyframeProperty.MORPH])
    }

    @Test
    fun cornerLinkAndModeArePreferenceOnlyAndDoNotAddUndoSteps() {
        val vm = readyVm()
        val rect = sh(vm)
        vm.selectNodes(listOf(rect.id))
        vm.setCornerLink(false)
        vm.setCornerMode("smooth")
        // Geometry step: with link off only the edited corner changes. One undo step.
        vm.setCornerRadius(0, 12f, true)
        var cur = vm.uiState.value.nodes.first { it.id == rect.id }
        assertEquals(listOf(12f, 0f, 0f, 0f), cur.cornerRadii)
        // Preference-only toggles after the geometry step: link back on, Round mode.
        vm.setCornerLink(true)
        vm.setCornerMode("round")
        cur = vm.uiState.value.nodes.first { it.id == rect.id }
        assertEquals(true, cur.cornerLink)
        assertEquals("round", cur.cornerMode)
        // One undo reverts the geometry but keeps both preferences: they added no undo steps.
        vm.undo()
        cur = vm.uiState.value.nodes.first { it.id == rect.id }
        assertNull(cur.cornerRadii)
        assertEquals(true, cur.cornerLink)
        assertEquals("round", cur.cornerMode)
    }
}
