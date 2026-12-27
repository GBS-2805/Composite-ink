package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PrototypeMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.ui.sheets.SheetSlider
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.PrototypeTrigger
import com.example.inkstudio.model.SavedComponent
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.sheets.ColorPickTarget
import com.example.inkstudio.ui.sheets.SheetColorPickerDialog
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import kotlin.math.roundToInt

/** Lightweight palette bundle so Pass 6 cards stay decoupled from sheet internals. */
data class Pass6CardColors(
    val bg: Color,
    val card: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color
)

@Composable
private fun CardSectionHeader(title: String, meta: String, colors: Pass6CardColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontFamily = Mono,
            fontSize = 10.5.sp,
            letterSpacing = 0.9.sp,
            fontWeight = FontWeight.Medium,
            color = colors.muted
        )
        Text(
            text = meta,
            fontFamily = Mono,
            fontSize = 10.5.sp,
            color = colors.muted
        )
    }
}

@Composable
private fun Pass6PillChip(
    label: String,
    active: Boolean,
    colors: Pass6CardColors,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (active) colors.ink else colors.bg)
            .border(1.dp, if (active) Color.Transparent else colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) colors.bg else colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PrototypeLinkCard(
    node: SceneNode,
    artboards: List<Artboard>,
    activeArtboardId: String,
    colors: Pass6CardColors,
    onSetLink: (String?, PrototypeTransition, PrototypeTrigger, Long) -> Unit,
    onSetStartBoard: (String) -> Unit,
    onPreview: () -> Unit
) {
    val otherBoards = artboards.filter { it.id != activeArtboardId }
    val activeBoard = artboards.firstOrNull { it.id == activeArtboardId }
    val isStartBoard = activeBoard?.isPrototypeStart == true || (artboards.none { it.isPrototypeStart } && artboards.firstOrNull()?.id == activeArtboardId)
    val currentTarget = node.linkTargetArtboardId
    val currentTrans = node.linkTransition
    val currentTrigger = node.linkTrigger
    val currentDelay = node.linkDelayMs
    val metaLabel = when {
        currentTarget == null -> "NONE"
        PrototypeMath.isBackTarget(currentTarget) -> "BACK · ${currentTrigger.label.uppercase()}"
        else -> "${currentTrigger.label.uppercase()} · ${currentTrans.label.uppercase()}"
    }
    CardSectionHeader(
        title = "PROTOTYPE LINK",
        meta = metaLabel,
        colors = colors
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "DESTINATION",
            fontFamily = Mono,
            fontSize = 10.sp,
            color = colors.muted
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Pass6PillChip(
                label = "None",
                active = currentTarget == null,
                colors = colors,
                tag = "proto_target_none",
                onClick = { onSetLink(null, currentTrans, currentTrigger, currentDelay) }
            )
            Pass6PillChip(
                label = "Back",
                active = PrototypeMath.isBackTarget(currentTarget),
                colors = colors,
                tag = "proto_target_back",
                onClick = { onSetLink(PrototypeMath.BACK_TARGET, currentTrans, currentTrigger, currentDelay) }
            )
            otherBoards.forEach { board ->
                Pass6PillChip(
                    label = board.name.ifBlank { "Board" },
                    active = currentTarget == board.id,
                    colors = colors,
                    tag = "proto_target_${board.id}",
                    onClick = { onSetLink(board.id, currentTrans, currentTrigger, currentDelay) }
                )
            }
        }
        if (otherBoards.isEmpty() && currentTarget == null) {
            Text(
                text = "Add another artboard to wire forward links, or link to Back.",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                color = colors.muted
            )
        }
        if (currentTarget != null) {
            Text(
                text = "TRIGGER",
                fontFamily = Mono,
                fontSize = 10.sp,
                color = colors.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                PrototypeTrigger.entries.forEach { trig ->
                    Pass6PillChip(
                        label = trig.label,
                        active = currentTrigger == trig,
                        colors = colors,
                        tag = "proto_trig_${trig.name.lowercase()}",
                        onClick = { onSetLink(currentTarget, currentTrans, trig, currentDelay) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (currentTrigger == PrototypeTrigger.AUTO_DELAY) {
                Text(
                    text = "AUTO DELAY",
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    color = colors.muted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PrototypeMath.AUTO_DELAY_PRESETS_MS.forEach { ms ->
                        Pass6PillChip(
                            label = PrototypeMath.formatDelayLabel(ms),
                            active = PrototypeMath.clampedDelayMs(currentDelay) == ms,
                            colors = colors,
                            tag = "proto_delay_$ms",
                            onClick = { onSetLink(currentTarget, currentTrans, currentTrigger, ms) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Text(
                text = "TRANSITION",
                fontFamily = Mono,
                fontSize = 10.sp,
                color = colors.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrototypeTransition.entries.forEach { tr ->
                    Pass6PillChip(
                        label = tr.label,
                        active = currentTrans == tr,
                        colors = colors,
                        tag = "proto_trans_${tr.name.lowercase()}",
                        onClick = { onSetLink(currentTarget, tr, currentTrigger, currentDelay) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isStartBoard) Color(0xFF10B981).copy(alpha = 0.16f) else colors.bg)
                .border(1.dp, if (isStartBoard) Color(0xFF10B981) else colors.line, RoundedCornerShape(10.dp))
                .clickable { onSetStartBoard(activeArtboardId) }
                .padding(horizontal = 10.dp)
                .semantics { contentDescription = if (isStartBoard) "This board is the prototype start screen" else "Set this board as prototype start screen" }
                .testTag("proto_set_start_board"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                Icons.Rounded.Flag,
                contentDescription = null,
                tint = if (isStartBoard) Color(0xFF10B981) else colors.muted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isStartBoard) "Start Board (Active)" else "Set as Start Board",
                fontFamily = Jakarta,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isStartBoard) colors.ink else colors.muted
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.accent)
                .clickable(onClick = onPreview)
                .semantics { contentDescription = "Launch interactive prototype preview" }
                .testTag("proto_preview_launch"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(
                text = "Preview Prototype",
                fontFamily = Jakarta,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
fun GradientStopEditorCard(
    node: SceneNode,
    colors: Pass6CardColors,
    onUpdateGradient: (LinearGradientFill, Boolean) -> Unit,
    onClearGradient: () -> Unit,
    onUpdateRadial: ((RadialGradientFill, Boolean) -> Unit)? = null
) {
    val linear = node.fill.gradient
    val radial = node.fill.radial
    val isRadial = radial != null
    val active = linear != null || radial != null
    var editingStopIdx by remember { mutableStateOf<Int?>(null) }
    val stops = (radial?.stops ?: linear?.stops)?.sortedBy { it.offset }.orEmpty()
    val angle = linear?.angle ?: 45f

    fun applyStops(next: List<GradientStop>, record: Boolean) {
        if (isRadial) {
            val r = radial ?: RadialGradientFill(next)
            onUpdateRadial?.invoke(r.copy(stops = next), record)
        } else if (linear != null) {
            onUpdateGradient(linear.copy(stops = next), record)
        }
    }

    CardSectionHeader(
        title = "GRADIENT",
        meta = when {
            radial != null -> "RADIAL · ${stops.size} STOPS"
            linear != null -> "LINEAR ${angle.roundToInt()}° · ${stops.size} STOPS"
            else -> "SOLID"
        },
        colors = colors
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!active) {
            val base = node.fill.solidHex.takeIf { it.startsWith("#") } ?: "#6366F1"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bg)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        onUpdateGradient(
                            LinearGradientFill(
                                angle = 45f,
                                stops = listOf(GradientStop(0f, base), GradientStop(1f, "#EC4899"))
                            ),
                            true
                        )
                    }
                    .testTag("gradient_enable_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                Icon(Icons.Rounded.Gradient, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                Text("Linear gradient", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            }
            if (onUpdateRadial != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.bg)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable {
                            onUpdateRadial(
                                RadialGradientFill(
                                    stops = listOf(GradientStop(0f, base), GradientStop(1f, "#EC4899")),
                                    cx = 0.5f,
                                    cy = 0.5f,
                                    radius = 0.5f
                                ),
                                true
                            )
                        }
                        .testTag("gradient_enable_radial_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.Gradient, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                    Text("Radial gradient", fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                }
            }
        } else {
            val previewColors = stops.map { parseHexColor(it.colorHex, colors.accent) }.let {
                if (it.size >= 2) it else listOf(colors.accent, colors.ink)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(previewColors))
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
            )
            if (onUpdateRadial != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Pass6PillChip(
                        label = "Linear",
                        active = !isRadial,
                        colors = colors,
                        tag = "gradient_type_linear",
                        onClick = {
                            if (isRadial && linear == null) {
                                onUpdateGradient(
                                    LinearGradientFill(angle = 45f, stops = stops.ifEmpty { listOf(GradientStop(0f, "#6366F1"), GradientStop(1f, "#EC4899")) }),
                                    true
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Pass6PillChip(
                        label = "Radial",
                        active = isRadial,
                        colors = colors,
                        tag = "gradient_type_radial",
                        onClick = {
                            if (!isRadial) {
                                onUpdateRadial(
                                    RadialGradientFill(
                                        stops = stops.ifEmpty { listOf(GradientStop(0f, "#6366F1"), GradientStop(1f, "#EC4899")) },
                                        cx = 0.5f,
                                        cy = 0.5f,
                                        radius = 0.5f
                                    ),
                                    true
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (isRadial) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("RADIAL", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
                    Text("Centre ${(radial!!.cx * 100).roundToInt()}%, ${(radial.cy * 100).roundToInt()}% · r ${(radial.radius * 100).roundToInt()}%", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
                }
            } else if (linear != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ANGLE", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
                    Text("${angle.roundToInt()}° · Drag handles on canvas", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
                }
                SheetSlider(
                    value = angle.coerceIn(0f, 360f),
                    min = 0f,
                    max = 360f,
                    onValueChange = { next ->
                        onUpdateGradient(linear.copy(angle = next), false)
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    accent = MaterialTheme.colorScheme.primary,
                    thumbRadius = 10.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("gradient_angle_slider")
                )
            }
            stops.forEachIndexed { idx, stop ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { editingStopIdx = idx }
                            .semantics { contentDescription = "Pick color for gradient stop ${idx + 1}" }
                            .testTag("gradient_stop_color_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(stop.colorHex, colors.accent))
                                .border(1.5.dp, colors.line, CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${stop.colorHex.uppercase()} · ${(stop.offset * 100).roundToInt()}%",
                            fontFamily = Mono,
                            fontSize = 10.5.sp,
                            color = colors.ink
                        )
                        SheetSlider(
                            value = stop.offset.coerceIn(0f, 1f),
                            min = 0f,
                            max = 1f,
                            onValueChange = { off ->
                                val next = stops.toMutableList()
                                next[idx] = stop.copy(offset = off)
                                applyStops(next.sortedBy { it.offset }, false)
                            },
                            trackColor = colors.line,
                            accent = colors.accent,
                            thumbRadius = 10.dp,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        )
                    }
                    if (stops.size > 2) {
                        IconButton(
                            onClick = {
                                val next = stops.filterIndexed { i, _ -> i != idx }
                                applyStops(next, true)
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("gradient_stop_delete_$idx")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Remove stop", tint = colors.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Pass6PillChip(
                    label = "+ Stop",
                    active = false,
                    colors = colors,
                    tag = "gradient_add_stop",
                    onClick = {
                        if (stops.size < 5) {
                            val next = (stops + GradientStop(0.5f, "#38BDF8")).sortedBy { it.offset }
                            applyStops(next, true)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                Pass6PillChip(
                    label = "Reverse",
                    active = false,
                    colors = colors,
                    tag = "gradient_reverse",
                    onClick = {
                        val next = stops.map { it.copy(offset = 1f - it.offset) }.sortedBy { it.offset }
                        applyStops(next, true)
                    },
                    modifier = Modifier.weight(1f)
                )
                Pass6PillChip(
                    label = "Solid",
                    active = false,
                    colors = colors,
                    tag = "gradient_clear",
                    onClick = onClearGradient,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    editingStopIdx?.let { idx ->
        val current = stops.getOrNull(idx)
        if (current != null) {
            SheetColorPickerDialog(
                target = ColorPickTarget(
                    key = "grad_stop_$idx",
                    label = "Gradient Stop ${idx + 1}",
                    current = current.colorHex,
                    isProp = false
                ),
                onDismiss = { editingStopIdx = null },
                onPick = { picked ->
                    val next = stops.toMutableList()
                    next[idx] = current.copy(colorHex = picked)
                    applyStops(next, true)
                    editingStopIdx = null
                }
            )
        }
    }
}

@Composable
fun StyleAndRepeatCard(
    hasCopiedStyle: Boolean,
    colors: Pass6CardColors,
    onCopyStyle: () -> Unit,
    onPasteStyle: () -> Unit,
    onSaveSymbol: () -> Unit,
    onRepeatGrid: (rows: Int, cols: Int, gapX: Float, gapY: Float) -> Unit,
    onRepeatRadial: (count: Int, radius: Float) -> Unit
) {
    var rows by remember { mutableIntStateOf(2) }
    var cols by remember { mutableIntStateOf(2) }
    var gap by remember { mutableFloatStateOf(16f) }
    var radialCount by remember { mutableIntStateOf(6) }
    var radialRadius by remember { mutableFloatStateOf(96f) }

    CardSectionHeader(title = "STYLE, SYMBOL & REPEAT", meta = "TOOLS", colors = colors)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ShortcutIconButton(
                label = "Copy",
                icon = Icons.Rounded.ContentCopy,
                enabled = true,
                colors = colors,
                tag = "inspector_copy_style",
                onClick = onCopyStyle,
                modifier = Modifier.weight(1f)
            )
            ShortcutIconButton(
                label = "Paste",
                icon = Icons.Rounded.ContentPaste,
                enabled = hasCopiedStyle,
                colors = colors,
                tag = "inspector_paste_style",
                onClick = onPasteStyle,
                modifier = Modifier.weight(1f)
            )
            ShortcutIconButton(
                label = "Symbol",
                icon = Icons.Rounded.BookmarkAdd,
                enabled = true,
                colors = colors,
                tag = "inspector_save_symbol",
                onClick = onSaveSymbol,
                modifier = Modifier.weight(1f)
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

        // Repeat Grid controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("REPEAT GRID", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
            Text("${rows}×${cols} · ${gap.roundToInt()}px gap", fontFamily = Mono, fontSize = 10.sp, color = colors.ink)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StepperMini("R", rows, 1, 6, colors, "repeat_rows") { rows = it }
            StepperMini("C", cols, 1, 6, colors, "repeat_cols") { cols = it }
            Pass6PillChip(
                label = "Grid",
                active = true,
                colors = colors,
                tag = "repeat_grid_apply",
                onClick = { onRepeatGrid(rows, cols, gap, gap) },
                modifier = Modifier.weight(1f)
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

        // Radial Duplicate controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("RADIAL DUPLICATE", fontFamily = Mono, fontSize = 10.sp, color = colors.muted)
            Text("$radialCount · R ${radialRadius.roundToInt()}px", fontFamily = Mono, fontSize = 10.sp, color = colors.ink)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StepperMini("N", radialCount, 3, 12, colors, "radial_count") { radialCount = it }
            StepperMini("R", radialRadius.roundToInt(), 32, 220, colors, "radial_radius", step = 16) {
                radialRadius = it.toFloat()
            }
            Pass6PillChip(
                label = "Radial",
                active = true,
                colors = colors,
                tag = "repeat_radial_apply",
                onClick = { onRepeatRadial(radialCount, radialRadius) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ShortcutIconButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    colors: Pass6CardColors,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) colors.bg else colors.bg.copy(alpha = 0.45f))
            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) colors.ink else colors.muted.copy(alpha = 0.5f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) colors.ink else colors.muted.copy(alpha = 0.5f),
            maxLines = 1
        )
    }
}

@Composable
private fun StepperMini(
    prefix: String,
    value: Int,
    min: Int,
    max: Int,
    colors: Pass6CardColors,
    tagPrefix: String,
    step: Int = 1,
    onValue: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.bg)
            .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onValue((value - step).coerceAtLeast(min)) },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("${tagPrefix}_minus")
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $prefix", tint = colors.ink, modifier = Modifier.size(14.dp))
        }
        Text(
            text = "$prefix:$value",
            fontFamily = Mono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.ink
        )
        IconButton(
            onClick = { onValue((value + step).coerceAtMost(max)) },
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("${tagPrefix}_plus")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $prefix", tint = colors.ink, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun SavedSymbolsStrip(
    symbols: List<SavedComponent>,
    colors: Pass6CardColors,
    onInsert: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    if (symbols.isEmpty()) return
    CardSectionHeader(title = "SAVED SYMBOLS", meta = "${symbols.size} LOCAL", colors = colors)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        symbols.forEach { comp ->
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(parseHexColor(comp.node.fill.solidHex, colors.accent))
                        .border(1.dp, colors.line, RoundedCornerShape(4.dp))
                )
                Text(
                    text = comp.name,
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clickable { onInsert(comp.id) }
                        .padding(vertical = 12.dp, horizontal = 2.dp)
                        .testTag("symbol_insert_${comp.id}")
                )
                IconButton(
                    onClick = { onDelete(comp.id) },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("symbol_delete_${comp.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${comp.name}", tint = colors.muted, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OneTapAnimationPresetsCard(
    colors: Pass6CardColors,
    onApplySimple: (MotionEngine.SimplePresetId) -> Unit,
    onApplyKinetic: (MotionEngine.KineticPresetId) -> Unit,
    onClear: () -> Unit
) {
    CardSectionHeader(title = "ONE-TAP MOTION PRESETS", meta = "INSTANT", colors = colors)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(colors.card)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MotionEngine.SimplePresetId.entries.forEach { preset ->
                Pass6PillChip(
                    label = preset.label,
                    active = false,
                    colors = colors,
                    tag = "preset_simple_${preset.name.lowercase()}",
                    onClick = { onApplySimple(preset) }
                )
            }
            MotionEngine.KineticPresetId.entries.forEach { preset ->
                Pass6PillChip(
                    label = preset.label,
                    active = false,
                    colors = colors,
                    tag = "preset_kinetic_${preset.name.lowercase()}",
                    onClick = { onApplyKinetic(preset) }
                )
            }
            Pass6PillChip(
                label = "Clear",
                active = false,
                colors = colors,
                tag = "preset_clear_kf",
                onClick = onClear
            )
        }
    }
}
