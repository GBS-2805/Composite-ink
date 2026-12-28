package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as CanvasSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.inkstudio.ui.theme.DottedIcon
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.data.KitsCard
import com.example.inkstudio.data.KitsCatalogue
import com.example.inkstudio.model.HtmlBlockRecord
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inkstudio.ui.components.Pass6CardColors
import com.example.inkstudio.ui.components.QuickItemsStrip
import com.example.inkstudio.ui.components.SavedSymbolsStrip
import com.example.inkstudio.ui.studio.BlockDetailPreview
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import kotlin.math.min

private val KIT_BRANDS = listOf(
    "motionlab" to "Ink Studio",
    "saved" to "Saved",
    "recent" to "Recent",
    "bencho" to "Bencho",
    "reactbits" to "Reactbits",
    "blocksso" to "Blocks.so",
    "beui" to "beUI"
)

internal const val KITS_NO_MATCH = "No blocks match"

/** Stage 8b: Kits search filters the cards of the active source by name. */
internal fun <T> filterBySearch(items: List<T>, query: String, name: (T) -> String): List<T> {
    val q = query.trim()
    return if (q.isEmpty()) items else items.filter { name(it).contains(q, ignoreCase = true) }
}

/** Stage 8a: Quick start and Saved rows show only for Ink Studio and Saved (decision 7). */
internal fun kitsShowsQuickAndSaved(source: String): Boolean = source == "motionlab" || source == "saved"

