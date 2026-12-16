package com.example.inkstudio.ui.sheets

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.data.KitsCard
import com.example.inkstudio.model.AtomEdit
import com.example.inkstudio.model.AtomFingerprint
import com.example.inkstudio.model.AtomPick
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PieceMotion
import com.example.inkstudio.model.PieceSpring
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/* Web phone sheet tokens: src/ink/ink.css .native-sheet and data-theme=dark. */
private data class WebSheetPalette(
    val bg: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val card: Color,
    val lav: Color,
    val surface: Color,
    val lavInk: Color
)

private fun webSheetPalette(dark: Boolean): WebSheetPalette =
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
        muted = Color(0xFF726E67),
        line = Color(0x24121211),
        card = Color(0x80FFFFFF),
        lav = Color(0xFFB583CE),
        surface = Color(0xFFFFFFFF),
        lavInk = Color(0xFF24152E)
    )

private val PIECE_FONTS = listOf(
    Triple("sans", "Sans", "'Plus Jakarta Sans', ui-sans-serif, system-ui, sans-serif"),
    Triple("serif", "Serif", "Georgia, 'Times New Roman', serif"),
    Triple("mono", "Mono", "ui-monospace, SFMono-Regular, Menlo, monospace")
)

private val PIECE_MOTION_PRESETS = listOf(
    "fade-up" to "Fade up",
    "fade-in" to "Fade in",
    "scale-in" to "Scale in",
    "slide-left" to "Slide left",
    "pop" to "Pop",
    "spring" to "Spring"
)

private val POPULAR_ICONS = listOf(
    "Arrow Right", "Check", "Plus", "X", "Star", "Heart", "Search", "Bell",
    "Mail", "Trash", "Download", "Play", "Settings", "Calendar", "User", "Lock"
)

private val HEX_PRESETS = listOf(
    "#FFFFFF", "#F2EEE6", "#E2B6F6", "#E3B4F5", "#18181B", "#0A0A0C", "#638BFF", "#FF6A2B"
)

private data class WebSheetMeta(val title: String, val sub: String, val footL: String, val footR: String)

private fun webSheetTabs(state: StudioUiState, hasBenchoColors: Boolean = false): List<Pair<SheetTab, String>> {
    val single = state.selectedIds.size == 1
    val inspectorLabel = when {
        single -> "Edit Item"
        state.selectedIds.size >= 2 -> "${state.selectedIds.size} Selected"
        else -> "Board"
    }
    val list = mutableListOf<Pair<SheetTab, String>>()
    list += SheetTab.IMPORT to "Import"
    list += SheetTab.INSPECTOR to inspectorLabel
    if (hasBenchoColors) list += SheetTab.COLORS to "Colors"
    list += SheetTab.SHAPES to "Shapes"
    list += SheetTab.STYLES to "Styles"
    list += SheetTab.KITS to "Kits"
    list += SheetTab.IMAGES to "Images"
    list += SheetTab.EXPORT to "Export"
    list += SheetTab.ICONS to "Icons"
    list += SheetTab.FIGMA to "Plug-ins"
    list += SheetTab.MOTION to "Motion"
    list += SheetTab.LAYERS to "Layers"
    list += SheetTab.SHARE to "Share"
    list += SheetTab.STATES to "States"
    list += SheetTab.SETTINGS to "Settings"
    return list
}

private fun isVectorType(type: NodeType): Boolean = when (type) {
    NodeType.RECT, NodeType.ELLIPSE, NodeType.LINE, NodeType.POLYGON, NodeType.STAR, NodeType.BLOB, NodeType.PATH -> true
    else -> false
}

