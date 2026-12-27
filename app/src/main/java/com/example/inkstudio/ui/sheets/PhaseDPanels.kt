package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.BlendMath
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.components.GridNumberPad
import com.example.inkstudio.ui.components.Pass6CardColors
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import kotlin.math.abs
import kotlin.math.roundToInt

internal val PHASE_DP_JAKARTA = FontFamily.SansSerif
internal val PHASE_DP_MONO = FontFamily.Monospace

/** Small one-tap chip used by the Phase D sections. Minimum 48 dp tall. */
@Composable
internal fun PhaseDChip(
    text: String,
    selected: Boolean,
    tag: String,
    accent: Color,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) accent else pal.bg)
            .border(1.dp, if (selected) accent else pal.line, RoundedCornerShape(13.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .testTag(tag)
            .semantics { contentDescription = text }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else pal.ink,
            maxLines = 1
        )
    }
}

private fun fmtRadius(v: Float): String = v.roundToInt().toString()

private val CORNER_LABELS = listOf("TL", "TR", "BR", "BL")

/**
 * Phase D item 4: the "Corners" section. Four independent values, link-all toggle,
 * a radius slider that snaps to whole numbers and a Smooth / Round mode. Tap a value
 * to open the number pad for that corner. Works in light and dark palettes.
 */