/** Real count of the active source; when filtering, visible / total. */
internal fun kitsSearchCountLabel(visible: Int, total: Int, query: String): String =
    if (query.isBlank()) "$total" else "$visible / $total"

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
    modifier: Modifier = Modifier,
    onOpenDetail: ((KitsCard) -> Unit)? = null,
    onToggleFavorite: (String) -> Unit = {},
    onRecordRecent: (String) -> Unit = {},
    onAnnounce: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var source by remember(initialBrand) { mutableStateOf(initialBrand) }
    val pal = kitsPalette(state.themeDark)
    var detail by remember { mutableStateOf<KitsCard?>(null) }
    val openCard: (KitsCard) -> Unit = { card ->
        onRecordRecent(card.id)
        if (onOpenDetail != null) onOpenDetail(card) else detail = card
    }

    val motionLab = remember { KitsCatalogue.motionLab(context) }
    val beui = remember { KitsCatalogue.curatedSource(context, "beui") }
    val blocksso = remember { KitsCatalogue.curatedSource(context, "blocksso") }
    val reactbits = remember { KitsCatalogue.curatedSource(context, "reactbits") }
    val bencho = remember { KitsCatalogue.benchoShelf(context) }
    val allById = remember(motionLab, beui, blocksso, reactbits, bencho) {
        buildMap {
            (motionLab + beui + blocksso + reactbits + bencho).forEach { card ->
                putIfAbsent(card.id, card)
            }
        }
    }
    val favoriteSet = remember(state.favoriteBlockIds) { state.favoriteBlockIds.toSet() }
    val savedCards = remember(state.favoriteBlockIds, allById) {
        state.favoriteBlockIds.mapNotNull { allById[it] }
    }
    val recentCards = remember(state.recentBlockIds, allById) {
        state.recentBlockIds.mapNotNull { allById[it] }
    }
    // Stage 8: the Kits search field filters the active source by name; a source
    // change clears it. Quick items and saved symbols act on the shared view model.
    val vm: StudioViewModel = viewModel()
    var query by remember { mutableStateOf("") }
    val activeCards = when (source) {
        "saved" -> savedCards
        "recent" -> recentCards
        "bencho" -> bencho
        "reactbits" -> reactbits
        "blocksso" -> blocksso
        "beui" -> beui
        else -> motionLab
    }
    val visibleCards = filterBySearch(activeCards, query) { it.name }
    val kitsPass6Colors = Pass6CardColors(
        bg = pal.bg,
        card = pal.card,
        line = pal.line,
        ink = pal.ink,
        muted = pal.inkMuted,
        accent = pal.lav
    )

    if (detail != null) {
        KitsBlockDetailScreen(
            card = detail!!,
            dark = state.themeDark,
            onBack = { detail = null },
            onClose = { detail = null },
            onDrop = { record -> detail = null; onDrop(record) },
            onAnnounce = onAnnounce
        )
        return
    }
    // One source menu replaces the full row of seven brand pills. The brand row,
    // quick items and search field scroll away inside the grid, so the cards get
    // the rest of the sheet body on short screens (the body is ~175 dp at 360 x 640).
    var brandMenu by remember { mutableStateOf(false) }
    val brandLabel = when (source) {
        "saved" -> "Saved ${savedCards.size}"
        "recent" -> "Recent ${recentCards.size}"
        else -> KIT_BRANDS.firstOrNull { it.first == source }?.second ?: "Ink Studio"
    }
    val topContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp)
                .testTag("catalogue_brand_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { brandMenu = true }
                        .testTag("catalogue_source_menu"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = brandLabel,
                        fontFamily = Jakarta,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = pal.ink,
                        maxLines = 1
                    )
                    Text("▾", fontFamily = Jakarta, fontSize = 15.sp, color = pal.inkMuted)
                }
                DropdownMenu(
                    expanded = brandMenu,
                    onDismissRequest = { brandMenu = false },
                    modifier = Modifier.background(pal.surface)
                ) {
                    KIT_BRANDS.forEach { (bid, label) ->
                        val itemLabel = when (bid) {
                            "saved" -> "Saved ${savedCards.size}"
                            "recent" -> "Recent ${recentCards.size}"
                            else -> label
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = itemLabel,
                                    fontFamily = Jakarta,
                                    fontSize = 15.sp,
                                    fontWeight = if (source == bid) FontWeight.Bold else FontWeight.Medium,
                                    color = pal.ink
                                )
                            },
                            onClick = {
                                brandMenu = false
                                if (source != bid) query = ""
                                source = bid
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("catalogue_source_$bid")
                        )
                    }
                }
            }
            Text(
                text = "${KIT_BRANDS.size} SOURCES",
                fontFamily = Mono,
                fontSize = 10.5.sp,
                lineHeight = 15.sp,
                letterSpacing = 0.7.sp,
                color = pal.inkMuted
            )
        }

        if (kitsShowsQuickAndSaved(source)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickItemsStrip(
                    stayOpen = state.stayOpenOnDrop,
                    colors = kitsPass6Colors,
                    onToggleStayOpen = vm::toggleStayOpenOnDrop,
                    onDropQuickItem = vm::dropQuickItem
                )
                if (state.savedComponents.isNotEmpty()) {
                    SavedSymbolsStrip(
                        symbols = state.savedComponents,
                        colors = kitsPass6Colors,
                        onInsert = vm::insertSavedComponent,
                        onDelete = vm::deleteSavedComponent
                    )
                }
            }
        }
        SearchField(
            value = query,
            onChange = { query = it },
            count = kitsSearchCountLabel(visibleCards.size, activeCards.size, query),
            pal = pal,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            tag = "kits_search"
        )
        }
    }
    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
        when (source) {
            "saved" -> CollectionSection(
                cards = visibleCards,
                headline = "Saved blocks",
                site = "${savedCards.size} FAVORITE${if (savedCards.size == 1) "" else "S"}",
                emptyMessage = if (query.isNotBlank()) KITS_NO_MATCH else "Tap the star on any block to save it here for quick access.",
                tagPrefix = "saved",
                favoriteIds = favoriteSet,
                top = topContent,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = { card ->
                    onRecordRecent(card.id)
                    onDrop(card.record)
                }
            )
            "recent" -> CollectionSection(
                cards = visibleCards,
                headline = "Recently used",
                site = "${recentCards.size} RECENT",
                emptyMessage = if (query.isNotBlank()) KITS_NO_MATCH else "Blocks you open or drop onto a board appear here.",
                tagPrefix = "recent",
                favoriteIds = favoriteSet,
                top = topContent,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = { card ->
                    onRecordRecent(card.id)
                    onDrop(card.record)
                }
            )
            "motionlab" -> MotionLabSection(
                all = visibleCards,
                total = motionLab.size,
                top = topContent,
                query = query,
                pal = pal,
                favoriteIds = favoriteSet,
                onToggleFavorite = onToggleFavorite
            ) { card ->
                onRecordRecent(card.id)
                onDrop(card.record)
            }
            "bencho" -> ShelfSection(
                cards = visibleCards,
                headline = "Block Kit // bencho",
                top = topContent,
                site = "bencho.dev",
                tagline = "260 bencho · 30 sounds · MIT · props are the knobs",
                initialShelf = "inputs",
                query = query,
                tagPrefix = "bencho",
                favoriteIds = favoriteSet,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = openCard
            )
            "reactbits" -> ShelfSection(
                cards = visibleCards,
                headline = "Block Kit // reactbits",
                top = topContent,
                site = "reactbits.dev",
                tagline = "16 reactbits · MIT · Commons Clause · props are the knobs",
                initialShelf = "textfx",
                query = query,
                tagPrefix = "reactbits",
                favoriteIds = favoriteSet,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = openCard
            )
            "blocksso" -> FamilySection(
                cards = visibleCards,
                families = BS_FAMS,
                headline = "Block Kit // blocks.so",
                top = topContent,
                site = "blocks.so",
                tagline = "81 blocks · MIT · full sections, live on the board, atoms editable",
                query = query,
                tagPrefix = "blocksso",
                favoriteIds = favoriteSet,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = openCard
            )
            else -> FamilySection(
                cards = visibleCards,
                families = BU_FAMS,
                headline = "Block Kit // beUI",
                top = topContent,
                site = "beui.dev",
                tagline = "136 components · MIT · animated React, live on the board, atoms editable",
                query = query,
                tagPrefix = "beui",
                favoriteIds = favoriteSet,
                onToggleFavorite = onToggleFavorite,
                pal = pal,
                onCard = openCard
            )
        }
        }
    }
}

