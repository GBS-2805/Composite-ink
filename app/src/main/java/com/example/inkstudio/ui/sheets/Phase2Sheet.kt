package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The Phase 2 strip in the order the brief gives, with Colors only when a layer can take a colour. */
val Phase2SheetTabs: Set<SheetTab> = setOf(
    SheetTab.SHAPES,
    SheetTab.KITS,
    SheetTab.IMAGES,
    SheetTab.ICONS,
    SheetTab.FIGMA,
    SheetTab.IMPORT,
    SheetTab.INSPECTOR,
    SheetTab.COLORS,
    SheetTab.LAYERS,
    SheetTab.MOTION,
    SheetTab.SETTINGS
)

private val PHASE2_SWATCHES = listOf(
    "#000000", "#18181B", "#F4EFE6", "#EB631B",
    "#F59E0B", "#2563EB", "#059669", "#FFFFFF"
)

private fun phase2Tabs(showColors: Boolean): List<Pair<SheetTab, String>> {
    val list = mutableListOf<Pair<SheetTab, String>>()
    list += SheetTab.SHAPES to "Shapes"
    list += SheetTab.KITS to "Kits"
    list += SheetTab.IMAGES to "Images"
    list += SheetTab.ICONS to "Icons"
    list += SheetTab.FIGMA to "Plug-ins"
    list += SheetTab.IMPORT to "Import"
    list += SheetTab.INSPECTOR to "Inspector"
    if (showColors) list += SheetTab.COLORS to "Colors"
    list += SheetTab.LAYERS to "Layers"
    list += SheetTab.MOTION to "Motion"
    list += SheetTab.SETTINGS to "Settings"
    return list
}

private fun sheetTitle(tab: SheetTab): String = when (tab) {
    SheetTab.SHAPES -> "Shapes"
    SheetTab.KITS -> "Kits"
    SheetTab.IMAGES -> "Images"
    SheetTab.ICONS -> "Icons"
    SheetTab.FIGMA -> "Plug-ins"
    SheetTab.IMPORT -> "Import"
    SheetTab.INSPECTOR -> "Inspector"
    SheetTab.COLORS -> "Colors"
    SheetTab.LAYERS -> "Layers"
    SheetTab.MOTION -> "Motion"
    SheetTab.SETTINGS -> "Settings"
    SheetTab.BLOCKS -> "Blocks"
    else -> tab.name.lowercase().replaceFirstChar { it.uppercase() }
}

private fun sheetSubtitle(tab: SheetTab): String = when (tab) {
    SheetTab.SHAPES -> "ASSETS / SHAPES"
    SheetTab.KITS -> "ASSETS / BLOCK KITS"
    SheetTab.IMAGES -> "LIBRARY / ALL MEDIA"
    SheetTab.ICONS -> "ASSETS / MONOLINE 24 GRID"
    SheetTab.FIGMA -> "ASSETS / PLUG-INS"
    SheetTab.IMPORT -> "IMPORT / BOARD"
    SheetTab.INSPECTOR -> "INSPECTOR / BOARD"
    SheetTab.COLORS -> "STYLES / COLOR"
    SheetTab.LAYERS -> "BOARD / SCENE STACK"
    SheetTab.MOTION -> "MOTION / BOARD"
    SheetTab.SETTINGS -> "STUDIO / PREFERENCES"
    SheetTab.BLOCKS -> "ASSETS / BLOCKS.SO"
    else -> "STUDIO / PANEL"
}

private fun formatNum(v: Float): String =
    if (abs(v - v.roundToInt()) < 0.05f) v.roundToInt().toString()
    else String.format(Locale.US, "%.1f", v)

