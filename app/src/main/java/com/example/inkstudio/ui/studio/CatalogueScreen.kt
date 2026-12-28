package com.example.inkstudio.ui.studio

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.PhotoBenchPaper
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.min

/**
 * Rebuilt from `public/mockups/native/kits.html`.
 *
 * Order: brand strip, BLOCK KIT // brand + count, search, source pills,
 * family pills with real counts, count line, two-column card grid.
 * A card tap drops the block on the board; a long press opens the bench.
 * The small info mark keeps source/install available.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogueScreen(
    state: StudioUiState,
    onSearchChange: (String) -> Unit,
    onBrandSelect: (BrandId?) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onEditInBench: (CatalogueItem) -> Unit,
    onInspect: (CatalogueItem) -> Unit,
    onDropToCanvas: (CatalogueItem) -> Unit,
    onCopiedInstall: (String) -> Unit,
    onBack: () -> Unit = {},
    onOpenSheet: (SheetTab) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onRecordRecent: (String) -> Unit = {},
    pageTitle: String = "Kits",
    pageMeta: String = "ASSETS / BLOCK KITS",
    activeTab: SheetTab = SheetTab.KITS,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var collectionFilter by remember { mutableStateOf<String?>(null) } // null | "saved" | "recent"

    val filtered = remember(
        state.catalogueItems,
        state.catalogueSearch,
        state.catalogueBrandFilter,
        state.catalogueCategoryFilter,
        collectionFilter,
        state.favoriteBlockIds,
        state.recentBlockIds
    ) {
        val q = state.catalogueSearch.trim().lowercase()
        val base = when (collectionFilter) {
            "saved" -> {
                val favSet = state.favoriteBlockIds.toSet()
                state.catalogueItems.filter { it.id in favSet }
            }
            "recent" -> {
                val order = state.recentBlockIds.withIndex().associate { it.value to it.index }
                state.catalogueItems.filter { it.id in order }.sortedBy { order[it.id] ?: Int.MAX_VALUE }
            }
            else -> state.catalogueItems
        }
        base.filter { item ->
            val brandOk = collectionFilter != null || state.catalogueBrandFilter == null || item.brand == state.catalogueBrandFilter
            val catOk = state.catalogueCategoryFilter == null || item.category == state.catalogueCategoryFilter
            val queryOk = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.id.lowercase().contains(q)
            brandOk && catOk && queryOk
        }
    }

    val brandCounts = remember(state.catalogueItems) {
        BrandId.entries.associateWith { b -> state.catalogueItems.count { it.brand == b } }
    }

    // Family counts come from the JSON catalogue, never from the mockup numbers.
    val familyCounts = remember(state.catalogueItems, state.catalogueBrandFilter) {
        state.catalogueItems
            .asSequence()
            .filter { state.catalogueBrandFilter == null || it.brand == state.catalogueBrandFilter }
            .groupingBy { it.category }
            .eachCount()
            .toList()
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
    }

    val darkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val benchPaper = if (darkSurface) PhotoBenchPaper else Color.White
    val brandName = state.catalogueBrandFilter?.displayName() ?: "Ink Studio"
    val sources = filtered.map { it.brand }.distinct().size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // kits.html: 56 dp top bar with back circle, "Kits" + mono meta, close circle.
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
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("catalogue_back"),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pageTitle,
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                MockupMono(
                    text = pageMeta,
                    size = 6.4.sp,
                    tracking = 1.0.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onBack)
                    .testTag("catalogue_close"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(99.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = "close",
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Tab row: Kits active, the other tabs open their real sheets.
        // The row wraps onto a second line instead of cutting the last tab at the edge.
        val tabs = if (activeTab == SheetTab.BLOCKS) {
            listOf<Pair<String, SheetTab?>>(
                "Import" to SheetTab.IMPORT,
                "Board" to null,
                "Shapes" to SheetTab.SHAPES,
                "Kits" to SheetTab.KITS,
                "Blocks" to SheetTab.BLOCKS,
                "Images" to SheetTab.IMAGES,
                "Motion" to SheetTab.MOTION
            )
        } else {
            listOf<Pair<String, SheetTab?>>(
                "Import" to SheetTab.IMPORT,
                "Board" to null,
                "Shapes" to SheetTab.SHAPES,
                "Kits" to SheetTab.KITS,
                "Images" to SheetTab.IMAGES,
                "Icons" to SheetTab.ICONS,
                "Plug-ins" to SheetTab.FIGMA,
                "Motion" to SheetTab.MOTION
            )
        }
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            tabs.forEach { (label, tab) ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clickable(enabled = !selected) { if (tab == null) onBack() else onOpenSheet(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .padding(horizontal = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = Jakarta,
                            fontSize = 8.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 15.dp)
        ) {
            // Brand + Saved/Recent quick collection strip.
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(end = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Box(modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        MockupPill(
                            label = "Ink Studio",
                            selected = collectionFilter == null && state.catalogueBrandFilter == null,
                            onClick = { collectionFilter = null; onBrandSelect(null) },
                            height = 32.dp,
                            fontSize = 9.sp,
                            mono = false,
                            cobaltSelected = true,
                            testTag = "brand_filter_all"
                        )
                    }
                }
                item {
                    Box(modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        MockupPill(
                            label = "Saved ${state.favoriteBlockIds.size}",
                            selected = collectionFilter == "saved",
                            onClick = { collectionFilter = if (collectionFilter == "saved") null else "saved" },
                            height = 32.dp,
                            fontSize = 9.sp,
                            mono = false,
                            cobaltSelected = true,
                            testTag = "catalogue_filter_saved"
                        )
                    }
                }
                item {
                    Box(modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        MockupPill(
                            label = "Recent ${state.recentBlockIds.size}",
                            selected = collectionFilter == "recent",
                            onClick = { collectionFilter = if (collectionFilter == "recent") null else "recent" },
                            height = 32.dp,
                            fontSize = 9.sp,
                            mono = false,
                            cobaltSelected = true,
                            testTag = "catalogue_filter_recent"
                        )
                    }
                }
                items(BrandId.entries) { brand ->
                    Box(modifier = Modifier.minimumInteractiveComponentSize().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                        MockupPill(
                            label = brand.displayName(),
                            selected = collectionFilter == null && state.catalogueBrandFilter == brand,
                            onClick = {
                                collectionFilter = null
                                onBrandSelect(if (state.catalogueBrandFilter == brand) null else brand)
                            },
                            height = 32.dp,
                            fontSize = 9.sp,
                            mono = false,
                            cobaltSelected = true,
                            testTag = "brand_strip_${brand.name}"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                MockupMono(
                    text = "BLOCK KIT // ${brandName.uppercase()}",
                    color = MaterialTheme.colorScheme.onSurface,
                    size = 6.8.sp,
                    tracking = 1.1.sp,
                    weight = FontWeight.Bold
                )
                MockupMono(
                    text = "${filtered.size} / ${state.catalogueItems.size}",
                    size = 6.2.sp,
                    tracking = 0.6.sp
                )
            }

            // Search: 48 dp accessible height, 11 dp radius, 1 dp hairline.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(min = 48.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(11.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(
                    name = "search",
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                ) {
                    if (state.catalogueSearch.isEmpty()) {
                        Text(
                            text = "Search blocks",
                            fontFamily = Jakarta,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = state.catalogueSearch,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = Jakarta,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalogue_search_input")
                    )
                }
                if (state.catalogueSearch.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        DottedIcon(
                            name = "close",
                            contentDescription = "Clear search",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    MockupMono(
                        text = "${state.catalogueItems.size}",
                        size = 7.sp,
                        tracking = 0.5.sp,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                }
            }

            // Source pills, with counts from the loaded catalogue.
            LazyRow(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(end = 24.dp)
            ) {
                item {
                    MockupPill(
                        label = "All ${state.catalogueItems.size}",
                        selected = state.catalogueBrandFilter == null,
                        onClick = { onBrandSelect(null) },
                        height = 28.dp,
                        fontSize = 6.6.sp,
                        inkSelected = true,
                        testTag = "brand_filter_all_pill"
                    )
                }
                items(BrandId.entries) { brand ->
                    MockupPill(
                        label = "${brand.displayName()} ${brandCounts[brand] ?: 0}",
                        selected = state.catalogueBrandFilter == brand,
                        onClick = {
                            onBrandSelect(if (state.catalogueBrandFilter == brand) null else brand)
                        },
                        height = 28.dp,
                        fontSize = 6.6.sp,
                        inkSelected = true,
                        testTag = "brand_filter_${brand.name}"
                    )
                }
            }

            // Family pills, with real counts, one scrollable row.
            LazyRow(
                modifier = Modifier.padding(top = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(end = 24.dp)
            ) {
                item {
                    MockupPill(
                        label = "All",
                        selected = state.catalogueCategoryFilter == null,
                        onClick = { onCategorySelect(null) },
                        height = 25.dp,
                        fontSize = 6.2.sp,
                        inkSelected = true
                    )
                }
                items(familyCounts, key = { it.first }) { (category, count) ->
                    MockupPill(
                        label = "$category $count",
                        selected = state.catalogueCategoryFilter == category,
                        onClick = {
                            onCategorySelect(if (state.catalogueCategoryFilter == category) null else category)
                        },
                        height = 25.dp,
                        fontSize = 6.2.sp,
                        inkSelected = true
                    )
                }
            }

            MockupMono(
                text = "${filtered.size} blocks · $sources ecosystem${if (sources == 1) "" else "s"} · tap a card to drop it",
                size = 6.1.sp,
                tracking = 0.25.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MockupMono(text = "NO BLOCKS MATCH", size = 8.sp, tracking = 1.2.sp, weight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                MockupPill(
                    label = "Clear filters",
                    selected = true,
                    onClick = {
                        collectionFilter = null
                        onSearchChange("")
                        onBrandSelect(null)
                        onCategorySelect(null)
                    },
                    height = 48.dp,
                    fontSize = 10.sp,
                    inkSelected = true
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 9.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val defaultStyle = remember(item.id) { CatalogueRepository.defaultStyleFor(item) }
                    val previewStyle = remember(defaultStyle) {
                        defaultStyle.copy(bgHex = "#F7F5EF", surfaceHex = "#FFFFFF", inkHex = "#151513")
                    }
                    val isFav = item.id in state.favoriteBlockIds
                    CatalogueCard(
                        item = item,
                        style = previewStyle,
                        benchPaper = benchPaper,
                        isFavorite = isFav,
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onDrop = {
                            onRecordRecent(item.id)
                            onDropToCanvas(item)
                        },
                        onEdit = {
                            onRecordRecent(item.id)
                            onEditInBench(item)
                        },
                        onInspect = {
                            onRecordRecent(item.id)
                            onInspect(item)
                        }
                    )
                }
            }
        }
        // kits.html footer: real catalogue count at left, drop hint at right.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sourceTotal = remember(state.catalogueItems) { state.catalogueItems.map { it.brand }.distinct().size }
            MockupMono(
                text = "${state.catalogueItems.size} BLOCKS / $sourceTotal SOURCES",
                size = 6.0.sp,
                tracking = 0.7.sp
            )
            MockupMono(
                text = "HIT · TAP TO DROP",
                size = 6.0.sp,
                tracking = 0.7.sp
            )
        }
    }

}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CatalogueCard(
    item: CatalogueItem,
    style: com.example.inkstudio.model.BlockStyle,
    benchPaper: Color,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onDrop: () -> Unit,
    onEdit: () -> Unit,
    onInspect: () -> Unit = onEdit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onDrop, onLongClick = onInspect)
            .testTag("catalogue_drop_canvas_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                .height(94.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(benchPaper)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val blockWidth = 320.dp
                val widthPx = with(density) { blockWidth.toPx() }
                val targetHeightPx = with(density) { 94.dp.toPx() }
                var contentHeightPx by remember(item.id) { mutableStateOf(0) }
                val fitWidth = constraints.maxWidth.toFloat() / widthPx
                val fitHeight = if (contentHeightPx > 0) targetHeightPx / contentHeightPx else 1f
                val scale = min(fitWidth, fitHeight).coerceAtMost(1f)
                EditableBlockRenderer(
                    item = item,
                    style = style,
                    interactive = false,
                    modifier = Modifier
                        .width(blockWidth)
                        .onSizeChanged { contentHeightPx = it.height }
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        )
                )
            }
            // Favorite star toggle (48dp touch target)
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("catalogue_fav_${item.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0x99121214)),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = "star",
                        contentDescription = if (isFavorite) "Remove ${item.name} from favorites" else "Save ${item.name} to favorites",
                        tint = if (isFavorite) Color(0xFFF59E0B) else Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            // Quick Edit in Bench action (48dp touch target)
            IconButton(
                onClick = onEdit,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("catalogue_bench_${item.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0x99121214)),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = "gear",
                        contentDescription = "Edit ${item.name} in Bench",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(start = 7.dp, end = 7.dp, top = 5.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = item.name,
                    fontFamily = Jakarta,
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                MockupMono(
                    text = item.kind.uppercase(),
                    size = 5.2.sp,
                    tracking = 0.5.sp,
                    modifier = Modifier.padding(start = 3.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = item.category,
                    fontFamily = Jakarta,
                    fontSize = 7.2.sp,
                    lineHeight = 8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                MockupMono(
                    text = item.brand.displayName(),
                    size = 5.2.sp,
                    tracking = 0.4.sp,
                    modifier = Modifier.padding(start = 3.dp)
                )
            }
        }
    }
}