@Composable
private fun CollectionSection(
    cards: List<KitsCard>,
    headline: String,
    site: String,
    emptyMessage: String,
    tagPrefix: String,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit,
    top: (@Composable () -> Unit)? = null
) {
    if (cards.isEmpty()) {
        Column(Modifier.fillMaxSize()) {
            if (top != null) top()
            Column(Modifier.fillMaxWidth().padding(top = 15.dp)) { SectionHead(headline, site, pal) }
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyMessage,
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    color = pal.inkMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    } else {
        CatalogueGrid(tag = "${tagPrefix}_grid") {
            if (top != null) header { top() }
            header { SectionHead(headline, site, pal) }
            items(cards, key = { it.id }) { card ->
                KitsCardView(
                    card = card,
                    pal = pal,
                    isFavorite = card.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(card.id) },
                    onCard = onCard
                )
            }
        }
    }
}

@Composable
private fun EmptySearchLine(pal: KitsPalette) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = KITS_NO_MATCH,
            fontFamily = Jakarta,
            fontSize = 14.sp,
            color = pal.inkMuted
        )
    }
}

@Composable
private fun MotionLabSection(
    all: List<KitsCard>,
    total: Int,
    query: String,
    pal: KitsPalette,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    top: (@Composable () -> Unit)? = null,
    onDrop: (KitsCard) -> Unit
) {
    var brand by remember { mutableStateOf("all") }
    var family by remember { mutableStateOf("all") }

    val brandItems = remember(all, brand) {
        if (brand == "all") all else all.filter { it.record.brand == brand }
    }
    val families = remember(brandItems) {
        val counts = brandItems.groupingBy { it.category }.eachCount()
        counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(12)
    }
    val visible = remember(brandItems, family) {
        brandItems.filter { card -> family == "all" || card.category == family }
    }

    CatalogueGrid(tag = "motionlab_grid", topPadding = 14.5.dp, gap = 9.dp) {
        if (top != null) header { top() }
        header { SectionHead("Block Kit // motion lab", "${visible.size} / $total", pal) }
        header {
            PillRow(tag = "motionlab_family_row", gap = 5.dp) {
                item { KitsPill("All", family == "all", small = true, pal = pal, tag = "motionlab_family_all") { family = "all" } }
                items(families, key = { it.key }) { entry ->
                    KitsPill("${entry.key} ${entry.value}", family == entry.key, small = true, pal = pal, tag = "motionlab_family_${entry.key}") {
                        family = entry.key
                    }
                }
            }
        }
        header { CountLine(blocks = total, pal = pal) }
        if (visible.isEmpty() && query.isNotBlank()) {
            header { EmptySearchLine(pal) }
        } else {
            items(visible, key = { it.id }) { card ->
                MotionLabCardView(
                    card = card,
                    pal = pal,
                    isFavorite = card.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(card.id) }
                ) { onDrop(card) }
            }
        }
    }
}

