package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.AlignVerticalBottom
import androidx.compose.material.icons.rounded.AlignVerticalCenter
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.HorizontalDistribute
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.VerticalDistribute
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

private val INSPECTOR_SWATCHES = listOf("#EB631B", "#2563EB", "#F59E0B", "#10B981", "#8B5CF6", "#F4EFE6", "#18181B", "#EF4444")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InspectorTabContent(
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
    onAlign: (AlignMode) -> Unit,
    onDistribute: (Boolean) -> Unit
) {
    val selected = state.nodes.find { it.id == state.selectedIds.firstOrNull() }

    LazyColumn(modifier = Modifier.height(430.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (selected != null) {
            item {
                Text("LAYER · ${selected.name.uppercase()}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text("Fill Colour", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(INSPECTOR_SWATCHES) { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (selected.fill.solidHex.equals(hex, true)) 2.5.dp else 1.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateSelected(true) { it.copy(fill = FillValue(hex)) } }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onUpdateSelected(true) {
                            it.copy(
                                fill = FillValue(
                                    solidHex = it.fill.solidHex,
                                    gradient = LinearGradientFill(45f, listOf(GradientStop(0f, state.tokens.primaryHex), GradientStop(1f, state.tokens.accentHex)))
                                )
                            )
                        }
                    }) { Text("Linear Gradient", fontSize = 11.sp) }
                    if (selected.fill.gradient != null) {
                        OutlinedButton(onClick = { onUpdateSelected(true) { it.copy(fill = FillValue(it.fill.solidHex, null)) } }) {
                            Text("Clear Gradient", fontSize = 11.sp)
                        }
                    }
                }
            }

            val gradient = selected.fill.gradient
            if (gradient != null) {
                item {
                    Text("GRADIENT EDIT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    Text("Angle: ${gradient.angle.roundToInt()}°", fontSize = 12.sp)
                    Slider(
                        value = gradient.angle,
                        onValueChange = { v ->
                            onUpdateSelected(false) { n ->
                                n.copy(fill = n.fill.copy(gradient = n.fill.gradient?.copy(angle = v)))
                            }
                        },
                        valueRange = 0f..360f
                    )
                    listOf(0 to "START", 1 to "END").forEach { (idx, label) ->
                        Text(label, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(INSPECTOR_SWATCHES) { hex ->
                                val active = gradient.stops.getOrNull(idx)?.colorHex.equals(hex, true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex))
                                        .border(
                                            width = if (active) 3.dp else 1.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onUpdateSelected(true) { n ->
                                                val g = n.fill.gradient
                                                if (g == null) n else {
                                                    val stops = g.stops.toMutableList()
                                                    if (idx < stops.size) {
                                                        stops[idx] = stops[idx].copy(colorHex = hex)
                                                    } else {
                                                        stops.add(GradientStop(if (idx == 0) 0f else 1f, hex))
                                                    }
                                                    n.copy(fill = n.fill.copy(gradient = g.copy(stops = stops)))
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Opacity: ${(selected.opacity * 100).roundToInt()}% · Radius: ${selected.cornerRadius.roundToInt()}dp · Rot: ${selected.rotation.roundToInt()}°", fontSize = 12.sp)
                Slider(
                    value = selected.opacity,
                    onValueChange = { v -> onUpdateSelected(false) { it.copy(opacity = v) } },
                    valueRange = 0.05f..1f
                )
                Slider(
                    value = selected.cornerRadius,
                    onValueChange = { v -> onUpdateSelected(false) { it.copy(cornerRadius = v) } },
                    valueRange = 0f..48f
                )
                Slider(
                    value = selected.rotation,
                    onValueChange = { v -> onUpdateSelected(false) { it.copy(rotation = v) } },
                    valueRange = -180f..180f
                )
            }

            if (selected.type == NodeType.TEXT) {
                item {
                    OutlinedTextField(
                        value = selected.text.orEmpty(),
                        onValueChange = { v -> onUpdateSelected(false) { it.copy(text = v, name = v.take(20)) } },
                        label = { Text("Text Content") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Font Size: ${selected.fontSize.roundToInt()}sp", fontSize = 12.sp)
                    Slider(
                        value = selected.fontSize,
                        onValueChange = { v -> onUpdateSelected(false) { it.copy(fontSize = v) } },
                        valueRange = 10f..64f
                    )
                    Text("Font Family", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Sans", "Serif", "Mono", "Cursive", "Default")) { fam ->
                            FilterChip(
                                selected = selected.fontFamily == fam,
                                onClick = { onUpdateSelected(true) { it.copy(fontFamily = fam) } },
                                label = { Text(fam) }
                            )
                        }
                    }
                }
            }

            if (selected.type == NodeType.IMAGE) {
                item {
                    Text("IMAGE CROP", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = selected.imageFit != "fit",
                            onClick = { onUpdateSelected(true) { it.copy(imageFit = "fill") } },
                            label = { Text("Fill frame", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = selected.imageFit == "fit",
                            onClick = { onUpdateSelected(true) { it.copy(imageFit = "fit") } },
                            label = { Text("Fit image", fontSize = 11.sp) }
                        )
                    }
                }
            }

            if (selected.type == NodeType.COMPONENT && selected.blockStyle != null) {
                item {
                    val bs = selected.blockStyle
                    Text("BLOCK TOKENS", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(
                        value = bs.title,
                        onValueChange = { v -> onUpdateSelected(false) { it.copy(blockStyle = bs.copy(title = v), name = v) } },
                        label = { Text("Block Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bs.body,
                        onValueChange = { v -> onUpdateSelected(false) { it.copy(blockStyle = bs.copy(body = v)) } },
                        label = { Text("Block Body") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text("Blend Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlendModeType.entries.forEach { bm ->
                        FilterChip(
                            selected = selected.blendMode == bm,
                            onClick = { onUpdateSelected(true) { it.copy(blendMode = bm) } },
                            label = { Text(bm.label, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBringFront, modifier = Modifier.weight(1f)) { Text("Front", fontSize = 11.sp) }
                    OutlinedButton(onClick = onSendBack, modifier = Modifier.weight(1f)) { Text("Back", fontSize = 11.sp) }
                    OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) { Text("Dup", fontSize = 11.sp) }
                    Button(onClick = onDelete, modifier = Modifier.weight(1f)) { Text("Del", fontSize = 11.sp) }
                }
            }

            item {
                Text("ALIGN & DISTRIBUTE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val alignIcons = listOf(
                        Triple(AlignMode.LEFT, "Align left", Icons.Rounded.AlignHorizontalLeft),
                        Triple(AlignMode.CENTER_X, "Align center horizontally", Icons.Rounded.AlignHorizontalCenter),
                        Triple(AlignMode.RIGHT, "Align right", Icons.Rounded.AlignHorizontalRight),
                        Triple(AlignMode.TOP, "Align top", Icons.Rounded.AlignVerticalTop),
                        Triple(AlignMode.CENTER_Y, "Align center vertically", Icons.Rounded.AlignVerticalCenter),
                        Triple(AlignMode.BOTTOM, "Align bottom", Icons.Rounded.AlignVerticalBottom)
                    )
                    alignIcons.forEach { (mode, desc, icon) ->
                        IconButton(onClick = { onAlign(mode) }) {
                            Icon(icon, contentDescription = desc, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onDistribute(true) }, enabled = state.selectedIds.size >= 3) {
                        Icon(Icons.Rounded.HorizontalDistribute, contentDescription = "Distribute horizontally", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onDistribute(false) }, enabled = state.selectedIds.size >= 3) {
                        Icon(Icons.Rounded.VerticalDistribute, contentDescription = "Distribute vertically", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Canvas Grid & Artboard Settings (always available)
        item {
            Text("CANVAS GRID & SNAPPING", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GridMode.entries.forEach { gm ->
                    FilterChip(selected = state.gridMode == gm, onClick = { onSetGridMode(gm) }, label = { Text(gm.label, fontSize = 11.sp) })
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Snap to Grid (8pt)", fontSize = 13.sp)
                Switch(checked = state.snapToGrid, onCheckedChange = onSetSnapGrid)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Snap to Pixel", fontSize = 13.sp)
                Switch(checked = state.snapToPixel, onCheckedChange = onSetSnapPixel)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Smart Guides & Spacing", fontSize = 13.sp)
                Switch(checked = state.smartGuidesEnabled, onCheckedChange = onSetSmartGuides)
            }
            Text("Artboard Size", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(KitsRepository.ARTBOARD_PRESETS) { ab ->
                    FilterChip(
                        selected = state.artboard.width == ab.width && state.artboard.height == ab.height,
                        onClick = { onSelectArtboard(ab) },
                        label = { Text(ab.name, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun LayersTabContent(
    state: StudioUiState,
    onSelectLayer: (LayerTarget) -> Unit,
    onSelectOnly: (LayerTarget) -> Unit,
    onToggleGroupCollapsed: (String) -> Unit,
    onToggleVisible: (LayerTarget) -> Unit,
    onToggleLocked: (LayerTarget) -> Unit,
    onMoveLayer: (String, Int) -> Unit,
    onRename: (LayerTarget, String) -> Unit,
    onSetOpacity: (LayerTarget, Float) -> Unit,
    onSetBlend: (LayerTarget, BlendModeType) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onGroupSelected: () -> Unit,
    onUngroupSelected: () -> Unit
) {
    val activeNodes = state.nodes.filter {
        it.artboardId == state.activeArtboardId || it.artboardId.isBlank()
    }
    var layerQuery by remember { mutableStateOf("") }
    var renamingKey by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var menuKey by remember { mutableStateOf<String?>(null) }
    var opacityTarget by remember { mutableStateOf<LayerTree.Row?>(null) }
    var opacityValue by remember { mutableStateOf(1f) }
    var blendTarget by remember { mutableStateOf<LayerTree.Row?>(null) }
    val visibleRows = LayerTree.build(activeNodes, state.groups, layerQuery)
    val rowHeightPx = with(LocalDensity.current) { 62.dp.toPx() }

    fun groupNodes(row: LayerTree.Row): List<SceneNode> {
        val gid = row.group?.id ?: return emptyList()
        val ids = LayerTree.descendantNodeIds(activeNodes, state.groups, gid)
        return activeNodes.filter { it.id in ids }
    }

    fun saveRename(row: LayerTree.Row) {
        val name = renameText.trim()
        if (name.isNotEmpty()) onRename(row.target, name)
        renamingKey = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("LAYERS (${activeNodes.size})", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                if (state.selectedIds.isNotEmpty()) {
                    Text("${state.selectedIds.size} selected", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onGroupSelected, enabled = state.selectedIds.size >= 2, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Folder, contentDescription = "Group selected", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onUngroupSelected, enabled = state.selectedIds.any { id -> activeNodes.any { it.id == id && it.groupId != null } }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Ungroup selected", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDuplicateSelected, enabled = state.selectedIds.isNotEmpty(), modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDeleteSelected, enabled = state.selectedIds.isNotEmpty(), modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
        OutlinedTextField(
            value = layerQuery,
            onValueChange = {
                layerQuery = it
                renamingKey = null
                menuKey = null
            },
            placeholder = { Text("Search layers", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("layer_search")
        )
        LazyColumn(modifier = Modifier.height(360.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (visibleRows.isEmpty()) {
                item {
                    Text(
                        if (layerQuery.isBlank()) "No layers on this artboard" else "No layers match \"$layerQuery\"",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(visibleRows, key = { it.key }) { row ->
                val node = row.node
                val group = row.group
                val descendants = groupNodes(row)
                val isGroup = group != null
                val isSel = if (isGroup) descendants.isNotEmpty() && descendants.all { it.id in state.selectedIds }
                else node?.id in state.selectedIds
                val allVisible = if (isGroup) descendants.all { it.visible } else node?.visible == true
                val allLocked = if (isGroup) descendants.all { it.locked } else node?.locked == true
                val indent = (row.depth * 16).dp
                val canDrag = node != null && !node.locked && layerQuery.isBlank()
                val dragModifier = if (!canDrag) Modifier else Modifier.pointerInput(node!!.id, visibleRows) {
                    var dy = 0f
                    detectDragGestures(
                        onDragStart = { dy = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            dy += amount.y
                        },
                        onDragEnd = {
                            val delta = (dy / rowHeightPx).roundToInt()
                            if (delta != 0) onMoveLayer(node.id, delta)
                            dy = 0f
                        },
                        onDragCancel = { dy = 0f }
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .testTag(if (isGroup) "layer_group_${group!!.id}" else "layer_row_${node!!.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onSelectLayer(row.target) },
                                    onLongClick = {
                                        onSelectOnly(row.target)
                                        menuKey = row.key
                                    }
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.width(indent))
                            if (isGroup) {
                                IconButton(
                                    onClick = { onToggleGroupCollapsed(group!!.id) },
                                    modifier = Modifier.size(30.dp).testTag("layer_group_toggle_${group.id}")
                                ) {
                                    Icon(
                                        if (row.collapsed) Icons.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (row.collapsed) "Expand group" else "Collapse group",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Icon(
                                    if (row.collapsed) Icons.Rounded.Folder else Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.DragHandle,
                                    contentDescription = if (canDrag) "Drag layer" else "Layer locked",
                                    modifier = Modifier.size(30.dp).then(dragModifier).testTag("layer_drag_${node!!.id}"),
                                    tint = if (canDrag) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                                Icon(
                                    layerTypeIcon(node.type),
                                    contentDescription = node.type.name,
                                    modifier = Modifier.size(17.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (renamingKey == row.key) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        BasicTextField(
                                            value = renameText,
                                            onValueChange = { renameText = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
                                                .padding(6.dp)
                                                .testTag("layer_rename_field")
                                        )
                                        IconButton(onClick = { saveRename(row) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Save name", modifier = Modifier.size(17.dp))
                                        }
                                    }
                                } else {
                                    Text(
                                        group?.name ?: node?.name.orEmpty(),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (isGroup) "GROUP · ${descendants.size} LAYERS" else "${node!!.type.name} · ${(node.opacity * 100).roundToInt()}% · ${node.blendMode.label}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onToggleVisible(row.target) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (allVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (allVisible) "Hide ${group?.name ?: node?.name}" else "Show ${group?.name ?: node?.name}",
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { onToggleLocked(row.target) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (allLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = if (allLocked) "Unlock ${group?.name ?: node?.name}" else "Lock ${group?.name ?: node?.name}",
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = menuKey == row.key,
                        onDismissRequest = { menuKey = null }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isGroup) "Rename group" else "Rename") },
                            onClick = {
                                renamingKey = row.key
                                renameText = group?.name ?: node?.name.orEmpty()
                                menuKey = null
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isGroup) "Duplicate group" else "Duplicate") },
                            onClick = {
                                menuKey = null
                                onSelectOnly(row.target)
                                onDuplicateSelected()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Opacity…") },
                            onClick = {
                                opacityTarget = row
                                opacityValue = node?.opacity ?: 1f
                                menuKey = null
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Blend mode…") },
                            onClick = {
                                blendTarget = row
                                menuKey = null
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (allVisible) "Hide" else "Show") },
                            onClick = {
                                menuKey = null
                                onToggleVisible(row.target)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (allLocked) "Unlock" else "Lock") },
                            onClick = {
                                menuKey = null
                                onToggleLocked(row.target)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                menuKey = null
                                onSelectOnly(row.target)
                                onDeleteSelected()
                            }
                        )
                    }
                }
            }
        }
    }

    if (opacityTarget != null) {
        AlertDialog(
            onDismissRequest = { opacityTarget = null },
            title = { Text("Layer opacity") },
            text = {
                Column {
                    Text("${(opacityValue * 100).roundToInt()}%", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    Slider(
                        value = opacityValue,
                        onValueChange = { opacityValue = it },
                        valueRange = 0.05f..1f
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetOpacity(opacityTarget!!.target, opacityValue)
                    opacityTarget = null
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { opacityTarget = null }) { Text("Cancel") } }
        )
    }

    if (blendTarget != null) {
        val target = blendTarget!!
        AlertDialog(
            onDismissRequest = { blendTarget = null },
            title = { Text("Blend mode") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlendModeType.entries.forEach { mode ->
                        FilterChip(
                            selected = (target.node?.blendMode ?: BlendModeType.NORMAL) == mode,
                            onClick = {
                                onSetBlend(target.target, mode)
                                blendTarget = null
                            },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { blendTarget = null }) { Text("Close") } }
        )
    }
}

private fun layerTypeIcon(type: NodeType): ImageVector = when (type) {
    NodeType.ELLIPSE -> Icons.Rounded.Circle
    NodeType.LINE -> Icons.Rounded.HorizontalRule
    NodeType.POLYGON -> Icons.Rounded.ChangeHistory
    NodeType.STAR -> Icons.Rounded.Star
    NodeType.BLOB -> Icons.Rounded.BlurOn
    NodeType.CARD -> Icons.Rounded.ViewAgenda
    NodeType.TEXT -> Icons.Rounded.TextFields
    NodeType.PATH -> Icons.Rounded.Gesture
    NodeType.IMAGE -> Icons.Rounded.Image
    NodeType.COMPONENT -> Icons.Rounded.Widgets
    else -> Icons.Rounded.CropSquare
}
