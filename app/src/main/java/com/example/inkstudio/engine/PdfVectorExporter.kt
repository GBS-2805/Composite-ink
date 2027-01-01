package com.example.inkstudio.engine

import android.graphics.Bitmap
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeClip
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.SceneNode
import com.tom_roush.fontbox.ttf.TrueTypeFont
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSFloat
import com.tom_roush.pdfbox.cos.COSInteger
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.blend.BlendMode
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShading
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType2
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType3
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Vector PDF / Illustrator export. Every artboard becomes one PDF page drawn
 * with real PDF path operators, shading gradients, embedded bitmap images
 * and text outlines built from the bundled TrueType fonts. Illustrator opens
 * the PDF-compatible `.ai` file with editable paths and text outlines.
 */
object PdfVectorExporter {

    data class Options(
        val includeBackground: Boolean = true,
        val themeDark: Boolean = false,
        val timeMs: Long = 0L,
        val activeArtboardId: String = "",
        val startFirst: Boolean = true,
        val fontProvider: (String, Int) -> TrueTypeFont? = { _, _ -> null },
        /** Phase G5: all document pages, so master objects are placed on each page. */
        val artboards: List<Artboard> = emptyList(),
        /** Phase G5: 1-based page number per page id for the {page} token. */
        val pageNumbers: Map<String, Int> = emptyMap(),
        /** Phase G7: page bleed in world px per page id; 0 = no bleed. */
        val bleeds: Map<String, Float> = emptyMap(),
        /** Phase G7: draw crop marks at the trim corners (needs bleed to sit on the page). */
        val cropMarks: Boolean = false
    )

    private sealed class Cmd {
        data class Move(val x: Float, val y: Float) : Cmd()
        data class Line(val x: Float, val y: Float) : Cmd()
        data class Cubic(val c1x: Float, val c1y: Float, val c2x: Float, val c2y: Float, val x: Float, val y: Float) : Cmd()
        object Close : Cmd()
    }

    private class ShapePath(val cmds: MutableList<Cmd> = mutableListOf())

    fun renderPdf(
        outputFile: File,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        imagesByBoard: Map<String, Map<String, Bitmap>> = emptyMap(),
        htmlPreviews: Map<String, Bitmap> = emptyMap(),
        options: Options = Options(),
        onProgress: (Float) -> Unit = {}
    ): Result<File> = runCatching {
        require(artboards.isNotEmpty()) { "No artboards to export" }
        val activeId = options.activeArtboardId.ifBlank { artboards.first().id }
        val ordered = MultiPagePdfExporter.orderedArtboards(artboards, activeId, options.startFirst)
        val document = PDDocument()
        try {
            ordered.forEachIndexed { index, board ->
                val pageW = board.width.coerceAtLeast(1f)
                val pageH0 = board.height.coerceAtLeast(1f)
                val maxDim = max(pageW, pageH0)
                val scale = if (maxDim > 1440f) 1440f / maxDim else 1f
                // Phase G7: bleed widens the page on every side; the trim box stays the board size.
                val bleedPt = (options.bleeds[board.id] ?: 0f).coerceIn(0f, 100f) * scale
                val pw = (pageW * scale).coerceAtLeast(72f) + 2 * bleedPt
                val ph = (pageH0 * scale).coerceAtLeast(72f) + 2 * bleedPt
                val page = PDPage(PDRectangle(0f, 0f, pw, ph))
                document.addPage(page)
                PDPageContentStream(document, page).use { cs ->
                    PagePainter(
                        document = document,
                        cs = cs,
                        board = board,
                        nodes = nodes,
                        images = imagesByBoard[board.id].orEmpty(),
                        htmlPreviews = htmlPreviews,
                        options = options,
                        scale = scale,
                        pageW = pw,
                        pageH = ph,
                        pageNumber = options.pageNumbers[board.id] ?: (artboards.indexOfFirst { it.id == board.id } + 1),
                        bleed = bleedPt
                    ).paint()
                }
                onProgress((index + 1).toFloat() / ordered.size)
            }
            outputFile.parentFile?.mkdirs()
            document.save(outputFile)
            outputFile
        } finally {
            document.close()
        }
    }

