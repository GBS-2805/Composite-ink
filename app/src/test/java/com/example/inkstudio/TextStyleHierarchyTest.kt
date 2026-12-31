package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.StyleOverrideChoice
import com.example.inkstudio.engine.TextStyleOps
import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.GroupStyle
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.ParagraphStyle
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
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
class TextStyleHierarchyTest {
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

    private fun textNode(id: String, y: Float = 0f, size: Float = 20f) = SceneNode(
        id = id, name = id, type = NodeType.TEXT,
        x = 0f, y = y, width = 120f, height = 40f,
        text = "Hello", fontFamily = "Sans", fontWeight = 600, fontSize = size, textColorHex = "#111111"
    )

    @Test
    fun basedOnResolvesOverridesAndGroupChainMerges() {
        val base = ParagraphStyle(id = "p0", name = "Base", fontFamily = "Serif", fontWeight = 700, fontSize = 24f, colorHex = "#222222")
        val child = ParagraphStyle(
            id = "p1", name = "Child", fontFamily = "Serif", fontWeight = 700, fontSize = 32f,
            colorHex = "#222222", basedOnId = "p0",
            overrides = setOf("fontSize")
        )
        val resolved = TextStyleOps.resolveParagraph(child, listOf(base, child))
        assertEquals(32f, resolved.fontSize, 0f)
        assertEquals("Serif", resolved.fontFamily)
        assertEquals(700, resolved.fontWeight)
        assertEquals("#222222", resolved.colorHex)

        val cbase = CharacterStyle(id = "c0", name = "CBase", fontFamily = "Mono", fontSize = 18f, colorHex = "#333333")
        val cchild = CharacterStyle(id = "c1", name = "CChild", fontFamily = "Mono", fontSize = 30f, colorHex = "#333333", basedOnId = "c0", overrides = setOf("fontSize"))
        assertEquals(30f, TextStyleOps.resolveCharacter(cchild, listOf(cbase, cchild)).fontSize, 0f)
        assertEquals("#333333", TextStyleOps.resolveCharacter(cchild, listOf(cbase, cchild)).colorHex)

        val g0 = GroupStyle(id = "g0", name = "G0", paragraphStyleIds = listOf("p0"))
        val g1 = GroupStyle(id = "g1", name = "G1", basedOnId = "g0", characterStyleIds = listOf("c1"))
        val group = TextStyleOps.resolveGroup(g1, listOf(g0, g1))
        assertEquals(listOf("p0"), group.paragraphStyleIds)
        assertEquals(listOf("c1"), group.characterStyleIds)
    }

    @Test
    fun baseEditsPropagateToDerivedStylesAndKeepOverrides() {
        val vm = readyVm()
        vm.addNode(textNode("ts-b", y = 100f))
        vm.selectNodes(listOf("ts-b"))
        val p0 = vm.newParagraphStyleFromSelection()!!
        vm.updateParagraphStyle(p0.copy(fontSize = 26f, colorHex = "#222222"))
        val p1 = vm.deriveParagraphStyleFrom(p0.id)!!
        vm.updateParagraphStyle(vm.uiState.value.paragraphStyles.first { it.id == p1.id }.copy(fontSize = 32f))
        val p2 = vm.deriveParagraphStyleFrom(p1.id)!!
        vm.updateParagraphStyle(vm.uiState.value.paragraphStyles.first { it.id == p2.id }.copy(fontSize = 40f))
        vm.applyParagraphStyle(p2.id, StyleOverrideChoice.DROP_ALL)
        assertEquals(40f, vm.uiState.value.nodes.first { it.id == "ts-b" }.fontSize, 0f)

        // A base edit must re-render nodes using derived styles and keep child overrides.
        vm.updateParagraphStyle(vm.uiState.value.paragraphStyles.first { it.id == p0.id }.copy(fontSize = 50f, colorHex = "#ff0000"))
        val afterBase = vm.uiState.value.nodes.first { it.id == "ts-b" }
        assertEquals(40f, afterBase.fontSize, 0f)
        assertEquals("#ff0000", afterBase.textColorHex)
        assertTrue("colorHex" !in vm.uiState.value.paragraphStyles.first { it.id == p2.id }.overrides)

        // Editing a grandchild must not turn inherited fields into stale overrides.
        val p2now = vm.uiState.value.paragraphStyles.first { it.id == p2.id }
        vm.updateParagraphStyle(p2now.copy(lineHeight = 1.8f))
        val p2edited = vm.uiState.value.paragraphStyles.first { it.id == p2.id }
        val resolved = TextStyleOps.resolveParagraph(p2edited, vm.uiState.value.paragraphStyles)
        assertEquals(40f, resolved.fontSize, 0f)
        assertEquals("#ff0000", resolved.colorHex)
        assertTrue("colorHex" !in p2edited.overrides)
        assertEquals(1.8f, vm.uiState.value.nodes.first { it.id == "ts-b" }.lineHeightMultiplier, 0f)
    }

