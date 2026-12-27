package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.AlignVerticalBottom
import androidx.compose.material.icons.rounded.AlignVerticalCenter
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.InspectorSubTab
import com.example.inkstudio.engine.QuickItemKind
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.sheets.ColorPickTarget
import com.example.inkstudio.ui.sheets.SheetColorPickerDialog
import com.example.inkstudio.ui.sheets.SheetSlider
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import kotlin.math.roundToInt

/**
 * Compact 4-tab switcher for phone-first Inspector navigation:
 * Layout · Style · Flow · Motion (replaces endless vertical scrolling).
 */
@Composable
fun InspectorSubTabBar(
    selected: InspectorSubTab,
    colors: Pass6CardColors,
    onSelect: (InspectorSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .padding(4.dp)
            .testTag("inspector_subtab_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        InspectorSubTab.entries.forEach { tab ->
            val active = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) colors.ink else Color.Transparent)
                    .clickable {
                        if (!active) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(tab)
                        }
                    }
                    .semantics { contentDescription = "${tab.label} inspector tab" }
                    .testTag("inspector_subtab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) colors.bg else colors.muted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Phone-first scrubbable numeric chip: drag left/right anywhere on the middle
 * label to dial values smoothly without opening the keyboard, or tap - / + to nudge.
 */
@Composable
fun ScrubMetricChip(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float = 1f,
    suffix: String = "",
    enabled: Boolean = true,
    colors: Pass6CardColors,
    tag: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) colors.card else colors.card.copy(alpha = 0.5f))
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnChange((latestValue - step).coerceIn(min, max))
            },
            enabled = enabled,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("${tag}_minus")
        ) {
            Icon(
                Icons.Rounded.Remove,
                contentDescription = "Decrease $label",
                tint = if (enabled) colors.muted else colors.muted.copy(alpha = 0.4f),
                modifier = Modifier.size(15.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .pointerInput(enabled, min, max, step) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragAccum += dragAmount
                            val pxPerStep = 6f
                            if (kotlin.math.abs(dragAccum) >= pxPerStep) {
                                val ticks = (dragAccum / pxPerStep).toInt()
                                dragAccum -= ticks * pxPerStep
                                val next = (latestValue + ticks * step).coerceIn(min, max)
                                if (next != latestValue) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnChange(next)
                                }
                            }
                        }
                    )
                }
                .semantics { contentDescription = "$label ${value.roundToInt()}$suffix, drag left or right to scrub" },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontFamily = Mono,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                color = colors.muted,
                maxLines = 1
            )
            Text(
                text = "${value.roundToInt()}$suffix",
                fontFamily = Mono,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) colors.ink else colors.muted,
                maxLines = 1
            )
        }
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnChange((latestValue + step).coerceIn(min, max))
            },
            enabled = enabled,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("${tag}_plus")
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = "Increase $label",
                tint = if (enabled) colors.muted else colors.muted.copy(alpha = 0.4f),
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

/** Order of the six align actions in the Inspector align cards (mockups 03, 21 and 30). */
val InspectorAlignOrder: List<AlignMode> = listOf(
    AlignMode.LEFT,
    AlignMode.CENTER_X,
    AlignMode.RIGHT,
    AlignMode.TOP,
    AlignMode.CENTER_Y,
    AlignMode.BOTTOM
)

private val InspectorAlignIcon: Map<AlignMode, ImageVector> = mapOf(
    AlignMode.LEFT to Icons.Rounded.AlignHorizontalLeft,
    AlignMode.CENTER_X to Icons.Rounded.AlignHorizontalCenter,
    AlignMode.RIGHT to Icons.Rounded.AlignHorizontalRight,
    AlignMode.TOP to Icons.Rounded.AlignVerticalTop,
    AlignMode.CENTER_Y to Icons.Rounded.AlignVerticalCenter,
    AlignMode.BOTTOM to Icons.Rounded.AlignVerticalBottom
)

