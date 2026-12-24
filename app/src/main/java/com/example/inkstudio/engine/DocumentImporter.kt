package com.example.inkstudio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.inkstudio.data.ImportLimits
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ImportedDocument(
    val uri: String,
    val width: Int,
    val height: Int,
    val source: String,
    val pages: Int
)

/**
 * Flat PDF page importer: the fallback when `PdfVectorImporter` finds no
 * extractable vectors on page 1. PDF-compatible Illustrator files go through
 * `IllustratorImporter`, and layered PSD files go through `PsdImporter`.
 *
 * If a PSD reaches this object by mistake, it is rejected instead of being
 * pretending to be a page image.
 */
object DocumentImporter {

    private const val MAX_PIXELS = 1400f
    private const val MAX_SCALE = 3f
    private const val PDF_HEADER = "%PDF-"

    fun import(context: Context, uri: Uri, displayName: String): ImportedDocument {
        val name = displayName.ifBlank { uri.lastPathSegment.orEmpty() }
        val lower = name.lowercase()

        if (lower.endsWith(".psd")) {
            throw IllegalStateException(
                "Android has no built-in PSD layer decoder. Export a PNG composite from Photoshop and import that instead."
            )
        }

        if (!lower.endsWith(".pdf") && !lower.endsWith(".ai")) {
            throw IllegalArgumentException("Choose a PDF, a PDF-compatible AI file, or a PSD file.")
        }

        val source = if (lower.endsWith(".ai")) "ai" else "pdf"
        val temp = copyToCache(context, uri, name)
        try {
            checkPdfHeader(temp, source)
            return renderFirstPage(context, temp, source)
        } finally {
            temp.delete()
        }
    }

    private fun copyToCache(context: Context, uri: Uri, displayName: String): File {
        val suffix = if (displayName.lowercase().endsWith(".ai")) ".ai" else ".pdf"
        val temp = File.createTempFile("ink-document-", suffix, context.cacheDir)
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open that document.")
            input.use { source ->
                FileOutputStream(temp).use { target ->
                    ImportLimits.copyWithLimit(source, target, ImportLimits.MAX_DOCUMENT_BYTES)
                }
            }
            return temp
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }

    private fun checkPdfHeader(file: File, source: String) {
        val header = ByteArray(PDF_HEADER.length)
        val read = FileInputStream(file).use { it.read(header) }
        val text = if (read > 0) String(header, 0, read, Charsets.US_ASCII) else ""
        if (text != PDF_HEADER) {
            if (source == "ai") {
                throw IllegalStateException(
                    "Only Illustrator files saved with PDF compatibility open here. Re-save the file with Create PDF Compatible File checked, or export an SVG."
                )
            }
            throw IllegalStateException("This file is not a valid PDF.")
        }
    }

    private fun renderFirstPage(context: Context, file: File, source: String): ImportedDocument {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        try {
            PdfRenderer(descriptor).use { renderer ->
                val pages = renderer.pageCount
                if (pages <= 0) throw IllegalStateException("This PDF has no pages.")

                renderer.openPage(0).use { page ->
                    val pageWidth = page.width.coerceAtLeast(1)
                    val pageHeight = page.height.coerceAtLeast(1)
                    val scale = min(
                        MAX_SCALE,
                        MAX_PIXELS / max(pageWidth, pageHeight).toFloat()
                    ).coerceAtLeast(0.01f)
                    val width = max(1, (pageWidth * scale).roundToInt())
                    val height = max(1, (pageHeight * scale).roundToInt())
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val directory = File(context.filesDir, "images").apply { mkdirs() }
                        val output = File(directory, "document-${System.currentTimeMillis()}.png")
                        FileOutputStream(output).use { stream ->
                            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                                output.delete()
                                throw IllegalStateException("Could not encode the document preview.")
                            }
                        }
                        return ImportedDocument(
                            uri = Uri.fromFile(output).toString(),
                            width = bitmap.width,
                            height = bitmap.height,
                            source = source,
                            pages = pages
                        )
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        } finally {
            descriptor.close()
        }
    }
}
