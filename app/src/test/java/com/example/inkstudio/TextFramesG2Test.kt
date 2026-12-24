package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.FrameLinkCandidate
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

/** Phase G2: text frames and links through the ViewModel: chip, link, unlink, delete, undo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class TextFramesG2Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val longText =
        "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau upsilon phi chi psi omega"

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

    private fun frame(id: String, x: Float, y: Float, story: String, w: Float = 200f, h: Float = 50f, page: String) =
        SceneNode(
            id = id, name = "Text frame", type = NodeType.TEXT, x = x, y = y, width = w, height = h,
            text = null, fontSize = 20f, storyId = story, artboardId = page
        )

    private fun idle(vm: StudioViewModel, ms: Long = 300) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    @Test
    fun oldBoardFileWithNoStoriesDecodesWithNoStories() {
        val old = """
            {"nodes":[],"artboards":[{"id":"ab-old","name":"Old board","x":0.0,"y":0.0,"width":390.0,"height":700.0}],
             "activeArtboardId":"ab-old","tokens":{"name":"T","primaryHex":"#111111","accentHex":"#222222","surfaceHex":"#333333","inkHex":"#444444","mutedHex":"#555555","radius":8.0,"spacing":8.0}}
        """.trimIndent()
        val decoded = ProjectStore.decode(old)
        assertNotNull(decoded)
        assertTrue(decoded!!.stories.isEmpty())
    }

    @Test
    fun frameHoldsAStoryAndTheLinkFlowsWithOneUndoStepEachAction() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        val x0 = ab.x + 20f
        val y0 = ab.y + 40f

        // 1. Draw frame 1: the text tool frame holds a new, empty story; the box has no text of its own.
        vm.addNode(frame("tf1", x0, y0, "st1", page = ab.id))
        var s = vm.uiState.value
        val f1 = s.nodes.first { it.id == "tf1" }
        assertEquals("st1", f1.storyId)
        assertNull("the story text lives apart from the frame", f1.text)
        assertEquals(listOf("st1"), s.stories.map { it.id })
        assertEquals("", s.stories.first().text)
        assertNull("no full frame yet, no link chip", s.linkCandidate)

        // 2. Type the story through the existing text edit mode.
        vm.commitTextEdit("tf1", longText)
        s = vm.uiState.value
        assertEquals(longText, s.stories.first { it.id == "st1" }.text)
        val one = vm.textFlowsNow().getValue("st1")
        assertTrue("one small frame cannot hold the story", one.isOverset)
        assertEquals("tf1", one.oversetFrameId)

        // 3. Draw frame 2 next to the full frame: the chip offer appears.
        vm.addNode(frame("tf2", x0 + 216f, y0, "st2", page = ab.id))
        s = vm.uiState.value
        assertEquals(FrameLinkCandidate(fromFrameId = "tf1", newFrameId = "tf2"), s.linkCandidate)
        assertEquals(setOf("st1", "st2"), s.stories.map { it.id }.toSet())

        // 4. One tap on the chip links frame 1 to frame 2; frame 2 joins the story of frame 1.
        vm.acceptFrameLink()
        s = vm.uiState.value
        assertEquals("tf2", s.nodes.first { it.id == "tf1" }.nextFrameId)
        assertEquals("st1", s.nodes.first { it.id == "tf2" }.storyId)
        assertEquals(listOf("st1"), s.stories.map { it.id })
        assertNull(s.linkCandidate)
        val linked = vm.textFlowsNow().getValue("st1")
        assertEquals(listOf("tf1", "tf2"), linked.order)
        assertEquals(2, linked.slices.getValue("tf1").lines.size)
        assertTrue("the rest of the story flows into frame 2", linked.slices.getValue("tf2").lines.isNotEmpty())
        assertTrue(linked.isOverset)
        assertEquals("the red plus sits on the last frame that holds text", "tf2", linked.oversetFrameId)

        // 5. Undo once: the link and the story join go together, the chip offer is gone.
        vm.undo()
        s = vm.uiState.value
        assertNull(s.nodes.first { it.id == "tf1" }.nextFrameId)
        assertEquals("st2", s.nodes.first { it.id == "tf2" }.storyId)
        assertEquals(setOf("st1", "st2"), s.stories.map { it.id }.toSet())
        assertEquals("tf1", vm.textFlowsNow().getValue("st1").oversetFrameId)

        // 6. Redo once: the link is back.
        vm.redo()
        s = vm.uiState.value
        assertEquals("tf2", s.nodes.first { it.id == "tf1" }.nextFrameId)
        assertEquals(listOf("tf1", "tf2"), vm.textFlowsNow().getValue("st1").order)

        // 7. Unlink: one undo step. Frame 2 empties and the rest is overset on frame 1.
        vm.unlinkFrame("tf1")
        s = vm.uiState.value
        assertNull(s.nodes.first { it.id == "tf1" }.nextFrameId)
        val unlinked = vm.textFlowsNow().getValue("st1")
        assertEquals("the link is gone, so the flow stops at frame 1", listOf("tf1"), unlinked.order)
        assertTrue(unlinked.slices.getValue("tf2").lines.isEmpty())
        assertTrue(unlinked.isOverset)
        assertEquals("tf1", unlinked.oversetFrameId)
        vm.undo()
        assertEquals("tf2", vm.uiState.value.nodes.first { it.id == "tf1" }.nextFrameId)

        // 8. Delete frame 2: its incoming link is cleared, frame 1 keeps the story and shows overset.
        vm.selectNodes(listOf("tf2"))
        vm.deleteSelected()
        s = vm.uiState.value
        assertTrue(s.nodes.none { it.id == "tf2" })
        assertNull("the link to the deleted frame is gone", s.nodes.first { it.id == "tf1" }.nextFrameId)
        assertEquals(listOf("st1"), s.stories.map { it.id })
        val afterDelete = vm.textFlowsNow().getValue("st1")
        assertTrue(afterDelete.isOverset)
        assertEquals("tf1", afterDelete.oversetFrameId)
        assertEquals(2, afterDelete.slices.getValue("tf1").lines.size)
        assertTrue(afterDelete.oversetLines.isNotEmpty())
        // Undo brings frame 2, the link and the flow back.
        vm.undo()
        s = vm.uiState.value
        assertNotNull(s.nodes.firstOrNull { it.id == "tf2" })
        assertEquals("tf2", s.nodes.first { it.id == "tf1" }.nextFrameId)
        assertEquals(listOf("tf1", "tf2"), vm.textFlowsNow().getValue("st1").order)
    }

    @Test
    fun editSessionOfAFrameIsOneUndoStepAndEditingUsesTheStory() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", page = ab.id))
        idle(vm)
        // Opening the existing text edit mode on a frame pushes one snapshot.
        vm.setEditingTextNode("tf1")
        assertEquals("tf1", vm.uiState.value.editingTextNodeId)
        vm.commitTextEdit("tf1", "first words")
        vm.commitTextEdit("tf1", "first words and more")
        vm.commitTextEdit("tf1", "the whole story")
        vm.setEditingTextNode(null)
        assertEquals("the whole story", vm.uiState.value.stories.first().text)
        // One undo closes the edit and restores the story text from before it started.
        vm.undo()
        val s = vm.uiState.value
        assertEquals("", s.stories.first().text)
        assertNull(s.editingTextNodeId)
        assertNotNull(s.nodes.firstOrNull { it.id == "tf1" })
        // Redo puts the typed story back.
        vm.redo()
        assertEquals("the whole story", vm.uiState.value.stories.first().text)
    }

    @Test
    fun linkCarriesTheStoryToAFrameOnAnotherPage() {
        val vm = readyVm()
        val ab1 = vm.uiState.value.artboard
        vm.addNode(frame("tfA", ab1.x + 20f, ab1.y + 40f, "st1", page = ab1.id))
        vm.commitTextEdit("tfA", longText)
        // Add a second page: it becomes the active page.
        vm.addPage()
        idle(vm)
        val ab2 = vm.uiState.value.artboard
        assertTrue("a new page became active", ab2.id != ab1.id)
        vm.addNode(frame("tfB", ab2.x + 20f, ab2.y + 40f, "st2", page = ab2.id))
        var s = vm.uiState.value
        assertNull("a frame on the next page is too far for the chip", s.linkCandidate)
        // Link the full frame on page 1 to the empty frame on page 2.
        vm.linkFrameToNext("tfA", "tfB")
        s = vm.uiState.value
        assertEquals("tfB", s.nodes.first { it.id == "tfA" }.nextFrameId)
        assertEquals("st1", s.nodes.first { it.id == "tfB" }.storyId)
        assertEquals(ab2.id, s.nodes.first { it.id == "tfB" }.artboardId)
        val flow = vm.textFlowsNow().getValue("st1")
        assertEquals(listOf("tfA", "tfB"), flow.order)
        assertTrue("page 2 takes the overflow", flow.slices.getValue("tfB").lines.isNotEmpty())
        assertEquals("tfB", flow.oversetFrameId)
        // Removing the link across pages is one undo step too.
        vm.unlinkFrame("tfA")
        val unlinked = vm.textFlowsNow().getValue("st1")
        assertTrue(unlinked.slices.getValue("tfB").lines.isEmpty())
        assertEquals("tfA", unlinked.oversetFrameId)
        vm.undo()
        assertEquals(listOf("tfA", "tfB"), vm.textFlowsNow().getValue("st1").order)
    }

    @Test
    fun frameDrawnNextToAShortFrameShowsNoChip() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", page = ab.id))
        vm.commitTextEdit("tf1", "two words")
        vm.addNode(frame("tf2", ab.x + 236f, ab.y + 40f, "st2", page = ab.id))
        val s = vm.uiState.value
        assertNull(s.linkCandidate)
        assertFalse(vm.textFlowsNow().getValue("st1").isOverset)
    }
}
