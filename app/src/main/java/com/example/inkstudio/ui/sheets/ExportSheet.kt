package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import android.webkit.WebView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.engine.BlockHtmlExporter
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.viewmodel.StudioUiState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ExportFormat(val label: String) {
    PNG("PNG"),
    SVG("SVG"),
    GSAP("GSAP"),
    LOTTIE("Lottie")
}

/**
 * One surface for the three hand-off formats. The PNG and SVG paths are new;
 * the GSAP/Lottie buttons call the same MotionEngine exporters as Motion Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExportTabContent(
    state: StudioUiState,
    onAnnounce: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    val exportDensity = remember { Density(1f, 1f) }
    val textMeasurer = remember(fontResolver) {
        TextMeasurer(fontResolver, exportDensity, LayoutDirection.Ltr)
    }
    val selectedBlock = state.nodes.firstOrNull {
        it.id in state.selectedIds && it.blockStyle != null
    }

    var format by remember { mutableStateOf(ExportFormat.PNG) }
    var scale by remember { mutableStateOf(2) }
    var includeBackground by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lastPngBytes by remember { mutableStateOf<ByteArray?>(null) }
    var lastPngName by remember { mutableStateOf("") }
    var lastPngFile by remember { mutableStateOf<File?>(null) }
    var lastSvg by remember { mutableStateOf<String?>(null) }
    var lastSvgName by remember { mutableStateOf("") }
    var lastSvgFile by remember { mutableStateOf<File?>(null) }
    var showPngPreview by remember { mutableStateOf(false) }
    var showSvgPreview by remember { mutableStateOf(false) }
    var lastPosterBytes by remember { mutableStateOf<ByteArray?>(null) }
    var lastPosterName by remember { mutableStateOf("") }
    var lastPosterFile by remember { mutableStateOf<File?>(null) }
    var showPosterPreview by remember { mutableStateOf(false) }
    var codeTitle by remember { mutableStateOf<String?>(null) }
    var codeBody by remember { mutableStateOf("") }
    var lastHtml by remember { mutableStateOf<String?>(null) }
    var lastCss by remember { mutableStateOf<String?>(null) }
    var lastHtmlBase by remember { mutableStateOf("") }
    var lastHtmlFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var showHtmlPreview by remember { mutableStateOf(false) }
    var showCssPreview by remember { mutableStateOf(false) }

    fun startExport(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                block()
            } catch (t: Throwable) {
                error = t.message ?: "Export failed."
            } finally {
                busy = false
            }
        }
    }

    fun exportPng(allBoards: Boolean) {
        if (busy) return
        startExport {
            val boards = if (allBoards) state.artboards else listOf(state.artboard)
            val files = ExportFiles.pngFiles(
                context = context,
                artboards = boards,
                nodes = state.nodes,
                scale = scale,
                includeBackground = includeBackground,
                timeMs = state.motion.currentTimeMs,
                textMeasurer = textMeasurer
            )
            val activeFile = files.firstOrNull() ?: error("PNG was not written.")
            lastPngBytes = withContext(Dispatchers.IO) { activeFile.readBytes() }
            lastPngName = activeFile.name
            lastPngFile = activeFile
            val title = if (allBoards) "Share all PNGs" else "Share PNG"
            if (!ExportFiles.share(context, files, "image/png", title)) {
                error = "No app can open the share sheet."
            } else {
                onAnnounce(if (allBoards) "Exported ${files.size} PNGs" else "Exported ${activeFile.name}")
            }
        }
    }

    fun sharePoster() {
        if (busy) return
        startExport {
            val file = ExportFiles.posterFile(
                context = context,
                artboard = state.artboard,
                nodes = state.nodes,
                themeDark = state.themeDark,
                timeMs = state.motion.currentTimeMs,
                textMeasurer = textMeasurer
            )
            lastPosterBytes = withContext(Dispatchers.IO) { file.readBytes() }
            lastPosterName = file.name
            lastPosterFile = file
            if (!ExportFiles.share(context, listOf(file), "image/png", "Share poster")) {
                error = "No app can open the share sheet."
            } else {
                onAnnounce("Exported ${file.name}")
            }
        }
    }

    fun exportSvg() {
        if (busy) return
        startExport {
            val files = ExportFiles.svgFiles(
                context = context,
                artboards = listOf(state.artboard),
                nodes = state.nodes,
                includeBackground = includeBackground,
                timeMs = state.motion.currentTimeMs
            )
            val (file, svg) = files.firstOrNull() ?: error("SVG was not written.")
            lastSvg = svg
            lastSvgName = file.name
            lastSvgFile = file
            if (!ExportFiles.share(context, listOf(file), "image/svg+xml", "Share SVG")) {
                error = "No app can open the share sheet."
            } else {
                onAnnounce("Exported ${file.name}")
            }
        }
    }

    fun exportBlockHtml() {
        val block = selectedBlock
        if (block == null) {
            error = "Select a component block first."
            return
        }
        if (busy) return
        startExport {
            val item = state.catalogueItems.firstOrNull { it.id == block.blockItemId }
            val files = BlockHtmlExporter.build(block, item)
            val written = withContext(Dispatchers.IO) {
                listOf(
                    ExportFiles.write(context, "${files.base}.html", files.html.toByteArray(Charsets.UTF_8)),
                    ExportFiles.write(context, "${files.base}.css", files.css.toByteArray(Charsets.UTF_8))
                )
            }
            lastHtml = files.html
            lastCss = files.css
            lastHtmlBase = files.base
            lastHtmlFiles = written
            if (!ExportFiles.share(context, written, "*/*", "Share block HTML/CSS")) {
                error = "HTML and CSS were written, but no app can open the share sheet."
            } else {
                onAnnounce("Exported ${files.base}.html and ${files.base}.css")
            }
        }
    }

    fun exportZip() {
        if (busy) return
        startExport {
            val file = ExportFiles.zipFiles(
                context = context,
                artboards = state.artboards,
                nodes = state.nodes,
                scale = scale,
                includeBackground = includeBackground,
                timeMs = state.motion.currentTimeMs,
                textMeasurer = textMeasurer
            )
            if (!ExportFiles.share(context, listOf(file), "application/zip", "Share board archive")) {
                error = "No app can open the share sheet."
            } else {
                onAnnounce("Exported ${state.artboards.size} boards as ZIP")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.heightIn(max = 500.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "EXPORT",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Take it with you.", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "PNG, SVG, GSAP or Lottie. One board at a time.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Text(
                "POSTER SHARE",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("1080 × 1350 poster", fontWeight = FontWeight.SemiBold)
                    Text(
                        "The board is fitted and centred on a 4:5 field, with the Ink Studio mark. Shares as one PNG.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = { sharePoster() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_poster_button")
            ) {
                ExportButtonIcon(busy)
                Text(if (busy) "Rendering poster…" else "Share poster")
            }
            if (lastPosterBytes != null) {
                OutlinedButton(
                    onClick = { showPosterPreview = true },
                    modifier = Modifier.fillMaxWidth().height(42.dp).testTag("export_poster_preview_button")
                ) { Text("Preview poster", fontSize = 11.sp) }
            }
        }

        item {
            val owned = state.nodes.count { node ->
                (node.artboardId.ifBlank { state.artboard.id }) == state.artboard.id
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.artboard.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${state.artboard.width.toInt()} × ${state.artboard.height.toInt()} · $owned nodes",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "FRAME ${(state.motion.currentTimeMs / 100f).toInt() / 10f}s",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Text(
                "FORMAT",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ExportFormat.entries.forEach { option ->
                    FilterChip(
                        selected = format == option,
                        onClick = { format = option },
                        label = { Text(option.label, fontSize = 11.sp) },
                        modifier = Modifier.testTag("export_format_${option.label.lowercase()}")
                    )
                }
            }
        }

        when (format) {
            ExportFormat.PNG -> item {
                Text(
                    "PNG SIZE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3).forEach { value ->
                        FilterChip(
                            selected = scale == value,
                            onClick = { scale = value },
                            label = { Text("${value}x", fontSize = 11.sp) },
                            modifier = Modifier.testTag("export_scale_${value}x")
                        )
                    }
                }
                BackgroundRow(includeBackground = includeBackground, onChange = { includeBackground = it })
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { exportPng(false) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_png_button")
                ) {
                    ExportButtonIcon(busy)
                    Text(if (busy) "Rendering PNG…" else "Export PNG")
                }
                if (state.artboards.size > 1) {
                    OutlinedButton(
                        onClick = { exportPng(true) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("export_all_png_button")
                    ) {
                        Text("Export all boards as PNGs (${state.artboards.size} files)", fontSize = 12.sp)
                    }
                }
                Text(
                    "One PNG per artboard at the selected size. Transparent removes the board background.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ExportFormat.SVG -> item {
                BackgroundRow(includeBackground = includeBackground, onChange = { includeBackground = it })
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { exportSvg() },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_svg_button")
                ) {
                    ExportButtonIcon(busy)
                    Text(if (busy) "Writing SVG…" else "Export SVG")
                }
                Text(
                    "Real vectors: paths, gradients, text with its family and size, and embedded image data.",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ExportFormat.GSAP -> item {
                Text(
                    "GSAP 3 timeline code. The same exporter as Motion Studio.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        codeTitle = "GSAP 3 Timeline Code"
                        codeBody = MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs)
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_gsap_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Preview & share GSAP")
                }
                Text("timeline.ts", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }

            ExportFormat.LOTTIE -> item {
                Text(
                    "Lottie JSON for the current board and duration. The same exporter as Motion Studio.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        codeTitle = "Lottie JSON (v5.7)"
                        codeBody = MotionEngine.exportLottieJson(state.nodes, state.artboard, state.motion.durationMs)
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_lottie_button")
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Preview & share Lottie")
                }
                Text("animation.json", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
        }

        item {
            Text(
                "BLOCK HTML / CSS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        selectedBlock?.blockStyle?.title ?: selectedBlock?.name ?: "No component block selected",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (selectedBlock == null) {
                            "Select a component block on the canvas. Native builds real HTML and CSS from the block style; it does not capture a web DOM."
                        } else {
                            "Standalone HTML5 card plus a separate CSS file from this block's real style values."
                        },
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = { exportBlockHtml() },
                enabled = !busy && selectedBlock != null,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_block_html_button")
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Export block HTML + CSS")
            }
            if (lastHtml != null && lastCss != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showHtmlPreview = true },
                        modifier = Modifier.weight(1f).height(42.dp).testTag("export_html_preview_button")
                    ) { Text("Open HTML", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { showCssPreview = true },
                        modifier = Modifier.weight(1f).height(42.dp).testTag("export_css_preview_button")
                    ) { Text("Open CSS", fontSize = 11.sp) }
                }
                Text(
                    "$lastHtmlBase.html · $lastHtmlBase.css",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(
                "ALL ARTBOARDS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
            OutlinedButton(
                onClick = { exportZip() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_zip_button")
            ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text("Export all boards (.zip)")
            }
            Text(
                "The ZIP holds one PNG at ${scale}x and one SVG per artboard.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (lastPngBytes != null || lastSvg != null) {
            item {
                Text(
                    "LAST EXPORT",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lastPngBytes != null) {
                        OutlinedButton(
                            onClick = { showPngPreview = true },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("export_png_preview_button")
                        ) {
                            Text("Preview PNG", fontSize = 11.sp)
                        }
                    }
                    if (lastSvg != null) {
                        OutlinedButton(
                            onClick = { showSvgPreview = true },
                            modifier = Modifier.weight(1f).height(44.dp).testTag("export_svg_preview_button")
                        ) {
                            Text("Open SVG", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (error != null) {
            item {
                Text(
                    error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("export_error")
                )
            }
        }
    }

    if (showPosterPreview && lastPosterBytes != null) {
        val bitmap = remember(lastPosterBytes) {
            BitmapFactory.decodeByteArray(lastPosterBytes, 0, lastPosterBytes!!.size)?.asImageBitmap()
        }
        AlertDialog(
            onDismissRequest = { showPosterPreview = false },
            title = { Text(lastPosterName.ifBlank { "Poster" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PNG · ${lastPosterBytes!!.size / 1024} KB · 1080 × 1350", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Poster preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .background(Color(0xFFF7F7F8))
                                .testTag("export_poster_preview")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    lastPosterFile?.let {
                        ExportFiles.share(context, listOf(it), "image/png", "Share poster")
                    }
                }) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { showPosterPreview = false }) { Text("Close") } }
        )
    }

    if (showPngPreview && lastPngBytes != null) {
        val bitmap = remember(lastPngBytes) {
            BitmapFactory.decodeByteArray(lastPngBytes, 0, lastPngBytes!!.size)?.asImageBitmap()
        }
        AlertDialog(
            onDismissRequest = { showPngPreview = false },
            title = { Text(lastPngName.ifBlank { "Exported PNG" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PNG · ${lastPngBytes!!.size / 1024} KB", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Exported PNG",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                                .background(Color(0xFFF7F7F8))
                                .testTag("export_png_preview")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    lastPngFile?.let {
                        ExportFiles.share(context, listOf(it), "image/png", "Share PNG")
                    }
                }) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { showPngPreview = false }) { Text("Close") } }
        )
    }

    if (showHtmlPreview && lastHtml != null) {
        val html = lastHtml ?: ""
        AlertDialog(
            onDismissRequest = { showHtmlPreview = false },
            title = { Text("$lastHtmlBase.html") },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.WHITE)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.javaScriptEnabled = false
                            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .testTag("export_html_preview")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (lastHtmlFiles.isNotEmpty()) {
                        ExportFiles.share(context, lastHtmlFiles, "*/*", "Share block HTML/CSS")
                    }
                }) { Text("Share files") }
            },
            dismissButton = { TextButton(onClick = { showHtmlPreview = false }) { Text("Close") } }
        )
    }

    if (showCssPreview && lastCss != null) {
        AlertDialog(
            onDismissRequest = { showCssPreview = false },
            title = { Text("$lastHtmlBase.css") },
            text = {
                LazyColumn(modifier = Modifier.height(360.dp)) {
                    item {
                        Text(
                            lastCss ?: "",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            modifier = Modifier.testTag("export_css_preview")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(lastCss ?: ""))
                    showCssPreview = false
                }) { Text("Copy CSS") }
            },
            dismissButton = { TextButton(onClick = { showCssPreview = false }) { Text("Close") } }
        )
    }

    if (showSvgPreview && lastSvg != null) {
        val html = remember(lastSvg) {
            val board = state.artboard
            val fit = minOf(1f, 400f / maxOf(board.width, board.height))
            val scaledW = board.width * fit
            val scaledH = board.height * fit
            val scaledSvg = lastSvg!!.replaceFirst(
                Regex("width=\"[^\"]+\" height=\"[^\"]+\""),
                "width=\"${scaledW}\" height=\"${scaledH}\""
            )
            "<html><body style=\"margin:0;background:#fff\">$scaledSvg</body></html>"
        }
        AlertDialog(
            onDismissRequest = { showSvgPreview = false },
            title = { Text(lastSvgName.ifBlank { "SVG viewer" }) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.WHITE)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.javaScriptEnabled = false
                            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .testTag("export_svg_preview")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    lastSvgFile?.let {
                        ExportFiles.share(context, listOf(it), "image/svg+xml", "Share SVG")
                    }
                }) { Text("Share") }
            },
            dismissButton = { TextButton(onClick = { showSvgPreview = false }) { Text("Close") } }
        )
    }

    codeTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { codeTitle = null },
            title = { Text(title) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    item { Text(codeBody, fontFamily = FontFamily.Monospace, fontSize = 10.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, codeBody)
                    }
                    context.startActivity(android.content.Intent.createChooser(shareIntent, title))
                }) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(codeBody))
                    codeTitle = null
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Copy")
                }
            }
        )
    }
}

@Composable
private fun BackgroundRow(
    includeBackground: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(if (includeBackground) "Background" else "Transparent", fontSize = 12.sp)
            Text("Artboard colour or no fill", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = includeBackground,
            onCheckedChange = onChange,
            modifier = Modifier.testTag("export_background_switch")
        )
    }
}

@Composable
private fun ExportButtonIcon(busy: Boolean) {
    if (busy) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
    } else {
        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
    }
    Spacer(Modifier.size(6.dp))
}
