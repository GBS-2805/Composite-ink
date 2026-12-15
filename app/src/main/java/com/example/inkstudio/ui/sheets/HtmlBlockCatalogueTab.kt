package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsCard
import com.example.inkstudio.data.KitsCatalogue
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val KIT_BRANDS = listOf(
    "motionlab" to "Motion Lab",
    "bencho" to "Bencho",
    "reactbits" to "Reactbits",
    "blocksso" to "Blocks.so",
    "beui" to "beUI"
)

private val BU_FAMS = listOf(
    "components" to "Components",
    "blocks" to "Blocks",
    "charts" to "Charts",
    "agents" to "Agents",
    "micro" to "Micro"
)

private val BS_FAMS = listOf(
    "ai" to "AI",
    "chat" to "Chat",
    "command-menu" to "Command",
    "dashboard" to "Dashboard",
    "dialog" to "Dialog",
    "file-upload" to "File upload",
    "form-layout" to "Forms",
    "grid-list" to "Grid lists",
    "login" to "Login",
    "onboarding" to "Onboarding",
    "sidebar" to "Sidebar",
    "stats" to "Stats",
    "table" to "Tables"
)

private val KIT_PURPOSES = listOf(
    "sections" to "Sections",
    "textfx" to "Text effects",
    "backgrounds" to "Backgrounds",
    "inputs" to "Inputs",
    "feedback" to "Feedback",
    "navigation" to "Navigation",
    "ambient" to "Ambient"
)

/**
 * Kits tab, built from the web `StudioSheet.tsx` sections and `.native-kits`
 * rules: all five sources, the web's own order, family pills and counts, and
 * two-column cards with the web's real preview images for all 584 entries.
 */
@Composable
fun HtmlBlockCatalogueTab(
    state: StudioUiState,
    initialBrand: String,
    onDrop: (HtmlBlockRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var source by remember(initialBrand) { mutableStateOf(initialBrand) }
    val pal = kitsPalette(state.themeDark)
    var detail by remember { mutableStateOf<KitsCard?>(null) }
    val openCard: (KitsCard) -> Unit = { detail = it }

    val motionLab = remember { KitsCatalogue.motionLab(context) }
    val beui = remember { KitsCatalogue.curatedSource(context, "beui") }
    val blocksso = remember { KitsCatalogue.curatedSource(context, "blocksso") }
    val reactbits = remember { KitsCatalogue.curatedSource(context, "reactbits") }
    val bencho = remember { KitsCatalogue.benchoShelf(context) }

    if (detail != null) {
        KitsDetailPanel(
            card = detail!!,
            pal = pal,
            onBack = { detail = null },
            onDrop = { record -> detail = null; onDrop(record) }
        )
        return
    }
    Column(modifier = modifier.fillMaxSize()) {
        // Brand row: .k-brand pills. Web has five labels, in this order.
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 15.dp)
                .testTag("catalogue_brand_row"),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(KIT_BRANDS, key = { it.first }) { (bid, label) ->
                BrandPill(
                    label = label,
                    selected = source == bid,
                    pal = pal,
                    tag = "catalogue_source_$bid"
                ) { source = bid }
            }
        }

        when (source) {
            "motionlab" -> MotionLabSection(motionLab, pal, openCard)
            "bencho" -> ShelfSection(
                cards = bencho,
                headline = "Block Kit // bencho",
                site = "bencho.dev",
                tagline = "260 bencho · 30 sounds · MIT · props are the knobs",
                initialShelf = "inputs",
                tagPrefix = "bencho",
                pal = pal,
                onCard = openCard
            )
            "reactbits" -> ShelfSection(
                cards = reactbits,
                headline = "Block Kit // reactbits",
                site = "reactbits.dev",
                tagline = "16 reactbits · MIT · Commons Clause · props are the knobs",
                initialShelf = "textfx",
                tagPrefix = "reactbits",
                pal = pal,
                onCard = openCard
            )
            "blocksso" -> FamilySection(
                cards = blocksso,
                families = BS_FAMS,
                headline = "Block Kit // blocks.so",
                site = "blocks.so",
                tagline = "81 blocks · MIT · full sections, live on the board, atoms editable",
                tagPrefix = "blocksso",
                pal = pal,
                onCard = openCard
            )
            else -> FamilySection(
                cards = beui,
                families = BU_FAMS,
                headline = "Block Kit // beUI",
                site = "beui.dev",
                tagline = "136 components · MIT · animated React, live on the board, atoms editable",
                tagPrefix = "beui",
                pal = pal,
                onCard = openCard
            )
        }
    }
}