@Composable
private fun ShelfSection(
    cards: List<KitsCard>,
    headline: String,
    site: String,
    tagline: String,
    initialShelf: String,
    query: String,
    tagPrefix: String,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit,
    top: (@Composable () -> Unit)? = null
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
    CatalogueGrid(tag = "${tagPrefix}_grid") {
        if (top != null) header { top() }
        header { SectionHead(headline, site, pal) }
        header {
            PillRow(tag = "${tagPrefix}_purpose_row") {
                items(shelves, key = { it.first }) { (pid, label, count) ->
                    SmallPill("$label $count", shelf == pid, pal, "${tagPrefix}_purpose_$pid") { shelf = pid }
                }
            }
        }
        header {
            PillRow(tag = "${tagPrefix}_screen_row") {
                items(listOf("all" to "All", "touch" to "touch", "hover" to "hover-only", "self" to "self-running")) { (sid, label) ->
                    ScreenPill(label, screen == sid, pal, "${tagPrefix}_screen_$sid") { screen = sid }
                }
            }
        }
        header { Tagline(tagline, pal) }
        if (visible.isEmpty() && query.isNotBlank()) {
            header { EmptySearchLine(pal) }
        } else {
            items(visible, key = { it.id }) { card ->
                KitsCardView(
                    card = card,
                    pal = pal,
                    isFavorite = card.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(card.id) },
                    onCard = onCard
                )
            }
        }
    }
}

@Composable
private fun FamilySection(
    cards: List<KitsCard>,
    families: List<Pair<String, String>>,
    headline: String,
    site: String,
    tagline: String,
    query: String,
    tagPrefix: String,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    pal: KitsPalette,
    onCard: (KitsCard) -> Unit,
    top: (@Composable () -> Unit)? = null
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
    CatalogueGrid(tag = "${tagPrefix}_grid") {
        if (top != null) header { top() }
        header { SectionHead(headline, site, pal) }
        header {
            PillRow(tag = "${tagPrefix}_family_row") {
                items(pills, key = { it.first }) { (fid, label, count) ->
                    SmallPill("$label $count", family == fid, pal, "${tagPrefix}_family_$fid") { family = fid }
                }
            }
        }
        header { Tagline(tagline, pal) }
        if (visible.isEmpty() && query.isNotBlank()) {
            header { EmptySearchLine(pal) }
        } else {
            items(visible, key = { it.id }) { card ->
                KitsCardView(
                    card = card,
                    pal = pal,
                    isFavorite = card.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(card.id) },
                    onCard = onCard
                )
            }
        }
    }
}

@Composable
private fun SectionHead(title: String, right: String, pal: KitsPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            // Web .k-head has the CSS `uppercase` class.
            text = title.uppercase(java.util.Locale.US),
            fontFamily = Mono,
            fontSize = 11.5.sp,
            lineHeight = 15.7.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.088.sp,
            color = pal.ink.copy(alpha = 0.8f),
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = right,
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.62.sp,
            color = pal.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    count: String,
    pal: KitsPalette,
    modifier: Modifier = Modifier,
    tag: String = "motionlab_search"
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(pal.card)
                .border(1.dp, pal.line, shape)
        )
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 9.dp)
                .size(12.dp)
        ) {
            val tint = pal.inkMuted
            val sw = 1.4.dp.toPx()
            drawCircle(tint, radius = size.width * 0.30f, center = Offset(size.width * 0.43f, size.height * 0.43f), style = Stroke(sw))
            drawLine(tint, Offset(size.width * 0.64f, size.height * 0.64f), Offset(size.width * 0.93f, size.height * 0.93f), sw, StrokeCap.Round)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 26.dp, end = 38.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text("Search blocks", fontFamily = Jakarta, fontSize = 12.5.sp, lineHeight = 16.7.sp, color = pal.inkMuted)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Jakarta, fontSize = 12.5.sp, lineHeight = 16.7.sp, color = pal.ink),
                modifier = Modifier.fillMaxWidth().testTag(tag)
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 9.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(pal.bg)
                .border(0.8.dp, pal.line, RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                "⌘K",
                fontFamily = Mono,
                fontSize = 10.5.sp,
                lineHeight = 15.7.sp,
                letterSpacing = 0.232.sp,
                color = pal.inkMuted
            )
        }
    }
}

