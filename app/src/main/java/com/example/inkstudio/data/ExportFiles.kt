package com.example.inkstudio.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.example.inkstudio.engine.AiExporter
import com.example.inkstudio.engine.AnimatedGifExporter
import com.example.inkstudio.engine.ExportArchive
import com.example.inkstudio.engine.ExportLayout
import com.example.inkstudio.engine.ExportNames
import com.example.inkstudio.engine.FontFiles
import com.example.inkstudio.engine.MultiPagePdfExporter
import com.example.inkstudio.engine.OutputPlan
import com.example.inkstudio.engine.PdfVectorExporter
import com.example.inkstudio.engine.ScenePngExporter
import com.example.inkstudio.engine.psd.PsdWriter
import com.example.inkstudio.engine.SceneVideoExporter
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SceneOutputs
import com.example.inkstudio.ui.studio.BlockPreviewEngine
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.studio.blockEngineConfigJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Writes export files into the cache and hands their content:// URIs to the share sheet. */
object ExportFiles {

    fun directory(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }

    /**
     * A text measurer that belongs to one export run only. Exports draw on their own thread,
     * so they never use the measurer of the open sheet. The layout cache is off (cacheSize = 0)
     * because the cache is not thread-safe and would let one render pick up another's text.
     */
    private fun exportTextMeasurer(fontResolver: FontFamily.Resolver): TextMeasurer =
        TextMeasurer(fontResolver, Density(1f, 1f), LayoutDirection.Ltr, cacheSize = 0)

    /**
     * Pictures of the live HTML blocks on the board, keyed by node id. Each picture is a fresh
     * capture of the block page laid out like the live surface, at the node's size. If a capture
     * fails, the stored catalogue preview stands in so the block still shows in the export.
     */
    suspend fun blockPreviews(context: Context, nodes: List<SceneNode>): Map<String, Bitmap> {
        val live = nodes.filter {
            it.visible && !it.htmlBlockId.isNullOrBlank() && it.pieceClip == null &&
                it.width >= 2f && it.height >= 2f
        }
        if (live.isEmpty()) return emptyMap()
        val result = HashMap<String, Bitmap>()
        val iconPaths by lazy { WebIcons.iconPaths(context) }
        var stored: Map<String, Bitmap>? = null
        live.forEach { node ->
            val record = HtmlBlockCatalogue.find(context, node.htmlBlockId.orEmpty())
            val shot = record?.let { rec ->
                val colorVars = BenchoSettings.cssVars(BenchoSettings.spec(context, node.benchoBlock), node.blockColors)
                val config = blockEngineConfigJson(
                    node.id, node.pieceIds, node.atomEdits, colorVars, iconPaths
                )
                BlockPreviewEngine.captureForExport(
                    context = context,
                    record = rec,
                    configJson = config,
                    nodeWidth = node.width,
                    nodeHeight = node.height
                )
            }
            val bitmap = shot ?: run {
                if (stored == null) stored = storedBlockPreviews(context, live)
                node.htmlBlockId?.let { stored?.get(it) }
            }
            if (bitmap != null) result[node.id] = bitmap
        }
        return result
    }

