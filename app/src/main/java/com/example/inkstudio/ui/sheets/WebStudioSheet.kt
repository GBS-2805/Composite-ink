package com.example.inkstudio.ui.sheets

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.BenchoSettings
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.data.KitsCard
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.AtomEdit
import com.example.inkstudio.model.AtomFingerprint
import com.example.inkstudio.model.AtomPick
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PieceMotion
import com.example.inkstudio.model.PieceSpring
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.components.FitText
import com.example.inkstudio.ui.components.FitWrapText
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/* Web phone sheet tokens: src/ink/ink.css .native-sheet and data-theme=dark. */
internal data class WebSheetPalette(
    val bg: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val card: Color,
    val lav: Color,
    val surface: Color,
    val lavInk: Color
)

internal fun webSheetPalette(dark: Boolean): WebSheetPalette =
    if (dark) WebSheetPalette(
        bg = Color(0xFF0A0A0C),
        ink = Color(0xFFF2EEE6),
        muted = Color(0xFF8E8A93),
        line = Color(0x21F2EEE6),
        card = Color(0x0BF2EEE6),
        lav = Color(0xFFE2B6F6),
        surface = Color(0xFF141418),
        lavInk = Color(0xFF24152E)
    ) else WebSheetPalette(
        bg = Color(0xFFEFECE4),
        ink = Color(0xFF121211),
        muted = Color(0xFF6B675F),
        line = Color(0x24121211),
        card = Color(0x80FFFFFF),
        lav = Color(0xFFB583CE),
        surface = Color(0xFFFFFFFF),
        lavInk = Color(0xFF24152E)
    )

internal val PIECE_FONTS = listOf(
    Triple("sans", "Sans", "'Plus Jakarta Sans', ui-sans-serif, system-ui, sans-serif"),
    Triple("serif", "Serif", "Georgia, 'Times New Roman', serif"),
    Triple("mono", "Mono", "ui-monospace, SFMono-Regular, Menlo, monospace")
)

internal val PIECE_MOTION_PRESETS = listOf(
    "fade-up" to "Fade up",
    "fade-in" to "Fade in",
    "scale-in" to "Scale in",
    "slide-left" to "Slide left",
    "pop" to "Pop",
    "spring" to "Spring"
)

internal val POPULAR_ICONS = listOf(
    "Arrow Right", "Check", "Plus", "X", "Star", "Heart", "Search", "Bell",
    "Mail", "Trash", "Download", "Play", "Settings", "Calendar", "User", "Lock"
)

internal val HEX_PRESETS = listOf(
    "#FFFFFF", "#F2EEE6", "#E2B6F6", "#E3B4F5", "#18181B", "#0A0A0C", "#638BFF", "#FF6A2B"
)

internal data class WebSheetMeta(val title: String, val sub: String, val footL: String, val footR: String)

/* One top tab row owns the sheet. Library pages share one tab and switch with a
   filter row inside the page; the rare pages live under More. */
private enum class SheetTopTab(val label: String) {
    EDIT("Edit"), LAYERS("Layers"), STYLES("Styles"), LIBRARY("Library"), MOTION("Motion"), MORE("More")
}

private val SHEET_TOP_TABS = listOf(
    SheetTopTab.EDIT, SheetTopTab.LAYERS, SheetTopTab.STYLES,
    SheetTopTab.LIBRARY, SheetTopTab.MOTION, SheetTopTab.MORE
)

/** Top tab label for I6's restored pill ("Edit", "Layers", "Styles"...). */
internal fun sheetTabMemoryLabel(tab: SheetTab): String = topTabFor(tab).label

private fun topTabFor(tab: SheetTab): SheetTopTab = when (tab) {
    SheetTab.INSPECTOR, SheetTab.COLORS -> SheetTopTab.EDIT
    SheetTab.LAYERS -> SheetTopTab.LAYERS
    SheetTab.STYLES -> SheetTopTab.STYLES
    SheetTab.SHAPES, SheetTab.KITS, SheetTab.BLOCKS, SheetTab.IMAGES, SheetTab.DRIVE, SheetTab.ICONS,
    SheetTab.FIGMA, SheetTab.FRAME, SheetTab.ASSETS, SheetTab.BLOCK_DETAIL -> SheetTopTab.LIBRARY
    SheetTab.MOTION, SheetTab.TIMELINE -> SheetTopTab.MOTION
    else -> SheetTopTab.MORE
}

private fun libraryTabs(): List<Pair<SheetTab, String>> = listOf(
    SheetTab.KITS to "Kits",
    SheetTab.SHAPES to "Shapes",
    SheetTab.IMAGES to "Images",
    SheetTab.DRIVE to "Drive",
    SheetTab.ICONS to "Icons",
    SheetTab.FIGMA to "Plug-ins",
    SheetTab.FRAME to "Frame"
)

private fun moreTabs(): List<Pair<SheetTab, String>> = listOf(
    SheetTab.EXPORT to "Export",
    SheetTab.SHARE to "Share",
    SheetTab.IMPORT to "Import",
    SheetTab.STATES to "States",
    SheetTab.SETTINGS to "Settings"
)

private fun defaultTabFor(top: SheetTopTab, lastLibrary: SheetTab): SheetTab? = when (top) {
    SheetTopTab.EDIT -> SheetTab.INSPECTOR
    SheetTopTab.LAYERS -> SheetTab.LAYERS
    SheetTopTab.STYLES -> SheetTab.STYLES
    SheetTopTab.LIBRARY -> lastLibrary
    SheetTopTab.MOTION -> SheetTab.MOTION
    SheetTopTab.MORE -> null
}

internal fun isVectorType(type: NodeType): Boolean = when (type) {
    NodeType.RECT, NodeType.ELLIPSE, NodeType.LINE, NodeType.POLYGON, NodeType.STAR, NodeType.BLOB, NodeType.PATH -> true
    else -> false
}