@Composable
private fun PillRow(
    modifier: Modifier = Modifier,
    tag: String,
    gap: androidx.compose.ui.unit.Dp = 6.dp,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun CountLine(blocks: Int, pal: KitsPalette) {
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            withStyle(androidx.compose.ui.text.SpanStyle(color = pal.ink, fontWeight = FontWeight.Medium)) {
                append("$blocks blocks")
            }
            append(" · four ecosystems · tap a card to drop it")
        },
        fontFamily = Mono,
        fontSize = 11.sp,
        lineHeight = 16.5.sp,
        letterSpacing = 0.244.sp,
        color = pal.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Tagline(text: String, pal: KitsPalette) {
    Text(
        text = text,
        fontFamily = Mono,
        fontSize = 11.sp,
        lineHeight = 16.1.sp,
        color = pal.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * One scroll container for a Kits section: the head, pills and tagline are
 * full-width rows inside the grid, so they scroll away and the cards always
 * get the rest of the sheet height. The sheet body is short (the header and
 * tab rows take most of it), so fixed headers would leave no room for cards.
 */
@Composable
private fun CatalogueGrid(
    tag: String,
    topPadding: Dp = 15.dp,
    gap: Dp = 8.dp,
    content: LazyGridScope.() -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().testTag(tag),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPadding, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content
    )
}

private fun LazyGridScope.header(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

private data class KitsPalette(
    val bg: Color,
    val card: Color,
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
        bg = Color(0xFF0A0A0C),
        card = Color(0x0BF2EEE6),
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
        bg = Color(0xFFEFECE4),
        card = Color(0x80FFFFFF),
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
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(shape)
                .background(if (selected) pal.cobalt else pal.card)
                .border(1.dp, if (selected) Color.Transparent else pal.line, shape)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                lineHeight = 15.1.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) pal.cobaltInk else pal.inkMuted,
                maxLines = 1
            )
        }
    }
}

/** Web LabCatalogue .k-pill / .k-pill-sm (ink active, mono 6.6 / 6.2). */
@Composable
private fun KitsPill(
    label: String,
    selected: Boolean,
    small: Boolean,
    pal: KitsPalette,
    tag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(if (small) 25.dp else 28.dp)
                .clip(shape)
                .background(if (selected) pal.ink else pal.card)
                .border(1.dp, if (selected) Color.Transparent else pal.line, shape)
                .padding(horizontal = if (small) 8.dp else 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Mono,
                fontSize = if (small) 6.6.sp else 7.sp,
                lineHeight = if (small) 9.3.sp else 9.9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = if (small) 0.248.sp else 0.264.sp,
                color = if (selected) pal.bg else pal.inkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmallPill(label: String, selected: Boolean, pal: KitsPalette, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(27.dp)
                .clip(shape)
                .background(if (selected) pal.lav else pal.surface)
                .border(1.dp, if (selected) pal.lav else pal.line, shape)
                .padding(horizontal = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Mono,
                fontSize = 11.5.sp,
                lineHeight = 14.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color(0xFF18181B) else pal.ink2,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ScreenPill(label: String, selected: Boolean, pal: KitsPalette, tag: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(25.dp)
                .clip(shape)
                .background(if (selected) pal.ink else pal.surface)
                .border(1.dp, if (selected) pal.ink else pal.line, shape)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Mono,
                fontSize = 11.5.sp,
                lineHeight = 15.2.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) pal.surface else pal.ink2,
                maxLines = 1
            )
        }
    }
}

private data class DetailKnob(val label: String, val value: String, val dotHex: String? = null)

/**
 * Full-screen Kits block detail, matching web `.native-block` in
 * StudioSheet.tsx: its own header (replaces the sheet header, tabs and grid),
 * light live block bench, real info rows, PROPS knobs, CODE source and the two
 * web actions in cream / card colours.
 */