private fun typeName(type: NodeType): String = when (type) {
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

@Composable
fun Phase2BottomSheet(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val activeTab = state.activeSheet ?: return
    val showColors = state.selectedIds.isNotEmpty()
    val tabs = remember(showColors) { phase2Tabs(showColors) }
    val context = LocalContext.current
    val density = LocalDensity.current
    // Use the full display metrics height so an IME resize does not change the sheet's stored fraction.
    val containerHeightPx = remember(context.resources.configuration.orientation) {
        context.resources.displayMetrics.heightPixels.toFloat().coerceAtLeast(1f)
    }
    // In landscape the 30% snap is short: use a tighter header so the tabs and body stay usable.
    val compactChrome = containerHeightPx / density.density < 520f

    LaunchedEffect(activeTab, showColors) {
        if (activeTab == SheetTab.COLORS && !showColors) vm.openSheet(SheetTab.INSPECTOR)
    }

    var livePercent by remember { mutableFloatStateOf(state.sheetHeightPercent) }
    var dragging by remember { mutableStateOf(false) }
    val committed by rememberUpdatedState(state.sheetHeightPercent)
    LaunchedEffect(state.sheetHeightPercent) {
        if (!dragging) livePercent = state.sheetHeightPercent
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTab, tabs) {
        val index = tabs.indexOfFirst { it.first == activeTab }
        if (index >= 0) listState.animateScrollToItem(index)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val desired = (containerHeightPx * livePercent / 100f).roundToInt()
                    val heightPx = desired.coerceIn(1, constraints.maxHeight)
                    val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, heightPx))
                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                }
                .testTag("phase2_sheet")
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape)
                .pointerInput(Unit) {
                    // A hit target across the whole sheet blocks taps from reaching the board behind it.
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent()
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                DragHandle(
                    containerHeightPx = containerHeightPx,
                    committed = state.sheetHeightPercent,
                    compact = compactChrome,
                    onLive = { livePercent = it },
                    onRelease = {
                        livePercent = it
                        vm.setSheetHeightPercent(it)
                    },
                    onDragging = { dragging = it }
                )

                // Top bar: back, real heading + meta, close.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compactChrome) 34.dp else 46.dp)
                        .padding(horizontal = if (compactChrome) 2.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { vm.openSheet(null) },
                        modifier = Modifier.size(if (compactChrome) 30.dp else 40.dp).testTag("sheet_back")
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                    ) {
                        Text(
                            text = sheetTitle(activeTab),
                            fontSize = if (compactChrome) 13.sp else 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("sheet_heading")
                        )
                        Text(
                            text = sheetSubtitle(activeTab),
                            fontFamily = FontFamily.Monospace,
                            fontSize = if (compactChrome) 7.sp else 8.5.sp,
                            letterSpacing = 0.6.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { vm.openSheet(null) },
                        modifier = Modifier.size(if (compactChrome) 30.dp else 40.dp).testTag("sheet_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close panel", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().height(if (compactChrome) 32.dp else 42.dp).testTag("sheet_tab_row"),
                    contentPadding = PaddingValues(horizontal = if (compactChrome) 8.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compactChrome) 5.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(tabs.size, key = { index -> tabs[index].first.name }) { index ->
                        val (tab, label) = tabs[index]
                        val selected = tab == activeTab
                        val tabShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .height(if (compactChrome) 26.dp else 32.dp)
                                .clip(tabShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                    tabShape
                                )
                                .clickable { vm.openSheet(tab) }
                                .padding(horizontal = if (compactChrome) 10.dp else 12.dp)
                                .testTag("sheet_tab_${tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = if (compactChrome) 11.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Phase2TabBody(activeTab, state, vm)
                }
            }
        }
    }
}

@Composable
private fun DragHandle(
    containerHeightPx: Float,
    committed: Float,
    compact: Boolean,
    onLive: (Float) -> Unit,
    onRelease: (Float) -> Unit,
    onDragging: (Boolean) -> Unit
) {
    val currentCommitted by rememberUpdatedState(committed)
    val currentOnLive by rememberUpdatedState(onLive)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val currentOnDragging by rememberUpdatedState(onDragging)
    // Window Y keeps the finger tracking correct while the sheet itself moves under the finger.
    val handleTopWindowY = remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 14.dp else 28.dp)
            .onGloballyPositioned { coords ->
                handleTopWindowY.floatValue = coords.localToWindow(androidx.compose.ui.geometry.Offset.Zero).y
            }
            .testTag("sheet_drag_handle")
            .pointerInput(containerHeightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val startY = handleTopWindowY.floatValue + down.position.y
                    val startPercent = currentCommitted
                    var live = startPercent
                    down.consume()
                    currentOnDragging(true)
                    currentOnLive(live)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        val windowY = handleTopWindowY.floatValue + change.position.y
                        val pressed = change.pressed
                        change.consume()
                        if (!pressed) break
                        val next = SheetMetrics.livePercent(startPercent, startY, windowY, containerHeightPx)
                        if (next != live) {
                            live = next
                            currentOnLive(live)
                        }
                    }
                    val snapped = SheetMetrics.snapPercent(live)
                    currentOnDragging(false)
                    currentOnLive(snapped)
                    currentOnRelease(snapped)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (compact) 34.dp else 40.dp)
                .height(if (compact) 3.dp else 4.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun Phase2TabBody(activeTab: SheetTab, state: StudioUiState, vm: StudioViewModel) {
    val existingModifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 8.dp)
    when (activeTab) {
        SheetTab.SHAPES -> Box(existingModifier) {
            ShapesTabContent(
                state = state,
                onSelectTool = { tool ->
                    vm.selectTool(tool)
                    if (tool != ToolId.POLYGON) vm.openSheet(null)
                },
                onPolygonSidesChange = vm::setPolygonSides,
                onApplyBooleanOp = vm::applyBooleanOp
            )
        }
        SheetTab.KITS -> HtmlBlockCatalogueTab(
            state = state,
            initialBrand = "beui",
            onDrop = vm::dropHtmlBlock,
            modifier = Modifier.fillMaxSize().padding(top = 2.dp)
        )
        SheetTab.BLOCKS -> HtmlBlockCatalogueTab(
            state = state,
            initialBrand = "blocksso",
            onDrop = vm::dropHtmlBlock,
            modifier = Modifier.fillMaxSize().padding(top = 2.dp)
        )
        SheetTab.IMAGES -> Box(existingModifier) {
            ImagesTabContent(
                onPickImageUri = vm::insertImageUri,
                onPickSvgUri = vm::importSvgUri,
                onImportDocument = vm::importDocumentUri,
                lastImportReport = state.lastImportReport,
                svgError = state.svgError,
                onClearSvgError = vm::clearSvgError
            )
        }
        SheetTab.ICONS -> Box(existingModifier) {
            MockupIconsTab(onInsertIcon = vm::insertIconPath)
        }
        SheetTab.FIGMA -> Box(existingModifier) {
            FigmaTabContent(
                state = state,
                onImportRaw = vm::importFigmaOrSvg,
                onFetchUrl = vm::fetchPluginFromUrl,
                onRunPlugin = vm::runInstalledPlugin,
                onRemovePlugin = vm::removeInstalledPlugin
            )
        }
        SheetTab.IMPORT -> ImportPlaceholder(Modifier.fillMaxSize())
        SheetTab.INSPECTOR -> Phase2InspectorTab(state, vm, Modifier.fillMaxSize())
        SheetTab.COLORS -> Phase2ColorsTab(state, vm, Modifier.fillMaxSize())
        SheetTab.LAYERS -> Phase2LayersTab(state, vm, Modifier.fillMaxSize())
        SheetTab.MOTION -> Box(existingModifier) {
            MotionTabContent(
                state = state,
                onSetMotionParams = vm::setMotionParams,
                onSetMotionLoop = vm::setMotionLoop,
                onAddKeyframe = vm::addKeyframeAtCurrentTime,
                onApplyKineticPreset = vm::applyKineticPresetToSelected,
                onApplyBreathingSpring = vm::applyBreathingSpringToSelected,
                onToggleEffectAtom = vm::toggleEffectAtomOnSelected
            )
        }
        SheetTab.SETTINGS -> Phase2SettingsTab(state, vm, Modifier.fillMaxSize())
        else -> ImportPlaceholder(Modifier.fillMaxSize())
    }
}

