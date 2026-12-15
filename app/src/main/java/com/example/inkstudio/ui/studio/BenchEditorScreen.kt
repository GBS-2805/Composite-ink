package com.example.inkstudio.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockIconName
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.StudioBlock
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupActionButton
import com.example.inkstudio.ui.theme.MockupCard
import com.example.inkstudio.ui.theme.MockupField
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.ui.theme.MockupSection
import com.example.inkstudio.ui.theme.MockupSwitch
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.PhotoBenchPaper
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.roundToInt

private val PRESET_SWATCHES = listOf(
    "#18181B", "#F4EFE6", "#FFFFFF", "#F59E0B", "#2563EB", "#8B5CF6", "#FF5C39", "#10B981"
)

/**
 * Rebuilt from `public/mockups/native/block.html` + `kits.html`.
 *
 * Every block sits in a light framed bench: block name and real source above
 * it, the dp frame tag in the corner, source/category/kind/frame fields below
 * and one amber action row. Reorder, duplicate and delete stay in the header.
 */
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
    onBack: () -> Unit = {},
    onOpenSheet: (com.example.inkstudio.model.SheetTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }
    val selectedBlock = state.benchBlocks.find { it.id == state.selectedBenchBlockId }
        ?: state.benchBlocks.firstOrNull()
    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val benchPaper = if (darkSurface) PhotoBenchPaper else Color.White

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // block.html: 56 dp top bar with back circle, block name + mono meta, close circle.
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
                    .clip(RoundedCornerShape(99.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("bench_back"),
                contentAlignment = Alignment.Center
            ) {
                Text("‹", fontSize = 24.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedBlock?.style?.title?.ifBlank { null }
                        ?: state.catalogueItems.find { it.id == selectedBlock?.itemId }?.name
                        ?: "Bench",
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MockupMono(
                    text = "DESIGN / BLOCK DETAIL",
                    size = 6.4.sp,
                    tracking = 1.0.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("bench_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        // Tab row: Blocks active, the other tabs open their real sheets on the board.
        Row(
            modifier = Modifier.fillMaxWidth().height(38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tabs = listOf(
                    "Blocks" to com.example.inkstudio.model.SheetTab.BLOCKS,
                    "Icons" to com.example.inkstudio.model.SheetTab.ICONS,
                    "Media" to com.example.inkstudio.model.SheetTab.IMAGES,
                    "Plug-ins" to com.example.inkstudio.model.SheetTab.FIGMA
                )
                items(tabs) { (label, tab) ->
                    val selected = label == "Blocks"
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !selected) { onOpenSheet(tab) }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = Jakarta,
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val widths = listOf(null to "Block", 375 to "375", 768 to "768", 1280 to "1280")
                items(widths, key = { it.second }) { (w, label) ->
                    MockupPill(
                        label = label,
                        selected = state.benchStageWidth == w,
                        onClick = { onStageWidthChange(w) },
                        height = 28.dp,
                        fontSize = 6.6.sp,
                        testTag = "bench_stage_$label"
                    )
                }
            }
            MockupPill(
                label = "+ Add block",
                selected = true,
                onClick = { showPickerDialog = true },
                height = 30.dp,
                fontSize = 7.2.sp,
                mono = false,
                testTag = "bench_add_block_button"
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "block-switcher") {
                if (state.benchBlocks.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        items(state.benchBlocks, key = { it.id }) { b ->
                            val label = b.style.title.ifBlank {
                                state.catalogueItems.find { it.id == b.itemId }?.name ?: "Block"
                            }
                            MockupPill(
                                label = label,
                                selected = b.id == selectedBlock?.id,
                                onClick = { onSelectBlock(b.id) },
                                height = 26.dp,
                                fontSize = 6.4.sp,
                                mono = false
                            )
                        }
                    }
                }
            }
            items(state.benchBlocks.filter { it.id == selectedBlock?.id }, key = { it.id }) { block ->
                val item = state.catalogueItems.find { it.id == block.itemId }
                val isSelected = block.id == selectedBlock?.id
                val frameWidth = (state.benchStageWidth ?: item?.frame ?: 320).coerceAtLeast(240)
                val title = block.style.title.ifBlank { item?.name ?: "Untitled block" }
                val source = item?.source?.takeIf { it.isNotBlank() } ?: "LOCAL COMPONENT"

                MockupCard(
                    selected = isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectBlock(block.id) }
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, top = 9.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontFamily = Jakarta,
                                    fontSize = 15.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.45).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MockupMono(
                                    text = source,
                                    size = 6.2.sp,
                                    tracking = 0.3.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SmallBenchAction(Icons.Rounded.ArrowUpward, "Move up") {
                                    onMoveBlock(block.id, true)
                                }
                                SmallBenchAction(Icons.Rounded.ArrowDownward, "Move down") {
                                    onMoveBlock(block.id, false)
                                }
                                SmallBenchAction(Icons.Rounded.ContentCopy, "Duplicate block") {
                                    onDuplicateBlock(block.id)
                                }
                                SmallBenchAction(Icons.Rounded.DeleteOutline, "Remove block") {
                                    onRemoveBlock(block.id)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, top = 7.dp)
                                .height(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(benchPaper)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val scale = (maxWidth / frameWidth.dp).coerceAtMost(1f)
                                EditableBlockRenderer(
                                    item = item,
                                    style = block.style,
                                    interactive = true,
                                    modifier = Modifier
                                        .width(frameWidth.dp)
                                        .graphicsLayer(
                                            scaleX = scale,
                                            scaleY = scale,
                                            transformOrigin = TransformOrigin(0.5f, 0f)
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(7.dp)
                                    .background(Color.White.copy(alpha = 0.82f), RoundedCornerShape(5.dp))
                                    .border(1.dp, Color(0x2E141210), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${frameWidth} dp",
                                    fontFamily = Mono,
                                    fontSize = 5.4.sp,
                                    letterSpacing = 0.4.sp,
                                    color = Color(0xFF3B3833)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // block.html: stacked field rows.
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MockupField(
                                    label = "Brand",
                                    value = item?.brand?.displayName() ?: "Local",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                MockupField(
                                    label = "Category",
                                    value = item?.category ?: "Block",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                MockupField(
                                    label = "Kind",
                                    value = (item?.kind ?: "atom").uppercase(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                MockupField(
                                    label = "Frame",
                                    value = "$frameWidth dp",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            MockupActionButton(
                                text = "Drop on board",
                                onClick = { onPromoteToCanvas(block) },
                                icon = Icons.Rounded.ArrowOutward,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 1.dp),
                                height = 38.dp,
                                testTag = "bench_drop_canvas_${block.id}"
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            if (state.benchBlocks.isEmpty()) {
                item(key = "empty-bench") {
                    MockupCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "The bench is empty.",
                                fontFamily = Jakarta,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            MockupMono(
                                text = "ADD A BLOCK TO EDIT ITS TOKENS",
                                size = 6.2.sp,
                                tracking = 0.8.sp
                            )
                            MockupActionButton(
                                text = "Add block",
                                onClick = { showPickerDialog = true },
                                icon = Icons.Rounded.Add,
                                height = 36.dp
                            )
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
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Column {
                    Text(
                        text = "Add block",
                        fontFamily = Jakarta,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    MockupMono(
                        text = "${state.catalogueItems.size} BLOCKS IN THE CATALOGUE",
                        size = 6.2.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(9.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(Modifier.weight(1f).padding(start = 7.dp)) {
                            if (pickerSearch.isEmpty()) {
                                Text(
                                    "Filter blocks",
                                    fontFamily = Jakarta,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = pickerSearch,
                                onValueChange = { pickerSearch = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = Jakarta,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(matches, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background, RoundedCornerShape(9.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                                    .clickable {
                                        onAddCatalogueItem(item)
                                        showPickerDialog = false
                                    }
                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        fontFamily = Jakarta,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    MockupMono(
                                        text = "${item.brand.displayName()} · ${item.category}",
                                        size = 5.8.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Add ${item.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickerDialog = false }) {
                    Text("Close", fontFamily = Jakarta, fontSize = 8.sp)
                }
            }
        )
    }
}

@Composable
private fun SmallBenchAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(34.dp)) {
        Icon(
            icon,
            contentDescription = description,
            modifier = Modifier.size(15.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BenchField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean = false,
    testTag: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MockupMono(text = label.uppercase(), size = 5.8.sp, tracking = 0.7.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (singleLine) 34.dp else 52.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(9.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(9.dp))
                .padding(horizontal = 8.dp, vertical = 7.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontSize = 8.5.sp,
                    lineHeight = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TokenBreakdownEditor(
    block: StudioBlock,
    onPatchStyle: ((BlockStyle) -> BlockStyle) -> Unit
) {
    val style = block.style
    MockupCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                MockupMono(
                    text = "TOKEN BREAKDOWN",
                    color = MaterialTheme.colorScheme.onSurface,
                    size = 7.sp,
                    tracking = 1.1.sp,
                    weight = FontWeight.Bold
                )
                MockupMono(text = "LIVE EDIT", size = 6.sp, tracking = 0.6.sp)
            }

            BenchField(
                label = "Content title",
                value = style.title,
                onValueChange = { v -> onPatchStyle { it.copy(title = v) } },
                singleLine = true,
                testTag = "bench_title_input"
            )
            BenchField(
                label = "Content body",
                value = style.body,
                onValueChange = { v -> onPatchStyle { it.copy(body = v) } },
                testTag = "bench_body_input"
            )

            MockupSection(title = "Accent colour", detail = style.accentHex.uppercase(), topPadding = 2.dp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PRESET_SWATCHES) { hex ->
                    val selected = style.accentHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape
                            )
                            .clickable { onPatchStyle { it.copy(accentHex = hex) } }
                    )
                }
            }

            MockupSection(title = "Background & ink", detail = style.bgHex.uppercase(), topPadding = 2.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                MockupPill(
                    label = "Dark surface",
                    selected = style.bgHex.equals("#18181B", true) ||
                        style.bgHex.equals("#050510", true) ||
                        style.bgHex.equals("#1C1B19", true),
                    onClick = {
                        onPatchStyle { it.copy(bgHex = "#18181B", surfaceHex = "#27272A", inkHex = "#FAFAFA") }
                    },
                    height = 26.dp,
                    fontSize = 6.4.sp
                )
                MockupPill(
                    label = "Light surface",
                    selected = style.bgHex.equals("#F4F4F5", true) || style.bgHex.equals("#FFFFFF", true),
                    onClick = {
                        onPatchStyle { it.copy(bgHex = "#F4F4F5", surfaceHex = "#FFFFFF", inkHex = "#0A0A0A") }
                    },
                    height = 26.dp,
                    fontSize = 6.4.sp
                )
            }

            MockupSection(
                title = "Typography",
                detail = "${style.font.label.uppercase()} · ${style.size} SP",
                topPadding = 2.dp
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(BlockFont.entries) { f ->
                    MockupPill(
                        label = f.label,
                        selected = style.font == f,
                        onClick = { onPatchStyle { it.copy(font = f) } },
                        height = 26.dp,
                        fontSize = 6.6.sp
                    )
                }
            }
            Slider(
                value = style.size.toFloat(),
                onValueChange = { v -> onPatchStyle { it.copy(size = v.roundToInt()) } },
                valueRange = 12f..32f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                )
            )

            MockupSection(title = "Radius", detail = "${style.radius} DP", topPadding = 0.dp)
            Slider(
                value = style.radius.toFloat(),
                onValueChange = { v -> onPatchStyle { it.copy(radius = v.roundToInt()) } },
                valueRange = 0f..32f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                )
            )

            MockupSection(title = "Shadow & poster", detail = style.shadow.label.uppercase(), topPadding = 0.dp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(BlockShadow.entries) { sh ->
                    MockupPill(
                        label = sh.label,
                        selected = style.shadow == sh,
                        onClick = { onPatchStyle { it.copy(shadow = sh) } },
                        height = 26.dp,
                        fontSize = 6.6.sp
                    )
                }
                items(listOf("" to "Flat", "aurora" to "Aurora", "mesh" to "Mesh")) { (preset, label) ->
                    MockupPill(
                        label = label,
                        selected = style.posterPreset == preset,
                        onClick = { onPatchStyle { it.copy(posterPreset = preset) } },
                        height = 26.dp,
                        fontSize = 6.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Show icon",
                    fontFamily = Jakarta,
                    fontSize = 8.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MockupSwitch(
                    checked = style.showIcon,
                    onCheckedChange = { v -> onPatchStyle { it.copy(showIcon = v) } }
                )
            }
            if (style.showIcon) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(BlockIconName.entries) { iconName ->
                        MockupPill(
                            label = iconName.label,
                            selected = style.icon == iconName,
                            onClick = {
                                onPatchStyle { it.copy(icon = iconName, iconId = iconName.webIconId()) }
                            },
                            height = 25.dp,
                            fontSize = 6.4.sp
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