@Composable
internal fun KitsBlockDetailScreen(
    card: KitsCard,
    dark: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onDrop: (HtmlBlockRecord) -> Unit,
    onAnnounce: (String) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    val context = LocalContext.current
    val pal = kitsPalette(dark)
    val clipboard = LocalClipboardManager.current
    val isBencho = card.record.brand == "bencho" || card.source == "bencho"
    val slug = card.record.id.removePrefix("bencho-")
    val item = remember(card.id, card.record.id) {
        CatalogueRepository.loadItems(context).firstOrNull { it.id == card.id || it.id == card.record.id }
    }
    val spec = remember(card.id, isBencho, slug) {
        if (!isBencho) null else runCatching {
            val raw = context.assets.open("bencho_settings.json").bufferedReader().use { it.readText() }
            JSONObject(raw).optJSONObject(slug)
        }.getOrNull()
    }
    val brandText = if (isBencho) "Bencho" else card.brandLabel
    val site = when {
        isBencho -> "bencho.dev"
        card.record.brand == "reactbits" -> "reactbits.dev"
        card.record.brand == "blocksso" -> "blocks.so"
        card.record.brand == "beui" -> "beui.dev"
        else -> "motionlab"
    }
    val displayName = card.name
    val description = spec?.optString("desc")?.takeIf { it.isNotBlank() }
        ?: card.description.takeIf { it.isNotBlank() }
        ?: card.category.replace('-', ' ')
    val catRaw = spec?.optString("cat")?.takeIf { it.isNotBlank() } ?: card.category
    val catText = catRaw.replace('-', ' ').replaceFirstChar { it.titlecase(Locale.US) }
    val kindText = if (isBencho || card.record.brand == "reactbits") "ATOM" else "BLOCK"
    val sourcePath = if (isBencho) "src/ink/bencho/blocks/$slug"
        else item?.source?.takeIf { it.isNotBlank() } ?: card.record.id
    val exportName = spec?.optString("exportName")?.takeIf { it.isNotBlank() }
        ?: item?.source?.substringAfterLast('/')?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
        ?: displayName.replace(" ", "")
    val codeText = if (isBencho) buildString {
        append("npx shadcn@latest add https://bencho.dev/r/").append(slug).append(".json\n\n")
        append("import { ").append(exportName).append(" } from \"./").append(exportName).append("\";\n")
        append("import \"./").append(exportName).append(".css\";\n\n")
        append("export default function Demo() {\n")
        append("  return <").append(exportName).append(" />;\n")
        append("}")
    } else buildString {
        append(item?.install?.takeIf { it.isNotBlank() } ?: "npx shadcn@latest add $sourcePath")
        append("\n\nimport { ").append(exportName).append(" } from \"./").append(exportName).append("\";\n\n")
        append("export default function Demo() {\n")
        append("  return <").append(exportName).append(" />;\n")
        append("}")
    }
    val knobs: List<DetailKnob> = when {
        isBencho && slug == "like" -> listOf(
            DetailKnob("COLOR", "Red", dotHex = "#E5484D"),
            DetailKnob("EFFECT", "Bloom"),
            DetailKnob("BURST", "50"),
            DetailKnob("CORNER", "22")
        )
        isBencho && spec != null -> {
            val arr = spec.optJSONArray("props")
            val out = ArrayList<DetailKnob>()
            if (arr != null) {
                for (i in 0 until min(4, arr.length())) {
                    val p = arr.optJSONObject(i) ?: continue
                    val kind = p.optString("kind")
                    val value = when (kind) {
                        "boolean" -> "On"
                        "choice" -> p.optJSONArray("options")?.optString(0)?.takeIf { it.isNotBlank() } ?: "auto"
                        else -> "auto"
                    }
                    out += DetailKnob(p.optString("label").uppercase(Locale.US), value)
                }
            }
            out
        }
        else -> {
            val style = item?.let { CatalogueRepository.defaultStyleFor(it) }
            if (style != null) listOf(
                DetailKnob("SIZE", "${style.size.toInt()} · ${style.weight}"),
                DetailKnob("RADIUS", "${style.radius.toInt()}"),
                DetailKnob("COLOR", "", dotHex = style.accentHex),
                DetailKnob("SHADOW", style.shadow.label.uppercase(Locale.US))
            ) else emptyList()
        }
    }
    val shapePill = RoundedCornerShape(999.dp)
    Column(
        modifier = modifier
            .fillMaxSize()
            .then(if (embedded) Modifier else Modifier.background(pal.bg).navigationBarsPadding())
            .testTag("kit_detail_panel")
    ) {
        if (!embedded) {
        // Same sheet header as web: back circle, block name + meta, close circle.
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
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, pal.line, RoundedCornerShape(999.dp))
                    .clickable(onClick = onBack)
                    .testTag("kit_detail_back"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(18.dp)) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(w * 0.62f, h * 0.20f)
                        lineTo(w * 0.33f, h * 0.50f)
                        lineTo(w * 0.62f, h * 0.80f)
                    }
                    drawPath(
                        path,
                        color = pal.ink,
                        style = Stroke(width = 2.15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).widthIn(min = 0.dp)) {
                Text(
                    text = displayName,
                    fontFamily = Jakarta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 20.sp,
                    letterSpacing = (-0.3).sp,
                    color = pal.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${brandText.uppercase(Locale.US)} / BLOCK DETAIL",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    letterSpacing = 0.96.sp,
                    color = pal.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, pal.line, RoundedCornerShape(999.dp))
                    .clickable(onClick = onClose)
                    .testTag("kit_detail_close"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val stroke = 2.dp.toPx()
                    val a = size.width * 0.14f
                    val b = size.width * 0.86f
                    drawLine(pal.inkMuted, Offset(a, a), Offset(b, b), stroke, StrokeCap.Round)
                    drawLine(pal.inkMuted, Offset(b, a), Offset(a, b), stroke, StrokeCap.Round)
                }
            }
        }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("kit_detail_scroll")
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 28.dp)) {
                // .bd-bench: 150 px beige bench, live block render, site tag.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (dark) Color(0xFFF7F5EF) else Color(0xFFFFFFFF))
                        .border(1.dp, pal.line, RoundedCornerShape(14.dp))
                        .testTag("kit_detail_preview")
                ) {
                    BlockDetailPreview(
                        record = card.record,
                        benchoDetail = isBencho,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(shapePill)
                            .background(Color(0xB3FFFFFF))
                            .border(1.dp, Color(0x2E141210), shapePill)
                            .padding(horizontal = 5.dp, vertical = 2.5.dp)
                    ) {
                        Text(
                            text = site,
                            fontFamily = Mono,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.43.sp,
                            color = Color(0xFF3B3833),
                            maxLines = 1
                        )
                    }
                }

                // .bd-head: name, description, MIT badge.
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontFamily = Jakarta,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.45).sp,
                            color = pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = description,
                            fontFamily = Jakarta,
                            fontSize = 12.sp,
                            lineHeight = 16.7.sp,
                            color = pal.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.dp, pal.line, RoundedCornerShape(5.dp))
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "MIT",
                            fontFamily = Mono,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.43.sp,
                            color = pal.inkMuted,
                            maxLines = 1
                        )
                    }
                }

                // .bd-card: Brand, Category, Kind, Source.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(pal.card)
                        .border(1.dp, pal.line, RoundedCornerShape(13.dp))
                        .padding(horizontal = 11.dp, vertical = 1.dp)
                ) {
                    KitDetailInfoRow("Brand", brandText, pal, mono = false)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                    KitDetailInfoRow("Category", catText, pal, mono = false)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                    KitDetailInfoRow("Kind", kindText, pal, mono = false)
                    Box(Modifier.fillMaxWidth().height(1.dp).background(pal.line))
                    KitDetailInfoRow("Source", sourcePath, pal, mono = true, code = true)
                }

                // PROPS: up to four knobs from BENCHO_SETTINGS, two columns.
                KitDetailSectionHeader("PROPS", "${knobs.size} KNOBS", pal)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 7.dp).testTag("kit_detail_props"),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    knobs.chunked(2).forEach { rowKnobs ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowKnobs.forEach { knob ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 33.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(pal.card)
                                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = knob.label,
                                        fontFamily = Mono,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.53.sp,
                                        color = pal.inkMuted,
                                        maxLines = 1
                                    )
                                    if (knob.dotHex != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(runCatching { Color(android.graphics.Color.parseColor(knob.dotHex)) }.getOrDefault(pal.ink))
                                                .border(1.dp, Color(0x26000000), RoundedCornerShape(4.dp))
                                        )
                                    } else {
                                        Text(
                                            text = knob.value,
                                            fontFamily = Mono,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = pal.ink,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (rowKnobs.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // CODE: install command + real component source file.
                KitDetailSectionHeader("CODE", "MIT · 1 FILE", pal)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (dark) Color(0x33000000) else Color(0x0B121211))
                        .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 8.dp)
                        .testTag("kit_detail_code")
                ) {
                    val lines = codeText.lines()
                    lines.forEachIndexed { idx, line ->
                        Text(
                            text = line,
                            fontFamily = Mono,
                            fontSize = 10.5.sp,
                            lineHeight = 17.8.sp,
                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == 0) pal.ink else pal.inkMuted
                        )
                    }
                }

                // .bd-acts: Drop on board (mockup .btn.pri cobalt), Copy code (card).
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.35f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (dark) Color(0xFF638BFF) else Color(0xFF2457D6))
                            .clickable { onDrop(card.record) }
                            .testTag("kit_detail_drop"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Drop on board",
                            fontFamily = Jakarta,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight(750),
                            color = Color(0xFF08102A),
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(pal.card)
                            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(codeText))
                                onAnnounce("Code copied")
                            }
                            .testTag("kit_detail_copy"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Copy code",
                            fontFamily = Jakarta,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight(750),
                            color = pal.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KitDetailSectionHeader(title: String, chip: String, pal: KitsPalette) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            letterSpacing = 1.105.sp,
            fontWeight = FontWeight.Medium,
            color = pal.ink.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = chip.uppercase(Locale.US),
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 14.7.sp,
            letterSpacing = 0.6.sp,
            color = pal.inkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun KitDetailInfoRow(
    label: String,
    value: String,
    pal: KitsPalette,
    mono: Boolean,
    code: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 29.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            color = pal.inkMuted
        )
        // Weighted value: a long Source path wraps into an ellipsis at the card edge
        // instead of running past it, and short values still sit on the right.
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 11.sp,
            letterSpacing = 0.372.sp,
            fontWeight = FontWeight.Medium,
            color = if (code) pal.inkMuted else pal.ink,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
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
                        fontSize = 11.sp,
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
                    Text(site, fontFamily = Mono, fontSize = 11.sp, color = pal.ink, maxLines = 1)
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
                        fontSize = 12.5.sp,
                        lineHeight = 16.7.sp,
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
                    Text("MIT", fontFamily = Mono, fontSize = 11.sp, color = pal.inkMuted, maxLines = 1)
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
                fontSize = 13.5.sp,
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
        Text(label, fontFamily = Jakarta, fontSize = 12.sp, color = pal.inkMuted, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 11.5.sp,
            color = pal.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Web LabCatalogue card: cream bench with the real preview, then name + kind
 * and category + brand name. Tapping drops the real block on the board.
 */
@Composable
private fun FavoriteStarButton(
    isFavorite: Boolean,
    name: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = if (isFavorite) "Remove $name from favorites" else "Save $name to favorites"
            }
            .testTag(tag),
        contentAlignment = Alignment.TopStart
    ) {
        Box(
            modifier = Modifier
                .padding(4.dp)
                .size(24.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(0xB818181B))
                .border(0.8.dp, Color(0x44FFFFFF), androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(
                name = "star",
                tint = if (isFavorite) Color(0xFFF59E0B) else Color(0xFFF4F4F5),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MotionLabCardView(
    card: KitsCard,
    pal: KitsPalette,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val previewAsset = card.benchFrame ?: card.previewAsset
    val preview by produceState<ImageBitmap?>(initialValue = null, previewAsset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(previewAsset).use { BitmapFactory.decodeStream(it).asImageBitmap() }
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.line, shape)
            .clickable(onClick = onClick)
            .testTag("html_block_card_${card.id}")
    ) {
        val benchShape = RoundedCornerShape(8.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                .height(88.dp)
                .clip(benchShape)
                .background(Color(0xFFF7F5EF))
                .border(1.dp, pal.line, benchShape)
        ) {
            if (preview != null) {
                val bmp = preview!!
                val isBenchFrame = card.benchFrame != null
                val tall = !isBenchFrame && bmp.height.toFloat() / bmp.width.toFloat() >= 0.54f
                Image(
                    bitmap = bmp,
                    contentDescription = "${card.name} real block preview",
                    contentScale = if (tall) ContentScale.Crop else ContentScale.Fit,
                    alignment = if (tall) Alignment.TopCenter else Alignment.Center,
                    modifier = Modifier.fillMaxSize().testTag("block_preview_${card.id}")
                )
            }
            FavoriteStarButton(
                isFavorite = isFavorite,
                name = card.name,
                tag = "favorite_block_${card.id}",
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
        Column(modifier = Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, top = 5.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = card.name,
                    fontFamily = Jakarta,
                    fontSize = 13.sp,
                    lineHeight = 17.4.sp,
                    fontWeight = FontWeight(750),
                    letterSpacing = (-0.19).sp,
                    color = Color(0xFFF1F1F2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = card.kind.uppercase(),
                    fontFamily = Mono,
                    fontSize = 10.5.sp,
                    lineHeight = 15.7.sp,
                    letterSpacing = 0.468.sp,
                    color = pal.inkMuted,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = card.category,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    lineHeight = 17.2.sp,
                    color = pal.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = card.brandKey.uppercase(),
                    fontFamily = Mono,
                    fontSize = 10.5.sp,
                    lineHeight = 15.7.sp,
                    letterSpacing = 0.416.sp,
                    color = pal.inkMuted.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun KitsCardView(
    card: KitsCard,
    pal: KitsPalette,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onCard: (KitsCard) -> Unit
) {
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
            FavoriteStarButton(
                isFavorite = isFavorite,
                name = card.name,
                tag = "favorite_block_${card.id}",
                onClick = onToggleFavorite,
                modifier = Modifier.align(Alignment.TopStart)
            )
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
                    fontSize = 10.5.sp,
                    lineHeight = 13.1.sp,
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
                    fontSize = 13.sp,
                    lineHeight = 16.4.sp,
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
                    fontSize = 11.sp,
                    lineHeight = 14.7.sp,
                    color = pal.ink,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = card.description.ifBlank { card.category.replace('-', ' ') },
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                lineHeight = 14.8.sp,
                color = pal.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