internal fun webSheetMeta(
    state: StudioUiState,
    tab: SheetTab,
    selectedNode: SceneNode?,
    timelineOpen: Boolean = false,
    selectedEasing: EasingType = EasingType.SPRING
): WebSheetMeta {
    val single = state.selectedIds.size == 1 && selectedNode != null
    return when (tab) {
        SheetTab.IMPORT -> WebSheetMeta("Import", "IMPORT / BOARD", "STAYS ON THIS DEVICE", "JSON · SVG · PDF · AI · PSD")
        SheetTab.INSPECTOR -> {
            if (single && selectedNode != null && isVectorType(selectedNode.type)) {
                val count = nodeAnchorCount(selectedNode)
                val mode = when (state.activeTool) {
                    ToolId.SELECT -> "NODE"
                    ToolId.PEN, ToolId.CURVATURE_PEN -> "PEN"
                    else -> "DIRECT SELECT"
                }
                WebSheetMeta("Vector", "BOARD / $mode", "$count NODES · 1 PATH", mode)
            } else {
                WebSheetMeta(
                    if (single) "Layer inspector" else "Board",
                    "INSPECTOR / BOARD",
                    if (state.selectedIds.isNotEmpty()) {
                        "${state.selectedIds.size} LAYER${if (state.selectedIds.size > 1) "S" else ""} SELECTED"
                    } else "NO SELECTION",
                    "BOARD · FRAME 01"
                )
            }
        }
        SheetTab.COLORS -> if (single && selectedNode?.benchoBlock != null) {
            WebSheetMeta("Colors", "INSPECTOR / COLORS", "BLOCK COLORS", "BENCHO")
        } else {
            WebSheetMeta("Colors", "STYLES / COLOR", "STYLE TOKENS", state.tokens.name.uppercase(Locale.US))
        }
        SheetTab.SHARE -> WebSheetMeta("Share", "BOARD / LINK & ACCESS", "LINK LIVE · VIEW ONLY", "1 OWNER · 1 VIEWER")
        SheetTab.STATES -> WebSheetMeta("States", "SYSTEM / EMPTY TO ERROR", "4 STATES · ONE SYSTEM", "EMPTY · LOAD · OFF · ERR")
        SheetTab.SETTINGS -> WebSheetMeta(
            "Settings", "STUDIO / PREFERENCES", "SETTINGS SAVED",
            "${if (state.themeDark) "DARK" else "LIGHT"} · ${state.wheelPalette.name} · ${state.gridMode.name}"
        )
        SheetTab.STYLES -> {
            val grads = state.nodes.count { it.fill.gradient != null }
            WebSheetMeta("Styles", "STYLES / COLOR & TYPE", state.tokens.name.uppercase(Locale.US), "5 COLORS · ${grads.coerceAtLeast(1)} GRADIENT")
        }
        SheetTab.SHAPES -> WebSheetMeta("Shapes", "ASSETS / SHAPES", "SHAPES", "TAP TO DRAW")
        SheetTab.KITS, SheetTab.BLOCKS -> WebSheetMeta("Kits", "ASSETS / BLOCK KITS", "584 BLOCKS / 4 SOURCES", "MIT · TAP TO DROP")
        SheetTab.IMAGES -> WebSheetMeta("Assets", "LIBRARY / ALL MEDIA", "205 ICONS · 3 MEDIA", "TAP TO PLACE")
        SheetTab.DRIVE -> WebSheetMeta("Drive", "ASSET YARD / GOOGLE DRIVE", "READ ONLY", "TAP OR DRAG TO PLACE")
        SheetTab.ICONS -> WebSheetMeta("Icons", "ASSETS / MONOLINE 24 GRID", "205 MARKS / 11 SETS", "VECTOR · 24 GRID")
        SheetTab.EXPORT -> WebSheetMeta("Export", "EXPORT / POSTER", "READY TO EXPORT", "PNG · SVG · GSAP · LOTTIE · INK")
        SheetTab.FIGMA -> WebSheetMeta("Plug-ins", "ASSETS / PLUG-INS", "PLUG-INS", "INSTALLED")
        SheetTab.FRAME -> {
            val current = DeviceFrames.find(state.artboard.device)
            WebSheetMeta(
                "Frame",
                "BOARD / FRAME",
                if (current == null) "NO FRAME" else "FRAME · ${current.name.uppercase(Locale.US)}",
                "${Math.round(state.artboard.width)}×${Math.round(state.artboard.height)}"
            )
        }
        SheetTab.LAYERS -> WebSheetMeta("Layers", "BOARD / SCENE STACK", "${state.nodes.size} LAYERS", "REORDER · HIDE · LOCK")
        SheetTab.MOTION -> {
            if (timelineOpen) {
                val kf = selectedNode?.keyframes ?: emptyMap()
                val pos = ((kf[KeyframeProperty.X]?.size ?: 0) + (kf[KeyframeProperty.Y]?.size ?: 0)) > 0
                val tracks = (if (pos) 1 else 0) + listOf(
                    KeyframeProperty.SCALE, KeyframeProperty.ROTATION, KeyframeProperty.OPACITY, KeyframeProperty.MORPH
                ).count { (kf[it]?.size ?: 0) > 0 }
                val ease = selectedEasing.id.split("-").joinToString("-") { w ->
                    w.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
                }.uppercase(Locale.US)
                WebSheetMeta(
                    "Timeline", "MOTION / KEYFRAMES",
                    "${String.format(Locale.US, "%.2f", state.motion.durationMs / 1000f)}S · $tracks TRACK${if (tracks == 1) "" else "S"}",
                    "$ease · ${state.motion.bpm} BPM"
                )
            } else {
                WebSheetMeta(
                    "Motion", "MOTION / BOARD",
                    "${String.format(Locale.US, "%.2f", state.motion.currentTimeMs / 1000f)}S / ${String.format(Locale.US, "%.2f", state.motion.durationMs / 1000f)}S",
                    "GSAP · LOTTIE · TIMELINE"
                )
            }
        }
        else -> WebSheetMeta("Board", "BOARD", "", "")
    }
}

internal fun colorFromHex(hex: String?, fallback: Color = Color.Transparent): Color {
    if (hex.isNullOrBlank() || hex == "transparent") return fallback
    val rgb = Regex("^rgba?\\(([^)]+)\\)$").find(hex.trim())
    if (rgb != null) {
        val parts = rgb.groupValues[1].split(',').mapNotNull { it.trim().toFloatOrNull() }
        if (parts.size >= 3) {
            return Color(
                red = (parts[0] / 255f).coerceIn(0f, 1f),
                green = (parts[1] / 255f).coerceIn(0f, 1f),
                blue = (parts[2] / 255f).coerceIn(0f, 1f),
                alpha = if (parts.size > 3) parts[3].coerceIn(0f, 1f) else 1f
            )
        }
    }
    return runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)
}

internal fun normalizeHexInput(raw0: String): String {
    val stripped = raw0.trim().removePrefix("#")
    val expanded = if (stripped.length == 3) stripped.map { "$it$it" }.joinToString("") else stripped
    val normalized = if (expanded.length == 6 && expanded.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        "#" + expanded.lowercase(Locale.US)
    } else stripped
    return normalized
}

