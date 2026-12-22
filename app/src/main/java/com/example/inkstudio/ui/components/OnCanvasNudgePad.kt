package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Compact thumb-friendly floating D-pad for pixel-accurate layer nudging on phones.
 * Supports tap or press-and-hold repeat, step cycling (1/4/8/16px), and quick Center.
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
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    val card = MaterialTheme.colorScheme.surfaceVariant
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 12.dp, bottom = 132.dp)
                .shadow(14.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(surface.copy(alpha = 0.96f))
                .border(1.dp, line, RoundedCornerShape(22.dp))
                .padding(8.dp)
                .testTag("nudge_pad_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header row: step pill + close button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleStep()
                        }
                        .semantics { contentDescription = "Nudge step ${stepPx.roundToInt()} pixels, tap to cycle" }
                        .testTag("nudge_step_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${stepPx.roundToInt()}px",
                        fontFamily = Mono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink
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

            // Left · Center · Right row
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
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCenter()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .semantics { contentDescription = "Center $selectionLabel on artboard" }
                        .testTag("nudge_center")
                ) {
                    Icon(
                        Icons.Rounded.FilterCenterFocus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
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

            Spacer(Modifier.height(1.dp))
            Text(
                text = coordsLabel,
                fontFamily = Mono,
                fontSize = 9.5.sp,
                color = muted,
                maxLines = 1
            )
            Text(
                text = selectionLabel,
                fontFamily = Jakarta,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = muted,
                maxLines = 1
            )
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
    val haptic = LocalHapticFeedback.current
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
