package com.example.inkstudio.engine

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PointF
import android.graphics.RectF
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeClip
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.tom_roush.pdfbox.contentstream.PDFGraphicsStreamEngine
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDVectorFont
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShading
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType2
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType3
import com.tom_roush.pdfbox.util.Matrix as PdfMatrix
import com.tom_roush.pdfbox.util.Vector
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class AiImageData(
    val uri: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float
)

data class AiPageData(
    val pageNumber: Int,
    val width: Float,
    val height: Float,
    val nodes: List<SceneNode>,
    val images: List<AiImageData>,
    val warnings: List<String>
)

data class AiParseResult(
    val pages: List<AiPageData>,
    val warnings: List<String>
)

/**
 * Reads the PDF drawing operators inside a PDF-compatible Illustrator file.
 *
 * Fills, strokes, closed/open paths and axial gradients become native vector
 * nodes. Placed images are handed to [imageSink] and become image nodes. Live
 * PDF text is reported, never turned into fake outlines.
 */
object IllustratorParser {

    fun parse(file: File, imageSink: ((Bitmap) -> String?)? = null): AiParseResult {
        PDDocument.load(file).use { document ->
            if (document.numberOfPages <= 0) {
                throw IllegalStateException("This Illustrator file has no PDF artboards.")
            }
            val pages = ArrayList<AiPageData>(document.numberOfPages)
            document.pages.forEachIndexed { index, page ->
                val engine = VectorEngine(page, imageSink)
                try {
                    engine.processPage(page)
                } catch (t: Throwable) {
                    throw IllegalStateException(
                        "Illustrator page ${index + 1} could not be read: ${t.message ?: "bad drawing data"}",
                        t
                    )
                }
                val crop = page.cropBox
                val width = max(1f, crop.width)
                val height = max(1f, crop.height)
                val warnings = mutableListOf<String>()
                warnings += engine.warnings
                if (page.rotation != 0) {
                    warnings += "Page rotation ${page.rotation}° was not applied."
                }
                if (engine.textGlyphCount > 0 && engine.textOutlinedCount == 0) {
                    warnings += "Live PDF text could not be outlined (the file has no usable TrueType glyphs); outline the text in Illustrator or export an SVG to keep it."
                } else if (engine.textGlyphCount > engine.textOutlinedCount) {
                    warnings += "${engine.textGlyphCount - engine.textOutlinedCount} text glyphs could not be outlined; the rest came in as vector outlines."
                }
                if (engine.clipSeen) {
                    warnings += "Clipping paths are imported as rectangular clip masks."
                }
                pages += AiPageData(
                    pageNumber = index + 1,
                    width = width,
                    height = height,
                    nodes = engine.nodes,
                    images = engine.images,
                    warnings = warnings.distinct()
                )
            }
            val allWarnings = pages.flatMap { it.warnings }.distinct()
            if (pages.all { it.nodes.isEmpty() && it.images.isEmpty() }) {
                throw IllegalStateException(
                    "This PDF-compatible AI file has no paths or placed images to import. " +
                        "Re-save it with Create PDF Compatible File checked, or export an SVG."
                )
            }
            return AiParseResult(pages = pages, warnings = allWarnings)
        }
    }

