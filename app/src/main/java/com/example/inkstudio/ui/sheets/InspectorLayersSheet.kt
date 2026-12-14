package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HorizontalDistribute
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalDistribute
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.GridMode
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

@Composable
fun LayersTabContent(
    state: StudioUiState,
    onSelectNode: (String) -> Unit,
    onReorder: (String, Boolean) -> Unit,
    onToggleVisible: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onGroupSelected: () -> Unit,
    onUngroupSelected: () -> Unit
) {
    val topFirst = state.nodes.asReversed()
    var layerQuery by remember { mutableStateOf("") }
    val filtered = topFirst.filter { node ->
        layerQuery.isBlank() ||
            node.name.contains(layerQuery, ignoreCase = true) ||
            node.type.name.contains(layerQuery, ignoreCase = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("LAYERS (${state.nodes.size})", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            if (state.selectedIds.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onDuplicateSelected, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDeleteSelected, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = onGroupSelected,
                enabled = state.selectedIds.size >= 2,
                modifier = Modifier.weight(1f)
            ) { Text("Group", fontSize = 10.sp) }
            OutlinedButton(
                onClick = onUngroupSelected,
                enabled = state.nodes.any { it.id in state.selectedIds && it.groupId != null },
                modifier = Modifier.weight(1f)
            ) { Text("Ungroup", fontSize = 10.sp) }
        }
        OutlinedTextField(
            value = layerQuery,
            onValueChange = { layerQuery = it },
            placeholder = { Text("Search layers", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("layer_search")
        )
        LazyColumn(modifier = Modifier.height(330.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (filtered.isEmpty()) {
                item { Text("No layers match \"$layerQuery\"", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(filtered, key = { it.id }) { node ->
                val isSel = node.id in state.selectedIds
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clickable { onSelectNode(node.id) }
                        .testTag("layer_row_${node.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(node.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                node.type.name + if (node.groupId != null) " · GROUP" else "",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onReorder(node.id, true) }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onReorder(node.id, false) }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onToggleVisible(node.id) }, modifier = Modifier.size(38.dp)) {
                            Icon(if (node.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle visibility", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onToggleLocked(node.id) }, modifier = Modifier.size(38.dp)) {
                            Icon(if (node.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen, contentDescription = "Toggle lock", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
