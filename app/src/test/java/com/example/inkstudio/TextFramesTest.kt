package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.TextFrames
import com.example.inkstudio.data.TextObjectKind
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TextFramesTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun rect(id: String) = SceneNode(
        id = id, name = "Shape", type = NodeType.RECT,
        x = 0f, y = 0f, width = 120f, height = 60f
    )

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
    fun artisticAndFrameTextAreTwoKindsAndOnlyClosedShapesConvert() {
        val artistic = SceneNode(id = "a", name = "Art", type = NodeType.TEXT, x = 0f, y = 0f, width = 80f, height = 30f, text = "Hi")
        val frame = artistic.copy(id = "f", storyId = "s1", text = null)
        val openPath = rect("p").copy(type = NodeType.PATH, closed = false)
        val closedPath = rect("cp").copy(type = NodeType.PATH, closed = true)
        val line = rect("l").copy(type = NodeType.LINE)

        assertEquals(TextObjectKind.ARTISTIC, TextFrames.kindOf(artistic))
        assertEquals(TextObjectKind.FRAME, TextFrames.kindOf(frame))
        assertNull(TextFrames.kindOf(rect("r")))
        assertFalse(TextFrames.canBecomeFrame(openPath))
        assertFalse(TextFrames.canBecomeFrame(line))
        assertTrue(TextFrames.canBecomeFrame(closedPath))
        val converted = TextFrames.shapeToFrame(closedPath, "story-1")!!
        assertEquals(NodeType.TEXT, converted.type)
        assertEquals("story-1", converted.storyId)
        assertTrue(converted.anchors == closedPath.anchors && converted.closed == closedPath.closed)
        assertNull(TextFrames.shapeToFrame(closedPath, ""))
    }

    @Test
    fun viewModelConvertsSelectedShapeAndArtisticTextIntoFramesWithStories() {
        val vm = readyVm()
        vm.addNode(rect("shape-frame"))
        vm.selectNodes(listOf("shape-frame"))
        vm.convertSelectedShapeToTextFrame()
        val shapeFrame = vm.uiState.value.nodes.first { it.id == "shape-frame" }
        assertEquals(TextObjectKind.FRAME, TextFrames.kindOf(shapeFrame))
        assertNotNull(shapeFrame.storyId)
        assertTrue(vm.uiState.value.stories.any { it.id == shapeFrame.storyId })

        vm.addNode(SceneNode(
            id = "art-frame", name = "Art", type = NodeType.TEXT,
            x = 0f, y = 0f, width = 120f, height = 30f, text = "Hello"
        ))
        vm.selectNodes(listOf("art-frame"))
        assertEquals(TextObjectKind.ARTISTIC, vm.selectedTextKind())
        vm.convertSelectedArtisticTextToFrame()
        val artFrame = vm.uiState.value.nodes.first { it.id == "art-frame" }
        assertEquals(TextObjectKind.FRAME, TextFrames.kindOf(artFrame))
        val story = vm.uiState.value.stories.first { it.id == artFrame.storyId }
        assertEquals("Hello", story.text)
    }
}