private fun webSheetMeta(state: StudioUiState, tab: SheetTab, selectedNode: SceneNode?): WebSheetMeta {
    val single = state.selectedIds.size == 1 && selectedNode != null
    return when (tab) {
        SheetTab.IMPORT -> WebSheetMeta("Import", "IMPORT / BOARD", "STAYS ON THIS DEVICE", "JSON · SVG · PDF · AI · PSD")
        SheetTab.INSPECTOR -> {
            if (single && selectedNode != null && isVectorType(selectedNode.type)) {
                val count = selectedNode.anchors?.size ?: 4
                WebSheetMeta("Vector", "BOARD / DIRECT SELECT", "$count NODES · 1 PATH", "DIRECT SELECT")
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
        SheetTab.COLORS -> WebSheetMeta("Colors", "STYLES / COLOR", "STYLE TOKENS", "MYDESIGN SYSTEM")
        SheetTab.SHARE -> WebSheetMeta("Share", "BOARD / LINK & ACCESS", "POSTER SHARE", "BOARD LINK · EMBED")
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
        SheetTab.ICONS -> WebSheetMeta("Icons", "ASSETS / MONOLINE 24 GRID", "205 MARKS / 11 SETS", "VECTOR · 24 GRID")
        SheetTab.EXPORT -> WebSheetMeta("Export", "EXPORT / POSTER", "READY TO EXPORT", "PNG · SVG · GSAP · LOTTIE · INK")
        SheetTab.FIGMA -> WebSheetMeta("Plug-ins", "ASSETS / PLUG-INS", "PLUG-INS", "INSTALLED")
        SheetTab.LAYERS -> WebSheetMeta("Layers", "BOARD / SCENE STACK", "${state.nodes.size} LAYERS", "REORDER · HIDE · LOCK")
        SheetTab.MOTION -> WebSheetMeta(
            "Motion", "MOTION / BOARD",
            "${String.format(Locale.US, "%.2f", state.motion.currentTimeMs / 1000f)}S / ${String.format(Locale.US, "%.2f", state.motion.durationMs / 1000f)}S",
            "GSAP · LOTTIE · TIMELINE"
        )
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

private fun normalizeHexInput(raw0: String): String {
    val stripped = raw0.trim().removePrefix("#")
    val expanded = if (stripped.length == 3) stripped.map { "$it$it" }.joinToString("") else stripped
    val normalized = if (expanded.length == 6 && expanded.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
        "#" + expanded.lowercase(Locale.US)
    } else stripped
    return normalized
}

private fun isHex6(value: String): Boolean =
    Regex("^#[0-9a-fA-F]{6}$").matches(value)

@Composable
fun WebStudioPhoneSheet(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val activeTab = state.activeSheet ?: return
    val pal = webSheetPalette(state.themeDark)
    var kitDetail by remember { mutableStateOf<KitsCard?>(null) }
    LaunchedEffect(activeTab) { kitDetail = null }
    if (kitDetail != null) {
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
            modifier = Modifier.fillMaxSize()
        )
        return
    }
    val selectedNode = if (state.selectedIds.size == 1) {
        state.nodes.firstOrNull { it.id == state.selectedIds[0] }
    } else null
    val sheetContext = LocalContext.current
    val hasBenchoColors = remember(selectedNode?.id, selectedNode?.benchoBlock) {
        BenchoSettings.hasColorPanel(BenchoSettings.spec(sheetContext, selectedNode?.benchoBlock))
    }
    val tabs = webSheetTabs(state, hasBenchoColors)
    val meta = webSheetMeta(state, activeTab, selectedNode)
    val tabListState = rememberLazyListState()
    // Web tabRefs scrollIntoView({block:'nearest', inline:'nearest'}) scrolls the
    // inner strip only when the active tab is clipped by the scrollport (x 16..377.6);
    // otherwise it leaves the scroll offset alone. No extra padding is subtracted.
    LaunchedEffect(activeTab, tabs.size) {
        val index = tabs.indexOfFirst { it.first == activeTab }
        if (index < 0) return@LaunchedEffect
        kotlinx.coroutines.delay(40)
        val info = tabListState.layoutInfo
        val viewportStart = info.viewportStartOffset
        val viewportEnd = info.viewportEndOffset
        var item = info.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) {
            // Off-screen active tab: bring it to the nearest edge like scrollIntoView.
            tabListState.scrollToItem(index)
            val info2 = tabListState.layoutInfo
            item = info2.visibleItemsInfo.firstOrNull { it.index == index }
            if (item != null && index > 0 && item.offset == 0) {
                // scrollToItem put it at the start; web right-aligns a tab that was off the right edge.
                val end = item.offset + item.size
                if (end < info2.viewportEndOffset) {
                    tabListState.animateScrollBy((info2.viewportEndOffset - end).toFloat())
                }
            }
        } else if (item.offset < viewportStart) {
            tabListState.animateScrollBy((item.offset - viewportStart).toFloat())
        } else if (item.offset + item.size > viewportEnd) {
            tabListState.animateScrollBy((item.offset + item.size - viewportEnd).toFloat())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pal.bg)
            .testTag("phase2_sheet")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // .ns-top: 56px, padding 0 16px, gap 10px.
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
                        .border(1.dp, pal.line, CircleShape)
                        .clickable { vm.openSheet(null) }
                        .testTag("sheet_back"),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(18.dp)) {
                        // Lucide 2.15 stroke inside an 18 dp (24 unit) box.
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
                Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                    Text(
                        text = meta.title,
                        fontFamily = Jakarta,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 15.sp,
                        letterSpacing = (-0.3).sp,
                        color = pal.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("sheet_heading")
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = meta.sub,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 6.4.sp,
                        letterSpacing = 0.96.sp,
                        color = pal.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, pal.line, CircleShape)
                        .clickable { vm.openSheet(null) }
                        .testTag("sheet_close"),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(14.dp).offset(x = 0.75.dp)) {
                        // Lucide X: stroke 2 in a 24 unit box, path 6..18 → 0.25..0.75.
                        // +0.75 dp lands the glyph on web's measured centre (360.5 px).
                        val stroke = (2f * 14f / 24f).dp.toPx()
                        val a = size.width * 0.25f
                        val b = size.width * 0.75f
                        drawLine(pal.muted, androidx.compose.ui.geometry.Offset(a, a), androidx.compose.ui.geometry.Offset(b, b), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(pal.muted, androidx.compose.ui.geometry.Offset(b, a), androidx.compose.ui.geometry.Offset(a, b), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }

            // .ns-tabs: 38px, padding 0 16px, border-bottom 1px line.
            // Web keeps Separate pinned at the right of the tab row, above
            // every tab. It sits after a divider and before the close button.
            // Web StudioSheet shows Separate only for LandingKit / blocks.so / beUI cards
            // (selOneBlock); a dropped Bencho wake-slider card does not show it.
            val showSeparate = selectedNode?.htmlBlockId != null &&
                selectedNode.benchoBlock == null && selectedNode.pieceClip == null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    state = tabListState,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("sheet_tab_row"),
                    contentPadding = PaddingValues(0.dp),
                    // Web's inner strip uses gap-1 (4 CSS px between buttons). At 420 dpi
                    // 4.dp rounds to 11 px (4.19 dp) and tabs drift ~2.4 px by Export;
                    // 3.9.dp rounds to 10 px, keeping tab boxes within ~0.5 px of web.
                    horizontalArrangement = Arrangement.spacedBy(3.9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(tabs, key = { _, item -> item.first.name }) { _, (tab, label) ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) pal.lav else Color.Transparent)
                                .clickable { vm.openSheet(tab) }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = Jakarta,
                                fontSize = 8.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) pal.lavInk else pal.muted,
                                maxLines = 1,
                                modifier = Modifier.testTag("sheet_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
                if (showSeparate) {
                    Spacer(Modifier.width(2.dp))
                    Box(modifier = Modifier.size(1.dp, 18.dp).background(pal.line))
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 8.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.lav)
                            .clickable {
                                vm.clearAtomPick()
                                vm.exitAtomMode()
                                selectedNode?.id?.let { vm.separateBlock(it) }
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("sheet_separate"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Separate",
                            fontFamily = Jakarta,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF18181B),
                            maxLines = 1
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(pal.line))

            // .ns-body: padding 15px 16px 0, margin-bottom 95px.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 95.dp)
            ) {
                when (activeTab) {
                    SheetTab.KITS -> Box(Modifier.fillMaxSize().padding(top = 15.dp)) {
                        HtmlBlockCatalogueTab(
                            state = state,
                            initialBrand = "motionlab",
                            onDrop = vm::dropHtmlBlock,
                            modifier = Modifier.fillMaxSize(),
                            onOpenDetail = { kitDetail = it },
                            onAnnounce = vm::announce
                        )
                    }
                    SheetTab.BLOCKS -> Box(Modifier.fillMaxSize().padding(top = 15.dp)) {
                        HtmlBlockCatalogueTab(
                            state = state,
                            initialBrand = "blocksso",
                            onDrop = vm::dropHtmlBlock,
                            modifier = Modifier.fillMaxSize(),
                            onOpenDetail = { kitDetail = it },
                            onAnnounce = vm::announce
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 16.dp, top = 15.dp)
                    ) {
                        WebSheetTabBody(activeTab, state, vm, pal, selectedNode)
                    }
                }
            }
        }

        // .ns-foot: absolute left/right 16px bottom 24px, mono 6.2px.
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                // Web .ns-foot sits at y 818.7 on 393x852; 17dp bottom lands the
                // dot at y 821-824 and the text at 820-824 in the native frame.
                .padding(start = 16.dp, end = 16.dp, bottom = 17.dp)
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
                    fontSize = 6.2.sp,
                    letterSpacing = 0.62.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Text(
                text = meta.footR,
                fontFamily = FontFamily.Monospace,
                fontSize = 6.2.sp,
                letterSpacing = 0.62.sp,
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
    selectedNode: SceneNode?
) {
    when (activeTab) {
        SheetTab.IMPORT -> Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Import", fontFamily = Jakarta, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            Text(
                "JSON · SVG · PDF · AI · PSD stay on this device.",
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                color = pal.muted
            )
        }
        SheetTab.INSPECTOR -> WebInspectorTab(state, vm, pal, selectedNode)
        SheetTab.COLORS -> WebColorsTab(state, vm, selectedNode, Modifier.fillMaxSize())
        SheetTab.SHAPES -> WebShapesTab(state, vm, Modifier.fillMaxSize())
        SheetTab.STYLES -> WebStylesTab(state, vm, Modifier.fillMaxSize())
        SheetTab.IMAGES -> WebImagesTab(vm, Modifier.fillMaxSize())
        SheetTab.EXPORT -> ExportTabContent(state = state, onAnnounce = vm::announce)
        SheetTab.ICONS -> WebIconsTab(vm, Modifier.fillMaxSize())
        SheetTab.FIGMA -> FigmaTabContent(
            state = state,
            onImportRaw = vm::importFigmaOrSvg,
            onFetchUrl = vm::fetchPluginFromUrl,
            onRunPlugin = vm::runInstalledPlugin,
            onRemovePlugin = vm::removeInstalledPlugin
        )
        SheetTab.MOTION -> MotionTabContent(
            state = state,
            onSetMotionParams = vm::setMotionParams,
            onSetMotionLoop = vm::setMotionLoop,
            onAddKeyframe = vm::addKeyframeAtCurrentTime,
            onApplyKineticPreset = vm::applyKineticPresetToSelected,
            onApplyBreathingSpring = vm::applyBreathingSpringToSelected,
            onToggleEffectAtom = vm::toggleEffectAtomOnSelected
        )
        SheetTab.LAYERS -> Phase2LayersTab(state, vm, Modifier.fillMaxSize())
        SheetTab.SHARE -> ShareTabContent(
            state = state,
            onOpenExport = { vm.openSheet(SheetTab.EXPORT) },
            onOpenMotion = { vm.openSheet(SheetTab.MOTION) },
            onAnnounce = vm::announce
        )
        SheetTab.STATES -> MockupStatesTab(
            state = state,
            onOpenShapes = { vm.openSheet(SheetTab.SHAPES) },
            onOpenLayers = { vm.openSheet(SheetTab.LAYERS) },
            onOpenPlugins = { vm.openSheet(SheetTab.FIGMA) },
            onOpenShare = { vm.openSheet(SheetTab.SHARE) }
        )
        SheetTab.SETTINGS -> Phase2SettingsTab(state, vm, Modifier.fillMaxSize())
        else -> Box(Modifier.fillMaxSize())
    }
}

/* ----------------------------- Block piece (web StudioSheet lines 994-1210) */

private fun cleanLabel(t: String): String {
    val s = t.replace(Regex("\\s+"), " ").trim()
    if (s.length >= 4 && s.length % 2 == 0) {
        val half = s.substring(0, s.length / 2)
        if (half == s.substring(s.length / 2)) return half
    }
    return s
}

@Composable
private fun PieceLabel(text: String, pal: WebSheetPalette, modifier: Modifier = Modifier, width: Dp? = 64.dp) {
    Text(
        text = text.uppercase(Locale.US),
        fontFamily = FontFamily.Monospace,
        fontSize = 9.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.4.sp,
        color = pal.muted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        modifier = if (width != null) modifier.width(width) else modifier
    )
}

@Composable
private fun PieceTextField(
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
            .height(32.dp)
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.line, shape)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, fontSize = 12.sp, color = pal.muted.copy(alpha = 0.7f))
        }
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            singleLine = true,
            textStyle = TextStyle(fontSize = 11.sp, color = pal.ink, fontFamily = Jakarta),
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
private fun PieceHexRow(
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
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colorFromHex(cur, Color(0xFF888888)))
                    .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                    .clickable { menu = true }
            )
            DropdownMenu(
                expanded = menu,
                onDismissRequest = { menu = false },
                modifier = Modifier.background(pal.surface)
            ) {
                HEX_PRESETS.forEach { hex ->
                    DropdownMenuItem(
                        text = { Text(hex, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = pal.ink) },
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
private fun PieceRangeRow(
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
            fontSize = 10.sp,
            color = pal.muted,
            maxLines = 1,
            modifier = Modifier.width(valueWidth)
        )
    }
}

@Composable
private fun WebRangeSlider(
    value: Float,
    min: Float,
    max: Float,
    pal: WebSheetPalette,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latest by rememberUpdatedState(onValueChange)
    val range = (max - min).coerceAtLeast(0.001f)
    Box(
        modifier = modifier
            .height(24.dp)
            .pointerInput(min, max) {
                fun update(x: Float) {
                    val f = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    latest(min + f * range)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    update(down.position.x)
                    down.consume()
                    drag(down.id) { change ->
                        update(change.position.x)
                        change.consume()
                    }
                }
            }
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = 7.dp.toPx()
            val trackH = 4.dp.toPx()
            val x0 = r
            val x1 = size.width - r
            val f = ((value - min) / range).coerceIn(0f, 1f)
            val cx = x0 + (x1 - x0) * f
            drawRoundRect(
                color = pal.line,
                topLeft = androidx.compose.ui.geometry.Offset(x0, cy - trackH / 2f),
                size = androidx.compose.ui.geometry.Size(x1 - x0, trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f)
            )
            drawRoundRect(
                color = Color(0xFFE3B4F5),
                topLeft = androidx.compose.ui.geometry.Offset(x0, cy - trackH / 2f),
                size = androidx.compose.ui.geometry.Size((cx - x0).coerceAtLeast(0f), trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f)
            )
            drawCircle(color = Color(0xFFE3B4F5), radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy))
        }
    }
}