internal fun isHex6(value: String): Boolean =
    Regex("^#[0-9a-fA-F]{6}$").matches(value)

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WebStudioPhoneSheet(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier,
    editScroll: ScrollState = rememberScrollState()
) {
    val requestedTab = state.activeSheet ?: return
    // One sheet stack: legacy tabs land on the live web tab that owns them.
    val activeTab = when (requestedTab) {
        SheetTab.TIMELINE -> SheetTab.MOTION
        SheetTab.VECTOR -> SheetTab.INSPECTOR
        SheetTab.ASSETS -> SheetTab.IMAGES
        SheetTab.BLOCK_DETAIL -> SheetTab.KITS
        else -> requestedTab
    }
    setWebPanelTabsDark(state.themeDark)
    val pal = webSheetPalette(state.themeDark)
    var kitDetail by remember { mutableStateOf<KitsCard?>(null) }
    var timelineOpen by remember { mutableStateOf(false) }
    var selectedEasing by remember { mutableStateOf(EasingType.SPRING) }
    // I4: find a control view and its "found" banner.
    var findOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(findBanner) {
        if (findBanner != null) {
            kotlinx.coroutines.delay(2400)
            findBanner = null
        }
    }
    LaunchedEffect(requestedTab) {
        kitDetail = null
        timelineOpen = requestedTab == SheetTab.TIMELINE
        findOpen = false
        findQuery = ""
    }
    val selectedNode = if (state.selectedIds.size == 1) {
        state.nodes.firstOrNull { it.id == state.selectedIds[0] }
    } else null
    val sheetContext = LocalContext.current
    val hasBenchoColors = remember(selectedNode?.id, selectedNode?.benchoBlock) {
        BenchoSettings.hasColorPanel(BenchoSettings.spec(sheetContext, selectedNode?.benchoBlock))
    }
    val topTab = remember(activeTab) { topTabFor(activeTab) }
    var lastLibraryTab by remember { mutableStateOf(SheetTab.KITS) }
    LaunchedEffect(activeTab) {
        if (topTabFor(activeTab) == SheetTopTab.LIBRARY) lastLibraryTab = activeTab
    }
    val moreTabName = moreTabs().firstOrNull { it.first == activeTab }?.second
    val showSeparate = selectedNode?.htmlBlockId != null &&
        selectedNode.benchoBlock == null && selectedNode.pieceClip == null
    val detailCard = kitDetail
    val meta = if (detailCard != null) {
        val brand = detailCard.brandLabel.uppercase(Locale.US)
        WebSheetMeta(
            detailCard.name,
            "$brand / BLOCK DETAIL",
            "1 BLOCK · $brand",
            "MIT · ${detailCard.category.uppercase(Locale.US)}"
        )
    } else {
        webSheetMeta(state, activeTab, selectedNode, timelineOpen, selectedEasing)
    }
    // Wheel palette accent: goo (purple wheels) = lavender, thermal = amber.
    val accent = when (state.wheelPalette) {
        WheelPalette.THERMAL -> if (state.themeDark) Color(0xFFF59E0B) else Color(0xFFB45309)
        else -> pal.lav
    }
    val accentInk = if (state.wheelPalette == WheelPalette.THERMAL) Color(0xFF18181B) else pal.lavInk

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
            .testTag("phase2_sheet")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // .ns-top: 56px, padding 0 16px, gap 10px. The row grows if a long
            // title wraps onto a second line.
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // In the narrow tablet side pane the Separate pill moves to its own line
            // below the title row, so the title and subtitle keep the full width.
            val stackSeparate = showSeparate && maxWidth < 380.dp
            val separatePill: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            vm.clearAtomPick()
                            vm.exitAtomMode()
                            selectedNode?.id?.let { vm.separateBlock(it) }
                        }
                        .testTag("sheet_separate"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(accent)
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Separate",
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentInk,
                            maxLines = 1
                        )
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (kitDetail != null) kitDetail = null
                            else if (activeTab == SheetTab.MOTION && timelineOpen) timelineOpen = false
                            else vm.openSheet(null)
                        }
                        .semantics { contentDescription = "Back" }
                        .testTag("sheet_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(1.dp, pal.line, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(18.dp)) {
                            val stroke = (2.15f * 18f / 24f).dp.toPx()
                            val w = size.width
                            val h = size.height
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.62f, h * 0.20f)
                                lineTo(w * 0.33f, h * 0.50f)
                                lineTo(w * 0.62f, h * 0.80f)
                            }
                            drawPath(
                                path,
                                color = pal.ink,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = stroke,
                                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    join = androidx.compose.ui.graphics.StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                    // The title wraps to a second line and shrinks a little when it is
                    // long (for example a kit detail name in the narrow side pane).
                    FitWrapText(
                        text = if (findOpen) "Find a control" else meta.title,
                        color = pal.ink,
                        fontSize = 19.sp,
                        fontFamily = Jakarta,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 22.sp,
                        letterSpacing = (-0.4).sp,
                        minFontSize = 12.sp,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("sheet_heading")
                    )
                    Spacer(Modifier.height(3.dp))
                    // Shrink the subtitle to fit the header width (for example in the
                    // narrow tablet side pane) so it reads fully instead of cutting off.
                    FitText(
                        text = if (findOpen) "SEARCH ALL CONTROLS" else meta.sub,
                        color = pal.muted,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 15.sp,
                        letterSpacing = 0.7.sp,
                        minFontSize = 8.sp,
                        maxLines = 1
                    )
                }
                if (showSeparate && !stackSeparate) {
                    Spacer(Modifier.width(6.dp))
                    separatePill()
                }
                // I4: open or close the "Find a control" search view.
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable {
                            findOpen = !findOpen
                            findQuery = ""
                            findBanner = null
                        }
                        .semantics { contentDescription = "Find a control" }
                        .testTag("sheet_find_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, if (findOpen) accent else pal.line, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (findOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = null,
                            tint = if (findOpen) accent else pal.muted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable { vm.openSheet(null) }
                        .semantics { contentDescription = "Close sheet" }
                        .testTag("sheet_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, pal.line, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(14.dp)) {
                            val stroke = (2f * 14f / 24f).dp.toPx()
                            val a = size.width * 0.25f
                            val b = size.width * 0.75f
                            drawLine(pal.muted, androidx.compose.ui.geometry.Offset(a, a), androidx.compose.ui.geometry.Offset(b, b), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(pal.muted, androidx.compose.ui.geometry.Offset(b, a), androidx.compose.ui.geometry.Offset(a, b), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                }
            }
            if (stackSeparate) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) { separatePill() }
            }
            }
            }

            // One top tab row: Edit, Layers, Styles, Library, Motion, More.
            // The old Design/Assets/Motion/File group row is gone.
            // I4: the tab row hides while the Find view is open.
            if (!findOpen) {
            var moreMenu by remember { mutableStateOf(false) }
            // All six tabs share one row by weight and shrink to fit, so no tab is
            // cut at the right edge at any font scale.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp)
                    .testTag("sheet_tab_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                SHEET_TOP_TABS.forEach { top ->
                    val selected = top == topTab
                    val label = if (top == SheetTopTab.MORE && moreTabName != null) moreTabName else top.label
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clickable {
                                if (top == SheetTopTab.MORE) {
                                    moreMenu = true
                                } else {
                                    val target = defaultTabFor(top, lastLibraryTab)
                                    if (target != null) vm.openSheet(target)
                                }
                            }
                            .testTag("sheet_tab_${top.name.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (selected) accent else Color.Transparent)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FitText(
                                text = label,
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                lineHeight = 17.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) accentInk else pal.ink,
                                minFontSize = 6.sp
                            )
                        }
                        if (top == SheetTopTab.MORE) {
                            DropdownMenu(
                                expanded = moreMenu,
                                onDismissRequest = { moreMenu = false },
                                modifier = Modifier.background(pal.surface)
                            ) {
                                moreTabs().forEach { (tab, name) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = name,
                                                fontFamily = Jakarta,
                                                fontSize = 15.sp,
                                                fontWeight = if (tab == activeTab) FontWeight.Bold else FontWeight.Medium,
                                                color = pal.ink
                                            )
                                        },
                                        onClick = {
                                            moreMenu = false
                                            vm.openSheet(tab)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(pal.line))
            }
            findBanner?.let { banner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(pal.lav.copy(alpha = 0.14f))
                        .border(1.dp, pal.lav.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("sheet_find_banner"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Found: $banner",
                        fontFamily = Jakarta,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // .ns-body: padding 15px 16px 0, margin-bottom 95px.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 80.dp)
            ) {
                CompositionLocalProvider(LocalEditInspectorScroll provides editScroll) {
                if (findOpen) {
                    SheetFindView(
                        entries = sheetControlIndex(state, selectedNode),
                        pal = pal,
                        query = findQuery,
                        onQuery = { findQuery = it },
                        onPick = { entry ->
                            findOpen = false
                            findQuery = ""
                            vm.openSheet(entry.tab)
                            val line = "${entry.name} · ${entry.path}"
                            findBanner = line
                            vm.announce(line)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (kitDetail != null) {
                    KitsBlockDetailScreen(
                        card = kitDetail!!,
                        dark = state.themeDark,
                        onBack = { kitDetail = null },
                        onClose = { vm.openSheet(null) },
                        onDrop = { record ->
                            kitDetail = null
                            vm.dropHtmlBlock(record)
                        },
                        onAnnounce = vm::announce,
                        embedded = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val subTabs: List<Pair<SheetTab, String>> = when (topTab) {
                        SheetTopTab.LIBRARY -> libraryTabs()
                        SheetTopTab.EDIT -> if (hasBenchoColors) {
                            listOf(SheetTab.INSPECTOR to "Inspector", SheetTab.COLORS to "Colors")
                        } else emptyList()
                        else -> emptyList()
                    }
                    Column(Modifier.fillMaxSize()) {
                        if (subTabs.isNotEmpty()) {
                            // Pills wrap onto the next line instead of being cut at the right edge.
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 3.dp)
                                    .testTag("sheet_subtabs"),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                subTabs.forEach { (tab, label) ->
                                    val on = tab == activeTab || (tab == SheetTab.KITS && activeTab == SheetTab.BLOCKS)
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable { vm.openSheet(tab) }
                                            .semantics { selected = on }
                                            .testTag("sheet_subtab_${tab.name.lowercase(Locale.US)}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(36.dp)
                                                .widthIn(max = 78.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (on) pal.surface else pal.card)
                                                .border(1.dp, if (on) accent else pal.line, RoundedCornerShape(999.dp))
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            FitText(
                                                text = label,
                                                fontFamily = Jakarta,
                                                fontSize = 13.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                                color = if (on) pal.ink else pal.muted,
                                                minFontSize = 6.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            when (activeTab) {
                                SheetTab.KITS -> Box(Modifier.fillMaxSize().padding(top = 8.dp)) {
                                    HtmlBlockCatalogueTab(
                                        state = state,
                                        initialBrand = "motionlab",
                                        onDrop = vm::dropHtmlBlock,
                                        modifier = Modifier.fillMaxSize(),
                                        onOpenDetail = { card ->
                                            vm.recordRecentBlock(card.id)
                                            kitDetail = card
                                        },
                                        onToggleFavorite = vm::toggleFavoriteBlock,
                                        onRecordRecent = vm::recordRecentBlock,
                                        onAnnounce = vm::announce
                                    )
                                }
                                SheetTab.BLOCKS -> Box(Modifier.fillMaxSize().padding(top = 8.dp)) {
                                    HtmlBlockCatalogueTab(
                                        state = state,
                                        initialBrand = "blocksso",
                                        onDrop = vm::dropHtmlBlock,
                                        modifier = Modifier.fillMaxSize(),
                                        onOpenDetail = { card ->
                                            vm.recordRecentBlock(card.id)
                                            kitDetail = card
                                        },
                                        onToggleFavorite = vm::toggleFavoriteBlock,
                                        onRecordRecent = vm::recordRecentBlock,
                                        onAnnounce = vm::announce
                                    )
                                }
                                else -> Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 16.dp, end = 16.dp, top = 15.dp)
                                ) {
                                    WebSheetTabBody(
                                        activeTab = activeTab,
                                        state = state,
                                        vm = vm,
                                        pal = pal,
                                        selectedNode = selectedNode,
                                        timelineOpen = timelineOpen,
                                        selectedEasing = selectedEasing,
                                        onEasingChange = { selectedEasing = it },
                                        onOpenTimeline = { timelineOpen = true }
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }

        // .ns-foot: absolute left/right 16px bottom 24px, mono 6.2px.
        // Narrow phones (< 420 dp): tighter mono so both hints fit on one line with a gap.
        val compactFoot = LocalConfiguration.current.screenWidthDp < 420
        val footSize = if (compactFoot) 10.sp else 11.sp
        val footTrack = if (compactFoot) 0.24.sp else 0.62.sp
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                // Web .ns-foot sits at bottom 24px (block top y 818.7 on 393x852);
                // 26dp bottom lands the native glyphs at y 820.
                .padding(start = 16.dp, end = 16.dp, bottom = 22.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF638BFF)))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = meta.footL,
                    fontFamily = FontFamily.Monospace,
                    fontSize = footSize,
                    letterSpacing = footTrack,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = meta.footR,
                fontFamily = FontFamily.Monospace,
                fontSize = footSize,
                letterSpacing = footTrack,
                color = pal.muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WebSheetTabBody(
    activeTab: SheetTab,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    selectedNode: SceneNode?,
    timelineOpen: Boolean,
    selectedEasing: EasingType,
    onEasingChange: (EasingType) -> Unit,
    onOpenTimeline: () -> Unit
) {
    when (activeTab) {
        SheetTab.IMPORT -> WebImportTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.INSPECTOR -> WebInspectorTabB(state, vm, pal, selectedNode, Modifier.fillMaxSize())
        SheetTab.COLORS -> WebColorsTab(state, vm, selectedNode, Modifier.fillMaxSize())
        SheetTab.SHAPES -> WebShapesTab(state, vm, Modifier.fillMaxSize())
        SheetTab.STYLES -> WebStylesTab(state, vm, Modifier.fillMaxSize())
        SheetTab.IMAGES -> WebImagesTab(vm, Modifier.fillMaxSize())
        SheetTab.DRIVE -> WebDriveTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.EXPORT -> WebExportTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.ICONS -> WebIconsTab(vm, Modifier.fillMaxSize())
        SheetTab.FIGMA -> WebPluginsTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.MOTION -> if (timelineOpen) {
            WebTimelineTab(state, vm, pal, selectedNode, selectedEasing, onEasingChange, Modifier.fillMaxSize())
        } else {
            WebMotionTab(state, vm, pal, selectedNode, selectedEasing, onEasingChange, onOpenTimeline, Modifier.fillMaxSize())
        }
        SheetTab.FRAME -> WebFrameTab(state, vm, Modifier.fillMaxSize())
        SheetTab.LAYERS -> WebLayersTab(state, vm, Modifier.fillMaxSize())
        SheetTab.SHARE -> WebShareTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.STATES -> WebStatesTab(state, vm, pal, Modifier.fillMaxSize())
        SheetTab.SETTINGS -> WebSettingsTab(state, vm, pal, Modifier.fillMaxSize())
        else -> Box(Modifier.fillMaxSize())
    }
}

/* ----------------------------- Block piece (web StudioSheet lines 994-1210) */

internal fun cleanLabel(t: String): String {
    val s = t.replace(Regex("\\s+"), " ").trim()
    if (s.length >= 4 && s.length % 2 == 0) {
        val half = s.substring(0, s.length / 2)
        if (half == s.substring(s.length / 2)) return half
    }
    return s
}

@Composable
internal fun PieceLabel(text: String, pal: WebSheetPalette, modifier: Modifier = Modifier, width: Dp? = 96.dp) {
    Text(
        text = text.uppercase(Locale.US),
        fontFamily = FontFamily.Monospace,
        fontSize = 13.5.sp,
        lineHeight = 20.2.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.5.sp,
        color = pal.muted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        modifier = if (width != null) modifier.width(width) else modifier
    )
}

@Composable
internal fun PieceTextField(
    initial: String,
    pal: WebSheetPalette,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    numeric: Boolean = false,
    tag: String = ""
) {
    val focusManager = LocalFocusManager.current
    var value by remember { mutableStateOf(initial) }
    var wasFocused by remember { mutableStateOf(false) }
    val currentOnCommit by rememberUpdatedState(onCommit)
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 8.dp, vertical = 0.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, fontSize = 14.sp, lineHeight = 18.7.sp, color = pal.muted.copy(alpha = 0.7f), fontFamily = Jakarta)
        }
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 18.7.sp, color = pal.ink, fontFamily = Jakarta),
            cursorBrush = SolidColor(pal.lav),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                wasFocused = false
                currentOnCommit(value)
            }),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { state ->
                    if (state.isFocused) wasFocused = true
                    else if (wasFocused) {
                        wasFocused = false
                        currentOnCommit(value)
                    }
                }
        )
    }
}

@Composable
internal fun PieceHexRow(
    label: String,
    cur: String,
    pal: WebSheetPalette,
    onHex: (String) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PieceLabel(label, pal)
        Box {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colorFromHex(cur, Color(0xFF888888)))
                    .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .clickable { menu = true }
            )
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                modifier = Modifier.background(pal.surface)
            ) {
                HEX_PRESETS.forEach { hex ->
                    DropdownMenuItem(
                        text = { Text(hex, fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = pal.ink) },
                        onClick = {
                            menu = false
                            if (hex.lowercase(Locale.US) != cur.lowercase(Locale.US)) onHex(hex)
                        }
                    )
                }
            }
        }
        key(cur) {
            PieceTextField(
                initial = if (isHex6(cur)) cur else "",
                pal = pal,
                onCommit = { raw ->
                    val v = normalizeHexInput(raw)
                    if (isHex6(v) && v.lowercase(Locale.US) != cur.lowercase(Locale.US)) onHex(v)
                },
                placeholder = "hex",
                modifier = Modifier.weight(1f),
                tag = "piece_hex_${label.lowercase(Locale.US).replace(' ', '_')}"
            )
        }
    }
}

