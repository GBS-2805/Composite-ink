package com.example.inkstudio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono

/* --------------------------------------------------- canvas pop-up model */

/** Which quick pop-up sits above the pills. */
enum class CanvasPopSide { ADD, TOOLS }

/** What the bottom quick-bar slot shows on the canvas. */
enum class CanvasBottomState { EMPTY_BOARD, NO_SELECTION, SELECTION }

data class CanvasPopItem(val id: String, val label: String)

/**
 * Pure model for the Add and Tools quick pop-ups (Stage 1b) and the
 * selection lead label (Stage 1c). No Compose types, so it runs on the JVM.
 */
object CanvasToolPopModel {
    const val ROW_SELECT = "select"
    const val ROW_DIRECT_SELECT = "direct_select"
    const val ROW_PEN = "pen"
    const val ROW_CURVATURE_PEN = "curvature_pen"
    const val ROW_TEXT = "text"
    const val ROW_PICKER = "picker"
    // Phase H1 tool rows.
    const val ROW_LASSO = "lasso"
    const val ROW_PENCIL = "pencil"
    const val ROW_BRUSH = "brush"
    const val ROW_WAND = "magic_wand"
    const val ROW_BUCKET = "bucket"
    /** Phase H2: crop frame tool for the selected image. */
    const val ROW_CROP = "crop"

    const val ASSET_SHAPES = "shapes"
    const val ASSET_KITS = "kits"
    const val ASSET_IMAGES = "images"
    const val ASSET_ICONS = "icons"
    const val ASSET_PLUGINS = "plug_ins"

    /** The five asset sources the left wheel used to hold, in mockup order. */
    fun assetRows(): List<CanvasPopItem> = listOf(
        CanvasPopItem(ASSET_SHAPES, "Shapes"),
        CanvasPopItem(ASSET_KITS, "Kits"),
        CanvasPopItem(ASSET_IMAGES, "Images"),
        CanvasPopItem(ASSET_ICONS, "Icons"),
        CanvasPopItem(ASSET_PLUGINS, "Plug-ins")
    )

    /** The six tool rows the right wheel used to hold, in mockup order. */
    fun toolRows(): List<CanvasPopItem> = listOf(
        CanvasPopItem(ROW_SELECT, "Select"),
        CanvasPopItem(ROW_DIRECT_SELECT, "Direct Select"),
        CanvasPopItem(ROW_PEN, "Pen"),
        CanvasPopItem(ROW_CURVATURE_PEN, "Curvature Pen"),
        CanvasPopItem(ROW_TEXT, "Text"),
        CanvasPopItem(ROW_PICKER, "Picker"),
        CanvasPopItem(ROW_LASSO, "Lasso"),
        CanvasPopItem(ROW_PENCIL, "Pencil"),
        CanvasPopItem(ROW_BRUSH, "Brush"),
        CanvasPopItem(ROW_WAND, "Magic Wand"),
        CanvasPopItem(ROW_BUCKET, "Paint Bucket"),
        CanvasPopItem(ROW_CROP, "Crop")
    )

    /** Row id that carries the accent and check for the active tool, or null. */
    fun activeToolRow(tool: ToolId): String? = when (tool) {
        ToolId.SELECT -> ROW_SELECT
        ToolId.DIRECT_SELECT -> ROW_DIRECT_SELECT
        ToolId.PEN -> ROW_PEN
        ToolId.CURVATURE_PEN -> ROW_CURVATURE_PEN
        ToolId.TEXT -> ROW_TEXT
        ToolId.EYEDROPPER -> ROW_PICKER
        ToolId.LASSO -> ROW_LASSO
        ToolId.PENCIL -> ROW_PENCIL
        ToolId.BRUSH -> ROW_BRUSH
        ToolId.MAGIC_WAND -> ROW_WAND
        ToolId.BUCKET -> ROW_BUCKET
        ToolId.CROP -> ROW_CROP
        else -> null
    }