@Composable
private fun ImportPlaceholder(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Import is not built yet.",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "File import comes in Phase 4. There is no file picker and no fake drop area in this tab now. SVG, PSD, AI, PDF and Figma files will land on this board there.",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/* ------------------------------------------------------------------ inspector */

@Composable
private fun NumberControl(
    label: String,
    semanticLabel: String,
    value: Float,
    tagPrefix: String,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValue: (Float, Boolean) -> Unit
) {
    var sliderDragging by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.width(58.dp)
        )
        CompactNumberField(
            value = value,
            semanticLabel = semanticLabel,
            tag = "${tagPrefix}_field",
            modifier = Modifier.width(64.dp)
        ) { next, record ->
            onValue(next, record)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { next ->
                val record = !sliderDragging
                sliderDragging = true
                onValue(next, record)
            },
            onValueChangeFinished = { sliderDragging = false },
            valueRange = range,
            modifier = Modifier.weight(1f).testTag("${tagPrefix}_slider")
        )
    }
}

@Composable
private fun CompactNumberField(
    value: Float,
    semanticLabel: String,
    tag: String,
    modifier: Modifier = Modifier,
    onValue: (Float, Boolean) -> Unit
) {
    var text by remember { mutableStateOf(formatNum(value)) }
    var editing by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var lastSentParsed by remember { mutableStateOf<Float?>(null) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(8.dp)
    LaunchedEffect(value, editing) {
        if (!editing) {
            text = formatNum(value)
            lastSentParsed = null
        } else {
            // A value change that we did not type (undo, slider, a palette tap) still shows at once.
            val last = lastSentParsed
            if (last == null || abs(last - value) > 0.05f) {
                text = formatNum(value)
            }
        }
    }
    BasicTextField(
        value = text,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '-' || it == '.' }.take(8)
            text = filtered
            editing = true
            val parsed = filtered.toFloatOrNull()
            if (parsed != null) {
                lastSentParsed = parsed
                val record = !historyOpen
                historyOpen = true
                onValue(parsed, record)
            }
        },
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics { contentDescription = semanticLabel }
            .testTag(tag)
            .onFocusChanged { focus ->
                if (focus.isFocused) {
                    editing = true
                } else {
                    editing = false
                    historyOpen = false
                    text = formatNum(value)
                }
            }
    )
}