@Composable
internal fun PieceRangeRow(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    suffix: String,
    pal: WebSheetPalette,
    onValue: (Float) -> Unit,
    valueWidth: Dp = 48.dp
) {
    val clamped = value.coerceIn(min, max)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PieceLabel(label, pal)
        WebRangeSlider(
            value = clamped,
            min = min,
            max = max,
            pal = pal,
            onValueChange = { onValue(it) },
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${Math.round(clamped)}$suffix",
            fontFamily = FontFamily.Monospace,
            fontSize = 13.5.sp,
            color = pal.muted,
            maxLines = 1,
            modifier = Modifier.width(valueWidth)
        )
    }
}

@Composable
internal fun WebRangeSlider(
    value: Float,
    min: Float,
    max: Float,
    pal: WebSheetPalette,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Sheet body slider: only a thumb drag is captured; other drags scroll the sheet (I1).
    SheetSlider(
        value = value,
        min = min,
        max = max,
        trackColor = pal.line,
        accent = Color(0xFFE3B4F5),
        onValueChange = { onValueChange(it) },
        modifier = modifier.height(16.dp)
    )
}

@Composable
internal fun PieceSelect(
    options: List<Pair<String, String>>,
    selected: String,
    pal: WebSheetPalette,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(6.dp)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(shape)
                .background(pal.surface)
                .border(1.dp, pal.line, shape)
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = options.firstOrNull { it.first == selected }?.second ?: options.first().second,
                fontSize = 14.sp,
                lineHeight = 18.7.sp,
                color = pal.ink,
                fontFamily = Jakarta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("▾", fontSize = 14.sp, color = pal.muted)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(pal.surface)
        ) {
            options.forEach { (id, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 14.sp, color = pal.ink) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    }
                )
            }
        }
    }
}