@Composable
private fun PieceSelect(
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
                .height(32.dp)
                .clip(shape)
                .background(pal.surface)
                .border(1.dp, pal.line, shape)
                .clickable { expanded = true }
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = options.firstOrNull { it.first == selected }?.second ?: options.first().second,
                fontSize = 11.sp,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("▾", fontSize = 9.sp, color = pal.muted)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(pal.surface)
        ) {
            options.forEach { (id, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 12.sp, color = pal.ink) },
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
private fun PieceMotionControls(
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
            .background(pal.surface.copy(alpha = 0.55f))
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
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    color = pal.muted,
                    modifier = Modifier.clickable { setMotion(null) }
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
                        Text("✓", fontSize = 9.sp, color = Color(0xFF18181B), fontWeight = FontWeight.Bold)
                    }
                }
                Text("Loop", fontSize = 11.sp, color = pal.ink, fontFamily = Jakarta)
            }
        }
    }
}

@Composable
private fun BlockPieceCard(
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
    val cardShape = RoundedCornerShape(12.dp)
    val accent = Color(0xFFE3B4F5)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(pal.card)
            .border(1.dp, pal.line, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Block piece", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "UNDO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.sp,
                    color = pal.muted.copy(alpha = if (vm.uiState.value.canUndo) 1f else 0.35f),
                    modifier = Modifier
                        .then(if (vm.uiState.value.canUndo) Modifier.clickable { vm.undo() } else Modifier)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                )
                Text(
                    "REDO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.sp,
                    color = pal.muted.copy(alpha = if (vm.uiState.value.canRedo) 1f else 0.35f),
                    modifier = Modifier
                        .then(if (vm.uiState.value.canRedo) Modifier.clickable { vm.redo() } else Modifier)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                )
                Text(
                    "DONE", fontFamily = FontFamily.Monospace, fontSize = 10.sp, letterSpacing = 1.sp,
                    color = pal.muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { vm.clearAtomPick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("piece_done")
                )
            }
        }
        Text(
            text = "${atom.tag} · ${atom.text.ifEmpty { atom.kind }}",
            fontFamily = Jakarta,
            fontSize = 11.sp,
            color = pal.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (hasText) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("text", pal)
                key(pick.atomId) {
                    PieceTextField(
                        initial = saved?.text ?: label,
                        pal = pal,
                        placeholder = label,
                        onCommit = { v -> vm.setAtomText(pick.nodeId, pick.atomId, v, fp) },
                        modifier = Modifier.weight(1f),
                        tag = "piece_text"
                    )
                }
            }
            // font size 8..72, Npx
            val fontSize = (css["font-size"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.fontSize)
                .coerceIn(8f, 72f)
            PieceRangeRow("font size", fontSize, 8f, 72f, "px", pal, { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "font-size", "${Math.round(v)}px")
            }, valueWidth = 40.dp)
            // weight 300..700
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PieceLabel("weight", pal)
                val currentWeight = css["font-weight"] ?: atom.fontWeight
                listOf("300", "400", "500", "600", "700").forEach { w ->
                    val on = currentWeight == w
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (on) accent else pal.card)
                            .clickable {
                                vm.setAtomCss(pick.nodeId, pick.atomId, "font-weight", if (on) null else w)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = w,
                            fontSize = 11.sp,
                            fontFamily = Jakarta,
                            color = if (on) Color(0xFF18181B) else pal.ink,
                            maxLines = 1
                        )
                    }
                }
            }
            // font select
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("font", pal)
                val fontId = PIECE_FONTS.firstOrNull { it.third == css["font-family"] }?.first ?: ""
                PieceSelect(
                    options = listOf("" to "Block font") + PIECE_FONTS.map { it.first to it.second },
                    selected = fontId,
                    pal = pal,
                    onSelect = { id ->
                        val stack = PIECE_FONTS.firstOrNull { it.first == id }?.third
                        vm.setAtomCss(pick.nodeId, pick.atomId, "font-family", stack)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            // line height 80..240%, stored /100
            val lhRaw = css["line-height"].orEmpty()
            val lhNum = lhRaw.removeSuffix("%").toFloatOrNull()
            val lineHeightPct = if (lhNum != null) Math.round(if (lhRaw.contains('%')) lhNum else lhNum * 100f).toFloat()
            else Math.round((atom.lineHeight ?: 1.5f) * 100f).toFloat()
            PieceRangeRow("line height", lineHeightPct, 80f, 240f, "%", pal, { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "line-height", (Math.round(v) / 100f).toString())
            })
            // tracking number -2..10 step .1
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("tracking", pal)
                val spNum = css["letter-spacing"]?.removeSuffix("px")?.toFloatOrNull() ?: (atom.letterSpacing ?: 0f)
                key(pick.atomId, spNum) {
                    PieceTextField(
                        initial = String.format(Locale.US, "%.2f", spNum).trimEnd('0').trimEnd('.'),
                        pal = pal,
                        numeric = true,
                        onCommit = { raw ->
                            val n = raw.toFloatOrNull() ?: return@PieceTextField
                            val v = n.coerceIn(-2f, 10f)
                            val rounded = Math.round(v * 100f) / 100f
                            vm.setAtomCss(pick.nodeId, pick.atomId, "letter-spacing", if (rounded == 0f) null else "${rounded}px")
                        },
                        modifier = Modifier.width(64.dp),
                        tag = "piece_tracking"
                    )
                }
                Text("px", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = pal.muted)
            }
        }

        PieceMotionControls(pick.nodeId, pick.atomId, saved?.motion, pal, vm)

        PieceHexRow("text color", css["color"] ?: atom.color, pal) { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "color", if (v == atom.color) null else v)
        }
        if (!atom.gradient) {
            PieceHexRow("fill", css["background-color"] ?: atom.bg, pal) { v ->
                vm.setAtomCss(pick.nodeId, pick.atomId, "background-color", if (v == atom.bg) null else v)
            }
        }
        val radiusValue = css["border-radius"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.radius
        PieceRangeRow("radius", radiusValue, 0f, 48f, "px", pal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "border-radius", if (v == 0f) null else "${Math.round(v)}px")
        })
        val borderValue = css["border-width"]?.removeSuffix("px")?.toFloatOrNull() ?: atom.strokeW
        PieceRangeRow("border", borderValue, 0f, 8f, "px", pal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "border-width", if (v == 0f) null else "${Math.round(v)}px")
        })
        if (borderValue > 0f) {
            PieceHexRow(
                "border color",
                css["border-color"] ?: (if (atom.stroke == "transparent" || atom.stroke.isBlank()) "#888888" else atom.stroke),
                pal
            ) { v -> vm.setAtomCss(pick.nodeId, pick.atomId, "border-color", v) }
        }
        val opacityRaw = css["opacity"]?.toFloatOrNull() ?: atom.opacity
        val opacityPct = if (opacityRaw <= 1f) opacityRaw * 100f else opacityRaw
        PieceRangeRow("opacity", opacityPct, 10f, 100f, "%", pal, { v ->
            vm.setAtomCss(pick.nodeId, pick.atomId, "opacity", if (v >= 100f) null else (v / 100f).toString())
        })
        if (atom.kind == "image") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PieceLabel("image url", pal)
                key(pick.atomId, saved?.src) {
                    PieceTextField(
                        initial = saved?.src ?: atom.src.orEmpty(),
                        pal = pal,
                        placeholder = "https://...",
                        onCommit = { v -> vm.setAtomSrc(pick.nodeId, pick.atomId, v.trim().ifEmpty { null }) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwapIconCard(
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
                fontSize = 9.5.sp,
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
                                    fontSize = 9.sp,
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
private fun TrueSourceCard(node: SceneNode, pal: WebSheetPalette, vm: StudioViewModel) {
    val context = LocalContext.current
    val record = HtmlBlockCatalogue.find(context, node.htmlBlockId)
    val brand = when {
        node.htmlBlockId?.startsWith("blocksso-") == true -> "blocks.so"
        else -> "beUI"
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("True source", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.ink)
            Text(
                text = brand,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
                color = pal.muted,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pal.card)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Text(
            "This is the block's own public code. Editing it re-renders the block from it.",
            fontSize = 11.sp,
            color = pal.muted,
            fontFamily = Jakarta
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(pal.lav)
                .clickable { vm.openHtmlBlockSource(node.id) }
                .testTag("block_source_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "OPEN SOURCE",
                fontFamily = Jakarta,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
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
                Text("No layer selected", fontFamily = Jakarta, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    "BOARD · ${Math.round(artboard.width)} × ${Math.round(artboard.height)}",
                    fontFamily = FontFamily.Monospace, fontSize = 5.7.sp, letterSpacing = 0.57.sp, color = pal.muted
                )
            }
            Text("100%", fontFamily = FontFamily.Monospace, fontSize = 6.4.sp, color = pal.muted)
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
                Text("$count layers", fontFamily = Jakarta, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                Spacer(Modifier.height(2.dp))
                Text("MULTI-SELECTION", fontFamily = FontFamily.Monospace, fontSize = 5.7.sp, letterSpacing = 0.57.sp, color = pal.muted)
            }
            Text("100%", fontFamily = FontFamily.Monospace, fontSize = 6.4.sp, color = pal.muted)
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
        Text(label, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, color = if (danger) Color(0xFFF28B8B) else pal.ink)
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
            fontSize = 6.4.sp,
            lineHeight = 7.7.sp,
            letterSpacing = 1.09.sp,
            fontWeight = FontWeight.Normal,
            color = pal.muted
        )
        Text(
            text = chip.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 6.sp,
            letterSpacing = 0.6.sp,
            color = pal.muted.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun InspectorNote(text: String, pal: WebSheetPalette) {
    Text(
        text = text,
        fontSize = 7.6.sp,
        lineHeight = 11.sp,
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
            fontSize = 5.4.sp,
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
                    fontSize = 7.6.sp,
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
                fontSize = 7.6.sp,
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
                    fontSize = 10.sp,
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
                    fontSize = 5.7.sp,
                    letterSpacing = 0.57.sp,
                    color = pal.muted,
                    maxLines = 1
                )
            }
            Text(
                text = "${Math.round(node.opacity * 100)}%",
                fontFamily = FontFamily.Monospace,
                fontSize = 6.4.sp,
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
                    fontSize = 7.6.sp,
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
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.ink
                            )
                            Text(
                                "MOTION EFFECT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 5.7.sp,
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
                    Text("%", fontFamily = FontFamily.Monospace, fontSize = 6.6.sp, color = pal.ink)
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
                    fontSize = 5.4.sp,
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
                    Text("PX", fontFamily = FontFamily.Monospace, fontSize = 6.6.sp, color = pal.ink)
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
            fontSize = 5.4.sp,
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
                    fontSize = 5.8.sp,
                    color = if (value == "On") pal.bg else pal.muted
                )
            }
        } else {
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 6.6.sp,
                color = pal.ink,
                maxLines = 1
            )
        }
    }
}