    private class VectorEngine(
        page: PDPage,
        private val imageSink: ((Bitmap) -> String?)?
    ) : PDFGraphicsStreamEngine(page) {
        val nodes = mutableListOf<SceneNode>()
        val images = mutableListOf<AiImageData>()
        val warnings = mutableListOf<String>()
        var clipSeen = false
            private set
        var textGlyphCount = 0
            private set
        var textOutlinedCount = 0
            private set
        private var textOutlineCounter = 0

        private val pageHeight = page.cropBox.height
        private val cropX = page.cropBox.lowerLeftX
        private val cropY = page.cropBox.lowerLeftY
        private val contours = mutableListOf<Contour>()
        private var current: Contour? = null
        private var pathCounter = 0
        private var imageCounter = 0
        private var gradientCounter = 0
        private var activeClipBounds: RectF? = null
        private val clipBoundsStack = ArrayDeque<RectF?>()

        override fun appendRectangle(p0: PointF, p1: PointF, p2: PointF, p3: PointF) {
            finishCurrent()
            val contour = Contour()
            contour.anchors += anchor(p0)
            contour.anchors += anchor(p1)
            contour.anchors += anchor(p2)
            contour.anchors += anchor(p3)
            contour.closed = true
            contours += contour
        }

        override fun drawImage(pdImage: PDImage) {
            val sink = imageSink
            if (sink == null) {
                warnings += "A placed image was found but no image writer was supplied."
                return
            }
            val matrix = graphicsState.currentTransformationMatrix
            val link = link(
                matrix.transformPoint(0f, 0f),
                matrix.transformPoint(1f, 0f),
                matrix.transformPoint(0f, 1f),
                matrix.transformPoint(1f, 1f)
            )
            val width = max(1f, link.width)
            val height = max(1f, link.height)
            val bitmap = runCatching { pdImage.image }.getOrNull()
            if (bitmap == null) {
                warnings += "A placed image could not be decoded."
                return
            }
            val uri = sink(bitmap)
            if (uri.isNullOrBlank()) {
                warnings += "A placed image could not be saved."
                return
            }
            imageCounter++
            images += AiImageData(
                uri = uri,
                x = link.left,
                y = link.top,
                width = width,
                height = height,
                rotation = link.rotation
            )
        }

        override fun saveGraphicsState() {
            clipBoundsStack.addLast(activeClipBounds)
            super.saveGraphicsState()
        }

        override fun restoreGraphicsState() {
            super.restoreGraphicsState()
            activeClipBounds = clipBoundsStack.removeLastOrNull()
        }

        override fun clip(windingRule: Path.FillType) {
            clipSeen = true
            // Clipping paths become rectangular clip masks on the painted layers, and
            // shading fills use the clip rectangle as their paint area.
            val pathBounds = currentPathBounds()
            if (pathBounds != null) {
                activeClipBounds = activeClipBounds?.let { old ->
                    RectF(old).apply { intersect(pathBounds) }
                } ?: pathBounds
            }
        }

        override fun moveTo(x: Float, y: Float) {
            finishCurrent()
            val contour = Contour()
            contour.anchors += anchor(x, y)
            current = contour
        }

        override fun lineTo(x: Float, y: Float) {
            val contour = current ?: return
            contour.anchors += anchor(x, y)
        }

        override fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val contour = current ?: return
            if (contour.anchors.isNotEmpty()) {
                val last = contour.anchors.last()
                contour.anchors[contour.anchors.lastIndex] = last.copy(
                    outX = pageX(x1),
                    outY = pageY(y1),
                    mode = AnchorMode.SMOOTH
                )
            }
            contour.anchors += PathAnchor(
                id = VectorMath.uid("ai-a"),
                x = pageX(x3),
                y = pageY(y3),
                inX = pageX(x2),
                inY = pageY(y2),
                outX = pageX(x3),
                outY = pageY(y3),
                mode = AnchorMode.SMOOTH
            )
        }

        override fun getCurrentPoint(): PointF {
            val last = current?.anchors?.lastOrNull() ?: return PointF(0f, 0f)
            return PointF(last.x + cropX, pageHeight - last.y + cropY)
        }

        override fun closePath() {
            current?.closed = true
            finishCurrent()
        }

        override fun endPath() {
            contours.clear()
            current = null
        }

        override fun strokePath() {
            paint(stroke = true, fill = false)
        }

        override fun fillPath(windingRule: Path.FillType) {
            paint(stroke = false, fill = true)
        }

        override fun fillAndStrokePath(windingRule: Path.FillType) {
            paint(stroke = true, fill = true)
        }