@Composable
private fun HexColorField(
    value: String,
    semanticLabel: String,
    tag: String,
    modifier: Modifier = Modifier,
    allowTransparent: Boolean = false,
    onHex: (String, Boolean) -> Unit
) {
    var text by remember { mutableStateOf(value) }
    var editing by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(8.dp)
    LaunchedEffect(value, editing) {
        if (!editing) {
            text = value
        } else {
            val complete = Regex("^#[0-9a-fA-F]{6}$").matches(text) ||
                (allowTransparent && text.equals("transparent", ignoreCase = true))
            if (complete && !text.equals(value, ignoreCase = true)) {
                text = value
            }
        }
    }
    BasicTextField(
        value = text,
        onValueChange = { raw ->
            val cleaned = raw.trim()
            val next = when {
                allowTransparent && cleaned.startsWith("transparent", ignoreCase = true) ->
                    if (cleaned.length > "transparent".length) "transparent" else cleaned
                else -> {
                    val digits = cleaned.removePrefix("#")
                        .filter { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
                        .take(6)
                    if (digits.isNotEmpty() || cleaned.startsWith("#")) "#$digits" else ""
                }
            }
            text = next
            editing = true
            val normalized = when {
                allowTransparent && next.equals("transparent", ignoreCase = true) -> "transparent"
                Regex("^#[0-9a-fA-F]{6}$").matches(next) -> next.lowercase(Locale.US)
                else -> null
            }
            if (normalized != null) {
                val record = !historyOpen
                historyOpen = true
                onHex(normalized, record)
            }
        },
        singleLine = true,
        textStyle = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics { contentDescription = semanticLabel }
            .testTag(tag)
            .onFocusChanged { focus ->
                if (focus.isFocused) {
                    editing = true
                } else {
                    editing = false
                    historyOpen = false
                    text = value
                }
            }
    )
}

@Composable
private fun BlockTextField(
    label: String,
    semanticLabel: String,
    value: String,
    tag: String,
    singleLine: Boolean = true,
    onValue: (String, Boolean) -> Unit
) {
    var text by remember { mutableStateOf(value) }
    var editing by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    var lastSent by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(8.dp)
    LaunchedEffect(value, editing) {
        if (!editing) {
            text = value
            lastSent = value
        } else if (lastSent != null && value != lastSent && value != text) {
            text = value
            lastSent = value
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                val next = if (singleLine) raw.replace("\n", " ") else raw
                text = next
                editing = true
                lastSent = next
                val record = !historyOpen
                historyOpen = true
                onValue(next, record)
            },
            singleLine = singleLine,
            textStyle = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = if (singleLine) ImeAction.Done else ImeAction.Default
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (singleLine) 36.dp else 58.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .semantics { contentDescription = semanticLabel }
                .testTag(tag)
                .onFocusChanged { focus ->
                    if (focus.isFocused) {
                        editing = true
                    } else {
                        editing = false
                        historyOpen = false
                        text = value
                    }
                }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun ColorGrid(
    descriptionPrefix: String,
    selectedHex: String?,
    onPick: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PHASE2_SWATCHES.chunked(4).forEach { rowHexes ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowHexes.forEach { hex ->
                    val selected = selectedHex != null && selectedHex.equals(hex, ignoreCase = true)
                    val swatchColor = parseHexColor(hex, Color.Gray)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                                shape = CircleShape
                            )
                            .clickable { onPick(hex) }
                            .semantics { contentDescription = "$descriptionPrefix $hex" }
                            .testTag("${descriptionPrefix.lowercase().replace(' ', '_')}_${hex.removePrefix("#").lowercase(Locale.US)}")
                    )
                }
            }
        }
    }
}

