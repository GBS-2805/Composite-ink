package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.BlockHtmlExporter
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.studio.EditableBlockRenderer
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.MockupSwitch
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.StudioColors
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

/* ------------------------------------------------------------- shared bits */

@Composable
internal fun fullCard(): Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)

@Composable
internal fun FullCardBox(
    modifier: Modifier = Modifier,
    padding: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fullCard())
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 11.dp, vertical = padding),
        content = content
    )
}

@Composable
internal fun StaticField(label: String, value: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(9.dp)
    Column(
        modifier = modifier
            .height(33.dp)
            .clip(shape)
            .background(fullCard())
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MockupMono(text = label, size = 5.3.sp, tracking = 0.55.sp)
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 7.8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
internal fun EditField(
    label: String,
    value: String,
    key: Any?,
    modifier: Modifier = Modifier,
    tag: String = "",
    onValue: (String) -> Unit
) {
    var text by remember(key) { mutableStateOf(value) }
    val shape = RoundedCornerShape(9.dp)
    Column(
        modifier = modifier
            .height(33.dp)
            .clip(shape)
            .background(fullCard())
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MockupMono(text = label, size = 5.3.sp, tracking = 0.55.sp)
        BasicTextField(
            value = text,
            onValueChange = {
                text = it
                onValue(it)
            },
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = Mono,
                fontSize = 7.8.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .padding(top = 2.dp)
                .fillMaxWidth()
                .testTag(tag)
        )
    }
}

@Composable
internal fun FullTabHeaderRow(title: String, detail: String, top: Dp = 13.dp) {
    MockupSection(title = title, detail = detail, topPadding = top)
}

internal fun numOrNull(raw: String): Float? =
    raw.trim().removeSuffix("°").trim().toFloatOrNull()

internal fun typeLabel(type: NodeType): String = when (type) {
    NodeType.RECT -> "RECTANGLE"
    NodeType.ELLIPSE -> "ELLIPSE"
    NodeType.LINE -> "LINE"
    NodeType.POLYGON -> "POLYGON"
    NodeType.STAR -> "STAR"
    NodeType.PATH -> "VECTOR"
    NodeType.TEXT -> "TEXT"
    NodeType.CARD -> "CARD"
    NodeType.BLOB -> "BLOB"
    NodeType.IMAGE -> "IMAGE"
    NodeType.COMPONENT -> "BLOCK"
}

private fun boardNodes(state: StudioUiState): List<SceneNode> =
    state.nodes.filter { (it.artboardId.ifBlank { state.activeArtboardId }) == state.artboard.id }

internal fun mockBoardTabs(extra: String? = null): List<Pair<String, SheetTab?>> {
    val base = mutableListOf<Pair<String, SheetTab?>>(
        "Import" to SheetTab.IMPORT,
        "Board" to null,
        "Shapes" to SheetTab.SHAPES,
        "Kits" to SheetTab.KITS,
        "Images" to SheetTab.IMAGES,
        "Layers" to SheetTab.LAYERS,
        "Motion" to SheetTab.MOTION
    )
    if (extra != null) base.add(5, extra to SheetTab.INSPECTOR)
    return base
}

/* ------------------------------------------------------------------ export */

private enum class ExportKind(val label: String) { POSTER("Poster"), SVG("SVG"), GSAP("GSAP"), LOTTIE("Lottie"), BOARD("Board") }

private enum class PosterBg(val label: String) { PAPER("Paper"), DARK("Dark"), NONE("None") }

@Composable
fun FullExportTab(
    state: StudioUiState,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    val exportDensity = remember { Density(1f, 1f) }
    val textMeasurer = remember(fontResolver) { androidx.compose.ui.text.TextMeasurer(fontResolver, exportDensity, LayoutDirection.Ltr) }
    val board = state.artboard
    val nodes = boardNodes(state)
    val selectedBlock = state.nodes.firstOrNull { it.id in state.selectedIds && it.blockStyle != null }

    var kind by remember { mutableStateOf(ExportKind.POSTER) }
    var scale by remember { mutableStateOf(2) }
    var bg by remember { mutableStateOf(PosterBg.PAPER) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    fun shareFile(files: List<File>, mime: String, chooser: String, label: String) {
        if (!ExportFiles.share(context, files, mime, chooser)) {
            status = "Saved ${files.firstOrNull()?.name ?: "file"} in the app cache. No share app answered."
            onAnnounce(status!!)
        } else {
            status = label
            onAnnounce(label)
        }
    }

    fun runExport(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = null
        scope.launch {
            try {
                block()
            } catch (t: Throwable) {
                status = t.message ?: "Export failed."
                onAnnounce(status!!)
            } finally {
                busy = false
            }
        }
    }

    fun exportPoster(share: Boolean) = runExport {
        val file = ExportFiles.posterFile(
            context = context,
            artboard = board,
            nodes = state.nodes,
            themeDark = bg == PosterBg.DARK,
            timeMs = state.motion.currentTimeMs,
            textMeasurer = textMeasurer
        )
        shareFile(listOf(file), "image/png", if (share) "Share poster" else "Export poster", "Poster ready: ${file.name}")
    }

    fun exportSelected() {
        if (kind == ExportKind.POSTER) {
            exportPoster(share = false)
            return
        }
        runExport {
            when (kind) {
                ExportKind.SVG -> {
                    val files = ExportFiles.svgFiles(
                        context = context,
                        artboards = listOf(board),
                        nodes = state.nodes,
                        includeBackground = bg != PosterBg.NONE,
                        timeMs = state.motion.currentTimeMs
                    )
                    val first = files.firstOrNull() ?: error("No SVG output")
                    shareFile(listOf(first.first), "image/svg+xml", "Share SVG", "SVG exported: ${first.first.name}")
                }
                ExportKind.GSAP -> {
                    val code = MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs)
                    val file = withContext(Dispatchers.IO) {
                        ExportFiles.write(context, "timeline.ts", code.toByteArray(Charsets.UTF_8))
                    }
                    shareFile(listOf(file), "text/plain", "Share GSAP", "GSAP timeline written: timeline.ts")
                }
                ExportKind.LOTTIE -> {
                    val code = MotionEngine.exportLottieJson(state.nodes, board, state.motion.durationMs)
                    val file = withContext(Dispatchers.IO) {
                        ExportFiles.write(context, "animation.json", code.toByteArray(Charsets.UTF_8))
                    }
                    shareFile(listOf(file), "application/json", "Share Lottie", "Lottie JSON written: animation.json")
                }
                ExportKind.BOARD -> {
                    val files = ExportFiles.pngFiles(
                        context = context,
                        artboards = listOf(board),
                        nodes = state.nodes,
                        scale = scale,
                        includeBackground = bg != PosterBg.NONE,
                        timeMs = state.motion.currentTimeMs,
                        textMeasurer = textMeasurer
                    )
                    shareFile(files, "image/png", "Share PNG", "PNG exported at ${scale}x")
                }
                ExportKind.POSTER -> Unit
            }
        }
    }

    fun copyLink() {
        val link = BoardLink.encode(
            ProjectSnapshot(
                nodes = state.nodes,
                artboards = state.artboards,
                activeArtboardId = state.activeArtboardId,
                tokens = state.tokens,
                groups = state.groups,
                motion = MotionSnapshot.from(state.motion)
            )
        )
        clipboard.setText(AnnotatedString(link))
        status = "Copied board link"
        onAnnounce(status!!)
    }

    val dark = MaterialTheme.colorScheme.background.luminanceIsDark()
    val ink = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline
    val paper = if (dark) Color(0xFFF3EFE6) else Color(0xFFFBF8F1)
    val paperInk = if (dark) Color(0xFF151513) else Color(0xFF121211)
    val cardBg = fullCard()
    val firstBlock = nodes.firstOrNull { it.type == NodeType.COMPONENT || it.type == NodeType.CARD }
    val previewTitle = firstBlock?.name?.takeIf { it.isNotBlank() } ?: board.name
    val previewBody = firstBlock?.blockStyle?.body?.takeIf { it.isNotBlank() }
        ?: "${nodes.size} layer${if (nodes.size == 1) "" else "s"} · ${state.tokens.name}"

    FullSheetScaffold(
        title = "Export",
        meta = "EXPORT / POSTER",
        tabs = listOf("Export" to SheetTab.EXPORT, "Motion" to SheetTab.MOTION),
        activeLabel = "Export",
        onBack = onBack,
        onTab = onTab,
        footerLeft = if (busy) "WRITING FILE" else "READY TO EXPORT",
        footerRight = "PNG · SVG · GSAP · LOTTIE · INK"
    ) {
        Text(
            text = "Take it with you.",
            fontFamily = Jakarta,
            fontSize = 27.sp,
            lineHeight = 27.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.35).sp,
            color = ink
        )
        Text(
            text = "Poster, SVG, GSAP or Lottie. One board at a time.",
            fontFamily = Jakarta,
            fontSize = 9.5.sp,
            lineHeight = 13.3.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp)
        )

        // Poster mock-up preview built from the real board, token and block data.
        Column(
            modifier = Modifier
                .padding(top = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (dark) Color(0xFF111114) else Color(0xFFFBF8F1))
                .border(1.dp, outline, RoundedCornerShape(16.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(188.dp)
                    .background(paper)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x59E2B6F6), Color.Transparent),
                            center = Offset(size.width * 0.9f, size.height * 0.12f),
                            radius = size.width * 0.55f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x38638BFF), Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 1.0f),
                            radius = size.width * 0.5f
                        )
                    )
                }
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        text = state.tokens.name.uppercase().ifBlank { "INK BOARD" },
                        fontFamily = Mono,
                        fontSize = 6.sp,
                        letterSpacing = 1.3.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = board.name,
                        fontFamily = Jakarta,
                        fontSize = 29.sp,
                        lineHeight = 28.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.6).sp,
                        color = paperInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 7.dp)
                    )
                    Column(
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .width(150.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFFF1ECE2))
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = previewTitle,
                            fontFamily = Jakarta,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = Color(0xFF151513),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = previewBody,
                            fontFamily = Jakarta,
                            fontSize = 5.8.sp,
                            lineHeight = 7.8.sp,
                            color = Color(0xFF7C7468),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                        Text(
                            text = "${state.tokens.primaryHex.uppercase()} → ${state.tokens.accentHex.uppercase()}",
                            fontFamily = Mono,
                            fontSize = 5.4.sp,
                            letterSpacing = 0.3.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 9.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 78.dp, end = 21.dp)
                        .size(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFB9B4AA), Color(0xFF8C8880))))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 39.dp, end = 42.dp)
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.secondary, CircleShape)
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(3.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                    MockupMono(
                        text = "${board.width.roundToInt()} × ${board.height.roundToInt()} · ${state.artboards.size} ARTBOARD${if (state.artboards.size == 1) "" else "S"}",
                        size = 4.8.sp,
                        tracking = 0.6.sp,
                        color = Color(0xFF8A8275),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .background(if (dark) Color(0x9918181C) else Color(0x99FFFFFF))
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MockupMono(
                    text = "POSTER / ${board.width.roundToInt()} × ${board.height.roundToInt()}",
                    size = 6.1.sp,
                    tracking = 0.75.sp
                )
                Text("100%", fontFamily = Mono, fontSize = 6.1.sp, fontWeight = FontWeight.Medium, color = ink)
            }
        }

        MockupSection(title = "FORMAT", detail = "EXPORT", topPadding = 13.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExportKind.entries.forEach { option ->
                val selected = kind == option
                val icon: ImageVector = when (option) {
                    ExportKind.POSTER -> Icons.Outlined.Image
                    ExportKind.SVG -> Icons.Outlined.ShowChart
                    ExportKind.GSAP -> Icons.Outlined.Description
                    ExportKind.LOTTIE -> Icons.Outlined.DonutLarge
                    ExportKind.BOARD -> Icons.Outlined.SpaceDashboard
                }
                val shape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(shape)
                        .background(if (selected) ink else cardBg)
                        .then(if (selected) Modifier else Modifier.border(1.dp, outline, shape))
                        .clickable { kind = option }
                        .testTag("export_format_${option.label.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = option.label,
                        fontFamily = Mono,
                        fontSize = 6.sp,
                        letterSpacing = 0.35.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupMono(text = "SCALE", size = 6.4.sp, tracking = 0.9.sp)
            ExportSeg(choices = listOf("1×", "2×", "3×"), selectedIndex = scale - 1, onSelect = { scale = it + 1 })
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupMono(text = "BACKGROUND", size = 6.4.sp, tracking = 0.9.sp)
            ExportSeg(choices = PosterBg.entries.map { it.label }, selectedIndex = bg.ordinal, onSelect = { bg = PosterBg.entries[it] })
        }

        FullButton(
            text = when {
                busy -> "Writing…"
                kind == ExportKind.POSTER -> "Export poster"
                else -> "Export ${kind.label.lowercase()}"
            },
            onClick = { exportSelected() },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            ink = true,
            enabled = !busy,
            height = 42.dp,
            fontSize = 9.sp,
            icon = Icons.Outlined.FileUpload,
            tag = "export_poster_button"
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Share poster",
                onClick = { exportPoster(share = true) },
                modifier = Modifier.weight(1f),
                enabled = !busy,
                height = 34.dp,
                icon = Icons.Outlined.IosShare,
                tag = "full_export_share"
            )
            FullButton(
                text = "Copy link",
                onClick = { copyLink() },
                modifier = Modifier.weight(1f),
                height = 34.dp,
                icon = Icons.Outlined.Link,
                tag = "full_export_copy_link"
            )
        }
        status?.let { message ->
            MockupMono(
                text = message.uppercase(),
                size = 6.1.sp,
                tracking = 0.5.sp,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 2,
                modifier = Modifier.padding(top = 7.dp).testTag("export_error")
            )
        }

        // The old Export sheet's extra tools stay below the mockup block, clearly labelled.
        MockupSection(title = "MORE EXPORT ACTIONS", detail = "BELOW MOCKUP", topPadding = 18.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Text(
                text = selectedBlock?.let { it.blockStyle?.title ?: it.name } ?: "No component block selected",
                fontFamily = Jakarta,
                fontSize = 8.2.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink
            )
            MockupMono(
                text = if (selectedBlock == null) "SELECT A BLOCK TO EXPORT HTML + CSS" else "STANDALONE HTML5 + CSS FROM THIS BLOCK",
                size = 5.8.sp,
                tracking = 0.4.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 3.dp)
            )
            FullButton(
                text = "Export block HTML + CSS",
                onClick = {
                    val block = selectedBlock
                    if (block == null) {
                        onAnnounce("Select a component block first.")
                    } else {
                        runExport {
                            val item = state.catalogueItems.firstOrNull { it.id == block.blockItemId }
                            val files = BlockHtmlExporter.build(block, item)
                            val written = withContext(Dispatchers.IO) {
                                listOf(
                                    ExportFiles.write(context, "${files.base}.html", files.html.toByteArray(Charsets.UTF_8)),
                                    ExportFiles.write(context, "${files.base}.css", files.css.toByteArray(Charsets.UTF_8))
                                )
                            }
                            shareFile(written, "*/*", "Share block HTML/CSS", "Exported ${files.base}.html and ${files.base}.css")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                enabled = !busy,
                height = 34.dp,
                tag = "export_block_html_button"
            )
            FullButton(
                text = "Export all ${state.artboards.size} boards (.zip)",
                onClick = {
                    runExport {
                        val file = ExportFiles.zipFiles(
                            context = context,
                            artboards = state.artboards,
                            nodes = state.nodes,
                            scale = scale,
                            includeBackground = bg != PosterBg.NONE,
                            timeMs = state.motion.currentTimeMs,
                            textMeasurer = textMeasurer
                        )
                        shareFile(listOf(file), "application/zip", "Share board archive", "Archive written: ${file.name}")
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                enabled = !busy,
                height = 34.dp,
                tag = "export_zip_button"
            )
            MockupMono(
                text = "PNG SCALE ${scale}× · BACKGROUND ${bg.label.uppercase()} · BOARD ${board.name.uppercase()}",
                size = 5.7.sp,
                tracking = 0.45.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 7.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ExportSeg(choices: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fullCard())
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        choices.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .height(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp)
                    .testTag("export_seg_${label.lowercase().replace("×", "x")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = Mono,
                    fontSize = 6.4.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ------------------------------------------------------------------- share */

@Composable
fun FullShareTab(
    state: StudioUiState,
    onOpenExport: () -> Unit,
    onOpenMotion: () -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    val textMeasurer = remember(fontResolver) {
        androidx.compose.ui.text.TextMeasurer(fontResolver, Density(1f, 1f), LayoutDirection.Ltr)
    }
    val board = state.artboard
    val nodes = boardNodes(state)
    val summary = "${board.name} · ${board.width.roundToInt()} × ${board.height.roundToInt()}\n" +
        "${boardNodes(state).size} layers · ${state.artboards.size} artboards\n" +
        "Tokens: ${state.tokens.name} · ${state.tokens.primaryHex} / ${state.tokens.accentHex}"
    val boardLink = remember(state.nodes, state.artboards, state.activeArtboardId, state.tokens, state.motion) {
        BoardLink.encode(
            ProjectSnapshot(
                nodes = state.nodes,
                artboards = state.artboards,
                activeArtboardId = state.activeArtboardId,
                tokens = state.tokens,
                groups = state.groups,
                motion = MotionSnapshot.from(state.motion)
            )
        )
    }
    var anyone by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf(false) }
    var explore by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val shareThemeDark = MaterialTheme.colorScheme.background.luminanceIsDark()

    fun sharePoster() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val file = ExportFiles.posterFile(
                    context = context,
                    artboard = board,
                    nodes = state.nodes,
                    themeDark = shareThemeDark,
                    timeMs = state.motion.currentTimeMs,
                    textMeasurer = textMeasurer
                )
                val shared = ExportFiles.share(context, listOf(file), "image/png", "Share poster")
                status = if (shared) "Poster shared: ${file.name}" else "Poster saved: ${file.name}"
                onAnnounce(status!!)
            } catch (t: Throwable) {
                status = t.message ?: "Poster export failed."
                onAnnounce(status!!)
            } finally {
                busy = false
            }
        }
    }

    fun copyLink() {
        clipboard.setText(AnnotatedString(boardLink))
        status = "Copied board link"
        onAnnounce(status!!)
    }

    FullSheetScaffold(
        title = "Share",
        meta = "BOARD / LINK & ACCESS",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Export" to SheetTab.EXPORT,
            "Motion" to SheetTab.MOTION,
            "Kits" to SheetTab.KITS,
            "Layers" to SheetTab.LAYERS,
            "Share" to SheetTab.SHARE
        ),
        activeLabel = "Share",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "LINK COPY · VIEW ONLY",
        footerRight = "1 OWNER · 1 VIEWER"
    ) {
        Text(
            text = "Send the board.",
            fontFamily = Jakarta,
            fontSize = 20.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = ink
        )
        Text(
            text = "One link, view-only by default. Turn on comments when you want notes.",
            fontFamily = Jakarta,
            fontSize = 8.4.sp,
            lineHeight = 12.2.sp,
            color = muted,
            modifier = Modifier.padding(top = 5.dp)
        )

        Row(
            modifier = Modifier
                .padding(top = 9.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(fullCard())
                .border(1.dp, outline, RoundedCornerShape(13.dp))
                .padding(9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFFFC4C8), Color(0xFFF6B3D4), Color(0xFF638BFF))))
                    .border(1.dp, outline, RoundedCornerShape(9.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = board.name,
                    fontFamily = Jakarta,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.14).sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MockupMono(
                    text = "${board.width.roundToInt()} × ${board.height.roundToInt()} · ${nodes.size} LAYER${if (nodes.size == 1) "" else "S"}",
                    size = 5.7.sp,
                    tracking = 0.45.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.dp, outline, RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                MockupMono(text = "LINK", size = 5.3.sp, tracking = 0.55.sp, color = ink)
            }
        }

        MockupSection(title = "LINK", detail = "PUBLIC URL", topPadding = 13.dp)
        Row(
            modifier = Modifier
                .padding(top = 7.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(fullCard())
                .border(1.dp, outline, RoundedCornerShape(10.dp))
                .padding(start = 9.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = if (anyone) boardLink else "Link sharing is off",
                fontFamily = Mono,
                fontSize = 6.4.sp,
                letterSpacing = 0.15.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(fullCobalt())
                    .clickable(enabled = anyone) { copyLink() }
                    .padding(horizontal = 10.dp)
                    .testTag("share_copy_link"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Copy",
                    fontFamily = Jakarta,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0xFF08102A) else Color.White
                )
            }
        }

        MockupSection(title = "WHO CAN OPEN IT", detail = "VIEW ONLY", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp), padding = 1.dp) {
            Column(modifier = Modifier.padding(horizontal = 11.dp)) {
                SharePermRow(
                    title = "Anyone with the link",
                    detail = "",
                    control = { MockupSwitch(checked = anyone, onCheckedChange = { anyone = it }) },
                    first = true
                )
                SharePermRow(title = "Can view", detail = "NO COMMENTS", control = null)
                SharePermRow(
                    title = "Password",
                    detail = "",
                    control = {
                        MockupSwitch(checked = password, onCheckedChange = {
                            password = it
                            onAnnounce(if (it) "Password lock is not available for local copy links." else "Password lock off")
                        })
                    }
                )
                SharePermRow(
                    title = "Show in Explore",
                    detail = "",
                    control = {
                        MockupSwitch(checked = explore, onCheckedChange = {
                            explore = it
                            onAnnounce(if (it) "Explore publishing is not available in native." else "Explore off")
                        })
                    },
                    last = true
                )
            }
        }

        MockupSection(title = "PEOPLE", detail = "2 WITH ACCESS", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            SharePersonRow(name = "This device", role = "OWNER", right = "FULL", avatarTwo = false, first = true)
            SharePersonRow(name = "Link copy", role = "VIEWER", right = "CAN VIEW", avatarTwo = true)
        }

        MockupSection(title = "EMBED", detail = "${board.width.roundToInt()} × ${board.height.roundToInt()}", topPadding = 13.dp)
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0x33000000) else Color(0x0B121211))
                .border(1.dp, outline, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = "<iframe src=\"${boardLink.take(72)}${if (boardLink.length > 72) "…" else ""}\" />",
                fontFamily = Mono,
                fontSize = 6.6.sp,
                lineHeight = 11.sp,
                color = muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = if (busy) "Preparing…" else "Share poster",
                onClick = { sharePoster() },
                modifier = Modifier.weight(1.3f),
                cobalt = true,
                enabled = !busy,
                height = 35.dp,
                icon = Icons.Outlined.IosShare,
                tag = "share_poster_button"
            )
            FullButton(
                text = "Copy link",
                onClick = { copyLink() },
                modifier = Modifier.weight(1f),
                height = 35.dp,
                icon = Icons.Outlined.Link,
                tag = "share_copy_link_secondary"
            )
        }
        status?.let { message ->
            MockupMono(
                text = message.uppercase(),
                size = 6.sp,
                tracking = 0.45.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        MockupSection(title = "MORE SHARE ACTIONS", detail = "BELOW MOCKUP", topPadding = 18.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FullButton(
                    text = "Export files",
                    onClick = onOpenExport,
                    modifier = Modifier.weight(1f),
                    height = 34.dp,
                    tag = "share_open_export"
                )
                FullButton(
                    text = "Motion code",
                    onClick = onOpenMotion,
                    modifier = Modifier.weight(1f),
                    height = 34.dp,
                    tag = "share_open_motion"
                )
            }
            FullButton(
                text = "Copy board summary",
                onClick = {
                    clipboard.setText(AnnotatedString(summary))
                    status = "Copied board summary"
                    onAnnounce(status!!)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                height = 34.dp,
                tag = "share_copy_summary"
            )
            MockupMono(
                text = "PNG · SVG · ZIP IN EXPORT · GSAP · LOTTIE IN MOTION",
                size = 5.7.sp,
                tracking = 0.45.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 7.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SharePermRow(
    title: String,
    detail: String,
    control: (@Composable () -> Unit)?,
    first: Boolean = false,
    last: Boolean = false
) {
    val shapeTop = if (first) 11.dp else 0.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(31.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = Jakarta,
            fontSize = 8.1.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (control != null) {
            control()
        } else {
            MockupMono(text = detail, size = 6.sp, tracking = 0.3.sp)
        }
    }
}

@Composable
private fun SharePersonRow(name: String, role: String, right: String, avatarTwo: Boolean, first: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().height(34.dp).padding(top = if (first) 0.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (avatarTwo) Brush.linearGradient(listOf(Color(0xFF638BFF), Color(0xFF3FA98A)))
                        else Brush.linearGradient(listOf(Color(0xFFFF6A2B), Color(0xFFE2B6F6)))
                    )
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            Column {
                Text(
                    text = name,
                    fontFamily = Jakarta,
                    fontSize = 7.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MockupMono(text = role, size = 5.4.sp, tracking = 0.3.sp, modifier = Modifier.padding(top = 1.dp))
            }
        }
        MockupMono(text = right, size = 6.sp, tracking = 0.3.sp)
    }
}

/* ------------------------------------------------------------------ vector */

@Composable
fun FullVectorTab(
    state: StudioUiState,
    onApplyBooleanOp: (BooleanOp) -> Unit,
    onGroupSelected: () -> Unit,
    onUngroupSelected: () -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val boardList = boardNodes(state)
    val selected = state.selectedIds.firstNotNullOfOrNull { id ->
        boardList.firstOrNull { it.id == id && it.type in setOf(NodeType.PATH, NodeType.POLYGON, NodeType.STAR, NodeType.ELLIPSE, NodeType.RECT, NodeType.LINE, NodeType.BLOB) }
    } ?: boardList.firstOrNull { it.type in setOf(NodeType.PATH, NodeType.POLYGON, NodeType.STAR, NodeType.ELLIPSE, NodeType.RECT, NodeType.LINE, NodeType.BLOB) }
    var activeOp by remember { mutableStateOf(BooleanOp.UNION) }
    val cobalt = fullCobalt()
    val anchorNodes = selected?.anchors?.size ?: when (selected?.type) {
        NodeType.RECT -> 4
        NodeType.ELLIPSE -> 4
        NodeType.LINE -> 2
        NodeType.POLYGON -> selected.pointsCount.coerceAtLeast(3)
        NodeType.STAR -> selected.pointsCount.coerceAtLeast(3) * 2
        null -> 0
        else -> selected.pointsCount.coerceAtLeast(0)
    }
    val curveCount = selected?.anchors?.count { a ->
        a.mode != com.example.inkstudio.model.AnchorMode.CORNER ||
            kotlin.math.abs(a.inX - a.x) > 1f || kotlin.math.abs(a.inY - a.y) > 1f ||
            kotlin.math.abs(a.outX - a.x) > 1f || kotlin.math.abs(a.outY - a.y) > 1f
    } ?: 0
    val subPaths = if (selected != null) 1 else 0
    val pointCount = selected?.anchors?.size
        ?: when (selected?.type) {
            NodeType.POLYGON, NodeType.STAR -> selected?.pointsCount ?: 0
            NodeType.PATH -> selected?.pointsCount ?: 0
            NodeType.ELLIPSE -> 4
            NodeType.RECT -> 4
            NodeType.LINE -> 2
            else -> selected?.pointsCount ?: 0
        }

    FullSheetScaffold(
        title = "Vector",
        meta = "BOARD / DIRECT SELECT",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Layers" to SheetTab.LAYERS,
            "Vector" to SheetTab.VECTOR,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Vector",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "$anchorNodes NODE${if (anchorNodes == 1) "" else "S"} · $subPaths PATH",
        footerRight = "DIRECT SELECT"
    ) {
        Text(
            text = "Pull the vertices.",
            fontFamily = Jakarta,
            fontSize = 20.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = ink
        )
        Text(
            text = selected?.let { "${it.name} · ${typeLabel(it.type).lowercase()} on ${state.artboard.name}." }
                ?: "Select or draw a vector shape on the board to edit its path.",
            fontFamily = Jakarta,
            fontSize = 8.4.sp,
            lineHeight = 12.2.sp,
            color = muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )

        // Stage: dotted grid, HUD and the real selected path geometry.
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(188.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fullCard())
                .border(1.dp, outline, RoundedCornerShape(14.dp))
        ) {
            val canvasBg = MaterialTheme.colorScheme.background
            val canvasOutline = outline
            val canvasCobalt = cobalt
            val canvasInk = ink
            val canvasDark = canvasBg.luminanceIsDark()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 10.dp.toPx()
                val dot = 0.65.dp.toPx()
                val dotColor = canvasOutline.copy(alpha = if (canvasDark) 0.75f else 0.5f)
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(dotColor, radius = dot, center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
                val node = selected
                if (node != null) {
                    val padX = 36.dp.toPx()
                    val padY = 28.dp.toPx()
                    val availW = size.width - padX * 2f
                    val availH = size.height - padY * 2f
                    val nw = node.width.coerceAtLeast(1f)
                    val nh = node.height.coerceAtLeast(1f)
                    val s = min(availW / nw, availH / nh)
                    val ox = (size.width - nw * s) / 2f - node.x * s
                    val oy = (size.height - nh * s) / 2f - node.y * s
                    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val fill = canvasCobalt.copy(alpha = 0.14f)
                    if (node.type == NodeType.ELLIPSE) {
                        val topLeft = Offset(ox + node.x * s, oy + node.y * s)
                        val sz = Size(nw * s, nh * s)
                        drawOval(fill, topLeft = topLeft, size = sz)
                        drawOval(canvasCobalt, topLeft = topLeft, size = sz, style = stroke)
                    } else {
                        val path = Path()
                        val anchors = node.anchors
                        if (!anchors.isNullOrEmpty()) {
                            val minAx = anchors.minOf { it.x }
                            val maxAx = anchors.maxOf { it.x }
                            val minAy = anchors.minOf { it.y }
                            val maxAy = anchors.maxOf { it.y }
                            val aw = (maxAx - minAx).takeIf { it > 0.001f } ?: 1f
                            val ah = (maxAy - minAy).takeIf { it > 0.001f } ?: 1f
                            val left = padX
                            val top = padY
                            val w = size.width - padX * 2f
                            val h = size.height - padY * 2f
                            fun px(v: Float) = left + (v - minAx) / aw * w
                            fun py(v: Float) = top + (v - minAy) / ah * h
                            val first = anchors.first()
                            path.moveTo(px(first.x), py(first.y))
                            for (i in 1 until anchors.size) {
                                val prev = anchors[i - 1]
                                val curr = anchors[i]
                                if (kotlin.math.abs(prev.outX - prev.x) > 0.05f || kotlin.math.abs(prev.outY - prev.y) > 0.05f ||
                                    kotlin.math.abs(curr.inX - curr.x) > 0.05f || kotlin.math.abs(curr.inY - curr.y) > 0.05f
                                ) {
                                    path.cubicTo(px(prev.outX), py(prev.outY), px(curr.inX), py(curr.inY), px(curr.x), py(curr.y))
                                } else {
                                    path.lineTo(px(curr.x), py(curr.y))
                                }
                            }
                            if (node.closed && anchors.size > 2) {
                                val last = anchors.last()
                                if (kotlin.math.abs(last.outX - last.x) > 0.05f || kotlin.math.abs(last.outY - last.y) > 0.05f ||
                                    kotlin.math.abs(first.inX - first.x) > 0.05f || kotlin.math.abs(first.inY - first.y) > 0.05f
                                ) {
                                    path.cubicTo(px(last.outX), py(last.outY), px(first.inX), py(first.inY), px(first.x), py(first.y))
                                }
                                path.close()
                            }
                        } else {
                            val left = ox + node.x * s
                            val top = oy + node.y * s
                            val w = nw * s
                            val h = nh * s
                            val r = (node.cornerRadius.coerceAtLeast(0f) * s).coerceAtMost(min(w, h) / 2f)
                            // Rounded polygon / rectangle outline.
                            path.moveTo(left + r, top)
                            path.lineTo(left + w - r, top)
                            path.quadraticTo(left + w, top, left + w, top + r)
                            path.lineTo(left + w, top + h - r)
                            path.quadraticTo(left + w, top + h, left + w - r, top + h)
                            path.lineTo(left + r, top + h)
                            path.quadraticTo(left, top + h, left, top + h - r)
                            path.lineTo(left, top + r)
                            path.quadraticTo(left, top, left + r, top)
                            path.close()
                        }
                        drawPath(path, fill)
                        drawPath(path, canvasCobalt, style = stroke)

                        // Vertex squares along the bounds or anchors.
                        val vertAnchors = node.anchors
                        if (!vertAnchors.isNullOrEmpty()) {
                            val minAx = vertAnchors.minOf { it.x }
                            val maxAx = vertAnchors.maxOf { it.x }
                            val minAy = vertAnchors.minOf { it.y }
                            val maxAy = vertAnchors.maxOf { it.y }
                            val aw = (maxAx - minAx).takeIf { it > 0.001f } ?: 1f
                            val ah = (maxAy - minAy).takeIf { it > 0.001f } ?: 1f
                            val w = size.width - padX * 2f
                            val h = size.height - padY * 2f
                            vertAnchors.forEach { a ->
                                val cx = padX + (a.x - minAx) / aw * w
                                val cy = padY + (a.y - minAy) / ah * h
                                drawRect(
                                    color = canvasBg,
                                    topLeft = Offset(cx - 5.dp.toPx(), cy - 5.dp.toPx()),
                                    size = Size(10.dp.toPx(), 10.dp.toPx())
                                )
                                drawRoundRect(
                                    color = canvasCobalt,
                                    topLeft = Offset(cx - 5.dp.toPx(), cy - 5.dp.toPx()),
                                    size = Size(10.dp.toPx(), 10.dp.toPx()),
                                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                                    style = stroke
                                )
                            }
                        } else {
                            val left = ox + node.x * s
                            val top = oy + node.y * s
                            val w = nw * s
                            val h = nh * s
                            listOf(
                                Offset(left, top), Offset(left + w, top),
                                Offset(left + w, top + h), Offset(left, top + h)
                            ).forEach { p ->
                                drawRect(
                                    color = canvasBg,
                                    topLeft = Offset(p.x - 5.dp.toPx(), p.y - 5.dp.toPx()),
                                    size = Size(10.dp.toPx(), 10.dp.toPx())
                                )
                                drawRoundRect(
                                    color = canvasCobalt,
                                    topLeft = Offset(p.x - 5.dp.toPx(), p.y - 5.dp.toPx()),
                                    size = Size(10.dp.toPx(), 10.dp.toPx()),
                                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                                    style = stroke
                                )
                            }
                        }
                    }
                    // Handle stems on the top vertex to echo the mockup pen edit state.
                    val topLeft = Offset(ox + node.x * s, oy + node.y * s)
                    val topW = Offset(ox + (node.x + nw) * s, oy + (node.y + nh * 0.45f) * s)
                    drawLine(canvasOutline.copy(alpha = 0.7f), topLeft, Offset(topLeft.x - 22.dp.toPx(), topLeft.y - 20.dp.toPx()), strokeWidth = 1.dp.toPx())
                    drawLine(canvasOutline.copy(alpha = 0.7f), topW, Offset(topW.x + 24.dp.toPx(), topW.y - 12.dp.toPx()), strokeWidth = 1.dp.toPx())
                    drawCircle(canvasCobalt, radius = 4.2.dp.toPx(), center = Offset(topLeft.x - 22.dp.toPx(), topLeft.y - 20.dp.toPx()))
                    drawCircle(canvasCobalt, radius = 4.2.dp.toPx(), center = Offset(topW.x + 24.dp.toPx(), topW.y - 12.dp.toPx()))
                    drawCircle(canvasInk, radius = 3.dp.toPx(), center = topLeft)
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("NODE", "DIRECT", "PEN").forEach { label ->
                    val on = label == "DIRECT"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (on) cobalt else MaterialTheme.colorScheme.background)
                            .border(1.dp, if (on) Color.Transparent else outline, RoundedCornerShape(5.dp))
                            .padding(horizontal = 4.dp, vertical = 2.5.dp)
                    ) {
                        MockupMono(
                            text = label,
                            size = 5.4.sp,
                            tracking = 0.45.sp,
                            color = if (on) (if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0xFF08102A) else Color.White) else muted,
                            weight = if (on) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                }
            }
            MockupMono(
                text = "${(state.viewport.zoom * 100).roundToInt()}%",
                size = 5.4.sp,
                tracking = 0.2.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 7.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf("NODES" to anchorNodes, "CURVES" to curveCount, "SUBPATHS" to subPaths).forEach { (label, value) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(fullCard())
                        .border(1.dp, outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    MockupMono(text = label, size = 5.2.sp, tracking = 0.55.sp)
                    Text(
                        text = value.toString(),
                        fontFamily = Mono,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Medium,
                        color = ink,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        MockupSection(title = "BOOLEAN", detail = "LIVE PATH", topPadding = 13.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BooleanOp.entries.forEach { op ->
                val selectedOp = activeOp == op
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selectedOp) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f) else fullCard())
                        .border(1.dp, if (selectedOp) MaterialTheme.colorScheme.outline.copy(alpha = 1.8f) else outline, RoundedCornerShape(10.dp))
                        .clickable {
                            activeOp = op
                            onApplyBooleanOp(op)
                        }
                        .testTag("vector_bool_${op.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BooleanGlyph(op = op, ink = ink, card = MaterialTheme.colorScheme.background)
                    MockupMono(
                        text = op.label.uppercase(),
                        size = 5.4.sp,
                        tracking = 0.35.sp,
                        color = if (selectedOp) ink else muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        MockupSection(title = "GEOMETRY", detail = "PX", topPadding = 13.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StaticField("X", (selected?.x ?: 0f).roundToInt().toString(), Modifier.weight(1f))
                StaticField("Y", (selected?.y ?: 0f).roundToInt().toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StaticField("WIDTH", (selected?.width ?: 0f).roundToInt().toString(), Modifier.weight(1f))
                StaticField("HEIGHT", (selected?.height ?: 0f).roundToInt().toString(), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StaticField("RADIUS", (selected?.cornerRadius ?: 0f).roundToInt().toString(), Modifier.weight(1f))
                StaticField("POINTS", pointCount.toString(), Modifier.weight(1f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Break apart",
                onClick = {
                    if (state.selectedIds.isEmpty()) onAnnounce("Select a layer to break apart.")
                    else { onUngroupSelected(); onAnnounce("Broke apart selection") }
                },
                modifier = Modifier.weight(1f),
                height = 35.dp,
                tag = "vector_break_apart"
            )
            FullButton(
                text = "Make compound",
                onClick = {
                    if (state.selectedIds.size < 2) onAnnounce("Select 2 layers to make a compound.")
                    else { onGroupSelected(); onAnnounce("Made compound selection") }
                },
                modifier = Modifier.weight(1f),
                ink = true,
                height = 35.dp,
                tag = "vector_make_compound"
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun BooleanGlyph(op: BooleanOp, ink: Color, card: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width
        val stroke = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = CornerRadius(w * 0.1f, w * 0.1f)
        val a = Offset(w * 0.15f, w * 0.15f)
        val b = Offset(w * 0.38f, w * 0.38f)
        val sz = Size(w * 0.47f, w * 0.47f)
        when (op) {
            BooleanOp.UNION -> {
                drawRoundRect(ink, a, sz, r, style = stroke)
                drawRoundRect(ink, b, sz, r, style = stroke)
            }
            BooleanOp.SUBTRACT -> {
                drawRoundRect(ink, a, sz, r, style = stroke)
                drawRoundRect(ink, b, sz, r, style = stroke)
                drawRect(card, b, sz)
            }
            BooleanOp.INTERSECT -> {
                drawRoundRect(ink, a, sz, r, style = Stroke(width = 1.1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.5f, 2.5f))))
                drawRoundRect(ink, b, sz, r, style = Stroke(width = 1.1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2.5f, 2.5f))))
                drawRect(ink.copy(alpha = 0.85f), b, sz)
            }
            BooleanOp.EXCLUDE -> {
                drawRoundRect(ink, a, sz, r, style = stroke)
                drawRoundRect(ink, b, sz, r, style = stroke)
                drawRect(card, b, sz)
                drawRoundRect(ink, b, sz, r, style = stroke)
            }
        }
    }
}

/* ------------------------------------------------------------ block detail */

@Composable
fun FullBlockDetailTab(
    state: StudioUiState,
    onDrop: (CatalogueItem) -> Unit,
    onEditInBench: (CatalogueItem) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val item = state.catalogueItems.firstOrNull { it.id == state.catalogueDetailId }
        ?: state.catalogueItems.firstOrNull()
    if (item == null) {
        FullSheetScaffold(
            title = "Block detail",
            meta = "KITS / BLOCK DETAIL",
            tabs = emptyList(),
            activeLabel = "",
            onBack = onBack,
            onTab = onTab,
            footerLeft = "NO BLOCKS",
            footerRight = "KITS"
        ) {
            Text(
                text = "No catalogue blocks loaded.",
                fontFamily = Jakarta,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val brand = item.brand.displayName()
    val defaultStyle = remember(item.id) { CatalogueRepository.defaultStyleFor(item) }
    val previewStyle = remember(defaultStyle) {
        defaultStyle.copy(bgHex = "#F7F5EF", surfaceHex = "#FFFFFF", inkHex = "#151513")
    }
    val benchPaper = Color(0xFFF7F5EF)
    val installLine = item.install.ifBlank { "${item.source}" }
    val codeText = buildString {
        append(installLine)
        if (item.deps.isNotEmpty()) append("\nDEPS  ").append(item.deps.joinToString(", "))
        if (item.source.isNotBlank()) append("\nSOURCE  ").append(item.source)
        append("\n<").append(item.name.replace(" ", "")).append(" />")
    }
    val fileCount = 1 + item.deps.size

    FullSheetScaffold(
        title = item.name,
        meta = "${brand.uppercase()} / BLOCK DETAIL",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Images" to SheetTab.IMAGES,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Kits",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "1 BLOCK · ${brand.uppercase()}",
        footerRight = "MIT · ${item.category.uppercase()}"
    ) {
        // 150 dp light bench with the real block preview.
        Box(
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(benchPaper)
                .border(1.dp, outline, RoundedCornerShape(14.dp))
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val blockWidth = 320.dp
                val widthPx = with(density) { blockWidth.toPx() }
                val targetHeightPx = with(density) { 136.dp.toPx() }
                var contentHeightPx by remember(item.id) { mutableStateOf(0) }
                val fitWidth = constraints.maxWidth.toFloat() / widthPx
                val fitHeight = if (contentHeightPx > 0) targetHeightPx / contentHeightPx else 1f
                val scale = min(fitWidth, fitHeight).coerceAtMost(1f)
                EditableBlockRenderer(
                    item = item,
                    style = previewStyle,
                    interactive = false,
                    modifier = Modifier
                        .width(blockWidth)
                        .onSizeChanged { contentHeightPx = it.height }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        )
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xB3FFFFFF))
                    .border(1.dp, Color(0x2E141210), RoundedCornerShape(99.dp))
                    .padding(horizontal = 5.dp, vertical = 2.5.dp)
            ) {
                Text(
                    text = brand,
                    fontFamily = Mono,
                    fontSize = 5.4.sp,
                    letterSpacing = 0.4.sp,
                    color = Color(0xFF3B3833)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.45).sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.description,
                    fontFamily = Jakarta,
                    fontSize = 7.6.sp,
                    lineHeight = 10.6.sp,
                    color = muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .border(1.dp, outline, RoundedCornerShape(99.dp))
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                MockupMono(text = "MIT", size = 5.7.sp, tracking = 0.5.sp, color = ink)
            }
        }

        FullCardBox(modifier = Modifier.padding(top = 9.dp), padding = 1.dp) {
            Column(modifier = Modifier.padding(horizontal = 11.dp)) {
                DetailRow("Brand", brand, mono = false, ink = ink, first = true)
                DetailRow("Category", item.category, mono = false, ink = ink)
                DetailRow("Kind", item.kind.uppercase(), mono = false, ink = ink)
                DetailRow("Source", item.source.ifBlank { "local" }, mono = true, ink = ink, last = true)
            }
        }

        MockupSection(title = "PROPS", detail = "4 KNOBS", topPadding = 13.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PropField("SIZE", "${defaultStyle.size} · ${defaultStyle.weight}", Modifier.weight(1f))
                PropField("RADIUS", "${defaultStyle.radius}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(33.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(fullCard())
                        .border(1.dp, outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    MockupMono(text = "COLOR", size = 5.3.sp, tracking = 0.55.sp)
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .size(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(parseHexColor(defaultStyle.accentHex))
                            .border(1.dp, Color(0x26000000), RoundedCornerShape(4.dp))
                    )
                }
                PropField("SHADOW", defaultStyle.shadow.label.uppercase(), Modifier.weight(1f))
            }
        }

        MockupSection(title = "CODE", detail = "MIT · $fileCount FILE${if (fileCount == 1) "" else "S"}", topPadding = 13.dp)
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0x33000000) else Color(0x0B121211))
                .border(1.dp, outline, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            Text(
                text = codeText,
                fontFamily = Mono,
                fontSize = 5.8.sp,
                lineHeight = 9.9.sp,
                color = muted,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Drop on board",
                onClick = { onDrop(item) },
                modifier = Modifier.weight(1.35f),
                cobalt = true,
                height = 35.dp,
                tag = "block_detail_drop"
            )
            FullButton(
                text = "Copy code",
                onClick = {
                    clipboard.setText(AnnotatedString(installLine))
                    onAnnounce("Copied ${item.name} install command")
                },
                modifier = Modifier.weight(1f),
                height = 35.dp,
                tag = "block_detail_copy"
            )
        }

        MockupSection(title = "MORE BLOCK ACTIONS", detail = "BELOW MOCKUP", topPadding = 18.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FullButton(
                    text = "Edit in Bench",
                    onClick = { onEditInBench(item) },
                    modifier = Modifier.weight(1f),
                    height = 34.dp,
                    tag = "catalogue_edit_bench_${item.id}"
                )
                FullButton(
                    text = "Copy install",
                    onClick = {
                        clipboard.setText(AnnotatedString(installLine))
                        onAnnounce("Copied install command")
                    },
                    modifier = Modifier.weight(1f),
                    height = 34.dp
                )
            }
            MockupMono(
                text = buildString {
                    append(item.brand.name.uppercase()).append(" · ").append(item.kind.uppercase())
                    if (item.deps.isNotEmpty()) append(" · DEPS ").append(item.deps.joinToString(", ").uppercase())
                    if (item.source.isNotBlank()) append(" · ").append(item.source.uppercase())
                },
                size = 5.7.sp,
                tracking = 0.45.sp,
                maxLines = 3,
                modifier = Modifier.padding(top = 7.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean, ink: Color, first: Boolean = false, last: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().height(29.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontFamily = Jakarta, fontSize = 7.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (mono) {
            Box(
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                MockupMono(text = value, size = 6.2.sp, tracking = 0.3.sp, maxLines = 1)
            }
        } else {
            Text(
                text = value,
                fontFamily = Mono,
                fontSize = 6.2.sp,
                letterSpacing = 0.2.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End
            )
        }
    }
}

@Composable
private fun PropField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(33.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(fullCard())
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MockupMono(text = label, size = 5.3.sp, tracking = 0.55.sp)
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 7.6.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
