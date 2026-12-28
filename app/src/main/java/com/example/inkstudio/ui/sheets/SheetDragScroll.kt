package com.example.inkstudio.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.inkstudio.ui.theme.DottedIcon
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta
import kotlin.math.abs

/** Who owns a drag that starts on a slider: the slider thumb, the sheet body scroll, or nobody. */
enum class SheetDragOwner { SLIDER, SCROLL, NONE }

/**
 * I1 carry-over fix (whole-sheet scroll, see mockups/one-finger/PICKS.md).
 * The sheet body scrolls from any row. A slider captures a drag only when the finger
 * went down on its thumb and moves sideways past touch slop. Every other drag is left
 * to the sheet body scroll, and a tap on the track jumps to that value.
 */
object SheetDragRules {
    fun isThumbHit(pointerX: Float, thumbX: Float, hitRadius: Float): Boolean =
        abs(pointerX - thumbX) <= hitRadius

    /** Null while the finger has not passed touch slop in either direction yet. */
    fun dragOwner(onThumb: Boolean, dx: Float, dy: Float, slop: Float): SheetDragOwner? = when {
        abs(dx) < slop && abs(dy) < slop -> null
        onThumb && abs(dx) >= slop && abs(dx) > abs(dy) -> SheetDragOwner.SLIDER
        abs(dy) >= slop && abs(dy) >= abs(dx) -> SheetDragOwner.SCROLL
        else -> SheetDragOwner.NONE
    }

    fun isTap(dx: Float, dy: Float, slop: Float): Boolean =
        abs(dx) <= slop && abs(dy) <= slop

    /** C4: true when [value] differs from its default (small tolerance for float rounding). */
    fun isChanged(value: Float, defaultValue: Float, tolerance: Float = 0.01f): Boolean =
        abs(value - defaultValue) > tolerance

    /** Snap to the discrete ticks of a stepped slider (steps = ticks between the ends, as in Material). */
    fun snapToSteps(value: Float, min: Float, max: Float, steps: Int): Float {
        val v = value.coerceIn(min, max)
        if (steps <= 0) return v
        val tick = (max - min) / (steps + 1)
        if (tick <= 0f) return v
        return (min + Math.round((v - min) / tick) * tick).coerceIn(min, max)
    }
}

/**
 * Shared input for every slider in the sheet body. Call inside Modifier.pointerInput.
 * - Down on the thumb: a sideways drag past slop moves the value; a drag in any other
 *   direction is not consumed, so the sheet body scrolls.
 * - Down off the thumb: a tap jumps to that value; a drag is left to the sheet body.
 */
suspend fun PointerInputScope.sheetSliderGestures(
    min: Float,
    max: Float,
    thumbX: (value: Float, width: Float) -> Float,
    valueAtX: (x: Float, width: Float) -> Float,
    hitRadiusPx: Float,
    currentValue: () -> Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {}
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val w = size.width.toFloat().coerceAtLeast(1f)
        val thumbAtDown = thumbX(currentValue().coerceIn(min, max), w)
        if (!SheetDragRules.isThumbHit(down.position.x, thumbAtDown, hitRadiusPx)) {
            val up = waitForUpOrCancellation() ?: return@awaitEachGesture
            val slop = viewConfiguration.touchSlop
            if (SheetDragRules.isTap(up.position.x - down.position.x, up.position.y - down.position.y, slop)) {
                onValueChange(valueAtX(up.position.x, w))
                onValueChangeFinished()
                up.consume()
            }
            return@awaitEachGesture
        }
        val slop = viewConfiguration.touchSlop
        var dragging = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (change.isConsumed || !change.pressed) break
            if (dragging) {
                onValueChange(valueAtX(change.position.x, w))
                change.consume()
            } else when (SheetDragRules.dragOwner(
                true,
                change.position.x - down.position.x,
                change.position.y - down.position.y,
                slop
            )) {
                SheetDragOwner.SLIDER -> {
                    dragging = true
                    onValueChange(valueAtX(change.position.x, w))
                    change.consume()
                }
                SheetDragOwner.SCROLL, SheetDragOwner.NONE -> break
                null -> Unit
            }
        }
        if (dragging) onValueChangeFinished()
    }
}

/**
 * C4 (mockups/one-finger pick C4): reset arrow beside a changed value. It shows only when
 * [value] differs from [defaultValue], with a small muted "default N" hint. Tap = back to default.
 * The arrow is its own clickable node, so it never takes a drag away from the sheet scroll.
 */
@Composable
internal fun SheetResetAction(
    value: Float,
    defaultValue: Float,
    defaultLabel: String,
    description: String,
    accent: Color,
    muted: Color,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!SheetDragRules.isChanged(value, defaultValue)) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "default $defaultLabel",
            fontFamily = Jakarta,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = muted,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f))
                .clickable(role = Role.Button, onClick = onReset)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(
                name = "refresh",
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/**
 * Slider for the sheet body: only a thumb drag is captured; a tap on the track sets
 * the value; any other drag scrolls the sheet. Same look as the other sheet sliders
 * (4 dp track, round thumb, ink fill).
 */
@Composable
internal fun SheetSlider(
    value: Float,
    min: Float,
    max: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color,
    accent: Color,
    thumbRadius: Dp = 7.dp,
    trackHeight: Dp = 4.dp,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: () -> Unit = {}
) {
    val range = (max - min).coerceAtLeast(0.001f)
    val clamped = SheetDragRules.snapToSteps(value.coerceIn(min, max), min, max, steps)
    val latestValue by rememberUpdatedState(clamped)
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    val input = if (enabled) {
        Modifier.pointerInput(min, max) {
            val r = thumbRadius.toPx()
            val hit = maxOf(r + 12.dp.toPx(), 22.dp.toPx())
            fun x0(w: Float) = r
            fun x1(w: Float) = (w - r).coerceAtLeast(r + 0.5f)
            sheetSliderGestures(
                min = min,
                max = max,
                thumbX = { v, w -> x0(w) + (x1(w) - x0(w)) * ((v - min) / range).coerceIn(0f, 1f) },
                valueAtX = { x, w -> min + ((x - x0(w)) / (x1(w) - x0(w))).coerceIn(0f, 1f) * range },
                hitRadiusPx = hit,
                currentValue = { latestValue },
                onValueChange = { latestChange(SheetDragRules.snapToSteps(it.coerceIn(min, max), min, max, steps)) },
                onValueChangeFinished = { latestFinished() }
            )
        }
    } else Modifier
    Box(
        modifier = modifier
            .then(input)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, min..max, steps)
                // TalkBack action: swipe up/down on the slider asks for a target value.
                if (enabled) {
                    setProgress { target ->
                        val next = SheetDragRules.snapToSteps(target.coerceIn(min, max), min, max, steps)
                        latestChange(next)
                        latestFinished()
                        true
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val r = thumbRadius.toPx().coerceAtMost((size.height / 2f - 0.5f).coerceAtLeast(0.5f))
            val th = trackHeight.toPx()
            val x0 = r
            val x1 = (size.width - r).coerceAtLeast(x0 + 0.5f)
            val cx = x0 + (x1 - x0) * ((clamped - min) / range).coerceIn(0f, 1f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(x0, cy - th / 2f),
                size = Size(x1 - x0, th),
                cornerRadius = CornerRadius(th / 2f)
            )
            if (cx > x0) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x0, cy - th / 2f),
                    size = Size(cx - x0, th),
                    cornerRadius = CornerRadius(th / 2f)
                )
            }
            drawCircle(color = accent, radius = r, center = Offset(cx, cy))
        }
    }
}
