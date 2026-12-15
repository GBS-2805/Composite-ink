package com.example.inkstudio

import com.example.inkstudio.data.KitsRepository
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
    private val board = KitsRepository.ARTBOARD_PRESETS.first()

    @Test fun defaultDropIsWebSizeAndCenteredBand() {
        val zone = HtmlBlockRules.dropZone(board, CanvasViewport(panX = 0f, panY = 0f, zoom = 0.946f), 393f, 852f)
        val node = HtmlBlockRules.buildHtmlBlockNode("beui-select", "Select", board.id, zone, emptyList())
        assertEquals(420f, node.width)
        assertEquals(262f, node.height)
        assertEquals(10f, node.cornerRadius)
        assertEquals("beui-select", node.htmlBlockId)
        assertEquals(NodeType.COMPONENT, node.type)
        // Web formula: round(center.x - 210), round(center.y - 131).
        assertEquals(kotlin.math.round(zone.centerX - 210f), node.x)
        assertEquals(kotlin.math.round(zone.centerY - 131f), node.y)
    }

    @Test fun placeClearOfMovesAwayFromExistingNode() {
        val zone = HtmlBlockRules.dropZone(board, CanvasViewport(zoom = 0.946f), 393f, 852f)
        val first = HtmlBlockRules.buildHtmlBlockNode("beui-select", "Select", board.id, zone, emptyList())
        val second = HtmlBlockRules.buildHtmlBlockNode("beui-tabs", "Tabs", board.id, zone, listOf(first))
        assertTrue(kotlin.math.abs(second.x - first.x) >= 64f || kotlin.math.abs(second.y - first.y) >= 64f)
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