    /** The real tool a tool row picks in one tap. */
    fun toolForRow(rowId: String): ToolId? = when (rowId) {
        ROW_SELECT -> ToolId.SELECT
        ROW_DIRECT_SELECT -> ToolId.DIRECT_SELECT
        ROW_PEN -> ToolId.PEN
        ROW_CURVATURE_PEN -> ToolId.CURVATURE_PEN
        ROW_TEXT -> ToolId.TEXT
        ROW_PICKER -> ToolId.EYEDROPPER
        ROW_LASSO -> ToolId.LASSO
        ROW_PENCIL -> ToolId.PENCIL
        ROW_BRUSH -> ToolId.BRUSH
        ROW_WAND -> ToolId.MAGIC_WAND
        ROW_BUCKET -> ToolId.BUCKET
        ROW_CROP -> ToolId.CROP
        else -> null
    }

    /** The full sheet tab an asset row opens, or null for an unknown row. */
    fun assetTab(rowId: String): SheetTab? = when (rowId) {
        ASSET_SHAPES -> SheetTab.SHAPES
        ASSET_KITS -> SheetTab.KITS
        ASSET_IMAGES -> SheetTab.IMAGES
        ASSET_ICONS -> SheetTab.ICONS
        ASSET_PLUGINS -> SheetTab.FIGMA
        else -> null
    }

    /** Tools pill text: the active tool name, or "Tools" for Select modes. */
    fun toolsPillLabel(tool: ToolId): String = when (tool) {
        ToolId.SELECT, ToolId.DIRECT_SELECT -> "Tools"
        else -> tool.label
    }

    /** True for drawing tools: the Tools pill takes the accent hot state. */
    fun toolsPillHot(tool: ToolId): Boolean = when (tool) {
        ToolId.PEN,
        ToolId.CURVATURE_PEN,
        ToolId.RECT,
        ToolId.ELLIPSE,
        ToolId.LINE,
        ToolId.POLYGON,
        ToolId.STAR,
        ToolId.BLOB,
        ToolId.CARD,
        ToolId.PENCIL,
        ToolId.BRUSH,
        ToolId.LASSO,
        ToolId.MAGIC_WAND,
        ToolId.BUCKET,
        ToolId.CROP -> true
        else -> false
    }
}

/** Selection bar lead label: CARD, TEXT, PATH, IMAGE or "N LAYERS". */
fun selectionLeadLabel(nodes: List<SceneNode>): String? = when {
    nodes.isEmpty() -> null
    nodes.size > 1 -> "${nodes.size} LAYERS"
    else -> when (nodes[0].type) {
        NodeType.TEXT -> "TEXT"
        NodeType.CARD, NodeType.COMPONENT -> "CARD"
        NodeType.IMAGE -> "IMAGE"
        else -> "PATH"
    }
}

/**
 * Which bar owns the quick-bar slot: the empty-board placeholder (no layers),
 * the no-selection hint pill (layers, nothing picked), or the selection bar.
 */
fun canvasBottomState(layerCount: Int, selectedCount: Int): CanvasBottomState = when {
    layerCount <= 0 -> CanvasBottomState.EMPTY_BOARD
    selectedCount > 0 -> CanvasBottomState.SELECTION
    else -> CanvasBottomState.NO_SELECTION
}

/* ------------------------------------------------------- composables */

private val ADD_ICONS: Map<String, ImageVector> = mapOf(
    CanvasToolPopModel.ASSET_SHAPES to Icons.Rounded.GridView,
    CanvasToolPopModel.ASSET_KITS to Icons.Rounded.Widgets,
    CanvasToolPopModel.ASSET_IMAGES to Icons.Rounded.Image,
    CanvasToolPopModel.ASSET_ICONS to Icons.Rounded.AutoAwesome,
    CanvasToolPopModel.ASSET_PLUGINS to Icons.Rounded.SmartButton
)

private val TOOL_ICONS: Map<String, ImageVector> = mapOf(
    CanvasToolPopModel.ROW_SELECT to Icons.Rounded.NearMe,
    CanvasToolPopModel.ROW_DIRECT_SELECT to Icons.Rounded.TouchApp,
    CanvasToolPopModel.ROW_PEN to Icons.Rounded.Edit,
    CanvasToolPopModel.ROW_CURVATURE_PEN to Icons.Rounded.Draw,
    CanvasToolPopModel.ROW_TEXT to Icons.Rounded.Title,
    CanvasToolPopModel.ROW_PICKER to Icons.Rounded.Tune
)

/**
 * Canvas bottom layer: the hint pill slot, the quick pop-up above a pill, and
 * the Add / Tools pills above the dock. It draws on top of the dock and the
 * selection bar, and never dims the canvas.
 */
