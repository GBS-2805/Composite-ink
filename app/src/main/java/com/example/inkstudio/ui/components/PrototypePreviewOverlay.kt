package com.example.inkstudio.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PrototypeMath
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasRenderer
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive full-screen prototype player supporting:
 * - Explicit start board + Restart button; close on the left, board name + "Prototype · i of N"
 * - One progress segment per board (active segment fills with the auto-delay progress)
 * - Tap, Swipe Left/Right, and Auto-Delay timed transitions
 * - Special "Back" destination link
 * - Animated Instant, Fade, or Slide transitions
 * - Bottom control bar: play/pause, elapsed time, scrub track, total time, Flow map chip
 * - Flow map sheet with one card per board and its outgoing link rows
 * - Pulsing hotspot hint toggle and live timeline keyframe playback
 */
@Composable
fun PrototypePreviewOverlay(
    state: StudioUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val bg = colors.background
    val surface = colors.surface
    val card = colors.surfaceVariant
    val ink = colors.onSurface
    val muted = colors.onSurfaceVariant
    val line = colors.outline
    val accent = colors.primary
    val onAccent = colors.onPrimary
    val accentSoft = colors.primaryContainer
    val warn = colors.secondary

    val startId = remember(state.artboards, state.activeArtboardId) {
        PrototypeMath.resolveStartBoardId(state.artboards, state.activeArtboardId)
    }
    var currentBoardId by remember(startId) { mutableStateOf(startId) }
    var activeTransition by remember { mutableStateOf(PrototypeTransition.SLIDE) }
    var isBackNav by remember { mutableStateOf(false) }
    var showHotspots by remember { mutableStateOf(true) }
    var showFlowMap by remember { mutableStateOf(false) }
    var autoProgress by remember(currentBoardId) { mutableFloatStateOf(0f) }
    val backStack = remember { mutableStateListOf<String>() }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val haptic = rememberGatedHaptic()

    val flowSummary = remember(state.artboards, state.nodes) {
        PrototypeMath.computeFlowSummary(state.artboards, state.nodes)
    }
    val linksByBoard = remember(state.artboards, state.nodes) {
        PrototypeMath.flowLinksByBoard(state.artboards, state.nodes)
    }
    val currentBoard = state.artboards.firstOrNull { it.id == currentBoardId } ?: state.artboard
    val firstBoardId = state.artboards.firstOrNull()?.id
    val currentBoardNodes = remember(state.nodes, currentBoard.id, firstBoardId) {
        PrototypeMath.visibleBoardNodes(state.nodes, currentBoard.id, firstBoardId)
    }
    val autoLink = remember(currentBoardNodes) {
        PrototypeMath.firstAutoDelayLink(currentBoardNodes)
    }

    // Player clock: starts playing on each board, pause freezes, scrub pauses and seeks (Stage 5b).
    val durationMs = PrototypeMath.playerDurationMs(state.motion.durationMs)
    var rawClockMs by remember(currentBoardId) { mutableLongStateOf(0L) }
    var isPlaying by remember(currentBoardId) { mutableStateOf(true) }
    val clockMs = MotionEngine.sampleMotionTime(rawClockMs, durationMs, state.motion.loopMode)
    val clockProgress = (clockMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    LaunchedEffect(currentBoardId, durationMs, state.motion.loopMode, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        if (state.motion.loopMode == PlaybackLoopMode.ONCE && rawClockMs >= durationMs) rawClockMs = 0L
        val anchorMs = rawClockMs
        val startedAt = System.currentTimeMillis()
        while (isPlaying) {
            val elapsed = System.currentTimeMillis() - startedAt
            rawClockMs = anchorMs + elapsed
            if (state.motion.loopMode == PlaybackLoopMode.ONCE && rawClockMs >= durationMs) {
                rawClockMs = durationMs
                break
            }
            delay(16L)
        }
    }

    fun seekTo(x: Float, width: Float) {
        if (width <= 0f) return
        isPlaying = false
        rawClockMs = PrototypeMath.scrubTime(x, width, durationMs)
    }

    fun navigateBack() {
        if (showFlowMap) {
            showFlowMap = false
            return
        }
        if (backStack.isNotEmpty()) {
            val prev = backStack.removeAt(backStack.lastIndex)
            isBackNav = true
            activeTransition = PrototypeTransition.SLIDE
            currentBoardId = prev
        } else {
            onClose()
        }
    }

    fun restartPrototype() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        backStack.clear()
        isBackNav = true
        activeTransition = PrototypeTransition.FADE
        currentBoardId = startId
        showFlowMap = false
    }

    fun jumpToBoard(boardId: String, transition: PrototypeTransition = PrototypeTransition.FADE) {
        if (boardId == currentBoardId) {
            showFlowMap = false
            return
        }
        if (state.artboards.none { it.id == boardId }) return
        backStack.add(currentBoardId)
        isBackNav = false
        activeTransition = transition
        currentBoardId = boardId
        showFlowMap = false
    }

    fun followLink(node: SceneNode) {
        val targetId = node.linkTargetArtboardId ?: return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (PrototypeMath.isBackTarget(targetId)) {
            if (backStack.isNotEmpty()) {
                val prev = backStack.removeAt(backStack.lastIndex)
                isBackNav = true
                activeTransition = node.linkTransition
                currentBoardId = prev
            } else {
                onClose()
            }
            return
        }
        if (targetId == currentBoardId) return
        if (state.artboards.none { it.id == targetId }) return
        backStack.add(currentBoardId)
        isBackNav = false
        activeTransition = node.linkTransition
        currentBoardId = targetId
    }

    // Auto-delay timer progress (fills the active segment) + auto transition when on a board with an AUTO_DELAY link
    LaunchedEffect(currentBoardId, autoLink?.id, autoLink?.linkDelayMs, showFlowMap) {
        if (autoLink == null || showFlowMap) {
            autoProgress = 0f
            return@LaunchedEffect
        }
        val total = PrototypeMath.clampedDelayMs(autoLink.linkDelayMs)
        val startedAt = System.currentTimeMillis()
        while (true) {
            val elapsed = System.currentTimeMillis() - startedAt
            autoProgress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            if (elapsed >= total) {
                followLink(autoLink)
                break
            }
            delay(24L)
        }
    }

    BackHandler { navigateBack() }

    val pulseTransition = rememberInfiniteTransition(label = "hotspot_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hotspot_alpha"
    )

    val boardIndex = state.artboards.indexOfFirst { it.id == currentBoard.id }.coerceAtLeast(0) + 1
    val segmentStates = PrototypeMath.playerSegmentStates(state.artboards, currentBoard.id)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .testTag("prototype_preview_overlay")
    ) {
        // Animated artboard stage with horizontal swipe trigger support
        AnimatedContent(
            targetState = currentBoard.id,
            transitionSpec = {
                when (activeTransition) {
                    PrototypeTransition.INSTANT -> fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    PrototypeTransition.FADE -> fadeIn(tween(240)) togetherWith fadeOut(tween(200))
                    PrototypeTransition.SLIDE -> {
                        val dir = if (isBackNav) -1 else 1
                        (slideInHorizontally(tween(280)) { fullW -> dir * fullW } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(280)) { fullW -> -dir * fullW / 3 } + fadeOut(tween(200)))
                    }
                }
            },
            label = "proto_board_transition",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 84.dp, bottom = 136.dp, start = 16.dp, end = 16.dp)
                .pointerInput(currentBoard.id, currentBoardNodes) {
                    var totalDx = 0f
                    var fired = false
                    detectHorizontalDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            fired = false
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            totalDx += dragAmount
                            if (!fired && kotlin.math.abs(totalDx) > 72f) {
                                val swipeRight = totalDx > 0f
                                val link = PrototypeMath.matchSwipeLink(currentBoardNodes, swipeRight)
                                if (link != null) {
                                    fired = true
                                    followLink(link)
                                }
                            }
                        }
                    )
                }
        ) { boardId ->
            val board = state.artboards.firstOrNull { it.id == boardId } ?: state.artboard
            val boardNodes = remember(state.nodes, board.id, firstBoardId) {
                PrototypeMath.visibleBoardNodes(state.nodes, board.id, firstBoardId)
            }
            val tapHotspots = remember(boardNodes) {
                PrototypeMath.tapHotspots(boardNodes)
            }

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val maxW = maxWidth.value.coerceAtLeast(1f)
                val maxH = maxHeight.value.coerceAtLeast(1f)
                val scale = min(maxW / board.width.coerceAtLeast(1f), maxH / board.height.coerceAtLeast(1f))
                val drawW = board.width * scale
                val drawH = board.height * scale
                val boardBg = if (board.backgroundHex.isBlank() || board.backgroundHex.equals("transparent", true)) {
                    if (state.themeDark) Color(0xFF18181B) else Color(0xFFFFFFFF)
                } else {
                    parseHexColor(board.backgroundHex, if (state.themeDark) Color(0xFF18181B) else Color(0xFFFFFFFF))
                }

                Box(
                    modifier = Modifier
                        .size(drawW.dp, drawH.dp)
                        .clip(RoundedCornerShape((board.radius * scale).dp))
                        .background(boardBg)
                        .border(1.5.dp, line, RoundedCornerShape((board.radius * scale).dp))
                        .testTag("prototype_stage_${board.id}")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = size.width / board.width.coerceAtLeast(1f)
                        withTransform({
                            scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
                            translate(left = -board.x, top = -board.y)
                        }) {
                            with(CanvasRenderer) {
                                boardNodes.forEachIndexed { idx, node ->
                                    val ev = MotionEngine.evaluateNodeAtTime(node, clockMs, idx)
                                    drawSceneNode(
                                        node = node,
                                        eval = ev,
                                        textMeasurer = textMeasurer,
                                        themeDark = state.themeDark,
                                        fontScale = density.density
                                    )
                                }
                            }
                        }
                    }

                    // Interactive tap hotspot overlays
                    tapHotspots.forEach { node ->
                        val localX = (node.x - board.x) * scale
                        val localY = (node.y - board.y) * scale
                        val hitW = (node.width * scale).coerceAtLeast(48f)
                        val hitH = (node.height * scale).coerceAtLeast(48f)
                        val targetName = if (PrototypeMath.isBackTarget(node.linkTargetArtboardId)) {
                            "previous board"
                        } else {
                            state.artboards.firstOrNull { it.id == node.linkTargetArtboardId }?.name ?: "board"
                        }
                        val tint = if (PrototypeMath.isBackTarget(node.linkTargetArtboardId)) warn else accent
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (localX * density.density).roundToInt(),
                                        (localY * density.density).roundToInt()
                                    )
                                }
                                .size(hitW.dp, hitH.dp)
                                .then(
                                    if (showHotspots) {
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(tint.copy(alpha = pulseAlpha * 0.42f))
                                            .border(1.5.dp, tint.copy(alpha = pulseAlpha + 0.3f), RoundedCornerShape(8.dp))
                                    } else Modifier
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { followLink(node) }
                                )
                                .semantics { contentDescription = "Tap ${node.name} to go to $targetName" }
                                .testTag("prototype_hotspot_${node.id}")
                        )
                    }
                }
            }
        }

        // Top bar: close left, board name + "Prototype · i of N", Restart and Hotspots right; progress segments below.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = { navigateBack() },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(surface)
                        .border(1.dp, line, CircleShape)
                        .testTag("prototype_close_button")
                ) {
                    DottedIcon(
                        name = "close",
                        contentDescription = if (backStack.isNotEmpty()) "Previous artboard" else "Exit preview",
                        tint = ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentBoard.name.ifBlank { "Artboard" },
                        fontFamily = Jakarta,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Prototype · $boardIndex of ${state.artboards.size}",
                        fontFamily = Mono,
                        fontSize = 9.5.sp,
                        color = muted,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { restartPrototype() },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(surface)
                        .border(1.dp, line, CircleShape)
                        .testTag("prototype_restart_button")
                ) {
                    DottedIcon(name = "refresh", contentDescription = "Restart from start board", tint = ink, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { showHotspots = !showHotspots },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(if (showHotspots) accentSoft else surface)
                        .border(1.dp, if (showHotspots) accent else line, CircleShape)
                        .testTag("prototype_hotspots_toggle")
                ) {
                    DottedIcon(
                        name = "select",
                        contentDescription = if (showHotspots) "Hide interactive hotspots" else "Show interactive hotspots",
                        tint = if (showHotspots) accent else muted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(top = 2.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                segmentStates.forEach { seg ->
                    val shape = RoundedCornerShape(2.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(shape)
                            .background(line)
                    ) {
                        when (seg) {
                            PrototypeMath.PlayerSegmentState.DONE ->
                                Box(Modifier.fillMaxWidth().fillMaxHeight().background(accent))
                            PrototypeMath.PlayerSegmentState.ACTIVE ->
                                if (autoLink != null) {
                                    Box(Modifier.fillMaxWidth(autoProgress.coerceIn(0f, 1f)).fillMaxHeight().background(accent))
                                } else {
                                    Box(Modifier.fillMaxWidth().fillMaxHeight().background(accent))
                                }
                            PrototypeMath.PlayerSegmentState.UPCOMING -> Unit
                        }
                    }
                }
            }
        }

        // Bottom: hint pill above the control bar (play/pause, elapsed, scrub, total, Flow map).
        val swipeLeft = PrototypeMath.matchSwipeLink(currentBoardNodes, swipeRight = false)
        val swipeRight = PrototypeMath.matchSwipeLink(currentBoardNodes, swipeRight = true)
        val tapCount = PrototypeMath.tapHotspots(currentBoardNodes).size
        val hintText = buildString {
            val parts = mutableListOf<String>()
            if (tapCount > 0) parts += "$tapCount tap"
            if (swipeLeft != null || swipeRight != null) parts += "swipe"
            if (autoLink != null) parts += "auto ${PrototypeMath.formatDelayLabel(autoLink.linkDelayMs)}"
            if (parts.isEmpty()) append("No links — add one in Flow tab or open the map")
            else append(parts.joinToString(" · ") + " trigger${if (parts.size == 1 && tapCount == 1) "" else "s"} active")
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(surface)
                    .border(1.dp, line, RoundedCornerShape(999.dp))
                    .clickable { showFlowMap = true }
                    .heightIn(min = 36.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (tapCount > 0 || autoLink != null || swipeLeft != null || swipeRight != null) accent else warn)
                )
                Text(
                    text = hintText,
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 280.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(surface)
                    .border(1.dp, line, RoundedCornerShape(24.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable {
                            if (!isPlaying) {
                                if (state.motion.loopMode == PlaybackLoopMode.ONCE && rawClockMs >= durationMs) rawClockMs = 0L
                                isPlaying = true
                            } else {
                                isPlaying = false
                            }
                        }
                        .semantics { contentDescription = if (isPlaying) "Pause" else "Play" }
                        .testTag("prototype_play_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(
                        name = if (isPlaying) "pause" else "play",
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = PrototypeMath.formatPlayerTime(clockMs),
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    color = ink,
                    maxLines = 1
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .pointerInput(durationMs) {
                            val trackWidth = size.width.toFloat()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                seekTo(down.position.x, trackWidth)
                                drag(down.id) { change ->
                                    seekTo(change.position.x, trackWidth)
                                    change.consume()
                                }
                            }
                        }
                        .semantics { contentDescription = "Scrub timeline" }
                        .testTag("prototype_scrub_track")
                ) {
                    val centerY = size.height / 2f
                    val trackH = 4.dp.toPx()
                    val radius = CornerRadius(trackH / 2f, trackH / 2f)
                    drawRoundRect(
                        color = line,
                        topLeft = Offset(0f, centerY - trackH / 2f),
                        size = Size(size.width, trackH),
                        cornerRadius = radius
                    )
                    val fillW = size.width * clockProgress
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(0f, centerY - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = radius
                    )
                    val knobR = 7.dp.toPx()
                    val knobX = fillW.coerceIn(knobR, (size.width - knobR).coerceAtLeast(knobR))
                    drawCircle(color = accent, radius = knobR, center = Offset(knobX, centerY))
                    drawCircle(color = onAccent, radius = knobR * 0.34f, center = Offset(knobX, centerY))
                }
                Text(
                    text = PrototypeMath.formatPlayerTime(durationMs),
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    color = muted,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (showFlowMap) accent else accentSoft)
                        .border(1.dp, if (showFlowMap) accent else line, RoundedCornerShape(999.dp))
                        .clickable { showFlowMap = !showFlowMap }
                        .padding(horizontal = 10.dp)
                        .testTag("prototype_flow_map_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    DottedIcon(
                        name = "group",
                        contentDescription = null,
                        tint = if (showFlowMap) onAccent else accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Flow map",
                        fontFamily = Jakarta,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showFlowMap) onAccent else accent,
                        maxLines = 1
                    )
                }
            }
        }

        // Slide-up Flow map sheet: one card per board, then its outgoing link rows (Stage 6).
        AnimatedVisibility(
            visible = showFlowMap,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val sheetMaxHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
            val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = sheetMaxHeight)
                    .navigationBarsPadding()
                    .clip(sheetShape)
                    .background(surface)
                    .border(1.dp, line, sheetShape)
                    .testTag("prototype_flow_map_sheet")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Flow map",
                            fontFamily = Jakarta,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink
                        )
                        Text(
                            text = "${state.artboards.size} boards · ${flowSummary.totalLinks} link${if (flowSummary.totalLinks == 1) "" else "s"} · ${flowSummary.autoLinkCount} auto · ${flowSummary.backLinkCount} back",
                            fontFamily = Mono,
                            fontSize = 9.sp,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showFlowMap = false },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("prototype_flow_map_close")
                    ) {
                        DottedIcon(name = "close", contentDescription = "Close flow map", tint = ink)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.artboards, key = { it.id }) { board ->
                        val active = board.id == currentBoard.id
                        val isStart = board.id == startId
                        val boardLinks = linksByBoard[board.id].orEmpty()
                        val layerCount = remember(state.nodes, board.id, firstBoardId) {
                            PrototypeMath.visibleBoardNodes(state.nodes, board.id, firstBoardId).size
                        }
                        val cardShape = RoundedCornerShape(14.dp)
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(cardShape)
                                    .background(if (active) accentSoft else card)
                                    .border(1.dp, if (active) accent else line, cardShape)
                                    .clickable { jumpToBoard(board.id) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("prototype_jump_${board.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = board.name.ifBlank { "Artboard" },
                                        fontFamily = Jakarta,
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        color = ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$layerCount layer${if (layerCount == 1) "" else "s"} · ${board.width.roundToInt()} × ${board.height.roundToInt()}",
                                        fontFamily = Mono,
                                        fontSize = 9.sp,
                                        color = muted,
                                        maxLines = 1
                                    )
                                }
                                if (isStart) {
                                    FlowBadge(text = "START", background = accent, content = onAccent)
                                }
                                if (active) {
                                    FlowBadge(text = "LIVE", background = accentSoft, content = accent, outline = accent)
                                }
                            }
                            if (boardLinks.isEmpty()) {
                                Text(
                                    text = "No links",
                                    fontFamily = Mono,
                                    fontSize = 9.5.sp,
                                    color = muted,
                                    modifier = Modifier.padding(start = 18.dp, top = 1.dp, bottom = 2.dp)
                                )
                            } else {
                                boardLinks.forEach { link ->
                                    val back = PrototypeMath.isBackTarget(link.targetBoardId)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (back) warn else accent)
                                        )
                                        FlowChip(
                                            text = PrototypeMath.flowLinkTriggerLabel(link),
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        FlowChip(text = PrototypeMath.flowLinkTargetLabel(link))
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent)
                            .clickable { restartPrototype() }
                            .testTag("prototype_test_from_start"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        DottedIcon(
                            name = "play",
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "  Test from start",
                            fontFamily = Jakarta,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = onAccent,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = { showFlowMap = false },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .border(1.dp, line, CircleShape)
                            .testTag("prototype_flow_map_footer_close")
                    ) {
                        DottedIcon(name = "close", contentDescription = "Close flow map", tint = ink, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowBadge(
    text: String,
    background: Color,
    content: Color,
    outline: Color? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontFamily = Mono,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun FlowChip(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontFamily = Mono,
            fontSize = 9.sp,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