        override fun shadingFill(shadingName: COSName) {
            val resources = page.resources
            val shading = runCatching { resources.getShading(shadingName) }.getOrNull()
            if (shading == null) {
                warnings += "A gradient could not be read."
                return
            }
            val isRadial = shading is PDShadingType3
            if (shading !is PDShadingType2) {
                warnings += "A non-axial gradient type was skipped; native can store linear and radial gradients only."
                return
            }
            val colorSpace = runCatching { shading.colorSpace }.getOrNull()
            val function = runCatching { shading.function }.getOrNull()
            if (colorSpace == null || function == null) {
                warnings += "A gradient without usable colour stops was skipped."
                return
            }
            val coords = runCatching { shading.coords.toFloatArray() }.getOrNull()
            if (coords == null || (coords.size < 4 && !isRadial) || (isRadial && coords.size < 6)) {
                warnings += "A gradient with bad coordinates was skipped."
                return
            }
            val matrix = graphicsState.currentTransformationMatrix
            val start = matrix.transformPoint(coords[0], coords[1])
            val end = matrix.transformPoint(coords[2], coords[3])
            val bounds = currentClipBounds() ?: RectF(0f, 0f, page.cropBox.width, page.cropBox.height)
            val stops = (0..4).map { index ->
                val t = index / 4f
                val rgb = runCatching { colorSpace.toRGB(function.eval(floatArrayOf(t))) }.getOrNull()
                    ?: floatArrayOf(0f, 0f, 0f)
                GradientStop(t, hex(rgb))
            }
            gradientCounter++
            val boxW = max(1f, bounds.width())
            val boxH = max(1f, bounds.height())
            if (isRadial) {
                val centerPdf = matrix.transformPoint(coords[4], coords[5])
                val centerX = pageX(centerPdf.x)
                val centerY = pageY(centerPdf.y)
                val m = matrix
                val det = abs(m.getValue(0, 0) * m.getValue(1, 1) - m.getValue(0, 1) * m.getValue(1, 0))
                val radiusPx = max(1f, coords[4].let { r -> r * kotlin.math.sqrt(det.toDouble()).toFloat() })
                val node = SceneNode(
                    id = VectorMath.uid("ai-grad"),
                    name = "Radial Gradient $gradientCounter",
                    type = NodeType.RECT,
                    x = bounds.left,
                    y = bounds.top,
                    width = boxW,
                    height = boxH,
                    fill = FillValue(
                        solidHex = stops.first().colorHex,
                        radial = RadialGradientFill(
                            stops = stops,
                            cx = (centerX - bounds.left) / boxW,
                            cy = (centerY - bounds.top) / boxH,
                            radius = radiusPx / max(boxW, boxH)
                        )
                    ),
                    blendMode = BlendModeType.NORMAL
                )
                nodes += withClip(node)
            } else {
                val dx = end.x - start.x
                val dy = -(end.y - start.y)
                val angle = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                val node = SceneNode(
                    id = VectorMath.uid("ai-grad"),
                    name = "Gradient $gradientCounter",
                    type = NodeType.RECT,
                    x = bounds.left,
                    y = bounds.top,
                    width = boxW,
                    height = boxH,
                    fill = FillValue(
                        solidHex = stops.first().colorHex,
                        gradient = LinearGradientFill(angle = angle, stops = stops)
                    ),
                    blendMode = BlendModeType.NORMAL
                )
                nodes += withClip(node)
            }
            endPath()
        }

        /** Text: every glyph with TrueType outlines becomes an even-odd vector path layer. */
        override fun showGlyph(
            textRenderingMatrix: PdfMatrix,
            font: PDFont,
            code: Int,
            unicode: String?,
            displacement: Vector?
        ) {
            textGlyphCount++
            val vectorFont = font as? PDVectorFont ?: return
            val glyphPath = runCatching { vectorFont.getPath(code) }.getOrNull() ?: return
            if (glyphPath.isEmpty) return
            val glyphBounds = runCatching { android.graphics.RectF().also { glyphPath.computeBounds(it, true) } }.getOrNull()
            if (glyphBounds == null || glyphBounds.width() <= 0.01f || glyphBounds.height() <= 0.01f) return
            val fontMatrix = runCatching { font.fontMatrix }.getOrNull() ?: return
            val combined = runCatching { textRenderingMatrix.multiply(fontMatrix) }.getOrNull() ?: return
            val at = Matrix()
            at.setValues(
                floatArrayOf(
                    combined.getValue(0, 0), combined.getValue(1, 0), combined.getValue(2, 0) - cropX,
                    -combined.getValue(0, 1), -combined.getValue(1, 1), pageHeight + cropY - combined.getValue(2, 1),
                    0f, 0f, 1f
                )
            )
            val placed = Path(glyphPath)
            placed.transform(at)
            val contours = pathToContours(placed)
            if (contours.isEmpty()) return
            val loops = contours.map { VectorMath.simplifyLoop(it) }.filter { it.size >= 3 }
            if (loops.isEmpty()) return
            val ordered = loops.sortedByDescending { abs(signedLoopArea(it)) }
            val all = ordered.flatten()
            val minX = all.minOf { it.x }
            val minY = all.minOf { it.y }
            val maxX = all.maxOf { it.x }
            val maxY = all.maxOf { it.y }
            val fitted = ordered.mapIndexed { index, loop ->
                VectorMath.fitLoopAnchors(loop, minX, minY, if (index == 0) "t" else "th")
            }
            val hex = fillHex(graphicsState.nonStrokingColor)
            textOutlineCounter++
            val node = SceneNode(
                id = VectorMath.uid("ai-text"),
                name = "Text Outline $textOutlineCounter",
                type = NodeType.PATH,
                x = minX,
                y = minY,
                width = max(1f, maxX - minX),
                height = max(1f, maxY - minY),
                fill = FillValue(hex),
                strokeHex = "transparent",
                strokeWidth = 0f,
                anchors = fitted.first(),
                anchorsModified = true,
                extraContours = fitted.drop(1).ifEmpty { null },
                // Glyph contours use nonzero winding: holes come from opposite contour direction.
                evenOddFill = false,
                closed = true
            )
            textOutlinedCount++
            nodes += withClip(node)
        }

