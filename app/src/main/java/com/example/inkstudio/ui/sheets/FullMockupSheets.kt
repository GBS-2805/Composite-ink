package com.example.inkstudio.ui.sheets

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.MockupSwitch
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.StudioColors
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

/** Tabs that render as full 393 x 852 mockup pages instead of the bottom sheet. */
val FullPageSheetTabs: Set<SheetTab> = setOf(
    SheetTab.KITS,
    SheetTab.STYLES,
    SheetTab.MOTION,
    SheetTab.IMAGES,
    SheetTab.ASSETS,
    SheetTab.COLORS,
    SheetTab.SHAPES,
    SheetTab.BLOCKS,
    SheetTab.FIGMA,
    SheetTab.TIMELINE,
    SheetTab.INSPECTOR,
    SheetTab.LAYERS,
    SheetTab.EXPORT,
    SheetTab.SHARE,
    SheetTab.VECTOR,
    SheetTab.BLOCK_DETAIL
)

private fun seconds(ms: Long): String = "%.2fs".format(ms / 1000f)
private fun seconds2(ms: Long): String = "%.2f".format(ms / 1000f)

@Composable
internal fun fullCobalt(): Color =
    if (MaterialTheme.colorScheme.background.luminanceIsDark()) StudioColors.MockupCobalt else Color(0xFF2457D6)

@Composable
internal fun fullLav(): Color =
    if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0xFFE2B6F6) else Color(0xFFB583CE)

internal fun Color.luminanceIsDark(): Boolean = (0.2126f * red + 0.7152f * green + 0.0722f * blue) < 0.5f

/** dotted chevron from `_sheet.css .di` used on full-page back circles. */
@Composable
private fun DottedBack() {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(modifier = Modifier.size(18.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.12f)
            lineTo(size.width * 0.34f, size.height * 0.5f)
            lineTo(size.width * 0.62f, size.height * 0.88f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = 2.0.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.2f, 4.0.dp.toPx()), 0f)
            )
        )
    }
}

@Composable
private fun DottedClose() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = Modifier.size(14.dp)) {
        val effect = PathEffect.dashPathEffect(floatArrayOf(0.2f, 3.4.dp.toPx()), 0f)
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, pathEffect = effect)
        drawLine(color, Offset(size.width * 0.2f, size.height * 0.2f), Offset(size.width * 0.8f, size.height * 0.8f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round, pathEffect = effect)
        drawLine(color, Offset(size.width * 0.8f, size.height * 0.2f), Offset(size.width * 0.2f, size.height * 0.8f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round, pathEffect = effect)
    }
}

@Composable
private fun fullDashedBorder(color: Color, radius: Dp = 10.dp): Modifier =
    Modifier.drawBehind {
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(radius.toPx(), radius.toPx()),
            style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
            )
        )
    }

@Composable
internal fun FullButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    ink: Boolean = false,
    cobalt: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 35.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 7.8.sp,
    icon: ImageVector? = null,
    tag: String? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surface
        cobalt -> fullCobalt()
        ink -> MaterialTheme.colorScheme.onSurface
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        cobalt -> if (MaterialTheme.colorScheme.background.luminanceIsDark()) Color(0xFF08102A) else Color.White
        ink -> MaterialTheme.colorScheme.background
        primary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(
                if (!enabled || (!ink && !primary && !cobalt)) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
                else Modifier
            )
            .clickable(enabled = enabled, onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.padding(end = 5.dp).size(12.dp))
            }
            Text(
                text = text,
                fontFamily = Jakarta,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) fg else fg.copy(alpha = 0.4f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun FullPill(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 30.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 7.6.sp,
    tag: String? = null
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape)
            )
            .clickable(onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = Jakarta,
            fontSize = fontSize,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
internal fun FullSheetScaffold(
    title: String,
    meta: String,
    tabs: List<Pair<String, SheetTab?>>,
    activeLabel: String,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit,
    footerLeft: String,
    footerRight: String,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Amber sheet handle, then the mockup's 56 dp top bar.
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f), RoundedCornerShape(99.dp))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    .border(1.dp, outline, CircleShape)
                    .clickable(onClick = onBack)
                    .testTag("full_back"),
                contentAlignment = Alignment.Center
            ) { DottedBack() }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MockupMono(
                    text = meta,
                    size = 6.4.sp,
                    tracking = 1.0.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.dp, outline, CircleShape)
                    .clickable(onClick = onBack)
                    .testTag("full_close"),
                contentAlignment = Alignment.Center
            ) { DottedClose() }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(tabs, key = { it.first }) { (label, tab) ->
                    val selected = label == activeLabel
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !selected) { onTab(tab) }
                            .padding(horizontal = 9.dp)
                            .testTag("full_tab_${label.lowercase().replace("-", "")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = Jakarta,
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(outline))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 16.dp)
                .padding(top = 15.dp),
            content = content
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(fullCobalt(), CircleShape)
                )
                MockupMono(
                    text = footerLeft.uppercase(),
                    size = 6.2.sp,
                    tracking = 0.7.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            MockupMono(
                text = footerRight.uppercase(),
                size = 6.2.sp,
                tracking = 0.7.sp
            )
        }
    }
}

/* ------------------------------------------------------------------ assets */