@Composable
private fun MotionLabSection(
    all: List<KitsCard>,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit
) {
    var brand by remember { mutableStateOf("all") }
    var family by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }

    val brandItems = remember(all, brand) {
        if (brand == "all") all else all.filter { it.record.brand == brand }
    }
    val families = remember(brandItems) {
        val counts = brandItems.groupingBy { it.category }.eachCount()
        counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(12)
    }
    val visible = remember(brandItems, family, query) {
        val q = query.trim().lowercase()
        brandItems.filter { card ->
            (family == "all" || card.category == family) &&
                (q.isEmpty() || card.name.lowercase().contains(q) ||
                    card.category.lowercase().contains(q) ||
                    card.description.lowercase().contains(q))
        }
    }

    Column(Modifier.fillMaxSize()) {
        SectionHead("Block Kit // motion lab", "${visible.size} / ${all.size}", pal)
        SearchField(query, { query = it }, "${all.size}", pal)
        PillRow(Modifier.padding(top = 8.dp), tag = "motionlab_brand_row") {
            item { SmallPill("All", brand == "all", pal, "motionlab_brand_all") { brand = "all" } }
            items(listOf("beui" to "beUI", "reactbits" to "React Bits", "blocksso" to "blocks.so", "bencho" to "Bencho")) { (bid, label) ->
                SmallPill(label, brand == bid, pal, "motionlab_brand_$bid") { brand = bid }
            }
        }
        PillRow(Modifier.padding(top = 6.dp), tag = "motionlab_family_row") {
            item { SmallPill("All", family == "all", pal, "motionlab_family_all") { family = "all" } }
            items(families, key = { it.key }) { entry ->
                SmallPill("${entry.key} ${entry.value}", family == entry.key, pal, "motionlab_family_${entry.key}") {
                    family = entry.key
                }
            }
        }
        Tagline("584 blocks · four ecosystems · tap a card to drop it", pal)
        CardGrid(visible, pal, "motionlab_grid", onCard)
    }
}

@Composable
private fun ShelfSection(
    cards: List<KitsCard>,
    headline: String,
    site: String,
    tagline: String,
    initialShelf: String,
    tagPrefix: String,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit
) {
    var shelf by remember { mutableStateOf(initialShelf) }
    var screen by remember { mutableStateOf("all") }
    val shelves = remember(cards) {
        KIT_PURPOSES.map { (pid, label) -> Triple(pid, label, cards.count { it.purpose == pid }) }
            .filter { it.third > 0 }
    }
    val visible = remember(cards, shelf, screen) {
        cards.filter { card ->
            card.purpose == shelf && (screen == "all" || card.screens.contains(screen))
        }
    }
    Column(Modifier.fillMaxSize()) {
        SectionHead(headline, site, pal)
        PillRow(Modifier.padding(top = 8.dp), tag = "${tagPrefix}_purpose_row") {
            items(shelves, key = { it.first }) { (pid, label, count) ->
                SmallPill("$label $count", shelf == pid, pal, "${tagPrefix}_purpose_$pid") { shelf = pid }
            }
        }
        PillRow(Modifier.padding(top = 6.dp), tag = "${tagPrefix}_screen_row") {
            items(listOf("all" to "All", "touch" to "touch", "hover" to "hover-only", "self" to "self-running")) { (sid, label) ->
                ScreenPill(label, screen == sid, pal, "${tagPrefix}_screen_$sid") { screen = sid }
            }
        }
        Tagline(tagline, pal)
        CardGrid(visible, pal, "${tagPrefix}_grid", onCard)
    }
}