@Composable
private fun Phase2InspectorTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val selectedNodes = state.nodes.filter { it.id in state.selectedIds }
    if (selectedNodes.isEmpty()) {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("No layer selected", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Tap a layer on the board, or pick one in Layers, to edit its position, size, appearance and shadow.",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    if (selectedNodes.size > 1) {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("${selectedNodes.size} layers selected", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Select one layer to edit its numbers. Use Layers to change the stack, rename or toggle visibility.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = vm::duplicateSelected, modifier = Modifier.height(40.dp)) { Text("Duplicate") }
                OutlinedButton(onClick = vm::deleteSelected, modifier = Modifier.height(40.dp)) { Text("Delete") }
            }
        }
        return
    }
    val node = selectedNodes.first()
    val inspectorContext = LocalContext.current
    key(node.id) {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = node.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${typeName(node.type)} · ${node.id}",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!node.htmlBlockId.isNullOrBlank()) {
                val blockRecord = HtmlBlockCatalogue.find(inspectorContext, node.htmlBlockId)
                val snap = state.blockDomSnapshots[node.id]
                val hexRegex = Regex("^#[0-9a-fA-F]{6}$")
                val titleValue = node.htmlTitle ?: snap?.title.orEmpty()
                val textValue = node.htmlText ?: snap?.text.orEmpty()
                val primaryValue = node.htmlPrimaryHex ?: snap?.primaryHex?.takeIf { hexRegex.matches(it) } ?: "#2563EB"
                val accentValue = node.htmlAccentHex ?: snap?.accentHex?.takeIf { hexRegex.matches(it) } ?: "#EB631B"
                SectionLabel("LIVE BLOCK")
                Text(
                    text = blockRecord?.let { "${it.brandLabel} · ${it.slug}.html" } ?: (node.htmlBlockId ?: ""),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                BlockTextField("TITLE", "Block title", titleValue, "html_title") { v, rec ->
                    vm.updateSelectedNode(rec) { it.copy(htmlTitle = v.ifBlank { null }) }
                }
                BlockTextField("TEXT", "Block text", textValue, "html_text", singleLine = false) { v, rec ->
                    vm.updateSelectedNode(rec) { it.copy(htmlText = v.ifBlank { null }) }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PRIMARY", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HexColorField(
                        value = primaryValue,
                        semanticLabel = "Primary colour hex",
                        tag = "html_primary_hex",
                        modifier = Modifier.width(118.dp)
                    ) { hex, rec ->
                        vm.updateSelectedNode(rec) { it.copy(htmlPrimaryHex = hex) }
                    }
                }
                ColorGrid(
                    descriptionPrefix = "Primary colour",
                    selectedHex = primaryValue
                ) { hex ->
                    vm.updateSelectedNode(true) { it.copy(htmlPrimaryHex = hex) }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ACCENT", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HexColorField(
                        value = accentValue,
                        semanticLabel = "Accent colour hex",
                        tag = "html_accent_hex",
                        modifier = Modifier.width(118.dp)
                    ) { hex, rec ->
                        vm.updateSelectedNode(rec) { it.copy(htmlAccentHex = hex) }
                    }
                }
                ColorGrid(
                    descriptionPrefix = "Accent colour",
                    selectedHex = accentValue
                ) { hex ->
                    vm.updateSelectedNode(true) { it.copy(htmlAccentHex = hex) }
                }
                OutlinedButton(
                    onClick = { vm.openHtmlBlockSource(node.id) },
                    modifier = Modifier.height(44.dp).testTag("block_source_button")
                ) {
                    Text("Source · HTML", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "DOM title: ${snap?.titleTag?.ifBlank { "—" } ?: "…"}  text: ${snap?.textTag?.ifBlank { "—" } ?: "…"}  primary: ${snap?.primaryTag?.ifBlank { "—" } ?: "…"}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    lineHeight = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }

            SectionLabel("POSITION & SIZE")
            NumberControl("X", "X", node.x, "insp_x", -400f..800f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(x = v) }
            }
            NumberControl("Y", "Y", node.y, "insp_y", -400f..800f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(y = v) }
            }
            NumberControl("WIDTH", "Width", node.width, "insp_width", 8f..800f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(width = v.coerceAtLeast(1f)) }
            }
            NumberControl("HEIGHT", "Height", node.height, "insp_height", 8f..800f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(height = v.coerceAtLeast(1f)) }
            }
            NumberControl("ROTATION", "Rotation", node.rotation, "insp_rotation", -180f..180f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(rotation = v) }
            }
            NumberControl("RADIUS", "Radius", node.cornerRadius, "insp_radius", 0f..120f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(cornerRadius = v.coerceAtLeast(0f)) }
            }

            SectionLabel("APPEARANCE")
            NumberControl("OPACITY", "Opacity", node.opacity * 100f, "insp_opacity", 0f..100f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(opacity = (v / 100f).coerceIn(0f, 1f)) }
            }

            SectionLabel("FILL COLOUR")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("HEX", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HexColorField(
                    value = node.fill.solidHex,
                    semanticLabel = "Fill colour hex",
                    tag = "insp_fill_hex",
                    modifier = Modifier.width(118.dp)
                ) { hex, rec ->
                    vm.updateSelectedNode(rec) { it.copy(fill = FillValue(hex)) }
                }
            }
            ColorGrid(
                descriptionPrefix = "Fill colour",
                selectedHex = node.fill.solidHex
            ) { hex ->
                vm.updateSelectedNode(true) { it.copy(fill = FillValue(hex)) }
            }

            SectionLabel("STROKE")
            NumberControl("STROKE WIDTH", "Stroke width", node.strokeWidth, "insp_stroke_width", 0f..24f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(strokeWidth = v.coerceAtLeast(0f)) }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("HEX", fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HexColorField(
                    value = node.strokeHex,
                    semanticLabel = "Stroke colour hex",
                    tag = "insp_stroke_hex",
                    modifier = Modifier.width(118.dp),
                    allowTransparent = true
                ) { hex, rec ->
                    vm.updateSelectedNode(rec) { current ->
                        val needsWidth = hex != "transparent" && current.strokeWidth <= 0f
                        current.copy(
                            strokeHex = hex,
                            strokeWidth = if (needsWidth) 1f else current.strokeWidth
                        )
                    }
                }
            }
            ColorGrid(
                descriptionPrefix = "Stroke colour",
                selectedHex = node.strokeHex
            ) { hex ->
                vm.updateSelectedNode(true) { current ->
                    current.copy(
                        strokeHex = hex,
                        strokeWidth = if (current.strokeWidth <= 0f) 1f else current.strokeWidth
                    )
                }
            }

            SectionLabel("SHADOW")
            NumberControl("SHADOW", "Shadow", node.shadowBlur, "insp_shadow", 0f..48f) { v, rec ->
                vm.updateSelectedNode(rec) { it.copy(shadowBlur = v.coerceIn(0f, 64f)) }
            }
        }
    }
}

