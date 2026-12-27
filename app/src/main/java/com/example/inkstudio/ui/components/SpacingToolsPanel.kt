package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.touch.SpacingAlign
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingFrom
import com.example.inkstudio.engine.touch.SpacingMode
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private enum class NumField { GAP, COUNT_X, COUNT_Y, OFFSET_X, OFFSET_Y }

private fun fmt(value: Float): String =
    if (kotlin.math.abs(value - value.roundToInt()) < 0.05f) value.roundToInt().toString()
    else String.format(Locale.US, "%.1f", value)

/**
 * Compact section for the two Phase A tools, shown in the bottom panel area above
 * the dock. It is never a new screen: Even spacing and Step and repeat both live
 * in this one card and close back to the canvas.
 *
 * Every touch target is at least 48 dp. Numeric values can be typed on the small
 * number pad (tap) or scrubbed (horizontal drag).
 */
@Composable
fun SpacingToolsPanel(
    state: StudioUiState,
    onSpacingAxis: (SpacingAxis) -> Unit,
    onSpacingMode: (SpacingMode) -> Unit,
    onSpacingFrom: (SpacingFrom) -> Unit,
    onSpacingAlign: (SpacingAlign) -> Unit,
    onSpacingGap: (Float) -> Unit,
    onApplySpacing: () -> Unit,
    onCancelSpacing: () -> Unit,
    onRepeatGrid: (Boolean) -> Unit,
    onRepeatCountX: (Int) -> Unit,
    onRepeatCountY: (Int) -> Unit,
    onRepeatDx: (Float) -> Unit,
    onRepeatDy: (Float) -> Unit,
    onRepeatLive: (Boolean) -> Unit,
    onApplyRepeat: () -> Unit,
    onCancelRepeat: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.spacingOpen && !state.repeatOpen) return
    var activeField by remember { mutableStateOf<NumField?>(null) }
    var buffer by remember { mutableStateOf("") }
    LaunchedEffect(state.spacingOpen, state.repeatOpen) {
        activeField = null
        buffer = ""
    }

    val surface = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val errorColor = MaterialTheme.colorScheme.error

    fun openField(field: NumField, initial: String) {
        activeField = field
        buffer = initial
    }

    fun keyPress(key: String) {
        if (key == "back") {
            buffer = buffer.dropLast(1)
        } else if (key == ".") {
            if (!buffer.contains(".")) buffer = if (buffer.isEmpty()) "0." else buffer + "."
        } else if (key.length == 1 && key[0].isDigit()) {
            if (buffer.length < 7) buffer = if (buffer == "0") key else buffer + key
        }
    }

    fun commitBuffer() {
        val parsed = buffer.toFloatOrNull() ?: 0f
        when (activeField) {
            NumField.GAP -> onSpacingGap(parsed)
            NumField.COUNT_X -> onRepeatCountX(parsed.roundToInt().coerceAtLeast(1))
            NumField.COUNT_Y -> onRepeatCountY(parsed.roundToInt().coerceAtLeast(1))
            NumField.OFFSET_X -> onRepeatDx(parsed)
            NumField.OFFSET_Y -> onRepeatDy(parsed)
            null -> Unit
        }
        activeField = null
        buffer = ""
    }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 10.dp, end = 10.dp, bottom = 116.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(surface.copy(alpha = 0.98f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag(if (state.spacingOpen) "spacing_panel" else "repeat_panel"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (state.spacingOpen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "EVEN SPACING",
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = accent,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${state.spacingOrder.size} OBJECTS",
                        fontFamily = Mono,
                        fontSize = 9.sp,
                        color = ink.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("spacing_count")
                    )
                    PanelClose(tag = "spacing_close", description = "Close even spacing", ink = ink) {
                        activeField = null
                        onCancelSpacing()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("Horizontal", state.spacingAxis == SpacingAxis.HORIZONTAL, "spacing_axis_h", accent, onAccent, ink, line) {
                        onSpacingAxis(SpacingAxis.HORIZONTAL)
                    }
                    Chip("Vertical", state.spacingAxis == SpacingAxis.VERTICAL, "spacing_axis_v", accent, onAccent, ink, line) {
                        onSpacingAxis(SpacingAxis.VERTICAL)
                    }
                    if (state.spacingMode == SpacingMode.FIXED_STEP) {
                        Text(
                            "step ${fmt(state.spacingStep)}",
                            fontFamily = Mono,
                            fontSize = 9.sp,
                            color = ink.copy(alpha = 0.6f),
                            modifier = Modifier.testTag("spacing_step")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("Equal gaps", state.spacingMode == SpacingMode.EQUAL_GAPS, "spacing_mode_equal", accent, onAccent, ink, line) {
                        onSpacingMode(SpacingMode.EQUAL_GAPS)
                    }
                    Chip("Fixed step", state.spacingMode == SpacingMode.FIXED_STEP, "spacing_mode_step", accent, onAccent, ink, line) {
                        onSpacingMode(SpacingMode.FIXED_STEP)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RowLabel("From", ink)
                    Chip("First", state.spacingFrom == SpacingFrom.FIRST, "spacing_from_first", accent, onAccent, ink, line) { onSpacingFrom(SpacingFrom.FIRST) }
                    Chip("Last", state.spacingFrom == SpacingFrom.LAST, "spacing_from_last", accent, onAccent, ink, line) { onSpacingFrom(SpacingFrom.LAST) }
                    Chip("Center", state.spacingFrom == SpacingFrom.CENTER, "spacing_from_center", accent, onAccent, ink, line) { onSpacingFrom(SpacingFrom.CENTER) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RowLabel("Align", ink)
                    Chip("Left", state.spacingAlign == SpacingAlign.START, "spacing_align_start", accent, onAccent, ink, line) { onSpacingAlign(SpacingAlign.START) }
                    Chip("Center", state.spacingAlign == SpacingAlign.CENTER, "spacing_align_center", accent, onAccent, ink, line) { onSpacingAlign(SpacingAlign.CENTER) }
                    Chip("Right", state.spacingAlign == SpacingAlign.END, "spacing_align_end", accent, onAccent, ink, line) { onSpacingAlign(SpacingAlign.END) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumBox(
                        label = "GAP",
                        value = if (activeField == NumField.GAP) buffer.ifEmpty { "0" } else fmt(state.spacingGap),
                        tag = "spacing_gap",
                        active = activeField == NumField.GAP,
                        accent = accent,
                        ink = ink,
                        line = line,
                        onTap = { openField(NumField.GAP, fmt(state.spacingGap)) },
                        onScrub = { dp -> onSpacingGap((state.spacingGap + dp).coerceAtLeast(0f)) }
                    )
                    PanelButton(
                        text = if (state.spacingError == null) "Apply gap ${fmt(state.spacingGap)}" else "Apply",
                        tag = "spacing_apply",
                        primary = true,
                        enabled = state.spacingError == null,
                        accent = accent,
                        onAccent = onAccent,
                        line = line,
                        ink = ink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            activeField = null
                            onApplySpacing()
                        }
                    )
                }
                state.spacingError?.let { err ->
                    Text(
                        err,
                        fontFamily = Jakarta,
                        fontSize = 12.sp,
                        color = errorColor,
                        modifier = Modifier.testTag("spacing_error")
                    )
                }
                if (activeField == NumField.GAP) {
                    NumberPad(buffer, accent, ink, line, onAccent, ::keyPress, ::commitBuffer)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "STEP AND REPEAT",
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = accent,
                        modifier = Modifier.weight(1f)
                    )
                    PanelClose(tag = "repeat_close", description = "Close step and repeat", ink = ink) {
                        activeField = null
                        onCancelRepeat()
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("Row", !state.repeatGrid, "repeat_mode_row", accent, onAccent, ink, line) { onRepeatGrid(false) }
                    Chip("Grid", state.repeatGrid, "repeat_mode_grid", accent, onAccent, ink, line) { onRepeatGrid(true) }
                    NumBox(
                        label = if (state.repeatGrid) "COLS" else "COUNT",
                        value = if (activeField == NumField.COUNT_X) buffer.ifEmpty { "0" } else state.repeatCountX.toString(),
                        tag = "repeat_count_x",
                        active = activeField == NumField.COUNT_X,
                        accent = accent, ink = ink, line = line,
                        onTap = { openField(NumField.COUNT_X, state.repeatCountX.toString()) },
                        onScrub = { dp -> onRepeatCountX((state.repeatCountX + dp / 12f).roundToInt().coerceAtLeast(1)) }
                    )
                    if (state.repeatGrid) {
                        NumBox(
                            label = "ROWS",
                            value = if (activeField == NumField.COUNT_Y) buffer.ifEmpty { "0" } else state.repeatCountY.toString(),
                            tag = "repeat_count_y",
                            active = activeField == NumField.COUNT_Y,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(NumField.COUNT_Y, state.repeatCountY.toString()) },
                            onScrub = { dp -> onRepeatCountY((state.repeatCountY + dp / 12f).roundToInt().coerceAtLeast(1)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    NumBox(
                        label = "OFFSET X",
                        value = if (activeField == NumField.OFFSET_X) buffer.ifEmpty { "0" } else fmt(state.repeatDx),
                        tag = "repeat_dx",
                        active = activeField == NumField.OFFSET_X,
                        accent = accent, ink = ink, line = line,
                        onTap = { openField(NumField.OFFSET_X, fmt(state.repeatDx)) },
                        onScrub = { dp -> onRepeatDx(state.repeatDx + dp) }
                    )
                    NumBox(
                        label = "OFFSET Y",
                        value = if (activeField == NumField.OFFSET_Y) buffer.ifEmpty { "0" } else fmt(state.repeatDy),
                        tag = "repeat_dy",
                        active = activeField == NumField.OFFSET_Y,
                        accent = accent, ink = ink, line = line,
                        onTap = { openField(NumField.OFFSET_Y, fmt(state.repeatDy)) },
                        onScrub = { dp -> onRepeatDy(state.repeatDy + dp) }
                    )
                    Column(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onRepeatLive(!state.repeatLive) }
                            .semantics { contentDescription = "Live preview copies while dragging" }
                            .testTag("repeat_live"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Live", fontFamily = Mono, fontSize = 9.sp, color = ink.copy(alpha = 0.7f))
                        Switch(
                            checked = state.repeatLive,
                            onCheckedChange = { onRepeatLive(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = onAccent, checkedTrackColor = accent)
                        )
                    }
                }
                if (state.repeatLive) {
                    Text(
                        "Drag the object on the board to set the offset",
                        fontFamily = Jakarta,
                        fontSize = 11.sp,
                        color = ink.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("repeat_hint")
                    )
                }
                state.repeatError?.let { err ->
                    Text(err, fontFamily = Jakarta, fontSize = 12.sp, color = errorColor, modifier = Modifier.testTag("repeat_error"))
                }
                state.repeatNote?.let { note ->
                    Text(note, fontFamily = Jakarta, fontSize = 11.sp, color = accent, modifier = Modifier.testTag("repeat_note"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PanelButton(
                        text = "Cancel",
                        tag = "repeat_cancel",
                        primary = false,
                        enabled = true,
                        accent = accent, onAccent = onAccent, line = line, ink = ink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            activeField = null
                            onCancelRepeat()
                        }
                    )
                    PanelButton(
                        text = if (state.repeatAppliedCopies > 0) "Add ${state.repeatAppliedCopies} copies" else "Add copies",
                        tag = "repeat_apply",
                        primary = true,
                        enabled = state.repeatError == null && state.repeatAppliedCopies > 0,
                        accent = accent, onAccent = onAccent, line = line, ink = ink,
                        modifier = Modifier.weight(1.4f),
                        onClick = {
                            activeField = null
                            onApplyRepeat()
                        }
                    )
                }
                if (activeField == NumField.COUNT_X || activeField == NumField.COUNT_Y ||
                    activeField == NumField.OFFSET_X || activeField == NumField.OFFSET_Y
                ) {
                    NumberPad(buffer, accent, ink, line, onAccent, ::keyPress, ::commitBuffer)
                }
            }
        }
    }
}

/** Numbered dots 1..n over the selected items for the first 0.4 s after the panel opens. */
@Composable
fun SpacingNumberedDots(state: StudioUiState, modifier: Modifier = Modifier) {
    if (!state.spacingOpen) return
    var visible by remember(state.spacingOpen) { mutableStateOf(true) }
    LaunchedEffect(state.spacingOpen) {
        delay(400)
        visible = false
    }
    if (!visible) return
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val boxes = state.spacingOrder.mapNotNull { id -> state.nodes.firstOrNull { it.id == id } }
    Box(modifier.fillMaxSize()) {
        boxes.forEachIndexed { index, n ->
            val p = canvasWorldToScreen(
                CanvasPoint(n.x + n.width / 2f, n.y + n.height / 2f),
                state.viewport,
                state.artboard,
                state.canvasWidthDp,
                state.canvasHeightDp
            )
            Box(
                modifier = Modifier
                    .offset(x = (p.x - 14f).dp, y = (p.y - 14f).dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(1.5.dp, onAccent.copy(alpha = 0.85f), CircleShape)
                    .semantics { contentDescription = "Spacing order ${index + 1}" }
                    .testTag("spacing_dot_${index + 1}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${index + 1}",
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = onAccent,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun RowLabel(text: String, ink: Color) {
    Text(
        text.uppercase(),
        fontFamily = Mono,
        fontSize = 9.sp,
        letterSpacing = 0.6.sp,
        color = ink.copy(alpha = 0.6f),
        modifier = Modifier.widthIn(min = 36.dp)
    )
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    tag: String,
    accent: Color,
    onAccent: Color,
    ink: Color,
    line: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent else Color.Transparent)
            .border(1.dp, if (selected) accent else line, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = text
                role = Role.Button
            }
            .testTag(tag)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) onAccent else ink,
            maxLines = 1
        )
    }
}

@Composable
private fun PanelButton(
    text: String,
    tag: String,
    primary: Boolean,
    enabled: Boolean,
    accent: Color,
    onAccent: Color,
    line: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> line.copy(alpha = 0.35f)
        primary -> accent
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> ink.copy(alpha = 0.45f)
        primary -> onAccent
        else -> ink
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, if (primary && enabled) accent else line, RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = text
                role = Role.Button
            }
            .testTag(tag)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = Jakarta, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
    }
}

@Composable
private fun PanelClose(tag: String, description: String, ink: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text("✕", fontFamily = Jakarta, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink.copy(alpha = 0.8f))
    }
}

@Composable
private fun NumBox(
    label: String,
    value: String,
    tag: String,
    active: Boolean,
    accent: Color,
    ink: Color,
    line: Color,
    onTap: () -> Unit,
    onScrub: (Float) -> Unit
) {
    val density = LocalDensity.current.density
    Column(verticalArrangement = Arrangement.Center) {
        Text(label, fontFamily = Mono, fontSize = 8.5.sp, letterSpacing = 0.6.sp, color = ink.copy(alpha = 0.6f))
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .heightIn(min = 48.dp)
                .widthIn(min = 72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) accent.copy(alpha = 0.18f) else Color.Transparent)
                .border(1.dp, if (active) accent else line, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTap
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        onScrub(dragAmount / density)
                    }
                }
                .semantics {
                    contentDescription = "$label $value. Tap to type, drag to change"
                    role = Role.Button
                }
                .testTag(tag)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(value, fontFamily = Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        }
    }
}

@Composable
private fun NumberPad(
    buffer: String,
    accent: Color,
    ink: Color,
    line: Color,
    onAccent: Color,
    onKey: (String) -> Unit,
    onDone: () -> Unit
) {
    val keys = listOf(
        "7", "8", "9", "⌫",
        "4", "5", "6", "0",
        "1", "2", "3", "Done"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .testTag("spacing_number_pad")
    ) {
        keys.chunked(4).forEach { rowKeys ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                rowKeys.forEach { key ->
                    val isDone = key == "Done"
                    val isBack = key == "⌫"
                    val bg = if (isDone) accent else ink.copy(alpha = 0.06f)
                    val fg = if (isDone) onAccent else ink
                    Box(
                        modifier = Modifier
                            .weight(if (isDone) 1.6f else 1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(1.dp, if (isDone) accent else line.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                when {
                                    isDone -> onDone()
                                    isBack -> onKey("back")
                                    else -> onKey(key)
                                }
                            }
                            .semantics {
                                contentDescription = when {
                                    isDone -> "Done typing ${buffer.ifEmpty { "0" }}"
                                    isBack -> "Backspace"
                                    else -> key
                                }
                                role = Role.Button
                            }
                            .testTag(if (isDone) "pad_done" else if (isBack) "pad_back" else "pad_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            key,
                            fontFamily = if (isDone) Jakarta else Mono,
                            fontSize = if (isDone) 13.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}