    @Test
    fun applyChoicesNextChainGroupAndClearLocalWorkInViewModel() {
        val vm = readyVm()
        vm.addNode(textNode("ts-a", y = 0f))
        vm.selectNodes(listOf("ts-a"))
        val p = vm.newParagraphStyleFromSelection()!!
        val c = vm.newCharacterStyleFromSelection()!!
        val p2raw = vm.newParagraphStyleFromSelection()!!
        vm.updateParagraphStyle(p2raw.copy(name = "Second", fontSize = 30f, nextStyleId = p.id))
        val p2id = p2raw.id

        // Local edit (size differs from the style) survives Keep local, then clears.
        vm.updateSelectedNode { it.copy(characterStyleId = null, fontSize = 44f) }
        vm.applyParagraphStyle(p2id, StyleOverrideChoice.KEEP_LOCAL_AND_CHARACTER)
        assertEquals(44f, vm.uiState.value.nodes.first { it.id == "ts-a" }.fontSize, 0f)
        // Drop local uses the paragraph style size and drops the character style.
        vm.applyParagraphStyle(p2id, StyleOverrideChoice.DROP_ALL)
        val dropped = vm.uiState.value.nodes.first { it.id == "ts-a" }
        assertEquals(30f, dropped.fontSize, 0f)
        assertNull(dropped.characterStyleId)

        // Based-on and Next Style chain.
        vm.applyParagraphStyle(p.id, StyleOverrideChoice.DROP_ALL)
        val derived = vm.deriveParagraphStyleFrom(p.id)!!
        assertTrue(derived.basedOnId == p.id)
        assertEquals(p.fontSize, TextStyleOps.resolveParagraph(derived, vm.uiState.value.paragraphStyles).fontSize, 0f)

        vm.updateParagraphStyle(p.copy(nextStyleId = p2id))
        vm.applyParagraphStyle(p.id, StyleOverrideChoice.DROP_LOCAL_KEEP_CHARACTER)
        vm.applyNextParagraphStyle()
        assertEquals(p2id, vm.uiState.value.nodes.first { it.id == "ts-a" }.paragraphStyleId)

        // Group style applies paragraph then character styles.
        vm.applyCharacterStyle(c.id)
        val group = vm.newGroupStyleFromSelection()!!
        vm.applyParagraphStyle(p2id, StyleOverrideChoice.DROP_ALL)
        vm.applyGroupStyle(group.id)
        assertEquals(c.id, vm.uiState.value.nodes.first { it.id == "ts-a" }.characterStyleId)

        // Clear local formatting restores the named paragraph settings.
        vm.updateSelectedNode { it.copy(characterStyleId = null, fontSize = 99f) }
        vm.clearLocalFormatting()
        assertEquals(30f, vm.uiState.value.nodes.first { it.id == "ts-a" }.fontSize, 0f)
        assertEquals("Second", vm.uiState.value.paragraphStyles.first { it.id == p2id }.name)

        // Group styles persist with the project.
        val state = vm.uiState.value
        val snapshot = ProjectSnapshot(
            nodes = state.nodes, artboards = state.artboards,
            activeArtboardId = state.activeArtboardId, tokens = state.tokens,
            paragraphStyles = state.paragraphStyles, characterStyles = state.characterStyles,
            groupStyles = state.groupStyles
        )
        val decoded = ProjectStore.decode(ProjectStore.encode(snapshot))!!
        assertEquals(1, decoded.groupStyles.size)
        assertEquals(1, decoded.paragraphStyles.count { it.id == derived.id })
    }
}