@Composable
internal fun PieceMotionControls(
    nodeId: String,
    atomId: String,
    motion: PieceMotion?,
    pal: WebSheetPalette,
    vm: StudioViewModel
) {
    val surfaceShape = RoundedCornerShape(8.dp)
    val setMotion = { next: PieceMotion? -> vm.setAtomMotion(nodeId, atomId, next) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(surfaceShape)
            .background(pal.surface)
            .border(1.dp, pal.line, surfaceShape)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PieceLabel("motion", pal, width = null)
            if (motion != null) {
                Text(
                    "CLEAR",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.5.sp,
                    lineHeight = 20.2.sp,
                    letterSpacing = 0.5.sp,
                    color = pal.muted,
                    modifier = Modifier.clickable { setMotion(null) }.testTag("piece_motion_clear")
                )
            }
        }
        PieceSelect(
            options = listOf("" to "None") + PIECE_MOTION_PRESETS,
            selected = motion?.preset ?: "",
            pal = pal,
            onSelect = { preset ->
                if (preset.isBlank()) {
                    setMotion(null)
                } else {
                    setMotion(
                        PieceMotion(
                            preset = preset,
                            durationMs = motion?.durationMs ?: 600,
                            delayMs = motion?.delayMs ?: 0,
                            loop = if (preset == "spring") false else (motion?.loop ?: true),
                            spring = if (preset == "spring") (motion?.spring ?: PieceSpring()) else null
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (motion != null) {
            if (motion.preset == "spring") {
                val spring = motion.spring ?: PieceSpring()
                PieceRangeRow("stiffness", spring.stiffness.toFloat(), 40f, 400f, "", pal, { v ->
                    setMotion(motion.copy(spring = spring.copy(stiffness = Math.round(v))))
                })
                PieceRangeRow("damping", spring.damping.toFloat(), 4f, 40f, "", pal, { v ->
                    setMotion(motion.copy(spring = spring.copy(damping = Math.round(v))))
                })
            }
            PieceRangeRow("duration", motion.durationMs.toFloat(), 200f, 2400f, "ms", pal, { v ->
                setMotion(motion.copy(durationMs = Math.round(v)))
            })
            PieceRangeRow("delay", motion.delayMs.toFloat(), 0f, 1200f, "ms", pal, { v ->
                setMotion(motion.copy(delayMs = Math.round(v)))
            })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp)
                    .clickable { setMotion(motion.copy(loop = !motion.loop)) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (motion.loop) Color(0xFFE3B4F5) else Color.Transparent)
                        .border(1.dp, if (motion.loop) Color(0xFFE3B4F5) else pal.line, RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (motion.loop) {
                        Text("✓", fontSize = 12.5.sp, color = Color(0xFF18181B), fontWeight = FontWeight.Bold)
                    }
                }
                Text("Loop", fontSize = 14.sp, lineHeight = 21.sp, color = pal.ink, fontFamily = Jakarta)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BlockPieceCard(
    pick: AtomPick,
    node: SceneNode,
    pal: WebSheetPalette,
    vm: StudioViewModel
) {
    val atom: BlockAtom = pick.atom
    val saved: AtomEdit? = node.atomEdits[pick.atomId]
    val css: Map<String, String> = saved?.css ?: emptyMap()
    val label = cleanLabel(atom.text)
    val hasText = atom.kind == "text" || atom.text.isNotEmpty()
    val fp = AtomFingerprint(atom.tag, label, atom.kind)
    val twDark = pal.bg == Color(0xFF0A0A0C)
    val tw = webTwPalette(twDark)
    // The web section uses Tailwind tokens: bg-surface-2 card, bg-surface fields, text-ink-2 / ink-muted.
    val bpal = WebSheetPalette(
        bg = tw.surface,
        ink = tw.ink2,
        muted = tw.muted,
        line = tw.line,
        card = tw.surface2,
        lav = tw.accent,
        surface = tw.surface,
        lavInk = tw.accentInk
    )
    val accent = tw.accent
    val cardShape = RoundedCornerShape(12.dp)
    val iconContext = LocalContext.current
    val webIcons = remember { WebIcons.entries(iconContext) }
    val state by vm.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(tw.surface2)
            .border(1.dp, tw.line, cardShape)
            .padding(12.dp)
            .testTag("block_piece_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Block piece", fontFamily = Jakarta, fontSize = 14.sp, lineHeight = 18.7.sp, fontWeight = FontWeight.SemiBold, color = tw.ink2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .then(if (state.canUndo) Modifier.clickable { vm.undo() } else Modifier)
                        .padding(horizontal = 6.dp)
                        .testTag("piece_undo"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "UNDO", fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, letterSpacing = 0.5.sp,
                        color = tw.muted.copy(alpha = if (state.canUndo) 1f else 0.35f)
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .then(if (state.canRedo) Modifier.clickable { vm.redo() } else Modifier)
                        .padding(horizontal = 6.dp)
                        .testTag("piece_redo"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "REDO", fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, letterSpacing = 0.5.sp,
                        color = tw.muted.copy(alpha = if (state.canRedo) 1f else 0.35f)
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { vm.clearAtomPick() }
                        .padding(horizontal = 8.dp)
                        .testTag("piece_done"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("DONE", fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, letterSpacing = 0.5.sp, color = tw.muted)
                }
            }
        }
        Text(
            text = "${atom.tag} · ${atom.text.ifEmpty { atom.kind }}",
            fontFamily = Jakarta,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = tw.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (hasText) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("text", bpal)
                key(pick.atomId) {
                    PieceTextField(
                        initial = saved?.text ?: label,
                        pal = bpal,
                        placeholder = label,
                        onCommit = { v -> vm.setAtomText(pick.nodeId, pick.atomId, v, fp) },
                        modifier = Modifier.weight(1f),
                        tag = "piece_text"
                    )
                }
            }
            val fontSize = (css["font-size"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.fontSize)
                .coerceIn(8f, 72f)
            PieceRangeRow("font size", fontSize, 8f, 72f, "px", bpal, { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "font-size", "${Math.round(v)}px")
            }, valueWidth = 40.dp)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) {
                    PieceLabel("weight", bpal)
                }
                val currentWeight = css["font-weight"] ?: atom.fontWeight
                listOf("300", "400", "500", "600", "700").forEach { w ->
                    val on = currentWeight == w
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (on) accent else tw.surface2)
                            .clickable {
                                vm.setAtomCss(pick.nodeId, pick.atomId, "font-weight", if (on) null else w)
                            }
                            .padding(horizontal = 9.dp)
                            .testTag("piece_weight_$w"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = w,
                            fontSize = 14.sp,
                            lineHeight = 20.4.sp,
                            fontFamily = Jakarta,
                            color = if (on) Color(0xFF18181B) else tw.ink2,
                            maxLines = 1
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("font", bpal)
                val fontId = PIECE_FONTS.firstOrNull { it.third == css["font-family"] }?.first ?: ""
                PieceSelect(
                    options = listOf("" to "Block font") + PIECE_FONTS.map { it.first to it.second },
                    selected = fontId,
                    pal = bpal,
                    onSelect = { id ->
                        val stack = PIECE_FONTS.firstOrNull { it.first == id }?.third
                        vm.setAtomCss(pick.nodeId, pick.atomId, "font-family", stack)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            val lhRaw = css["line-height"].orEmpty()
            val lhNum = lhRaw.removeSuffix("%").toFloatOrNull()
            val lineHeightPct = if (lhNum != null) Math.round(if (lhRaw.contains('%')) lhNum else lhNum * 100f).toFloat()
            else Math.round((atom.lineHeight ?: 1.5f) * 100f).toFloat()
            PieceRangeRow("line height", lineHeightPct, 80f, 240f, "%", bpal, { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "line-height", (Math.round(v) / 100f).toString())
            })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("tracking", bpal)
                val spNum = css["letter-spacing"]?.removeSuffix("px")?.toFloatOrNull() ?: (atom.letterSpacing ?: 0f)
                key(pick.atomId, spNum) {
                    PieceTextField(
                        initial = String.format(Locale.US, "%.2f", spNum).trimEnd('0').trimEnd('.'),
                        pal = bpal,
                        numeric = true,
                        onCommit = { raw ->
                            val n = raw.toFloatOrNull() ?: return@PieceTextField
                            val v = n.coerceIn(-2f, 10f)
                            val rounded = Math.round(v * 100f) / 100f
                            vm.setAtomCss(pick.nodeId, pick.atomId, "letter-spacing", if (rounded == 0f) null else "${rounded}px")
                        },
                        modifier = Modifier.width(110.dp),
                        tag = "piece_tracking"
                    )
                }
                Text("px", fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, color = tw.muted)
            }
        }

        PieceMotionControls(pick.nodeId, pick.atomId, saved?.motion, bpal, vm)

        PieceHexRow("text color", css["color"] ?: atom.color, bpal) { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "color", if (v == atom.color) null else v)
        }
        if (!atom.gradient) {
            PieceHexRow("fill", css["background-color"] ?: atom.bg, bpal) { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "background-color", if (v == atom.bg) null else v)
            }
        }
        val radiusValue = css["border-radius"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.radius
        PieceRangeRow("radius", radiusValue, 0f, 48f, "px", bpal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "border-radius", if (v == 0f) null else "${Math.round(v)}px")
        })
        val borderValue = css["border-width"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.strokeW
        PieceRangeRow("border", borderValue, 0f, 8f, "px", bpal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "border-width", if (v == 0f) null else "${Math.round(v)}px")
        })
        if (borderValue > 0f) {
            PieceHexRow(
                "border color",
                css["border-color"] ?: (if (atom.stroke == "transparent" || atom.stroke.isBlank()) "#888888" else atom.stroke),
                bpal
            ) { v -> vm.setAtomCss(pick.nodeId, pick.atomId, "border-color", v) }
        }
        val opacityRaw = css["opacity"]?.toFloatOrNull() ?: atom.opacity
        val opacityPct = if (opacityRaw <= 1f) opacityRaw * 100f else opacityRaw
        PieceRangeRow("opacity", opacityPct, 10f, 100f, "%", bpal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "opacity", if (v >= 100f) null else (v / 100f).toString())
        })
        if (atom.kind == "icon") {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("swap_icon_section"),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PieceLabel("swap icon", bpal, width = null)
                FlowRow(
                    modifier = Modifier.fillMaxWidth().testTag("swap_icon_grid"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.padding(bottom = 6.dp)) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tw.surface2)
                                .clickable { vm.openSheet(SheetTab.ICONS) }
                                .padding(horizontal = 8.dp)
                                .testTag("swap_icon_all_libraries"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All libraries",
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                lineHeight = 20.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tw.ink2,
                                maxLines = 1
                            )
                        }
                    }
                    POPULAR_ICONS.forEach { name ->
                        val active = saved?.icon == name
                        val entry = webIcons.firstOrNull { it.name.equals(name, ignoreCase = true) }
                            ?: if (name == "X") webIcons.firstOrNull { it.name == "Close" } else null
                        val vector = remember(entry?.id) { entry?.let { WebIcons.vector(iconContext, it.id) } }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) accent else tw.surface2)
                                .clickable {
                                    vm.setAtomIcon(pick.nodeId, pick.atomId, if (active) null else name, fp)
                                }
                                .testTag("swap_icon_${name.lowercase(Locale.US).replace(' ', '_')}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (vector != null) {
                                Icon(
                                    vector,
                                    contentDescription = name,
                                    tint = if (active) Color(0xFF18181B) else tw.ink2,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = name.take(2),
                                    fontSize = 12.5.sp,
                                    color = if (active) Color(0xFF18181B) else tw.ink2,
                                    fontFamily = Jakarta
                                )
                            }
                        }
                    }
                }
            }
        }
        if (atom.kind == "image") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("image url", bpal)
                key(pick.atomId, saved?.src) {
                    PieceTextField(
                        initial = saved?.src ?: atom.src.orEmpty(),
                        pal = bpal,
                        placeholder = "https://...",
                        onCommit = { v -> vm.setAtomSrc(pick.nodeId, pick.atomId, v.trim().ifEmpty { null }) },
                        modifier = Modifier.weight(1f),
                        tag = "piece_image_url"
                    )
                }
            }
        }
    }
}

