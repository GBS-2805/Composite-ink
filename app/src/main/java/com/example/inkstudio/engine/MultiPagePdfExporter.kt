package com.example.inkstudio.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.text.TextMeasurer
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.SceneNode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Multi-page PDF exporter using Android's built-in PdfDocument API.
 * Each artboard renders onto its own sized PDF page in crisp 2x quality
 * by reusing ScenePngExporter so vector paths, text, gradients, and device frames match exactly.
 */
object MultiPagePdfExporter {

    data class PageSizePt(val widthPt: Int, val heightPt: Int)

    fun fileName(artboards: List<Artboard>): String {
        val base = if (artboards.size == 1) {
            artboards.first().name.ifBlank { "board" }
        } else {
            "inkstudio-${artboards.size}-boards"
        }
        val slug = base.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "boards" }
        return "$slug.pdf"
    }

    /**
     * Orders artboards so the prototype start board (or active board if none marked)
     * appears first when [startFirst] is enabled, preserving relative order otherwise.
     */
    fun orderedArtboards(
        artboards: List<Artboard>,
        activeArtboardId: String,
        startFirst: Boolean = true
    ): List<Artboard> {
        if (artboards.size <= 1 || !startFirst) return artboards
        val startId = PrototypeMath.resolveStartBoardId(artboards, activeArtboardId)
        val first = artboards.firstOrNull { it.id == startId } ?: return artboards
        return listOf(first) + artboards.filter { it.id != first.id }
    }

    /**
     * Computes integer PDF point dimensions matching artboard aspect ratio,
     * clamped inside [minDimPt]..[maxDimPt] so every viewer handles the page smoothly.
     */
    fun pageDimensionsPt(
        artboard: Artboard,
        maxDimPt: Int = 1440,
        minDimPt: Int = 120
    ): PageSizePt {
        val w = artboard.width.coerceAtLeast(1f)
        val h = artboard.height.coerceAtLeast(1f)
        val largest = max(w, h)
        val scale = when {
            largest > maxDimPt -> maxDimPt / largest
            largest < minDimPt -> minDimPt / largest
            else -> 1f
        }
        return PageSizePt(
            widthPt = (w * scale).roundToInt().coerceIn(72, maxDimPt),
            heightPt = (h * scale).roundToInt().coerceIn(72, maxDimPt)
        )
    }

    fun renderPdf(
        outputFile: File,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        includeBackground: Boolean,
        timeMs: Long,
        textMeasurer: TextMeasurer,
        imagesByBoard: Map<String, Map<String, Bitmap>>,
        htmlPreviews: Map<String, Bitmap> = emptyMap(),
        activeArtboardId: String = artboards.firstOrNull()?.id.orEmpty(),
        startFirst: Boolean = true,
        themeDark: Boolean = false,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = runCatching {
        require(artboards.isNotEmpty()) { "No artboards to export" }
        val ordered = orderedArtboards(artboards, activeArtboardId, startFirst)
        val doc = PdfDocument()
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        try {
            ordered.forEachIndexed { index, board ->
                val pageDims = pageDimensionsPt(board)
                val info = PdfDocument.PageInfo.Builder(pageDims.widthPt, pageDims.heightPt, index + 1).create()
                val page = doc.startPage(info)
                val canvas: Canvas = page.canvas
                try {
                    if (includeBackground && (board.backgroundHex.isBlank() || board.backgroundHex.equals("transparent", true))) {
                        canvas.drawColor(if (themeDark) Color.parseColor("#18181B") else Color.WHITE)
                    }
                    val rendered = ScenePngExporter.render(
                        artboard = board,
                        nodes = nodes,
                        scale = 2,
                        includeBackground = includeBackground,
                        timeMs = timeMs,
                        textMeasurer = textMeasurer,
                        images = imagesByBoard[board.id].orEmpty(),
                        htmlPreviews = htmlPreviews
                    )
                    val bmp = BitmapFactory.decodeByteArray(rendered.bytes, 0, rendered.bytes.size)
                    if (bmp != null) {
                        try {
                            val src = Rect(0, 0, bmp.width, bmp.height)
                            val dst = Rect(0, 0, pageDims.widthPt, pageDims.heightPt)
                            canvas.drawBitmap(bmp, src, dst, paint)
                        } finally {
                            bmp.recycle()
                        }
                    }
                } finally {
                    doc.finishPage(page)
                }
                onProgress((index + 1).toFloat() / ordered.size.toFloat())
            }
            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { fos ->
                doc.writeTo(fos)
            }
            outputFile
        } finally {
            doc.close()
        }
    }
}
