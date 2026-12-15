package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.MockupSwitch
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

private val FULL_SWATCHES = listOf("#EB631B", "#2563EB", "#F59E0B", "#10B981", "#8B5CF6", "#F4EFE6", "#18181B", "#EF4444")

private fun nodeGlyph(type: NodeType?): ImageVector = when (type) {
    NodeType.RECT -> Icons.Rounded.CropSquare
    NodeType.ELLIPSE -> Icons.Rounded.Circle
    NodeType.LINE -> Icons.Rounded.HorizontalRule
    NodeType.POLYGON -> Icons.Rounded.ChangeHistory
    NodeType.STAR -> Icons.Rounded.Star
    NodeType.PATH, NodeType.BLOB -> Icons.Rounded.Gesture
    NodeType.TEXT -> Icons.Rounded.TextFields
    NodeType.CARD -> Icons.Rounded.CropSquare
    NodeType.IMAGE -> Icons.Rounded.Image
    NodeType.COMPONENT -> Icons.Rounded.Widgets
    null -> Icons.Rounded.Folder
}

private fun dashedBoxModifier(color: Color): Modifier = Modifier.drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()), 0f)
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiniPill(
    text: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    height: Int = 25
) {
    val shape = RoundedCornerShape(99.dp)
    Box(
        modifier = modifier
            .height(height.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.onSurface else fullCard())
            .then(if (selected) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = Jakarta,
            fontSize = 7.2.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniChoice(text: String, selected: Boolean, onClick: () -> Unit, tag: String = "", height: Int = 26) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .height(height.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.onSurface else fullCard())
            .then(if (selected) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = Jakarta,
            fontSize = 7.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String = "") {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 7.8.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        MockupSwitch(checked = checked, onCheckedChange = onChange)
    }
}

/* ------------------------------------------------------------------ layers */

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun FullLayersTab(
    state: StudioUiState,
    onSelectLayer: (LayerTarget) -> Unit,
    onSelectOnly: (LayerTarget) -> Unit,
    onToggleVisible: (LayerTarget) -> Unit,
    onToggleLocked: (LayerTarget) -> Unit,
    onMoveLayer: (String, Int) -> Unit,
    onRename: (LayerTarget, String) -> Unit,
    onSetOpacity: (LayerTarget, Float) -> Unit,
    onSetBlend: (LayerTarget, BlendModeType) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onGroupSelected: () -> Unit,
    onUngroupSelected: () -> Unit,
    onSelectArtboard: (Artboard) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val activeNodes = state.nodes.filter { it.artboardId == state.activeArtboardId || it.artboardId.isBlank() }
    val ordered = activeNodes.reversed()
    val selected = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
    val target = selected?.let { LayerTarget(nodeId = it.id, groupId = null) }

    fun layerMeta(node: SceneNode): String = when {
        node.groupId != null -> "GROUP · ${activeNodes.count { it.groupId == node.groupId }} ITEMS"
        node.type == NodeType.TEXT -> "TEXT · ${node.fontSize.roundToInt()}PX"
        node.type == NodeType.COMPONENT -> "BLOCK · ${node.width.roundToInt()}×${node.height.roundToInt()}"
        node.type == NodeType.IMAGE -> "IMAGE · ${node.imageFit.uppercase()}"
        else -> "${typeLabel(node.type)} · ${node.width.roundToInt()}×${node.height.roundToInt()}"
    }

    FullSheetScaffold(
        title = "Layers",
        meta = "BOARD / SCENE STACK",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Layers" to SheetTab.LAYERS,
            "Inspector" to SheetTab.INSPECTOR,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Layers",
        onBack = onBack,
        onTab = onTab,
        footerLeft = "${state.nodes.size} LAYER${if (state.nodes.size == 1) "" else "S"} · ${state.selectedIds.size} SELECTED",
        footerRight = "BOARD · ${state.artboard.name.uppercase().take(14)}"
    ) {
        MockupSection(title = "ARTBOARD FRAME", detail = "BOARD", topPadding = 0.dp)
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            state.artboards.forEach { ab ->
                val on = ab.id == state.activeArtboardId
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (on) MaterialTheme.colorScheme.onSurface else fullCard())
                        .then(if (on) Modifier else Modifier.border(1.dp, outline, RoundedCornerShape(9.dp)))
                        .clickable { onSelectArtboard(ab) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = ab.name,
                        fontFamily = Jakarta,
                        fontSize = 7.4.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (on) MaterialTheme.colorScheme.background else ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MockupMono(
                        text = "${ab.width.roundToInt()} × ${ab.height.roundToInt()}",
                        size = 5.5.sp,
                        tracking = 0.4.sp,
                        color = if (on) MaterialTheme.colorScheme.background.copy(alpha = 0.7f) else muted,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }
            }
        }

        MockupSection(title = "SCENE STACK", detail = "${ordered.size} LAYERS", topPadding = 13.dp)
        Column(modifier = Modifier.fillMaxWidth().padding(top = 7.dp)) {
            if (ordered.isEmpty()) {
                FullCardBox(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = "No layers on ${state.artboard.name} yet.",
                        fontFamily = Jakarta,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ink
                    )
                    MockupMono(
                        text = "DRAW A SHAPE OR DROP A BLOCK ON THE BOARD",
                        size = 5.8.sp,
                        tracking = 0.45.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
            ordered.forEach { node ->
                val isSelected = node.id in state.selectedIds
                val rowShape = RoundedCornerShape(8.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(bottom = 2.dp)
                        .clip(rowShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
                        .then(
                            if (isSelected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f), rowShape)
                            else Modifier
                        )
                        .combinedClickable(
                            onClick = { onSelectOnly(LayerTarget(nodeId = node.id, groupId = null)) },
                            onLongClick = { onSelectLayer(LayerTarget(nodeId = node.id, groupId = null)) }
                        )
                        .padding(horizontal = 7.dp)
                        .testTag("layer_row_${node.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .border(1.dp, outline, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            nodeGlyph(node.type),
                            contentDescription = null,
                            tint = muted,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = node.name,
                            fontFamily = Jakarta,
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (node.visible) ink else muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("layer_name_${node.id}")
                        )
                        MockupMono(
                            text = layerMeta(node),
                            size = 5.8.sp,
                            tracking = 0.25.sp,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleVisible(LayerTarget(nodeId = node.id, groupId = null)) }
                            .testTag("layer_eye_${node.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (node.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (node.visible) "Hide layer" else "Show layer",
                            tint = if (isSelected) ink else muted,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleLocked(LayerTarget(nodeId = node.id, groupId = null)) }
                            .testTag("layer_lock_${node.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (node.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (node.locked) "Unlock layer" else "Lock layer",
                            tint = if (node.locked) ink else muted,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }

        // All existing layer actions continue below the mockup block.
        MockupSection(title = "LAYER ACTIONS", detail = "BELOW MOCKUP", topPadding = 16.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullButton(
                    text = "Move up",
                    onClick = { selected?.let { onMoveLayer(it.id, 1) } },
                    modifier = Modifier.weight(1f),
                    enabled = selected != null,
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.ArrowUpward,
                    tag = "layer_move_up"
                )
                FullButton(
                    text = "Move down",
                    onClick = { selected?.let { onMoveLayer(it.id, -1) } },
                    modifier = Modifier.weight(1f),
                    enabled = selected != null,
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.ArrowDownward,
                    tag = "layer_move_down"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullButton(
                    text = "Duplicate",
                    onClick = onDuplicateSelected,
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.isNotEmpty(),
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.ContentCopy,
                    tag = "layer_duplicate"
                )
                FullButton(
                    text = "Delete",
                    onClick = onDeleteSelected,
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.isNotEmpty(),
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.DeleteOutline,
                    tag = "layer_delete"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FullButton(
                    text = "Group",
                    onClick = onGroupSelected,
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.size >= 2,
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.Folder,
                    tag = "layer_group"
                )
                FullButton(
                    text = "Ungroup",
                    onClick = onUngroupSelected,
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.any { id -> state.nodes.any { it.id == id && it.groupId != null } },
                    height = 32.dp,
                    fontSize = 6.5.sp,
                    icon = Icons.Rounded.FolderOpen,
                    tag = "layer_ungroup"
                )
            }
            if (selected != null && target != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    EditField(
                        label = "LAYER NAME",
                        value = selected.name,
                        key = "${selected.id}-name",
                        modifier = Modifier.weight(1.5f),
                        tag = "layer_rename_field"
                    ) { value ->
                        if (value.trim().isNotEmpty()) onRename(target, value.trim())
                    }
                    EditField(
                        label = "OPACITY %",
                        value = (selected.opacity * 100).roundToInt().toString(),
                        key = "${selected.id}-opacity",
                        modifier = Modifier.weight(1f),
                        tag = "layer_opacity_field"
                    ) { value ->
                        value.trim().toFloatOrNull()?.let { pct ->
                            onSetOpacity(target, (pct / 100f).coerceIn(0.05f, 1f))
                        }
                    }
                }
                MockupMono(
                    text = "BLEND MODE",
                    size = 5.8.sp,
                    tracking = 0.7.sp,
                    modifier = Modifier.padding(top = 9.dp, bottom = 5.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    BlendModeType.entries.forEach { mode ->
                        MiniChoice(mode.label, selected.blendMode == mode, { onSetBlend(target, mode) })
                    }
                }
            } else {
                MockupMono(
                    text = "SELECT A LAYER TO RENAME, SET OPACITY OR BLEND.",
                    size = 5.9.sp,
                    tracking = 0.45.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* --------------------------------------------------------------- inspector */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullInspectorTab(
    state: StudioUiState,
    onUpdateSelected: (Boolean, (SceneNode) -> SceneNode) -> Unit,
    onBringFront: () -> Unit,
    onSendBack: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onSetGridMode: (GridMode) -> Unit,
    onSetSnapGrid: (Boolean) -> Unit,
    onSetSnapPixel: (Boolean) -> Unit,
    onSetSmartGuides: (Boolean) -> Unit,
    onSelectArtboard: (Artboard) -> Unit,
    onAlign: (com.example.inkstudio.model.AlignMode) -> Unit,
    onDistribute: (Boolean) -> Unit,
    onToggleEffectAtom: (MotionAtomType) -> Unit,
    onAnnounce: (String) -> Unit,
    onBack: () -> Unit,
    onTab: (SheetTab?) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val selected = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
        ?: state.nodes.firstOrNull { it.id in state.selectedIds }
    val nodeKey = selected?.id ?: "board"
    val board = state.artboard
    val activeNodes = state.nodes.filter { it.artboardId == state.activeArtboardId || it.artboardId.isBlank() }
    val groupCount = selected?.groupId?.let { gid -> activeNodes.count { it.groupId == gid } } ?: 0
    val blockItem = selected?.blockItemId?.let { id -> state.catalogueItems.firstOrNull { it.id == id } }
    val selMeta = when {
        selected == null -> "FRAME · ${board.width.roundToInt()}×${board.height.roundToInt()}"
        selected.groupId != null -> "GROUP · $groupCount ITEMS"
        selected.type == NodeType.COMPONENT && blockItem != null -> "BLOCK · ${blockItem.kind.uppercase()}"
        else -> "${typeLabel(selected.type)} · ${selected.width.roundToInt()}×${selected.height.roundToInt()}"
    }
    val fillHex = selected?.fill?.solidHex ?: selected?.fill?.gradient?.stops?.firstOrNull()?.colorHex ?: "#F4EFE6"
    val fillColor = runCatching { parseHexColor(fillHex) }.getOrDefault(Color(0xFFF4EFE6))
    val strokeWidth = selected?.strokeWidth ?: 0f
    val strokeHex = selected?.strokeHex ?: "transparent"
    val strokeColor = runCatching { parseHexColor(strokeHex) }.getOrDefault(Color.Transparent)
    val opacityPct = ((selected?.opacity ?: 1f) * 100).roundToInt()
    val effects = selected?.effects ?: emptyList()
    val cobalt = fullCobalt()

    FullSheetScaffold(
        title = "Layer inspector",
        meta = "INSPECTOR / BOARD",
        tabs = listOf(
            "Import" to SheetTab.IMPORT,
            "Board" to null,
            "Shapes" to SheetTab.SHAPES,
            "Kits" to SheetTab.KITS,
            "Layers" to SheetTab.LAYERS,
            "Inspector" to SheetTab.INSPECTOR,
            "Motion" to SheetTab.MOTION
        ),
        activeLabel = "Inspector",
        onBack = onBack,
        onTab = onTab,
        footerLeft = if (selected == null) "NO LAYER SELECTED" else "${state.selectedIds.size} LAYER${if (state.selectedIds.size == 1) "" else "S"} SELECTED",
        footerRight = "BOARD · ${board.name.uppercase().take(14)}"
    ) {
        // Selected layer header.
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(fullCard())
                    .border(1.dp, outline, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    nodeGlyph(selected?.type),
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selected?.name ?: board.name,
                    fontFamily = Jakarta,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.15).sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MockupMono(
                    text = selMeta,
                    size = 5.7.sp,
                    tracking = 0.55.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            MockupMono(
                text = selected?.let { "$opacityPct%" } ?: "BOARD",
                size = 6.4.sp,
                tracking = 0.3.sp
            )
        }

        MockupSection(title = "POSITION & SIZE", detail = board.name.uppercase().take(14), topPadding = 0.dp)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                EditField(
                    label = "X",
                    value = (selected?.x ?: board.x).roundToInt().toString(),
                    key = "$nodeKey-x",
                    modifier = Modifier.weight(1f),
                    tag = "insp_x"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(x = v) } } }
                EditField(
                    label = "Y",
                    value = (selected?.y ?: board.y).roundToInt().toString(),
                    key = "$nodeKey-y",
                    modifier = Modifier.weight(1f),
                    tag = "insp_y"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(y = v) } } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                EditField(
                    label = "WIDTH",
                    value = (selected?.width ?: board.width).roundToInt().toString(),
                    key = "$nodeKey-w",
                    modifier = Modifier.weight(1f),
                    tag = "insp_width"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(width = v.coerceAtLeast(1f)) } } }
                EditField(
                    label = "HEIGHT",
                    value = (selected?.height ?: board.height).roundToInt().toString(),
                    key = "$nodeKey-h",
                    modifier = Modifier.weight(1f),
                    tag = "insp_height"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(height = v.coerceAtLeast(1f)) } } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                EditField(
                    label = "ROTATION",
                    value = "${(selected?.rotation ?: 0f).roundToInt()}°",
                    key = "$nodeKey-r",
                    modifier = Modifier.weight(1f),
                    tag = "insp_rotation"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(rotation = v) } } }
                EditField(
                    label = "RADIUS",
                    value = (selected?.cornerRadius ?: 0f).roundToInt().toString(),
                    key = "$nodeKey-corner",
                    modifier = Modifier.weight(1f),
                    tag = "insp_radius"
                ) { raw -> numOrNull(raw)?.let { v -> if (selected != null) onUpdateSelected(true) { it.copy(cornerRadius = v.coerceAtLeast(0f)) } } }
            }
        }

        MockupSection(title = "CONSTRAINTS", detail = "PINS", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                val bgColor = MaterialTheme.colorScheme.background
                CanvasPinBox(leftOn = selected != null, topOn = selected != null, bg = bgColor, outline = outline, cobalt = cobalt)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selected != null) "Left · Top" else "Board frame",
                        fontFamily = Jakarta,
                        fontSize = 8.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ink
                    )
                    Text(
                        text = if (selected != null) {
                            val x = selected.x.roundToInt()
                            val y = selected.y.roundToInt()
                            "Keep the card $x from the left and $y from the top. Width and height stay fixed."
                        } else {
                            "${activeNodes.size} layers on this board. Pick a layer to edit its pins."
                        },
                        fontFamily = Jakarta,
                        fontSize = 7.sp,
                        lineHeight = 9.45.sp,
                        color = muted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MiniPill("Pin left", selected = selected != null)
                MiniPill("Pin top", selected = selected != null)
                MiniPill("Right")
                MiniPill("Bottom")
            }
        }

        MockupSection(title = "EFFECTS", detail = "${effects.size} ON", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp), padding = 4.dp) {
            MotionAtomType.entries.forEach { atom ->
                val on = atom in effects
                val dotBrush = when (atom) {
                    MotionAtomType.THERMAL_HEAT -> Brush.linearGradient(listOf(Color(0xFFFF8A3D), Color(0xFFFB4F8F)))
                    MotionAtomType.METABALL_GOO -> Brush.linearGradient(listOf(Color(0x80E2B6F6), Color(0x59638BFF)))
                    MotionAtomType.ASCII_MATRIX -> Brush.linearGradient(listOf(Color(0x4DF2EEE6), Color(0x1AF2EEE6)))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleEffectAtom(atom) }
                        .padding(horizontal = 6.dp, vertical = 7.dp)
                        .testTag("insp_effect_${atom.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (on) dotBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                            .border(1.dp, outline, RoundedCornerShape(7.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = atom.title,
                            fontFamily = Jakarta,
                            fontSize = 7.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        MockupMono(
                            text = atom.description.uppercase(),
                            size = 5.5.sp,
                            tracking = 0.3.sp,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                    if (selected == null) {
                        MockupMono(text = if (on) "ON" else "OFF", size = 5.8.sp, tracking = 0.4.sp)
                    } else {
                        MockupSwitch(checked = on, onCheckedChange = { onToggleEffectAtom(atom) })
                    }
                }
            }
        }

        MockupSection(title = "FILL & STROKE", detail = "1 / ${if (strokeWidth > 0f) "1" else "0"}", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp), padding = 8.dp) {
            Column(modifier = Modifier.padding(horizontal = 3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(fillColor)
                                .border(1.dp, outline, RoundedCornerShape(5.dp))
                        )
                        MockupMono(text = fillHex.uppercase(), size = 6.sp, tracking = 0.35.sp)
                    }
                    Text(
                        text = "$opacityPct%",
                        fontFamily = Mono,
                        fontSize = 6.2.sp,
                        letterSpacing = 0.3.sp,
                        color = ink
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .then(if (strokeWidth > 0f) Modifier.background(strokeColor) else Modifier)
                                .then(if (strokeWidth > 0f) Modifier.border(1.dp, outline, RoundedCornerShape(5.dp)) else dashedBoxModifier(muted))
                        )
                        MockupMono(
                            text = if (strokeWidth > 0f) strokeHex.uppercase() else "NO STROKE",
                            size = 6.sp,
                            tracking = 0.35.sp
                        )
                    }
                    MockupMono(text = "${strokeWidth.roundToInt()} PX", size = 6.2.sp, tracking = 0.3.sp)
                }
            }
        }

        /* ---------------- everything else stays below the mockup block ---------------- */
        MockupSection(title = "MORE LAYER CONTROLS", detail = "BELOW MOCKUP", topPadding = 17.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            if (selected == null) {
                MockupMono(
                    text = "SELECT A LAYER ON THE BOARD TO EDIT FILL, TEXT, IMAGE OR TOKENS.",
                    size = 5.9.sp,
                    tracking = 0.45.sp,
                    maxLines = 2
                )
                Spacer(Modifier.height(7.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FullButton("Front", onBringFront, Modifier.weight(1f), height = 32.dp, fontSize = 6.5.sp, tag = "insp_front")
                    FullButton("Back", onSendBack, Modifier.weight(1f), height = 32.dp, fontSize = 6.5.sp, tag = "insp_back")
                    FullButton("Duplicate", onDuplicate, Modifier.weight(1f), height = 32.dp, fontSize = 6.5.sp, tag = "insp_duplicate")
                    FullButton("Delete", onDelete, Modifier.weight(1f), height = 32.dp, fontSize = 6.5.sp, tag = "insp_delete")
                }

                MockupMono(text = "FILL COLOUR", size = 5.8.sp, tracking = 0.7.sp, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    FULL_SWATCHES.forEach { hex ->
                        val active = selected.fill.solidHex.equals(hex, true) && selected.fill.gradient == null
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(runCatching { parseHexColor(hex) }.getOrDefault(Color.Gray))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) ink else outline,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateSelected(true) { it.copy(fill = FillValue(hex)) } }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FullButton(
                        text = "Linear gradient",
                        onClick = {
                            onUpdateSelected(true) {
                                it.copy(
                                    fill = FillValue(
                                        solidHex = it.fill.solidHex,
                                        gradient = LinearGradientFill(
                                            45f,
                                            listOf(
                                                GradientStop(0f, state.tokens.primaryHex),
                                                GradientStop(1f, state.tokens.accentHex)
                                            )
                                        )
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        height = 30.dp,
                        fontSize = 6.4.sp,
                        tag = "insp_linear_gradient"
                    )
                    if (selected.fill.gradient != null) {
                        FullButton(
                            text = "Clear gradient",
                            onClick = { onUpdateSelected(true) { it.copy(fill = FillValue(it.fill.solidHex, null)) } },
                            modifier = Modifier.weight(1f),
                            height = 30.dp,
                            fontSize = 6.4.sp,
                            tag = "insp_clear_gradient"
                        )
                    }
                }
                selected.fill.gradient?.let { gradient ->
                    EditField(
                        label = "GRADIENT ANGLE",
                        value = gradient.angle.roundToInt().toString(),
                        key = "${selected.id}-gangle-${gradient.angle.roundToInt()}",
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        tag = "insp_gradient_angle"
                    ) { raw ->
                        numOrNull(raw)?.let { v ->
                            onUpdateSelected(false) { n ->
                                n.copy(fill = n.fill.copy(gradient = n.fill.gradient?.copy(angle = v)))
                            }
                        }
                    }
                    listOf(0 to "START", 1 to "END").forEach { (idx, label) ->
                        MockupMono(text = "$label COLOUR", size = 5.6.sp, tracking = 0.6.sp, modifier = Modifier.padding(top = 7.dp, bottom = 5.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            FULL_SWATCHES.forEach { hex ->
                                val active = gradient.stops.getOrNull(idx)?.colorHex.equals(hex, true)
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(runCatching { parseHexColor(hex) }.getOrDefault(Color.Gray))
                                        .border(if (active) 2.dp else 1.dp, if (active) ink else outline, CircleShape)
                                        .clickable {
                                            onUpdateSelected(true) { n ->
                                                val g = n.fill.gradient ?: return@onUpdateSelected n
                                                val stops = g.stops.toMutableList()
                                                if (idx < stops.size) stops[idx] = stops[idx].copy(colorHex = hex)
                                                else stops.add(GradientStop(if (idx == 0) 0f else 1f, hex))
                                                n.copy(fill = n.fill.copy(gradient = g.copy(stops = stops)))
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    EditField(
                        label = "OPACITY %",
                        value = opacityPct.toString(),
                        key = "${selected.id}-opacity",
                        modifier = Modifier.weight(1f),
                        tag = "insp_opacity"
                    ) { raw ->
                        numOrNull(raw)?.let { v ->
                            onUpdateSelected(false) { it.copy(opacity = (v / 100f).coerceIn(0.05f, 1f)) }
                        }
                    }
                    EditField(
                        label = "STROKE WIDTH",
                        value = strokeWidth.roundToInt().toString(),
                        key = "${selected.id}-stroke",
                        modifier = Modifier.weight(1f),
                        tag = "insp_stroke_width"
                    ) { raw ->
                        numOrNull(raw)?.let { v ->
                            onUpdateSelected(true) { it.copy(strokeWidth = v.coerceAtLeast(0f)) }
                        }
                    }
                }
                MockupMono(text = "BLEND MODE", size = 5.6.sp, tracking = 0.6.sp, modifier = Modifier.padding(top = 9.dp, bottom = 5.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    BlendModeType.entries.forEach { bm ->
                        MiniChoice(bm.label, selected.blendMode == bm, { onUpdateSelected(true) { it.copy(blendMode = bm) } })
                    }
                }

                if (selected.type == NodeType.TEXT) {
                    MockupMono(text = "TEXT", size = 5.8.sp, tracking = 0.7.sp, modifier = Modifier.padding(top = 11.dp, bottom = 5.dp))
                    EditField(
                        label = "TEXT CONTENT",
                        value = selected.text.orEmpty(),
                        key = "${selected.id}-text",
                        modifier = Modifier.fillMaxWidth(),
                        tag = "insp_text"
                    ) { v -> onUpdateSelected(false) { it.copy(text = v, name = v.take(20)) } }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        EditField(
                            label = "FONT SIZE",
                            value = selected.fontSize.roundToInt().toString(),
                            key = "${selected.id}-fontsize",
                            modifier = Modifier.weight(1f),
                            tag = "insp_font_size"
                        ) { raw ->
                            numOrNull(raw)?.let { v ->
                                onUpdateSelected(false) { it.copy(fontSize = v.coerceIn(10f, 64f)) }
                            }
                        }
                        Column(modifier = Modifier.weight(1.4f)) {
                            MockupMono(text = "FONT FAMILY", size = 5.4.sp, tracking = 0.5.sp)
                            FlowRow(
                                modifier = Modifier.padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Sans", "Serif", "Mono", "Cursive", "Default").forEach { fam ->
                                    MiniChoice(fam, selected.fontFamily == fam, { onUpdateSelected(true) { it.copy(fontFamily = fam) } }, height = 24)
                                }
                            }
                        }
                    }
                }

                if (selected.type == NodeType.IMAGE) {
                    MockupMono(text = "IMAGE CROP", size = 5.8.sp, tracking = 0.7.sp, modifier = Modifier.padding(top = 11.dp, bottom = 5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniChoice("Fill frame", selected.imageFit != "fit", { onUpdateSelected(true) { it.copy(imageFit = "fill") } }, tag = "insp_fit_fill")
                        MiniChoice("Fit image", selected.imageFit == "fit", { onUpdateSelected(true) { it.copy(imageFit = "fit") } }, tag = "insp_fit_fit")
                    }
                }

                val bs = selected.blockStyle
                if (selected.type == NodeType.COMPONENT && bs != null) {
                    MockupMono(text = "BLOCK TOKENS", size = 5.8.sp, tracking = 0.7.sp, modifier = Modifier.padding(top = 11.dp, bottom = 5.dp))
                    EditField(
                        label = "BLOCK TITLE",
                        value = bs.title,
                        key = "${selected.id}-block-title",
                        modifier = Modifier.fillMaxWidth(),
                        tag = "insp_block_title"
                    ) { v -> onUpdateSelected(false) { it.copy(blockStyle = it.blockStyle?.copy(title = v), name = v) } }
                    EditField(
                        label = "BLOCK BODY",
                        value = bs.body,
                        key = "${selected.id}-block-body",
                        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                        tag = "insp_block_body"
                    ) { v -> onUpdateSelected(false) { it.copy(blockStyle = it.blockStyle?.copy(body = v)) } }
                }
            }
        }

        MockupSection(title = "ALIGN & DISTRIBUTE", detail = "SELECTION", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                com.example.inkstudio.model.AlignMode.entries.forEach { mode ->
                    MiniChoice(mode.label, selected = false, onClick = { onAlign(mode) }, height = 25)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FullButton(
                    text = "Distribute H",
                    onClick = { onDistribute(true) },
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.size >= 3,
                    height = 30.dp,
                    fontSize = 6.4.sp,
                    tag = "insp_distribute_h"
                )
                FullButton(
                    text = "Distribute V",
                    onClick = { onDistribute(false) },
                    modifier = Modifier.weight(1f),
                    enabled = state.selectedIds.size >= 3,
                    height = 30.dp,
                    fontSize = 6.4.sp,
                    tag = "insp_distribute_v"
                )
            }
            if (selected == null) {
                MockupMono(
                    text = "ALIGN AND DISTRIBUTE USE THE CURRENT SELECTION.",
                    size = 5.6.sp,
                    tracking = 0.4.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        MockupSection(title = "CANVAS GRID & SNAPPING", detail = "BOARD SETTINGS", topPadding = 13.dp)
        FullCardBox(modifier = Modifier.padding(top = 7.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                GridMode.entries.forEach { gm ->
                    MiniChoice(gm.label, state.gridMode == gm, { onSetGridMode(gm) }, tag = "insp_grid_${gm.name.lowercase()}")
                }
            }
            Column(modifier = Modifier.padding(top = 7.dp)) {
                ToggleLine("Snap to Grid (8pt)", state.snapToGrid, onSetSnapGrid)
                ToggleLine("Snap to Pixel", state.snapToPixel, onSetSnapPixel)
                ToggleLine("Smart Guides & Spacing", state.smartGuidesEnabled, onSetSmartGuides)
            }
            MockupMono(text = "ARTBOARD SIZE", size = 5.6.sp, tracking = 0.6.sp, modifier = Modifier.padding(top = 6.dp, bottom = 5.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                KitsRepository.ARTBOARD_PRESETS.forEach { ab ->
                    val on = board.width == ab.width && board.height == ab.height
                    MiniChoice(ab.name, on, { onSelectArtboard(ab) }, height = 25)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CanvasPinBox(leftOn: Boolean, topOn: Boolean, bg: Color, outline: Color, cobalt: Color) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(width = 58.dp, height = 40.dp)) {
        val stroke = Stroke(width = 1.dp.toPx())
        val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        drawRoundRect(color = outline, style = stroke, cornerRadius = radius)
        val s = 7.dp.toPx()
        fun pin(cx: Float, cy: Float, on: Boolean) {
            val tl = Offset(cx - s / 2f, cy - s / 2f)
            if (on) {
                drawRoundRect(color = cobalt, topLeft = tl, size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            } else {
                drawRect(color = bg, topLeft = tl, size = Size(s, s))
                drawRoundRect(color = outline, topLeft = tl, size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()), style = stroke)
            }
        }
        pin(0f, size.height / 2f, leftOn)
        pin(size.width, size.height / 2f, false)
        pin(size.width / 2f, 0f, topOn)
        pin(size.width / 2f, size.height, false)
    }
}
