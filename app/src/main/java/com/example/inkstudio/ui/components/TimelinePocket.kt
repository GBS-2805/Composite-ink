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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.AlignVerticalBottom
import androidx.compose.material.icons.rounded.AlignVerticalCenter
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.HorizontalDistribute
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerticalDistribute
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.KeyframeProperty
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
    onTogglePropertyKeyframe: (KeyframeProperty) -> Unit = { onAddKeyframe() },
    onOpenInspector: () -> Unit,
    onOpenMotionSheet: () -> Unit,
    onSelectNode: (String) -> Unit,
    onDuplicateSelected: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onToggleLockSelected: () -> Unit = {},
    onBringForwardSelected: () -> Unit = {},
    onSendBackwardSelected: () -> Unit = {},
    onGroupSelected: () -> Unit = {},
    onUngroupSelected: () -> Unit = {},
    onAlignSelected: (AlignMode) -> Unit = {},
    onDistributeSelected: (Boolean) -> Unit = {},
    onCycleLoopMode: () -> Unit = {},
    onToggleMotionPaths: () -> Unit = {},
    onToggleOnionSkin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    var tracksExpanded by remember { mutableStateOf(false) }
    val animatedNodes = remember(state.nodes) { TimelineMath.animatedNodes(state.nodes) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp)
            // Keep the ruler and lanes above the corner wheels; the wheels are drawn on top.
            .padding(bottom = 224.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (state.selectedIds.isNotEmpty()) {
            val primarySelected = state.nodes.firstOrNull { it.id == state.selectedIds.firstOrNull() }
            val isLocked = primarySelected?.locked == true
            val canGroup = state.selectedIds.size >= 2
            val isGrouped = primarySelected?.groupId != null
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .testTag("edit_selection_pill")
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenInspector() }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Edit selection", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (state.selectedIds.size == 1) "Edit" else "${state.selectedIds.size} sel",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDuplicateSelected()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_duplicate")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBringForwardSelected()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_forward")
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring forward", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSendBackwardSelected()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_backward")
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send backward", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLockSelected()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_lock")
                    ) {
                        Icon(
                            if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (isLocked) "Unlock layer" else "Lock layer",
                            tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    if (canGroup || isGrouped) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (canGroup) onGroupSelected() else onUngroupSelected()
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_group")
                        ) {
                            Icon(
                                Icons.Rounded.GroupWork,
                                contentDescription = if (canGroup) "Group layers" else "Ungroup layers",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.LEFT)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_left")
                    ) {
                        Icon(Icons.Rounded.AlignHorizontalLeft, contentDescription = "Align left", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.CENTER_X)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_center_x")
                    ) {
                        Icon(Icons.Rounded.AlignHorizontalCenter, contentDescription = "Align center horizontally", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.RIGHT)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_right")
                    ) {
                        Icon(Icons.Rounded.AlignHorizontalRight, contentDescription = "Align right", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.TOP)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_top")
                    ) {
                        Icon(Icons.Rounded.AlignVerticalTop, contentDescription = "Align top", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.CENTER_Y)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_center_y")
                    ) {
                        Icon(Icons.Rounded.AlignVerticalCenter, contentDescription = "Align center vertically", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAlignSelected(AlignMode.BOTTOM)
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_align_bottom")
                    ) {
                        Icon(Icons.Rounded.AlignVerticalBottom, contentDescription = "Align bottom", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    if (state.selectedIds.size >= 3) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDistributeSelected(true)
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_distribute_h")
                        ) {
                            Icon(Icons.Rounded.HorizontalDistribute, contentDescription = "Distribute horizontally", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDistributeSelected(false)
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_distribute_v")
                        ) {
                            Icon(Icons.Rounded.VerticalDistribute, contentDescription = "Distribute vertically", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteSelected()
                        },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("quick_delete")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (state.showTimelinePocket) {
            val selectedNode = state.nodes.find { it.id == state.selectedIds.firstOrNull() }
            val kfTimes = selectedNode?.let { MotionEngine.getUniqueKeyframeTimes(it) }.orEmpty()
            val allCoreProps = remember {
                listOf(
                    KeyframeProperty.X,
                    KeyframeProperty.Y,
                    KeyframeProperty.SCALE,
                    KeyframeProperty.ROTATION,
                    KeyframeProperty.OPACITY
                )
            }
            val hasKeyAtPlayhead = selectedNode != null && allCoreProps.all { p ->
                selectedNode.keyframes[p].orEmpty().any { abs(it.timeMs - state.motion.currentTimeMs) < 35L }
            }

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
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_play_button")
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
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenMotionSheet() }
                                .padding(horizontal = 5.dp),
                            verticalArrangement = Arrangement.Center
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

                        IconButton(
                            onClick = onUndo,
                            enabled = state.canUndo,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = state.canRedo,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", modifier = Modifier.size(18.dp))
                        }

                        Spacer(Modifier.weight(1f))

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { tracksExpanded = !tracksExpanded }
                                .padding(horizontal = 10.dp)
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

                    // Second toolbar row: the 48 dp targets do not fit in one row on a phone.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCycleLoopMode()
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_loop_mode")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.Repeat,
                                    contentDescription = "Playback mode: ${state.motion.loopMode.label}",
                                    tint = if (state.motion.loopMode == com.example.inkstudio.model.PlaybackLoopMode.BOOMERANG) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else if (state.motion.loopMode == com.example.inkstudio.model.PlaybackLoopMode.LOOP) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = state.motion.loopMode.label.take(3).uppercase(),
                                    fontSize = 6.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = onToggleMotionPaths,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_motion_paths")
                        ) {
                            Icon(
                                Icons.Rounded.Timeline,
                                contentDescription = if (state.showMotionPaths) "Hide motion paths" else "Show motion paths",
                                tint = if (state.showMotionPaths) Color(0xFFA855F7) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        IconButton(
                            onClick = onToggleOnionSkin,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_onion_skin")
                        ) {
                            Icon(
                                Icons.Rounded.Layers,
                                contentDescription = if (state.showOnionSkin) "Hide onion skin" else "Show onion skin",
                                tint = if (state.showOnionSkin) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAddKeyframe()
                            },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("add_keyframe_button")
                        ) {
                            Icon(
                                Icons.Rounded.Diamond,
                                contentDescription = if (hasKeyAtPlayhead) "Remove Keyframe" else "Add Keyframe",
                                tint = when {
                                    hasKeyAtPlayhead -> MaterialTheme.colorScheme.error
                                    kfTimes.isNotEmpty() -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(if (hasKeyAtPlayhead) 18.dp else 16.dp)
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
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                        .clickable { onScrubTime(kt) }
                                        .padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center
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
                        if (selectedNode != null) {
                            val propRows = listOf(
                                Triple("POS X", KeyframeProperty.X, Color(0xFFD8B4FE)),
                                Triple("POS Y", KeyframeProperty.Y, Color(0xFFC084FC)),
                                Triple("SCALE", KeyframeProperty.SCALE, Color(0xFF638BFF)),
                                Triple("ROT", KeyframeProperty.ROTATION, Color(0xFFFAD147)),
                                Triple("OPAC", KeyframeProperty.OPACITY, Color(0xFFFF8A5B))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // 220 dp minus the 48 dp second toolbar row keeps the expanded pocket height.
                                    .heightIn(max = 168.dp)
                                    .verticalScroll(rememberScrollState())
                                    .testTag("timeline_property_lanes"),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                propRows.forEach { (label, prop, dotColor) ->
                                    val propTimes = selectedNode.keyframes[prop].orEmpty().map { it.timeMs }.sorted()
                                    val hasAtNow = propTimes.any { abs(it - state.motion.currentTimeMs) < 35L }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                                            .padding(start = 6.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.width(56.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                                            Text(
                                                text = label,
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .timelineScrubInput(
                                                    state.motion.durationMs,
                                                    state.motion.beatSnap,
                                                    state.motion.bpm,
                                                    onScrubTime
                                                )
                                                .semantics { contentDescription = "$label lane for ${selectedNode.name}" }
                                        ) {
                                            Canvas(Modifier.fillMaxSize()) {
                                                val y = size.height / 2f
                                                val dur = max(100L, state.motion.durationMs)
                                                drawLine(
                                                    color = dotColor.copy(alpha = 0.26f),
                                                    start = Offset(0f, y),
                                                    end = Offset(size.width, y),
                                                    strokeWidth = 1.5f
                                                )
                                                propTimes.forEach { keyTime ->
                                                    val x = size.width * TimelineMath.fractionFor(keyTime, dur)
                                                    val active = abs(keyTime - state.motion.currentTimeMs) < 35L
                                                    val half = if (active) 5f else 3.8f
                                                    val path = Path().apply {
                                                        moveTo(x, y - half)
                                                        lineTo(x + half, y)
                                                        lineTo(x, y + half)
                                                        lineTo(x - half, y)
                                                        close()
                                                    }
                                                    drawPath(path, if (active) Color(0xFFFF6B57) else dotColor)
                                                }
                                                val px = size.width * TimelineMath.fractionFor(state.motion.currentTimeMs, dur)
                                                drawLine(
                                                    color = dotColor,
                                                    start = Offset(px, 4f),
                                                    end = Offset(px, size.height - 4f),
                                                    strokeWidth = 1.5f
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onTogglePropertyKeyframe(prop) },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("timeline_toggle_${prop.name.lowercase()}")
                                        ) {
                                            Icon(
                                                imageVector = if (hasAtNow) Icons.Rounded.Remove else Icons.Rounded.Add,
                                                contentDescription = if (hasAtNow) "Remove $label keyframe" else "Add $label keyframe",
                                                tint = if (hasAtNow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                if (animatedNodes.size > 1) {
                                    Text(
                                        text = "ALL ANIMATED LAYERS",
                                        fontSize = 7.5.sp,
                                        letterSpacing = 0.7.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                                    )
                                    animatedNodes.asReversed().forEach { node ->
                                        TrackRow(
                                            node = node,
                                            durationMs = state.motion.durationMs,
                                            currentTimeMs = state.motion.currentTimeMs,
                                            isSelected = node.id == selectedNode.id,
                                            beatSnap = state.motion.beatSnap,
                                            bpm = state.motion.bpm,
                                            onSelect = { onSelectNode(node.id) },
                                            onScrubTime = onScrubTime
                                        )
                                    }
                                }
                            }
                        } else if (animatedNodes.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Select a layer and add a keyframe to edit tracks.",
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
                                        isSelected = false,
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
            // Fixed height: the Canvas fills the box and its parent has a bounded height.
            .height(48.dp)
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
            .heightIn(min = 48.dp)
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
