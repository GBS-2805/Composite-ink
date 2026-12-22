package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard

/**
 * AI export (Stage 10a): Illustrator opens PDF-compatible `.ai` files, so this
 * export reuses [MultiPagePdfExporter.renderPdf] and saves the same PDF content
 * with an `.ai` name. It does not write native Illustrator objects.
 */
object AiExporter {

    fun fileName(artboards: List<Artboard>): String =
        MultiPagePdfExporter.fileName(artboards).removeSuffix(".pdf") + ".ai"

    fun isPdfCompatible(bytes: ByteArray): Boolean =
        bytes.size >= 5 && String(bytes, 0, 5, Charsets.US_ASCII) == "%PDF-"

    /** Counts page objects (`/Type /Page`, never `/Pages`) in PDF bytes. */
    fun pageCount(bytes: ByteArray): Int {
        val text = String(bytes, Charsets.ISO_8859_1)
        return Regex("/Type\\s*/Page(?![sA-Za-z])").findAll(text).count()
    }
}
