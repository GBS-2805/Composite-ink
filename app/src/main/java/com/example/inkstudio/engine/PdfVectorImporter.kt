package com.example.inkstudio.engine

import android.content.Context
import android.graphics.Path
import android.graphics.PointF
import android.net.Uri
import com.example.inkstudio.data.ArtboardScene
import com.example.inkstudio.engine.imports.ImportReport
import com.example.inkstudio.engine.imports.ImportedArtwork
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.contentstream.PDFGraphicsStreamEngine
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.graphics.color.PDColor
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * PDF vector import, ported from the web `vectorExtract.ts` rules.
 *
 * Page 1 painted paths become editable native PATH nodes on a new artboard.
 * Text runs, gradient fills and pattern fills are not extracted and are named
 * in the report. A PDF with no painted paths, or more than [SHAPE_CAP] painted
 * paths, returns a fallback reason so the caller opens the flat page-1 image.
 */
data class PdfVectorResult(
    val artwork: ImportedArtwork? = null,
    val fallbackReason: String? = null
)

object PdfVectorImporter {

    private const val SHAPE_CAP = 2500
    private const val PDF_HEADER = "%PDF-"

    fun import(
        context: Context,
        uri: Uri,
        displayName: String,
        existingArtboards: List<Artboard>,
        darkTheme: Boolean = true
    ): PdfVectorResult {
        val temp = copyToCache(context, uri)
        try {
            checkPdfHeader(temp)
            PDFBoxResourceLoader.init(context.applicationContext)
            val extracted = try {
                PDDocument.load(temp).use { document ->
                    if (document.numberOfPages <= 0) {
                        throw IllegalStateException("This PDF has no pages.")
                    }
                    val page = document.getPage(0)
                    val engine = VectorEngine(page)
                    var capped = false
                    try {
                        engine.processPage(page)
                    } catch (_: ShapeCapExceeded) {
                        capped = true
                    }
                    ExtractedPage(
                        nodes = engine.nodes,
                        skipped = engine.skipNotes(),
                        splitNotes = engine.splitNotes,
                        width = engine.pageWidth,
                        height = engine.pageHeight,
                        pages = document.numberOfPages,
                        rotation = page.rotation,
                        capped = capped
                    )
                }
            } catch (e: IllegalStateException) {
                throw e
            } catch (t: Throwable) {
                return PdfVectorResult(
                    fallbackReason = "Page 1 vector extraction failed: ${t.message ?: "could not read the drawing data"}."
                )
            }

            if (extracted.capped) {
                return PdfVectorResult(
                    fallbackReason = "Page 1 has more than $SHAPE_CAP vector shapes and is too dense to extract."
                )
            }
            if (extracted.nodes.isEmpty()) {
                val detail = if (extracted.skipped.isEmpty()) "" else
                    " (" + extracted.skipped.joinToString(", ") + ")"
                return PdfVectorResult(
                    fallbackReason = "No extractable vector shapes were found on page 1$detail."
                )
            }

            val preset = Artboard(
                id = VectorMath.uid("pdf-board"),
                name = artboardName(displayName),
                width = extracted.width,
                height = extracted.height,
                backgroundHex = "#FFFFFF",
                group = "Import",
                tags = listOf("pdf", "artboard")
            )
            val boards = ArtboardScene.add(existingArtboards, preset, preset.id)
            val added = boards.last()
            // Web parity: dark inks flip on the dark theme unless the art brings its own paper.
            val flippedNodes = InkOnDark.flipImportedNodes(extracted.nodes, darkTheme)
            val nodes = flippedNodes.map { node ->
                node.copy(x = added.x + node.x, y = added.y + node.y, artboardId = added.id)
            }

            val notes = mutableListOf<String>()
            notes += "Page 1 vector shapes opened on new artboard \"${added.name}\"."
            if (extracted.pages > 1) {
                notes += "Only page 1 is imported as vectors; this PDF has ${extracted.pages} pages."
            }
            if (extracted.skipped.isNotEmpty()) {
                notes += "Skipped ${extracted.skipped.joinToString(", ")}."
            }
            notes += extracted.splitNotes
            if (extracted.rotation != 0) {
                notes += "Page rotation ${extracted.rotation}° was not applied."
            }
            return PdfVectorResult(
                artwork = ImportedArtwork(
                    artboards = listOf(added),
                    nodes = nodes,
                    report = ImportReport(
                        fileName = displayName,
                        kind = "PDF",
                        imported = nodes.size,
                        notes = notes.distinct().take(12)
                    )
                )
            )
        } finally {
            temp.delete()
        }
    }

    private data class ExtractedPage(
        val nodes: List<SceneNode>,
        val skipped: List<String>,
        val splitNotes: List<String>,
        val width: Float,
        val height: Float,
        val pages: Int,
        val rotation: Int,
        val capped: Boolean
    )

    private class ShapeCapExceeded : RuntimeException()

    private class VectorEngine(page: PDPage) : PDFGraphicsStreamEngine(page) {
        val nodes = mutableListOf<SceneNode>()
        val splitNotes = mutableListOf<String>()
        val pageWidth: Float
        val pageHeight: Float

        private val cropX = page.cropBox.lowerLeftX
        private val cropY = page.cropBox.lowerLeftY
        private val skipped = LinkedHashSet<String>()
        private val splitSeen = LinkedHashSet<String>()
        private val contours = mutableListOf<Contour>()
        private var current: Contour? = null
        private var pathCounter = 0
        private var paintedShapes = 0
        private var textRuns = 0
        private var lastFill: String? = null
        private var lastStroke: String? = null

