package com.example.inkstudio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlin.math.roundToInt

/**
 * Compact floating quick-toggle toolbar anchored directly above the Layers chip.
 * Gives one-tap access to snap-to-guides, snap-to-grid, grid style cycling,
 * snapping distance (2..24 px), and grid overlay opacity (0..100%).
 */
@Composable
fun SnapGridToolbar(
    smartGuidesEnabled: Boolean,
    snapToGrid: Boolean,
    snapThreshold: Float,
    gridMode: GridMode,
    gridOpacity: Float,
    gridSize: Float,
    themeDark: Boolean,
    accentColor: Color,
    onToggleGuides: () -> Unit,
    onToggleSnapToGrid: () -> Unit,
    onCycleGridMode: () -> Unit,
    onSnapThresholdChange: (Float) -> Unit,
    onGridOpacityChange: (Float) -> Unit,
    onGridSizeChange: (Float) -> Unit,
    pinnedGuideCount: Int = 0,
    onAddVerticalGuide: () -> Unit = {},
    onAddHorizontalGuide: () -> Unit = {},
    onClearPinnedGuides: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var lastHapticSnap by remember { mutableIntStateOf(snapThreshold.roundToInt()) }
    val haptic = rememberGatedHaptic()

    val chipBg = if (themeDark) Color(0xE618181C) else Color(0xF5FFFFFF)
    val chipLine = if (themeDark) Color(0x33F2EEE6) else Color(0x2B121211)
    val chipInk = if (themeDark) Color(0xFFF4F4F5) else Color(0xFF121211)
    val mutedInk = if (themeDark) Color(0xFFA1A1AA) else Color(0xFF5A5651)
    val panelSurface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Keep the expanded panel below the top bar so the top bar never covers its close button.
        // The bottom padding (272dp), toggle (48dp) and gap (8dp) sit below the panel.
        val maxPanelHeight = (maxHeight - 328.dp - 216.dp).coerceAtLeast(200.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 272.dp, end = 24.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = panelSurface.copy(alpha = 0.97f),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 248.dp, max = 272.dp)
                        .heightIn(max = maxPanelHeight)
                        .border(1.dp, outline, RoundedCornerShape(18.dp))
                        .testTag("snap_grid_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SNAP & GRID",
                                fontFamily = Mono,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = accentColor
                            )
                            IconButton(
                                onClick = { expanded = false },
                                modifier = Modifier.size(48.dp).testTag("snap_grid_close")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Collapse snap and grid toolbar",
                                    tint = mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Quick toggles: Guides, Grid Snap, Grid Mode
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickToggleChip(
                                label = "Guides",
                                active = smartGuidesEnabled,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "snap_toggle_guides",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleGuides()
                                }
                            )
                            QuickToggleChip(
                                label = "Grid",
                                active = snapToGrid,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "snap_toggle_grid",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSnapToGrid()
                                }
                            )
                            QuickToggleChip(
                                label = when (gridMode) {
                                    GridMode.DOTS -> "Dots"
                                    GridMode.LINES -> "Lines"
                                    GridMode.ISOMETRIC -> "Iso"
                                    GridMode.NONE -> "Off"
                                },
                                active = gridMode != GridMode.NONE,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "snap_cycle_grid_mode",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCycleGridMode()
                                }
                            )
                        }

                        // Grid step chips: one tap sets the rendered grid spacing and snap step.
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GRID STEP",
                                fontFamily = Mono,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedInk
                            )
                            Text(
                                text = "${gridSize.roundToInt()} px",
                                fontFamily = Mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = chipInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.inkstudio.data.KitsRepository.GRID_STEPS.forEach { step ->
                                val px = step.roundToInt()
                                val isSelected = gridSize.roundToInt() == px
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onGridSizeChange(step)
                                        }
                                        .testTag("grid_step_$px"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (isSelected) accentColor else outline,
                                                RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$px",
                                            fontFamily = Mono,
                                            fontSize = 7.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) accentColor else mutedInk
                                        )
                                    }
                                }
                            }
                        }

                        // Snapping distance slider + presets
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SNAP DISTANCE",
                                fontFamily = Mono,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedInk
                            )
                            Text(
                                text = "${snapThreshold.roundToInt()} px",
                                fontFamily = Mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = chipInk
                            )
                        }
                        Slider(
                            value = snapThreshold.coerceIn(2f, 24f),
                            onValueChange = { v ->
                                val rounded = v.roundToInt()
                                if (rounded != lastHapticSnap) {
                                    lastHapticSnap = rounded
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSnapThresholdChange(rounded.toFloat())
                            },
                            valueRange = 2f..24f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp)
                                .testTag("snap_distance_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = outline
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(4, 8, 12, 16).forEach { px ->
                                val isSelected = snapThreshold.roundToInt() == px
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .height(48.dp)
                                        .clickable {
                                            lastHapticSnap = px
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSnapThresholdChange(px.toFloat())
                                        }
                                        .testTag("snap_preset_${px}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (isSelected) accentColor else outline,
                                                RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${px}px",
                                            fontFamily = Mono,
                                            fontSize = 7.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) accentColor else mutedInk
                                        )
                                    }
                                }
                            }
                        }

                        // Grid overlay opacity slider
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GRID OPACITY",
                                fontFamily = Mono,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedInk
                            )
                            Text(
                                text = if (gridMode == GridMode.NONE) "OFF" else "${(gridOpacity * 100f).roundToInt()}%",
                                fontFamily = Mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = chipInk
                            )
                        }
                        Slider(
                            value = if (gridMode == GridMode.NONE) 0f else gridOpacity.coerceIn(0f, 1f),
                            onValueChange = { onGridOpacityChange(it) },
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 4.dp)
                                .testTag("grid_opacity_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor,
                                inactiveTrackColor = outline
                            )
                        )

                        // Pinned artboard ruler guides
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PINNED GUIDES",
                                fontFamily = Mono,
                                fontSize = 7.5.sp,
                                letterSpacing = 0.8.sp,
                                color = mutedInk
                            )
                            Text(
                                text = "$pinnedGuideCount",
                                fontFamily = Mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = chipInk
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            QuickToggleChip(
                                label = "+ V",
                                active = false,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = chipInk,
                                outlineColor = outline,
                                testTag = "add_vertical_guide",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddVerticalGuide()
                                }
                            )
                            QuickToggleChip(
                                label = "+ H",
                                active = false,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = chipInk,
                                outlineColor = outline,
                                testTag = "add_horizontal_guide",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddHorizontalGuide()
                                }
                            )
                            QuickToggleChip(
                                label = "Clear",
                                active = pinnedGuideCount > 0,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "clear_pinned_guides",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (pinnedGuideCount > 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onClearPinnedGuides()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Collapsed 48dp trigger button matching EditorLayersChip
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = !expanded
                    }
                    .semantics { contentDescription = "Snap and grid controls" }
                    .testTag("snap_grid_toggle_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (expanded) accentColor.copy(alpha = 0.22f) else chipBg)
                            .border(
                                1.dp,
                                if (expanded) accentColor else chipLine,
                                RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (smartGuidesEnabled) Icons.Rounded.Straighten else Icons.Rounded.GridOn,
                            contentDescription = null,
                            tint = if (expanded) accentColor else chipInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (smartGuidesEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(10.dp)
                                .background(accentColor, CircleShape)
                                .border(1.5.dp, chipBg, CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleChip(
    label: String,
    active: Boolean,
    accentColor: Color,
    inkColor: Color,
    mutedColor: Color,
    outlineColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$label ${if (active) "on" else "off"}" }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (active) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                .border(1.dp, if (active) accentColor else outlineColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) inkColor else mutedColor,
                maxLines = 1
            )
        }
    }
}
