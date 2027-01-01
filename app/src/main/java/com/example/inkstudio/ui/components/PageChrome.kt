package com.example.inkstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono

/** Narrow-phone and wide-screen pill widths; the arrows and label split it by weight. */
private val PAGE_PILL_WIDTH = 136.dp
private val PAGE_PILL_WIDTH_WIDE = 168.dp
private const val PAGE_ARROW_WEIGHT = 40f
private const val PAGE_LABEL_WEIGHT = 56f

/**
 * Phase G1: the page pill. Reads "2 / 6". Tap the number to open the page sheet,
 * tap the arrows or swipe the pill sideways to change page. It sits in the centre
 * slot of the Add / Tools row, so it never overlaps another bottom bar. A single-page
 * document shows "1 / 1" and no arrows. A multi-page pill has a fixed width and
 * splits it between the two arrows and the label. The Tools pill takes the space
 * that is left and shortens its label when the active tool name is long.
 */
@Composable
fun PagePillBar(
    count: Int,
    index: Int,
    themeDark: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    // Dotted / lighter: flat opaque surface and a hairline, no glass.
    val pillBg = if (themeDark) Color(0xFF18181B) else Color(0xFFFFFFFF)
    val pillLine = if (themeDark) Color(0x24F2EEE6) else Color(0x24121211)
    val ink = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF121211)
    val muted = if (themeDark) Color(0xFFA1A1AA) else Color(0xFF5A5651)
    val haptic = rememberGatedHaptic()
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    val multiPage = count > 1
    val pillWidth = if (LocalConfiguration.current.screenWidthDp < 400) PAGE_PILL_WIDTH else PAGE_PILL_WIDTH_WIDE
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .then(if (multiPage) Modifier.width(pillWidth) else Modifier)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(pillBg)
            .border(1.dp, pillLine, RoundedCornerShape(999.dp))
            .pointerInput(count) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragCancel = { total = 0f },
                    onDragEnd = {
                        if (total > 70f) {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            prev()
                        } else if (total < -70f) {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            next()
                        }
                        total = 0f
                    },
                    onHorizontalDrag = { change, drag ->
                        change.consume()
                        total += drag
                    }
                )
            }
            .testTag("page_pill_bar")
    ) {
        if (multiPage) {
            PageArrow(
                label = "‹",
                a11y = "Previous page",
                tag = "page_prev",
                enabled = index > 0,
                ink = if (index > 0) ink else muted.copy(alpha = 0.45f),
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onPrev()
                },
                modifier = Modifier.weight(PAGE_ARROW_WEIGHT)
            )
        }
        Box(
            modifier = Modifier
                .then(if (multiPage) Modifier.weight(PAGE_LABEL_WEIGHT) else Modifier.widthIn(min = 48.dp))
                .heightIn(min = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onOpenSheet()
                }
                .testTag("page_pill")
                .clearAndSetSemantics { contentDescription = "Page ${index + 1} of $count. Open pages sheet" },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${index + 1} / $count",
                fontFamily = Mono,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (multiPage) {
            PageArrow(
                label = "›",
                a11y = "Next page",
                tag = "page_next",
                enabled = index < count - 1,
                ink = if (index < count - 1) ink else muted.copy(alpha = 0.45f),
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onNext()
                },
                modifier = Modifier.weight(PAGE_ARROW_WEIGHT)
            )
        }
    }
}

@Composable
private fun PageArrow(
    label: String,
    a11y: String,
    tag: String,
    enabled: Boolean,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled
            ) { onClick() }
            .testTag(tag)
            .semantics { contentDescription = a11y },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontFamily = Jakarta, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
    }
}

