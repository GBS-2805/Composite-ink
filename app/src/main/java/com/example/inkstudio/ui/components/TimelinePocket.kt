package com.example.inkstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.TimelineMath
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.abs
import kotlin.math.max

@Composable
fun TimelinePocketAndHistory(
    state: StudioUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTogglePlay: () -> Unit,
    onScrubTime: (Long) -> Unit,
    onAddKeyframe: () -> Unit,
    onOpenInspector: () -> Unit,
    onOpenMotionSheet: () -> Unit,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tracksExpanded by remember { mutableStateOf(false) }
    val animatedNodes = remember(state.nodes) { TimelineMath.animatedNodes(state.nodes) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp)
            // Keep the ruler and lanes above the corner wheels; the wheels are drawn on top.
            .padding(bottom = 150.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.selectedIds.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                    .clickable { onOpenInspector() }
                    .testTag("edit_selection_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (state.selectedIds.size == 1) "Edit Selection" else "${state.selectedIds.size} Selected",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (state.showTimelinePocket) {
            val selectedNode = state.nodes.find { it.id == state.selectedIds.firstOrNull() }
            val kfTimes = selectedNode?.let { MotionEngine.getUniqueKeyframeTimes(it) }.orEmpty()

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier.size(36.dp).testTag("timeline_play_button")
                        ) {
                            Icon(
                                if (state.motion.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.motion.isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenMotionSheet() }
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                "PLAYHEAD",
                                fontSize = 6.sp,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = TimelineMath.formatSeconds(state.motion.currentTimeMs),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = onAddKeyframe,
                            modifier = Modifier.size(36.dp).testTag("add_keyframe_button")
                        ) {
                            Icon(
                                Icons.Rounded.Diamond,
                                contentDescription = "Add Keyframe",
                                tint = if (kfTimes.isNotEmpty()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { tracksExpanded = !tracksExpanded }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("timeline_expand_tracks"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "Tracks ${animatedNodes.size}",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                if (tracksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (tracksExpanded) "Collapse tracks" else "Expand tracks",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TimelineRuler(
                        durationMs = state.motion.durationMs,
                        currentTimeMs = state.motion.currentTimeMs,
                        keyframeTimes = kfTimes,
                        beatSnap = state.motion.beatSnap,
                        bpm = state.motion.bpm,
                        onScrubTime = onScrubTime
                    )

                    if (kfTimes.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("KF:", fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            kfTimes.take(5).forEach { kt ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .clickable { onScrubTime(kt) }
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(TimelineMath.formatSeconds(kt), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    if (tracksExpanded) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "TRACKS",
                                fontSize = 8.sp,
                                letterSpacing = 0.8.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Tap a lane to seek",
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (animatedNodes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Add a keyframe to create a track.",
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 170.dp)
                                    .verticalScroll(rememberScrollState())
                                    .testTag("timeline_tracks"),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                animatedNodes.asReversed().forEach { node ->
                                    TrackRow(
                                        node = node,
                                        durationMs = state.motion.durationMs,
                                        currentTimeMs = state.motion.currentTimeMs,
                                        isSelected = node.id == selectedNode?.id,
                                        beatSnap = state.motion.beatSnap,
                                        bpm = state.motion.bpm,
                                        onSelect = { onSelectNode(node.id) },
                                        onScrubTime = onScrubTime
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Center Undo / Redo Pocket
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onUndo,
                    enabled = state.canUndo,
                    modifier = Modifier.size(48.dp).testTag("undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onRedo,
                    enabled = state.canRedo,
                    modifier = Modifier.size(48.dp).testTag("redo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun TimelineRuler(
    durationMs: Long,
    currentTimeMs: Long,
    keyframeTimes: List<Long>,
    beatSnap: Boolean,
    bpm: Int,
    onScrubTime: (Long) -> Unit
) {
    val duration = max(100L, durationMs)
    val progress = TimelineMath.fractionFor(currentTimeMs, duration)
    val accent = MaterialTheme.colorScheme.primary
    val diamond = MaterialTheme.colorScheme.tertiary
    val track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val timeText = TimelineMath.formatSeconds(currentTimeMs)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .timelineScrubInput(duration, beatSnap, bpm, onScrubTime)
            .semantics { contentDescription = "Timeline ruler, $timeText of ${TimelineMath.formatSeconds(duration)}" }
            .testTag("timeline_scrubber")
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 6f
            val usable = (size.width - pad * 2f).coerceAtLeast(1f)

            // Nine ticks, with the quarter ticks a little longer.
            for (i in 0..8) {
                val x = pad + usable * (i / 8f)
                drawLine(
                    color = track,
                    start = Offset(x, 2f),
                    end = Offset(x, if (i % 2 == 0) 10f else 7f),
                    strokeWidth = 1f
                )
            }

            val trackTop = 23f
            drawRoundRect(
                color = track,
                topLeft = Offset(pad, trackTop),
                size = Size(usable, 4f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            if (progress > 0f) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(pad, trackTop),
                    size = Size(usable * progress, 4f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }

            keyframeTimes.forEach { keyTime ->
                val x = pad + usable * TimelineMath.fractionFor(keyTime, duration)
                val path = Path().apply {
                    moveTo(x, trackTop - 1f)
                    lineTo(x + 3.5f, trackTop + 2.5f)
                    lineTo(x, trackTop + 6f)
                    lineTo(x - 3.5f, trackTop + 2.5f)
                    close()
                }
                drawPath(path, diamond)
            }

            val playheadX = pad + usable * progress
            drawLine(
                color = accent,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, size.height),
                strokeWidth = 2f
            )
            drawCircle(color = accent, radius = 4f, center = Offset(playheadX, 5f))
            drawCircle(
                color = Color.White,
                radius = 1.5f,
                center = Offset(playheadX, 5f),
                style = Stroke(width = 1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 10.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 0..4) {
                Text(
                    text = TimelineMath.formatSeconds(duration * i / 4L),
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    color = label
                )
            }
        }
    }
}

@Composable
private fun TrackRow(
    node: SceneNode,
    durationMs: Long,
    currentTimeMs: Long,
    isSelected: Boolean,
    beatSnap: Boolean,
    bpm: Int,
    onSelect: () -> Unit,
    onScrubTime: (Long) -> Unit
) {
    val times = remember(node.keyframes) { MotionEngine.getUniqueKeyframeTimes(node) }
    val progress = TimelineMath.fractionFor(currentTimeMs, durationMs)
    val accent = MaterialTheme.colorScheme.primary
    val diamond = MaterialTheme.colorScheme.tertiary
    val rowBg = if (isSelected) accent.copy(alpha = 0.10f) else Color.Transparent
    val dot = nodeDotColor(node, accent)
    val baseline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val grid = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(rowBg)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(116.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(onClick = onSelect)
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dot)
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f), CircleShape)
            )
            Text(
                node.name.ifBlank { "Layer" },
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .timelineScrubInput(durationMs, beatSnap, bpm, onScrubTime)
                .semantics { contentDescription = "Timeline track for ${node.name}" }
                .testTag("timeline_track_${node.id}")
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height / 2f
                drawLine(
                    color = baseline,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
                for (i in 0..4) {
                    val x = size.width * (i / 4f)
                    drawLine(
                        color = grid,
                        start = Offset(x, 3f),
                        end = Offset(x, size.height - 3f),
                        strokeWidth = 1f
                    )
                }

                times.forEach { keyTime ->
                    val x = size.width * TimelineMath.fractionFor(keyTime, durationMs)
                    val nearPlayhead = abs(keyTime - currentTimeMs) <= 35L
                    val color = if (nearPlayhead) accent else diamond
                    val half = if (isSelected) 4f else 3.2f
                    val path = Path().apply {
                        moveTo(x, y - half)
                        lineTo(x + half, y)
                        lineTo(x, y + half)
                        lineTo(x - half, y)
                        close()
                    }
                    drawPath(path, color)
                }

                val playheadX = size.width * progress
                drawLine(
                    color = accent,
                    start = Offset(playheadX, 0f),
                    end = Offset(playheadX, size.height),
                    strokeWidth = 1.5f
                )
                drawCircle(color = accent, radius = 2.5f, center = Offset(playheadX, 2.5f))
            }
        }
    }
}

@Composable
private fun nodeDotColor(node: SceneNode, fallback: Color): Color {
    val fillHex = node.fill.gradient?.stops?.firstOrNull()?.colorHex ?: node.fill.solidHex
    val fill = parseHexColor(fillHex, fallback)
    if (fill.alpha > 0.01f) return fill
    val stroke = parseHexColor(node.strokeHex, fallback)
    return if (stroke.alpha > 0.01f) stroke else fallback
}

/**
 * Tap seeks immediately, and horizontal/vertical drag keeps seeking until the finger lifts.
 * The saved scene is untouched because only MotionState's playhead is written.
 */
@Composable
private fun Modifier.timelineScrubInput(
    durationMs: Long,
    beatSnap: Boolean,
    bpm: Int,
    onScrubTime: (Long) -> Unit
): Modifier {
    val currentOnScrubTime by rememberUpdatedState(onScrubTime)
    return pointerInput(durationMs, beatSnap, bpm) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)

            fun seek(position: Offset) {
                val fraction = (position.x / size.width.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                currentOnScrubTime(TimelineMath.timeForFraction(fraction, durationMs, beatSnap, bpm))
            }

            seek(down.position)
            down.consume()
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                seek(change.position)
                change.consume()
            }
        }
    }
}