        private fun signedLoopArea(loop: List<androidx.compose.ui.geometry.Offset>): Float {
            var area = 0f
            for (i in loop.indices) {
                val a = loop[i]
                val b = loop[(i + 1) % loop.size]
                area += a.x * b.y - b.x * a.y
            }
            return area / 2f
        }

        private fun pathToContours(path: Path): List<List<androidx.compose.ui.geometry.Offset>> {
            val out = mutableListOf<List<androidx.compose.ui.geometry.Offset>>()
            val measure = PathMeasure(path, false)
            try {
                var guard = 0
                do {
                    val len = measure.length
                    if (len > 0.25f) {
                        val steps = (len / 2.5f).roundToInt().coerceIn(8, 400)
                        val pts = ArrayList<androidx.compose.ui.geometry.Offset>(steps)
                        val pos = FloatArray(2)
                        for (i in 0 until steps) {
                            val d = len * i / steps
                            if (measure.getPosTan(d, pos, null)) {
                                pts.add(androidx.compose.ui.geometry.Offset(pos[0], pos[1]))
                            }
                        }
                        if (pts.size >= 3) out.add(pts)
                    }
                } while (measure.nextContour() && guard++ < 64)
            } finally {
                runCatching { measure.setPath(null, false) }
            }
            return out
        }

        /** Rectangular clip mask for a painted layer when the PDF clip is smaller than the layer. */
        private fun withClip(node: SceneNode): SceneNode {
            val clip = currentClipBounds() ?: return node
            val left = max(node.x, clip.left)
            val top = max(node.y, clip.top)
            val right = min(node.x + node.width, clip.right)
            val bottom = min(node.y + node.height, clip.bottom)
            if (right - left < 0.5f || bottom - top < 0.5f) return node
            val covers = left <= node.x + 0.01f && top <= node.y + 0.01f &&
                right >= node.x + node.width - 0.01f && bottom >= node.y + node.height - 0.01f
            if (covers) return node
            val lx = left - node.x
            val ty = top - node.y
            val rx = right - node.x
            val by = bottom - node.y
            fun a(x: Float, y: Float) = PathAnchor(VectorMath.uid("ai-c"), x, y, x, y, x, y, AnchorMode.CORNER)
            return node.copy(
                clip = NodeClip(
                    id = "ai-clip",
                    anchors = listOf(a(lx, ty), a(rx, ty), a(rx, by), a(lx, by)),
                    evenOdd = true
                )
            )
        }

        private fun paint(fill: Boolean, stroke: Boolean) {
            finishCurrent()
            if (contours.isEmpty()) return
            val fillColor = if (fill) fillHex(graphicsState.nonStrokingColor) else "transparent"
            val strokeColor = if (stroke) fillHex(graphicsState.strokingColor) else "transparent"
            val width = max(0.4f, graphicsState.lineWidth)
            if (contours.size > 1) {
                warnings += "A path with ${contours.size} subpaths was split into separate nodes; holes may fill."
            }
            contours.forEach { contour ->
                if (contour.anchors.size < 2) return@forEach
                pathCounter++
                val anchors = contour.anchors
                val maxX = anchors.maxOf { max(it.x, max(it.inX, it.outX)) }
                val minX = anchors.minOf { min(it.x, min(it.inX, it.outX)) }
                val maxY = anchors.maxOf { max(it.y, max(it.inY, it.outY)) }
                val minY = anchors.minOf { min(it.y, min(it.inY, it.outY)) }
                val node = VectorMath.normalizeNodeFromAnchors(
                    SceneNode(
                        id = VectorMath.uid("ai-path"),
                        name = if (contour.closed) "Illustrator Path $pathCounter" else "Illustrator Line $pathCounter",
                        type = NodeType.PATH,
                        x = 0f,
                        y = 0f,
                        width = max(1f, maxX - minX),
                        height = max(1f, maxY - minY),
                        fill = FillValue(if (fillColor == "transparent" && stroke) "#000000" else fillColor),
                        strokeHex = strokeColor,
                        strokeWidth = if (stroke) width else 0f,
                        anchors = anchors,
                        anchorsModified = true,
                        closed = contour.closed || fill,
                        opacity = 1f
                    )
                )
                val styled = if (fill && !stroke) {
                    node.copy(fill = FillValue(fillColor), strokeWidth = 0f)
                } else if (!fill && stroke) {
                    node.copy(fill = FillValue("transparent"), strokeHex = strokeColor)
                } else {
                    node
                }
                nodes += withClip(styled)
            }
            contours.clear()
            current = null
        }