/**
 * Phase G1: page sheet. Thumbnails of every page (tap to switch), reorder, add, duplicate and
 * delete for the current page, and the current page's margin and bleed. Every action is one
 * undo step. The whole card sits above the canvas; the scrim closes it.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PageSheet(
    pages: List<Page>,
    activeId: String,
    artboards: List<Artboard>,
    nodes: List<SceneNode>,
    themeDark: Boolean,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    onAdd: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onDelete: () -> Unit,
    onMargin: (Float) -> Unit,
    onBleed: (Float) -> Unit,
    onSize: (Float, Float) -> Unit,
    onClose: () -> Unit,
    /** Phase G5: show or hide a master object on this page. */
    onMasterOnPage: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val card = if (themeDark) Color(0xFF18181C) else Color(0xFFFFFFFF)
    val line = if (themeDark) Color(0x33F2EEE6) else Color(0x2B121211)
    val ink = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF121211)
    val muted = if (themeDark) Color(0xFFA1A1AA) else Color(0xFF5A5651)
    val btnBg = if (themeDark) Color(0xFF232329) else Color(0xFFF4F2EE)
    val index = pages.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
    val active = pages.getOrNull(index)
    val boardsById = artboards.associateBy { it.id }

    // imePadding on the sheet box (not the column) keeps the card's top below the top bar while
    // the keyboard is open: the column scrolls inside the space above the keyboard.
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Box(modifier = modifier.fillMaxSize().imePadding()) {
        // Scrim: tap outside the card closes the sheet.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClose() }
                .testTag("page_sheet_scrim")
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                // With the keyboard open the card sits between the top bar and the keyboard and
                // scrolls inside that space; otherwise it keeps clear of the dock.
                // Phase G5: keep the card top (and its close button) below the top bar; the card scrolls.
                .padding(top = if (keyboardOpen) 96.dp else 150.dp, bottom = if (keyboardOpen) 12.dp else 104.dp)
                .verticalScroll(rememberScrollState())
                .clip(RoundedCornerShape(20.dp))
                .background(card)
                .border(1.dp, line, RoundedCornerShape(20.dp))
                .testTag("page_sheet")
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "PAGES",
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = muted,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${pages.size} PAGE${if (pages.size > 1) "S" else ""}",
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = muted
                )
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onClose() }
                        .testTag("page_sheet_close")
                        .semantics { contentDescription = "Close pages sheet" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontFamily = Jakarta, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink)
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pages.forEachIndexed { i, page ->
                    val isActive = page.id == activeId
                    val board = boardsById[page.id]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(i) }
                            .testTag("page_thumb_$i")
                            .semantics { contentDescription = "Page ${i + 1}, ${page.name}" }
                            .padding(2.dp)
                    ) {
                        PageThumb(
                            page = page,
                            board = board,
                            nodes = nodes,
                            themeDark = themeDark,
                            active = isActive,
                            accentColor = accentColor
                        )
                        Text(
                            "${i + 1} · ${page.name}",
                            fontFamily = Jakarta,
                            fontSize = 9.5.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isActive) ink else muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SheetBtn("‹ Earlier", "Move page earlier", "page_move_earlier", enabled = index > 0, bg = btnBg, line = line, ink = ink, onClick = onMoveEarlier, modifier = Modifier.weight(1f))
                SheetBtn("Later ›", "Move page later", "page_move_later", enabled = index < pages.lastIndex, bg = btnBg, line = line, ink = ink, onClick = onMoveLater, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SheetBtn("+ Add page", "Add page", "page_add", primary = true, accent = accentColor, bg = btnBg, line = line, ink = Color.White, onClick = onAdd, modifier = Modifier.weight(1f))
                SheetBtn("Duplicate", "Duplicate page", "page_duplicate", bg = btnBg, line = line, ink = ink, onClick = onDuplicate, modifier = Modifier.weight(1f))
                SheetBtn("Delete", "Delete page", "page_delete", enabled = pages.size > 1, bg = btnBg, line = line, ink = Color(0xFFE5484D), onClick = onDelete, modifier = Modifier.weight(1f))
            }
            // Phase G5: master objects, each with a switch for the active page.
            val masterNodes = nodes.filter { it.master }
            if (masterNodes.isNotEmpty()) {
                Text(
                    "MASTER OBJECTS",
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = muted,
                    modifier = Modifier.fillMaxWidth()
                )
                masterNodes.forEach { n ->
                    val shown = activeId !in n.masterOffPages
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .toggleable(
                                value = shown,
                                role = Role.Switch,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onValueChange = { onMasterOnPage(n.id, it) }
                            )
                            .testTag("page_master_${n.id}")
                            .semantics {
                                contentDescription = "Show ${n.name.ifBlank { "master object" }} on page ${index + 1}"
                                stateDescription = if (shown) "On" else "Off"
                            }
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            n.name.ifBlank { "Master object" },
                            fontFamily = Jakarta,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (shown) "ON THIS PAGE" else "OFF THIS PAGE",
                            fontFamily = Mono,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            color = if (shown) accentColor else muted
                        )
                    }
                }
            }
            if (active != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Stepper(
                        label = "Margin",
                        value = active.marginLeft,
                        decA11y = "Decrease margin",
                        incA11y = "Increase margin",
                        decTag = "page_margin_dec",
                        incTag = "page_margin_inc",
                        ink = ink,
                        muted = muted,
                        bg = btnBg,
                        line = line,
                        step = 8f,
                        onChange = { onMargin(it) },
                        modifier = Modifier.weight(1f)
                    )
                    Stepper(
                        label = "Bleed",
                        value = active.bleed,
                        decA11y = "Decrease bleed",
                        incA11y = "Increase bleed",
                        decTag = "page_bleed_dec",
                        incTag = "page_bleed_inc",
                        ink = ink,
                        muted = muted,
                        bg = btnBg,
                        line = line,
                        step = 4f,
                        onChange = { onBleed(it) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "SIZE ${Math.round(active.width)} × ${Math.round(active.height)} PX · PAGE ${index + 1} OF ${pages.size}",
                    fontFamily = Mono,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                    color = muted
                )
                // Page size editor: size presets and width / height fields for the active page only.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.inkstudio.data.PageModel.SIZE_PRESETS.forEachIndexed { i, preset ->
                        val selected = Math.round(active.width) == Math.round(preset.width) &&
                            Math.round(active.height) == Math.round(preset.height)
                        val a11y = "Set page size to ${preset.name}, ${Math.round(preset.width)} by ${Math.round(preset.height)}"
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) Color.Transparent else btnBg)
                                .border(if (selected) 1.5.dp else 1.dp, if (selected) accentColor else line, RoundedCornerShape(13.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSize(preset.width, preset.height) }
                                .testTag("page_size_preset_$i")
                                .semantics { contentDescription = a11y }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${preset.name} ${Math.round(preset.width)}×${Math.round(preset.height)}",
                                fontFamily = Jakarta,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) accentColor else ink,
                                maxLines = 1
                            )
                        }
                    }
                }
                var wText by remember(active.id, active.width) { mutableStateOf(Math.round(active.width).toString()) }
                var hText by remember(active.id, active.height) { mutableStateOf(Math.round(active.height).toString()) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SizeField(
                        label = "W",
                        value = wText,
                        a11y = "Page width",
                        tag = "page_width_field",
                        ink = ink,
                        muted = muted,
                        bg = btnBg,
                        line = line,
                        onChange = { wText = it.filter { ch -> ch.isDigit() }.take(4) },
                        modifier = Modifier.weight(1f)
                    )
                    SizeField(
                        label = "H",
                        value = hText,
                        a11y = "Page height",
                        tag = "page_height_field",
                        ink = ink,
                        muted = muted,
                        bg = btnBg,
                        line = line,
                        onChange = { hText = it.filter { ch -> ch.isDigit() }.take(4) },
                        modifier = Modifier.weight(1f)
                    )
                    val wVal = wText.toFloatOrNull()
                    val hVal = hText.toFloatOrNull()
                    val canApply = wVal != null && hVal != null &&
                        (Math.round(wVal) != Math.round(active.width) || Math.round(hVal) != Math.round(active.height))
                    SheetBtn(
                        label = "Apply size",
                        a11y = "Apply page size",
                        tag = "page_size_apply",
                        enabled = canApply,
                        primary = true,
                        accent = accentColor,
                        bg = btnBg,
                        line = line,
                        ink = Color.White,
                        onClick = { if (wVal != null && hVal != null) onSize(wVal, hVal) },
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }
        }
    }
}

