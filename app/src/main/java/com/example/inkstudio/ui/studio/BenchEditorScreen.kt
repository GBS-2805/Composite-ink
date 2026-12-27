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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
    onCopied: (String) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onResetStyle: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showPickerDialog by remember { mutableStateOf(false) }
    var pickerSearch by remember { mutableStateOf("") }
    var compareAllStages by remember { mutableStateOf(false) }
    var previewDark by remember { mutableStateOf(false) }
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
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("bench_back"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontSize = 24.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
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
            if (selectedBlock != null) {
                val isFav = selectedBlock.itemId in state.favoriteBlockIds
                IconButton(
                    onClick = { onToggleFavorite(selectedBlock.itemId) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("bench_favorite")
                ) {
                    Icon(
                        if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFav) "Remove from favorites" else "Save to favorites",
                        tint = if (isFav) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("bench_close"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Tab row: Blocks active, the other tabs open their real sheets on the board.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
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
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !selected) { onOpenSheet(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = Jakarta,
                                fontSize = 9.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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

        if (selectedBlock == null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("The bench is empty.", fontFamily = Jakarta, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                MockupMono(text = "ADD A BLOCK TO EDIT ITS TOKENS", size = 6.2.sp, tracking = 0.8.sp)
                MockupActionButton(text = "Add block", onClick = { showPickerDialog = true }, icon = Icons.Rounded.Add, height = 36.dp)
            }
        } else {
            val block = selectedBlock
            val item = state.catalogueItems.find { it.id == block.itemId }
            val frameWidth = (state.benchStageWidth ?: item?.frame ?: 320).coerceAtLeast(240)
            val title = block.style.title.ifBlank { item?.name ?: "Untitled block" }
            val previewStyle = remember(block.style, previewDark) {
                if (previewDark) {
                    block.style.copy(bgHex = "#151518", surfaceHex = "#1F2026", inkHex = "#F4F4F5")
                } else {
                    block.style.copy(bgHex = "#F7F5EF", surfaceHex = "#FFFFFF", inkHex = "#151513")
                }
            }
            val previewPaper = if (previewDark) Color(0xFF151518) else Color(0xFFF7F5EF)
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            val codeSnippet = item?.install?.takeIf { it.isNotBlank() }
                ?: item?.source?.takeIf { it.isNotBlank() }
                ?: "block ${block.id} · ${frameWidth} dp"
            val widths = listOf(null to "Auto", 375 to "375", 768 to "768", 1280 to "1280")
            val nextWidth = widths[(widths.indexOfFirst { it.first == state.benchStageWidth } + 1) % widths.size].first

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                item(key = "bench-${block.id}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Direct stage width switcher + Compare all 3 + light/dark paper toggle
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(widths) { (w, label) ->
                                val active = !compareAllStages && state.benchStageWidth == w
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            compareAllStages = false
                                            onStageWidthChange(w)
                                        }
                                        .testTag("bench_stage_${label.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
                                            .border(1.dp, if (active) Color.Transparent else MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = Mono,
                                            fontSize = 8.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            item {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clickable { compareAllStages = !compareAllStages }
                                        .testTag("bench_compare_stages"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (compareAllStages) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                            .border(1.dp, if (compareAllStages) Color.Transparent else MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Compare 3",
                                            fontFamily = Mono,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (compareAllStages) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (compareAllStages) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(375 to "PHONE", 768 to "TABLET", 1280 to "DESKTOP").forEach { (w, label) ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(108.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(previewPaper)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    ) {
                                        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            val scale = (maxWidth / w.dp).coerceAtMost(1f)
                                            EditableBlockRenderer(
                                                item = item,
                                                style = previewStyle,
                                                interactive = false,
                                                modifier = Modifier
                                                    .width(w.dp)
                                                    .graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TransformOrigin(0.5f, 0f))
                                            )
                                        }
                                        Text(
                                            text = "$label · ${w}dp",
                                            fontFamily = Mono,
                                            fontSize = 7.sp,
                                            color = if (previewDark) Color(0xFFD4D4D8) else Color(0xFF3B3833),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .background((if (previewDark) Color(0xFF27272A) else Color.White).copy(alpha = 0.88f), RoundedCornerShape(5.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            // block.html: framed bench preview first with surface polarity toggle.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(previewPaper)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            ) {
                                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    val scale = (maxWidth / frameWidth.dp).coerceAtMost(1f)
                                    EditableBlockRenderer(
                                        item = item,
                                        style = previewStyle,
                                        interactive = false,
                                        modifier = Modifier
                                            .width(frameWidth.dp)
                                            .graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TransformOrigin(0.5f, 0f))
                                    )
                                }
                                IconButton(
                                    onClick = { previewDark = !previewDark },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("bench_preview_polarity")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background((if (previewDark) Color(0xFF27272A) else Color.White).copy(alpha = 0.9f))
                                            .border(1.dp, Color(0x33141210), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (previewDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (previewDark) "Preview on light paper" else "Preview on dark paper",
                                            tint = if (previewDark) Color(0xFFFDE68A) else Color(0xFF3B3833),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .background((if (previewDark) Color(0xFF27272A) else Color.White).copy(alpha = 0.88f), RoundedCornerShape(5.dp))
                                        .border(1.dp, Color(0x2E141210), RoundedCornerShape(5.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        "$frameWidth dp",
                                        fontFamily = Mono,
                                        fontSize = 7.sp,
                                        letterSpacing = 0.4.sp,
                                        color = if (previewDark) Color(0xFFE4E4E7) else Color(0xFF3B3833)
                                    )
                                }
                            }
                        }
                        // block.html: title, real description, kind badge.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontFamily = Jakarta,
                                    fontSize = 22.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.7).sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item?.description.isNullOrBlank()) {
                                    Text(
                                        text = item?.description.orEmpty(),
                                        fontFamily = Jakarta,
                                        fontSize = 7.5.sp,
                                        lineHeight = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 3.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            MockupMono(
                                text = (item?.kind ?: "atom").uppercase(),
                                size = 5.2.sp,
                                tracking = 0.5.sp,
                                modifier = Modifier.padding(start = 8.dp, top = 3.dp)
                            )
                        }
                        // block.html: stacked underline field rows. Frame cycles the real stage widths.
                        Column(modifier = Modifier.padding(top = 2.dp)) {
                            RuleField("Brand", item?.brand?.displayName() ?: "Local")
                            RuleField("Category", item?.category ?: "Block")
                            RuleField("Kind", (item?.kind ?: "atom").uppercase())
                            RuleField("Frame", "$frameWidth dp · tap to change", onClick = { onStageWidthChange(nextWidth) })
                            RuleField("Source", item?.source?.takeIf { it.isNotBlank() } ?: "LOCAL COMPONENT")
                        }
                        // PROPS from the real block style.
                        MockupSection(title = "PROPS", detail = "4 KNOBS", topPadding = 4.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PropCard("TITLE", title, Modifier.weight(1f))
                            PropCard("SIZE", "${block.style.size}", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PropCard("RADIUS", "${block.style.radius} dp", Modifier.weight(1f))
                            PropCard("ACCENT", block.style.accentHex.uppercase(), Modifier.weight(1f), swatch = parseHexColor(block.style.accentHex))
                        }
                        // CODE: real source/install line, with Copy code.
                        MockupSection(title = "CODE", detail = "SOURCE", topPadding = 4.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(codeSnippet, fontFamily = Mono, fontSize = 6.2.sp, lineHeight = 9.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "frame $frameWidth dp · id ${item?.id ?: block.itemId}",
                                fontFamily = Mono,
                                fontSize = 5.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            MockupActionButton(
                                text = "Drop on board",
                                onClick = { onPromoteToCanvas(block) },
                                icon = Icons.Rounded.ArrowOutward,
                                modifier = Modifier.weight(1f),
                                height = 48.dp,
                                testTag = "bench_drop_canvas_${block.id}"
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .clickable {
                                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(codeSnippet))
                                        onCopied("Copied block code")
                                    }
                                    .padding(horizontal = 14.dp)
                                    .testTag("bench_copy_code"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Copy code", fontFamily = Jakarta, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        // Token editor stays below the mockup sections.
                        TokenBreakdownEditor(
                            block = block,
                            onPatchStyle = { updater -> onPatchStyle(block.id, updater) }
                        )
                        // Controls kept off the mockup's card: bench actions at the bottom.
                        MockupSection(title = "BENCH ACTIONS", detail = "${state.benchBlocks.size} BLOCK${if (state.benchBlocks.size == 1) "" else "S"}", topPadding = 4.dp)
                        if (state.benchBlocks.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                items(state.benchBlocks, key = { it.id }) { b ->
                                    val label = b.style.title.ifBlank { state.catalogueItems.find { it.id == b.itemId }?.name ?: "Block" }
                                    Box(
                                        modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MockupPill(label = label, selected = b.id == block.id, onClick = { onSelectBlock(b.id) }, height = 30.dp, fontSize = 8.sp, mono = false)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            SmallBenchAction(Icons.Rounded.ArrowUpward, "Move up") { onMoveBlock(block.id, true) }
                            SmallBenchAction(Icons.Rounded.ArrowDownward, "Move down") { onMoveBlock(block.id, false) }
                            SmallBenchAction(Icons.Rounded.ContentCopy, "Duplicate block") { onDuplicateBlock(block.id) }
                            SmallBenchAction(Icons.Rounded.RestartAlt, "Reset style") { onResetStyle(block.id) }
                            SmallBenchAction(Icons.Rounded.DeleteOutline, "Remove block") { onRemoveBlock(block.id) }
                            Spacer(Modifier.weight(1f))
                            MockupPill(
                                label = "+ Add",
                                selected = true,
                                onClick = { showPickerDialog = true },
                                height = 40.dp,
                                fontSize = 9.sp,
                                mono = false,
                                inkSelected = true,
                                testTag = "bench_add_block_button"
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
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
private fun RuleField(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .border(width = 0.dp, color = Color.Transparent)
            .padding(horizontal = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontFamily = Jakarta,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    )
}

@Composable
private fun PropCard(label: String, value: String, modifier: Modifier = Modifier, swatch: Color? = null) {
    Row(
        modifier = modifier
            .height(28.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MockupMono(text = label, size = 5.4.sp, tracking = 0.6.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (swatch != null) {
                Box(Modifier.size(10.dp).background(swatch, RoundedCornerShape(3.dp)))
            }
            Text(
                value,
                fontFamily = Jakarta,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmallBenchAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
        Icon(
            icon,
            contentDescription = description,
            modifier = Modifier.size(18.dp),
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
