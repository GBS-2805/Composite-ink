package com.example.inkstudio

import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.HtmlBlockRules
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlBlockRulesTest {
    // Web parity fixture: a plain 390 x 700 board, the size the web editor drops onto.
    private val board = Artboard("ab-first", "My first board", 0f, 0f, 390f, 700f, "#0F1115")

    @Test fun defaultDropIsWebSizeAndPosition() {
        val zone = HtmlBlockRules.dropZone(board, CanvasViewport(panX = 0f, panY = 0f, zoom = 0.946f), 393f, 852f)
        val node = HtmlBlockRules.buildHtmlBlockNode("beui-select", "Select", board.id, zone, emptyList())
        assertEquals(420f, node.width)
        assertEquals(640f, node.height)
        // True block drop: no wrapper card around the dropped code.
        assertEquals(0f, node.cornerRadius)
        assertEquals("transparent", node.fill.solidHex)
        assertEquals("beui-select", node.htmlBlockId)
        assertEquals(NodeType.COMPONENT, node.type)
        // The web board lands every dropped block at top 65, X -15.
        assertEquals(-15f, node.x)
        assertEquals(65f, node.y)
    }

    @Test fun dropStaysAtWebPositionNextToExistingNode() {
        val zone = HtmlBlockRules.dropZone(board, CanvasViewport(zoom = 0.946f), 393f, 852f)
        val first = HtmlBlockRules.buildHtmlBlockNode("beui-select", "Select", board.id, zone, emptyList())
        val second = HtmlBlockRules.buildHtmlBlockNode("beui-tabs", "Tabs", board.id, zone, listOf(first))
        assertEquals(-15f, second.x)
        assertEquals(65f, second.y)
        assertEquals(first.width, second.width)
        assertEquals(first.height, second.height)
    }

    @Test fun htmlEditsSurviveBoardStoreRoundTrip() {
        val node = SceneNode(
            id = "html_1", name = "Select", type = NodeType.COMPONENT,
            x = -15f, y = 219f, width = 420f, height = 262f,
            fill = FillValue("#FFFFFF"), cornerRadius = 10f,
            htmlBlockId = "beui-select", htmlTitle = "Edited title",
            htmlText = "Edited body", htmlPrimaryHex = "#EB631B", htmlAccentHex = "#059669"
        )
        val snapshot = ProjectSnapshot(
            nodes = listOf(node), artboards = listOf(board),
            activeArtboardId = board.id, tokens = KitsRepository.STARTER_TOKENS
        )
        val raw = BoardStore.encodeBoard(BoardFile(id = "b1", name = "test", project = snapshot))
        val back = BoardStore.decodeBoard(raw)
        assertNotNull(back)
        val restored = back!!.project.nodes.first()
        assertEquals("beui-select", restored.htmlBlockId)
        assertEquals("Edited title", restored.htmlTitle)
        assertEquals("Edited body", restored.htmlText)
        assertEquals("#EB631B", restored.htmlPrimaryHex)
        assertEquals("#059669", restored.htmlAccentHex)
        assertEquals(node.x, restored.x)
        assertEquals(node.y, restored.y)
    }

    @Test fun domSnapshotEqualityIsStable() {
        val a = BlockDomSnapshot(title = "A", text = "B", primaryHex = "#000000", accentHex = "#FFFFFF")
        val b = a.copy()
        assertEquals(a, b)
    }
}
