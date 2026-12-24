package com.example.inkstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.engine.AiExporter
import com.example.inkstudio.engine.FontFiles
import com.example.inkstudio.engine.IllustratorParser
import com.example.inkstudio.engine.PdfVectorExporter
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.engine.TextOutliner
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeClip
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.SceneNode
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VectorUpgradeTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun rect(id: String, x: Float, y: Float, w: Float, h: Float, fill: String = "#FF0000") =
        SceneNode(id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h, fill = FillValue(fill))

    private fun ellipse(id: String, x: Float, y: Float, w: Float, h: Float, fill: String = "#0000FF") =
        SceneNode(id = id, name = id, type = NodeType.ELLIPSE, x = x, y = y, width = w, height = h, fill = FillValue(fill))

    // ---------- Boolean ops ----------

    @Test
    fun unionOfTwoRectsKeepsOneClosedPathWithExpectedBounds() {
        val result = VectorMath.performBooleanOp(listOf(rect("a", 0f, 0f, 100f, 100f), rect("b", 50f, 50f, 100f, 100f)), BooleanOp.UNION)
        assertNotNull(result)
        result!!
        assertEquals(NodeType.PATH, result.type)
        assertEquals(0f, result.x, 1f)
        assertEquals(0f, result.y, 1f)
        assertEquals(150f, result.width, 1.5f)
        assertEquals(150f, result.height, 1.5f)
        assertTrue(result.closed)
        assertTrue(result.anchors!!.size >= 4)
        assertNull(result.extraContours)
        assertFalse(result.evenOddFill)
    }

    @Test
    fun unionOfTwoCirclesKeepsSmoothCurveAnchors() {
        val result = VectorMath.performBooleanOp(listOf(ellipse("a", 0f, 0f, 120f, 120f), ellipse("b", 60f, 0f, 120f, 120f)), BooleanOp.UNION)
        assertNotNull(result)
        val anchors = result!!.anchors!!
        assertTrue("curved outline should keep smooth anchors", anchors.any { it.mode == AnchorMode.SMOOTH })
        assertEquals(0f, result.x, 2f)
        assertEquals(180f, result.width, 2f)
    }

    @Test
    fun subtractInnerShapeKeepsTheHoleAsExtraContour() {
        val result = VectorMath.performBooleanOp(
            listOf(rect("frame", 0f, 0f, 200f, 200f), ellipse("hole", 60f, 60f, 80f, 80f)),
            BooleanOp.SUBTRACT
        )
        assertNotNull(result)
        result!!
        assertEquals(200f, result.width, 1.5f)
        assertNotNull("hole contour must survive", result.extraContours)
        assertEquals(1, result.extraContours!!.size)
        assertTrue(result.evenOddFill)
    }

    @Test
    fun subtractWorksForMoreThanTwoShapes() {
        val result = VectorMath.performBooleanOp(
            listOf(
                rect("plate", 0f, 0f, 240f, 100f),
                ellipse("h1", 20f, 20f, 40f, 40f),
                ellipse("h2", 160f, 20f, 40f, 40f)
            ),
            BooleanOp.SUBTRACT
        )
        assertNotNull(result)
        result!!
        assertEquals(240f, result.width, 1.5f)
        assertEquals("two holes expected", 2, result.extraContours?.size ?: 0)
        assertTrue(result.evenOddFill)
    }

    @Test
    fun intersectOfTwoDisjointShapesReturnsNull() {
        val result = VectorMath.performBooleanOp(listOf(rect("a", 0f, 0f, 40f, 40f), rect("b", 300f, 300f, 40f, 40f)), BooleanOp.INTERSECT)
        assertNull(result)
    }

    @Test
    fun booleanResultDoesNotKeepStaleExtraContoursFromFirstShape() {
        val source = rect("a", 0f, 0f, 100f, 100f).copy(
            extraContours = listOf(
                listOf(
                    PathAnchor("x", 50f, 50f, 50f, 50f, 50f, 50f, AnchorMode.CORNER),
                    PathAnchor("y", 80f, 50f, 80f, 50f, 80f, 50f, AnchorMode.CORNER),
                    PathAnchor("z", 80f, 80f, 80f, 80f, 80f, 80f, AnchorMode.CORNER),
                    PathAnchor("w", 50f, 80f, 50f, 80f, 50f, 80f, AnchorMode.CORNER)
                )
            )
        )
        // A minus B leaves the frame around B (hole 40..90). The old 50..80 hole must be gone.
        val result = VectorMath.performBooleanOp(listOf(source, rect("b", 40f, 40f, 50f, 50f)), BooleanOp.SUBTRACT)
        assertNotNull(result)
        result!!
        assertEquals(1, result.extraContours?.size ?: 0)
        val hole = result.extraContours!!.single()
        assertEquals(40f, hole.minOf { it.x }, 0.6f)
        assertEquals(90f, hole.maxOf { it.x }, 0.6f)
        assertEquals(40f, hole.minOf { it.y }, 0.6f)
        assertEquals(90f, hole.maxOf { it.y }, 0.6f)
        assertTrue(result.evenOddFill)
    }

    // ---------- Path basics and clip helpers ----------

    @Test
    fun deleteAnchorRemovesThePointAndOpensShortPaths() {
        val anchors = listOf(
            PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
            PathAnchor("b", 10f, 0f, 10f, 0f, 10f, 0f, AnchorMode.CORNER),
            PathAnchor("c", 10f, 10f, 10f, 10f, 10f, 10f, AnchorMode.CORNER),
            PathAnchor("d", 0f, 10f, 0f, 10f, 0f, 10f, AnchorMode.CORNER)
        )
        val (afterOne, closedAfterOne) = VectorMath.deleteAnchor(anchors, 1, closed = true)
        assertEquals(3, afterOne.size)
        assertTrue(closedAfterOne)
        assertEquals(listOf("a", "c", "d"), afterOne.map { it.id })
        val (afterTwo, closedAfterTwo) = VectorMath.deleteAnchor(afterOne, 0, closed = true)
        assertEquals(2, afterTwo.size)
        assertFalse("two anchors cannot stay closed", closedAfterTwo)
    }

    @Test
    fun clipContoursForMapsMaskIntoTheTargetLocalBox() {
        val mask = rect("m", 0f, 0f, 50f, 50f)
        val target = rect("t", 10f, 10f, 100f, 100f)
        val contours = VectorMath.clipContoursFor(mask, target)
        assertEquals(1, contours.size)
        val xs = contours.single().map { it.x }
        val ys = contours.single().map { it.y }
        assertEquals(-10f, xs.min(), 0.01f)
        assertEquals(40f, xs.max(), 0.01f)
        assertEquals(-10f, ys.min(), 0.01f)
        assertEquals(40f, ys.max(), 0.01f)
    }

    // ---------- Text outlines ----------

    @Test
    fun textOutlinerProducesVectorContoursForALetterWithAHole() {
        val font = FontFiles.trueTypeFont(context, "Plus Jakarta Sans")
        assertNotNull("bundled font should load", font)
        val node = SceneNode(
            id = "t",
            name = "t",
            type = NodeType.TEXT,
            x = 0f,
            y = 0f,
            width = 200f,
            height = 90f,
            text = "o",
            fontSize = 80f,
            fontFamily = "Plus Jakarta Sans"
        )
        val contours = TextOutliner.contours(node, font!!)
        assertNotNull(contours)
        assertTrue("letter o has an outer contour and a hole", contours!!.size >= 2)
        val all = contours.flatten()
        assertTrue(all.all { it.x.isFinite() && it.y.isFinite() && it.inX.isFinite() && it.outX.isFinite() })
        assertTrue(all.minOf { it.x } >= -5f)
        assertTrue(all.maxOf { it.y } <= 95f)
    }

    @Test
    fun textOutlinerWrapsAndOutlinesAWord() {
        val font = FontFiles.trueTypeFont(context, "Inter")!!
        val contours = TextOutliner.contours(
            text = "Ink",
            font = font,
            fontSize = 32f,
            letterSpacingEm = 0.02f,
            lineHeightMultiplier = 1.2f,
            align = "left",
            maxWidth = 200f
        )
        assertNotNull(contours)
        assertTrue("three letters need outlines", contours!!.size >= 3)
    }

    // ---------- SVG export ----------

    @Test
    fun svgExportWritesRadialGradientStrokeStyleDashAndClipMask() {
        val board = Artboard(id = "b", name = "Board", x = 0f, y = 0f, width = 200f, height = 200f, backgroundHex = "#FFFFFF")
        val clip = NodeClip(
            id = "c1",
            anchors = listOf(
                PathAnchor("c0", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
                PathAnchor("c1", 50f, 0f, 50f, 0f, 50f, 0f, AnchorMode.CORNER),
                PathAnchor("c2", 50f, 50f, 50f, 50f, 50f, 50f, AnchorMode.CORNER),
                PathAnchor("c3", 0f, 50f, 0f, 50f, 0f, 50f, AnchorMode.CORNER)
            )
        )
        val node = rect("r", 10f, 10f, 100f, 100f).copy(
            fill = FillValue(
                solidHex = "#FF0000",
                radial = RadialGradientFill(stops = listOf(GradientStop(0f, "#FF0000"), GradientStop(1f, "#0000FF")), cx = 0.5f, cy = 0.5f, radius = 0.5f)
            ),
            strokeHex = "#00FF00",
            strokeWidth = 3f,
            strokeCap = "round",
            strokeJoin = "bevel",
            strokeAlign = "inside",
            dashOn = 4f,
            dashOff = 2f,
            clip = clip
        )
        val svg = SvgExporter.build(board, listOf(node))
        assertTrue(svg.contains("<radialGradient"))
        assertTrue(svg.contains("stroke-linecap=\"round\""))
        assertTrue(svg.contains("stroke-linejoin=\"bevel\""))
        assertTrue(svg.contains("stroke-dasharray=\"4 2\""))
        assertTrue(svg.contains("<clipPath"))
        assertTrue(svg.contains("clip-path=\"url(#mask-0-r)\""))
    }

    // ---------- Vector PDF / AI export and import round trip ----------

    @Test
    fun pdfVectorExportWritesPathsShadingsTextOutlinesAndClip() {
        PDFBoxResourceLoader.init(context)
        val board = Artboard(id = "b", name = "Vector board", x = 0f, y = 0f, width = 240f, height = 180f, backgroundHex = "#FFFFFF")
        val linear = rect("lin", 10f, 10f, 70f, 50f, fill = "#FF0000").copy(
            fill = FillValue(
                solidHex = "#FF0000",
                gradient = LinearGradientFill(angle = 0f, stops = listOf(GradientStop(0f, "#FF0000"), GradientStop(1f, "#0000FF")))
            )
        )
        val radial = ellipse("rad", 100f, 10f, 70f, 50f, fill = "#00FF00").copy(
            fill = FillValue(
                solidHex = "#00FF00",
                radial = RadialGradientFill(stops = listOf(GradientStop(0f, "#00FF00"), GradientStop(1f, "#000000")), cx = 0.5f, cy = 0.5f, radius = 0.5f)
            )
        )
        val clipped = rect("clip", 10f, 80f, 80f, 60f, fill = "#AA00AA").copy(
            clip = NodeClip(
                id = "c",
                anchors = listOf(
                    PathAnchor("c0", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
                    PathAnchor("c1", 40f, 0f, 40f, 0f, 40f, 0f, AnchorMode.CORNER),
                    PathAnchor("c2", 40f, 60f, 40f, 60f, 40f, 60f, AnchorMode.CORNER),
                    PathAnchor("c3", 0f, 60f, 0f, 60f, 0f, 60f, AnchorMode.CORNER)
                )
            )
        )
        val dashed = rect("dash", 110f, 90f, 90f, 50f, fill = "#FFFF00").copy(
            strokeHex = "#111111",
            strokeWidth = 3f,
            strokeCap = "square",
            strokeJoin = "bevel",
            dashOn = 6f,
            dashOff = 3f
        )
        val text = SceneNode(
            id = "txt",
            name = "Title",
            type = NodeType.TEXT,
            x = 20f,
            y = 140f,
            width = 200f,
            height = 34f,
            fill = FillValue("#112233"),
            text = "Ink",
            fontSize = 28f,
            fontFamily = "Plus Jakarta Sans",
            textColorHex = "#112233"
        )
        val out = File.createTempFile("vector-export-", ".ai")
        out.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = out,
            artboards = listOf(board),
            nodes = listOf(linear, radial, clipped, dashed, text),
            options = PdfVectorExporter.Options(
                includeBackground = true,
                activeArtboardId = "b",
                startFirst = true,
                fontProvider = { family -> FontFiles.trueTypeFont(context, family) }
            )
        )
        assertTrue("export should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val bytes = out.readBytes()
        assertTrue(AiExporter.isPdfCompatible(bytes))
        assertEquals(1, AiExporter.pageCount(bytes))

        // Parse the exported vector file back with the Illustrator reader.
        val parsed = IllustratorParser.parse(out)
        val page = parsed.pages.single()
        assertEquals(240f, page.width, 1f)
        assertEquals(180f, page.height, 1f)
        assertTrue("linear gradient should round trip", page.nodes.any { it.fill.gradient != null })
        assertTrue("radial gradient should round trip", page.nodes.any { it.fill.radial != null })
        val radialNode = page.nodes.first { it.fill.radial != null }
        assertTrue("radial centre should be near the middle", radialNode.fill.radial!!.cx in 0.3f..0.7f)
        assertTrue("clipped layer should keep its clip mask", page.nodes.any { it.clip != null })
        // Exported text is drawn as vector path operators, so it comes back as paths.
        val textPaths = page.nodes.filter { it.fill.solidHex == "#112233" }
        assertTrue("text should export as vector outlines and re-import", textPaths.size >= 3)
        assertTrue(textPaths.all { it.type == NodeType.PATH && it.anchors!!.size >= 3 })
        val dashedNode = page.nodes.firstOrNull { it.fill.solidHex == "#FFFF00" }
        assertNotNull(dashedNode)
        assertTrue(page.nodes.size >= 6)
    }

    @Test
    fun importedPdfTextWithEmbeddedTrueTypeFontBecomesOutlines() {
        PDFBoxResourceLoader.init(context)
        val doc = com.tom_roush.pdfbox.pdmodel.PDDocument()
        val page = com.tom_roush.pdfbox.pdmodel.PDPage(com.tom_roush.pdfbox.pdmodel.common.PDRectangle(0f, 0f, 200f, 80f))
        doc.addPage(page)
        val font = context.resources.openRawResource(R.font.plus_jakarta_sans).use { stream ->
            com.tom_roush.pdfbox.pdmodel.font.PDType0Font.load(doc, stream, true)
        }
        com.tom_roush.pdfbox.pdmodel.PDPageContentStream(doc, page).use { cs ->
            cs.beginText()
            cs.setFont(font, 32f)
            cs.newLineAtOffset(20f, 30f)
            cs.showText("Hi")
            cs.endText()
        }
        val file = File.createTempFile("live-text-", ".pdf")
        file.deleteOnExit()
        doc.save(file)
        doc.close()

        val parsed = IllustratorParser.parse(file)
        val nodes = parsed.pages.single().nodes
        assertTrue("text glyphs should become outline layers, got ${nodes.size}", nodes.isNotEmpty())
        assertTrue(nodes.all { it.name.startsWith("Text Outline") && it.type == NodeType.PATH })
        assertTrue(nodes.all { it.anchors != null && it.anchors!!.size >= 2 && it.closed })
        assertTrue("no text-left-out warning", parsed.warnings.none { it.contains("could not be outlined") })
    }
}