@Composable
internal fun SwapIconCard(
    pick: AtomPick,
    node: SceneNode,
    pal: WebSheetPalette,
    vm: StudioViewModel
) {
    val atom: BlockAtom = pick.atom
    val saved: AtomEdit? = node.atomEdits[pick.atomId]
    val fp = AtomFingerprint(atom.tag, cleanLabel(atom.text), atom.kind)
    val cardShape = RoundedCornerShape(12.dp)
    val accent = Color(0xFFE3B4F5)
    val iconContext = LocalContext.current
    val webIcons = remember { WebIcons.entries(iconContext) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(pal.card)
            .border(1.dp, pal.line, cardShape)
            .padding(12.dp)
            .testTag("swap_icon_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PieceLabel("swap icon", pal, width = null)
        Box(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(pal.surface)
                .clickable { vm.openSheet(SheetTab.ICONS) }
                .padding(horizontal = 8.dp)
                .testTag("swap_icon_all_libraries"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "All libraries",
                fontFamily = Jakarta,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                maxLines = 1
            )
        }
        Column(
            modifier = Modifier.testTag("swap_icon_grid"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            POPULAR_ICONS.chunked(8).forEach { rowIcons ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowIcons.forEach { name ->
                        val active = saved?.icon == name
                        val entry = webIcons.firstOrNull { it.name.equals(name, ignoreCase = true) }
                        val vector = remember(entry?.id) { entry?.let { WebIcons.vector(iconContext, it.id) } }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) accent else pal.surface)
                                .clickable {
                                    vm.setAtomIcon(pick.nodeId, pick.atomId, if (active) null else name, fp)
                                }
                                .testTag("swap_icon_${name.lowercase().replace(' ', '_')}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (vector != null) {
                                Icon(
                                    vector,
                                    contentDescription = name,
                                    tint = if (active) Color(0xFF18181B) else pal.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = name.take(2),
                                    fontSize = 12.5.sp,
                                    color = if (active) Color(0xFF18181B) else pal.ink,
                                    fontFamily = Jakarta
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ----------------------------- True source + native inspector */

@Composable
internal fun TrueSourceCard(node: SceneNode, pal: WebSheetPalette, vm: StudioViewModel) {
    val context = LocalContext.current
    val record = HtmlBlockCatalogue.find(context, node.htmlBlockId)
    val brand = when {
        node.htmlBlockId?.startsWith("blocksso-") == true -> "blocks.so"
        else -> "beUI"
    }
    val tw = webTwPalette(pal.bg == Color(0xFF0A0A0C))
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tw.surface2)
            .border(1.dp, tw.line, shape)
            .padding(12.dp)
            .testTag("true_source_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("True source", fontFamily = Jakarta, fontSize = 14.sp, lineHeight = 18.7.sp, fontWeight = FontWeight.SemiBold, color = tw.ink2)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tw.ink.copy(alpha = 0.05f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = brand,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.5.sp,
                    lineHeight = 20.2.sp,
                    letterSpacing = 0.5.sp,
                    color = tw.muted
                )
            }
        }
        Text(
            "This is the block's own public code. Editing it re-renders the block from it.",
            fontFamily = Jakarta,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = tw.muted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tw.accent)
                .clickable { vm.openHtmlBlockSource(node.id) }
                .testTag("block_source_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "OPEN SOURCE",
                fontFamily = Jakarta,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.55.sp,
                color = Color(0xFF18181B)
            )
        }
        if (record == null) Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun WebInspectorTab(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    selectedNode: SceneNode?
) {
    val selectedNodes = state.nodes.filter { it.id in state.selectedIds }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (selectedNodes.size == 1 && selectedNode != null) {
            if (!selectedNode.htmlBlockId.isNullOrBlank()) {
                TrueSourceCard(selectedNode, pal, vm)
            }
            // Web Inspector order: selected-layer card + POSITION & SIZE first,
            // then the Block piece controls and its SWAP ICON grid, all in one scroll.
            // User-requested order: mini block card + POSITION & SIZE grid,
            // then SWAP ICON (icon atoms), then the rest of the inspector and
            // the Block piece controls, all inside one scroll.
            NativeInspectorSummary(selectedNode, state, vm, pal)
            val pick = state.atomPick
            if (pick != null && pick.nodeId == selectedNode.id && pick.atom.kind == "icon") {
                SwapIconCard(pick, selectedNode, pal, vm)
            }
            NativeInspectorDetails(selectedNode, vm, pal)
            if (pick != null && pick.nodeId == selectedNode.id) {
                BlockPieceCard(pick, selectedNode, pal, vm)
            }
        } else if (selectedNodes.isEmpty()) {
            NativeInspectorEmpty(state, pal)
        } else {
            NativeInspectorMulti(selectedNodes.size, pal, vm)
        }
    }
}

@Composable
private fun NativeInspectorEmpty(state: StudioUiState, pal: WebSheetPalette) {
    val artboard = state.artboard
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) { Text("▦", fontSize = 14.sp, color = pal.ink) }
            Column(Modifier.weight(1f)) {
                Text("No layer selected", fontFamily = Jakarta, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    "BOARD · ${Math.round(artboard.width)} × ${Math.round(artboard.height)}",
                    fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, letterSpacing = 0.57.sp, color = pal.muted
                )
            }
            Text("100%", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.muted)
        }
        InspectorSectionRow("POSITION & SIZE", "FRAME 01", pal)
        val fields = listOf(
            "X" to Math.round(artboard.x).toString(),
            "Y" to Math.round(artboard.y).toString(),
            "WIDTH" to Math.round(artboard.width).toString(),
            "HEIGHT" to Math.round(artboard.height).toString(),
            "ROTATION" to "0°",
            "RADIUS" to "0"
        )
        InspectorFieldsStatic(fields, pal)
        InspectorNote("Select a layer on the board to see its real position, size, effects and fill.", pal)
    }
}

