package com.example.inkstudio

import com.example.inkstudio.engine.ExportArchive
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.geometry.Offset

class ExportRoundTripTest {

    private val board = Artboard(id = "ab", name = "Proof board", x = 0f, y = 0f, width = 390f, height = 700f)

    @Test
    fun svgPositionMatchesVectorMath() {
        val node = SceneNode(
            id = "rect1",
            name = "Card",
            type = NodeType.RECT,
            x = 44f,
            y = 148f,
            width = 200f,
            height = 100f,
            rotation = 30f,
            scaleX = 1.2f,
            scaleY = 0.8f,
            fill = FillValue("#EB631B"),
            cornerRadius = 12f
        )
        val document = parse(SvgExporter.build(board, listOf(node), SvgExporter.Options(includeBackground = false)))
        val group = findById(document, "rect1")
        val matrix = parseTransform(group.getAttribute("transform"))
        val expectedTopLeft = VectorMath.localToWorld(node, Offset(0f, 0f))
        val actualTopLeft = matrix.apply(0f, 0f)
        assertEquals(expectedTopLeft.x.toDouble(), actualTopLeft.first, 0.02)
        assertEquals(expectedTopLeft.y.toDouble(), actualTopLeft.second, 0.02)

        val expectedBottomRight = VectorMath.localToWorld(node, Offset(node.width, node.height))
        val actualBottomRight = matrix.apply(node.width, node.height)
        assertEquals(expectedBottomRight.x.toDouble(), actualBottomRight.first, 0.02)
        assertEquals(expectedBottomRight.y.toDouble(), actualBottomRight.second, 0.02)

        val rect = document.getElementsByTagName("rect").item(0)
        assertEquals("#EB631B", rect.attributes.getNamedItem("fill").nodeValue)
        assertEquals("12", rect.attributes.getNamedItem("rx").nodeValue)
    }

    @Test
    fun textKeepsFamilySizeAndColour() {
        val node = SceneNode(
            id = "title",
            name = "Title",
            type = NodeType.TEXT,
            x = 10f,
            y = 20f,
            width = 200f,
            height = 30f,
            fill = FillValue("#112233"),
            text = "Hello & goodbye",
            fontFamily = "Serif",
            fontSize = 22f,
            fontWeight = 700
        )
        val document = parse(SvgExporter.build(board, listOf(node), SvgExporter.Options(includeBackground = false)))
        val text = document.getElementsByTagName("text").item(0)
        assertEquals("preserve", text.attributes.getNamedItem("xml:space").nodeValue)
        assertEquals("Serif, serif", text.attributes.getNamedItem("font-family").nodeValue)
        assertEquals("22", text.attributes.getNamedItem("font-size").nodeValue)
        assertEquals("700", text.attributes.getNamedItem("font-weight").nodeValue)
        assertEquals("#112233", text.attributes.getNamedItem("fill").nodeValue)
        assertEquals("Hello & goodbye", text.textContent)
    }

    @Test
    fun imageBytesBecomeADataUri() {
        val node = SceneNode(
            id = "photo",
            name = "Photo",
            type = NodeType.IMAGE,
            x = 0f,
            y = 0f,
            width = 100f,
            height = 80f,
            imageUri = "file:///photo.png"
        )
        val svg = SvgExporter.build(
            board,
            listOf(node),
            SvgExporter.Options(
                includeBackground = false,
                images = mapOf("photo" to SvgExporter.SvgImage("image/png", "QUJD"))
            )
        )
        assertTrue(svg.contains("href=\"data:image/png;base64,QUJD\""))
    }

    @Test
    fun flip7CoverSvgIncludesTheDeviceFrame() {
        val cover = board.copy(
            id = "ab-cover",
            name = "Samsung Galaxy Z Flip7 Cover",
            width = 361f,
            height = 399f,
            device = "galaxy-z-flip7-cover"
        )
        val document = parse(SvgExporter.build(cover, emptyList()))
        val root = document.documentElement
        assertEquals("-12 -5 382.5 410", root.getAttribute("viewBox"))
        assertEquals("382.5", root.getAttribute("width"))
        assertEquals("410", root.getAttribute("height"))
        assertEquals(1, document.getElementsByTagName("clipPath").length)
        // Flash + two lenses with outer ring, inner ring and glint, plus the home indicator.
        assertTrue(document.getElementsByTagName("circle").length >= 7)
        val paths = document.getElementsByTagName("path")
        val island = (0 until paths.length)
            .map { paths.item(it) as org.w3c.dom.Element }
            .first { it.getAttribute("fill") == "#050506" }
        assertTrue("island uses the 28 dp and 41.14 dp corners", island.getAttribute("d").contains("28") && island.getAttribute("d").contains("41.14"))
    }

