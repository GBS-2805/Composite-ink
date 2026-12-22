package com.example.inkstudio.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.inkstudio.engine.AnimatedGifExporter
import com.example.inkstudio.engine.ExportArchive
import com.example.inkstudio.engine.ScenePngExporter
import com.example.inkstudio.engine.SceneVideoExporter
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Writes export files into the cache and hands their content:// URIs to the share sheet. */
object ExportFiles {

    fun directory(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }

    fun write(context: Context, name: String, bytes: ByteArray): File {
        val safe = name.replace(Regex("[^A-Za-z0-9._@-]"), "-")
        return File(directory(context), safe).apply { writeBytes(bytes) }
    }

    fun writeZip(context: Context, entries: List<ExportArchive.Entry>, name: String): File =
        write(context, name, ExportArchive.zip(entries))

    fun share(context: Context, files: List<File>, mime: String, title: String): Boolean {
        if (files.isEmpty()) return false
        return runCatching {
            val uris = files.map { file ->
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = mime
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList<Uri>(uris))
                }
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            intent.clipData = android.content.ClipData.newRawUri("Ink Studio export", uris.first())
            context.startActivity(Intent.createChooser(intent, title))
            true
        }.getOrDefault(false)
    }

    fun svgImages(
        context: Context,
        nodes: List<SceneNode>,
        artboard: Artboard
    ): Map<String, SvgExporter.SvgImage> {
        val result = HashMap<String, SvgExporter.SvgImage>()
        nodes.forEach { node ->
            val owner = node.artboardId.ifBlank { artboard.id }
            if (owner != artboard.id || node.type != NodeType.IMAGE) return@forEach
            val uriString = node.imageUri ?: return@forEach
            val uri = Uri.parse(uriString)
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull() ?: return@forEach
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
                ?.takeIf { it.startsWith("image/") }
                ?: if (uriString.lowercase().endsWith(".jpg") || uriString.lowercase().endsWith(".jpeg")) {
                    "image/jpeg"
                } else {
                    "image/png"
                }
            result[node.id] = SvgExporter.SvgImage(
                mimeType = mime,
                base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            )
        }
        return result
    }

    suspend fun pngFiles(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        scale: Int,
        includeBackground: Boolean,
        timeMs: Long,
        textMeasurer: androidx.compose.ui.text.TextMeasurer
    ): List<File> {
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associateWith { artboard -> ScenePngExporter.loadImages(context, nodes, artboard) }
        }
        val rendered = artboards.map { artboard ->
            ScenePngExporter.render(
                artboard = artboard,
                nodes = nodes,
                scale = scale,
                includeBackground = includeBackground,
                timeMs = timeMs,
                textMeasurer = textMeasurer,
                images = imagesByBoard[artboard].orEmpty()
            )
        }
        imagesByBoard.values.flatMap { it.values }.forEach { it.recycle() }
        return withContext(Dispatchers.IO) {
            rendered.map { write(context, it.name, it.bytes) }
        }
    }

    suspend fun posterFile(
        context: Context,
        artboard: Artboard,
        nodes: List<SceneNode>,
        themeDark: Boolean,
        timeMs: Long,
        textMeasurer: androidx.compose.ui.text.TextMeasurer,
        aspect: com.example.inkstudio.engine.LayoutMath.PosterAspect = com.example.inkstudio.engine.LayoutMath.PosterAspect.PORTRAIT_4_5,
        includeHud: Boolean = true
    ): File {
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val rendered = ScenePngExporter.renderPoster(
            artboard = artboard,
            nodes = nodes,
            themeDark = themeDark,
            timeMs = timeMs,
            textMeasurer = textMeasurer,
            images = images,
            aspect = aspect,
            includeHud = includeHud
        )
        images.values.forEach { it.recycle() }
        return withContext(Dispatchers.IO) { write(context, rendered.name, rendered.bytes) }
    }

    suspend fun svgFiles(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        includeBackground: Boolean,
        timeMs: Long
    ): List<Pair<File, String>> = withContext(Dispatchers.IO) {
        artboards.map { artboard ->
            val svg = SvgExporter.build(
                artboard = artboard,
                nodes = nodes,
                options = SvgExporter.Options(
                    includeBackground = includeBackground,
                    timeMs = timeMs,
                    images = svgImages(context, nodes, artboard)
                )
            )
            write(context, SvgExporter.fileName(artboard), svg.toByteArray(Charsets.UTF_8)) to svg
        }
    }

    suspend fun zipFiles(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        scale: Int,
        includeBackground: Boolean,
        timeMs: Long,
        textMeasurer: androidx.compose.ui.text.TextMeasurer
    ): File {
        val pngs = pngFiles(context, artboards, nodes, scale, includeBackground, timeMs, textMeasurer)
        val svgs = svgFiles(context, artboards, nodes, includeBackground, timeMs)
        val entries = withContext(Dispatchers.IO) {
            pngs.map { ExportArchive.Entry(it.name, it.readBytes()) } +
                svgs.map { ExportArchive.Entry(it.first.name, it.second.toByteArray(Charsets.UTF_8)) }
        }
        return withContext(Dispatchers.IO) {
            writeZip(context, entries, "inkstudio-all-boards.zip")
        }
    }

    suspend fun pdfFile(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        activeArtboardId: String,
        includeBackground: Boolean,
        themeDark: Boolean,
        timeMs: Long,
        textMeasurer: androidx.compose.ui.text.TextMeasurer,
        startFirst: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associate { board ->
                board.id to ScenePngExporter.loadImages(context, nodes, board)
            }
        }
        val target = File(directory(context), com.example.inkstudio.engine.MultiPagePdfExporter.fileName(artboards))
        try {
            com.example.inkstudio.engine.MultiPagePdfExporter.renderPdf(
                outputFile = target,
                artboards = artboards,
                nodes = nodes,
                includeBackground = includeBackground,
                timeMs = timeMs,
                textMeasurer = textMeasurer,
                imagesByBoard = imagesByBoard,
                activeArtboardId = activeArtboardId,
                startFirst = startFirst,
                themeDark = themeDark,
                onProgress = onProgress
            )
        } finally {
            imagesByBoard.values.flatMap { it.values }.forEach { it.recycle() }
        }
    }

    suspend fun mp4File(
        context: Context,
        artboard: Artboard,
        nodes: List<SceneNode>,
        durationMs: Long,
        themeDark: Boolean,
        textMeasurer: androidx.compose.ui.text.TextMeasurer,
        resolution: SceneVideoExporter.ExportResolution = SceneVideoExporter.ExportResolution.HD_720,
        fps: Int = 24,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val target = File(directory(context), SceneVideoExporter.fileName(artboard, resolution))
        try {
            SceneVideoExporter.renderMp4(
                outputFile = target,
                artboard = artboard,
                nodes = nodes,
                durationMs = durationMs,
                themeDark = themeDark,
                textMeasurer = textMeasurer,
                images = images,
                resolution = resolution,
                fps = fps,
                loopMode = loopMode,
                onProgress = onProgress
            )
        } finally {
            images.values.forEach { it.recycle() }
        }
    }

    suspend fun gifFile(
        context: Context,
        artboard: Artboard,
        nodes: List<SceneNode>,
        durationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        themeDark: Boolean,
        textMeasurer: androidx.compose.ui.text.TextMeasurer,
        fps: Int = 12,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val target = File(directory(context), AnimatedGifExporter.fileName(artboard))
        try {
            AnimatedGifExporter.renderGif(
                outputFile = target,
                artboard = artboard,
                nodes = nodes,
                durationMs = durationMs,
                loopMode = loopMode,
                themeDark = themeDark,
                textMeasurer = textMeasurer,
                images = images,
                fps = fps,
                onProgress = onProgress
            )
        } finally {
            images.values.forEach { it.recycle() }
        }
    }
}