@Composable
private fun FamilySection(
    cards: List<KitsCard>,
    families: List<Pair<String, String>>,
    headline: String,
    site: String,
    tagline: String,
    tagPrefix: String,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit
) {
    var family by remember { mutableStateOf("all") }
    val pills = remember(cards, families) {
        families.mapNotNull { (fid, label) ->
            val n = cards.count { it.category == fid }
            if (n == 0) null else Triple(fid, label, n)
        }
    }
    val visible = remember(cards, family) {
        if (family == "all") cards else cards.filter { it.category == family }
    }
    Column(Modifier.fillMaxSize()) {
        SectionHead(headline, site, pal)
        PillRow(Modifier.padding(top = 8.dp), tag = "${tagPrefix}_family_row") {
            items(pills, key = { it.first }) { (fid, label, count) ->
                SmallPill("$label $count", family == fid, pal, "${tagPrefix}_family_$fid") { family = fid }
            }
        }
        Tagline(tagline, pal)
        CardGrid(visible, pal, "${tagPrefix}_grid", onCard)
    }
}

@Composable
private fun SectionHead(title: String, right: String, pal: KitsPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = Mono,
            fontSize = 7.6.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            color = pal.inkMuted,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            fontFamily = Mono,
            fontSize = 6.2.sp,
            color = pal.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, count: String, pal: KitsPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 9.dp)
            .height(40.dp)
            .background(pal.surface, RoundedCornerShape(10.dp))
            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Search,
            contentDescription = null,
            tint = pal.inkMuted,
            modifier = Modifier.size(13.dp)
        )
        Box(Modifier.weight(1f).padding(start = 7.dp)) {
            if (value.isEmpty()) {
                Text("Search blocks", fontFamily = Jakarta, fontSize = 10.sp, color = pal.inkMuted)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 10.sp, color = pal.ink),
                modifier = Modifier.fillMaxWidth().testTag("motionlab_search")
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onChange("") }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = pal.inkMuted, modifier = Modifier.size(12.dp))
            }
        } else {
            Text("⌘K", fontFamily = Mono, fontSize = 6.8.sp, color = pal.inkMuted)
        }
    }
}

@Composable
private fun PillRow(
    modifier: Modifier = Modifier,
    tag: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().testTag(tag),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun Tagline(text: String, pal: KitsPalette) {
    Text(
        text = text,
        fontFamily = Mono,
        fontSize = 6.3.sp,
        lineHeight = 9.2.sp,
        color = pal.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
    )
}

@Composable
private fun CardGrid(
    cards: List<KitsCard>,
    pal: KitsPalette,
    tag: String,
    onCard: (KitsCard) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 9.dp)
            .testTag(tag),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(cards, key = { it.id }) { card ->
            KitsCardView(card, pal, onCard)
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
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) pal.cobaltInk else pal.ink2,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallPill(label: String, selected: Boolean, pal: KitsPalette, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(27.dp)
            .clip(shape)
            .background(if (selected) pal.lav else pal.surface)
            .border(1.dp, if (selected) pal.lav else pal.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Mono,
            fontSize = 6.9.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF18181B) else pal.ink2,
            maxLines = 1
        )
    }
}

@Composable
private fun ScreenPill(label: String, selected: Boolean, pal: KitsPalette, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .height(25.dp)
            .clip(shape)
            .background(if (selected) pal.ink else pal.surface)
            .border(1.dp, if (selected) pal.ink else pal.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Mono,
            fontSize = 6.6.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) pal.surface else pal.ink2,
            maxLines = 1
        )
    }
}