        init {
            val crop = page.cropBox
            pageWidth = max(1f, crop.width)
            pageHeight = max(1f, crop.height)
        }

        fun skipNotes(): List<String> {
            val notes = mutableListOf<String>()
            if (textRuns > 0) notes += "text ($textRuns run${if (textRuns > 1) "s" else ""})"
            notes += skipped
            return notes
        }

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
            // The web vector pass ignores placed images; if no paths are painted
            // the caller falls back to the flat page-1 image.
        }

        override fun clip(windingRule: Path.FillType) {
            // Clip paths do not paint shapes. The stream's endPath clears them.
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
                id = VectorMath.uid("pdf-a"),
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
            paint(fill = false, stroke = true)
        }

        override fun fillPath(windingRule: Path.FillType) {
            paint(fill = true, stroke = false)
        }

        override fun fillAndStrokePath(windingRule: Path.FillType) {
            paint(fill = true, stroke = true)
        }

        override fun shadingFill(shadingName: COSName) {
            skipped.add("gradient fills")
            endPath()
        }

        override fun showText(bytes: ByteArray) {
            textRuns++
            super.showText(bytes)
        }

        private fun paint(fill: Boolean, stroke: Boolean) {
            finishCurrent()
            if (contours.isEmpty()) return
            paintedShapes++
            if (paintedShapes > SHAPE_CAP) throw ShapeCapExceeded()

            val all = contours.toList()
            contours.clear()

            val fillColor = if (fill) {
                resolveColor(graphicsState.nonStrokingColor, lastFill).also { lastFill = it }
            } else null
            val strokeColor = if (stroke) {
                resolveColor(graphicsState.strokingColor, lastStroke).also { lastStroke = it }
            } else null

            val matrix = graphicsState.currentTransformationMatrix
            val determinant = matrix.getValue(0, 0) * matrix.getValue(1, 1) -
                matrix.getValue(0, 1) * matrix.getValue(1, 0)
            val scale = sqrt(abs(determinant).toDouble()).toFloat()
            val strokeWidth = max(0.5f, max(0f, graphicsState.lineWidth) * scale)

            val valid = all.filter { it.anchors.size >= 2 }
            if (valid.size > 1) {
                val note = "A path with ${valid.size} subpaths was split into ${valid.size} nodes; holes may fill."
                if (splitSeen.add(note)) splitNotes += note
            }

            valid.forEach { contour ->
                val anchors = contour.anchors
                val maxX = anchors.maxOf { max(it.x, max(it.inX, it.outX)) }
                val minX = anchors.minOf { min(it.x, min(it.inX, it.outX)) }
                val maxY = anchors.maxOf { max(it.y, max(it.inY, it.outY)) }
                val minY = anchors.minOf { min(it.y, min(it.inY, it.outY)) }
                val closed = contour.closed || fill
                val hasFill = fill && fillColor != null
                val hasStroke = stroke && strokeColor != null
                pathCounter++
                val node = VectorMath.normalizeNodeFromAnchors(
                    SceneNode(
                        id = VectorMath.uid("pdf-path"),
                        name = if (closed) "PDF Path $pathCounter" else "PDF Line $pathCounter",
                        type = NodeType.PATH,
                        x = 0f,
                        y = 0f,
                        width = max(1f, maxX - minX),
                        height = max(1f, maxY - minY),
                        fill = FillValue(if (hasFill) fillColor!! else "transparent"),
                        strokeHex = if (hasStroke) strokeColor!! else "transparent",
                        strokeWidth = if (hasStroke) strokeWidth else 0f,
                        anchors = anchors,
                        anchorsModified = true,
                        closed = closed,
                        opacity = 1f
                    )
                )
                nodes += node
            }
        }

        private fun resolveColor(color: PDColor?, fallback: String?): String? {
            if (color == null) return fallback
            if (color.isPattern) {
                skipped.add("pattern fills")
                return null
            }
            val space = runCatching { color.colorSpace }.getOrNull() ?: return fallback
            val rgb = runCatching { space.toRGB(color.components) }.getOrNull() ?: return fallback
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
                id = VectorMath.uid("pdf-a"),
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

        private data class Contour(
            val anchors: MutableList<PathAnchor> = mutableListOf(),
            var closed: Boolean = false
        )
    }

    private fun artboardName(displayName: String): String {
        val stem = displayName.substringBeforeLast('.').trim().ifBlank { "PDF" }.take(36)
        return "$stem artboard"
    }

    private fun copyToCache(context: Context, uri: Uri): File {
        val temp = File.createTempFile("ink-pdf-", ".pdf", context.cacheDir)
        try {
            context.contentResolver.openInputStream(uri)
                ?.use { input ->
                    FileOutputStream(temp).use { output ->
                        com.example.inkstudio.data.ImportLimits.copyWithLimit(
                            input,
                            output,
                            com.example.inkstudio.data.ImportLimits.MAX_DOCUMENT_BYTES
                        )
                    }
                }
                ?: throw IllegalStateException("Could not open that PDF file.")
            return temp
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }

    private fun checkPdfHeader(file: File) {
        val header = ByteArray(PDF_HEADER.length)
        val read = FileInputStream(file).use { it.read(header) }
        val text = if (read > 0) String(header, 0, read, Charsets.US_ASCII) else ""
        if (text != PDF_HEADER) {
            throw IllegalStateException("This file is not a valid PDF.")
        }
    }
}
