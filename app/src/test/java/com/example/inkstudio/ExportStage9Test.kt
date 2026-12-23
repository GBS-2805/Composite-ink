package com.example.inkstudio

import com.example.inkstudio.engine.AiExporter
import com.example.inkstudio.engine.ExportLayout
import com.example.inkstudio.engine.ExportNames
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.engine.psd.PsdParser
import com.example.inkstudio.engine.psd.PsdWriter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document

class ExportStage9Test {

    private val boardA = Artboard(id = "a", name = "Proof board", x = 0f, y = 0f, width = 390f, height = 700f)
    private val boardB = Artboard(id = "b", name = "Detail board", x = 500f, y = 0f, width = 200f, height = 300f)

    private fun textNode(id: String, boardId: String, text: String) = SceneNode(
        id = id,
        name = id,
        type = NodeType.TEXT,
        x = 10f,
        y = 40f,
        width = 160f,
        height = 24f,
        fill = FillValue("#112233"),
        text = text,
        artboardId = boardId
    )

    // ---------- 9c: layout rule ----------

    @Test
    fun layoutPutsBoardsInOneRowStartFirst() {
        val layout = ExportLayout.layout(listOf(boardA, boardB), activeArtboardId = "b", scale = 1)
        assertEquals(listOf("b", "a"), layout.placements.map { it.artboardId })
        val first = layout.placements[0]
        val second = layout.placements[1]
        assertEquals(0, first.x)
        assertEquals(0, first.y)
        assertEquals(200, first.width)
        assertEquals(300, first.height)
        assertEquals(200 + ExportLayout.DEFAULT_GAP.toInt(), second.x)
        assertEquals(0, second.y)
        assertEquals(200 + ExportLayout.DEFAULT_GAP.toInt() + 390, layout.width)
        assertEquals(700, layout.height)
    }

    @Test
    fun layoutWrapsWhenRowIsTooWide() {
        val layout = ExportLayout.layout(listOf(boardA, boardB), activeArtboardId = "a", scale = 1, maxRowWidth = 500f)
        val first = layout.placements[0]
        val second = layout.placements[1]
        assertEquals(0, first.y)
        assertEquals(700 + ExportLayout.DEFAULT_GAP.toInt(), second.y)
        assertEquals(0, second.x)
        assertEquals(390, layout.width)
        assertEquals(700 + ExportLayout.DEFAULT_GAP.toInt() + 300, layout.height)
    }

    @Test
    fun layoutScalesOffsetsAndCanvas() {
        val layout = ExportLayout.layout(listOf(boardA, boardB), activeArtboardId = "a", scale = 2)
        assertEquals(2, layout.scale)
        assertEquals(0, layout.placements[0].x)
        assertEquals((390 + ExportLayout.DEFAULT_GAP.toInt() + 200) * 2, layout.width)
        assertEquals(1400, layout.height)
        assertEquals((390 + ExportLayout.DEFAULT_GAP.toInt()) * 2, layout.placements[1].x)
    }

    @Test
    fun layoutWithOneBoardIsTheBoardItself() {
        val layout = ExportLayout.layout(listOf(boardA), activeArtboardId = "a", scale = 1)
        assertEquals(390, layout.width)
        assertEquals(700, layout.height)
        assertEquals(1, layout.placements.size)
    }

    @Test
    fun layoutBoxIsTheDeviceFrameOuterRect() {
        // iPhone 16 frame: bezel 11 + button 4.5 left/right, bezel 11 top/bottom => box 424 x 874.
        val phone = Artboard(id = "p", name = "iPhone 16", x = 600f, y = 0f, width = 393f, height = 852f, device = "iphone-16")
        val layout = ExportLayout.layout(listOf(boardA, phone), activeArtboardId = "a", scale = 1)
        assertEquals(listOf("a", "p"), layout.placements.map { it.artboardId })
        assertEquals(0, layout.placements[0].x)
        assertEquals(390 + ExportLayout.DEFAULT_GAP.toInt(), layout.placements[1].x)
        assertEquals(393, layout.placements[1].width)
        assertEquals(852, layout.placements[1].height)
        assertEquals(390 + ExportLayout.DEFAULT_GAP.toInt() + 424, layout.width)
        assertEquals(874, layout.height)

        val at2x = ExportLayout.layout(listOf(boardA, phone), activeArtboardId = "a", scale = 2)
        assertEquals((390 + ExportLayout.DEFAULT_GAP.toInt() + 424) * 2, at2x.width)
        assertEquals(1748, at2x.height)
        assertEquals((390 + ExportLayout.DEFAULT_GAP.toInt()) * 2, at2x.placements[1].x)
        // Layer left + frame width must end exactly at the canvas edge.
        assertEquals(at2x.width, at2x.placements[1].x + 848)
        assertEquals(at2x.height, 1748)
    }

