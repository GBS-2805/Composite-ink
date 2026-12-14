package com.example.inkstudio.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockIconName
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.StudioBlock
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

private val PRESET_SWATCHES = listOf("#18181B", "#F4EFE6", "#FFFFFF", "#EB631B", "#2563EB", "#8B5CF6", "#FF5C39", "#10B981")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BenchEditorScreen(
    state: StudioUiState,
    onStageWidthChange: (Int?) -> Unit,
    onSelectBlock: (String) -> Unit,
    onAddCatalogueItem: (CatalogueItem) -> Unit,
    onMoveBlock: (String, Boolean) -> Unit,
    onDuplicateBlock: (String) -> Unit,
    onRemoveBlock: (String) -> Unit,
    onPromoteToCanvas: (StudioBlock) -> Unit,
    onPatchStyle: (String, (BlockStyle) -> BlockStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }
    val selectedBlock = state.benchBlocks.find { it.id == state.selectedBenchBlockId } ?: state.benchBlocks.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 72.dp)
    ) {
        // Stage width toolbar. The chips wrap instead of hiding a width under
        // the Add Block button on a 393 dp phone.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val widths = listOf(null to "Block", 375 to "375", 768 to "768", 1280 to "1280")
                widths.forEach { (w, label) ->
                    FilterChip(
                        selected = state.benchStageWidth == w,
                        onClick = { onStageWidthChange(w) },
                        label = { Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                        modifier = Modifier.testTag("bench_stage_$label")
                    )
                }
            }
            Button(
                onClick = { showPickerDialog = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bench_add_block_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Block")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.benchBlocks, key = { it.id }) { block ->
                val item = state.catalogueItems.find { it.id == block.itemId }
                val isSelected = block.id == selectedBlock?.id
                val frameWidth = (state.benchStageWidth ?: item?.frame ?: 320).coerceAtLeast(280)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onSelectBlock(block.id) }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item?.brand?.displayName() ?: "Block"} · ${frameWidth}dp",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    block.style.title.ifBlank { item?.name ?: "Block" },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onMoveBlock(block.id, true) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveBlock(block.id, false) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDuplicateBlock(block.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate block", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onRemoveBlock(block.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove block", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        // Preview the stage at 1:1 only while it fits the card. A
                        // 600/768/1280 stage would clip its headline on a 393 dp phone.
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        ) {
                            val previewWidth = minOf(frameWidth.dp, maxWidth - 24.dp).coerceAtLeast(240.dp)
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EditableBlockRenderer(
                                    item = item,
                                    style = block.style,
                                    interactive = true,
                                    modifier = Modifier.width(previewWidth)
                                )
                            }
                        }

                        Button(
                            onClick = { onPromoteToCanvas(block) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bench_drop_canvas_${block.id}")
                        ) {
                            Icon(Icons.Rounded.AddToQueue, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Drop Edited Block onto Canvas")
                        }
                    }
                }
            }

            if (selectedBlock != null) {
                item(key = "token-editor") {
                    TokenBreakdownEditor(
                        block = selectedBlock,
                        onPatchStyle = { updater -> onPatchStyle(selectedBlock.id, updater) }
                    )
                }
            }
        }
    }

    if (showPickerDialog) {
        val matches = remember(state.catalogueItems, pickerSearch) {
            val q = pickerSearch.trim().lowercase()
            state.catalogueItems.filter {
                q.isEmpty() || it.name.lowercase().contains(q) || it.category.lowercase().contains(q)
            }.take(40)
        }
        AlertDialog(
            onDismissRequest = { showPickerDialog = false },
            title = { Text("Add Block from Catalogue (${state.catalogueItems.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pickerSearch,
                        onValueChange = { pickerSearch = it },
                        placeholder = { Text("Filter blocks...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(matches, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddCatalogueItem(item)
                                        showPickerDialog = false
                                    }
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        Text("${item.brand.displayName()} · ${item.category}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Rounded.Add, contentDescription = "Add")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickerDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun TokenBreakdownEditor(
    block: StudioBlock,
    onPatchStyle: ((BlockStyle) -> BlockStyle) -> Unit
) {
    val style = block.style
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("TOKEN BREAKDOWN · LIVE EDIT", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
                value = style.title,
                onValueChange = { v -> onPatchStyle { it.copy(title = v) } },
                label = { Text("Content Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("bench_title_input")
            )

            OutlinedTextField(
                value = style.body,
                onValueChange = { v -> onPatchStyle { it.copy(body = v) } },
                label = { Text("Content Body") },
                modifier = Modifier.fillMaxWidth().testTag("bench_body_input")
            )

            Text("Accent Colour", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PRESET_SWATCHES) { hex ->
                    val selected = style.accentHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(if (selected) 2.5.dp else 1.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { onPatchStyle { it.copy(accentHex = hex) } }
                    )
                }
            }

            Text("Background & Ink", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = style.bgHex.equals("#18181B", true) || style.bgHex.equals("#050510", true) || style.bgHex.equals("#1C1B19", true),
                    onClick = { onPatchStyle { it.copy(bgHex = "#18181B", surfaceHex = "#27272A", inkHex = "#FAFAFA") } },
                    label = { Text("Dark Surface") }
                )
                FilterChip(
                    selected = style.bgHex.equals("#F4F4F5", true) || style.bgHex.equals("#FFFFFF", true),
                    onClick = { onPatchStyle { it.copy(bgHex = "#F4F4F5", surfaceHex = "#FFFFFF", inkHex = "#0A0A0A") } },
                    label = { Text("Light Surface") }
                )
            }

            Text("Typography · ${style.font.label} · ${style.size}sp", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BlockFont.entries.forEach { f ->
                    FilterChip(
                        selected = style.font == f,
                        onClick = { onPatchStyle { it.copy(font = f) } },
                        label = { Text(f.label) }
                    )
                }
            }
            Slider(
                value = style.size.toFloat(),
                onValueChange = { v -> onPatchStyle { it.copy(size = v.roundToInt()) } },
                valueRange = 12f..32f
            )

            Text("Radius · ${style.radius}dp", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = style.radius.toFloat(),
                onValueChange = { v -> onPatchStyle { it.copy(radius = v.roundToInt()) } },
                valueRange = 0f..32f
            )

            Text("Shadow & Poster", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BlockShadow.entries) { sh ->
                    FilterChip(
                        selected = style.shadow == sh,
                        onClick = { onPatchStyle { it.copy(shadow = sh) } },
                        label = { Text(sh.label) }
                    )
                }
                items(listOf("" to "Flat", "aurora" to "Aurora", "mesh" to "Mesh")) { (preset, label) ->
                    FilterChip(
                        selected = style.posterPreset == preset,
                        onClick = { onPatchStyle { it.copy(posterPreset = preset) } },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show Icon", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Switch(
                    checked = style.showIcon,
                    onCheckedChange = { v -> onPatchStyle { it.copy(showIcon = v) } }
                )
            }
            if (style.showIcon) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BlockIconName.entries) { iconName ->
                        FilterChip(
                            selected = style.icon == iconName,
                            onClick = { onPatchStyle { it.copy(icon = iconName, iconId = iconName.webIconId()) } },
                            label = { Text(iconName.label) }
                        )
                    }
                }
            }
        }
    }
}

private fun BlockIconName.webIconId(): String = when (this) {
    BlockIconName.ARROW -> "arrow-right"
    BlockIconName.POINTER -> "mouse-pointer-2"
    else -> id
}