    private class PagePainter(
        private val document: PDDocument,
        private val cs: PDPageContentStream,
        private val board: Artboard,
        private val nodes: List<SceneNode>,
        private val images: Map<String, Bitmap>,
        private val htmlPreviews: Map<String, Bitmap>,
        private val options: Options,
        private val scale: Float,
        private val pageW: Float,
        private val pageH: Float,
        private val pageNumber: Int = 0,
        /** Phase G7: bleed margin in PDF points on every side of the trim box. */
        private val bleed: Float = 0f
    ) {
        private val fontCache = HashMap<String, TrueTypeFont?>()

        fun paint() {
            val bgHex = board.backgroundHex
            if (options.includeBackground) {
                val hex = if (bgHex.isBlank() || bgHex.equals("transparent", true)) {
                    if (options.themeDark) "#18181B" else "#FFFFFF"
                } else bgHex
                val c = color(hex)
                cs.setNonStrokingColor(c[0], c[1], c[2])
                cs.addRect(0f, 0f, pageW, pageH)
                cs.fill()
            }
            // The artboard boundary clips every layer.
            cs.saveGraphicsState()
            cs.addRect(0f, 0f, pageW, pageH)
            cs.clip()
            // Phase G5: own nodes plus the master objects that show on this page (shifted into it).
            val placed = if (options.artboards.isNotEmpty()) {
                com.example.inkstudio.data.MasterPages.placedOn(nodes, options.artboards, board.id)
            } else {
                nodes.mapNotNull { node ->
                    val owner = node.artboardId.ifBlank { board.id }
                    if (owner == board.id) com.example.inkstudio.data.MasterPages.Placed(node) else null
                }
            }
            placed.forEachIndexed { index, p ->
                val raw = p.node
                if (!raw.visible) return@forEachIndexed
                val node = if (p.master) raw.copy(x = raw.x + p.dx, y = raw.y + p.dy) else raw
                drawNode(node, MotionEngine.evaluateNodeAtTime(node, options.timeMs, index))
            }
            cs.restoreGraphicsState()
            // Phase G7: crop marks at the four trim corners, drawn in the bleed area.
            if (options.cropMarks) {
                val trimL = bleed
                val trimR = pageW - bleed
                val trimB = bleed
                val trimT = pageH - bleed
                val len = 8f
                val gap = 3f
                // Marks contrast with the page: white on a dark page, black on a light page.
                val marksDarkPage = run {
                    val bg = board.backgroundHex
                    if (bg.length >= 7 && bg.startsWith("#")) {
                        val r = bg.substring(1, 3).toInt(16)
                        val g = bg.substring(3, 5).toInt(16)
                        val b = bg.substring(5, 7).toInt(16)
                        (r * 299 + g * 587 + b * 114) / 1000 < 128
                    } else options.themeDark
                }
                if (marksDarkPage) cs.setStrokingColor(1f, 1f, 1f) else cs.setStrokingColor(0f, 0f, 0f)
                cs.setLineWidth(0.5f)
                fun mark(x1: Float, y1: Float, x2: Float, y2: Float) {
                    cs.moveTo(x1, y1)
                    cs.lineTo(x2, y2)
                    cs.stroke()
                }
                for (y in listOf(trimB, trimT)) {
                    mark(trimL - gap - len, y, trimL - gap, y)
                    mark(trimR + gap, y, trimR + gap + len, y)
                }
                for (x in listOf(trimL, trimR)) {
                    mark(x, trimB - gap - len, x, trimB - gap)
                    mark(x, trimT + gap, x, trimT + gap + len)
                }
            }
        }

        // ---------- transforms ----------

        private fun mapX(node: SceneNode, wx: Float): Float = (wx - board.x) * scale + bleed
        private fun mapY(wy: Float): Float = pageH - (wy - board.y) * scale - bleed

        private fun localToPage(node: SceneNode, eval: MotionEngine.EvaluatedTransform, lx: Float, ly: Float): FloatArray {
            val w = max(2f, node.width)
            val h = max(2f, node.height)
            val cx = w / 2f
            val cy = h / 2f
            val sx = (lx - cx) * eval.scaleX
            val sy = (ly - cy) * eval.scaleY
            val rad = VectorMath.degToRad(eval.rotation)
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            val wx = eval.x + cx + sx * c - sy * s
            val wy = eval.y + cy + sx * s + sy * c
            return floatArrayOf(mapX(node, wx), mapY(wy))
        }

        // ---------- path building ----------

        private fun addAnchors(
            path: ShapePath,
            anchors: List<PathAnchor>,
            closed: Boolean,
            map: (Float, Float) -> FloatArray
        ) {
            if (anchors.isEmpty()) return
            val p0 = map(anchors[0].x, anchors[0].y)
            path.cmds += Cmd.Move(p0[0], p0[1])
            val n = anchors.size
            val segments = if (closed) n else n - 1
            for (i in 0 until segments) {
                val a = anchors[i]
                val b = anchors[(i + 1) % n]
                if (VectorMath.isStraightSegment(a, b)) {
                    val p = map(b.x, b.y)
                    path.cmds += Cmd.Line(p[0], p[1])
                } else {
                    val c1 = map(a.outX, a.outY)
                    val c2 = map(b.inX, b.inY)
                    val p = map(b.x, b.y)
                    path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], p[0], p[1])
                }
            }
            if (closed) path.cmds += Cmd.Close
        }

        private fun roundRect(x: Float, y: Float, w: Float, h: Float, radius: Float): ShapePath {
            val r = radius.coerceIn(0f, min(w, h) / 2f)
            val path = ShapePath()
            fun pt(lx: Float, ly: Float) = floatArrayOf(x + lx, y + ly)
            if (r <= 0.01f) {
                val p = pt(0f, 0f)
                path.cmds += Cmd.Move(p[0], p[1])
                val p1 = pt(w, 0f); path.cmds += Cmd.Line(p1[0], p1[1])
                val p2 = pt(w, h); path.cmds += Cmd.Line(p2[0], p2[1])
                val p3 = pt(0f, h); path.cmds += Cmd.Line(p3[0], p3[1])
                path.cmds += Cmd.Close
                return path
            }
            val k = 0.55228475f * r
            val start = pt(r, 0f)
            path.cmds += Cmd.Move(start[0], start[1])
            var p = pt(w - r, 0f); path.cmds += Cmd.Line(p[0], p[1])
            var c1 = pt(w - r + k, 0f); var c2 = pt(w, r - k); var e = pt(w, r)
            path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], e[0], e[1])
            p = pt(w, h - r); path.cmds += Cmd.Line(p[0], p[1])
            c1 = pt(w, h - r + k); c2 = pt(w - r + k, h); e = pt(w - r, h)
            path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], e[0], e[1])
            p = pt(r, h); path.cmds += Cmd.Line(p[0], p[1])
            c1 = pt(r - k, h); c2 = pt(0f, h - r + k); e = pt(0f, h - r)
            path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], e[0], e[1])
            p = pt(0f, r); path.cmds += Cmd.Line(p[0], p[1])
            c1 = pt(0f, r - k); c2 = pt(r - k, 0f); e = pt(r, 0f)
            path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], e[0], e[1])
            path.cmds += Cmd.Close
            return path
        }

        private fun ellipse(x: Float, y: Float, w: Float, h: Float): ShapePath {
            val rx = w / 2f
            val ry = h / 2f
            val kx = rx * 0.55228475f
            val ky = ry * 0.55228475f
            val cx = x + rx
            val cy = y + ry
            val path = ShapePath()
            path.cmds += Cmd.Move(cx + rx, cy)
            path.cmds += Cmd.Cubic(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry)
            path.cmds += Cmd.Cubic(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy)
            path.cmds += Cmd.Cubic(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry)
            path.cmds += Cmd.Cubic(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy)
            path.cmds += Cmd.Close
            return path
        }

        private fun emit(path: ShapePath) {
            for (cmd in path.cmds) {
                when (cmd) {
                    is Cmd.Move -> cs.moveTo(cmd.x, cmd.y)
                    is Cmd.Line -> cs.lineTo(cmd.x, cmd.y)
                    is Cmd.Cubic -> cs.curveTo(cmd.c1x, cmd.c1y, cmd.c2x, cmd.c2y, cmd.x, cmd.y)
                    Cmd.Close -> cs.closePath()
                }
            }
        }

        private fun clipTo(path: ShapePath, evenOdd: Boolean) {
            emit(path)
            if (evenOdd) cs.clipEvenOdd() else cs.clip()
        }

        private fun clipToNode(node: SceneNode, eval: MotionEngine.EvaluatedTransform) {
            val clip = node.clip ?: return
            val path = ShapePath()
            val map = { x: Float, y: Float -> localToPage(node, eval, x, y) }
            addAnchors(path, clip.anchors, closed = true, map = map)
            clip.extraContours.forEach { addAnchors(path, it, closed = true, map = map) }
            cs.saveGraphicsState()
            clipTo(path, evenOdd = clip.evenOdd || clip.extraContours.isNotEmpty())
        }

        // ---------- paint state ----------

        private fun color(hex: String): FloatArray {
            val clean = hex.trim().removePrefix("#")
            val full = when (clean.length) {
                3 -> clean.map { "${it}${it}" }.joinToString("")
                6 -> clean
                8 -> clean.substring(0, 6)
                else -> return floatArrayOf(0f, 0f, 0f, 1f)
            }
            val v = full.toLongOrNull(16) ?: return floatArrayOf(0f, 0f, 0f, 1f)
            val a = if (clean.length == 8) clean.substring(6, 8).toIntOrNull(16)?.div(255f) ?: 1f else 1f
            return floatArrayOf(
                ((v shr 16) and 0xFF) / 255f,
                ((v shr 8) and 0xFF) / 255f,
                (v and 0xFF) / 255f,
                a
            )
        }

        private fun applyAlpha(opacity: Float, alpha: Float, blend: BlendModeType) {
            val gs = PDExtendedGraphicsState()
            val a = (opacity.coerceIn(0f, 1f) * alpha.coerceIn(0f, 1f)).coerceIn(0f, 1f)
            gs.setNonStrokingAlphaConstant(a)
            gs.setStrokingAlphaConstant(a)
            if (blend != BlendModeType.NORMAL) {
                gs.setBlendMode(blendModeOf(blend))
            }
            cs.setGraphicsStateParameters(gs)
        }

        private fun blendModeOf(mode: BlendModeType): BlendMode = when (mode) {
            BlendModeType.MULTIPLY -> BlendMode.MULTIPLY
            BlendModeType.SCREEN -> BlendMode.SCREEN
            BlendModeType.OVERLAY -> BlendMode.OVERLAY
            BlendModeType.DARKEN -> BlendMode.DARKEN
            BlendModeType.LIGHTEN -> BlendMode.LIGHTEN
            BlendModeType.DIFFERENCE -> BlendMode.DIFFERENCE
            BlendModeType.NORMAL -> BlendMode.NORMAL
        }

        private fun strokeState(node: SceneNode, eval: MotionEngine.EvaluatedTransform) {
            val factor = (abs(eval.scaleX) + abs(eval.scaleY)) / 2f
            cs.setLineWidth(max(0.01f, node.strokeWidth * factor * scale))
            val cap = when (node.strokeCap.lowercase()) { "butt" -> 0; "square" -> 2; else -> 1 }
            val join = when (node.strokeJoin.lowercase()) { "miter" -> 0; "bevel" -> 2; else -> 1 }
            cs.setLineCapStyle(cap)
            cs.setLineJoinStyle(join)
            if (node.dashOn > 0.1f) {
                cs.setLineDashPattern(floatArrayOf(node.dashOn * factor * scale, max(0.1f, node.dashOff) * factor * scale), 0f)
            } else {
                cs.setLineDashPattern(floatArrayOf(), 0f)
            }
        }

        private fun fillSolid(path: ShapePath, hex: String, opacity: Float, blend: BlendModeType, evenOdd: Boolean) {
            val c = color(hex)
            if (c[3] <= 0f) return
            cs.saveGraphicsState()
            applyAlpha(opacity, c[3], blend)
            cs.setNonStrokingColor(c[0], c[1], c[2])
            emit(path)
            if (evenOdd) cs.fillEvenOdd() else cs.fill()
            cs.restoreGraphicsState()
        }

        private fun strokePath(path: ShapePath, node: SceneNode, eval: MotionEngine.EvaluatedTransform, evenOdd: Boolean) {
            val c = color(node.strokeHex)
            if (c[3] <= 0f || node.strokeWidth <= 0f) return
            cs.saveGraphicsState()
            applyAlpha(eval.opacity, c[3], BlendModeType.NORMAL)
            strokeState(node, eval)
            cs.setStrokingColor(c[0], c[1], c[2])
            emit(path)
            cs.stroke()
            cs.restoreGraphicsState()
        }

        private fun fillGradient(
            path: ShapePath,
            stops: List<GradientStop>,
            opacity: Float,
            blend: BlendModeType,
            evenOdd: Boolean,
            coords: COSArray,
            radial: Boolean
        ) {
            val sorted = stops.sortedBy { it.offset }.ifEmpty {
                listOf(GradientStop(0f, "#EB631B"), GradientStop(1f, "#2E6BFF"))
            }
            val dict = COSDictionary()
            dict.setInt(COSName.SHADING_TYPE, if (radial) 3 else 2)
            dict.setItem(COSName.COLORSPACE, COSName.DEVICERGB)
            dict.setItem(COSName.COORDS, coords)
            dict.setItem(COSName.FUNCTION, buildFunction(sorted))
            val extend = COSArray()
            extend.add(COSInteger.get(1))
            extend.add(COSInteger.get(1))
            dict.setItem(COSName.EXTEND, extend)
            val shading: PDShading = if (radial) PDShadingType3(dict) else PDShadingType2(dict)
            cs.saveGraphicsState()
            val firstAlpha = color(sorted.first().colorHex)[3]
            applyAlpha(opacity, firstAlpha, blend)
            emit(path)
            if (evenOdd) cs.clipEvenOdd() else cs.clip()
            cs.shadingFill(shading)
            cs.restoreGraphicsState()
        }

        private fun buildFunction(stops: List<GradientStop>): COSDictionary {
            fun fn2(a: FloatArray, b: FloatArray): COSDictionary {
                val d = COSDictionary()
                d.setInt(COSName.FUNCTION_TYPE, 2)
                val domain = COSArray()
                domain.add(COSFloat(0f)); domain.add(COSFloat(1f))
                d.setItem(COSName.DOMAIN, domain)
                val c0 = COSArray(); c0.add(COSFloat(a[0])); c0.add(COSFloat(a[1])); c0.add(COSFloat(a[2]))
                val c1 = COSArray(); c1.add(COSFloat(b[0])); c1.add(COSFloat(b[1])); c1.add(COSFloat(b[2]))
                d.setItem(COSName.C0, c0)
                d.setItem(COSName.C1, c1)
                d.setFloat(COSName.getPDFName("N"), 1f)
                return d
            }
            if (stops.size == 2) {
                return fn2(color(stops[0].colorHex), color(stops[1].colorHex))
            }
            val stitch = COSDictionary()
            stitch.setInt(COSName.FUNCTION_TYPE, 3)
            val domain = COSArray(); domain.add(COSFloat(0f)); domain.add(COSFloat(1f))
            stitch.setItem(COSName.DOMAIN, domain)
            val functions = COSArray()
            val bounds = COSArray()
            val encode = COSArray()
            val normalized = stops.map { it.offset.coerceIn(0f, 1f) to color(it.colorHex) }
            for (i in 0 until normalized.size - 1) {
                functions.add(fn2(normalized[i].second, normalized[i + 1].second))
                encode.add(COSFloat(0f)); encode.add(COSFloat(1f))
                if (i > 0) bounds.add(COSFloat(normalized[i].first))
            }
            stitch.setItem(COSName.FUNCTIONS, functions)
            stitch.setItem(COSName.BOUNDS, bounds)
            stitch.setItem(COSName.ENCODE, encode)
            return stitch
        }

        // ---------- layers ----------

        private fun drawNode(node: SceneNode, eval: MotionEngine.EvaluatedTransform) {
            val w = max(2f, node.width)
            val h = max(2f, node.height)
            val map = { x: Float, y: Float -> localToPage(node, eval, x, y) }
            cs.saveGraphicsState()
            clipToNode(node, eval)
            when (node.type) {
                NodeType.RECT -> drawPathNode(node, eval, rectPath(node, eval, w, h, node.cornerRadius), closed = true, evenOdd = false, w = w, h = h)
                NodeType.ELLIPSE -> drawPathNode(node, eval, ellipsePath(node, eval, w, h), closed = true, evenOdd = false, w = w, h = h)
                NodeType.LINE -> drawLineNode(node, eval, w, h, map)
                NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                    val anchors = if (!eval.anchors.isNullOrEmpty()) eval.anchors else VectorMath.nodeToAnchors(node.copy(width = w, height = h)).first
                    val closed = node.closed
                    val path = ShapePath()
                    addAnchors(path, anchors, closed, map)
                    val extras = node.extraContours.orEmpty().filter { it.isNotEmpty() }
                    extras.forEach { addAnchors(path, it, true, map) }
                    drawPathNode(node, eval, path, closed, node.evenOddFill, w, h)
                }
                NodeType.TEXT -> drawTextNode(node, eval, map, w, h)
                NodeType.CARD -> drawCardNode(node, eval, map, w, h)
                NodeType.IMAGE -> drawImageNode(node, eval, w, h, map)
                NodeType.COMPONENT -> drawComponentNode(node, eval, w, h, map)
            }
            // Closing pass: grain and texture on non-image nodes carry into the PDF as a tiled bitmap
            // drawn with a blend mode and an alpha constant, clipped to the node's rounded box.
            if (FxExport.hasOverlay(node)) {
                val fx = node.fx!!
                if (fx.grain > 0f) {
                    drawFxPattern(node, eval, w, h, map, FxExport.grainTile(fx.grainSize), fx.grain, BlendModeType.OVERLAY)
                }
                val texture = fx.texture
                if (texture != null && fx.textureAmount > 0f) {
                    drawFxPattern(node, eval, w, h, map, LayerFx.texturePixels(texture), fx.textureAmount, fx.textureBlend)
                }
            }
            cs.restoreGraphicsState()
        }

        private var fxImageCount = 0

        private fun drawFxPattern(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            w: Float,
            h: Float,
            map: (Float, Float) -> FloatArray,
            tile: IntArray,
            amount: Float,
            blend: BlendModeType
        ) {
            val a = (amount / 100f).coerceIn(0f, 1f)
            if (a <= 0f) return
            val k = minOf(1f, 2048f / max(w, h))
            val pw = (w * k).roundToInt().coerceIn(2, 2048)
            val ph = (h * k).roundToInt().coerceIn(2, 2048)
            val bytes = FxExport.patternPng(tile, pw, ph)
            val image = PDImageXObject.createFromByteArray(document, bytes, "fx_" + fxImageCount++)
            val bl = map(0f, h)
            val br = map(w, h)
            val tl = map(0f, 0f)
            cs.saveGraphicsState()
            clipTo(rectPath(node, eval, w, h, node.cornerRadius.coerceAtLeast(0f)), evenOdd = false)
            applyAlpha(a, eval.opacity.coerceIn(0f, 1f), blend)
            val ta = br[0] - bl[0]
            val tb = br[1] - bl[1]
            val tc = tl[0] - bl[0]
            val td = tl[1] - bl[1]
            cs.transform(Matrix(ta, tb, tc, td, bl[0], bl[1]))
            cs.drawImage(image, 0f, 0f, 1f, 1f)
            cs.restoreGraphicsState()
        }

        private fun rectPath(node: SceneNode, eval: MotionEngine.EvaluatedTransform, w: Float, h: Float, r: Float): ShapePath {
            // Build a rounded rectangle with curves and map every point.
            val radius = r.coerceIn(0f, min(w, h) / 2f)
            val raw = roundRect(0f, 0f, w, h, radius)
            val path = ShapePath()
            val map = { x: Float, y: Float -> localToPage(node, eval, x, y) }
            for (cmd in raw.cmds) {
                when (cmd) {
                    is Cmd.Move -> map(cmd.x, cmd.y).let { path.cmds += Cmd.Move(it[0], it[1]) }
                    is Cmd.Line -> map(cmd.x, cmd.y).let { path.cmds += Cmd.Line(it[0], it[1]) }
                    is Cmd.Cubic -> {
                        val c1 = map(cmd.c1x, cmd.c1y)
                        val c2 = map(cmd.c2x, cmd.c2y)
                        val p = map(cmd.x, cmd.y)
                        path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], p[0], p[1])
                    }
                    Cmd.Close -> path.cmds += Cmd.Close
                }
            }
            return path
        }

        private fun ellipsePath(node: SceneNode, eval: MotionEngine.EvaluatedTransform, w: Float, h: Float): ShapePath {
            val raw = ellipse(0f, 0f, w, h)
            val path = ShapePath()
            val map = { x: Float, y: Float -> localToPage(node, eval, x, y) }
            for (cmd in raw.cmds) {
                when (cmd) {
                    is Cmd.Move -> map(cmd.x, cmd.y).let { path.cmds += Cmd.Move(it[0], it[1]) }
                    is Cmd.Line -> map(cmd.x, cmd.y).let { path.cmds += Cmd.Line(it[0], it[1]) }
                    is Cmd.Cubic -> {
                        val c1 = map(cmd.c1x, cmd.c1y)
                        val c2 = map(cmd.c2x, cmd.c2y)
                        val p = map(cmd.x, cmd.y)
                        path.cmds += Cmd.Cubic(c1[0], c1[1], c2[0], c2[1], p[0], p[1])
                    }
                    Cmd.Close -> path.cmds += Cmd.Close
                }
            }
            return path
        }

        private fun drawLineNode(node: SceneNode, eval: MotionEngine.EvaluatedTransform, w: Float, h: Float, map: (Float, Float) -> FloatArray) {
            val a = map(0f, h / 2f)
            val b = map(w, h / 2f)
            val path = ShapePath()
            path.cmds += Cmd.Move(a[0], a[1])
            path.cmds += Cmd.Line(b[0], b[1])
            val stroke = color(node.strokeHex)
            cs.saveGraphicsState()
            cs.setLineCapStyle(when (node.strokeCap.lowercase()) { "butt" -> 0; "square" -> 2; else -> 1 })
            val width = max(1.5f, node.strokeWidth) * scale
            cs.setLineWidth(width)
            if (node.dashOn > 0.1f) cs.setLineDashPattern(floatArrayOf(node.dashOn * scale, max(0.1f, node.dashOff) * scale), 0f)
            val lineColor = if (stroke[3] > 0f) node.strokeHex else node.fill.solidHex
            val c = color(lineColor)
            applyAlpha(eval.opacity, c[3], BlendModeType.NORMAL)
            cs.setStrokingColor(c[0], c[1], c[2])
            emit(path)
            cs.stroke()
            cs.restoreGraphicsState()
        }

        private fun drawPathNode(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            path: ShapePath,
            closed: Boolean,
            evenOdd: Boolean,
            w: Float,
            h: Float
        ) {
            val fill = node.fill
            val solid = color(fill.solidHex)
            val linear = fill.gradient
            val radial = fill.radial
            if (closed) {
                when {
                    linear != null -> {
                        val rad = VectorMath.degToRad(linear.angle)
                        val dx = cos(rad).toFloat() * w / 2f
                        val dy = sin(rad).toFloat() * h / 2f
                        val s = localToPage(node, eval, w / 2f - dx, h / 2f - dy)
                        val e = localToPage(node, eval, w / 2f + dx, h / 2f + dy)
                        val coords = COSArray()
                        coords.add(COSFloat(s[0])); coords.add(COSFloat(s[1])); coords.add(COSFloat(e[0])); coords.add(COSFloat(e[1]))
                        fillGradient(path, linear.stops, eval.opacity, node.blendMode, evenOdd, coords, radial = false)
                    }
                    radial != null -> {
                        val ctr = localToPage(node, eval, w * radial.cx, h * radial.cy)
                        val edge = localToPage(node, eval, w * radial.cx + max(1f, max(w, h) * radial.radius), h * radial.cy)
                        val r = hypot(edge[0] - ctr[0], edge[1] - ctr[1])
                        val coords = COSArray()
                        coords.add(COSFloat(ctr[0])); coords.add(COSFloat(ctr[1])); coords.add(COSFloat(0f))
                        coords.add(COSFloat(ctr[0])); coords.add(COSFloat(ctr[1])); coords.add(COSFloat(max(0.1f, r)))
                        fillGradient(path, radial.stops, eval.opacity, node.blendMode, evenOdd, coords, radial = true)
                    }
                    solid[3] > 0f -> fillSolid(path, fill.solidHex, eval.opacity, node.blendMode, evenOdd)
                }
            }
            if ((color(node.strokeHex)[3] > 0f && node.strokeWidth > 0f) || !closed) {
                val strokeHex = if (color(node.strokeHex)[3] > 0f) node.strokeHex else node.fill.solidHex
                val effective = if (node.strokeWidth > 0f) node else node.copy(strokeHex = strokeHex, strokeWidth = max(1.5f, node.strokeWidth))
                strokePath(path, effective, eval, evenOdd)
            }
        }

        private fun fontFor(family: String, weight: Int): TrueTypeFont? {
            val key = "$family|$weight"
            if (fontCache.containsKey(key)) return fontCache[key]
            val font = runCatching { options.fontProvider(family, weight) }.getOrNull()
            fontCache[key] = font
            return font
        }

        private fun outlineText(
            text: String,
            family: String,
            weight: Int,
            fontSize: Float,
            letterSpacingEm: Float,
            lineHeightMultiplier: Float,
            italic: Boolean,
            align: String,
            maxWidth: Float,
            transform: String,
            map: (Float, Float) -> FloatArray
        ): ShapePath? {
            val font = fontFor(family, weight) ?: return null
            val contours = TextOutliner.contours(
                text = text,
                font = font,
                fontSize = fontSize,
                letterSpacingEm = letterSpacingEm,
                lineHeightMultiplier = lineHeightMultiplier,
                italic = italic,
                align = align,
                maxWidth = maxWidth,
                transform = transform
            ) ?: return null
            val path = ShapePath()
            contours.forEach { addAnchors(path, it, closed = true, map = map) }
            return path
        }

        private fun drawTextNode(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            map: (Float, Float) -> FloatArray,
            w: Float,
            h: Float
        ) {
            val hex = if (node.textColorHex.isNullOrBlank()) node.fill.solidHex else node.textColorHex
            val rawText = node.text ?: node.name
            val raw = (if (pageNumber > 0) com.example.inkstudio.data.MasterPages.resolveText(rawText, pageNumber) else rawText).trim()
            val size = node.fontSize.coerceIn(10f, 96f)
            val outline = outlineText(
                text = raw,
                family = node.fontFamily,
                weight = node.fontWeight,
                fontSize = size,
                letterSpacingEm = node.letterSpacingEm,
                lineHeightMultiplier = node.lineHeightMultiplier,
                italic = node.textItalic,
                align = node.textAlign,
                maxWidth = w,
                transform = node.textTransform,
                map = map
            )
            if (outline != null) {
                // Canvas rule: a family with only a 400 file gets fake bold from weight 600 up.
                if (FontFiles.usesSynthBold(node.fontFamily, node.fontWeight)) {
                    val factor = (abs(eval.scaleX) + abs(eval.scaleY)) / 2f
                    val width = FontFiles.fakeBoldStrokeWidth(size * factor) * scale
                    fillSynthBold(outline, hex, eval.opacity, evenOdd = false, strokeWidth = width)
                } else {
                    // Glyph contours can overlap (for example the bowl of b or the bar of 4).
                    // TrueType uses the nonzero winding rule, so holes stay holes and overlaps stay filled.
                    fillSolid(outline, hex, eval.opacity, BlendModeType.NORMAL, evenOdd = false)
                }
            } else {
                fallbackText(raw.replace('\n', ' '), hex, size, map(0f, node.fontSize * 0.95f), eval.opacity)
            }
        }

        /** Fill plus stroke with one colour: the PDF form of Skia fake bold. */
        private fun fillSynthBold(
            path: ShapePath,
            hex: String,
            opacity: Float,
            evenOdd: Boolean,
            strokeWidth: Float
        ) {
            val c = color(hex)
            if (c[3] <= 0f) return
            cs.saveGraphicsState()
            applyAlpha(opacity, c[3], BlendModeType.NORMAL)
            cs.setNonStrokingColor(c[0], c[1], c[2])
            cs.setStrokingColor(c[0], c[1], c[2])
            cs.setLineWidth(strokeWidth.coerceAtLeast(0.01f))
            cs.setLineJoinStyle(0)
            cs.setLineCapStyle(0)
            cs.setLineDashPattern(floatArrayOf(), 0f)
            emit(path)
            if (evenOdd) cs.fillAndStrokeEvenOdd() else cs.fillAndStroke()
            cs.restoreGraphicsState()
        }

        /** Built-in Helvetica text for the rare case when a font cannot be read. */
        private fun fallbackText(text: String, hex: String, size: Float, at: FloatArray, opacity: Float) {
            val c = color(hex)
            if (c[3] <= 0f || text.isEmpty()) return
            val safe = text.filter { it.code in 32..126 }
            if (safe.isEmpty()) return
            val font = if (safe.length > 0) PDType1Font.HELVETICA else PDType1Font.HELVETICA
            val fontPts = max(1f, size * scale)
            cs.saveGraphicsState()
            cs.setNonStrokingColor(c[0], c[1], c[2])
            runCatching {
                cs.beginText()
                cs.setFont(font, fontPts)
                cs.newLineAtOffset(at[0], at[1])
                cs.showText(safe)
                cs.endText()
            }
            cs.restoreGraphicsState()
        }

        private fun drawCardNode(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            map: (Float, Float) -> FloatArray,
            w: Float,
            h: Float
        ) {
            val bgPath = rectPath(node, eval, w, h, node.cornerRadius)
            val solid = color(node.fill.solidHex)
            val cardBgHex = if (solid[3] == 0f) "#F4EFE6" else node.fill.solidHex
            fillSolid(bgPath, cardBgHex, eval.opacity, BlendModeType.NORMAL, evenOdd = false)
            strokePath(bgPath, node, eval, evenOdd = false)
            val bg = color(cardBgHex)
            val lum = 0.2126f * bg[0] + 0.7152f * bg[1] + 0.0722f * bg[2]
            val onCard = if (lum < 0.52f) "#F4EFE6" else "#141417"
            val pad = if (w < 130f) 12f else 18f
            var cursorY = 14f
            node.cardEyebrow?.let { eyebrow ->
                val eyeSize = if (w < 130f) 8.5f else 9.5f
                drawOutlinedLine(eyebrow, "#EB631B", eyeSize, pad, cursorY + 12f, w - pad * 2f, map, eval.opacity, family = "JetBrains Mono", weight = 600)
                cursorY += 16f
            }
            node.cardTitle?.let { title ->
                val size = if (w < 130f) 13f else 15f
                drawOutlinedLine(title, onCard, size, pad, cursorY + size, w - pad * 2f, map, eval.opacity, weight = 700)
                cursorY += size + 8f
            }
            node.cardSubtitle?.let { sub ->
                drawOutlinedLine(sub.take(90), onCard, 11f, pad, cursorY + 11f, w - pad * 2f, map, eval.opacity, weight = 400)
            }
            node.cardAction?.let { rawAct ->
                // Canvas swaps the ASCII arrow for the real arrow glyph.
                val action = rawAct.replace("->", "\u2192")
                drawOutlinedLine(action, "#EB631B", 11f, pad, max(cursorY + 16f, h - 14f), w - pad * 2f, map, eval.opacity, family = "JetBrains Mono", weight = 700)
            }
        }

        private fun drawOutlinedLine(
            text: String,
            hex: String,
            size: Float,
            x: Float,
            baselineY: Float,
            maxWidth: Float,
            map: (Float, Float) -> FloatArray,
            opacity: Float,
            weight: Int = 400,
            family: String = "Plus Jakarta Sans"
        ) {
            val topY = baselineY - size * 0.95f
            val path = outlineText(
                text = text,
                family = family,
                weight = weight,
                fontSize = size,
                letterSpacingEm = 0f,
                lineHeightMultiplier = 1.1f,
                italic = false,
                align = "left",
                maxWidth = maxWidth,
                transform = "none",
                map = { lx, ly -> map(x + lx, topY + ly) }
            )
            if (path != null) fillSolid(path, hex, opacity, BlendModeType.NORMAL, evenOdd = false)
        }

        private fun drawImageNode(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            w: Float,
            h: Float,
            map: (Float, Float) -> FloatArray
        ) {
            // Phase H2 items 16 and 17: image crop, straighten, adjustments and effects are baked into the embedded picture.
            val bitmap = images[node.id]?.let { PhotoFx.apply(it, node) } ?: htmlPreviews[node.id]
            val box = rectPath(node, eval, w, h, node.cornerRadius)
            if (bitmap == null) {
                fillSolid(box, "#27272A", eval.opacity, BlendModeType.NORMAL, false)
                return
            }
            val bytes = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            val image = PDImageXObject.createFromByteArray(document, bytes, "img_" + node.id.take(24))
            val fit = node.imageFit == "fit"
            var dx = 0f
            var dy = 0f
            var dw = w
            var dh = h
            val bw = bitmap.width.coerceAtLeast(1).toFloat()
            val bh = bitmap.height.coerceAtLeast(1).toFloat()
            val s = if (fit) min(w / bw, h / bh) else max(w / bw, h / bh)
            dw = bw * s
            dh = bh * s
            dx = (w - dw) / 2f
            dy = (h - dh) / 2f
            val bl = map(dx, dy + dh)
            val br = map(dx + dw, dy + dh)
            val tl = map(dx, dy)
            cs.saveGraphicsState()
            emit(box)
            cs.clip()
            applyAlpha(eval.opacity, 1f, BlendModeType.NORMAL)
            val a = br[0] - bl[0]
            val b = br[1] - bl[1]
            val c = tl[0] - bl[0]
            val d = tl[1] - bl[1]
            cs.transform(Matrix(a, b, c, d, bl[0], bl[1]))
            cs.drawImage(image, 0f, 0f, 1f, 1f)
            cs.restoreGraphicsState()
        }

        private fun drawComponentNode(
            node: SceneNode,
            eval: MotionEngine.EvaluatedTransform,
            w: Float,
            h: Float,
            map: (Float, Float) -> FloatArray
        ) {
            val preview = htmlPreviews[node.id]
            if (preview != null) {
                val box = rectPath(node, eval, w, h, node.cornerRadius)
                val bytes = ByteArrayOutputStream().use { out ->
                    preview.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.toByteArray()
                }
                val image = PDImageXObject.createFromByteArray(document, bytes, "blk_" + node.id.take(24))
                val bl = map(0f, h)
                val br = map(w, h)
                val tl = map(0f, 0f)
                cs.saveGraphicsState()
                emit(box)
                cs.clip()
                cs.transform(Matrix(br[0] - bl[0], br[1] - bl[1], tl[0] - bl[0], tl[1] - bl[1], bl[0], bl[1]))
                cs.drawImage(image, 0f, 0f, 1f, 1f)
                cs.restoreGraphicsState()
                return
            }
            val box = rectPath(node, eval, w, h, node.cornerRadius)
            fillSolid(box, node.fill.solidHex, eval.opacity, BlendModeType.NORMAL, false)
            strokePath(box, node, eval, false)
            val style = node.blockStyle
            val title = style?.title ?: node.cardTitle ?: ""
            val body = style?.body ?: node.cardSubtitle ?: ""
            if (title.isNotEmpty()) drawOutlinedLine(title, style?.inkHex ?: "#141417", 15f, 14f, 30f, w - 28f, map, eval.opacity, weight = 700)
            if (body.isNotEmpty()) drawOutlinedLine(body.take(90), style?.inkHex ?: "#141417", 11f, 14f, 48f, w - 28f, map, eval.opacity, weight = 400)
        }
    }
}