    @Test
    fun layoutSingleDeviceBoardIsTheFrameBox() {
        val phone = Artboard(id = "p", name = "iPhone 16", width = 393f, height = 852f, device = "iphone-16")
        val layout = ExportLayout.layout(listOf(phone), activeArtboardId = "p", scale = 2)
        assertEquals(848, layout.width)
        assertEquals(1748, layout.height)
        assertEquals(0, layout.placements[0].x)
    }

    // ---------- 9d: file names ----------

    @Test
    fun exportNamesUseBoardSlugOrAllBoards() {
        assertEquals("proof-board", ExportNames.baseName(listOf(boardA, boardB), "a", allBoards = false))
        assertEquals("proof-board-all-boards", ExportNames.baseName(listOf(boardA, boardB), "a", allBoards = true))
        assertEquals("proof-board", ExportNames.baseName(listOf(boardA), "a", allBoards = true))
        assertEquals("proof-board-all-boards@2x.png", ExportNames.fileName(listOf(boardA, boardB), "a", true, "png", "@2x"))
        assertEquals("detail-board.psd", ExportNames.fileName(listOf(boardB), "b", false, "psd"))
    }

    // ---------- 9c: one SVG for all boards ----------

    private fun parse(xml: String): Document =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.byteInputStream())

    @Test
    fun svgAllHasOneRootBoardGroupsAndRealContent() {
        val nodes = listOf(textNode("t1", "a", "Hello board A"), textNode("t2", "b", "Hello board B"))
        val xml = SvgExporter.buildAll(listOf(boardA, boardB), nodes, SvgExporter.Options(includeBackground = false), activeArtboardId = "a", scale = 1)
        val document = parse(xml)
        val root = document.documentElement
        assertEquals("svg", root.tagName)
        assertEquals("638", root.getAttribute("width"))
        assertEquals("700", root.getAttribute("height"))
        assertEquals("0 0 638 700", root.getAttribute("viewBox"))

        val groups = root.getElementsByTagName("g")
        var groupA: org.w3c.dom.Element? = null
        var groupB: org.w3c.dom.Element? = null
        for (i in 0 until groups.length) {
            val g = groups.item(i) as org.w3c.dom.Element
            if (g.getAttribute("id") == "board-proof-board") groupA = g
            if (g.getAttribute("id") == "board-detail-board") groupB = g
        }
        assertTrue("first board group exists", groupA != null)
        assertTrue("second board group exists", groupB != null)
        assertTrue(groupA!!.getAttribute("transform").startsWith("translate(0 0)"))
        assertTrue(groupB!!.getAttribute("transform").startsWith("translate(438 0)"))
        assertEquals(1, groupA!!.getElementsByTagName("text").length)
        assertEquals(1, groupB!!.getElementsByTagName("text").length)
        assertEquals("Hello board B", groupB!!.getElementsByTagName("text").item(0).textContent)
        assertEquals(1, document.getElementsByTagName("svg").length)
    }

    // ---------- 10a: AI helpers ----------

    @Test
    fun aiFileIsPdfCompatibleAndNamedAi() {
        assertTrue(AiExporter.fileName(listOf(boardA)).endsWith(".ai"))
        assertTrue(AiExporter.isPdfCompatible("%PDF-1.4\n".toByteArray()))
        assertFalse(AiExporter.isPdfCompatible("8BPS".toByteArray()))
        val fakePdf = "%PDF-1.4\n<< /Type /Pages /Count 2 >>\n1 0 obj << /Type /Page >> endobj\n2 0 obj << /Type /Page >> endobj\n%%EOF"
        assertEquals(2, AiExporter.pageCount(fakePdf.toByteArray()))
        assertEquals(0, AiExporter.pageCount("<< /Type /Pages >>".toByteArray()))
    }

    // ---------- 10b: PSD writer round trip ----------

    @Test
    fun psdRoundTripKeepsLayersPositionsNamesAndPixels() {
        val red = IntArray(4) { 0xFFFF0000.toInt() }
        val blue = IntArray(4) { 0xFF0000FF.toInt() }
        val layers = listOf(
            PsdWriter.Layer("Red bottom", left = 0, top = 0, width = 2, height = 2, argb = red),
            PsdWriter.Layer("Blue top", left = 1, top = 1, width = 2, height = 2, argb = blue)
        )
        val bytes = PsdWriter.write(layers, width = 4, height = 4)
        assertEquals("8", String(bytes, 0, 1))
        assertEquals("8BPS", String(bytes, 0, 4, Charsets.US_ASCII))
        val file = File.createTempFile("ink-psd-writer", ".psd")
        try {
            file.writeBytes(bytes)
            val document = PsdParser.parse(file)
            assertEquals(4, document.width)
            assertEquals(4, document.height)
            assertEquals(3, document.colorMode)
            assertEquals(8, document.depth)
            assertEquals(listOf("Red bottom", "Blue top"), document.layers.map { it.name })
            val bottom = document.layers[0]
            assertEquals(0, bottom.left)
            assertEquals(0, bottom.top)
            assertEquals(2, bottom.width)
            assertEquals(2, bottom.height)
            assertEquals(0xFFFF0000.toInt(), bottom.argb[0])
            assertEquals(1f, bottom.opacity, 0.001f)
            assertTrue(bottom.visible)
            val top = document.layers[1]
            assertEquals(1, top.left)
            assertEquals(1, top.top)
            assertEquals(2, top.width)
            assertEquals(2, top.height)
            assertEquals(0xFF0000FF.toInt(), top.argb[3])
        } finally {
            file.delete()
        }
    }

    @Test
    fun psdSectionLengthsPointAtTheComposite() {
        val layers = listOf(
            PsdWriter.Layer("Red bottom", left = 0, top = 0, width = 3, height = 2, argb = IntArray(6) { 0xFFFF0000.toInt() }),
            PsdWriter.Layer("Blue top layer", left = 1, top = 1, width = 2, height = 2, argb = IntArray(4) { 0xFF0000FF.toInt() })
        )
        val bytes = PsdWriter.write(layers, width = 5, height = 4)
        fun u32(at: Int) = ((bytes[at].toInt() and 0xFF) shl 24) or ((bytes[at + 1].toInt() and 0xFF) shl 16) or
            ((bytes[at + 2].toInt() and 0xFF) shl 8) or (bytes[at + 3].toInt() and 0xFF)
        // Header 26, empty colour mode data 4, empty image resources 4.
        val layerMaskLength = u32(34)
        val layerInfoLength = u32(38)
        assertEquals(4 + layerInfoLength + 4, layerMaskLength)
        // After the layer and mask section: compression u16 = 0, then three raw planes of the canvas.
        val compositeAt = 34 + 4 + layerMaskLength
        assertEquals(0, (bytes[compositeAt].toInt() shl 8) or (bytes[compositeAt + 1].toInt() and 0xFF))
        assertEquals(compositeAt + 2 + 3 * 5 * 4, bytes.size)
    }

    @Test
    fun psdSingleLayerRoundTrip() {
        val green = IntArray(6) { 0xFF00FF00.toInt() }
        val file = File.createTempFile("ink-psd-single", ".psd")
        try {
            file.writeBytes(PsdWriter.write(listOf(PsdWriter.Layer("Only layer", 0, 0, 3, 2, green)), width = 3, height = 2))
            val document = PsdParser.parse(file)
            assertEquals(listOf("Only layer"), document.layers.map { it.name })
            assertEquals(3, document.width)
            assertEquals(2, document.height)
            assertEquals(0xFF00FF00.toInt(), document.layers.single().argb[5])
        } finally {
            file.delete()
        }
    }
}