@Composable
fun CanvasToolDock(
    open: CanvasPopSide?,
    activeTool: ToolId,
    themeDark: Boolean,
    showHint: Boolean,
    onAddClick: () -> Unit,
    onToolsClick: () -> Unit,
    onPickAsset: (String) -> Unit,
    onPickTool: (ToolId) -> Unit,
    onToolsPillRect: ((Rect) -> Unit)? = null,
    compactStripPinned: Boolean = false,
    onToggleCompactStrip: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val hot = CanvasToolPopModel.toolsPillHot(activeTool)
    val toolLabel = CanvasToolPopModel.toolsPillLabel(activeTool)
    // Short screens: cap the 12-tool list at the space above the dock so it scrolls
    // instead of being squeezed off screen or covering the top bar.
    val toolCardMax = (LocalConfiguration.current.screenHeightDp.dp - 360.dp).coerceAtLeast(180.dp)
    val toolIcon = when (activeTool) {
        ToolId.PEN, ToolId.CURVATURE_PEN, ToolId.PENCIL, ToolId.BRUSH, ToolId.LASSO -> Icons.Rounded.Draw
        ToolId.MAGIC_WAND, ToolId.BUCKET -> Icons.Rounded.Tune
        else -> Icons.Rounded.NearMe
    }
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 74.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (showHint && open == null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    NoSelectionHint(Modifier.align(Alignment.Center))
                }
            }
            AnimatedVisibility(
                visible = open == CanvasPopSide.ADD,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    CanvasPopCard(
                        rows = CanvasToolPopModel.assetRows(),
                        icons = ADD_ICONS,
                        activeId = null,
                        tagPrefix = "pop_asset_",
                        onPick = onPickAsset,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
            }
            AnimatedVisibility(
                visible = open == CanvasPopSide.TOOLS,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onToggleCompactStrip != null) {
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .shadow(8.dp, RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (compactStripPinned) cs.primary.copy(alpha = 0.16f) else cs.surface)
                                    .border(1.dp, if (compactStripPinned) cs.primary else cs.outline, RoundedCornerShape(999.dp))
                                    .clickable(onClick = onToggleCompactStrip)
                                    .padding(horizontal = 14.dp)
                                    .semantics {
                                        contentDescription = if (compactStripPinned) "Hide one-handed tool strip" else "Pin one-handed tool strip"
                                    }
                                    .testTag("pop_toggle_tool_strip"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = if (compactStripPinned) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (compactStripPinned) "Tool strip on" else "Pin tool strip",
                                    fontFamily = Jakarta,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (compactStripPinned) cs.primary else cs.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                        CanvasPopCard(
                            rows = CanvasToolPopModel.toolRows(),
                            icons = TOOL_ICONS,
                            activeId = CanvasToolPopModel.activeToolRow(activeTool),
                            tagPrefix = "pop_tool_",
                            maxHeight = toolCardMax,
                            onPick = { rowId -> CanvasToolPopModel.toolForRow(rowId)?.let(onPickTool) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockPill(
                    label = "Add",
                    description = "Add, open assets",
                    icon = Icons.Rounded.Add,
                    open = open == CanvasPopSide.ADD,
                    hot = false,
                    tag = "canvas_add_pill",
                    onClick = onAddClick
                )
                DockPill(
                    label = toolLabel,
                    description = "$toolLabel, open tools",
                    icon = toolIcon,
                    open = open == CanvasPopSide.TOOLS,
                    hot = hot,
                    tag = "canvas_tools_pill",
                    onClick = onToolsClick,
                    onBounds = onToolsPillRect
                )
            }
        }
    }
}

@Composable
private fun DockPill(
    label: String,
    description: String,
    icon: ImageVector,
    open: Boolean,
    hot: Boolean,
    tag: String,
    onClick: () -> Unit,
    onBounds: ((Rect) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val accent = cs.primary
    val lit = hot || open
    val ink = if (lit) accent else cs.onSurface
    val bg = if (lit) accent.copy(alpha = 0.14f) else cs.surface.copy(alpha = 0.92f)
    val line = if (lit) accent.copy(alpha = 0.6f) else cs.outline
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .onGloballyPositioned { coords -> onBounds?.invoke(coords.boundsInWindow()) }
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, line, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .testTag(tag)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = ink,
            maxLines = 1
        )
        if (open) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CanvasPopCard(
    rows: List<CanvasPopItem>,
    icons: Map<String, ImageVector>,
    activeId: String?,
    tagPrefix: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Infinity
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .width(178.dp)
            .heightIn(max = maxHeight)
            .shadow(16.dp, shape, clip = false)
            .clip(shape)
            .background(cs.surface)
            .border(1.dp, cs.outline, shape)
            .padding(6.dp)
            .verticalScroll(rememberScrollState())
            .testTag("canvas_tool_pop")
    ) {
        rows.forEach { row ->
            val on = row.id == activeId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) cs.primary.copy(alpha = 0.14f) else Color.Transparent)
                    .border(
                        1.dp,
                        if (on) cs.primary.copy(alpha = 0.55f) else Color.Transparent,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable { onPick(row.id) }
                    .semantics { contentDescription = row.label }
                    .testTag(tagPrefix + row.id)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icons[row.id] ?: Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = if (on) cs.primary else cs.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = row.label,
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (on) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Current tool",
                        tint = cs.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/** Small hint pill in the quick-bar slot when nothing is selected (mockup 19). */
@Composable
fun NoSelectionHint(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(cs.surface.copy(alpha = 0.9f))
            .border(1.dp, cs.outline, RoundedCornerShape(999.dp))
            .testTag("canvas_no_selection_hint")
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = cs.primary, modifier = Modifier.size(13.dp))
        Text(
            text = "Tap a layer to select",
            fontFamily = Mono,
            fontSize = 10.sp,
            color = cs.onSurface.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}

/**
 * Dashed empty-board placeholder (mockup 18): names Add and Tools, and sits
 * above the canvas without taking touches away from it.
 */
@Composable
fun BlankBoardPlaceholder(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val line = cs.onSurface.copy(alpha = 0.28f)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .padding(horizontal = 34.dp)
                .widthIn(max = 300.dp)
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        color = line,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 9f))
                        ),
                        cornerRadius = CornerRadius(20.dp.toPx())
                    )
                }
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .testTag("blank_board_placeholder"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Text(
                text = "Nothing here yet",
                fontFamily = Jakarta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tap Add to place a block, or Tools to draw a shape.",
                fontFamily = Jakarta,
                fontSize = 12.sp,
                color = cs.onSurface.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Compact one-handed canvas tool strip docked along the right edge in the thumb zone.
 * Gives instant single-tap switching between core tools without reopening the Tools pop-up.
 */
@Composable
fun CompactOneHandToolStrip(
    activeTool: ToolId,
    canUndo: Boolean,
    onPickTool: (ToolId) -> Unit,
    onOpenShapes: () -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptic = rememberGatedHaptic()
    val tools = listOf(
        Triple(ToolId.SELECT, "Select tool", Icons.Rounded.NearMe),
        Triple(ToolId.DIRECT_SELECT, "Direct select tool", Icons.Rounded.TouchApp),
        Triple(ToolId.PEN, "Pen tool", Icons.Rounded.Edit),
        Triple(ToolId.TEXT, "Text tool", Icons.Rounded.Title),
        Triple(ToolId.EYEDROPPER, "Color picker tool", Icons.Rounded.Tune)
    )
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .shadow(12.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surface)
                .border(1.dp, cs.outline, RoundedCornerShape(24.dp))
                .padding(vertical = 4.dp, horizontal = 2.dp)
                .testTag("compact_tool_strip"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            tools.forEach { (tool, desc, icon) ->
                val active = activeTool == tool
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onPickTool(tool)
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) cs.primary.copy(alpha = 0.16f) else Color.Transparent)
                        .testTag("strip_tool_${tool.name.lowercase()}")
                ) {
                    Icon(
                        icon,
                        contentDescription = desc,
                        tint = if (active) cs.primary else cs.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(1.dp)
                    .background(cs.outline)
            )
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onOpenShapes()
                },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("strip_shapes")
            ) {
                Icon(
                    Icons.Rounded.GridView,
                    contentDescription = "Open shapes",
                    tint = cs.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onUndo()
                },
                enabled = canUndo,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("strip_undo")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) cs.onSurface else cs.onSurface.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onClose()
                },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("strip_close")
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Hide tool strip",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