private fun com.example.inkstudio.ui.studio.WebIconEntry.toAnchors(): List<PathAnchor> =
    anchors.mapIndexed { index, anchor ->
        PathAnchor(
            id = "${id}-$index",
            x = anchor.x,
            y = anchor.y,
            inX = anchor.inX,
            inY = anchor.inY,
            outX = anchor.outX,
            outY = anchor.outY,
            mode = when (anchor.mode) {
                "smooth" -> AnchorMode.SMOOTH
                "symmetric" -> AnchorMode.SYMMETRIC
                else -> AnchorMode.CORNER
            }
        )
    }

@Composable
fun FullAssetsTab(
    state: StudioUiState,
    onPickImageUri: (String) -> Unit,
    onPickSvgUri: (String) -> Unit,
    onImportDocument: (String) -> Unit,
    lastImportReport: com.example.inkstudio.engine.imports.ImportReport?,
    svgError: String?,
    onClearSvgError: () -> Unit,
    onInsertIcon: (String, List<PathAnchor>) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImageUri(uri.toString())
    }
    val svgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickSvgUri(uri.toString())
    }
    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportDocument(uri.toString())
    }
    val icons = remember { WebIcons.entries(context) }
    val media = state.nodes.filter { !it.imageUri.isNullOrBlank() }
    val segments = listOf("All", "Icons", "Media", "Sounds")
    var segment by remember { mutableStateOf("All") }
    val showIcons = segment == "Icons" || segment == "All"
    val showMedia = segment == "Media" || segment == "All"
    val showSounds = segment == "Sounds" || segment == "All"

    FullSheetScaffold(
        title = "Assets",
        meta = "LIBRARY / ALL MEDIA",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Images" to SheetTab.IMAGES,
            "Icons" to SheetTab.ICONS,
            "Kits" to SheetTab.KITS,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Icons",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${icons.size} ICONS · ${media.size} MEDIA · 0 SOUNDS",
        footerRight = "Tap to place"
    ) {
        // assets.html .seg: 4 filters. Icons shows the full 205 grid; All shows the three sections.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                .padding(2.5.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            segments.forEach { label ->
                val on = segment == label
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(25.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (on) MaterialTheme.colorScheme.onSurface else Color.Transparent)
                        .clickable { segment = label }
                        .testTag("assets_seg_${label.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = Jakarta,
                        fontSize = 7.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (on) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (showMedia) {
            MockupSection(title = "Media", detail = "${media.size} items")
            if (media.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp)
                        .height(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .then(fullDashedBorder(MaterialTheme.colorScheme.outline)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No image layers on this board yet.",
                        fontFamily = Jakarta,
                        fontSize = 7.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    media.chunked(3).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowItems.forEach { node ->
                                MediaTile(node = node, modifier = Modifier.weight(1f))
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullButton(
                    text = "Add image",
                    onClick = {
                        onClearSvgError()
                        photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f),
                    height = 30.dp,
                    fontSize = 7.sp,
                    tag = "pick_photo_button"
                )
                FullButton(
                    text = "Add SVG",
                    onClick = {
                        onClearSvgError()
                        svgLauncher.launch(arrayOf("image/svg+xml"))
                    },
                    modifier = Modifier.weight(1f),
                    height = 30.dp,
                    fontSize = 7.sp,
                    tag = "pick_svg_button"
                )
                FullButton(
                    text = "Import file",
                    onClick = { documentLauncher.launch(DOCUMENT_MIME_TYPES) },
                    modifier = Modifier.weight(1f),
                    height = 30.dp,
                    fontSize = 7.sp,
                    tag = "pick_document_button"
                )
            }
            svgError?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    fontFamily = Jakarta,
                    fontSize = 7.sp,
                    modifier = Modifier.padding(top = 6.dp).testTag("svg_import_error")
                )
            }
            lastImportReport?.let { report ->
                Box(modifier = Modifier.padding(top = 7.dp)) { ImportReportCard(report) }
            }
        }

        if (showIcons) {
            MockupSection(title = "Icons", detail = "${icons.size} marks")
            val visible = if (segment == "Icons") icons else icons.take(6)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visible.chunked(6).forEach { rowIcons ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowIcons.forEach { entry ->
                            val vector = remember(entry.id) { WebIcons.vector(context, entry.id) }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                                    .clickable { onInsertIcon(entry.name, entry.toAnchors()) }
                                    .testTag("assets_icon_${entry.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (vector != null) {
                                    Icon(
                                        vector,
                                        contentDescription = entry.name,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                } else {
                                    Text(
                                        entry.name.take(2),
                                        fontFamily = Jakarta,
                                        fontSize = 8.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        repeat(6 - rowIcons.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (showSounds) {
            MockupSection(title = "Sounds", detail = "0 synth")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .then(fullDashedBorder(MaterialTheme.colorScheme.outline)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No sound synths in this build.",
                    fontFamily = Jakarta,
                    fontSize = 7.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MediaTile(node: SceneNode, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            MockupMono(
                text = "IMG",
                size = 4.8.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .background(Color(0x8C0A0A0C), RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.dp, vertical = 1.5.dp)
            )
        }
        Text(
            text = node.name,
            fontFamily = Jakarta,
            fontSize = 6.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 5.dp, end = 5.dp, top = 3.dp, bottom = 4.dp)
        )
    }
}

/* ------------------------------------------------------------------ styles */

@Composable
fun FullStylesTab(
    state: StudioUiState,
    onApplyTokens: (com.example.inkstudio.model.DesignTokens) -> Unit,
    onSaveStyleSet: (String) -> Unit,
    onApplyStyleSet: (String) -> Unit,
    onDeleteStyleSet: (String) -> Unit,
    onOpenKits: () -> Unit,
    onOpenInspector: () -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var styleName by remember { mutableStateOf("") }
    val selectedBlock = state.nodes.firstOrNull { it.id in state.selectedIds && it.blockStyle != null }
    val textStyles = state.nodes
        .filter { it.type == NodeType.TEXT && !it.text.isNullOrBlank() }
        .map { Triple(it.fontFamily, it.fontSize, it.fontWeight) }
        .distinct()
        .sortedByDescending { it.second }
    val gradient = state.nodes.firstNotNullOfOrNull { it.fill.gradient }

    val tokenSwatches = listOf(
        state.tokens.primaryHex,
        state.tokens.accentHex,
        state.tokens.surfaceHex,
        state.tokens.inkHex,
        state.tokens.mutedHex
    )
    val tokenRows = listOf(
        "Primary" to state.tokens.primaryHex,
        "Accent" to state.tokens.accentHex,
        "Ink" to state.tokens.inkHex,
        "Surface" to state.tokens.surfaceHex
    )
    val stops: List<Pair<Float, String>> = gradient?.stops?.map { it.offset.coerceIn(0f, 1f) to it.colorHex }
        ?: listOf(0f to state.tokens.primaryHex, 1f to state.tokens.accentHex)
    val stopColors = stops.map { parseHexColor(it.second, Color.Gray) }

    FullSheetScaffold(
        title = "Styles",
        meta = "STYLES / COLOR & TYPE",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Styles" to SheetTab.STYLES,
            "Kits" to SheetTab.KITS,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Styles",
        onBack = onBack,
        onTab = onTab,
        footerLeft = state.tokens.name,
        footerRight = "5 colors · 1 gradient"
    ) {
        Text(
            text = state.tokens.name.uppercase(),
            fontFamily = Jakarta,
            fontSize = 20.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("styles_title")
        )
        Text(
            text = "Five colors, one gradient, ${textStyles.size.coerceAtLeast(4)} type steps. Applied to every new board.",
            fontFamily = Jakarta,
            fontSize = 8.4.sp,
            lineHeight = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp)
        )

        MockupSection(title = "Color", detail = "5 tokens", topPadding = 13.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tokenSwatches.forEach { hex ->
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(parseHexColor(hex, Color.Gray))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                    )
                    MockupMono(
                        text = hex.uppercase().removePrefix("#"),
                        size = 4.9.sp,
                        tracking = 0.1.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp)
        ) {
            tokenRows.forEachIndexed { index, (label, hex) ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                Row(
                    modifier = Modifier.fillMaxWidth().height(29.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, fontFamily = Jakarta, fontSize = 7.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MockupMono(text = hex.uppercase(), size = 6.2.sp, tracking = 0.4.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        MockupSection(
            title = "Gradient",
            detail = if (gradient == null) "token fallback" else "${gradient.angle.roundToInt()}° · ${stops.size} stops",
            topPadding = 13.dp
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(52.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.horizontalGradient(stopColors))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
        ) {
            val w = maxWidth
            stops.forEach { (offset, _) ->
                Box(
                    modifier = Modifier
                        .offsetX((w - 12.dp) * offset)
                        .padding(top = 20.dp)
                        .size(12.dp)
                        .background(Color.White.copy(alpha = 0.75f), CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stops.forEach { (offset, hex) ->
                MockupMono(
                    text = "${(offset * 100).roundToInt()}% ${hex.uppercase().removePrefix("#")}",
                    size = 5.1.sp,
                    tracking = 0.2.sp
                )
            }
        }

        MockupSection(title = "Type", detail = "Jakarta", topPadding = 13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 11.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Aa",
                fontFamily = Jakarta,
                fontSize = 54.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-3).sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(modifier = Modifier.weight(1f).padding(bottom = 2.dp)) {
                Text(
                    text = "Plus Jakarta Sans",
                    fontFamily = Jakarta,
                    fontSize = 8.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MockupMono(
                    text = "VARIABLE · 200–800 · 1.02 LH",
                    size = 5.5.sp,
                    tracking = 0.3.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            MockupMono(text = "4 STYLES", size = 5.5.sp, tracking = 0.4.sp)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp)
        ) {
            val rows: List<Pair<String, String>> = if (textStyles.isEmpty()) {
                listOf(
                    "Display" to "24 / 800",
                    "Heading" to "15 / 700",
                    "Body" to "13 / 400",
                    "Mono" to "10 / 500"
                )
            } else {
                textStyles.take(4).map { (family, size, weight) ->
                    val label = when {
                        size >= 36f -> "Display"
                        size >= 18f -> "Heading"
                        size >= 9.5f -> "Body"
                        else -> family?.let { "Mono" } ?: "Mono"
                    }
                    label to "${size.roundToInt()} / $weight"
                }
            }
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                Row(
                    modifier = Modifier.fillMaxWidth().height(29.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        label,
                        fontFamily = Jakarta,
                        fontSize = 8.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    MockupMono(text = value, size = 6.2.sp, tracking = 0.4.sp)
                }
            }
        }

        // .acts: mockup two-column action row. Every existing action is kept.
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Copy tokens",
                onClick = {
                    val css = ":root {\n" + listOf(
                        "primary" to state.tokens.primaryHex,
                        "accent" to state.tokens.accentHex,
                        "surface" to state.tokens.surfaceHex,
                        "ink" to state.tokens.inkHex,
                        "muted" to state.tokens.mutedHex
                    ).joinToString("\n") { "  --${it.first}: ${it.second};" } + "\n}"
                    clipboard.setText(AnnotatedString(css))
                    onAnnounce("Style tokens copied")
                },
                modifier = Modifier.weight(1f),
                tag = "styles_copy_tokens"
            )
            FullButton(
                text = "Apply tokens",
                onClick = { onApplyTokens(state.tokens) },
                modifier = Modifier.weight(1f),
                ink = true,
                tag = "styles_apply_tokens"
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Kits palettes",
                onClick = onOpenKits,
                modifier = Modifier.weight(1f),
                height = 30.dp,
                fontSize = 7.2.sp,
                tag = "styles_open_kits"
            )
            FullButton(
                text = "Inspector type",
                onClick = onOpenInspector,
                modifier = Modifier.weight(1f),
                height = 30.dp,
                fontSize = 7.2.sp,
                tag = "styles_open_inspector"
            )
        }

        // Saved style sets: below the mockup layout so every save/apply/delete action stays.
        MockupSection(title = "Saved style sets", detail = "${state.styleSets.size} sets", topPadding = 14.dp)
        Text(
            text = if (selectedBlock == null) {
                "No component block selected. Save the board tokens, or select a block to save its full style."
            } else {
                "${selectedBlock.name} will be saved with the board tokens. Apply the set to another block later."
            },
            fontFamily = Jakarta,
            fontSize = 7.4.sp,
            lineHeight = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(34.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(9.dp))
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (styleName.isEmpty()) {
                    Text(
                        text = "Save style as… (${selectedBlock?.blockStyle?.title ?: state.tokens.name})",
                        fontFamily = Jakarta,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = styleName,
                    onValueChange = { styleName = it.take(48) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Jakarta, fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth().testTag("styles_set_name")
                )
            }
        }
        FullButton(
            text = if (selectedBlock == null) "Save style" else "Save block style",
            onClick = {
                if (styleName.isNotBlank()) {
                    onSaveStyleSet(styleName)
                    styleName = ""
                }
            },
            enabled = styleName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            ink = true,
            tag = "styles_save_set"
        )
        state.styleSets.forEach { set ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .padding(start = 9.dp, end = 5.dp, top = 7.dp, bottom = 7.dp)
                    .testTag("styles_set_${set.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(set.name, fontFamily = Jakarta, fontSize = 8.2.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    MockupMono(
                        text = if (set.blockStyle == null) "BOARD TOKENS" else "BLOCK + BOARD TOKENS",
                        size = 5.4.sp,
                        tracking = 0.4.sp
                    )
                }
                FullButton(
                    text = "Apply",
                    onClick = { onApplyStyleSet(set.id) },
                    height = 26.dp,
                    fontSize = 6.6.sp,
                    tag = "styles_apply_set_${set.id}"
                )
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDeleteStyleSet(set.id) }
                        .padding(horizontal = 6.dp)
                        .testTag("styles_delete_set_${set.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Delete", fontFamily = Jakarta, fontSize = 6.6.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun Modifier.offsetX(x: Dp): Modifier =
    this.offset(x = x)

/* ------------------------------------------------------------------ motion */

private fun easingCurve(e: EasingType): String = when (e) {
    EasingType.EXPO_OUT -> "cubic-bezier(0.16, 1, 0.3, 1)"
    EasingType.QUINT_OUT -> "cubic-bezier(0.22, 1, 0.36, 1)"
    EasingType.SPRING -> "stiffness 120 · damping 14"
    EasingType.OVERSHOOT -> "cubic-bezier(0.34, 1.56, 0.64, 1)"
    EasingType.ELASTIC -> "cubic-bezier(0.68, -0.55, 0.27, 1.55)"
}

private val springLabelOrder = listOf(
    EasingType.SPRING to "Spring",
    EasingType.EXPO_OUT to "Expo-Out",
    EasingType.QUINT_OUT to "Quint-Out",
    EasingType.OVERSHOOT to "Overshoot",
    EasingType.ELASTIC to "Elastic"
)

@Composable
private fun CodePanel(
    title: String,
    code: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupMono(text = title.uppercase(), size = 6.2.sp, tracking = 0.7.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Close",
                fontFamily = Jakarta,
                fontSize = 6.8.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(onClick = onClose).padding(3.dp)
            )
        }
        Text(
            text = code,
            fontFamily = Mono,
            fontSize = 5.8.sp,
            lineHeight = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 10,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("code_panel_body")
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FullButton(text = "Copy code", onClick = onCopy, modifier = Modifier.weight(1f), height = 30.dp, fontSize = 7.sp)
            FullButton(text = "Share code", onClick = onShare, modifier = Modifier.weight(1f), height = 30.dp, fontSize = 7.sp, ink = true)
        }
    }
}

@Composable
private fun MotionPlayerCard(
    state: StudioUiState,
    onTogglePlay: () -> Unit,
    onScrubTime: (Long) -> Unit,
    onSetMotionParams: (Long?, Int?, Boolean?, Boolean?) -> Unit
) {
    val m = state.motion
    val duration = m.durationMs.coerceAtLeast(1L)
    val fraction = (m.currentTimeMs.toFloat() / duration).coerceIn(0f, 1f)
    val cobalt = fullCobalt()
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(cobalt)
                    .clickable(onClick = onTogglePlay)
                    .padding(start = 9.dp, end = 12.dp)
                    .testTag("motion_play"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        if (m.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF08102A),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (m.isPlaying) "Pause" else "Play",
                        fontFamily = Jakarta,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF08102A)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(seconds(m.currentTimeMs), fontFamily = Mono, fontSize = 7.sp, letterSpacing = 0.3.sp, fontWeight = FontWeight.Medium, color = ink)
                Text(" / ${seconds(m.durationMs)}", fontFamily = Mono, fontSize = 7.sp, letterSpacing = 0.3.sp, color = muted)
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp))
                    .clickable { onSetMotionParams(null, null, null, !m.cutOnMotion) }
                    .padding(horizontal = 8.dp)
                    .testTag("motion_cut"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                MockupMono(text = "CUT-ON-MOTION", size = 5.9.sp, tracking = 0.4.sp)
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 13.dp)
                .height(14.dp)
                .pointerInput(duration, m.currentTimeMs) {
                    detectTapGestures { pos ->
                        onScrubTime((pos.x / size.width * duration).toLong())
                    }
                }
                .pointerInput(duration) {
                    detectDragGestures { change, _ ->
                        onScrubTime((change.position.x / size.width * duration).toLong())
                    }
                }
        ) {
            val w = maxWidth
            val h = 12.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.CenterStart)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            )
            Box(
                modifier = Modifier
                    .width(w * fraction)
                    .height(3.dp)
                    .align(Alignment.CenterStart)
                    .background(ink.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) {
                    Box(Modifier.width(1.5.dp).height(9.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.9f), RoundedCornerShape(2.dp)))
                }
            }
            Box(
                modifier = Modifier
                    .offsetX((w - 11.dp) * fraction)
                    .size(11.dp)
                    .align(Alignment.CenterStart)
                    .background(cobalt, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                MockupMono(text = "${(duration * f).toInt()}ms", size = 5.6.sp, tracking = 0.2.sp)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outline, shape = RoundedCornerShape(0.dp))
                .padding(top = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                MockupMono(text = "BEAT GRID ", size = 6.2.sp, tracking = 0.3.sp)
                MockupMono(text = "${m.bpm} BPM", size = 6.2.sp, tracking = 0.3.sp, color = ink)
            }
            Row(modifier = Modifier.clickable { onSetMotionParams(null, null, !m.beatSnap, null) }.testTag("motion_beat_snap")) {
                MockupMono(text = "BEAT SNAP ", size = 6.2.sp, tracking = 0.3.sp)
                MockupMono(text = if (m.beatSnap) "ON" else "OFF", size = 6.2.sp, tracking = 0.3.sp, color = ink)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullMotionTab(
    state: StudioUiState,
    onSetMotionParams: (Long?, Int?, Boolean?, Boolean?) -> Unit,
    onSetMotionLoop: (Boolean) -> Unit,
    onAddKeyframe: (KeyframeProperty?, EasingType) -> Unit,
    onApplyKineticPreset: (MotionEngine.KineticPresetId) -> Unit,
    onApplyBreathingSpring: () -> Unit,
    onToggleEffectAtom: (com.example.inkstudio.model.MotionAtomType) -> Unit,
    onTogglePlay: () -> Unit,
    onScrubTime: (Long) -> Unit,
    onOpenTimeline: () -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedEasing by remember { mutableStateOf(EasingType.SPRING) }
    var codeTitle by remember { mutableStateOf<String?>(null) }
    var codeBody by remember { mutableStateOf("") }
    val m = state.motion
    val selNode = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
    val cobalt = fullCobalt()

    FullSheetScaffold(
        title = "Motion",
        meta = "MOTION / BOARD",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Images" to SheetTab.IMAGES,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Motion",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${seconds(state.motion.currentTimeMs)} / ${seconds(state.motion.durationMs)}",
        footerRight = "GSAP · Lottie · Timeline"
    ) {
        Text(
            text = "Set it in motion.",
            fontFamily = Jakarta,
            fontSize = 27.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.3).sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("motion_title")
        )
        Text(
            text = "Play the beat. Shape the spring. Send the timeline.",
            fontFamily = Jakarta,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 5.dp)
        )

        MotionPlayerCard(
            state = state,
            onTogglePlay = onTogglePlay,
            onScrubTime = onScrubTime,
            onSetMotionParams = onSetMotionParams
        )

        MockupSection(title = "Non-linear easing & stagger", detail = selectedEasing.label, topPadding = 13.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            springLabelOrder.forEach { (easing, label) ->
                FullPill(
                    text = label,
                    selected = selectedEasing == easing,
                    onClick = { selectedEasing = easing },
                    tag = "motion_easing_${easing.name.lowercase()}"
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .then(fullDashedBorder(MaterialTheme.colorScheme.outline))
                .padding(horizontal = 11.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (selNode == null) {
                    "Select an object to add keyframes or apply spring breathing."
                } else {
                    "${selNode.name} selected. Tap a spring, then add a keyframe. ${selNode.keyframes.values.sumOf { it.size }} keyframes on this layer."
                },
                fontFamily = Jakarta,
                fontSize = 7.6.sp,
                lineHeight = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupMono(text = "EXPORT TIMELINE", size = 6.4.sp, tracking = 1.1.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f), weight = FontWeight.Medium)
            Box(
                modifier = Modifier.clickable(onClick = onOpenTimeline).testTag("motion_open_timeline").padding(2.dp)
            ) {
                MockupMono(text = "TIMELINE ›", size = 6.0.sp, tracking = 0.6.sp, color = cobalt, weight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Export GSAP",
                onClick = {
                    codeTitle = "GSAP Timeline Export"
                    codeBody = MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs)
                },
                modifier = Modifier.weight(1f),
                height = 36.dp,
                cobalt = true,
                icon = Icons.Rounded.Code,
                tag = "export_gsap_button"
            )
            FullButton(
                text = "Export Lottie",
                onClick = {
                    codeTitle = "Lottie JSON Export"
                    codeBody = MotionEngine.exportLottieJson(state.nodes, state.artboard, state.motion.durationMs)
                },
                modifier = Modifier.weight(1f),
                height = 36.dp,
                tag = "export_lottie_button"
            )
        }
        codeTitle?.let { title ->
            CodePanel(
                title = title,
                code = codeBody,
                onCopy = {
                    clipboard.setText(AnnotatedString(codeBody))
                    onAnnounce("$title copied")
                    codeTitle = null
                },
                onShare = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, codeBody)
                    }
                    context.startActivity(Intent.createChooser(send, title))
                },
                onClose = { codeTitle = null }
            )
        }

        // Below the mockup fold: the tempo, keyframe and preset controls that already existed.
        Spacer(Modifier.height(330.dp))
        MockupSection(title = "Timeline engine & tempo", detail = "Duration", topPadding = 0.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(1200L to "1.2s", 2400L to "2.4s", 4000L to "4.0s", 6000L to "6.0s").forEach { (ms, label) ->
                FullPill(
                    text = label,
                    selected = state.motion.durationMs == ms,
                    onClick = { onSetMotionParams(ms, null, null, null) },
                    height = 28.dp,
                    fontSize = 7.2.sp
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp)
        ) {
            FullSwitchRow("Loop timeline", state.motion.loop, onSetMotionLoop, "motion_loop")
            FullSwitchRow("Beat snap (${state.motion.bpm} BPM)", state.motion.beatSnap, { onSetMotionParams(null, null, it, null) }, "motion_beat_snap_row")
            FullSwitchRow("Cut-on-motion (12fps stepped)", state.motion.cutOnMotion, { onSetMotionParams(null, null, null, it) }, "motion_cut_row")
        }
        MockupSection(title = "Add keyframe", detail = selectedEasing.label, topPadding = 14.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            KeyframeProperty.entries.forEach { prop ->
                FullPill(
                    text = "+ ${prop.name}",
                    onClick = { onAddKeyframe(prop, selectedEasing) },
                    height = 28.dp,
                    fontSize = 7.0.sp
                )
            }
        }
        MockupSection(title = "Kinetic presets & motion atoms", detail = "Spring", topPadding = 14.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MotionEngine.KineticPresetId.entries.forEach { preset ->
                FullPill(
                    text = preset.label,
                    onClick = { onApplyKineticPreset(preset) },
                    height = 28.dp,
                    fontSize = 7.0.sp
                )
            }
            FullPill(
                text = "Breathing Spring",
                onClick = onApplyBreathingSpring,
                height = 28.dp,
                fontSize = 7.0.sp
            )
            com.example.inkstudio.model.MotionAtomType.entries.forEach { atom ->
                FullPill(
                    text = atom.title,
                    selected = selNode?.effects?.contains(atom) == true,
                    onClick = { onToggleEffectAtom(atom) },
                    height = 28.dp,
                    fontSize = 7.0.sp
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun FullSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(34.dp).testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 7.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MockupSwitch(checked = checked, onCheckedChange = onChange)
    }
}

/* ---------------------------------------------------------------- timeline */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullTimelineTab(
    state: StudioUiState,
    onTogglePlay: () -> Unit,
    onScrubTime: (Long) -> Unit,
    onSetMotionParams: (Long?, Int?, Boolean?, Boolean?) -> Unit,
    onSetMotionLoop: (Boolean) -> Unit,
    onAddKeyframe: (KeyframeProperty?, EasingType) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val m = state.motion
    val duration = m.durationMs.coerceAtLeast(1L)
    val fraction = (m.currentTimeMs.toFloat() / duration).coerceIn(0f, 1f)
    val node = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() } ?: state.nodes.firstOrNull()
    var selectedEasing by remember { mutableStateOf(EasingType.SPRING) }
    var codeVisible by remember { mutableStateOf(false) }
    val cobalt = fullCobalt()
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline

    val allKeyframes = node?.keyframes?.values?.flatten()?.sortedBy { it.timeMs } ?: emptyList()
    val nearest = allKeyframes.minByOrNull { kotlin.math.abs(it.timeMs - m.currentTimeMs) }
    val shownEasing = nearest?.easing ?: selectedEasing
    val tracks = listOf(
        Triple("POSITION", fullLav(), listOf(KeyframeProperty.X, KeyframeProperty.Y)),
        Triple("SCALE", cobalt, listOf(KeyframeProperty.SCALE)),
        Triple("OPACITY", MaterialTheme.colorScheme.primary, listOf(KeyframeProperty.OPACITY))
    )
    val gsapCode = remember(state.nodes, state.motion.durationMs) {
        MotionEngine.exportGsapCode(state.nodes, state.motion.durationMs)
    }

    FullSheetScaffold(
        title = "Timeline",
        meta = "MOTION / KEYFRAMES",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Motion" to SheetTab.MOTION,
            "Layers" to SheetTab.LAYERS,
            "Kits" to SheetTab.KITS
        ),
        activeLabel = "Motion",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${seconds2(state.motion.durationMs).uppercase()}S · ${tracks.size} TRACKS",
        footerRight = "${shownEasing.label} · ${m.bpm} BPM"
    ) {
        Text(
            text = "Three moves, one beat.",
            fontFamily = Jakarta,
            fontSize = 27.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1.3).sp,
            color = ink,
            modifier = Modifier.testTag("timeline_title")
        )
        Text(
            text = "Keyframes on ${node?.name ?: "the selected card"}. Tap a lane to scrub time.",
            fontFamily = Jakarta,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            color = muted,
            modifier = Modifier.padding(top = 5.dp)
        )

        // .prow
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(cobalt)
                    .clickable(onClick = onTogglePlay)
                    .padding(start = 9.dp, end = 12.dp)
                    .testTag("timeline_play"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        if (m.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF08102A),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = if (m.isPlaying) "Pause" else "Play",
                        fontFamily = Jakarta,
                        fontSize = 8.6.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF08102A)
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(seconds(m.currentTimeMs), fontFamily = Mono, fontSize = 6.4.sp, letterSpacing = 0.3.sp, fontWeight = FontWeight.Medium, color = ink)
                Text(" / ${seconds(m.durationMs)}", fontFamily = Mono, fontSize = 6.4.sp, letterSpacing = 0.3.sp, color = muted)
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, outline, RoundedCornerShape(6.dp))
                    .clickable { onSetMotionParams(null, null, !m.beatSnap, null) }
                    .padding(horizontal = 6.dp)
                    .testTag("timeline_bpm"),
                contentAlignment = Alignment.Center
            ) {
                MockupMono(
                    text = "${m.bpm} BPM · SNAP ${if (m.beatSnap) "ON" else "OFF"}",
                    size = 5.9.sp,
                    tracking = 0.4.sp
                )
            }
        }

        // .tl timeline card
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 11.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, outline, RoundedCornerShape(13.dp))
                .padding(start = 9.dp, end = 9.dp, top = 9.dp, bottom = 10.dp)
        ) {
            val laneW = maxWidth - 59.dp
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 59.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                        MockupMono(text = "%.2f".format(f * duration / 1000f), size = 5.2.sp, tracking = 0.2.sp)
                    }
                }
                tracks.forEachIndexed { index, (label, dot, props) ->
                    if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(31.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.width(52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(4.dp).background(dot, CircleShape))
                            MockupMono(text = label, size = 5.5.sp, tracking = 0.35.sp)
                        }
                        val kfs = props.flatMap { node?.keyframes?.get(it).orEmpty() }
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(31.dp)
                                .pointerInput(duration) {
                                    detectTapGestures { pos ->
                                        onScrubTime((pos.x / size.width * duration).toLong())
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            // quarter grid lines
                            for (q in 1..3) {
                                drawLine(outline, Offset(w * q / 4f, 0f), Offset(w * q / 4f, h), 1f)
                            }
                            drawLine(outline.copy(alpha = 0.9f), Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
                            if (label == "OPACITY" && kfs.isNotEmpty()) {
                                val endX = (kfs.maxOf { it.timeMs }.toFloat() / duration).coerceIn(0f, 1f) * w
                                drawRoundRect(
                                    color = cobalt.copy(alpha = 0.35f),
                                    topLeft = Offset(0f, h / 2f - 4.5.dp.toPx()),
                                    size = Size(endX, 9.dp.toPx()),
                                    cornerRadius = CornerRadius(3.dp.toPx())
                                )
                                drawRoundRect(
                                    color = cobalt.copy(alpha = 0.6f),
                                    topLeft = Offset(0f, h / 2f - 4.5.dp.toPx()),
                                    size = Size(endX, 9.dp.toPx()),
                                    cornerRadius = CornerRadius(3.dp.toPx()),
                                    style = Stroke(1.dp.toPx())
                                )
                            }
                            kfs.forEach { kf ->
                                val x = (kf.timeMs.toFloat() / duration).coerceIn(0f, 1f) * w
                                val past = kf.timeMs <= m.currentTimeMs
                                val c = if (past) cobalt else ink
                                val side = 7.dp.toPx()
                                rotate(45f, pivot = Offset(x, h / 2f)) {
                                    drawRoundRect(
                                        color = c,
                                        topLeft = Offset(x - side / 2f, h / 2f - side / 2f),
                                        size = Size(side, side),
                                        cornerRadius = CornerRadius(1.5.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // amber playhead across the lanes
            val x = 59.dp + laneW * fraction
            Box(
                modifier = Modifier
                    .offsetX(x)
                    .padding(top = 28.dp)
                    .width(1.dp)
                    .height(88.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .offsetX(x - 3.dp)
                    .padding(top = 24.dp)
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
        }
        if (node == null || allKeyframes.isEmpty()) {
            Text(
                text = if (node == null) "No layer on this board. Add a layer, then set keyframes in Motion."
                else "No keyframes on ${node.name} yet. Move the playhead and tap Add keyframe.",
                fontFamily = Jakarta,
                fontSize = 7.4.sp,
                lineHeight = 11.sp,
                color = muted,
                modifier = Modifier.padding(top = 7.dp)
            )
        }

        MockupSection(title = "Easing", detail = "${selectedEasing.label} · ${m.bpm}", topPadding = 11.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, outline, RoundedCornerShape(9.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        cubicTo(size.width * 0.65f, size.height, size.width * 0.5f, 0f, size.width, 0f)
                    }
                    drawPath(path, color = ink.copy(alpha = 0.75f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(ink, radius = 2.4.dp.toPx(), center = Offset(0f, size.height))
                    drawCircle(ink, radius = 2.4.dp.toPx(), center = Offset(size.width, 0f))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shownEasing.label.replace("Out", "-out").replace("Over", "over").replace("Overshoot", "Overshoot").let {
                        if (shownEasing == EasingType.EXPO_OUT) "Expo-out" else it
                    },
                    fontFamily = Jakarta,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink
                )
                MockupMono(
                    text = easingCurve(shownEasing),
                    size = 5.6.sp,
                    tracking = 0.2.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FullPill(
                    text = "Spring",
                    selected = selectedEasing == EasingType.SPRING,
                    onClick = { selectedEasing = EasingType.SPRING },
                    height = 25.dp,
                    fontSize = 7.0.sp
                )
                FullPill(
                    text = "Expo",
                    selected = selectedEasing == EasingType.EXPO_OUT,
                    onClick = { selectedEasing = EasingType.EXPO_OUT },
                    height = 25.dp,
                    fontSize = 7.0.sp
                )
            }
        }

        val kfIndex = if (nearest == null) 0 else allKeyframes.indexOf(nearest) + 1
        val kfProp = nearest?.let { k ->
            node?.keyframes?.entries?.firstOrNull { k in it.value }?.key
        }
        MockupSection(
            title = if (nearest == null) "Keyframes" else "Keyframe ${kfIndex.toString().padStart(2, '0')} / ${allKeyframes.size.toString().padStart(2, '0')}",
            detail = if (nearest == null) "None" else (kfProp?.name ?: "Track")
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimelineField("TIME", seconds(nearest?.timeMs ?: m.currentTimeMs), Modifier.weight(1f))
            TimelineField("X", "${(node?.x ?: 0f).roundToInt()}", Modifier.weight(1f))
            TimelineField("Y", "${(node?.y ?: 0f).roundToInt()}", Modifier.weight(1f))
            TimelineField("EASE", nearest?.easing?.id?.uppercase() ?: selectedEasing.id.uppercase(), Modifier.weight(1f))
        }

        MockupSection(
            title = "Playback",
            detail = "Frame ${(((m.currentTimeMs / 1000f) * 12f).toInt() + 1).toString().padStart(2, '0')}"
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(31.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Loop", fontFamily = Jakarta, fontSize = 7.8.sp, color = muted)
                MockupSwitch(checked = m.loop, onCheckedChange = onSetMotionLoop)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
            TimelineRow("Speed", "1.0×")
            Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
            TimelineRow("Direction", "Normal")
            Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
            TimelineRow("Duration", seconds(m.durationMs), onClick = {
                val order = listOf(1200L, 2400L, 4000L, 6000L)
                val next = order[(order.indexOf(m.durationMs).coerceAtLeast(0) + 1) % order.size]
                onSetMotionParams(next, null, null, null)
            })
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            FullButton(
                text = "Add keyframe",
                onClick = { onAddKeyframe(null, selectedEasing) },
                modifier = Modifier.weight(1f),
                tag = "timeline_add_keyframe"
            )
            FullButton(
                text = "Export GSAP",
                onClick = { codeVisible = true },
                modifier = Modifier.weight(1f),
                ink = true,
                tag = "timeline_export_gsap"
            )
        }
        if (codeVisible) {
            CodePanel(
                title = "GSAP Timeline Export",
                code = gsapCode,
                onCopy = {
                    clipboard.setText(AnnotatedString(gsapCode))
                    onAnnounce("GSAP timeline copied")
                    codeVisible = false
                },
                onShare = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, gsapCode)
                    }
                    context.startActivity(Intent.createChooser(send, "GSAP Timeline Export"))
                },
                onClose = { codeVisible = false }
            )
        }
        MockupSection(title = "Extra playback", detail = "Switches", topPadding = 14.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, outline, RoundedCornerShape(13.dp))
                .padding(horizontal = 10.dp)
        ) {
            FullSwitchRow("Beat snap (${m.bpm} BPM)", m.beatSnap, { onSetMotionParams(null, null, it, null) }, "timeline_beat_snap_row")
            Box(Modifier.fillMaxWidth().height(1.dp).background(outline))
            FullSwitchRow("Cut-on-motion (12fps stepped)", m.cutOnMotion, { onSetMotionParams(null, null, null, it) }, "timeline_cut_row")
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun TimelineField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(33.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.Center
    ) {
        MockupMono(text = label, size = 5.1.sp, tracking = 0.5.sp)
        MockupMono(
            text = value,
            size = 7.4.sp,
            tracking = 0.3.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun TimelineRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(31.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 7.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        MockupMono(text = value, size = 6.2.sp, tracking = 0.4.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
