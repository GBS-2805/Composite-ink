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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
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

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.inkstudio.ui.canvas.CoachRect
import com.example.inkstudio.ui.canvas.NudgePadCorner
import com.example.inkstudio.ui.canvas.chooseNudgePadCorner
import com.example.inkstudio.ui.canvas.nudgePadRectForCorner

/**
 * Thumb-friendly floating D-pad for pixel-accurate nudging (Stage 4, mockup 09).
 *
 * Header: layer label + live X / Y, dock-flip and 48 dp close. D-pad: 3 x 3 grid with the
 * step chip in the middle (tap cycles 1 / 4 / 8 / 16). Footer: Center and Layers.
 * Automatically dodges live HTML blocks (AndroidView/WebView) so text never shows over it.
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
    /** Screen-space rects (in this overlay's coordinate space) of visible live HTML blocks. */
    liveBlockRects: List<CoachRect> = emptyList(),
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
    var padSizePx by remember { mutableStateOf(IntSize(with(density) { 196.dp.roundToPx() }, with(density) { 290.dp.roundToPx() })) }
    var preferredCorner by remember { mutableStateOf(NudgePadCorner.BOTTOM_END) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> boxTopPx = coords.boundsInWindow().top }
    ) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        val boxHeightDp = with(density) { constraints.maxHeight.toDp() }
        val pillTopFromBox = pillTopPx?.let { px -> with(density) { (px - boxTopPx).toDp() } }
        val bottomPad = if (pillTopFromBox != null) {
            (boxHeightDp - navBottom - pillTopFromBox + 18.dp).coerceAtLeast(8.dp)
        } else {
            132.dp
        }
        val sideMarginPx = with(density) { 12.dp.toPx() }
        val topSafePx = with(density) { 116.dp.toPx() }
        val bottomSafePx = with(density) { (bottomPad + navBottom).toPx() }

        val activeCorner = remember(boxW, boxH, padSizePx, topSafePx, bottomSafePx, liveBlockRects, preferredCorner) {
            chooseNudgePadCorner(
                containerW = boxW,
                containerH = boxH,
                padW = padSizePx.width.toFloat(),
                padH = padSizePx.height.toFloat(),
                sideMargin = sideMarginPx,
                topSafe = topSafePx,
                bottomSafe = bottomSafePx,
                liveBlockRects = liveBlockRects,
                preferred = preferredCorner
            )
        }
        val targetRect = nudgePadRectForCorner(
            corner = activeCorner,
            containerW = boxW,
            containerH = boxH,
            padW = padSizePx.width.toFloat(),
            padH = padSizePx.height.toFloat(),
            sideMargin = sideMarginPx,
            topSafe = topSafePx,
            bottomSafe = bottomSafePx
        )
        val animatedOffset by animateIntOffsetAsState(
            targetValue = IntOffset(targetRect.left.roundToInt(), targetRect.top.roundToInt()),
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
            label = "nudgePadOffset"
        )
        val dodged = activeCorner != preferredCorner && liveBlockRects.isNotEmpty()

        Column(
            modifier = Modifier
                .offset { animatedOffset }
                .onSizeChanged { padSizePx = it }
                .widthIn(min = 180.dp)
                .shadow(16.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(surface)
                .border(1.dp, line, RoundedCornerShape(22.dp))
                .padding(8.dp)
                .testTag("nudge_pad_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header: layer label, live X / Y, flip side, close.
            Row(
                modifier = Modifier.padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (dodged) "$selectionLabel · AUTO" else selectionLabel,
                        fontFamily = Mono,
                        fontSize = 9.5.sp,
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
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        preferredCorner = activeCorner.flipHorizontal()
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(card)
                        .testTag("nudge_pad_flip")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = "Move nudge pad side", tint = ink, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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
                        .heightIn(min = 48.dp)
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
                            .heightIn(min = 48.dp)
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
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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