private val InspectorAlignDescription: Map<AlignMode, String> = mapOf(
    AlignMode.LEFT to "Align left",
    AlignMode.CENTER_X to "Align center horizontally",
    AlignMode.RIGHT to "Align right",
    AlignMode.TOP to "Align top",
    AlignMode.CENTER_Y to "Align center vertically",
    AlignMode.BOTTOM to "Align bottom"
)

/**
 * Six-way align row shared by the single-layer Layout pane (mockups 03, 21, 30)
 * and the multi-select batch card. [tagPrefix] keeps the existing per-button tags
 * (`inspector_align_<mode>` / `batch_align_<mode>`).
 */
@Composable
fun AlignCard(
    colors: Pass6CardColors,
    onAlign: (AlignMode) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "inspector_align",
    framed: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (framed) Modifier
                    .clip(RoundedCornerShape(13.dp))
                    .background(colors.card)
                    .border(1.dp, colors.line, RoundedCornerShape(13.dp))
                else Modifier
            )
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        InspectorAlignOrder.forEachIndexed { index, mode ->
            if (index == 3) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(colors.line)
                )
            }
            IconButton(
                onClick = { onAlign(mode) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("${tagPrefix}_${mode.name.lowercase()}")
            ) {
                Icon(
                    InspectorAlignIcon.getValue(mode),
                    contentDescription = InspectorAlignDescription.getValue(mode),
                    tint = colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * One-tap pre-styled starter items + "Stay Open" pin toggle for fast multi-item
 * board building on phones.
 */
@Composable
fun QuickItemsStrip(
    stayOpen: Boolean,
    colors: Pass6CardColors,
    onToggleStayOpen: () -> Unit,
    onDropQuickItem: (QuickItemKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "QUICK ITEMS",
                    fontFamily = Mono,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink
                )
                Text(
                    text = "Auto-styled with your board colors",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = colors.muted
                )
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (stayOpen) colors.accent else colors.card)
                    .border(1.dp, if (stayOpen) Color.Transparent else colors.line, RoundedCornerShape(12.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleStayOpen()
                    }
                    .padding(horizontal = 12.dp)
                    .semantics {
                        contentDescription = if (stayOpen) "Keep drawer open after dropping items is on" else "Keep drawer open after dropping items is off"
                    }
                    .testTag("shapes_stay_open_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = if (stayOpen) Color(0xFF141417) else colors.muted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (stayOpen) "Pinned" else "Stay Open",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (stayOpen) Color(0xFF141417) else colors.ink,
                    maxLines = 1
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("quick_items_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickItemKind.entries.forEach { kind ->
                val icon = when (kind) {
                    QuickItemKind.CARD -> Icons.Rounded.ViewAgenda
                    QuickItemKind.BUTTON -> Icons.Rounded.SmartButton
                    QuickItemKind.HEADING -> Icons.Rounded.Title
                    else -> Icons.Rounded.Style
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.card)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDropQuickItem(kind)
                        }
                        .padding(horizontal = 12.dp)
                        .testTag("quick_item_${kind.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = kind.label,
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Phone-first batch editor shown when 2+ layers are selected.
 * Edit fill, opacity, corner radius, spacing, alignment, and style in one shot.
 */
@Composable
fun MultiSelectBatchCard(
    selectedNodes: List<SceneNode>,
    hasCopiedStyle: Boolean,
    colors: Pass6CardColors,
    onBatchFill: (String) -> Unit,
    onBatchOpacity: (Float, Boolean) -> Unit,
    onBatchRadius: (Float, Boolean) -> Unit,
    onBatchStrokeWidth: (Float) -> Unit,
    onBatchSpace: (Float, Boolean) -> Unit,
    onAlign: (AlignMode) -> Unit,
    onCopyStyle: () -> Unit,
    onPasteStyle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val first = selectedNodes.firstOrNull() ?: return
    var showFillPicker by remember { mutableStateOf(false) }
    var opacityDraft by remember(selectedNodes.size, first.id) { mutableFloatStateOf(first.opacity) }
    var radiusDraft by remember(selectedNodes.size, first.id) { mutableFloatStateOf(first.cornerRadius.coerceIn(0f, 80f)) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("multi_select_batch_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "BATCH STYLE · ${selectedNodes.size} LAYERS",
            fontFamily = Mono,
            fontSize = 10.5.sp,
            letterSpacing = 0.8.sp,
            color = colors.muted
        )

        // Fill & Copy/Paste Style row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable { showFillPicker = true }
                    .padding(horizontal = 10.dp)
                    .testTag("batch_fill_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(first.fill.solidHex, colors.accent))
                        .border(1.dp, colors.line, CircleShape)
                )
                Text("Fill All", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.ink, maxLines = 1)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable(onClick = onCopyStyle)
                    .testTag("batch_copy_style"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy style", tint = colors.ink, modifier = Modifier.size(14.dp))
                Text("Copy", fontFamily = Jakarta, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (hasCopiedStyle) colors.bg else colors.bg.copy(alpha = 0.45f))
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable(enabled = hasCopiedStyle, onClick = onPasteStyle)
                    .testTag("batch_paste_style"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    Icons.Rounded.ContentPaste,
                    contentDescription = "Paste style",
                    tint = if (hasCopiedStyle) colors.ink else colors.muted.copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "Paste",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasCopiedStyle) colors.ink else colors.muted.copy(alpha = 0.5f)
                )
            }
        }

        // Batch Opacity
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("OPACITY", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
            Text("${(opacityDraft * 100).roundToInt()}%", fontFamily = Mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.ink)
        }
        SheetSlider(
            value = opacityDraft,
            min = 0.1f,
            max = 1f,
            onValueChange = { v ->
                opacityDraft = v
                onBatchOpacity(v, false)
            },
            onValueChangeFinished = { onBatchOpacity(opacityDraft, true) },
            trackColor = colors.line,
            accent = colors.accent,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("batch_opacity_slider")
        )

        // Batch Corner Radius
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("CORNER RADIUS", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
            Text("${radiusDraft.roundToInt()}px", fontFamily = Mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = colors.ink)
        }
        SheetSlider(
            value = radiusDraft,
            min = 0f,
            max = 64f,
            onValueChange = { v ->
                radiusDraft = v
                onBatchRadius(v, false)
            },
            onValueChangeFinished = { onBatchRadius(radiusDraft, true) },
            trackColor = colors.line,
            accent = colors.accent,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("batch_radius_slider")
        )

        // Quick Stroke chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("STROKE", fontFamily = Mono, fontSize = 10.sp, color = colors.muted, modifier = Modifier.padding(end = 4.dp))
            listOf(0f, 1f, 2f, 4f).forEach { w ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bg)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable { onBatchStrokeWidth(w) }
                        .testTag("batch_stroke_${w.roundToInt()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (w == 0f) "None" else "${w.roundToInt()}px", fontFamily = Mono, fontSize = 10.5.sp, color = colors.ink)
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

        // 6-way Align bar (shared AlignCard, same order as the single-layer Layout pane)
        Text("ALIGN ALL", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
        AlignCard(
            colors = colors,
            onAlign = onAlign,
            modifier = Modifier.fillMaxWidth(),
            tagPrefix = "batch_align",
            framed = false
        )

        // Quick Spacing / Gap packing
        Text("STACK WITH GAP (VERTICAL)", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(0f, 8f, 16f, 24f).forEach { g ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bg)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable { onBatchSpace(g, false) }
                        .testTag("batch_gap_v_${g.roundToInt()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${g.roundToInt()}px", fontFamily = Mono, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                }
            }
        }
        Text("ROW WITH GAP (HORIZONTAL)", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf(0f, 8f, 16f, 24f).forEach { g ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bg)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable { onBatchSpace(g, true) }
                        .testTag("batch_gap_h_${g.roundToInt()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${g.roundToInt()}px", fontFamily = Mono, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                }
            }
        }
    }

    if (showFillPicker) {
        SheetColorPickerDialog(
            target = ColorPickTarget(
                key = "batch_fill",
                label = "Fill ${selectedNodes.size} layers",
                current = first.fill.solidHex,
                isProp = false
            ),
            onDismiss = { showFillPicker = false },
            onPick = { picked ->
                showFillPicker = false
                onBatchFill(picked)
            }
        )
    }
}