@Composable
private fun KitsDetailPanel(
    card: KitsCard,
    pal: KitsPalette,
    onBack: () -> Unit,
    onDrop: (HtmlBlockRecord) -> Unit
) {
    val context = LocalContext.current
    val preview by produceState<ImageBitmap?>(initialValue = null, card.previewAsset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(card.previewAsset).use { BitmapFactory.decodeStream(it).asImageBitmap() }
            }.getOrNull()
        }
    }
    val site = when {
        card.record.brand == "bencho" -> "bencho.dev"
        card.record.brand == "reactbits" -> "reactbits.dev"
        card.record.brand == "blocksso" -> "blocks.so"
        card.record.brand == "beui" -> "beui.dev"
        else -> "motionlab"
    }
    Column(modifier = Modifier.fillMaxSize().testTag("kit_detail_panel")) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(999.dp))
                        .clickable(onClick = onBack)
                        .testTag("kit_detail_back"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontFamily = Jakarta, fontSize = 22.sp, lineHeight = 22.sp, color = pal.ink)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.name,
                        fontFamily = Jakarta,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = pal.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${card.brandLabel.uppercase()} / BLOCK DETAIL",
                        fontFamily = Mono,
                        fontSize = 6.6.sp,
                        letterSpacing = 0.6.sp,
                        color = pal.inkMuted,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFCBCBCB))
                    .border(1.dp, pal.line, RoundedCornerShape(16.dp))
            ) {
                if (preview != null) {
                    Image(
                        bitmap = preview!!,
                        contentDescription = "${card.name} block preview",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pal.surface.copy(alpha = 0.92f))
                        .border(1.dp, pal.lineStrong, RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(site, fontFamily = Mono, fontSize = 6.4.sp, color = pal.ink, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.name,
                        fontFamily = Jakarta,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pal.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.description.ifBlank { card.category.replace('-', ' ') },
                        fontFamily = Jakarta,
                        fontSize = 8.6.sp,
                        lineHeight = 11.5.sp,
                        color = pal.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.size(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, pal.line, RoundedCornerShape(999.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text("MIT", fontFamily = Mono, fontSize = 6.2.sp, color = pal.inkMuted, maxLines = 1)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 11.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, pal.line, RoundedCornerShape(12.dp))
                    .background(pal.surface)
            ) {
                KitInfoRow("Brand", card.brandLabel, pal)
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                KitInfoRow("Category", card.category.replace('-', ' ').replaceFirstChar { it.uppercase() }, pal)
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                KitInfoRow("Kind", if (card.record.brand == "bencho" || card.record.brand == "reactbits") "ATOM" else "BLOCK", pal)
                Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                KitInfoRow("Source", card.record.id, pal)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 8.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pal.cobalt)
                .clickable { onDrop(card.record) }
                .testTag("kit_detail_drop"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Drop on board",
                fontFamily = Jakarta,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = pal.cobaltInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun KitInfoRow(label: String, value: String, pal: KitsPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = Jakarta, fontSize = 8.sp, color = pal.inkMuted, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 7.4.sp,
            color = pal.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KitsCardView(card: KitsCard, pal: KitsPalette, onCard: (KitsCard) -> Unit) {
    val context = LocalContext.current
    val preview by produceState<ImageBitmap?>(initialValue = null, card.previewAsset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(card.previewAsset).use { BitmapFactory.decodeStream(it).asImageBitmap() }
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.line, shape)
            .clickable { onCard(card) }
            .testTag("html_block_card_${card.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                .height(92.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (card.brandLabel == "bencho" || card.brandLabel == "React Bits") Color(0xFFCBCBCB) else pal.surface2)
                .border(1.dp, Color(0x0D000000), RoundedCornerShape(8.dp))
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview!!,
                    contentDescription = "${card.name} real block preview",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("block_preview_${card.id}")
                )
            }
            val badgeShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(badgeShape)
                    .background(pal.surface2.copy(alpha = 0.90f))
                    .border(1.dp, pal.lineStrong, badgeShape)
                    .padding(horizontal = 4.dp, vertical = 1.5.dp)
            ) {
                Text(
                    text = card.brandLabel,
                    fontFamily = Mono,
                    fontSize = 5.6.sp,
                    lineHeight = 7.sp,
                    color = pal.ink,
                    maxLines = 1
                )
            }
        }
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = card.name,
                    fontFamily = Jakarta,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.size(4.dp))
                Text(
                    text = card.category.replace('-', ' ').uppercase(),
                    fontFamily = Mono,
                    fontSize = 6.sp,
                    lineHeight = 8.sp,
                    color = pal.ink,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = card.description.ifBlank { card.category.replace('-', ' ') },
                fontFamily = Jakarta,
                fontSize = 7.4.sp,
                lineHeight = 9.5.sp,
                color = pal.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
