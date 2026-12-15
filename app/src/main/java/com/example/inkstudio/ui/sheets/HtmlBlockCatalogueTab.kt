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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState

/**
 * Kits tab, built from the web `StudioSheet.tsx` beUI / blocks.so sections and the
 * `.native-kits` rules in `src/ink/ink.css`: brand row, "Block Kit // brand" head,
 * family pills, tagline, two-column bench cards with the source badge and meta.
 * Every card is a bundled real page; tapping it drops that page as a live block.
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
    val pal = kitsPalette(state.themeDark)

    LaunchedEffect(brandRecords) {
        brandRecords.take(10).forEach { rec -> BlockPreviewStore.ensure(context, rec) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Brand row: .k-brand pills (active cobalt per ink.css --k-accent).
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 15.dp)
                .testTag("catalogue_brand_row"),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                BrandPill("beUI", source == "beui", pal, "catalogue_source_beui") { source = "beui" }
            }
            item {
                BrandPill("Blocks.so", source == "blocksso", pal, "catalogue_source_blocksso") { source = "blocksso" }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Block Kit // " + if (source == "blocksso") "blocks.so" else "beUI",
                fontFamily = Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                color = pal.inkMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (source == "blocksso") "blocks.so" else "beui.dev",
                fontFamily = Mono,
                fontSize = 8.5.sp,
                color = pal.inkMuted,
                maxLines = 1
            )
        }

        // Family pills with real counts, in the web order (biggest first).
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .testTag("html_block_category_row"),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(families, key = { it.first }) { (cat, count) ->
                val selected = family == cat
                val shape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(shape)
                        .background(if (selected) pal.lav else pal.surface)
                        .border(1.dp, if (selected) pal.lav else pal.lineStrong, shape)
                        .clickable { family = cat }
                        .padding(horizontal = 10.dp)
                        .testTag("html_block_category_$cat"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (cat == "all") "All $count" else "${cat.replace('-', ' ')} $count",
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFF18181B) else pal.ink2,
                        maxLines = 1
                    )
                }
            }
        }

        Text(
            text = "${brandRecords.size} components · MIT · animated React, live on the board, atoms editable",
            fontFamily = Mono,
            fontSize = 8.5.sp,
            color = pal.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp)
                .testTag("html_block_grid"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visible, key = { it.id }) { record ->
                HtmlBlockCard(
                    record = record,
                    preview = previewImages[record.id],
                    pal = pal,
                    onDrop = onDrop
                )
            }
        }
    }
}

private data class KitsPalette(
    val ink: Color,
    val ink2: Color,
    val inkMuted: Color,
    val line: Color,
    val lineStrong: Color,
    val surface: Color,
    val surface2: Color,
    val lav: Color,
    val cobalt: Color,
    val cobaltInk: Color
)

private fun kitsPalette(dark: Boolean): KitsPalette = if (dark) {
    KitsPalette(
        ink = Color(0xFFF2EEE6),
        ink2 = Color(0xFFD3D3D6),
        inkMuted = Color(0xFF8E8A93),
        line = Color(0x21F2EEE6),
        lineStrong = Color(0x2EFFFFFF),
        surface = Color(0xFF17181B),
        surface2 = Color(0xFF1E2024),
        lav = Color(0xFFE2B6F6),
        cobalt = Color(0xFF3466E8),
        cobaltInk = Color(0xFFF7F4FF)
    )
} else {
    KitsPalette(
        ink = Color(0xFF121211),
        ink2 = Color(0xFF3F3B36),
        inkMuted = Color(0xFF726E67),
        line = Color(0x24121211),
        lineStrong = Color(0x3D121211),
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFF3F3F3),
        lav = Color(0xFFB583CE),
        cobalt = Color(0xFF2457D6),
        cobaltInk = Color(0xFFF7F4FF)
    )
}

@Composable
private fun BrandPill(label: String, selected: Boolean, pal: KitsPalette, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .background(if (selected) pal.cobalt else pal.surface)
            .border(1.dp, if (selected) Color.Transparent else pal.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) pal.cobaltInk else pal.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun HtmlBlockCard(
    record: HtmlBlockRecord,
    preview: ImageBitmap?,
    pal: KitsPalette,
    onDrop: (HtmlBlockRecord) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(record.id) {
        BlockPreviewStore.ensure(context, record)
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.line, shape)
            .clickable { onDrop(record) }
            .testTag("html_block_card_${record.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                .height(86.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, Color(0x0D000000), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = "${record.name} real block preview",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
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
                        fontFamily = Mono,
                        fontSize = 7.5.sp,
                        lineHeight = 9.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }
            val badgeShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(badgeShape)
                    .background(pal.surface2.copy(alpha = 0.92f))
                    .border(1.dp, pal.lineStrong, badgeShape)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = record.brandLabel,
                    fontFamily = Mono,
                    fontSize = 6.5.sp,
                    lineHeight = 8.sp,
                    color = pal.ink,
                    maxLines = 1
                )
            }
        }
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = record.name,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = record.category.replace('-', ' '),
                    fontFamily = Mono,
                    fontSize = 6.8.sp,
                    lineHeight = 9.sp,
                    color = pal.ink,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = record.description.ifBlank { record.category.replace('-', ' ') },
                fontFamily = Jakarta,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                color = pal.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
