package com.example.inkstudio.ui.explore

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.ExploreSource
import com.example.inkstudio.data.ExploreSources
import com.example.inkstudio.data.SavedAsset
import com.example.inkstudio.data.SavedAssetRules
import com.example.inkstudio.engine.TraceColours
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

/**
 * New Explore page (mockups e7 + e8): the CC0 image library and the Saved traced assets.
 * Saved assets appear ONLY under the Saved chip; the library grid is built from
 * `assets/explore_cc0.json` and never contains saved items.
 */
@Composable
fun ExploreScreen(
    state: StudioUiState,
    vm: StudioViewModel,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) { vm.ensureExploreLoaded() }
    val e = state.explore
    BackHandler {
        when {
            e.traceSourceId != null -> vm.closeTraceSheet()
            e.detailId != null -> vm.closeSavedAsset()
            else -> onBack()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            e.traceSourceId != null -> TraceSheet(state, vm)
            e.detailId != null -> {
                val asset = SavedAssetRules.find(state.savedAssets, e.detailId)
                if (asset != null) SavedAssetDetail(state, vm, asset) else ExploreHome(state, vm, onBack)
            }
            else -> ExploreHome(state, vm, onBack)
        }
    }
}

private fun typeChipLabel(type: String): String = when (type) {
    "Wallpaper" -> "Wallpapers"
    "Textile" -> "Textiles"
    "Print" -> "Prints"
    "Drawing" -> "Drawings"
    "Silhouette" -> "Silhouettes"
    "Poster" -> "Posters"
    "Ornament" -> "Ornaments"
    else -> type
}