    /** Stored catalogue previews (memory first, then disk), keyed by block id. */
    private suspend fun storedBlockPreviews(context: Context, nodes: List<SceneNode>): Map<String, Bitmap> {
        val ids = nodes.mapNotNull { it.htmlBlockId?.takeIf { id -> id.isNotBlank() } }.distinct()
        if (ids.isEmpty()) return emptyMap()
        val result = HashMap<String, Bitmap>()
        val memory = BlockPreviewStore.images
        ids.forEach { id ->
            runCatching { memory[id]?.asAndroidBitmap() }.getOrNull()?.let { result[id] = it }
        }
        val missing = ids.filter { it !in result }
        if (missing.isEmpty()) return result
        return withContext(Dispatchers.IO) {
            missing.forEach { id ->
                val file = HtmlBlockCatalogue.previewFile(context, id)
                if (!file.exists()) return@forEach
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }
                    .getOrNull()?.let { result[id] = it }
            }
            result
        }
    }

    /** Embeds each live block picture into the SVG under its node id. */
    private fun svgBlockImages(
        previews: Map<String, Bitmap>,
        nodes: List<SceneNode>,
        artboard: Artboard
    ): Map<String, SvgExporter.SvgImage> {
        if (previews.isEmpty()) return emptyMap()
        val result = HashMap<String, SvgExporter.SvgImage>()
        nodes.forEach { node ->
            val owner = node.artboardId.ifBlank { artboard.id }
            if (owner != artboard.id || !node.visible) return@forEach
            if (node.htmlBlockId.isNullOrBlank() || node.pieceClip != null) return@forEach
            val bitmap = previews[node.id] ?: return@forEach
            val png = runCatching {
                val out = java.io.ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }.getOrNull() ?: return@forEach
            result[node.id] = SvgExporter.SvgImage("image/png", Base64.encodeToString(png, Base64.NO_WRAP))
        }
        return result
    }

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
            context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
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
            // Phase H2 items 16 and 17: crop, straighten, adjustments and effects are baked into the embedded picture.
            val fxActive = (node.crop?.isIdentity == false) || (node.adjust?.isNeutral == false) || (node.fx?.isActive == true)
            if (fxActive) {
                val processed = runCatching {
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                    val out = com.example.inkstudio.engine.PhotoFx.apply(bmp, node)
                    java.io.ByteArrayOutputStream().use { stream ->
                        out.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                        stream.toByteArray()
                    }
                }.getOrNull()
                if (processed != null) {
                    result[node.id] = SvgExporter.SvgImage("image/png", Base64.encodeToString(processed, Base64.NO_WRAP))
                    return@forEach
                }
            }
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
        fontResolver: FontFamily.Resolver,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): List<File> {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val renderScale = scaleAfterShrink(scale, OutputPlan.stillExportShrink(outputs, sceneDurationMs))
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associateWith { artboard -> ScenePngExporter.loadImages(context, nodes, artboard) }
        }
        val rendered = artboards.map { artboard ->
            ScenePngExporter.render(
                artboard = artboard,
                nodes = nodes,
                scale = renderScale,
                includeBackground = includeBackground,
                timeMs = resolvedTimeMs,
                textMeasurer = textMeasurer,
                images = imagesByBoard[artboard].orEmpty(),
                htmlPreviews = htmlPreviews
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
        fontResolver: FontFamily.Resolver,
        aspect: com.example.inkstudio.engine.LayoutMath.PosterAspect = com.example.inkstudio.engine.LayoutMath.PosterAspect.PORTRAIT_4_5,
        includeHud: Boolean = true,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): File {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val shrink = OutputPlan.stillExportShrink(outputs, sceneDurationMs)
        return renderPosterFile(
            context, artboard, nodes, themeDark, resolvedTimeMs, fontResolver, aspect, includeHud, shrink
        )
    }

    /** Poster preview from the `preview` block; defaults keep the old 3000 ms poster. */
    suspend fun previewPosterFile(
        context: Context,
        artboard: Artboard,
        nodes: List<SceneNode>,
        themeDark: Boolean,
        fontResolver: FontFamily.Resolver,
        aspect: com.example.inkstudio.engine.LayoutMath.PosterAspect = com.example.inkstudio.engine.LayoutMath.PosterAspect.PORTRAIT_4_5,
        includeHud: Boolean = true,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L,
        legacyTimeMs: Long = 3000L
    ): File {
        val plan = OutputPlan.forPreview(outputs, sceneDurationMs)
        val resolvedTimeMs = if (plan.legacyDefaults) legacyTimeMs else plan.startMs
        val shrink = if (plan.legacyDefaults) 1 else plan.shrink
        return renderPosterFile(
            context, artboard, nodes, themeDark, resolvedTimeMs, fontResolver, aspect, includeHud, shrink
        )
    }

    private fun scaleAfterShrink(scale: Int, shrink: Int): Int =
        if (shrink <= 1) scale else (scale / shrink).coerceAtLeast(1)

    private suspend fun renderPosterFile(
        context: Context,
        artboard: Artboard,
        nodes: List<SceneNode>,
        themeDark: Boolean,
        timeMs: Long,
        fontResolver: FontFamily.Resolver,
        aspect: com.example.inkstudio.engine.LayoutMath.PosterAspect,
        includeHud: Boolean,
        shrink: Int
    ): File {
        val textMeasurer = exportTextMeasurer(fontResolver)
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val rendered = ScenePngExporter.renderPoster(
            artboard = artboard,
            nodes = nodes,
            themeDark = themeDark,
            timeMs = timeMs,
            textMeasurer = textMeasurer,
            images = images,
            aspect = aspect,
            includeHud = includeHud,
            shrink = shrink
        )
        images.values.forEach { it.recycle() }
        return withContext(Dispatchers.IO) { write(context, rendered.name, rendered.bytes) }
    }

    suspend fun svgFiles(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        includeBackground: Boolean,
        timeMs: Long,
        allArtboards: List<Artboard> = emptyList(),
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): List<Pair<File, String>> = withContext(Dispatchers.IO) {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val htmlPreviews = blockPreviews(context, nodes)
        // Phase G5: page numbers and master objects come from the whole document.
        val docs = allArtboards.ifEmpty { artboards }
        artboards.map { artboard ->
            val svg = SvgExporter.build(
                artboard = artboard,
                nodes = nodes,
                options = SvgExporter.Options(
                    includeBackground = includeBackground,
                    timeMs = resolvedTimeMs,
                    images = svgImages(context, nodes, artboard) + svgBlockImages(htmlPreviews, nodes, artboard),
                    artboards = docs,
                    pageNumber = docs.indexOfFirst { it.id == artboard.id } + 1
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
        fontResolver: FontFamily.Resolver,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): File {
        val pngs = pngFiles(
            context, artboards, nodes, scale, includeBackground, timeMs, fontResolver,
            outputs = outputs, sceneDurationMs = sceneDurationMs
        )
        val svgs = svgFiles(
            context, artboards, nodes, includeBackground, timeMs,
            outputs = outputs, sceneDurationMs = sceneDurationMs
        )
        val entries = withContext(Dispatchers.IO) {
            val output = (pngs.map { ExportArchive.Entry(it.name, it.readBytes()) } +
                svgs.map { ExportArchive.Entry(it.first.name, it.second.toByteArray(Charsets.UTF_8)) }).toMutableList()
            output.addAll(mediaZipEntries(context, artboards, nodes))
            output
        }
        val zipName = if (artboards.size == 1) {
            ExportNames.slug(artboards.first().name) + "-board.zip"
        } else {
            "inkstudio-all-boards.zip"
        }
        return withContext(Dispatchers.IO) {
            writeZip(context, entries, zipName)
        }
    }

    /** Job 101: placed images of the exported boards in one flat media folder with unique names. */
    internal fun mediaZipEntries(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>
    ): List<ExportArchive.Entry> {
        val exportedBoardIds = artboards.map { it.id }.toSet()
        val firstBoardId = artboards.firstOrNull()?.id.orEmpty()
        val sources = nodes.filter { node ->
            node.type == NodeType.IMAGE && !node.imageUri.isNullOrBlank() &&
                (node.master || node.artboardId.ifBlank { firstBoardId } in exportedBoardIds)
        }.map { node ->
            val uri = node.imageUri
            FlatMediaFolder.Source(
                id = node.assetSourceId ?: uri ?: node.id,
                fileName = AssetLinks.fileName(node),
                bytes = readMediaBytes(context, uri)
            )
        }
        val media = FlatMediaFolder.collect(
            sources = sources,
            policy = FlatMediaFolder.MissingPolicy.SKIP_MISSING
        )
        return media.entries.map { ExportArchive.Entry("media/${it.fileName}", it.bytes) }
    }

    private fun readMediaBytes(context: Context, uriString: String?): ByteArray? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uri.scheme == null) {
                File(uri.path ?: uriString).takeIf { it.isFile }?.readBytes()
            } else {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
    }

    /** Stage 9c: one SVG file that holds every board in its own `<g id="board-<slug>">` group. */
    suspend fun svgAllFile(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        activeArtboardId: String,
        includeBackground: Boolean,
        timeMs: Long,
        scale: Int = 1,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): Pair<File, String> = withContext(Dispatchers.IO) {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val htmlPreviews = blockPreviews(context, nodes)
        val imagesByBoard = artboards.associate { board ->
            board.id to (svgImages(context, nodes, board) + svgBlockImages(htmlPreviews, nodes, board))
        }
        val svg = SvgExporter.buildAll(
            artboards = artboards,
            nodes = nodes,
            options = SvgExporter.Options(includeBackground = includeBackground, timeMs = resolvedTimeMs),
            activeArtboardId = activeArtboardId,
            imagesByBoard = imagesByBoard,
            scale = scale
        )
        val name = ExportNames.fileName(artboards, activeArtboardId, allBoards = true, extension = "svg")
        write(context, name, svg.toByteArray(Charsets.UTF_8)) to svg
    }

    /** Stage 9c: one PNG at the layout canvas size with every board placed by [ExportLayout]. */
    suspend fun pngAllFile(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        activeArtboardId: String,
        scale: Int,
        includeBackground: Boolean,
        timeMs: Long,
        fontResolver: FontFamily.Resolver,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): File {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val safeScale = scaleAfterShrink(
            scale.coerceIn(1, ExportLayout.MAX_SCALE),
            OutputPlan.stillExportShrink(outputs, sceneDurationMs)
        )
        val layout = ExportLayout.layout(artboards, activeArtboardId, safeScale)
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associateWith { board -> ScenePngExporter.loadImages(context, nodes, board) }
        }
        val canvasBitmap = Bitmap.createBitmap(layout.width, layout.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        try {
            layout.placements.forEach { place ->
                val board = artboards.first { it.id == place.artboardId }
                val rendered = ScenePngExporter.render(
                    artboard = board,
                    nodes = nodes,
                    scale = safeScale,
                    includeBackground = includeBackground,
                    timeMs = resolvedTimeMs,
                    textMeasurer = textMeasurer,
                    images = imagesByBoard[board].orEmpty(),
                    htmlPreviews = htmlPreviews
                )
                val bmp = BitmapFactory.decodeByteArray(rendered.bytes, 0, rendered.bytes.size)
                if (bmp != null) {
                    try {
                        canvas.drawBitmap(bmp, place.x.toFloat(), place.y.toFloat(), null)
                    } finally {
                        bmp.recycle()
                    }
                }
            }
            val out = java.io.ByteArrayOutputStream()
            canvasBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            val name = ExportNames.fileName(artboards, activeArtboardId, allBoards = true, extension = "png", suffix = "@${safeScale}x")
            return withContext(Dispatchers.IO) { write(context, name, out.toByteArray()) }
        } finally {
            canvasBitmap.recycle()
            imagesByBoard.values.flatMap { it.values }.forEach { it.recycle() }
        }
    }

    /** Stage 10a: PDF-compatible `.ai` file (same PDF content, `.ai` name). */
    suspend fun aiFile(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        activeArtboardId: String,
        includeBackground: Boolean,
        themeDark: Boolean,
        timeMs: Long,
        fontResolver: FontFamily.Resolver,
        onProgress: (Float) -> Unit = {},
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): Result<File> = withContext(Dispatchers.Default) {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associate { board -> board.id to ScenePngExporter.loadImages(context, nodes, board) }
        }
        val target = File(directory(context), AiExporter.fileName(artboards))
        try {
            PdfVectorExporter.renderPdf(
                outputFile = target,
                artboards = artboards,
                nodes = nodes,
                imagesByBoard = imagesByBoard,
                htmlPreviews = htmlPreviews,
                options = PdfVectorExporter.Options(
                    includeBackground = includeBackground,
                    themeDark = themeDark,
                    timeMs = resolvedTimeMs,
                    activeArtboardId = activeArtboardId,
                    startFirst = true,
                    fontProvider = { family, weight -> FontFiles.trueTypeFont(context, family, weight) }
                ),
                onProgress = onProgress
            )
        } finally {
            imagesByBoard.values.flatMap { it.values }.forEach { it.recycle() }
        }
    }

    /**
     * Stage 10b: one layered PSD. This board = one layer; all boards = one layer per board on the layout canvas.
     *
     * Runs off the caller's thread ([Dispatchers.Default] for the render, [Dispatchers.IO] for the file) and
     * streams the file with [PsdWriter.writeTo], so no whole-file or multi-plane buffer is held at once.
     */
    suspend fun psdFile(
        context: Context,
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        activeArtboardId: String,
        allBoards: Boolean,
        scale: Int,
        includeBackground: Boolean,
        timeMs: Long,
        fontResolver: FontFamily.Resolver,
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): File = withContext(Dispatchers.Default) {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val safeScale = scaleAfterShrink(
            scale.coerceIn(1, ExportLayout.MAX_SCALE),
            OutputPlan.stillExportShrink(outputs, sceneDurationMs)
        )
        val boards = if (allBoards && artboards.size > 1) {
            artboards
        } else {
            listOf(artboards.firstOrNull { it.id == activeArtboardId } ?: artboards.first())
        }
        val imagesByBoard = withContext(Dispatchers.IO) {
            boards.associateWith { board -> ScenePngExporter.loadImages(context, nodes, board) }
        }
        try {
            val layout = ExportLayout.layout(boards, activeArtboardId, safeScale)
            val layers = ArrayList<PsdWriter.Layer>()
            layout.placements.forEach { place ->
                val board = boards.first { it.id == place.artboardId }
                val rendered = ScenePngExporter.render(
                    artboard = board,
                    nodes = nodes,
                    scale = safeScale,
                    includeBackground = includeBackground,
                    timeMs = resolvedTimeMs,
                    textMeasurer = textMeasurer,
                    images = imagesByBoard[board].orEmpty(),
                    htmlPreviews = htmlPreviews
                )
                val bmp = BitmapFactory.decodeByteArray(rendered.bytes, 0, rendered.bytes.size)
                if (bmp != null) {
                    try {
                        val pixels = IntArray(bmp.width * bmp.height)
                        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
                        layers += PsdWriter.Layer(
                            name = board.name.ifBlank { "Board" },
                            left = place.x,
                            top = place.y,
                            width = bmp.width,
                            height = bmp.height,
                            argb = pixels
                        )
                    } finally {
                        bmp.recycle()
                    }
                }
            }
            val name = ExportNames.fileName(boards, activeArtboardId, allBoards = true, extension = "psd")
            withContext(Dispatchers.IO) {
                val safe = name.replace(Regex("[^A-Za-z0-9._@-]"), "-")
                val file = File(directory(context), safe)
                file.outputStream().buffered(1 shl 16).use { out ->
                    PsdWriter.writeTo(out, layers, layout.width, layout.height)
                }
                file
            }
        } finally {
            imagesByBoard.values.flatMap { it.values }.forEach { it.recycle() }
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
        fontResolver: FontFamily.Resolver,
        startFirst: Boolean = true,
        allArtboards: List<Artboard> = emptyList(),
        bleeds: Map<String, Float> = emptyMap(),
        cropMarks: Boolean = false,
        onProgress: (Float) -> Unit = {},
        outputs: SceneOutputs = SceneOutputs(),
        sceneDurationMs: Long = 0L
    ): Result<File> = withContext(Dispatchers.Default) {
        val resolvedTimeMs = OutputPlan.stillExportTimeMs(outputs, sceneDurationMs, timeMs)
        // Phase G5: page numbers and master objects come from the whole document.
        val docs = allArtboards.ifEmpty { artboards }
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val imagesByBoard = withContext(Dispatchers.IO) {
            artboards.associate { board ->
                board.id to ScenePngExporter.loadImages(context, nodes, board)
            }
        }
        val target = File(directory(context), com.example.inkstudio.engine.MultiPagePdfExporter.fileName(artboards))
        try {
            PdfVectorExporter.renderPdf(
                outputFile = target,
                artboards = artboards,
                nodes = nodes,
                imagesByBoard = imagesByBoard,
                htmlPreviews = htmlPreviews,
                options = PdfVectorExporter.Options(
                    includeBackground = includeBackground,
                    themeDark = themeDark,
                    timeMs = resolvedTimeMs,
                    activeArtboardId = activeArtboardId,
                    startFirst = startFirst,
                    fontProvider = { family, weight -> FontFiles.trueTypeFont(context, family, weight) },
                    artboards = docs,
                    pageNumbers = docs.mapIndexed { i, b -> b.id to i + 1 }.toMap(),
                    bleeds = bleeds,
                    cropMarks = cropMarks
                ),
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
        sceneDurationMs: Long,
        fontResolver: FontFamily.Resolver,
        resolution: SceneVideoExporter.ExportResolution = SceneVideoExporter.ExportResolution.HD_720,
        outputs: SceneOutputs = SceneOutputs(),
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val target = File(directory(context), SceneVideoExporter.fileName(artboard, resolution))
        try {
            SceneVideoExporter.renderMp4(
                outputFile = target,
                artboard = artboard,
                nodes = nodes,
                sceneDurationMs = sceneDurationMs,
                textMeasurer = textMeasurer,
                images = images,
                htmlPreviews = htmlPreviews,
                outputs = outputs,
                resolution = resolution,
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
        sceneDurationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        fontResolver: FontFamily.Resolver,
        outputs: SceneOutputs = SceneOutputs(),
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.Default) {
        val textMeasurer = exportTextMeasurer(fontResolver)
        val htmlPreviews = blockPreviews(context, nodes)
        val images = withContext(Dispatchers.IO) { ScenePngExporter.loadImages(context, nodes, artboard) }
        val target = File(directory(context), AnimatedGifExporter.fileName(artboard))
        try {
            AnimatedGifExporter.renderGif(
                outputFile = target,
                artboard = artboard,
                nodes = nodes,
                sceneDurationMs = sceneDurationMs,
                loopMode = loopMode,
                textMeasurer = textMeasurer,
                images = images,
                htmlPreviews = htmlPreviews,
                outputs = outputs,
                onProgress = onProgress
            )
        } finally {
            images.values.forEach { it.recycle() }
        }
    }
}