/* --------------------------------------------------------------------- layers */

@Composable
private fun Phase2LayersTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val ordered = state.nodes
        .filter { it.artboardId == state.activeArtboardId || it.artboardId.isBlank() }
        .asReversed()
    val selected = state.nodes.firstOrNull { it.id in state.selectedIds }

    LazyColumn(
        modifier = modifier.testTag("layers_list"),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "layers-head") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${ordered.size} layers · top row draws last",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selected != null) {
                    SelectedLayerControls(selected, vm)
                } else {
                    Text(
                        text = "Tap a layer to select it. Use the eye, arrows, rename, duplicate and delete controls.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        itemsIndexed(ordered, key = { _, node -> node.id }) { index, node ->
            val isSelected = node.id in state.selectedIds
            val rowShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(rowShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                    .border(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        rowShape
                    )
                    .clickable { vm.selectOnlyLayer(LayerTarget(nodeId = node.id)) }
                    .padding(start = 8.dp)
                    .testTag("layer_row_${node.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = node.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (node.visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${node.type.name} · ${(node.opacity * 100f).roundToInt()}% · ${node.id.take(14)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { vm.toggleLayerVisibility(LayerTarget(nodeId = node.id)) },
                    modifier = Modifier.size(38.dp).testTag("layer_eye_${node.id}")
                ) {
                    Icon(
                        imageVector = if (node.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (node.visible) "Hide ${node.name}" else "Show ${node.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = { vm.moveLayerBy(node.id, -1) },
                    enabled = index > 0,
                    modifier = Modifier.size(34.dp).testTag("layer_up_${node.id}")
                ) {
                    Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Move ${node.name} up",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { vm.moveLayerBy(node.id, 1) },
                    enabled = index < ordered.lastIndex,
                    modifier = Modifier.size(34.dp).testTag("layer_down_${node.id}")
                ) {
                    Icon(
                        Icons.Rounded.ArrowDownward,
                        contentDescription = "Move ${node.name} down",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedLayerControls(
    selected: com.example.inkstudio.model.SceneNode,
    vm: StudioViewModel
) {
    var renameText by remember(selected.id) { mutableStateOf(selected.name) }
    LaunchedEffect(selected.id, selected.name) {
        renameText = selected.name
    }
    val shape = RoundedCornerShape(8.dp)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BasicTextField(
                value = renameText,
                onValueChange = { renameText = it.take(64) },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    val clean = renameText.trim()
                    if (clean.isNotEmpty()) vm.renameLayer(LayerTarget(nodeId = selected.id), clean)
                }),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), shape)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Layer name" }
                    .testTag("layer_rename_field")
            )
            TextButton(
                onClick = {
                    val clean = renameText.trim()
                    if (clean.isNotEmpty()) vm.renameLayer(LayerTarget(nodeId = selected.id), clean)
                },
                modifier = Modifier.testTag("layer_rename_apply")
            ) {
                Text("Rename", fontSize = 12.sp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = {
                    vm.selectOnlyLayer(LayerTarget(nodeId = selected.id))
                    vm.duplicateSelected()
                },
                modifier = Modifier.height(36.dp).testTag("layer_duplicate")
            ) {
                Text("Duplicate", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = {
                    vm.selectOnlyLayer(LayerTarget(nodeId = selected.id))
                    vm.deleteSelected()
                },
                modifier = Modifier.height(36.dp).testTag("layer_delete")
            ) {
                Text("Delete", fontSize = 12.sp)
            }
        }
    }
}

/* --------------------------------------------------------------------- colors */

@Composable
private fun Phase2ColorsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val selected = state.nodes.filter { it.id in state.selectedIds }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selected.isEmpty()) {
            Text("No layer selected", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Select a layer on the board to apply a colour from the web palette.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val first = selected.first()
            Text(
                text = if (selected.size == 1) "Apply a colour to ${first.name}" else "Apply a colour to ${selected.size} selected layers",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Current fill: ${first.fill.solidHex}",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ColorGrid(
                descriptionPrefix = "Apply colour",
                selectedHex = first.fill.solidHex
            ) { hex ->
                vm.updateSelectedNode(true) { it.copy(fill = FillValue(hex)) }
            }
            Text(
                text = "Tap a swatch. The layer updates on the board at once, and Undo reverts it.",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ------------------------------------------------------------------- settings */

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.testTag(tag).semantics { contentDescription = label }
        )
    }
}

@Composable
private fun Phase2SettingsTab(
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val board = state.artboard
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${board.name} · ${board.id}",
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        SectionLabel("ARTBOARD")
        NumberControl("WIDTH", "Artboard width", board.width, "settings_board_width", 100f..1400f) { v, rec ->
            vm.updateActiveArtboard(rec) { it.copy(width = v.coerceIn(1f, 4000f)) }
        }
        NumberControl("HEIGHT", "Artboard height", board.height, "settings_board_height", 100f..1800f) { v, rec ->
            vm.updateActiveArtboard(rec) { it.copy(height = v.coerceIn(1f, 4000f)) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "BACKGROUND",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(78.dp)
            )
            HexColorField(
                value = board.backgroundHex,
                semanticLabel = "Background colour",
                tag = "settings_board_bg_field",
                modifier = Modifier.width(128.dp),
                allowTransparent = true
            ) { hex, rec ->
                vm.updateActiveArtboard(rec) { it.copy(backgroundHex = hex) }
            }
        }
        ColorGrid(
            descriptionPrefix = "Board background",
            selectedHex = board.backgroundHex
        ) { hex ->
            vm.updateActiveArtboard(true) { it.copy(backgroundHex = hex) }
        }
        TextButton(
            onClick = { vm.updateActiveArtboard(true) { it.copy(backgroundHex = "transparent") } },
            modifier = Modifier.testTag("settings_board_bg_transparent")
        ) {
            Text("Use transparent background", fontSize = 12.sp)
        }

        SectionLabel("GRID")
        NumberControl("GRID SIZE", "Grid size", state.gridSize, "settings_grid_size", 2f..64f) { v, _ ->
            vm.setGridSize(v.coerceIn(1f, 256f))
        }

        SectionLabel("SNAP")
        SettingsToggleRow("Snap to grid", state.snapToGrid, "settings_snap_grid", vm::setSnapToGrid)
        SettingsToggleRow("Snap to pixel", state.snapToPixel, "settings_snap_pixel", vm::setSnapToPixel)
        SettingsToggleRow("Smart guides", state.smartGuidesEnabled, "settings_smart_guides", vm::setSmartGuidesEnabled)
        Spacer(Modifier.height(8.dp))
    }
}