/** Width / height field of the page size editor: numeric keyboard, 48 dp tall. */
@Composable
private fun SizeField(
    label: String,
    value: String,
    a11y: String,
    tag: String,
    ink: Color,
    muted: Color,
    bg: Color,
    line: Color,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.dp, line, RoundedCornerShape(13.dp))
            .padding(horizontal = 8.dp)
    ) {
        Text(label, fontFamily = Mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = muted)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = ink, fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(ink),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .weight(1f)
                .padding(start = 6.dp)
                .testTag(tag)
                .semantics { contentDescription = a11y }
        )
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Float,
    decA11y: String,
    incA11y: String,
    decTag: String,
    incTag: String,
    ink: Color,
    muted: Color,
    bg: Color,
    line: Color,
    step: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text("$label ${Math.round(value)}", fontFamily = Mono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = muted, maxLines = 1)
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onChange(value - step) }
                .testTag(decTag)
                .semantics { contentDescription = decA11y },
            contentAlignment = Alignment.Center
        ) {
            Text("−", fontFamily = Jakarta, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ink)
        }
        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onChange(value + step) }
                .testTag(incTag)
                .semantics { contentDescription = incA11y },
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontFamily = Jakarta, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ink)
        }
        Box(Modifier.width(1.dp).height(20.dp).background(line))
    }
}

