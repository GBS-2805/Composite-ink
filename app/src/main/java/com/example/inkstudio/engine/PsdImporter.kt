package com.example.inkstudio.engine

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.inkstudio.engine.imports.ImportReport
import com.example.inkstudio.engine.imports.ImportedArtwork
import com.example.inkstudio.engine.psd.PsdDocument
import com.example.inkstudio.engine.psd.PsdParser
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Turns a parsed PSD into real image nodes inside a Photoshop group tree.
 * The PSD canvas is centred on the active board and only scaled down when it
 * does not fit; layer positions stay relative to each other.
 */
object PsdImporter {

    fun import(
        context: Context,
        uri: Uri,
        displayName: String,
        target: Artboard,
        darkTheme: Boolean = true
    ): ImportedArtwork {
        val temp = copyToCache(context, uri)
        try {
            val document = PsdParser.parse(temp)
            val directory = File(context.filesDir, "images").apply { mkdirs() }
            val scale = min(
                1f,
                min(
                    target.width * 0.88f / document.width.coerceAtLeast(1),
                    target.height * 0.88f / document.height.coerceAtLeast(1)
                )
            ).coerceAtLeast(0.02f)
            val offsetX = target.x + (target.width - document.width * scale) / 2f
            val offsetY = target.y + (target.height - document.height * scale) / 2f
            val groupPrefix = VectorMath.uid("psd-group")
            val groupIds = document.groups.associate { it.id to "$groupPrefix-${it.id}" }
            val groupsById = document.groups.associateBy { it.id }
            fun groupIsVisible(groupId: String?): Boolean {
                var current = groupId
                val seen = HashSet<String>()
                while (current != null && seen.add(current)) {
                    val group = groupsById[current] ?: break
                    if (!group.visible) return false
                    current = group.parentId
                }
                return true
            }
            val nodes = ArrayList<SceneNode>(document.layers.size)
            document.layers.forEachIndexed { index, layer ->
                val width = (layer.width * scale).coerceAtLeast(1f)
                val height = (layer.height * scale).coerceAtLeast(1f)
                val bitmap = Bitmap.createBitmap(layer.argb, layer.width, layer.height, Bitmap.Config.ARGB_8888)
                val output = File(directory, "psd-${System.currentTimeMillis()}-$index.png")
                try {
                    FileOutputStream(output).use { stream ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            throw IllegalStateException("Could not encode the PSD layer \"${layer.name}\".")
                        }
                    }
                } finally {
                    bitmap.recycle()
                }
                nodes += SceneNode(
                    id = "psd-node-${System.currentTimeMillis()}-$index",
                    name = layer.name,
                    type = NodeType.IMAGE,
                    x = offsetX + layer.left * scale,
                    y = offsetY + layer.top * scale,
                    width = width,
                    height = height,
                    fill = FillValue("transparent"),
                    opacity = layer.opacity,
                    blendMode = layer.blendMode,
                    visible = layer.visible && groupIsVisible(layer.groupId),
                    imageUri = Uri.fromFile(output).toString(),
                    imageFit = "fill",
                    artboardId = target.id,
                    groupId = layer.groupId?.let { groupIds[it] }
                )
            }

            // Web parity: the dark-ink flip is gated by the same paper check and
            // skips image nodes, so raster PSD layers keep their pixels.
            val flip = darkTheme && !bringsPaper(document)
            val outNodes = if (flip) nodes.map { InkOnDark.flipNodeInk(it, true) } else nodes

            val groups = document.groups.map {
                LayerGroup(
                    id = groupIds.getValue(it.id),
                    name = it.name,
                    parentGroupId = it.parentId?.let { parent -> groupIds[parent] },
                    collapsed = false
                )
            }

            val notes = buildNotes(document)
            return ImportedArtwork(
                nodes = outNodes,
                groups = com.example.inkstudio.data.LayerTree.pruneGroups(groups, outNodes),
                report = ImportReport(
                    fileName = displayName,
                    kind = "PSD",
                    imported = outNodes.size,
                    skipped = document.skipped.size,
                    groups = groups.size,
                    notes = notes
                )
            )
        } finally {
            temp.delete()
        }
    }

    /** Mirrors the web `rawCoversDoc`: a visible full-document non-text layer brings its own paper. */
    private fun bringsPaper(document: PsdDocument): Boolean {
        val width = document.width.toFloat()
        val height = document.height.toFloat()
        if (width <= 0f || height <= 0f) return false
        return document.layers.any { layer ->
            if (!layer.visible || layer.opacity < 0.9f || layer.textRasterised) return@any false
            val left = layer.left.toFloat()
            val top = layer.top.toFloat()
            val right = left + layer.width
            val bottom = top + layer.height
            left <= width * 0.02f && top <= height * 0.02f &&
                right >= width * 0.98f && bottom >= height * 0.98f
        }
    }

    private fun buildNotes(document: PsdDocument): List<String> {
        val notes = mutableListOf<String>()
        notes += "${document.width} x ${document.height} PSD. Each readable layer is an image node."
        notes += document.warnings
        document.skipped.take(8).forEach {
            notes += "Skipped \"${it.name}\": ${it.reason}."
        }
        if (document.skipped.size > 8) {
            notes += "${document.skipped.size - 8} more layers were skipped."
        }
        val textCount = document.layers.count { it.textRasterised }
        if (textCount > 0) {
            notes += "$textCount text layer${if (textCount == 1) "" else "s"} stayed rasterised; edit the text in Photoshop."
        }
        return notes.distinct().take(14)
    }

    private fun copyToCache(context: Context, uri: Uri): File {
        val temp = File.createTempFile("ink-psd-", ".psd", context.cacheDir)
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
                ?: throw IllegalStateException("Could not open that PSD file.")
            return temp
        } catch (t: Throwable) {
            temp.delete()
            throw t
        }
    }
}
