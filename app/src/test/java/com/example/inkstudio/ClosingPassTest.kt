package com.example.inkstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.FxExport
import com.example.inkstudio.engine.LayerFx as FxEngine
import com.example.inkstudio.engine.PdfVectorExporter
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.LayerFx
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.abs

/** Closing pass: fx (grain, texture) on non-image nodes in SVG and PDF; rotate wheel placement. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClosingPassTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val board = Artboard(id = "b1", name = "Board", width = 400f, height = 400f, backgroundHex = "#FFFFFF")

    private fun rect(
        id: String,
        x: Float = 20f,
        y: Float = 20f,
        w: Float = 100f,
        h: Float = 80f,
        fx: LayerFx? = null,
        type: NodeType = NodeType.RECT
    ) = SceneNode(
        id = id, name = id, type = type, x = x, y = y, width = w, height = h,
        fill = FillValue("#E5484D"), fx = fx
    )

    private fun containsBytes(haystack: ByteArray, needle: String): Boolean {
        val n = needle.toByteArray(Charsets.ISO_8859_1)
        outer@ for (i in 0..haystack.size - n.size) {
            for (j in n.indices) if (haystack[i + j] != n[j]) continue@outer
            return true
        }
        return false
    }

    // ---------- fx in SVG ----------

    @Test
    fun grainAndTextureOnRectCarryIntoSvgAsBlendedPatterns() {
        val node = rect("r1", fx = LayerFx(blur = 0f, grain = 40f, grainSize = 2f, texture = "paper", textureBlend = BlendModeType.MULTIPLY, textureAmount = 60f))
        val svg = SvgExporter.build(board, listOf(node))
        assertTrue("grain pattern missing", svg.contains("<pattern id=\"fxp-0-r1-0\""))
        assertTrue("texture pattern missing", svg.contains("<pattern id=\"fxp-0-r1-1\""))
        assertTrue("grain blend missing", svg.contains("mix-blend-mode:overlay"))
        assertTrue("texture blend missing", svg.contains("mix-blend-mode:multiply"))
        assertTrue("grain amount missing", svg.contains("opacity=\"0.4\""))
        assertTrue("texture amount missing", svg.contains("opacity=\"0.6\""))
        assertTrue("tile image missing", svg.contains("data:image/png;base64,"))
        assertTrue("fx clip missing", svg.contains("clip-path=\"url(#fxclip-0-r1)\""))
        // The node itself stays vector.
        assertTrue("rect vector body lost", svg.contains("<rect x=\"0\" y=\"0\" width=\"100\" height=\"80\" rx=\"0\" fill=\"#E5484D\""))
    }

    @Test
    fun svgWithoutFxHasNoPatternAndBlurOnlyAddsNoOverlay() {
        assertFalse(SvgExporter.build(board, listOf(rect("plain"))).contains("<pattern"))
        val blurred = SvgExporter.build(board, listOf(rect("soft", fx = LayerFx(blur = 8f))))
        assertFalse("blur-only node got an fx pattern", blurred.contains("<pattern"))
        assertTrue("blur filter missing", blurred.contains("feGaussianBlur"))
    }

    @Test
    fun imageNodeDoesNotGetSvgFxPatterns() {
        val img = rect("img", fx = LayerFx(grain = 50f, texture = "canvas", textureAmount = 50f), type = NodeType.IMAGE)
        val svg = SvgExporter.build(board, listOf(img))
        assertFalse("image node must carry fx in its picture only", svg.contains("<pattern"))
    }

    @Test
    fun fxPatternPngIsAValidOpaquePng() {
        val tile = FxEngine.noisePixels(2)
        val png = FxExport.patternPng(tile, 96, 64)
        assertEquals(0x89.toByte(), png[0])
        assertEquals('P'.code.toByte(), png[1])
        assertEquals("IHDR", String(png, 12, 4, Charsets.US_ASCII))
        // Width 96, height 64, 8-bit truecolour (type 2).
        val w = ((png[16].toInt() and 0xFF) shl 24) or ((png[17].toInt() and 0xFF) shl 16) or ((png[18].toInt() and 0xFF) shl 8) or (png[19].toInt() and 0xFF)
        val h = ((png[20].toInt() and 0xFF) shl 24) or ((png[21].toInt() and 0xFF) shl 16) or ((png[22].toInt() and 0xFF) shl 8) or (png[23].toInt() and 0xFF)
        assertEquals(96, w)
        assertEquals(64, h)
        assertEquals(2, png[25].toInt() and 0xFF)
        val uri = FxExport.tileDataUri(tile)
        assertTrue(uri.startsWith("data:image/png;base64,"))
    }

    // ---------- fx in vector PDF ----------

    @Test
    fun grainAndTextureCarryIntoVectorPdfAsBlendedImages() {
        val node = rect("r1", fx = LayerFx(grain = 40f, grainSize = 2f, texture = "canvas", textureBlend = BlendModeType.SCREEN, textureAmount = 60f))
        val out = File.createTempFile("fx-pdf-", ".pdf")
        out.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = out,
            artboards = listOf(board),
            nodes = listOf(node),
            options = PdfVectorExporter.Options(includeBackground = true, activeArtboardId = board.id)
        )
        assertTrue("export failed: ${result.exceptionOrNull()}", result.isSuccess)
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(out).use { doc ->
            val res = doc.getPage(0).resources
            val names = res.xObjectNames.toList()
            val imageCount = names.count { res.isImageXObject(it) }
            assertEquals("grain + texture images", 2, imageCount)
            assertEquals("grain + texture images in $names", 2, names.size)
            val blends = res.extGStateNames.toList().mapNotNull { res.getExtGState(it)?.blendMode }
            assertTrue("overlay blend missing in $blends", blends.any { it == com.tom_roush.pdfbox.pdmodel.graphics.blend.BlendMode.OVERLAY })
            assertTrue("screen blend missing in $blends", blends.any { it == com.tom_roush.pdfbox.pdmodel.graphics.blend.BlendMode.SCREEN })
        }
    }

    @Test
    fun vectorPdfWithoutFxHasNoFxImages() {
        val out = File.createTempFile("no-fx-pdf-", ".pdf")
        out.deleteOnExit()
        val result = PdfVectorExporter.renderPdf(
            outputFile = out,
            artboards = listOf(board),
            nodes = listOf(rect("plain")),
            options = PdfVectorExporter.Options(includeBackground = true, activeArtboardId = board.id)
        )
        assertTrue(result.isSuccess)
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(out).use { doc ->
            val res = doc.getPage(0).resources
            val images = res.xObjectNames.toList().count { res.isImageXObject(it) }
            assertEquals("plain node got fx images", 0, images)
        }
    }

    // ---------- rotate wheel placement ----------

    private fun shapeAt(x: Float, y: Float, w: Float = 100f, h: Float = 80f, rotation: Float = 0f) =
        rect("n", x = x, y = y, w = w, h = h).copy(rotation = rotation)

    @Test
    fun shapeInTheLowerBandMovesTheWheelAboveIt() {
        val canvasH = 732f
        val bottomSlotTop = canvasH - 188f - 56f - 28f
        val box = com.example.inkstudio.ui.canvas.rotateHudShapeBoxDp(
            node = shapeAt(540f, 517f), board = board,
            panX = 0f, panY = 41f, zoom = 0.325f, canvasW = 375f, canvasH = canvasH
        )
        assertNotNull(box)
        box!!
        assertTrue("test shape should sit in the bottom band: $box", box.bottom > bottomSlotTop && box.top < bottomSlotTop + 56f)
        val top = com.example.inkstudio.ui.canvas.rotateHudTopDp(box, canvasH, bottomSlotTop, 104f, 56f)
        assertTrue("wheel should sit clear of the shape", abs(top + 56f + 8f - box.top) < 0.01f)
        assertTrue("wheel moved above the shape", top < bottomSlotTop)
    }

    @Test
    fun shapeInTheMiddleKeepsTheWheelInItsBottomSlot() {
        val canvasH = 732f
        val bottomSlotTop = canvasH - 188f - 56f - 28f
        val box = com.example.inkstudio.ui.canvas.rotateHudShapeBoxDp(
            node = shapeAt(540f, 100f), board = board,
            panX = 0f, panY = 41f, zoom = 0.325f, canvasW = 375f, canvasH = canvasH
        )
        val top = com.example.inkstudio.ui.canvas.rotateHudTopDp(box, canvasH, bottomSlotTop, 104f, 56f)
        assertEquals(bottomSlotTop, top, 0.01f)
    }

    @Test
    fun shapeCoveringTheWholeCanvasKeepsTheBottomSlot() {
        val canvasH = 732f
        val bottomSlotTop = canvasH - 188f - 56f - 28f
        val shape = com.example.inkstudio.ui.canvas.CoachRect(0f, 20f, 375f, 720f)
        val top = com.example.inkstudio.ui.canvas.rotateHudTopDp(shape, canvasH, bottomSlotTop, 104f, 56f)
        assertEquals(bottomSlotTop, top, 0.01f)
    }

    // ---------- sheet reveal (board stays in view above the sheet) ----------

    private val canvasW = 393f
    private val canvasH = 763f
    private val zero = CanvasViewport(panX = 0f, panY = 0f, zoom = 1f)

    private fun boxOf(node: SceneNode, vp: CanvasViewport) =
        com.example.inkstudio.ui.canvas.rotateHudShapeBoxDp(node, board, vp.panX, vp.panY, vp.zoom, canvasW, canvasH)!!

    @Test
    fun nodeAlreadyAboveTheSheetKeepsTheViewport() {
        // Centre at world (200, 130) -> screen y about 312 at zoom 1: inside the band above the sheet.
        val node = rect("r1", x = 160f, y = 100f, w = 80f, h = 60f)
        val vp = com.example.inkstudio.ui.canvas.viewportRevealingNode(
            node, board, zero, canvasW, canvasH, visibleBottom = 400f
        )
        assertEquals(null, vp)
    }

    @Test
    fun nodeUnderTheSheetIsPannedIntoTheBandAboveIt() {
        // Centre at world (420, 420) -> screen y about 601 at zoom 1; sheet top at 400.
        val node = rect("r1", x = 380f, y = 380f, w = 80f, h = 80f)
        val vp = com.example.inkstudio.ui.canvas.viewportRevealingNode(
            node, board, zero, canvasW, canvasH, visibleBottom = 400f
        )
        assertNotNull(vp)
        val box = boxOf(node, vp!!)
        assertTrue("dots must stay above the sheet: $box", box.bottom <= 390.01f)
        assertTrue("dots must stay below the page chips: $box", box.top >= 95.99f)
        assertTrue("shape must stay inside the canvas: $box", box.left >= 11.99f && box.right <= canvasW - 11.99f)
        assertEquals("zoom is kept when only a pan is needed", 1f, vp.zoom, 0.0001f)
        assertEquals(
            null,
            com.example.inkstudio.ui.canvas.viewportRevealingNode(node, board, vp, canvasW, canvasH, visibleBottom = 400f)
        )
    }

    @Test
    fun nodeTallerThanTheBandZoomsOutToFitWithItsDots() {
        val node = rect("r1", x = 0f, y = 0f, w = 180f, h = 400f)
        val vp = com.example.inkstudio.ui.canvas.viewportRevealingNode(
            node, board, zero, canvasW, canvasH, visibleBottom = 400f
        )
        assertNotNull(vp)
        assertTrue("zoom must drop to fit the band", vp!!.zoom < 1f)
        val box = boxOf(node, vp)
        assertTrue("padded box must fit the band: $box", box.top >= 95.99f && box.bottom <= 390.01f)
    }

    @Test
    fun sheetAtFullHeightLeavesTooLittleBoardAndKeepsTheViewport() {
        val node = rect("r1", x = 380f, y = 380f, w = 80f, h = 80f)
        val vp = com.example.inkstudio.ui.canvas.viewportRevealingNode(
            node, board, zero, canvasW, canvasH, visibleBottom = 90f
        )
        assertEquals(null, vp)
    }
}
