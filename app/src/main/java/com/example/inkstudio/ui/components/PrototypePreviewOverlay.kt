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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasRenderer
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive full-screen prototype player supporting:
 * - Explicit start board + Restart button
 * - Tap, Swipe Left/Right, and Auto-Delay timed transitions (with progress bar)
 * - Special "Back" destination link
 * - Animated Instant, Fade, or Slide transitions
 * - Flow Map / Board Jumper overlay showing screen links
 * - Pulsing hotspot hint toggle and live timeline keyframe playback
 */
@Composable
fun PrototypePreviewOverlay(
    state: StudioUiState,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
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
    val haptic = LocalHapticFeedback.current

    val flowSummary = remember(state.artboards, state.nodes) {
        PrototypeMath.computeFlowSummary(state.artboards, state.nodes)
    }
    val currentBoard = state.artboards.firstOrNull { it.id == currentBoardId } ?: state.artboard
    val firstBoardId = state.artboards.firstOrNull()?.id
    val currentBoardNodes = remember(state.nodes, currentBoard.id, firstBoardId) {
        PrototypeMath.visibleBoardNodes(state.nodes, currentBoard.id, firstBoardId)
    }
    val autoLink = remember(currentBoardNodes) {
        PrototypeMath.firstAutoDelayLink(currentBoardNodes)
    }

    // Keep timeline keyframes alive while previewing a board.
    var clockMs by remember(currentBoardId) { mutableLongStateOf(0L) }
    LaunchedEffect(currentBoardId, state.motion.durationMs, state.motion.loopMode) {
        val dur = state.motion.durationMs.coerceAtLeast(400L)
        val start = System.currentTimeMillis()
        while (true) {
            delay(16L)
            val elapsed = System.currentTimeMillis() - start
            clockMs = MotionEngine.sampleMotionTime(elapsed, dur, state.motion.loopMode)
        }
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

    // Auto-delay timer progress bar + auto transition when on a board with an AUTO_DELAY link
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0C0C0F))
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
                .padding(top = 64.dp, bottom = 74.dp, start = 16.dp, end = 16.dp)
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
                        .border(1.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape((board.radius * scale).dp))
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

                    // Auto-delay progress bar at top edge of the stage
                    if (autoLink != null && board.id == currentBoard.id && autoProgress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.16f))
                                .align(Alignment.TopCenter)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(autoProgress)
                                    .fillMaxHeight()
                                    .background(Color(0xFF38BDF8))
                            )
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
                        val tint = if (PrototypeMath.isBackTarget(node.linkTargetArtboardId)) Color(0xFFF59E0B) else Color(0xFF38BDF8)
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

        // Top controls bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { navigateBack() },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("prototype_back_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = if (backStack.isNotEmpty()) "Previous artboard" else "Exit preview",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentBoard.name.ifBlank { "Artboard" },
                    fontFamily = Jakarta,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$boardIndex/${state.artboards.size} · ${currentBoard.width.roundToInt()}×${currentBoard.height.roundToInt()}${if (currentBoard.id == startId) " · START" else ""}",
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1
                )
            }
            IconButton(
                onClick = { restartPrototype() },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .testTag("prototype_restart_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Restart from start board", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { showFlowMap = !showFlowMap },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (showFlowMap) Color(0xFF38BDF8).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
                    .testTag("prototype_flow_map_toggle")
            ) {
                Icon(
                    Icons.Rounded.AccountTree,
                    contentDescription = if (showFlowMap) "Hide flow map" else "Show all artboards flow map",
                    tint = if (showFlowMap) Color(0xFF7DD3FC) else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { showHotspots = !showHotspots },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (showHotspots) Color(0xFF38BDF8).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.12f))
                    .testTag("prototype_hotspots_toggle")
            ) {
                Icon(
                    Icons.Rounded.TouchApp,
                    contentDescription = if (showHotspots) "Hide interactive hotspots" else "Show interactive hotspots",
                    tint = if (showHotspots) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .testTag("prototype_close_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close prototype preview", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        // Bottom live hint strip
        val swipeLeft = PrototypeMath.matchSwipeLink(currentBoardNodes, swipeRight = false)
        val swipeRight = PrototypeMath.matchSwipeLink(currentBoardNodes, swipeRight = true)
        val tapCount = PrototypeMath.tapHotspots(currentBoardNodes).size
        val hintText = buildString {
            val parts = mutableListOf<String>()
            if (tapCount > 0) parts += "$tapCount tap"
            if (swipeLeft != null || swipeRight != null) parts += "swipe"
            if (autoLink != null) parts += "auto ${PrototypeMath.formatDelayLabel(autoLink.linkDelayMs)}"
            if (parts.isEmpty()) append("No links — add one in Flow tab or open Map")
            else append(parts.joinToString(" · ") + " trigger${if (parts.size == 1 && tapCount == 1) "" else "s"} active")
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.1f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                .clickable { showFlowMap = true }
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (tapCount > 0 || autoLink != null || swipeLeft != null || swipeRight != null) Color(0xFF38BDF8) else Color(0xFFF59E0B))
            )
            Text(
                text = hintText,
                fontFamily = Mono,
                fontSize = 10.5.sp,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 290.dp)
            )
        }

        // Slide-up Flow Map / Board Jumper drawer
        AnimatedVisibility(
            visible = showFlowMap,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(Color(0xFF17171C))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(16.dp)
                    .testTag("prototype_flow_map_sheet"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Flow Map",
                            fontFamily = Jakarta,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${state.artboards.size} boards · ${flowSummary.totalLinks} links (${flowSummary.autoLinkCount} auto · ${flowSummary.backLinkCount} back)",
                            fontFamily = Mono,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                    IconButton(
                        onClick = { showFlowMap = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close flow map", tint = Color.White)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.artboards, key = { it.id }) { board ->
                        val active = board.id == currentBoard.id
                        val isStart = board.id == startId
                        val outCount = flowSummary.linksPerBoard[board.id] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f))
                                .border(1.dp, if (active) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                                .clickable { jumpToBoard(board.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("prototype_jump_${board.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isStart) {
                                Icon(Icons.Rounded.Flag, contentDescription = "Start board", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = board.name.ifBlank { "Artboard" },
                                    fontFamily = Jakarta,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${board.width.roundToInt()}×${board.height.roundToInt()} · $outCount link${if (outCount == 1) "" else "s"}",
                                    fontFamily = Mono,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                            if (active) {
                                Text("LIVE", fontFamily = Mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7DD3FC))
                            }
                        }
                    }
                }
            }
        }
    }
}