    @Test
    fun landscapeTabletSvgUsesTheRotatedCameraAndFinish() {
        val tablet = board.copy(
            id = "ab-ipad-landscape",
            name = "iPad Pro 11-inch (M4) Landscape",
            width = 1210f,
            height = 834f,
            device = "ipad-pro-11-m4-landscape",
            deviceFinish = "gold"
        )
        val svg = SvgExporter.build(tablet, emptyList())
        val document = parse(svg)
        val root = document.documentElement
        // Margins: left 18, right 18 + 4.5 side button, top 18, bottom 18.
        assertEquals("-18 -18 1250.5 870", root.getAttribute("viewBox"))
        assertEquals("1250.5", root.getAttribute("width"))
        assertEquals("870", root.getAttribute("height"))
        assertTrue("gold frame body", svg.contains("#C7A56A"))
        assertTrue("gold rim", svg.contains("#EAD3A2"))
        val circles = document.getElementsByTagName("circle")
        val cam = (0 until circles.length)
            .map { circles.item(it) as org.w3c.dom.Element }
            .first { it.getAttribute("r") == "2.6" }
        assertEquals("1219", cam.getAttribute("cx"))
        assertEquals("417", cam.getAttribute("cy"))
    }

    @Test
    fun zipHasOneFilePerEntry() {
        val bytes = ExportArchive.zip(
            listOf(
                ExportArchive.Entry("board-1.png", byteArrayOf(1, 2, 3)),
                ExportArchive.Entry("board-1-board.svg", "<svg/>".toByteArray())
            )
        )
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                names.add(entry.name)
                entry = zip.nextEntry
            }
        }
        assertEquals(listOf("board-1.png", "board-1-board.svg"), names)
    }

    private fun parse(svg: String) =
        DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(svg.byteInputStream(Charsets.UTF_8))

    private fun findById(document: org.w3c.dom.Document, id: String): org.w3c.dom.Element {
        val groups = document.getElementsByTagName("g")
        for (i in 0 until groups.length) {
            val group = groups.item(i) as org.w3c.dom.Element
            if (group.getAttribute("id") == id) return group
        }
        error("No node group $id in the SVG")
    }

    private data class Matrix(
        val a: Double = 1.0,
        val b: Double = 0.0,
        val c: Double = 0.0,
        val d: Double = 1.0,
        val e: Double = 0.0,
        val f: Double = 0.0
    ) {
        fun times(other: Matrix) = Matrix(
            a = a * other.a + c * other.b,
            b = b * other.a + d * other.b,
            c = a * other.c + c * other.d,
            d = b * other.c + d * other.d,
            e = a * other.e + c * other.f + e,
            f = b * other.e + d * other.f + f
        )

        fun apply(x: Float, y: Float): Pair<Double, Double> =
            (a * x + c * y + e) to (b * x + d * y + f)
    }

    private fun parseTransform(value: String): Matrix {
        var result = Matrix()
        val regex = Regex("(translate|rotate|scale)\\(([^)]*)\\)")
        regex.findAll(value).forEach { match ->
            val args = match.groupValues[2].trim().split(Regex("[,\\s]+")).filter { it.isNotBlank() }.map { it.toDouble() }
            val next = when (match.groupValues[1]) {
                "translate" -> Matrix(e = args.getOrElse(0) { 0.0 }, f = args.getOrElse(1) { 0.0 })
                "rotate" -> {
                    val rad = Math.toRadians(args.getOrElse(0) { 0.0 })
                    Matrix(a = cos(rad), b = sin(rad), c = -sin(rad), d = cos(rad))
                }
                "scale" -> Matrix(
                    a = args.getOrElse(0) { 1.0 },
                    d = args.getOrElse(1) { args.getOrElse(0) { 1.0 } }
                )
                else -> Matrix()
            }
            result = result.times(next)
        }
        return result
    }
}