@Composable
internal fun CornersSection(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    pass6Colors: Pass6CardColors,
    modifier: Modifier = Modifier
) {
    val accent = pass6Colors.accent
    val radii = CornerMath.radiiOf(node)
    val maxR = CornerMath.maxRadius(node.width, node.height)
    val active = state.cornerActiveIndex.coerceIn(0, 3)
    var padIndex by remember { mutableStateOf(-1) }
    var buffer by remember { mutableStateOf("") }

    WebSecRow("CORNERS", "LIVE · DRAG DOTS ON BOARD", pal, modifier = modifier)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Four corner values. Tap one to pick it and open the number pad.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            for (i in 0 until 4) {
                val on = i == active || (node.cornerLink && radii[i] > 0.01f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (i == active) accent.copy(alpha = 0.16f) else pal.bg)
                        .border(
                            1.dp,
                            if (i == active) accent else pal.line,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            vm.setCornerActiveIndex(i)
                            padIndex = i
                            buffer = ""
                        }
                        .testTag("corner_value_${CORNER_LABELS[i].lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            CORNER_LABELS[i],
                            fontFamily = PHASE_DP_MONO,
                            fontSize = 9.sp,
                            letterSpacing = 0.6.sp,
                            color = pal.muted,
                            maxLines = 1
                        )
                        Text(
                            fmtRadius(radii[i]),
                            fontFamily = PHASE_DP_MONO,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (on && i == active) accent else pal.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        // Phase H3: one radius for all four corners at once, whatever the link chip says.
        val allSame = radii.tl == radii.tr && radii.tr == radii.br && radii.br == radii.bl
        val allBase = if (allSame) radii.tl else maxOf(radii.tl, radii.tr, radii.br, radii.bl)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "ALL CORNERS",
                fontFamily = PHASE_DP_JAKARTA,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.muted,
                modifier = Modifier.weight(1f)
            )
            CornerStepButton("−", "Decrease all four corners", "corner_all_minus", accent, pal) {
                vm.setCornerAllCorners((allBase - 1f).coerceAtLeast(0f), true)
            }
            Text(
                text = if (allSame) fmtRadius(radii.tl) else "Mixed",
                fontFamily = PHASE_DP_MONO,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 40.dp).testTag("corner_all_value")
            )
            CornerStepButton("+", "Increase all four corners", "corner_all_plus", accent, pal) {
                vm.setCornerAllCorners(allBase + 1f, true)
            }
        }
        // Link + curve mode.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PhaseDChip(
                text = if (node.cornerLink) "Link all: on" else "Link all: off",
                selected = node.cornerLink,
                tag = "corner_link",
                accent = accent, pal = pal,
                onClick = { vm.setCornerLink(!node.cornerLink) },
                modifier = Modifier.weight(1f)
            )
            PhaseDChip(
                text = "Round",
                selected = node.cornerMode != CornerMath.MODE_SMOOTH,
                tag = "corner_mode_round",
                accent = accent, pal = pal,
                onClick = { vm.setCornerMode(CornerMath.MODE_ROUND) },
                modifier = Modifier.weight(1f)
            )
            PhaseDChip(
                text = "Smooth",
                selected = node.cornerMode == CornerMath.MODE_SMOOTH,
                tag = "corner_mode_smooth",
                accent = accent, pal = pal,
                onClick = { vm.setCornerMode(CornerMath.MODE_SMOOTH) },
                modifier = Modifier.weight(1f)
            )
        }
        // Radius slider (whole numbers) + value readout. Link on edits all four;
        // link off edits the active corner.
        val sliderValue = if (node.cornerLink) radii.tl else radii[active]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "RADIUS",
                fontFamily = PHASE_DP_JAKARTA,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pal.muted,
                modifier = Modifier.testTag("corner_slider_label")
            )
            CornerRadiusSlider(
                value = sliderValue,
                max = maxR.coerceAtLeast(1f),
                accent = accent,
                pal = pal,
                onWhole = { whole, first ->
                    vm.setCornerRadius(if (node.cornerLink) active else active, whole, first)
                },
                modifier = Modifier.weight(1f).height(40.dp).testTag("corner_slider")
            )
            Text(
                fmtRadius(sliderValue),
                fontFamily = PHASE_DP_MONO,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = pal.ink,
                modifier = Modifier.testTag("corner_slider_value")
            )
        }
        Text(
            "Max ${fmtRadius(maxR)} px (half the shorter edge)",
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 11.sp,
            color = pal.muted,
            modifier = Modifier.testTag("corner_max_hint")
        )
        if (padIndex >= 0) {
            GridNumberPad(
                buffer = buffer,
                accent = accent,
                ink = pal.ink,
                line = pal.line,
                onAccent = Color.White,
                onKey = { key ->
                    when (key) {
                        "back" -> if (buffer.isNotEmpty()) buffer = buffer.dropLast(1)
                        else -> {
                            if (buffer.length < 5) {
                                val next = buffer + key
                                buffer = if (next.length > 1 && next.startsWith("0")) next.dropWhile { it == '0' }.ifEmpty { "0" } else next
                            }
                        }
                    }
                },
                onDone = {
                    val v = buffer.toFloatOrNull()
                    if (v != null) vm.setCornerRadius(padIndex, v, true)
                    padIndex = -1
                    buffer = ""
                }
            )
        }
    }
}

/** Slider on whole numbers. Calls onWhole(value, firstChangeOfGesture). */
@Composable
private fun CornerRadiusSlider(
    value: Float,
    max: Float,
    accent: Color,
    pal: WebSheetPalette,
    onWhole: (Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latest by rememberUpdatedState(onWhole)
    val latestValue by rememberUpdatedState(value)
    val maxRef by rememberUpdatedState(max)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = 8.dp.toPx().coerceAtMost(size.height / 2f - 0.5f)
            val trackH = 4.dp.toPx()
            val x0 = r
            val x1 = size.width - r
            val f = ((value / maxRef.coerceAtLeast(0.001f))).coerceIn(0f, 1f)
            val cx = x0 + (x1 - x0) * f
            drawRoundRect(
                color = pal.line,
                topLeft = Offset(x0, cy - trackH / 2f),
                size = Size(x1 - x0, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            if (cx > x0) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x0, cy - trackH / 2f),
                    size = Size(cx - x0, trackH),
                    cornerRadius = CornerRadius(trackH / 2f)
                )
            }
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(accent, radius = r, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(max) {
                    var first = true
                    val r = 8.dp.toPx()
                    sheetSliderGestures(
                        min = 0f,
                        max = maxRef,
                        thumbX = { v, w ->
                            val x0 = r
                            val x1 = (w - r).coerceAtLeast(x0 + 0.5f)
                            x0 + (x1 - x0) * (v / maxRef.coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                        },
                        valueAtX = { x, w -> ((x / w.coerceAtLeast(1f)).coerceIn(0f, 1f) * maxRef).roundToInt().toFloat() },
                        hitRadiusPx = r + 12.dp.toPx(),
                        currentValue = { latestValue },
                        onValueChange = { whole -> latest(whole, first); first = false },
                        onValueChangeFinished = { first = true }
                    )
                }
        )
    }
}

