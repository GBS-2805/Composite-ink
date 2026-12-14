package com.example.inkstudio.engine

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.tom_roush.pdfbox.contentstream.PDFGraphicsStreamEngine
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShading
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType2
import com.tom_roush.pdfbox.pdmodel.graphics.shading.PDShadingType3
import java.io.File
import java.io.IOException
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
                val fonts = runCatching { page.resources.fontNames.toList() }.getOrDefault(emptyList())
                if (fonts.isNotEmpty()) {
                    warnings += "Live PDF text was left out; outline the text in Illustrator or export an SVG to keep it."
                }
                if (engine.clipSeen) {
                    warnings += "A clipping path was read, but native editable shapes do not keep a clip mask yet."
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
            // Android's editable path model has no clip mask on a scene node yet,
            // but shading fills still need the clip rectangle as their paint area.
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
            if (shading !is PDShadingType2) {
                warnings += if (shading is PDShadingType3) {
                    "A radial gradient was skipped; native can store axial gradients only."
                } else {
                    "A non-axial gradient type was skipped; native can store axial gradients only."
                }
                return
            }
            val colorSpace = runCatching { shading.colorSpace }.getOrNull()
            val function = runCatching { shading.function }.getOrNull()
            if (colorSpace == null || function == null) {
                warnings += "A gradient without usable colour stops was skipped."
                return
            }
            val coords = runCatching { shading.coords.toFloatArray() }.getOrNull()
            if (coords == null || coords.size < 4) {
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
            val dx = end.x - start.x
            val dy = -(end.y - start.y)
            val angle = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
            gradientCounter++
            nodes += SceneNode(
                id = VectorMath.uid("ai-grad"),
                name = "Gradient $gradientCounter",
                type = NodeType.RECT,
                x = bounds.left,
                y = bounds.top,
                width = max(1f, bounds.width()),
                height = max(1f, bounds.height()),
                fill = FillValue(
                    solidHex = stops.first().colorHex,
                    gradient = LinearGradientFill(angle = angle, stops = stops)
                ),
                blendMode = BlendModeType.NORMAL
            )
            endPath()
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
                nodes += if (fill && !stroke) {
                    node.copy(fill = FillValue(fillColor), strokeWidth = 0f)
                } else if (!fill && stroke) {
                    node.copy(fill = FillValue("transparent"), strokeHex = strokeColor)
                } else {
                    node
                }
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
