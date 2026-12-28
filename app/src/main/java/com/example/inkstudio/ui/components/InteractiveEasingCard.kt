package com.example.inkstudio.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import java.util.Locale

/**
 * Interactive easing curve plotter with live motion preview dot and draggable
 * time scrub bar. Plots the real MotionEngine.evalEasing math for all 5 curves.
 */
@Composable
fun InteractiveEasingCard(
    selected: EasingType,
    onSelect: (EasingType) -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary,
    cardColor: Color = MaterialTheme.colorScheme.surface,
    lineColor: Color = MaterialTheme.colorScheme.outline,
    inkColor: Color = MaterialTheme.colorScheme.onSurface,
    mutedColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    var autoPlay by remember { mutableStateOf(true) }
    var manualT by remember { mutableFloatStateOf(0.55f) }

    val transition = rememberInfiniteTransition(label = "easing_preview")
    val loopT by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "easing_t"
    )
    val t = if (autoPlay) loopT else manualT
    val eased = MotionEngine.evalEasing(selected, t)

    val cardShape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardColor)
            .border(1.dp, lineColor, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CURVE PREVIEW",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 7.sp,
                    letterSpacing = 0.8.sp,
                    color = mutedColor
                )
                Text(
                    text = "${selected.label} · t=${String.format(Locale.US, "%.2f", t)} → ${String.format(Locale.US, "%.2f", eased)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = inkColor
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        autoPlay = !autoPlay
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    .semantics { contentDescription = if (autoPlay) "Pause curve preview" else "Play curve preview" }
                    .testTag("easing_preview_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = if (autoPlay) "pause" else "play",
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Interactive graph: drag left/right to scrub t and inspect overshoot/bounce live.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(inkColor.copy(alpha = 0.04f))
                .border(1.dp, lineColor, RoundedCornerShape(10.dp))
                .pointerInput(selected) {
                    fun updateFromX(x: Float) {
                        val w = size.width.coerceAtLeast(1).toFloat()
                        autoPlay = false
                        manualT = (x / w).coerceIn(0f, 1f)
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        updateFromX(down.position.x)
                        down.consume()
                        drag(down.id) { change ->
                            updateFromX(change.position.x)
                            change.consume()
                        }
                    }
                }
                .testTag("easing_curve_graph")
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 18.dp)) {
                val w = size.width
                val h = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                // Reference lines (0 and 1)
                drawLine(lineColor, Offset(0f, h), Offset(w, h), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawLine(lineColor, Offset(0f, 0f), Offset(w, 0f), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                drawLine(lineColor.copy(alpha = 0.5f), Offset(0f, h), Offset(w, 0f), strokeWidth = 1.dp.toPx())

                val steps = 64
                val path = Path()
                for (i in 0..steps) {
                    val u = i.toFloat() / steps.toFloat()
                    val v = MotionEngine.evalEasing(selected, u)
                    val px = u * w
                    val py = h - v * h
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = accent,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                val cx = t * w
                val cy = h - eased * h
                drawLine(accent.copy(alpha = 0.35f), Offset(cx, h), Offset(cx, cy), strokeWidth = 1.dp.toPx())
                drawCircle(color = cardColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = accent, radius = 4.dp.toPx(), center = Offset(cx, cy))
            }
        }

        // Live horizontal travel bar showing how the selected curve feels in motion
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(inkColor.copy(alpha = 0.06f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                val trackW = size.width
                val dotX = (eased * trackW).coerceIn(-6.dp.toPx(), trackW + 6.dp.toPx())
                val cy = size.height / 2f
                drawLine(lineColor, Offset(0f, cy), Offset(trackW, cy), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = accent, radius = 6.5.dp.toPx(), center = Offset(dotX, cy))
            }
        }

        // Preset pills with 48dp accessible touch targets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EasingType.entries.forEach { ez ->
                val active = ez == selected
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onSelect(ez)
                            autoPlay = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .testTag("easing_card_pill_${ez.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) inkColor else Color.Transparent)
                            .border(1.dp, if (active) Color.Transparent else lineColor, RoundedCornerShape(999.dp))
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ez.label,
                            fontFamily = Jakarta,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) cardColor else mutedColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
