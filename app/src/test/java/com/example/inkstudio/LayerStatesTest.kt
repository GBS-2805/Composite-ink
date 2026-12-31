package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.LayerStateOps
import com.example.inkstudio.model.LayerFx
import com.example.inkstudio.model.LayerQuery
import com.example.inkstudio.model.LayerQueryScope
import com.example.inkstudio.model.LayerState
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LayerStatesTest {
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

    private fun node(
        id: String, name: String, type: NodeType = NodeType.RECT,
        locked: Boolean = false, tag: String = "", visible: Boolean = true,
        fx: LayerFx? = null, artboard: String = "board-a"
    ) = SceneNode(
        id = id, name = name, type = type, x = 0f, y = 0f, width = 20f, height = 20f,
        locked = locked, colorTag = tag, visible = visible, fx = fx, artboardId = artboard
    )

    @Test
    fun captureApplyAndQueryRespectRulesAndScope() {
        val nodes = listOf(
            node("a", "Hero Title", NodeType.TEXT, tag = "red", fx = LayerFx(blur = 4f)),
            node("b", "Hero Card", NodeType.CARD, locked = true, tag = "blue"),
            node("c", "Footer Note", NodeType.TEXT, tag = "red")
        )
        val state = LayerStateOps.capture("s1", "Title only", nodes)
        val edited = nodes.map {
            if (it.id == "a") it.copy(visible = false, fx = null) else it
        }
        val restored = LayerStateOps.apply(state, edited)
        assertTrue(restored.first { it.id == "a" }.visible)
        assertEquals(4f, restored.first { it.id == "a" }.fx!!.blur, 0f)

        assertEquals(
            listOf("a"),
            LayerStateOps.query(LayerQuery(nameContains = "hero", types = setOf(NodeType.TEXT)), nodes, LayerQueryScope.DOCUMENT, emptyList(), "board-a").map { it.id }
        )
        assertEquals(
            listOf("b"),
            LayerStateOps.query(LayerQuery(nameRegex = "^Hero.*", locked = true), nodes, LayerQueryScope.DOCUMENT, emptyList(), "board-a").map { it.id }
        )
        assertEquals(
            listOf("a", "c"),
            LayerStateOps.query(LayerQuery(tagColor = "red"), nodes, LayerQueryScope.DOCUMENT, emptyList(), "board-a").map { it.id }
        )
        assertEquals(
            listOf("c"),
            LayerStateOps.query(LayerQuery(tagColor = "red"), nodes, LayerQueryScope.SELECTION, listOf("c"), "board-a").map { it.id }
        )
        val otherBoard = nodes + node("d", "Other red", tag = "red", artboard = "board-b")
        assertEquals(
            listOf("a", "c"),
            LayerStateOps.query(LayerQuery(tagColor = "red"), otherBoard, LayerQueryScope.ARTBOARD, emptyList(), "board-a").map { it.id }
        )
    }

    @Test
    fun viewModelQueryUsesSelectionScopeAndLeavesOtherLayersAlone() {
        val vm = readyVm()
        val boardId = vm.uiState.value.activeArtboardId
        vm.addNode(node("qs-a", "Hero Alpha", NodeType.TEXT, artboard = boardId))
        vm.addNode(node("qs-b", "Footer Beta", NodeType.RECT, artboard = boardId))
        vm.addNode(node("qs-c", "Aside Gamma", NodeType.RECT, artboard = boardId))
        vm.selectNodes(listOf("qs-a", "qs-b"))
        val matched = vm.applyLayerQuery(LayerQuery(nameContains = "Hero"), LayerQueryScope.SELECTION)
        assertEquals(1, matched)
        val byId = vm.uiState.value.nodes.associateBy { it.id }
        assertTrue(byId["qs-a"]!!.visible)
        assertTrue(!byId["qs-b"]!!.visible)
        assertTrue("layer outside selection scope stays visible", byId["qs-c"]!!.visible)
    }

    @Test
    fun viewModelSavesAppliesQueryAndPersistsStates() {
        val vm = readyVm()
        val boardId = vm.uiState.value.activeArtboardId
        vm.addNode(node("ls-a", "Hero Alpha", NodeType.TEXT, tag = "red", fx = LayerFx(blur = 3f), artboard = boardId))
        vm.addNode(node("ls-b", "Footer Beta", NodeType.RECT, tag = "blue", artboard = boardId))
        val saved = vm.saveLayerState("Focus")!!
        assertEquals("Focus", saved.name)
        assertTrue("ls-a" in saved.visibility)

        val matched = vm.applyLayerQuery(LayerQuery(nameRegex = "^Footer Beta$"))
        assertEquals(1, matched)
        assertTrue(vm.uiState.value.nodes.none { it.id == "ls-a" && it.visible })

        vm.applyLayerState(saved.id)
        val state = vm.uiState.value
        val restored = state.nodes.first { it.id == "ls-a" }
        assertTrue(restored.visible)
        assertEquals(3f, restored.fx!!.blur, 0f)

        val snapshot = ProjectSnapshot(
            nodes = state.nodes,
            artboards = state.artboards,
            activeArtboardId = state.activeArtboardId,
            tokens = state.tokens,
            layerStates = state.layerStates
        )
        val encoded = ProjectStore.encode(snapshot)
        val decoded = ProjectStore.decode(encoded)!!
        assertEquals(listOf("Focus"), decoded.layerStates.map { it.name })
        assertEquals(saved.visibility, decoded.layerStates.first().visibility)
        assertEquals(3f, decoded.layerStates.first().effects["ls-a"]!!.blur, 0f)
    }
}