@Composable
private fun SheetBtn(
    label: String,
    a11y: String,
    tag: String,
    bg: Color,
    line: Color,
    ink: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    accent: Color = Color.Unspecified,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(13.dp))
            .background(if (primary) accent else bg)
            .border(1.dp, if (primary) accent else line, RoundedCornerShape(13.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled
            ) { onClick() }
            .testTag(tag)
            .semantics { contentDescription = a11y }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
    }
}

/** Small low-detail preview of one page: flat fills and text bars, drawn from the page's nodes. */
@Composable
private fun PageThumb(
    page: Page,
    board: Artboard?,
    nodes: List<SceneNode>,
    themeDark: Boolean,
    active: Boolean,
    accentColor: Color
) {
    val shape = RoundedCornerShape(8.dp)
    val aspect = if (page.height > 0f) (page.width / page.height).coerceIn(0.3f, 2.2f) else 0.56f
    val thumbHeight: Dp = 96.dp
    val thumbWidth: Dp = (thumbHeight * aspect).coerceIn(48.dp, 140.dp)
    val pageBg = if (themeDark) Color(0xFF101013) else Color(0xFFF8F7F4)
    val outline = if (active) accentColor else if (themeDark) Color(0x40F2EEE6) else Color(0x26121211)
    Box(
        modifier = Modifier
            .width(thumbWidth)
            .height(thumbHeight)
            .clip(shape)
            .background(pageBg)
            .border(if (active) 2.dp else 1.dp, outline, shape)
            .testTag("page_thumb_box_${page.id}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val b = board
            val bx = b?.x ?: 0f
            val by = b?.y ?: 0f
            val sx = size.width / page.width.coerceAtLeast(1f)
            val sy = size.height / page.height.coerceAtLeast(1f)
            nodes.forEach { n ->
                val owner = n.artboardId.ifBlank { b?.id ?: "" }
                if (owner != page.id || !n.visible) return@forEach
                val col = runCatching { Color(android.graphics.Color.parseColor(n.fill.solidHex)) }.getOrNull()
                    ?: Color(0xFF9CA3AF)
                if (n.type == NodeType.TEXT) {
                    val bh = (n.height * 0.34f * sy).coerceAtLeast(1.2f)
                    drawRoundRect(
                        col.copy(alpha = 0.75f),
                        Offset((n.x - bx) * sx, (n.y - by) * sy + n.height * sy * 0.16f),
                        Size(n.width * sx * 0.82f, bh),
                        CornerRadius(bh / 2f, bh / 2f)
                    )
                    drawRoundRect(
                        col.copy(alpha = 0.55f),
                        Offset((n.x - bx) * sx, (n.y - by) * sy + n.height * sy * 0.60f),
                        Size(n.width * sx * 0.56f, bh),
                        CornerRadius(bh / 2f, bh / 2f)
                    )
                } else {
                    val r = n.cornerRadius.coerceIn(0f, minOf(n.width, n.height) / 2f) * minOf(sx, sy)
                    drawRoundRect(
                        col.copy(alpha = 0.85f),
                        Offset((n.x - bx) * sx, (n.y - by) * sy),
                        Size((n.width * sx).coerceAtLeast(0f), (n.height * sy).coerceAtLeast(0f)),
                        CornerRadius(r, r)
                    )
                }
            }
        }
    }
}

/**
 * Phase G2: a one-tap frame chip above the page pill. "Link to this frame" links a newly
 * drawn frame to the full frame next to it; "Unlink frame" removes a frame's link.
 */
@Composable
fun FrameLinkChip(
    label: String,
    tag: String,
    themeDark: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val surface = if (themeDark) Color(0xFF1C1C20) else Color(0xFFFFFFFF)
    val ink = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF13151A)
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = 152.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(surface)
                .border(1.5.dp, accentColor, RoundedCornerShape(24.dp))
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = label,
                color = ink,
                fontFamily = Jakarta,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clickable(onClick = onClick)
                    .testTag(tag)
                    .semantics { contentDescription = label }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            )
            onDismiss?.let { dismiss ->
                Text(
                    text = "✕",
                    color = ink.copy(alpha = 0.7f),
                    fontFamily = Jakarta,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clickable(onClick = dismiss)
                        .testTag("${tag}_dismiss")
                        .semantics { contentDescription = "Dismiss" }
                        .padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                )
            }
        }
    }
}