@Composable
private fun NativeInspectorMulti(count: Int, pal: WebSheetPalette, vm: StudioViewModel) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) { Text("▣", fontSize = 14.sp, color = pal.ink) }
            Column(Modifier.weight(1f)) {
                Text("$count layers", fontFamily = Jakarta, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                Spacer(Modifier.height(2.dp))
                Text("MULTI-SELECTION", fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, letterSpacing = 0.57.sp, color = pal.muted)
            }
            Text("100%", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.muted)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            InspectorAction("Duplicate", pal) { vm.duplicateSelected() }
            InspectorAction("Group", pal) { vm.groupSelected() }
            InspectorAction("Ungroup", pal) { vm.ungroupSelected() }
            InspectorAction("Delete", pal, danger = true) { vm.deleteSelected() }
        }
        InspectorNote("One layer at a time shows the full inspector. Use Duplicate or Group here.", pal)
    }
}

@Composable
private fun InspectorAction(label: String, pal: WebSheetPalette, danger: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(pal.card)
            .border(1.dp, pal.line, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (danger) Color(0xFFF28B8B) else pal.ink)
    }
}

@Composable
private fun InspectorSectionRow(title: String, chip: String, pal: WebSheetPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 13.2.sp,
            letterSpacing = 1.09.sp,
            fontWeight = FontWeight.Normal,
            color = pal.muted
        )
        Text(
            text = chip.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 0.6.sp,
            color = pal.muted.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun InspectorNote(text: String, pal: WebSheetPalette) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 17.4.sp,
        color = pal.muted,
        fontFamily = Jakarta,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    )
}

