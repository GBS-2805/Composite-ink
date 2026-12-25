package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.FlowFrame
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.ParagraphStyle
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.model.DesignTokens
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

/** Phase G3: named paragraph and character styles: apply, edit propagation, new from selection, undo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class TextStyleG3Test {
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

    private fun frame(
        id: String, x: Float, y: Float, story: String, page: String,
        fontSize: Float = 20f, fontWeight: Int = 600, fontFamily: String = "Sans",
        align: String = "left", lineHeight: Float = 1.25f, tracking: Float = 0f,
        fillHex: String = "#FFFFFF", textColorHex: String? = null,
        transform: String = "none", spaceBefore: Float = 0f, spaceAfter: Float = 0f
    ) = SceneNode(
        id = id, name = "Text frame", type = NodeType.TEXT, x = x, y = y, width = 260f, height = 160f,
        text = null, fontSize = fontSize, fontWeight = fontWeight, fontFamily = fontFamily,
        textAlign = align, lineHeightMultiplier = lineHeight, letterSpacingEm = tracking,
        fill = FillValue(solidHex = fillHex), textColorHex = textColorHex, textTransform = transform,
        storyId = story, artboardId = page, spaceBefore = spaceBefore, spaceAfter = spaceAfter
    )

    private fun idle(vm: StudioViewModel, ms: Long = 300) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    @Test
    fun newFromSelectionMakesAStyleFromTheFrameSettingsAndUndoesInOneStep() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id, fontFamily = "Serif", fontWeight = 700, fontSize = 30f, align = "right", lineHeight = 1.4f, tracking = 0.02f, fillHex = "#112233", textColorHex = "#112233", spaceBefore = 6f, spaceAfter = 3f))
        vm.commitTextEdit("tf1", "Hello style")
        vm.selectNodes(listOf("tf1"))
        idle(vm)

        // New from selection: a paragraph style that copies the frame's paragraph settings and applies it.
        val style = vm.newParagraphStyleFromSelection()
        assertNotNull(style)
        style!!
        val s = vm.uiState.value
        assertEquals(listOf("Paragraph 1"), s.paragraphStyles.map { it.name })
        assertEquals("Serif", style.fontFamily)
        assertEquals(700, style.fontWeight)
        assertEquals(30f, style.fontSize, 0.01f)
        assertEquals(1.4f, style.lineHeight, 0.01f)
        assertEquals(0.02f, style.letterSpacingEm, 0.001f)
        assertEquals("right", style.align)
        assertEquals("#112233", style.colorHex)
        assertEquals(6f, style.spaceBefore, 0.01f)
        assertEquals(3f, style.spaceAfter, 0.01f)
        assertEquals("the new style is applied to the selected frame", style.id, s.nodes.first { it.id == "tf1" }.paragraphStyleId)

        // A second one gets the next name.
        val second = vm.newParagraphStyleFromSelection()
        assertEquals("Paragraph 2", second?.name)
        assertEquals(2, vm.uiState.value.paragraphStyles.size)
        vm.undo()
        assertEquals(listOf("Paragraph 1"), vm.uiState.value.paragraphStyles.map { it.name })

        // With no text frame selected nothing is made.
        vm.selectNodes(emptyList())
        assertNull(vm.newParagraphStyleFromSelection())
        assertEquals(1, vm.uiState.value.paragraphStyles.size)
    }

    @Test
    fun characterStyleFromSelectionHoldsFontWeightSizeTrackingCaseAndColour() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id, fontFamily = "Mono", fontWeight = 800, fontSize = 14f, tracking = 0.1f, transform = "uppercase", textColorHex = "#445566"))
        vm.commitTextEdit("tf1", "Small caps")
        vm.selectNodes(listOf("tf1"))
        idle(vm)
        val style = vm.newCharacterStyleFromSelection()
        assertNotNull(style)
        style!!
        assertEquals("Character 1", style.name)
        assertEquals("Mono", style.fontFamily)
        assertEquals(800, style.fontWeight)
        assertEquals(14f, style.fontSize, 0.01f)
        assertEquals(0.1f, style.letterSpacingEm, 0.001f)
        assertEquals("uppercase", style.textTransform)
        assertEquals("#445566", style.colorHex)
        assertEquals("the new character style is applied to the selected frame", style.id, vm.uiState.value.nodes.first { it.id == "tf1" }.characterStyleId)
        // The renderer draws character-style case through the shared text transform.
        assertEquals("SMALL CAPS", com.example.inkstudio.engine.TypographyMath.applyTransform("Small caps", style.textTransform))
    }

    @Test
    fun applyAParagraphStyleToAFrameAndUndoPutsTheOldSettingsBackInOneStep() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id, fontSize = 32f, fontWeight = 800))
        vm.commitTextEdit("tf1", "Heading text")
        vm.selectNodes(listOf("tf1"))
        idle(vm)
        val style = vm.newParagraphStyleFromSelection()!!
        // A second frame with its own settings.
        vm.addNode(frame("tf2", ab.x + 20f, ab.y + 240f, "st2", ab.id, fontSize = 12f, fontWeight = 400, align = "right", fontFamily = "Mono", textColorHex = "#00FF00"))
        vm.commitTextEdit("tf2", "Body text here")
        vm.selectNodes(listOf("tf2"))
        idle(vm)
        val before = vm.uiState.value.nodes.first { it.id == "tf2" }

        // Tap the style: the frame's text settings become the style's settings.
        vm.applyParagraphStyle(style.id)
        var n2 = vm.uiState.value.nodes.first { it.id == "tf2" }
        assertEquals(style.id, n2.paragraphStyleId)
        assertEquals(32f, n2.fontSize, 0.01f)
        assertEquals(800, n2.fontWeight)
        assertEquals("Sans", n2.fontFamily)
        assertEquals("left", n2.textAlign)
        assertEquals(style.lineHeight, n2.lineHeightMultiplier, 0.01f)
        assertEquals(style.colorHex, n2.textColorHex)
        // The flow sees the new size right away (wrap settings changed, cache recomputed).
        val flow = vm.textFlowsNow().getValue("st2")
        assertEquals(32f, flow.slices.getValue("tf2").fontSize, 0.01f)

        // One undo: the old settings are back, the frame no longer uses the style.
        vm.undo()
        n2 = vm.uiState.value.nodes.first { it.id == "tf2" }
        assertEquals("selecting the old frame", before.copy(), n2)
        assertNull(n2.paragraphStyleId)
        assertEquals(12f, n2.fontSize, 0.01f)
        assertEquals(400, n2.fontWeight)
        assertEquals("right", n2.textAlign)
        assertEquals("Mono", n2.fontFamily)
        assertEquals("#00FF00", n2.textColorHex)
        // And redo applies it again.
        vm.redo()
        assertEquals(style.id, vm.uiState.value.nodes.first { it.id == "tf2" }.paragraphStyleId)
    }

    @Test
    fun editingAStyleUpdatesEveryFrameThatUsesItAndLeavesOtherFramesAlone() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id, fontSize = 20f, fontWeight = 600))
        vm.commitTextEdit("tf1", "One two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen")
        vm.selectNodes(listOf("tf1"))
        idle(vm)
        val style = vm.newParagraphStyleFromSelection()!!
        // Frame 2 applies the same style; frame 3 stays without a style.
        vm.addNode(frame("tf2", ab.x + 20f, ab.y + 240f, "st2", ab.id))
        vm.commitTextEdit("tf2", "A second frame with the same style.")
        vm.addNode(frame("tf3", ab.x + 20f, ab.y + 440f, "st3", ab.id, fontSize = 15f, fontWeight = 400, align = "center"))
        vm.commitTextEdit("tf3", "No style on this frame.")
        vm.selectNodes(listOf("tf2"))
        idle(vm)
        vm.applyParagraphStyle(style.id)
        assertEquals(style.id, vm.uiState.value.nodes.first { it.id == "tf2" }.paragraphStyleId)
        assertEquals(2, vm.uiState.value.nodes.count { it.paragraphStyleId == style.id })
        val flowBefore = vm.textFlowsNow().getValue("st1")

        // Long-press edit: bigger, bolder, centred, tracked out, red, with paragraph space.
        val edited = style.copy(
            name = "Big Red", fontSize = 36f, fontWeight = 800, align = "center",
            lineHeight = 1.5f, letterSpacingEm = 0.05f, colorHex = "#FF0000",
            spaceBefore = 10f, spaceAfter = 6f
        )
        vm.updateParagraphStyle(edited)
        val s = vm.uiState.value
        assertEquals("Big Red", s.paragraphStyles.single { it.id == style.id }.name)
        listOf("tf1", "tf2").forEach { id ->
            val n = s.nodes.first { it.id == id }
            assertEquals("frame $id follows the edited style", 36f, n.fontSize, 0.01f)
            assertEquals(800, n.fontWeight)
            assertEquals("center", n.textAlign)
            assertEquals(1.5f, n.lineHeightMultiplier, 0.01f)
            assertEquals(0.05f, n.letterSpacingEm, 0.001f)
            assertEquals("#FF0000", n.textColorHex)
            assertEquals(10f, n.spaceBefore, 0.01f)
            assertEquals(6f, n.spaceAfter, 0.01f)
            assertEquals("frame $id still uses the style", style.id, n.paragraphStyleId)
        }
        val other = s.nodes.first { it.id == "tf3" }
        assertEquals("a frame without the style does not change", 15f, other.fontSize, 0.01f)
        assertEquals(400, other.fontWeight)
        assertEquals("center", other.textAlign)
        assertNull(other.paragraphStyleId)

        // The flow is recomputed for the new size, and paragraph space takes room in the frame.
        val flowAfter = vm.textFlowsNow().getValue("st1")
        assertEquals(36f, flowAfter.slices.getValue("tf1").fontSize, 0.01f)
        assertEquals(10f, flowAfter.slices.getValue("tf1").topInset, 0.01f)
        assertTrue("the bigger text needs more lines", flowAfter.placedLines != flowBefore.placedLines || flowAfter.isOverset)
        assertTrue("the overset red plus follows the edited style", flowAfter.isOverset)

        // One undo puts the style and both frames back.
        vm.undo()
        val u = vm.uiState.value
        assertEquals("Paragraph 1", u.paragraphStyles.single { it.id == style.id }.name)
        listOf("tf1", "tf2").forEach { id ->
            val n = u.nodes.first { it.id == id }
            assertEquals(20f, n.fontSize, 0.01f)
            assertEquals(600, n.fontWeight)
            assertEquals("left", n.textAlign)
            assertEquals(0f, n.spaceBefore, 0.01f)
        }
        assertEquals(15f, u.nodes.first { it.id == "tf3" }.fontSize, 0.01f)

        // Redo puts the edited style and both frames back.
        vm.redo()
        assertEquals(36f, vm.uiState.value.nodes.first { it.id == "tf1" }.fontSize, 0.01f)
        assertEquals(36f, vm.uiState.value.nodes.first { it.id == "tf2" }.fontSize, 0.01f)
    }

    @Test
    fun editingACharacterStyleUpdatesEveryFrameThatUsesItAndUndoesInOneStep() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id, fontFamily = "Mono", fontWeight = 700, fontSize = 16f, tracking = 0.04f, transform = "none", textColorHex = "#222222"))
        vm.commitTextEdit("tf1", "Alpha beta")
        vm.selectNodes(listOf("tf1"))
        idle(vm)
        val style = vm.newCharacterStyleFromSelection()!!
        vm.addNode(frame("tf2", ab.x + 20f, ab.y + 240f, "st2", ab.id, fontSize = 18f, align = "right"))
        vm.commitTextEdit("tf2", "Gamma delta")
        vm.addNode(frame("tf3", ab.x + 20f, ab.y + 440f, "st3", ab.id, fontFamily = "Serif", fontWeight = 400, fontSize = 22f))
        vm.commitTextEdit("tf3", "Untouched")
        vm.selectNodes(listOf("tf2"))
        idle(vm)
        vm.applyCharacterStyle(style.id)
        var n2 = vm.uiState.value.nodes.first { it.id == "tf2" }
        assertEquals(style.id, n2.characterStyleId)
        assertEquals("Mono", n2.fontFamily)
        assertEquals(700, n2.fontWeight)
        assertEquals(16f, n2.fontSize, 0.01f)
        assertEquals(0.04f, n2.letterSpacingEm, 0.001f)
        assertEquals("#222222", n2.textColorHex)
        assertEquals("paragraph settings stay", "right", n2.textAlign)

        val edited = style.copy(name = "Loud", fontWeight = 800, fontSize = 28f, letterSpacingEm = 0.12f, textTransform = "uppercase", colorHex = "#AA0000")
        vm.updateCharacterStyle(edited)
        val s = vm.uiState.value
        listOf("tf1", "tf2").forEach { id ->
            val n = s.nodes.first { it.id == id }
            assertEquals("frame $id follows the character style", 28f, n.fontSize, 0.01f)
            assertEquals(800, n.fontWeight)
            assertEquals(0.12f, n.letterSpacingEm, 0.001f)
            assertEquals("uppercase", n.textTransform)
            assertEquals("#AA0000", n.textColorHex)
            assertEquals(style.id, n.characterStyleId)
        }
        val n3 = s.nodes.first { it.id == "tf3" }
        assertEquals("a frame without the character style does not change", 22f, n3.fontSize, 0.01f)
        assertEquals(400, n3.fontWeight)
        assertNull(n3.characterStyleId)

        vm.undo()
        val u = vm.uiState.value
        assertEquals("Character 1", u.characterStyles.single { it.id == style.id }.name)
        assertEquals(16f, u.nodes.first { it.id == "tf1" }.fontSize, 0.01f)
        assertEquals(16f, u.nodes.first { it.id == "tf2" }.fontSize, 0.01f)
        assertEquals("none", u.nodes.first { it.id == "tf1" }.textTransform)
    }

    @Test
    fun paragraphSpaceBeforeAndAfterReserveRoomInTheFrame() {
        val story = TextStory("s1", "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty")
        val plainFrame = FlowFrame("f1", 0f, 0f, 300f, 50f, fontSize = 20f, lineHeightMultiplier = 1.25f)
        val plain = TextFlow.flow(story, listOf(plainFrame))
        assertEquals("50 px box, 25 px lines: two lines fit", 2, plain.slices.getValue("f1").lines.size)
        assertEquals(0f, plain.slices.getValue("f1").topInset, 0.01f)

        val spaced = TextFlow.flow(story, listOf(plainFrame.copy(spaceBefore = 6f, spaceAfter = 6f)))
        val slice = spaced.slices.getValue("f1")
        assertEquals("50 - 12 = 38 px left for lines: one line fits", 1, slice.lines.size)
        assertEquals("the first line starts below the space before", 6f, slice.topInset, 0.01f)
        assertTrue(spaced.isOverset)
        assertEquals("f1", spaced.oversetFrameId)
        // Cache key: a spacing change is a layout change.
        assertTrue(plainFrame.copy(spaceBefore = 6f).signature != plainFrame.signature)
    }

    @Test
    fun stylesAreSavedInTheBoardFileAndOldFilesDecodeWithNoStyles() {
        val old = """
            {"nodes":[],"artboards":[{"id":"ab-old","name":"Old board","x":0.0,"y":0.0,"width":390.0,"height":700.0}],
             "activeArtboardId":"ab-old","tokens":{"name":"T","primaryHex":"#111111","accentHex":"#222222","surfaceHex":"#333333","inkHex":"#444444","mutedHex":"#555555","radius":8.0,"spacing":8.0}}
        """.trimIndent()
        val decodedOld = ProjectStore.decode(old)
        assertNotNull(decodedOld)
        assertTrue(decodedOld!!.paragraphStyles.isEmpty())
        assertTrue(decodedOld.characterStyles.isEmpty())

        val snap = ProjectSnapshot(
            nodes = emptyList(),
            artboards = decodedOld.artboards,
            activeArtboardId = "ab-old",
            tokens = DesignTokens(name = "T", primaryHex = "#111111", accentHex = "#222222", surfaceHex = "#333333", inkHex = "#444444", mutedHex = "#555555", radius = 8f, spacing = 8f),
            paragraphStyles = listOf(ParagraphStyle(id = "ps_1", name = "Heading", fontSize = 32f, fontWeight = 800, align = "center", colorHex = "#FF0000", spaceBefore = 8f, spaceAfter = 4f)),
            characterStyles = listOf(CharacterStyle(id = "cs_1", name = "Label", fontFamily = "Mono", fontWeight = 700, fontSize = 11f, letterSpacingEm = 0.08f, textTransform = "uppercase", colorHex = "#00AA00"))
        )
        val round = ProjectStore.decode(ProjectStore.encode(snap))
        assertEquals(snap.paragraphStyles, round!!.paragraphStyles)
        assertEquals(snap.characterStyles, round.characterStyles)
    }

    @Test
    fun applyRequiresATextFrameSelection() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 20f, ab.y + 40f, "st1", ab.id))
        vm.selectNodes(listOf("tf1"))
        val p = vm.newParagraphStyleFromSelection()!!
        val c = vm.newCharacterStyleFromSelection()!!
        vm.selectNodes(emptyList())
        val nodes = vm.uiState.value.nodes
        // Nothing selected: a tap changes nothing.
        vm.applyParagraphStyle(p.id)
        vm.applyCharacterStyle(c.id)
        assertEquals(nodes, vm.uiState.value.nodes)
        // Unknown ids do nothing.
        vm.selectNodes(listOf("tf1"))
        vm.applyParagraphStyle("missing")
        vm.applyCharacterStyle("missing")
        assertEquals(nodes, vm.uiState.value.nodes)
        // Updating an unknown style does nothing and pushes no undo step.
        vm.updateParagraphStyle(p.copy(id = "missing"))
        vm.updateCharacterStyle(c.copy(id = "missing"))
        assertEquals(nodes, vm.uiState.value.nodes)
    }
}
