package com.example.inkstudio

import android.app.Application
import android.content.Context
import android.os.Looper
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
import com.example.inkstudio.viewmodel.StudioViewModel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import java.time.Duration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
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

    @Test
    fun textOutlinerKeepsTheClosingPointOfEachContour() {
        val font = FontFiles.trueTypeFont(context, "Roboto", 400)!!
        val node = SceneNode(
            id = "r",
            name = "r",
            type = NodeType.TEXT,
            x = 0f,
            y = 0f,
            width = 400f,
            height = 120f,
            text = "R",
            fontSize = 100f,
            fontFamily = "Roboto",
            fontWeight = 400
        )
        val contours = TextOutliner.contours(node, font)!!
        val all = contours.flatten()
        // Roboto R, left stem bottom-left corner: font units (169, 0), size 100, baseline 95.
        val corner = all.firstOrNull {
            kotlin.math.abs(it.x - 169f * 100f / 2048f) < 0.05f && kotlin.math.abs(it.y - 95f) < 0.05f
        }
        assertNotNull("the last on-curve point of a contour must stay an anchor", corner)
    }

    @Test
    fun textOutlinerUsesTheRequestedWeight() {
        val node = SceneNode(
            id = "t",
            name = "t",
            type = NodeType.TEXT,
            x = 0f,
            y = 0f,
            width = 200f,
            height = 90f,
            text = "Aa",
            fontSize = 64f,
            fontFamily = "Plus Jakarta Sans"
        )
        fun outlineSum(weight: Int): Long {
            val font = FontFiles.trueTypeFont(context, "Plus Jakarta Sans", weight)!!
            val contours = TextOutliner.contours(node.copy(fontWeight = weight), font)!!
            return contours.flatten().sumOf { ((it.x + it.y) * 100f).toLong() }
        }
        val light = outlineSum(200)
        val bold = outlineSum(800)
        assertTrue("800 must give heavier outlines than 200", light != bold)
    }

    @Test
    fun pdfFakeBoldsSingleWeightFamiliesLikeTheCanvas() {
        PDFBoxResourceLoader.init(context)
        val board = Artboard(id = "b", name = "Board", x = 0f, y = 0f, width = 240f, height = 120f, backgroundHex = "#FFFFFF")
        fun export(weight: Int): ByteArray {
            val node = SceneNode(
                id = "t", name = "T", type = NodeType.TEXT, x = 10f, y = 10f, width = 220f, height = 90f,
                fill = FillValue("#000000"), text = "Aa", fontSize = 48f, fontFamily = "Inter",
                fontWeight = weight, textColorHex = "#000000"
            )
            val out = File.createTempFile("inter-weight-", ".pdf")
            out.deleteOnExit()
            val result = PdfVectorExporter.renderPdf(
                outputFile = out, artboards = listOf(board), nodes = listOf(node),
                options = PdfVectorExporter.Options(fontProvider = { family, w -> FontFiles.trueTypeFont(context, family, w) })
            )
            assertTrue("export should succeed: ${result.exceptionOrNull()}", result.isSuccess)
            return out.readText(Charsets.ISO_8859_1)
                .replace(Regex("/(CreationDate|ModDate|ID|Producer)[^\\n]*"), "")
                .toByteArray()
        }
        val regular = export(400)
        val medium = export(500)
        val bold = export(700)
        assertTrue("weight 500 is not synthesized on the canvas", regular.contentEquals(medium))
        assertFalse("weight 700 is fake bold on the canvas", regular.contentEquals(bold))
    }

    @Test
    fun textOutlinerFakesBoldForSingleWeightFamilies() {
        fun outline(text: String, family: String, weight: Int): List<List<PathAnchor>> {
            val node = SceneNode(
                id = "t", name = "t", type = NodeType.TEXT, x = 0f, y = 0f, width = 400f, height = 120f,
                text = text, fontSize = 72f, fontFamily = family, fontWeight = weight
            )
            val font = FontFiles.trueTypeFont(context, family, weight)!!
            return TextOutliner.contours(node, font)!!
        }
        fun bounds(contours: List<List<PathAnchor>>): FloatArray {
            val pts = contours.flatten()
            return floatArrayOf(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y })
        }
        assertTrue(FontFiles.usesSynthBold("Inter", 700))
        assertFalse(FontFiles.usesSynthBold("Inter", 500))
        assertFalse(FontFiles.usesSynthBold("Plus Jakarta Sans", 700))

        val regular = outline("l", "Inter", 400)
        val medium = outline("l", "Inter", 500)
        val bold = outline("l", "Inter", 700)
        // Weight 500 is not synthesized and stays identical to 400.
        assertEquals(regular.flatten().map { it.x to it.y }, medium.flatten().map { it.x to it.y })
        // Weight 700 grows by the Skia fake bold stroke width on both sides.
        val stroke = FontFiles.fakeBoldStrokeWidth(72f)
        val rb = bounds(regular)
        val bb = bounds(bold)
        assertEquals("bold stem width must grow by the fake bold stroke", stroke, (bb[2] - bb[0]) - (rb[2] - rb[0]), 0.2f)
        assertEquals("bold height must grow by the fake bold stroke", stroke, (bb[3] - bb[1]) - (rb[3] - rb[1]), 0.2f)
        // The o keeps its counter: same contour count, outer grows and hole shrinks.
        fun area(contour: List<PathAnchor>): Float {
            var a = 0f
            for (i in contour.indices) {
                val p = contour[i]
                val q = contour[(i + 1) % contour.size]
                a += p.x * q.y - q.x * p.y
            }
            return a / 2f
        }
        val oRegular = outline("o", "Inter", 400)
        val oBold = outline("o", "Inter", 700)
        assertEquals(oRegular.size, oBold.size)
        val regularOuter = oRegular.maxByOrNull { abs(area(it)) }!!
        val boldOuter = oBold.maxByOrNull { abs(area(it)) }!!
        val regularHole = oRegular.minByOrNull { abs(area(it)) }!!
        val boldHole = oBold.minByOrNull { abs(area(it)) }!!
        assertTrue("outer edge must grow", abs(area(boldOuter)) > abs(area(regularOuter)))
        assertTrue("counter must shrink", abs(area(boldHole)) < abs(area(regularHole)) - 1f)
        assertTrue("counter must keep the opposite winding", area(boldOuter) * area(boldHole) < 0f)
        // Inter e is one self-intersecting contour; fake bold must split it into an outer and a counter.
        assertEquals(1, outline("e", "Inter", 400).size)
        val eBold = outline("e", "Inter", 700)
        assertEquals("e keeps its counter after fake bold", 2, eBold.size)
        assertTrue("e counter must keep the opposite winding", area(eBold[0]) * area(eBold[1]) < 0f)
        // Inter t has two overlapping contours; fake bold must merge them into one solid shape.
        assertEquals(2, outline("t", "Inter", 400).size)
        assertEquals("overlapping contours merge into one shape", 1, outline("t", "Inter", 700).size)
        // A family with real weights uses its heavier face, not a fake bold growth.
        val jakartaRegular = outline("l", "Plus Jakarta Sans", 400)
        val jakartaBold = outline("l", "Plus Jakarta Sans", 700)
        assertTrue(bounds(jakartaBold)[2] - bounds(jakartaBold)[0] > bounds(jakartaRegular)[2] - bounds(jakartaRegular)[0])
        val jakartaFont = FontFiles.trueTypeFont(context, "Plus Jakarta Sans", 700)!!
        val jakartaNode = SceneNode(
            id = "t", name = "t", type = NodeType.TEXT, x = 0f, y = 0f, width = 400f, height = 120f,
            text = "l", fontSize = 72f, fontFamily = "Plus Jakarta Sans", fontWeight = 700
        )
        val jakartaBase = TextOutliner.contours(text = "l", font = jakartaFont, fontSize = 72f, maxWidth = 400f)!!
        assertEquals(
            "real-weight family must not get fake bold expansion",
            jakartaBase.flatten().map { it.x to it.y },
            TextOutliner.contours(jakartaNode, jakartaFont)!!.flatten().map { it.x to it.y }
        )
    }

    @Test
    fun fakeBoldParagraphOutlinesWithinTimeBudget() {
        val font = FontFiles.trueTypeFont(context, "Inter", 700)!!
        val paragraph = "Inter is a well-crafted typeface designed for screens. It has open shapes and clear details that keep long paragraphs easy to read at small sizes. The quick brown fox jumps over the lazy dog while the designer checks weight, spacing, rhythm, and contrast across every line. Good text stays solid, crisp, and readable from the first word to the last word."
        val node = SceneNode(
            id = "p", name = "Paragraph", type = NodeType.TEXT, x = 0f, y = 0f, width = 360f, height = 480f,
            text = paragraph, fontSize = 20f, fontFamily = "Inter", fontWeight = 700
        )
        // Warm up the JIT and font cache before timing.
        assertNotNull(TextOutliner.contours(node.copy(text = "Warm up"), font))
        val start = System.nanoTime()
        val contours = TextOutliner.contours(node, font)!!
        val elapsedMs = (System.nanoTime() - start) / 1_000_000L
        println("fakeBoldParagraphOutlineMs=$elapsedMs contours=${contours.size}")
        assertTrue("paragraph must make many contours, got ${contours.size}", contours.size > 100)
        assertTrue("fake bold paragraph took $elapsedMs ms (budget 2000 ms)", elapsedMs < 2000L)
    }

    @Test
    fun outlineSelectedTextBakesInter700FakeBoldIntoTheLayer() {
        val app = context.applicationContext as Application
        StarterFixture.pin(app)
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) break
            Thread.sleep(30)
        }
        val ab = vm.uiState.value.artboard
        assertTrue("ViewModel did not load in time", ab.id.isNotBlank())
        val node = SceneNode(
            id = "inter700", name = "Inter 700", type = NodeType.TEXT, x = ab.x + 24f, y = ab.y + 24f,
            width = 420f, height = 120f, text = "Inter 700", fontSize = 72f,
            fontFamily = "Inter", fontWeight = 700, fill = FillValue("#000000"), textColorHex = "#000000"
        )
        vm.addNode(node)
        vm.selectNodes(listOf("inter700"))
        assertEquals(listOf("inter700"), vm.uiState.value.selectedIds)
        vm.outlineSelectedText()
        val state = vm.uiState.value
        val outlinedId = state.selectedIds.singleOrNull()
        assertNotNull("outline must select the new path layer", outlinedId)
        val outlined = state.nodes.firstOrNull { it.id == outlinedId }
        assertNotNull(outlined)
        outlined!!
        assertEquals("Inter 700 Outlines", outlined.name)
        assertEquals(NodeType.PATH, outlined.type)
        assertTrue(outlined.closed)
        assertFalse(outlined.evenOddFill)
        assertNull(outlined.text)
        assertEquals("transparent", outlined.strokeHex)
        assertEquals(0f, outlined.strokeWidth, 0.001f)
        assertNull("the old text layer must be replaced", state.nodes.firstOrNull { it.id == "inter700" })
        // The saved layer matches the Inter 700 fake bold contours, not the thin Regular shape.
        val font = FontFiles.trueTypeFont(app, "Inter", 700)!!
        val expected = TextOutliner.contours(node, font)!!
        val all = expected.flatten()
        val minX = all.minOf { min(it.x, min(it.inX, it.outX)) }
        val minY = all.minOf { min(it.y, min(it.inY, it.outY)) }
        val maxX = all.maxOf { max(it.x, max(it.inX, it.outX)) }
        val maxY = all.maxOf { max(it.y, max(it.inY, it.outY)) }
        assertEquals("Inter 700 outlines into 11 shapes", 10, outlined.extraContours?.size ?: 0)
        assertEquals(expected.size - 1, outlined.extraContours?.size ?: 0)
        assertEquals(node.x + minX, outlined.x, 0.01f)
        assertEquals(node.y + minY, outlined.y, 0.01f)
        assertEquals(maxX - minX, outlined.width, 0.01f)
        assertEquals(maxY - minY, outlined.height, 0.01f)
    }

    @Test
    fun svgKeepsTheRealFontWeight() {
        val board = Artboard(id = "b", name = "Board", x = 0f, y = 0f, width = 200f, height = 100f, backgroundHex = "#FFFFFF")
        val node = SceneNode(
            id = "t",
            name = "Title",
            type = NodeType.TEXT,
            x = 0f,
            y = 0f,
            width = 200f,
            height = 40f,
            text = "Type",
            fontSize = 24f,
            fontFamily = "Plus Jakarta Sans",
            fontWeight = 760
        )
        val svg = SvgExporter.build(board, listOf(node), SvgExporter.Options(includeBackground = false))
        assertTrue(svg.contains("font-weight=\"760\""))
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
                fontProvider = { family, weight -> FontFiles.trueTypeFont(context, family, weight) }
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
        assertTrue("imported glyph outlines must use nonzero winding", nodes.none { it.evenOddFill })
    }

    @Test
    fun pdfExportsOutlinedTextPathsWithNonzeroFill() {
        PDFBoxResourceLoader.init(context)
        val font = FontFiles.trueTypeFont(context, "Roboto", 400)!!
        val text = SceneNode(
            id = "r", name = "r", type = NodeType.TEXT, x = 0f, y = 0f, width = 400f, height = 120f,
            text = "Ro", fontSize = 64f, fontFamily = "Roboto", fontWeight = 400
        )
        val contours = TextOutliner.contours(text, font)!!
        val all = contours.flatten()
        val minX = all.minOf { min(it.x, min(it.inX, it.outX)) }
        val minY = all.minOf { min(it.y, min(it.inY, it.outY)) }
        val maxX = all.maxOf { max(it.x, max(it.inX, it.outX)) }
        val maxY = all.maxOf { max(it.y, max(it.inY, it.outY)) }
        val shifted = contours.map { c ->
            c.map { PathAnchor(it.id, it.x - minX, it.y - minY, it.inX - minX, it.inY - minY, it.outX - minX, it.outY - minY, it.mode) }
        }
        // Same shape the Outline text action saves: extraContours with evenOddFill = false.
        val path = SceneNode(
            id = "p", name = "Ro Outlines", type = NodeType.PATH, x = 20f, y = 20f,
            width = maxX - minX, height = maxY - minY, fill = FillValue("#000000"), strokeHex = "transparent",
            strokeWidth = 0f, anchors = shifted.first(), anchorsModified = true,
            extraContours = shifted.drop(1), evenOddFill = false, closed = true
        )
        val board = Artboard(id = "b", name = "Board", x = 0f, y = 0f, width = 200f, height = 160f, backgroundHex = "#FFFFFF")
        val out = File.createTempFile("outlined-path-", ".pdf")
        out.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = out, artboards = listOf(board), nodes = listOf(path),
            options = PdfVectorExporter.Options(
                includeBackground = false,
                fontProvider = { family, w -> FontFiles.trueTypeFont(context, family, w) }
            )
        )
        assertTrue("export should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(out)
        val content = doc.getPage(0).contents.bufferedReader().use { it.readText() }
        doc.close()
        val fills = content.split(Regex("\\s+")).filter { it in setOf("f", "f*", "B", "B*", "b", "b*") }
        assertTrue("outlined text path must fill with the nonzero rule, ops=$fills", fills.contains("f"))
        assertFalse("outlined text path must not use even-odd fill, ops=$fills", fills.any { it.endsWith("*") })
    }

    @Test
    fun svgAndAiExportOutlinedTextAsSolidNonzeroPaths() {
        PDFBoxResourceLoader.init(context)
        val font = FontFiles.trueTypeFont(context, "Inter", 700)!!
        val text = SceneNode(
            id = "t", name = "Inter 700", type = NodeType.TEXT, x = 24f, y = 24f, width = 420f, height = 90f,
            text = "Inter 700", fontSize = 72f, fontFamily = "Inter", fontWeight = 700,
            fill = FillValue("#000000"), textColorHex = "#000000"
        )
        val contours = TextOutliner.contours(text, font)!!
        val all = contours.flatten()
        val minX = all.minOf { min(it.x, min(it.inX, it.outX)) }
        val minY = all.minOf { min(it.y, min(it.inY, it.outY)) }
        val maxX = all.maxOf { max(it.x, max(it.inX, it.outX)) }
        val maxY = all.maxOf { max(it.y, max(it.inY, it.outY)) }
        val shifted = contours.map { c ->
            c.map { PathAnchor(it.id, it.x - minX, it.y - minY, it.inX - minX, it.inY - minY, it.outX - minX, it.outY - minY, it.mode) }
        }
        // Same shape the Outline text action saves.
        val path = SceneNode(
            id = "p", name = "Inter 700 Outlines", type = NodeType.PATH,
            x = text.x + minX, y = text.y + minY, width = max(4f, maxX - minX), height = max(4f, maxY - minY),
            fill = FillValue("#000000"), strokeHex = "transparent", strokeWidth = 0f,
            anchors = shifted.first(), anchorsModified = true,
            extraContours = shifted.drop(1).ifEmpty { null }, evenOddFill = false, closed = true
        )
        val board = Artboard(id = "b", name = "Board", x = 0f, y = 0f, width = 460f, height = 140f, backgroundHex = "#FFFFFF")
        val outDir = System.getenv("OUTLINE_EXPORT_DIR")?.let { File(it).apply { mkdirs() } }

        val svg = SvgExporter.build(board, listOf(path), SvgExporter.Options(includeBackground = true))
        outDir?.let { File(it, "outlined-inter700.svg").writeText(svg) }
        val pathTag = Regex("<path[^>]*>").findAll(svg).map { it.value }.firstOrNull { it.contains("fill=\"#000000\"") }
        assertNotNull("SVG must write the outlined text as a path", pathTag)
        assertFalse("SVG outlined text must not use even-odd fill: $pathTag", pathTag!!.contains("evenodd"))
        val d = Regex("d=\"([^\"]*)\"").find(pathTag)!!.groupValues[1]
        val subpaths = Regex("M ").findAll(d).count()
        assertEquals("every glyph contour must stay a subpath", contours.size, subpaths)

        val ai = File.createTempFile("outlined-inter700-", ".ai")
        ai.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = ai, artboards = listOf(board), nodes = listOf(path),
            options = PdfVectorExporter.Options(
                includeBackground = true,
                fontProvider = { family, w -> FontFiles.trueTypeFont(context, family, w) }
            )
        )
        assertTrue("AI export should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        val aiBytes = ai.readBytes()
        assertTrue(AiExporter.isPdfCompatible(aiBytes))
        outDir?.let { File(it, "outlined-inter700.ai").writeBytes(aiBytes) }
        val doc = com.tom_roush.pdfbox.pdmodel.PDDocument.load(ai)
        val content = doc.getPage(0).contents.bufferedReader().use { it.readText() }
        doc.close()
        val fills = content.split(Regex("\\s+")).filter { it in setOf("f", "f*", "B", "B*", "b", "b*") }
        assertTrue("AI outlined text must fill with the nonzero rule, ops=$fills", fills.contains("f"))
        assertFalse("AI outlined text must not use even-odd fill, ops=$fills", fills.any { it.endsWith("*") })
    }
}
