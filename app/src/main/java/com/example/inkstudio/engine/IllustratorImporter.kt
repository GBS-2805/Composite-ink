package com.example.inkstudio.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.inkstudio.data.ArtboardScene
import com.example.inkstudio.engine.imports.ImportReport
import com.example.inkstudio.engine.imports.ImportedArtwork
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import java.io.FileOutputStream

/**
 * Reads Illustrator's PDF-compatible drawing data and makes one native board
 * per PDF artboard. Paths stay editable; placed images stay image layers.
 */
object IllustratorImporter {

    fun import(
        context: Context,
        uri: Uri,
        displayName: String,
        existingArtboards: List<Artboard>,
        darkTheme: Boolean = true
    ): ImportedArtwork {
        val temp = copyToCache(context, uri)
        try {
            val header = temp.inputStream().use { input ->
                val bytes = ByteArray(5)
                val read = input.read(bytes)
                if (read > 0) String(bytes, 0, read, Charsets.US_ASCII) else ""
            }
            if (header != "%PDF-") {
                throw IllegalStateException(
                    "This Illustrator file has no PDF-compatible vector data. " +
                        "Re-save it with Create PDF Compatible File checked, or export an SVG."
                )
            }

            PDFBoxResourceLoader.init(context.applicationContext)
            val directory = File(context.filesDir, "images").apply { mkdirs() }
            var imageIndex = 0
            val parsed = IllustratorParser.parse(temp) { bitmap ->
                val output = File(directory, "ai-${System.currentTimeMillis()}-${imageIndex++}.png")
                try {
                    FileOutputStream(output).use { stream ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            output.delete()
                            return@parse null
                        }
                    }
                    Uri.fromFile(output).toString()
                } catch (_: Throwable) {
                    output.delete()
                    null
                }
            }

            var boards = existingArtboards
            val addedBoards = mutableListOf<Artboard>()
            parsed.pages.forEachIndexed { index, page ->
                val preset = Artboard(
                    id = VectorMath.uid("ai-board"),
                    name = artboardName(displayName, index),
                    width = page.width,
                    height = page.height,
                    backgroundHex = "#FFFFFF",
                    group = "Import",
                    tags = listOf("ai", "artboard")
                )
                val next = ArtboardScene.add(boards, preset, preset.id)
                val added = next.last()
                boards = next
                addedBoards += added
            }

            val nodes = mutableListOf<SceneNode>()
            parsed.pages.forEachIndexed { pageIndex, page ->
                val board = addedBoards[pageIndex]
                // Web parity: dark inks flip on the dark theme unless the art brings its own paper.
                val pageNodes = InkOnDark.flipImportedNodes(page.nodes, darkTheme)
                pageNodes.forEach { node ->
                    nodes += node.copy(
                        x = board.x + node.x,
                        y = board.y + node.y,
                        artboardId = board.id
                    )
                }
                page.images.forEachIndexed { imageIndexInPage, image ->
                    nodes += SceneNode(
                        id = VectorMath.uid("ai-img"),
                        name = "Placed Image ${imageIndexInPage + 1}",
                        type = NodeType.IMAGE,
                        x = board.x + image.x,
                        y = board.y + image.y,
                        width = image.width,
                        height = image.height,
                        rotation = image.rotation,
                        fill = FillValue("transparent"),
                        imageUri = image.uri,
                        imageFit = "fill",
                        artboardId = board.id
                    )
                }
            }

            val notes = mutableListOf<String>()
            notes += "${parsed.pages.size} artboard${if (parsed.pages.size == 1) "" else "s"} added to the right; " +
                "content is centred in each new board."
            notes += parsed.warnings
            if (parsed.pages.size > 1) {
                notes += "Use the board switcher to move between the AI artboards."
            }

            return ImportedArtwork(
                artboards = addedBoards,
                nodes = nodes,
                report = ImportReport(
                    fileName = displayName,
                    kind = "AI",
                    imported = nodes.size,
                    groups = 0,
                    notes = notes.distinct().take(12)
                )
            )
        } finally {
            temp.delete()
        }
    }

    private fun artboardName(displayName: String, index: Int): String {
        val stem = displayName.substringBeforeLast('.').trim().ifBlank { "Illustrator" }.take(36)
        return if (index == 0) "$stem artboard" else "$stem artboard ${index + 1}"
    }

    private fun copyToCache(context: Context, uri: Uri): File {
        val temp = File.createTempFile("ink-ai-", ".ai", context.cacheDir)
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
                ?: throw IllegalStateException("Could not open that Illustrator file.")
            return temp
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }
}