@Composable
private fun InspectorFieldsStatic(fields: List<Pair<String, String>>, pal: WebSheetPalette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        fields.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (label, value) ->
                    InspectorFieldBox(label, value, pal, Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun InspectorFieldBox(label: String, value: String, pal: WebSheetPalette, modifier: Modifier, editable: Boolean = false, onValue: (String) -> Unit = {}) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            letterSpacing = 0.54.sp,
            color = pal.muted,
            maxLines = 1
        )
        Spacer(Modifier.height(1.dp))
        if (editable) {
            var text by remember(value) { mutableStateOf(value) }
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    text = raw
                    raw.toFloatOrNull()?.let { onValue(raw) }
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = pal.ink,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(pal.lav),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = pal.ink,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NativeInspectorSummary(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette
) {
    Column(modifier = Modifier.testTag("inspector_summary")) {
        // .li-selhead: web card icon, layer name, type row and opacity badge.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(pal.card)
                    .border(1.dp, pal.line, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(15.dp)) {
                    val s = size.width / 24f
                    val stroke = Stroke(width = 1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    drawRoundRect(
                        color = pal.ink,
                        topLeft = Offset(8f * s, 3f * s),
                        size = Size(12f * s, 15f * s),
                        cornerRadius = CornerRadius(2f * s, 2f * s),
                        style = stroke
                    )
                    val back = Path().apply {
                        moveTo(4f * s, 7f * s)
                        lineTo(4f * s, 19f * s)
                        quadraticBezierTo(4f * s, 21f * s, 6f * s, 21f * s)
                        lineTo(16f * s, 21f * s)
                    }
                    drawPath(back, pal.ink, style = stroke)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.15).sp,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${if (node.type == NodeType.COMPONENT) "CARD" else node.type.name} · 1 ITEM",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.57.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Text(
                text = "${Math.round(node.opacity * 100)}%",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = pal.muted,
                modifier = Modifier.testTag("inspector_opacity")
            )
        }

        InspectorSectionRow("POSITION & SIZE", "FRAME 01", pal)
        val fields = listOf(
            Triple("X", node.x, 0f),
            Triple("Y", node.y, 0f),
            Triple("WIDTH", node.width, 1f),
            Triple("HEIGHT", node.height, 1f),
            Triple("ROTATION", node.rotation, 0f),
            Triple("RADIUS", node.cornerRadius, 0f)
        )
        Column(
            modifier = Modifier.testTag("inspector_position_fields"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            fields.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { (label, value, min) ->
                        InspectorFieldBox(
                            label = label,
                            value = Math.round(value).toString(),
                            pal = pal,
                            modifier = Modifier.weight(1f),
                            editable = true,
                            onValue = { raw ->
                                val parsed = raw.toFloatOrNull() ?: return@InspectorFieldBox
                                val v = Math.max(min, parsed)
                                vm.updateSelectedNode(true) {
                                    when (label) {
                                        "X" -> it.copy(x = v)
                                        "Y" -> it.copy(y = v)
                                        "WIDTH" -> it.copy(width = v)
                                        "HEIGHT" -> it.copy(height = v)
                                        "ROTATION" -> it.copy(rotation = v)
                                        else -> it.copy(cornerRadius = v)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeInspectorDetails(
    node: SceneNode,
    vm: StudioViewModel,
    pal: WebSheetPalette
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        InspectorSectionRow("POSITION", "STATUS", pal)
        val cardShape = RoundedCornerShape(10.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(pal.card)
                .border(1.dp, pal.line, cardShape)
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            InspectorCardRow("POSITION", "Absolute · X ${Math.round(node.x)} / Y ${Math.round(node.y)}", pal)
            InspectorCardRow("LOCKED", if (node.locked) "On" else "Off", pal, toggle = true) {
                vm.updateSelectedNode(true) { it.copy(locked = !it.locked) }
            }
            InspectorCardRow("VISIBLE", if (node.visible) "On" else "Off", pal, toggle = true) {
                vm.updateSelectedNode(true) { it.copy(visible = !it.visible) }
            }
        }

        InspectorSectionRow("EFFECTS", "${node.effects.size} ON", pal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(pal.card)
                .border(1.dp, pal.line, cardShape)
                .padding(horizontal = 9.dp, vertical = 8.dp)
        ) {
            if (node.effects.isEmpty()) {
                Text(
                    "No effects on this layer.",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    color = pal.muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                )
            } else {
                node.effects.forEach { eff ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(pal.lav.copy(alpha = 0.3f))
                                .border(1.dp, pal.line, RoundedCornerShape(7.dp))
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                eff.title,
                                fontFamily = Jakarta,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.ink
                            )
                            Text(
                                "MOTION EFFECT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.57.sp,
                                color = pal.muted
                            )
                        }
                    }
                }
            }
        }

        InspectorSectionRow("FILL & STROKE", "1 / 1", pal)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(pal.card)
                .border(1.dp, pal.line, cardShape)
                .padding(horizontal = 9.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colorFromHex(node.fill.solidHex, Color(0xFF000000)))
                            .border(1.dp, pal.line, RoundedCornerShape(4.dp))
                    )
                    key(node.fill.solidHex) {
                        PieceTextField(
                            initial = node.fill.solidHex,
                            pal = pal,
                            onCommit = { raw ->
                                val v = normalizeHexInput(raw)
                                if (isHex6(v)) vm.updateSelectedNode(true) { it.copy(fill = it.fill.copy(solidHex = v)) }
                            },
                            modifier = Modifier.width(72.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    key(node.opacity) {
                        PieceTextField(
                            initial = Math.round(node.opacity * 100).toString(),
                            pal = pal,
                            numeric = true,
                            onCommit = { raw ->
                                raw.toFloatOrNull()?.let { v ->
                                    vm.updateSelectedNode(true) { it.copy(opacity = (v.coerceIn(0f, 100f)) / 100f) }
                                }
                            },
                            modifier = Modifier.width(44.dp)
                        )
                    }
                    Text("%", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.ink)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (node.strokeWidth > 0f) "STROKE" else "NO STROKE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.54.sp,
                    color = pal.muted
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (node.strokeWidth > 0f) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(colorFromHex(node.strokeHex, Color(0xFF000000)))
                                .border(1.dp, pal.line, RoundedCornerShape(4.dp))
                        )
                    }
                    key(node.strokeWidth) {
                        PieceTextField(
                            initial = Math.round(node.strokeWidth).toString(),
                            pal = pal,
                            numeric = true,
                            onCommit = { raw ->
                                raw.toFloatOrNull()?.let { v ->
                                    vm.updateSelectedNode(true) { it.copy(strokeWidth = v.coerceAtLeast(0f)) }
                                }
                            },
                            modifier = Modifier.width(44.dp)
                        )
                    }
                    Text("PX", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.ink)
                }
            }
        }
    }
}

@Composable
private fun InspectorCardRow(
    keyLabel: String,
    value: String,
    pal: WebSheetPalette,
    toggle: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = keyLabel,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            letterSpacing = 0.54.sp,
            color = pal.muted
        )
        if (toggle && onClick != null) {
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (value == "On") pal.ink else Color.Transparent)
                    .border(1.dp, pal.line, RoundedCornerShape(5.dp))
                    .clickable { onClick() }
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    color = if (value == "On") pal.bg else pal.muted
                )
            }
        } else {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = pal.ink,
                maxLines = 1
            )
        }
    }
}