        private fun currentClipBounds(): RectF? {
            activeClipBounds?.let { return RectF(it) }
            val bounds = runCatching { graphicsState.currentClippingPath.bounds }.getOrNull() ?: return null
            if (bounds.width() <= 0 || bounds.height() <= 0) return null
            val rect = RectF(bounds)
            if (rect.width() < 0.5f || rect.height() < 0.5f) return null
            return RectF(
                pageX(rect.left),
                pageY(rect.bottom),
                pageX(rect.right),
                pageY(rect.top)
            ).apply {
                // RectF must stay ordered after the Y flip.
                if (top > bottom) {
                    val oldTop = top
                    top = bottom
                    bottom = oldTop
                }
            }
        }

        private fun currentPathBounds(): RectF? {
            val collected = ArrayList<PathAnchor>(current?.anchors.orEmpty())
            contours.forEach { collected += it.anchors }
            if (collected.isEmpty()) return null
            val minX = collected.minOf { min(it.x, min(it.inX, it.outX)) }
            val maxX = collected.maxOf { max(it.x, max(it.inX, it.outX)) }
            val minY = collected.minOf { min(it.y, min(it.inY, it.outY)) }
            val maxY = collected.maxOf { max(it.y, max(it.inY, it.outY)) }
            if (maxX <= minX || maxY <= minY) return null
            return RectF(minX, minY, maxX, maxY)
        }

        private fun fillHex(color: PDColor?): String {
            if (color == null) return "#000000"
            val space = runCatching { color.colorSpace }.getOrNull() ?: return "#000000"
            val rgb = runCatching { space.toRGB(color.components) }.getOrNull() ?: return "#000000"
            return hex(rgb)
        }

        private fun hex(rgb: FloatArray): String {
            if (rgb.size < 3) return "#000000"
            fun channel(value: Float): String =
                (value.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0')
            return "#${channel(rgb[0])}${channel(rgb[1])}${channel(rgb[2])}".uppercase()
        }

        private fun finishCurrent() {
            val contour = current ?: return
            if (contour.anchors.size >= 2) contours += contour
            current = null
        }

        private fun anchor(point: PointF): PathAnchor = anchor(point.x, point.y)

        private fun anchor(x: Float, y: Float): PathAnchor {
            val px = pageX(x)
            val py = pageY(y)
            return PathAnchor(
                id = VectorMath.uid("ai-a"),
                x = px,
                y = py,
                inX = px,
                inY = py,
                outX = px,
                outY = py,
                mode = AnchorMode.CORNER
            )
        }

        private fun pageX(x: Float): Float = x - cropX

        private fun pageY(y: Float): Float = pageHeight - (y - cropY)

        private fun link(p0: PointF, p1: PointF, p3: PointF, p2: PointF): ImageLink {
            val points = listOf(p0, p1, p2, p3).map { PointF(pageX(it.x), pageY(it.y)) }
            val left = points.minOf { it.x }
            val top = points.minOf { it.y }
            val origin = PointF(pageX(p0.x), pageY(p0.y))
            val right = PointF(pageX(p1.x), pageY(p1.y))
            val up = PointF(pageX(p3.x), pageY(p3.y))
            return ImageLink(
                left = left,
                top = top,
                width = hypot(right.x - origin.x, right.y - origin.y),
                height = hypot(up.x - origin.x, up.y - origin.y),
                rotation = Math.toDegrees(
                    atan2(right.y - origin.y, right.x - origin.x).toDouble()
                ).toFloat()
            )
        }

        private data class Contour(
            val anchors: MutableList<PathAnchor> = mutableListOf(),
            var closed: Boolean = false
        )

        private data class ImageLink(
            val left: Float,
            val top: Float,
            val width: Float,
            val height: Float,
            val rotation: Float
        )
    }
}
