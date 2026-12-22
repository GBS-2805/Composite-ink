package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Thumb-friendly floating D-pad for pixel-accurate nudging (Stage 4, mockup 09).
 *
 * Header: layer label + live X / Y and a 48 dp close. D-pad: 3 x 3 grid with the
 * step chip in the middle (tap cycles 1 / 4 / 8 / 16). Footer: Center and Layers.
 * Tap or press-and-hold repeat on the arrows.
 */
@Composable
fun OnCanvasNudgePad(
    stepPx: Float,
    selectionLabel: String,
    coordsLabel: String,
    onNudge: (dx: Float, dy: Float) -> Unit,
    onCycleStep: () -> Unit,
    onCenter: () -> Unit,
    onClose: () -> Unit,
    onOpenLayers: (() -> Unit)? = null,
    /** Measured top edge of the Add / Tools pill row, in window pixels. */
    pillTopPx: Float? = null,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    val card = MaterialTheme.colorScheme.surfaceVariant
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val haptic = rememberGatedHaptic()

    val density = LocalDensity.current
    var boxTopPx by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> boxTopPx = coords.boundsInWindow().top }
    ) {
        // Sit 18 dp above the measured pill row; fall back to the old fixed offset.
        // The pad layer can start below the window top, so compare in window pixels.
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val boxHeightDp = with(density) { constraints.maxHeight.toDp() }
        val pillTopFromBox = pillTopPx?.let { px -> with(density) { (px - boxTopPx).toDp() } }
        val bottomPad = if (pillTopFromBox != null) {
            (boxHeightDp - navBottom - pillTopFromBox + 18.dp).coerceAtLeast(8.dp)
        } else {
            132.dp
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = bottomPad)
                .widthIn(min = 176.dp)
                .shadow(14.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(surface.copy(alpha = 0.97f))
                .border(1.dp, line, RoundedCornerShape(22.dp))
                .padding(8.dp)
                .testTag("nudge_pad_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header: layer label, live X / Y, close.
            Row(
                modifier = Modifier.padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectionLabel,
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = coordsLabel,
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        color = muted,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(card)
                        .testTag("nudge_pad_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close nudge pad", tint = ink, modifier = Modifier.size(18.dp))
                }
            }

            // Up button
            NudgeArrowButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                description = "Nudge up ${stepPx.roundToInt()} pixels",
                tag = "nudge_up",
                bg = card,
                border = line,
                tint = ink,
                onTrigger = { onNudge(0f, -stepPx) }
            )

            // Left · step chip · Right row
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NudgeArrowButton(
                    icon = Icons.Rounded.KeyboardArrowLeft,
                    description = "Nudge left ${stepPx.roundToInt()} pixels",
                    tag = "nudge_left",
                    bg = card,
                    border = line,
                    tint = ink,
                    onTrigger = { onNudge(-stepPx, 0f) }
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleStep()
                        }
                        .semantics { contentDescription = "Nudge step ${stepPx.roundToInt()} pixels, tap to cycle" }
                        .testTag("nudge_step_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stepPx.roundToInt()} px",
                            fontFamily = Mono,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1
                        )
                        Text(
                            text = "STEP",
                            fontFamily = Mono,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = accent.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }
                }
                NudgeArrowButton(
                    icon = Icons.Rounded.KeyboardArrowRight,
                    description = "Nudge right ${stepPx.roundToInt()} pixels",
                    tag = "nudge_right",
                    bg = card,
                    border = line,
                    tint = ink,
                    onTrigger = { onNudge(stepPx, 0f) }
                )
            }

            // Down button
            NudgeArrowButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                description = "Nudge down ${stepPx.roundToInt()} pixels",
                tag = "nudge_down",
                bg = card,
                border = line,
                tint = ink,
                onTrigger = { onNudge(0f, stepPx) }
            )

            // Footer: Center (accent) and Layers.
            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCenter()
                        }
                        .semantics { contentDescription = "Center $selectionLabel on artboard" }
                        .testTag("nudge_center")
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.FilterCenterFocus, contentDescription = null, tint = onAccent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Center",
                        fontFamily = Jakarta,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = onAccent,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
                if (onOpenLayers != null) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(card)
                            .border(1.dp, line, RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLayers()
                            }
                            .semantics { contentDescription = "Open Layers" }
                            .testTag("nudge_layers")
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Layers",
                            fontFamily = Jakarta,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NudgeArrowButton(
    icon: ImageVector,
    description: String,
    tag: String,
    bg: Color,
    border: Color,
    tint: Color,
    onTrigger: () -> Unit
) {
    val haptic = rememberGatedHaptic()
    val scope = rememberCoroutineScope()
    val latestTrigger by rememberUpdatedState(onTrigger)

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .pointerInput(tag) {
                detectTapGestures(
                    onPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestTrigger()
                        val repeatJob = scope.launch {
                            delay(280L)
                            while (true) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestTrigger()
                                delay(85L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                    }
                )
            }
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
