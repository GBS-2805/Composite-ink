package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.viewmodel.StudioUiState

/**
 * Real beUI / blocks.so catalogue. Every card is a bundled real page. Its preview is drawn
 * by the offscreen renderer (BlockPreviewEngine) and cached as a picture; tapping a card
 * drops that same page as a live HTML block.
 */
@Composable
fun HtmlBlockCatalogueTab(
    state: StudioUiState,
    initialBrand: String,
    onDrop: (HtmlBlockRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val records = if (state.htmlBlocks.isNotEmpty()) state.htmlBlocks else HtmlBlockCatalogue.load(context)
    var source by remember(initialBrand) { mutableStateOf(initialBrand) }
    var family by remember(source) { mutableStateOf("all") }
    val brandRecords = remember(records, source) { records.filter { it.brand == source } }
    val families = remember(brandRecords) {
        val counts = brandRecords.groupingBy { it.category }.eachCount()
        listOf("all" to brandRecords.size) +
            counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .map { it.key to it.value }
    }
    val visible = remember(brandRecords, family) {
        if (family == "all") brandRecords else brandRecords.filter { it.category == family }
    }
    val previewImages = BlockPreviewStore.images
    val beuiCount = remember(records) { records.count { it.brand == "beui" } }
    val blockssoCount = remember(records) { records.count { it.brand == "blocksso" } }

    LaunchedEffect(brandRecords) {
        // Warm the first screen so real previews appear quickly when the grid opens.
        brandRecords.take(10).forEach { rec -> BlockPreviewStore.ensure(context, rec) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SourcePill(
                label = "beUI $beuiCount",
                selected = source == "beui",
                tag = "catalogue_source_beui"
            ) { source = "beui" }
            SourcePill(
                label = "Blocks.so $blockssoCount",
                selected = source == "blocksso",
                tag = "catalogue_source_blocksso"
            ) { source = "blocksso" }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${visible.size} pages",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("html_block_category_row"),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(families, key = { it.first }) { (cat, count) ->
                val selected = family == cat
                val shape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(shape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape
                        )
                        .clickable { family = cat }
                        .padding(horizontal = 9.dp)
                        .testTag("html_block_category_$cat"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (cat == "all") "All $count" else "${cat.replace('-', ' ')} $count",
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp)
                .testTag("html_block_grid"),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 0.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it.id }) { record ->
                HtmlBlockCard(
                    record = record,
                    preview = previewImages[record.id],
                    onDrop = onDrop
                )
            }
        }
    }
}

@Composable
private fun SourcePill(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun HtmlBlockCard(
    record: HtmlBlockRecord,
    preview: ImageBitmap?,
    onDrop: (HtmlBlockRecord) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(record.id) {
        BlockPreviewStore.ensure(context, record)
    }
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f), shape)
            .clickable { onDrop(record) }
            .testTag("html_block_card_${record.id}")
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = "${record.name} real block preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("block_preview_${record.id}")
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Rendering real block…",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 7.5.sp,
                        lineHeight = 9.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }
        }
        Text(
            text = record.name,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = record.category.replace('-', ' '),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = record.brandLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}