/**
 * Phase D item 5: the "Outline stroke" section. Join, cap, remove-stroke-after (default on),
 * keep-original, and one button that outlines every selected stroke in one tap.
 */
@Composable
internal fun OutlineStrokeSection(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    pass6Colors: Pass6CardColors,
    modifier: Modifier = Modifier
) {
    val accent = pass6Colors.accent
    WebSecRow("OUTLINE STROKE", "STROKE → FILLED PATH", pal, modifier = modifier)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "JOIN",
                fontFamily = PHASE_DP_MONO,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            listOf("miter", "round", "bevel").forEach { j ->
                PhaseDChip(
                    text = j.replaceFirstChar { it.uppercase() },
                    selected = state.outlineJoin == j,
                    tag = "outline_join_$j",
                    accent = accent, pal = pal,
                    onClick = { vm.setOutlineOptions(join = j) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                "CAP",
                fontFamily = PHASE_DP_MONO,
                fontSize = 9.sp,
                letterSpacing = 0.6.sp,
                color = pal.muted,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            listOf("butt", "round", "square").forEach { c ->
                PhaseDChip(
                    text = c.replaceFirstChar { it.uppercase() },
                    selected = state.outlineCap == c,
                    tag = "outline_cap_$c",
                    accent = accent, pal = pal,
                    onClick = { vm.setOutlineOptions(cap = c) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PhaseDChip(
                text = "Remove stroke after",
                selected = state.outlineRemoveStroke,
                tag = "outline_remove_stroke",
                accent = accent, pal = pal,
                onClick = { vm.setOutlineOptions(removeStroke = !state.outlineRemoveStroke) },
                modifier = Modifier.weight(1.4f)
            )
            PhaseDChip(
                text = "Keep original",
                selected = state.outlineKeepOriginal,
                tag = "outline_keep_original",
                accent = accent, pal = pal,
                onClick = { vm.setOutlineOptions(keepOriginal = !state.outlineKeepOriginal) },
                modifier = Modifier.weight(1f)
            )
        }
        MockBtn(
            label = "Outline stroke",
            style = MockBtnStyle.INK,
            pal = pal,
            onClick = { vm.outlineSelection() },
            modifier = Modifier.fillMaxWidth(),
            tag = "outline_stroke_button"
        )
        Text(
            "One tap outlines every selected stroke. Each dash becomes its own shape. Imported paths work the same way.",
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 11.sp,
            color = pal.muted
        )
    }
}

// ---- Phase E: offset path and blend ---------------------------------------------------

/** 48 dp action button with a TalkBack label. Primary uses the accent fill. */
@Composable
internal fun PhaseDAction(
    label: String,
    primary: Boolean,
    accent: Color,
    pal: WebSheetPalette,
    a11y: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (primary) accent else pal.bg)
            .border(1.dp, if (primary) accent else pal.line, RoundedCornerShape(13.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .semantics { contentDescription = a11y }
            .testTag(tag)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (primary) Color.White else pal.ink,
            maxLines = 1
        )
    }
}

/** Whole-number slider over [min]..[max]. Calls onWhole(value, firstChangeOfGesture). */
@Composable
private fun PhaseDUnitSlider(
    value: Float,
    min: Float,
    max: Float,
    accent: Color,
    pal: WebSheetPalette,
    a11y: String,
    onWhole: (Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latest by rememberUpdatedState(onWhole)
    val latestValue by rememberUpdatedState(value)
    Box(modifier = modifier.semantics { contentDescription = a11y }) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = 8.dp.toPx().coerceAtMost(size.height / 2f - 0.5f)
            val trackH = 4.dp.toPx()
            val x0 = r
            val x1 = size.width - r
            val span = (max - min).coerceAtLeast(0.001f)
            val f = ((value - min) / span).coerceIn(0f, 1f)
            val cx = x0 + (x1 - x0) * f
            drawRoundRect(color = pal.line, topLeft = Offset(x0, cy - trackH / 2f), size = Size(x1 - x0, trackH), cornerRadius = CornerRadius(trackH / 2f))
            if (cx > x0) {
                drawRoundRect(color = accent, topLeft = Offset(x0, cy - trackH / 2f), size = Size(cx - x0, trackH), cornerRadius = CornerRadius(trackH / 2f))
            }
            // Zero mark when the range crosses zero (offset slider).
            if (min < 0f && max > 0f) {
                val zx = x0 + (x1 - x0) * ((0f - min) / span)
                drawLine(pal.muted, Offset(zx, cy - 7.dp.toPx()), Offset(zx, cy + 7.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            }
            drawCircle(Color.White, radius = r, center = Offset(cx, cy))
            drawCircle(accent, radius = r, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(min, max) {
                    var first = true
                    val r = 8.dp.toPx()
                    sheetSliderGestures(
                        min = min,
                        max = max,
                        thumbX = { v, w ->
                            val x0 = r
                            val x1 = (w - r).coerceAtLeast(x0 + 0.5f)
                            x0 + (x1 - x0) * ((v - min) / (max - min).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
                        },
                        valueAtX = { x, w -> (min + (x / w.coerceAtLeast(1f)).coerceIn(0f, 1f) * (max - min)).roundToInt().toFloat() },
                        hitRadiusPx = r + 12.dp.toPx(),
                        currentValue = { latestValue },
                        onValueChange = { whole -> latest(whole, first); first = false },
                        onValueChangeFinished = { first = true }
                    )
                }
        )
    }
}

/** Signed whole-number readout formatted without a trailing .0. */
private fun fmtSigned(v: Float): String {
    val n = v.roundToInt()
    return if (n > 0) "+$n" else n.toString()
}

/**
 * Phase E item 9: "Offset" section. Signed delta slider (-100..+200 document units), a
 * value box that opens the number pad, Round / Sharp join, live preview on a copy and
 * "Make offset copy" / "Replace" buttons. One undo step per action.
 */
@Composable
internal fun OffsetSection(
    node: SceneNode,
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    pass6Colors: Pass6CardColors,
    modifier: Modifier = Modifier
) {
    val accent = pass6Colors.accent
    var padOpen by remember { mutableStateOf(false) }
    var buffer by remember { mutableStateOf("") }
    val delta = state.offsetDelta
    val signed = delta < 0f
    val msg = state.offsetMessage
    WebSecRow("OFFSET", "ONE SIDE · SIGNED DELTA", pal, modifier = modifier)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            // Value box: tap opens the number pad for the Delta in document units.
            Box(
                modifier = Modifier
                    .weight(1.25f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (padOpen) accent.copy(alpha = 0.16f) else pal.bg)
                    .border(1.dp, if (padOpen) accent else pal.line, RoundedCornerShape(11.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        padOpen = !padOpen
                        buffer = ""
                    }
                    .semantics { contentDescription = "Offset value ${fmtSigned(delta)}. Tap to type a number" }
                    .testTag("offset_value"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("OFFSET", fontFamily = PHASE_DP_MONO, fontSize = 9.sp, letterSpacing = 0.6.sp, color = pal.muted, maxLines = 1)
                    Text(fmtSigned(delta), fontFamily = PHASE_DP_MONO, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, modifier = Modifier.testTag("offset_value_text"))
                }
            }
            PhaseDChip(
                text = if (signed) "Shrink −" else "Grow +",
                selected = signed,
                tag = "offset_sign",
                accent = accent, pal = pal,
                onClick = { vm.setOffsetDelta(if (signed) abs(delta) else -abs(delta)) },
                modifier = Modifier.weight(1f)
            )
            PhaseDChip(
                text = "Round",
                selected = state.offsetJoin == "round",
                tag = "offset_join_round",
                accent = accent, pal = pal,
                onClick = { vm.setOffsetJoin("round") },
                modifier = Modifier.weight(0.9f)
            )
            PhaseDChip(
                text = "Sharp",
                selected = state.offsetJoin == "sharp",
                tag = "offset_join_sharp",
                accent = accent, pal = pal,
                onClick = { vm.setOffsetJoin("sharp") },
                modifier = Modifier.weight(0.9f)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("DELTA", fontFamily = PHASE_DP_JAKARTA, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = pal.muted)
            PhaseDUnitSlider(
                value = delta,
                min = -100f,
                max = 200f,
                accent = accent,
                pal = pal,
                a11y = "Offset slider. ${fmtSigned(delta)} document units. Between minus 100 and 200",
                onWhole = { whole, _ -> vm.setOffsetDelta(whole) },
                modifier = Modifier.weight(1f).height(40.dp).testTag("offset_slider")
            )
            Text(fmtSigned(delta), fontFamily = PHASE_DP_MONO, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.ink, modifier = Modifier.testTag("offset_slider_value"))
        }
        if (msg.isNotBlank()) {
            Text(
                msg,
                fontFamily = PHASE_DP_JAKARTA,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.testTag("offset_message")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            PhaseDAction(
                label = "Make offset copy",
                primary = true,
                accent = accent, pal = pal,
                a11y = "Make offset copy. Adds a new offset layer at ${fmtSigned(delta)}",
                tag = "offset_make_copy",
                onClick = { vm.offsetMakeCopy() },
                modifier = Modifier.weight(1.3f)
            )
            PhaseDAction(
                label = "Replace",
                primary = false,
                accent = accent, pal = pal,
                a11y = "Replace the selected shape with its offset at ${fmtSigned(delta)}",
                tag = "offset_replace",
                onClick = { vm.offsetReplace() },
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            "Closed shapes grow or shrink on all sides. Open paths make a band. The preview is a copy; nothing changes until you tap a button.",
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 11.sp,
            color = pal.muted
        )
        if (padOpen) {
            GridNumberPad(
                buffer = buffer,
                accent = accent,
                ink = pal.ink,
                line = pal.line,
                onAccent = Color.White,
                onKey = { key ->
                    when (key) {
                        "back" -> if (buffer.isNotEmpty()) buffer = buffer.dropLast(1)
                        else -> if (buffer.length < 4) {
                            val next = buffer + key
                            buffer = if (next.length > 1 && next.startsWith("0")) next.dropWhile { it == '0' }.ifEmpty { "0" } else next
                        }
                    }
                },
                onDone = {
                    val v = buffer.toFloatOrNull()
                    if (v != null) vm.setOffsetDelta(if (state.offsetDelta < 0f) -v else v)
                    padOpen = false
                    buffer = ""
                }
            )
        }
    }
}

/**
 * Phase E item 10: "Blend" section, shown when exactly two shapes are selected. Steps
 * 1..100 with a live preview, a warning above 60, the Blend button and, on every board
 * with motion settings, "Use as animation" which turns the same steps into keyframes.
 */
@Composable
internal fun BlendSection(
    state: StudioUiState,
    vm: StudioViewModel,
    pal: WebSheetPalette,
    pass6Colors: Pass6CardColors,
    modifier: Modifier = Modifier
) {
    val accent = pass6Colors.accent
    var padOpen by remember { mutableStateOf(false) }
    var buffer by remember { mutableStateOf("") }
    val steps = state.blendSteps.coerceIn(1, BlendMath.MAX_STEPS)
    WebSecRow("BLEND", "TWO SHAPES · N STEPS", pal, modifier = modifier)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (padOpen) accent.copy(alpha = 0.16f) else pal.bg)
                    .border(1.dp, if (padOpen) accent else pal.line, RoundedCornerShape(11.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        padOpen = !padOpen
                        buffer = ""
                    }
                    .semantics { contentDescription = "Blend steps $steps. Tap to type a number between 1 and 100" }
                    .testTag("blend_steps_value"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("STEPS", fontFamily = PHASE_DP_MONO, fontSize = 9.sp, letterSpacing = 0.6.sp, color = pal.muted, maxLines = 1)
                    Text(steps.toString(), fontFamily = PHASE_DP_MONO, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, modifier = Modifier.testTag("blend_steps_text"))
                }
            }
            PhaseDUnitSlider(
                value = steps.toFloat(),
                min = 1f,
                max = BlendMath.MAX_STEPS.toFloat(),
                accent = accent,
                pal = pal,
                a11y = "Blend steps slider. $steps steps. Between 1 and 100",
                onWhole = { whole, _ -> vm.setBlendSteps(whole.toInt()) },
                modifier = Modifier.weight(1f).height(40.dp).align(Alignment.CenterVertically).testTag("blend_slider")
            )
        }
        if (steps > BlendMath.WARN_STEPS) {
            Text(
                "Above ${BlendMath.WARN_STEPS} steps may be slow on a phone. The cap is ${BlendMath.MAX_STEPS}.",
                fontFamily = PHASE_DP_JAKARTA,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                modifier = Modifier.testTag("blend_warn")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            PhaseDAction(
                label = "Blend",
                primary = true,
                accent = accent, pal = pal,
                a11y = "Blend the two selected shapes with $steps steps",
                tag = "blend_button",
                onClick = { vm.blendSelection() },
                modifier = Modifier.weight(1f)
            )
            PhaseDAction(
                label = "Use as animation",
                primary = false,
                accent = accent, pal = pal,
                a11y = "Use as animation. Makes ${steps + 2} morph keyframes across the current board duration",
                tag = "blend_animation",
                onClick = { vm.blendAsAnimation() },
                modifier = Modifier.weight(1.3f)
            )
        }
        Text(
            "Both outlines resample to the same point count and the start point matches by smallest travel. Fill, stroke colour and stroke width blend too. Both ends stay and join the group.",
            fontFamily = PHASE_DP_JAKARTA,
            fontSize = 11.sp,
            color = pal.muted
        )
        if (padOpen) {
            GridNumberPad(
                buffer = buffer,
                accent = accent,
                ink = pal.ink,
                line = pal.line,
                onAccent = Color.White,
                onKey = { key ->
                    when (key) {
                        "back" -> if (buffer.isNotEmpty()) buffer = buffer.dropLast(1)
                        else -> if (buffer.length < 3) {
                            val next = buffer + key
                            buffer = if (next.length > 1 && next.startsWith("0")) next.dropWhile { it == '0' }.ifEmpty { "0" } else next
                        }
                    }
                },
                onDone = {
                    val v = buffer.toFloatOrNull()
                    if (v != null) vm.setBlendSteps(v.toInt().coerceIn(1, BlendMath.MAX_STEPS))
                    padOpen = false
                    buffer = ""
                }
            )
        }
    }
}

/** Phase H3: 48 dp step button for the all-corners radius row. */
@Composable
private fun CornerStepButton(symbol: String, description: String, tag: String, accent: Color, pal: WebSheetPalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(pal.bg)
            .border(1.dp, pal.line, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, fontFamily = PHASE_DP_MONO, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
    }
}
