package com.example.inkstudio.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.viewmodel.StudioUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogueScreen(
    state: StudioUiState,
    onSearchChange: (String) -> Unit,
    onBrandSelect: (BrandId?) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onEditInBench: (CatalogueItem) -> Unit,
    onDropToCanvas: (CatalogueItem) -> Unit,
    onCopiedInstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var inspectingItem by remember { mutableStateOf<CatalogueItem?>(null) }
    var categoriesExpanded by remember { mutableStateOf(false) }

    val filtered = remember(state.catalogueItems, state.catalogueSearch, state.catalogueBrandFilter, state.catalogueCategoryFilter) {
        val q = state.catalogueSearch.trim().lowercase()
        state.catalogueItems.filter { item ->
            val brandOk = state.catalogueBrandFilter == null || item.brand == state.catalogueBrandFilter
            val catOk = state.catalogueCategoryFilter == null || item.category == state.catalogueCategoryFilter
            val queryOk = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.id.lowercase().contains(q)
            brandOk && catOk && queryOk
        }
    }

    val categories = remember(state.catalogueItems, state.catalogueBrandFilter) {
        state.catalogueItems
            .asSequence()
            .filter { state.catalogueBrandFilter == null || it.brand == state.catalogueBrandFilter }
            .map { it.category }
            .distinct()
            .sorted()
            .toList()
    }

    val brandCounts = remember(state.catalogueItems) {
        BrandId.entries.associateWith { b -> state.catalogueItems.count { it.brand == b } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 72.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 900.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = state.catalogueSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search ${state.catalogueItems.size} editable blocks...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (state.catalogueSearch.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalogue_search_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = state.catalogueBrandFilter == null,
                    onClick = { onBrandSelect(null) },
                    label = { Text("All (${state.catalogueItems.size})") },
                    modifier = Modifier.testTag("brand_filter_all")
                )
                BrandId.entries.forEach { brand ->
                    val count = brandCounts[brand] ?: 0
                    FilterChip(
                        selected = state.catalogueBrandFilter == brand,
                        onClick = { onBrandSelect(if (state.catalogueBrandFilter == brand) null else brand) },
                        label = { Text("${brand.displayName()} ($count)") },
                        modifier = Modifier.testTag("brand_filter_${brand.name}")
                    )
                }
            }

            if (categories.isNotEmpty()) {
                // Keep the category chips behind one toggle so 28 categories do
                // not push the block list below the fold on a 393 dp phone.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = state.catalogueCategoryFilter == null,
                        onClick = { onCategorySelect(null) },
                        label = { Text("All Categories") }
                    )
                    val selectedCategory = state.catalogueCategoryFilter
                    if (selectedCategory != null) {
                        FilterChip(
                            selected = true,
                            onClick = { onCategorySelect(null) },
                            label = { Text(selectedCategory) }
                        )
                    }
                    FilterChip(
                        selected = categoriesExpanded,
                        onClick = { categoriesExpanded = !categoriesExpanded },
                        label = { Text(if (categoriesExpanded) "Hide categories" else "Filter (${categories.size})") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
                if (categoriesExpanded) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = state.catalogueCategoryFilter == cat,
                                onClick = {
                                    onCategorySelect(if (state.catalogueCategoryFilter == cat) null else cat)
                                    categoriesExpanded = false
                                },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                val defaultStyle = remember(item.id) { CatalogueRepository.defaultStyleFor(item) }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.brand.displayName()} · ${item.category} · ${item.kind.uppercase()}",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { inspectingItem = item },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = "Inspect block metadata")
                            }
                        }

                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Fit wide block stages to the card on a phone instead of
                        // cropping their headline behind a nested horizontal scroll.
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        ) {
                            val stageW = (item.frame ?: 320).coerceIn(280, 480)
                            val previewWidth = minOf(stageW.dp, maxWidth - 20.dp).coerceAtLeast(240.dp)
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EditableBlockRenderer(
                                    item = item,
                                    style = defaultStyle,
                                    interactive = true,
                                    modifier = Modifier.width(previewWidth)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onEditInBench(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("catalogue_edit_bench_${item.id}")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit in Bench", maxLines = 1)
                            }
                            Button(
                                onClick = { onDropToCanvas(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("catalogue_drop_canvas_${item.id}")
                            ) {
                                Icon(Icons.Rounded.AddToQueue, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("To Canvas", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { inspectingItem = null },
            title = { Text(item.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${item.brand.displayName()} · ${item.category}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text(item.description, fontSize = 13.sp)
                    if (item.source.isNotBlank()) {
                        Text("Source: ${item.source}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    if (item.deps.isNotEmpty()) {
                        Text("Deps: ${item.deps.joinToString(", ")}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    if (item.install.isNotBlank()) {
                        Text(item.install, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(item.install))
                        onCopiedInstall("Copied install command")
                        inspectingItem = null
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Install")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectingItem = null }) { Text("Close") }
            }
        )
    }
}