@Composable
private fun ExploreHome(state: StudioUiState, vm: StudioViewModel, onBack: () -> Unit) {
    val e = state.explore
    val saved = e.onSavedChip
    val query = e.query
    val library = remember(state.exploreSources, saved, e.chip, query) {
        if (saved) emptyList() else ExploreSources.filter(state.exploreSources, e.chip.takeIf { it != "All" }, query)
    }
    val savedList = remember(state.savedAssets, saved, query) {
        if (!saved) emptyList() else {
            val q = query.trim().lowercase()
            state.savedAssets.filter { a ->
                q.isEmpty() || a.name.lowercase().contains(q) || a.sourceTitle.lowercase().contains(q) ||
                    a.collection.lowercase().contains(q)
            }
        }
    }
    val meta = if (saved) "SAVED ASSETS / READY TO USE" else "CC0 IMAGES / READY TO USE"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("explore_screen")
    ) {
        ExploreHeader(title = "Explore", meta = meta, backTag = "explore_back", onBack = onBack, testTag = "explore_header") {
            Box {
                ExploreRoundButton(
                    icon = Icons.Rounded.MoreHoriz,
                    desc = "Explore options",
                    tag = "explore_more",
                    onClick = { vm.setExploreMenu(true) }
                )
                DropdownMenu(
                    expanded = e.menuOpen,
                    onDismissRequest = { vm.setExploreMenu(false) },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("CC0 library", fontFamily = Jakarta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = { vm.setExploreChip("All") },
                        modifier = Modifier.testTag("explore_menu_library")
                    )
                    DropdownMenuItem(
                        text = { Text("Saved assets (${state.savedAssets.size})", fontFamily = Jakarta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = { vm.setExploreChip("Saved") },
                        modifier = Modifier.testTag("explore_menu_saved")
                    )
                }
            }
        }
        // Search: 48 dp tall, 14 dp radius, 1 dp hairline (mockup e7).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp)
                .heightIn(min = 48.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Box(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                if (query.isEmpty()) {
                    Text(
                        text = if (saved) "Search saved assets" else "Search CC0 images",
                        fontFamily = Jakarta,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = vm::setExploreQuery,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.fillMaxWidth().testTag("explore_search")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { vm.setExploreQuery("") },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("explore_search_clear")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // Chips: All, type chips, Saved last (mockup e7). They wrap onto a second line so the
        // Saved chip is always on screen without a hidden horizontal scroll.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            ExploreChip("All", e.chip == "All", "explore_chip_all") { vm.setExploreChip("All") }
            ExploreSources.TYPES.forEach { type ->
                ExploreChip(typeChipLabel(type), e.chip == type, "explore_chip_${type.lowercase()}") { vm.setExploreChip(type) }
            }
            ExploreChip("Saved", e.chip == "Saved", "explore_chip_saved") { vm.setExploreChip("Saved") }
        }
        val metaLine = if (saved) {
            "${state.savedAssets.size} SAVED ASSET${if (state.savedAssets.size == 1) "" else "S"} · ONLY UNDER SAVED · STORED ON THIS PHONE"
        } else {
            "${state.exploreSources.size} CC0 IMAGES · COOPER HEWITT + MET · FETCHED ON TAP"
        }
        MockupMono(
            text = metaLine,
            size = 8.sp,
            tracking = 1.1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 12.dp).testTag("explore_count_line")
        )
        if (saved) {
            if (savedList.isEmpty()) {
                ExploreEmpty(
                    title = if (state.savedAssets.isEmpty()) "No saved assets yet" else "No saved assets match",
                    body = if (state.savedAssets.isEmpty()) {
                        "Pick a CC0 image, trace it, then tap Save to Saved. Saved assets show only here."
                    } else "Try another search.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("explore_saved_grid"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(savedList, key = { it.id }) { asset ->
                        SavedCard(
                            asset = asset,
                            onOpen = { vm.openSavedAsset(asset.id) },
                            onAdd = { vm.placeSavedAssetOnCanvas(asset.id) }
                        )
                    }
                }
            }
        } else {
            if (library.isEmpty()) {
                ExploreEmpty(
                    title = if (!e.loaded) "Loading the CC0 library…" else "No CC0 images match",
                    body = "Try another search or chip.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("explore_library_grid"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(library, key = { it.id }) { source ->
                        LibraryCard(source = source, onPick = { vm.openTraceSheet(source.id) })
                    }
                }
            }
        }
        // Footer (mockup e7): "SAVED STAYS ON THIS PHONE" left, "EXPORT SVG" right.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MockupMono(
                text = if (saved) "SAVED STAYS ON THIS PHONE" else "ALL CC0 · SMITHSONIAN OPEN ACCESS + MET",
                size = 8.sp,
                tracking = 1.1.sp
            )
            if (saved && state.savedAssets.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        .clickable { vm.exportSavedAssetSvg(state.savedAssets.first().id) }
                        .testTag("explore_footer_export"),
                    contentAlignment = Alignment.Center
                ) {
                    MockupMono(text = "EXPORT SVG", size = 8.sp, tracking = 1.1.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun ExploreChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(99.dp)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(38.dp)
                .clip(shape)
                .background(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
                .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outline, shape)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExploreEmpty(title: String, body: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, fontFamily = Jakarta, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        Text(
            body,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** Outlined full-width action inside a card ("Trace image" / "+ Add to canvas"). */
@Composable
private fun CardAction(label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun LibraryCard(source: ExploreSource, onPick: () -> Unit) {
    val bmp = rememberRemoteBitmap(source.imageUrl)
    val paper = explorePaper()
    ExploreCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPick)
            .testTag("explore_card_${source.id}")
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(paper),
                contentAlignment = Alignment.Center
            ) {
                if (bmp != null) {
                    Image(bitmap = bmp, contentDescription = source.title, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                } else {
                    Text("Loading image…", fontFamily = Jakarta, fontSize = 10.5.sp, color = Color(0xFF6B675F))
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = source.displayTitle,
                    fontFamily = Jakarta,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("explore_card_title_${source.id}")
                )
                MockupMono(
                    text = "CC0 · ${source.shortCollection}",
                    size = 7.5.sp,
                    tracking = 1.0.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                MockupMono(
                    text = "${source.type.uppercase()}${if (source.date.isNotBlank()) " · ${source.date}" else ""}",
                    size = 7.5.sp,
                    tracking = 1.0.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                CardAction("Trace image", "explore_trace_${source.id}", onPick)
            }
        }
    }
}

@Composable
private fun SavedCard(asset: SavedAsset, onOpen: () -> Unit, onAdd: () -> Unit) {
    ExploreCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("saved_card_${asset.name}")
    ) {
        Column {
            VectorPreview(
                layers = asset.layers,
                gridW = asset.width,
                gridH = asset.height,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            )
            PaletteStrip(asset.palette)
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = asset.name,
                    fontFamily = Jakarta,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MockupMono(text = "CC0 · ${asset.shortCollection}", size = 7.5.sp, tracking = 1.0.sp)
                    MockupMono(text = asset.colourLabel, size = 7.5.sp, tracking = 1.0.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(10.dp))
                CardAction("+ Add to canvas", "saved_add_${asset.name}", onAdd)
            }
        }
    }
}

/** Saved asset detail (mockup e8): vector preview, palette tokens with tap-to-copy, credit, actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedAssetDetail(state: StudioUiState, vm: StudioViewModel, asset: SavedAsset) {
    val e = state.explore
    val clipboard = LocalClipboardManager.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var copied by remember(asset.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(copied) {
        if (copied != null) {
            kotlinx.coroutines.delay(2500)
            copied = null
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            // Keep the rename field and its Save button above the keyboard.
            .imePadding()
            .testTag("saved_detail")
    ) {
        ExploreHeader(
            title = "Saved asset",
            meta = "TRACED · CC0",
            backTag = "saved_detail_back",
            onBack = { vm.closeSavedAsset() },
            testTag = "saved_detail_header"
        ) {
            Box {
                ExploreRoundButton(
                    icon = Icons.Rounded.MoreHoriz,
                    desc = "Saved asset options",
                    tag = "saved_detail_more",
                    onClick = { vm.setExploreMenu(true) }
                )
                DropdownMenu(
                    expanded = e.menuOpen,
                    onDismissRequest = { vm.setExploreMenu(false) },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename", fontFamily = Jakarta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = { vm.setExploreMenu(false); vm.setSavedNameDraft(asset.name) },
                        modifier = Modifier.testTag("saved_menu_rename")
                    )
                    DropdownMenuItem(
                        text = { Text("Export SVG", fontFamily = Jakarta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = { vm.setExploreMenu(false); vm.exportSavedAssetSvg(asset.id) },
                        modifier = Modifier.testTag("saved_menu_export")
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", fontFamily = Jakarta, fontSize = 12.sp, color = ExploreAccent) },
                        onClick = { vm.deleteSavedAsset(asset.id) },
                        modifier = Modifier.testTag("saved_menu_delete")
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (e.detailNameDraft != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = e.detailNameDraft ?: "",
                            onValueChange = { vm.setSavedNameDraft(it) },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier.fillMaxWidth().testTag("saved_rename_field")
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ExploreAccent)
                            .clickable { vm.renameSavedAsset(asset.id, e.detailNameDraft ?: "") }
                            .padding(horizontal = 14.dp)
                            .testTag("saved_rename_save"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Save", fontFamily = Jakarta, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ExploreAccentInk)
                    }
                }
            }
            // Preview with the "VECTOR · N COLOURS" badge.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                val ratio = if (asset.width > 0 && asset.height > 0) {
                    (asset.width.toFloat() / asset.height.toFloat()).coerceIn(0.6f, 1.6f)
                } else 1f
                VectorPreview(
                    layers = asset.layers,
                    gridW = asset.width,
                    gridH = asset.height,
                    modifier = Modifier.fillMaxWidth().aspectRatio(ratio).testTag("saved_detail_preview")
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE6202024))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    MockupMono(
                        text = "VECTOR · ${if (asset.palette.size == 1) "1 COLOUR" else "${asset.palette.size} COLOURS"}",
                        size = 8.sp,
                        tracking = 1.0.sp,
                        color = Color(0xFFF2EEE6)
                    )
                }
            }
            Text(
                text = asset.name,
                fontFamily = Jakarta,
                fontSize = 25.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.5).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 16.dp).testTag("saved_detail_name")
            )
            // CC0 chip + collection line.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("saved_detail_cc0")
                ) {
                    MockupMono(text = "CC0", size = 8.sp, tracking = 1.0.sp, color = MaterialTheme.colorScheme.onSurface)
                }
                MockupMono(text = asset.collection.uppercase(), size = 8.5.sp, tracking = 1.1.sp)
            }
            MockupMono(
                text = if (copied != null) "COPIED $copied" else "COLOUR TOKENS · TAP TO COPY",
                size = 8.5.sp,
                tracking = 1.1.sp,
                color = if (copied != null) ExploreAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp).testTag("saved_detail_tokens_label")
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 4
            ) {
                asset.palette.forEach { hex ->
                    val bg = Color(TraceColours.rgb(hex))
                    val ink = if (TraceColours.luminance(hex) > 0.55f) Color(0xFF141416) else Color.White
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable {
                                clipboard.setText(AnnotatedString(hex))
                                copied = hex
                                android.widget.Toast.makeText(ctx, "Copied $hex", android.widget.Toast.LENGTH_SHORT).show()
                            }
                            .testTag("token_$hex"),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = hex,
                            fontFamily = Mono,
                            fontSize = 7.5.sp,
                            color = ink,
                            modifier = Modifier.padding(start = 7.dp, bottom = 6.dp)
                        )
                    }
                }
            }
            // Credit card.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("saved_detail_credit")
            ) {
                Text(
                    text = if (asset.sourceDate.isNotBlank()) "${asset.sourceTitle}, ${asset.sourceDate}" else asset.sourceTitle.ifBlank { asset.name },
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = asset.collectionLine,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp)
                )
                MockupMono(
                    text = "TRACED FROM THE MUSEUM PHOTO · ${String.format(java.util.Locale.US, "%,d", asset.pointCount)} POINTS · ${asset.modeLabel}",
                    size = 7.5.sp,
                    tracking = 1.0.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .sizeIn(minWidth = 48.dp, minHeight = 36.dp)
                        .clickable { vm.openMuseumRecord(asset.recordUrl) }
                        .testTag("saved_detail_record"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Museum record",
                        fontFamily = Jakarta,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                    )
                    Icon(Icons.Rounded.ArrowOutward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                }
            }
            // Actions: Add to canvas (accent) + Export SVG (outline).
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ExploreAccent)
                        .clickable { vm.placeSavedAssetOnCanvas(asset.id) }
                        .testTag("saved_detail_add"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Add to canvas", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ExploreAccentInk)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .clickable { vm.exportSavedAssetSvg(asset.id) }
                        .testTag("saved_detail_export"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Export SVG", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(
                text = "Tap a colour to copy its hex. Export keeps paths, fills and holes.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            MockupMono(
                text = asset.engine.uppercase(),
                size = 7.5.sp,
                tracking = 1.0.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp).testTag("saved_detail_engine"),
                maxLines = 2
            )
        }
    }
}
