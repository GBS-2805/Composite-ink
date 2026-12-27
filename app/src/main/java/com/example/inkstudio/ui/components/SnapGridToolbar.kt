package com.example.inkstudio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.LayoutGridMath
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.LayoutGridType
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import kotlin.math.abs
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
    layoutGrids: List<LayoutGrid> = emptyList(),
    activeLayoutGridId: String? = null,
    boardWidth: Float = 390f,
    boardHeight: Float = 700f,
    onSelectLayoutGrid: (String?) -> Unit = {},
    onAddLayoutGrid: (LayoutGridType) -> Unit = {},
    onApplyLayoutGridPreset: (LayoutGridMath.Preset) -> Unit = {},
    onUpdateLayoutGrid: ((LayoutGrid) -> LayoutGrid) -> Unit = {},
    onRemoveLayoutGrid: (String?) -> Unit = {},
    onSetLayoutGridVisible: (String, Boolean) -> Unit = { _, _ -> },
    onCreateGuidesFromLayoutGrids: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var panelTab by remember { mutableIntStateOf(0) }
    val activeGrid = layoutGrids.firstOrNull { it.id == activeLayoutGridId } ?: layoutGrids.firstOrNull()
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
                .padding(bottom = 272.dp, end = 32.dp),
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
                    // Opaque: canvas text behind the panel must not show through the controls.
                    color = panelSurface,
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
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("snap_grid_close")
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Collapse snap and grid toolbar",
                                    tint = mutedInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Panel tabs: Snap (background grid + snapping) and Layout (parametric layout grids)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickToggleChip(
                                label = "Snap",
                                active = panelTab == 0,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "snap_panel_tab_snap",
                                modifier = Modifier.weight(1f),
                                onClick = { panelTab = 0 }
                            )
                            QuickToggleChip(
                                label = "Layout",
                                active = panelTab == 1,
                                accentColor = accentColor,
                                inkColor = chipInk,
                                mutedColor = mutedInk,
                                outlineColor = outline,
                                testTag = "snap_panel_tab_layout",
                                modifier = Modifier.weight(1f),
                                onClick = { panelTab = 1 }
                            )
                        }

                        if (panelTab == 0) {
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
                                        .heightIn(min = 48.dp)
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
                                        .heightIn(min = 48.dp)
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
                        } else {
                            LayoutGridSection(
                                layoutGrids = layoutGrids,
                                activeGrid = activeGrid,
                                boardWidth = boardWidth,
                                boardHeight = boardHeight,
                                themeDark = themeDark,
                                accentColor = accentColor,
                                chipInk = chipInk,
                                mutedInk = mutedInk,
                                outline = outline,
                                onSelectLayoutGrid = onSelectLayoutGrid,
                                onAddLayoutGrid = onAddLayoutGrid,
                                onApplyLayoutGridPreset = onApplyLayoutGridPreset,
                                onUpdateLayoutGrid = onUpdateLayoutGrid,
                                onRemoveLayoutGrid = onRemoveLayoutGrid,
                                onSetLayoutGridVisible = onSetLayoutGridVisible,
                                onCreateGuides = onCreateGuidesFromLayoutGrids
                            )
                        }
                    }
                }
            }

            // Collapsed 48dp trigger button matching EditorLayersChip
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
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

private val LAYOUT_GRID_COLORS = listOf("#06B6D4", "#EC4899", "#F59E0B", "#10B981", "#8B5CF6")

@Composable
private fun PanelLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = Mono,
        fontSize = 7.5.sp,
        letterSpacing = 0.8.sp,
        color = color,
        modifier = modifier
    )
}

/** Layout tab: add/select grids, edit type, columns, gutters, rows, baseline, margins, units, color, opacity, check, guides. */
@Composable
private fun LayoutGridSection(
    layoutGrids: List<LayoutGrid>,
    activeGrid: LayoutGrid?,
    boardWidth: Float,
    boardHeight: Float,
    themeDark: Boolean,
    accentColor: Color,
    chipInk: Color,
    mutedInk: Color,
    outline: Color,
    onSelectLayoutGrid: (String?) -> Unit,
    onAddLayoutGrid: (LayoutGridType) -> Unit,
    onApplyLayoutGridPreset: (LayoutGridMath.Preset) -> Unit,
    onUpdateLayoutGrid: ((LayoutGrid) -> LayoutGrid) -> Unit,
    onRemoveLayoutGrid: (String?) -> Unit,
    onSetLayoutGridVisible: (String, Boolean) -> Unit,
    onCreateGuides: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelLabel("LAYOUT GRID", mutedInk, Modifier.padding(top = 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            QuickToggleChip(
                label = "+ Cols", active = false, accentColor = accentColor, inkColor = chipInk,
                mutedColor = chipInk, outlineColor = outline, testTag = "layout_add_columns",
                modifier = Modifier.weight(1f), onClick = { onAddLayoutGrid(LayoutGridType.COLUMNS) }
            )
            QuickToggleChip(
                label = "+ Modular", active = false, accentColor = accentColor, inkColor = chipInk,
                mutedColor = chipInk, outlineColor = outline, testTag = "layout_add_modular",
                modifier = Modifier.weight(1f), onClick = { onAddLayoutGrid(LayoutGridType.MODULAR) }
            )
            QuickToggleChip(
                label = "+ Base", active = false, accentColor = accentColor, inkColor = chipInk,
                mutedColor = chipInk, outlineColor = outline, testTag = "layout_add_baseline",
                modifier = Modifier.weight(1f), onClick = { onAddLayoutGrid(LayoutGridType.BASELINE) }
            )
        }

        PanelLabel("PRESETS", mutedInk, Modifier.padding(top = 4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LayoutGridMath.PRESETS.forEach { preset ->
                val selected = activeGrid != null && LayoutGridMath.matchesPreset(activeGrid, preset)
                QuickToggleChip(
                    label = preset.name,
                    active = selected,
                    accentColor = accentColor,
                    inkColor = chipInk,
                    mutedColor = mutedInk,
                    outlineColor = outline,
                    testTag = "layout_preset_${preset.slug}",
                    modifier = Modifier.width(104.dp),
                    onClick = { onApplyLayoutGridPreset(preset) }
                )
            }
        }

        if (layoutGrids.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PanelLabel("GRIDS", mutedInk)
                Text(
                    text = "${layoutGrids.count { it.visible }}/${layoutGrids.size} shown",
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
                layoutGrids.forEachIndexed { index, g ->
                    val selected = g.id == activeGrid?.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button) { onSelectLayoutGrid(g.id) }
                            .semantics {
                                contentDescription = "${g.type.label} grid" + if (g.visible) "" else ", hidden"
                                this.selected = selected
                            }
                            .testTag("layout_grid_chip_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent)
                                .border(1.dp, if (selected) accentColor else outline, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (g.visible) g.type.shortLabel else "${g.type.shortLabel} off",
                                fontFamily = Jakarta,
                                fontSize = 9.sp,
                                maxLines = 1,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (!g.visible) mutedInk.copy(alpha = 0.55f) else if (selected) chipInk else mutedInk
                            )
                        }
                    }
                }
            }
        }

        if (activeGrid == null) {
            Text(
                text = "No layout grid on this artboard. Add one above.",
                fontFamily = Jakarta,
                fontSize = 10.sp,
                color = mutedInk,
                modifier = Modifier.padding(top = 4.dp, end = 6.dp)
            )
            return@Column
        }

        PanelLabel("TYPE", mutedInk, Modifier.padding(top = 4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LayoutGridType.entries.forEach { type ->
                val selected = activeGrid.type == type
                QuickToggleChip(
                    label = type.label,
                    active = selected,
                    accentColor = accentColor,
                    inkColor = chipInk,
                    mutedColor = mutedInk,
                    outlineColor = outline,
                    testTag = "layout_type_${type.name.lowercase()}",
                    modifier = Modifier.weight(1f),
                    onClick = { if (!selected) onUpdateLayoutGrid { it.copy(type = type) } }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            QuickToggleChip(
                label = if (activeGrid.visible) "Visible" else "Hidden",
                active = activeGrid.visible,
                accentColor = accentColor,
                inkColor = chipInk,
                mutedColor = mutedInk,
                outlineColor = outline,
                testTag = "layout_toggle_visible",
                modifier = Modifier.weight(1f),
                onClick = { onSetLayoutGridVisible(activeGrid.id, !activeGrid.visible) }
            )
            QuickToggleChip(
                label = "Delete",
                active = false,
                accentColor = accentColor,
                inkColor = chipInk,
                mutedColor = chipInk,
                outlineColor = outline,
                testTag = "layout_remove_grid",
                modifier = Modifier.weight(1f),
                onClick = { onRemoveLayoutGrid(activeGrid.id) }
            )
        }

        val percent = activeGrid.usePercent
        val pxSel = !percent
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            QuickToggleChip(
                label = "px", active = pxSel, accentColor = accentColor, inkColor = chipInk,
                mutedColor = mutedInk, outlineColor = outline, testTag = "layout_unit_px",
                modifier = Modifier.weight(1f),
                onClick = { if (!pxSel) onUpdateLayoutGrid { LayoutGridMath.convertUnits(it, boardWidth, boardHeight, false) } }
            )
            QuickToggleChip(
                label = "%", active = percent, accentColor = accentColor, inkColor = chipInk,
                mutedColor = mutedInk, outlineColor = outline, testTag = "layout_unit_percent",
                modifier = Modifier.weight(1f),
                onClick = { if (pxSel) onUpdateLayoutGrid { LayoutGridMath.convertUnits(it, boardWidth, boardHeight, true) } }
            )
        }

        val unitText = if (percent) "%" else "px"
        val dimStep = if (percent) 1f else 4f
        val baseStep = if (percent) 0.5f else 2f
        val maxDim = if (percent) 40f else 400f
        fun fmt(v: Float): String = if (abs(v - v.roundToInt()) < 0.05f) "${v.roundToInt()} $unitText" else "${(v * 10f).roundToInt() / 10f} $unitText"
        fun stepped(cur: Float, delta: Float, minV: Float, maxV: Float): Float = (cur + delta).coerceIn(minV, maxV)

        if (activeGrid.type != LayoutGridType.BASELINE) {
            StepperRow(
                label = "COLUMNS",
                valueText = "${activeGrid.columns}",
                canMinus = activeGrid.columns > 1,
                canPlus = activeGrid.columns < 24,
                onMinus = { onUpdateLayoutGrid { it.copy(columns = (it.columns - 1).coerceIn(1, 24)) } },
                onPlus = { onUpdateLayoutGrid { it.copy(columns = (it.columns + 1).coerceIn(1, 24)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_columns"
            )
            StepperRow(
                label = "GUTTER",
                valueText = fmt(activeGrid.gutter),
                canMinus = activeGrid.gutter > 0.05f,
                canPlus = activeGrid.gutter < maxDim - 0.05f,
                onMinus = { onUpdateLayoutGrid { g -> g.copy(gutter = stepped(g.gutter, -dimStep, 0f, maxDim)) } },
                onPlus = { onUpdateLayoutGrid { g -> g.copy(gutter = stepped(g.gutter, dimStep, 0f, maxDim)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_gutter"
            )
        }

        if (activeGrid.type == LayoutGridType.MODULAR) {
            StepperRow(
                label = "ROWS",
                valueText = "${activeGrid.rows}",
                canMinus = activeGrid.rows > 1,
                canPlus = activeGrid.rows < 24,
                onMinus = { onUpdateLayoutGrid { it.copy(rows = (it.rows - 1).coerceIn(1, 24)) } },
                onPlus = { onUpdateLayoutGrid { it.copy(rows = (it.rows + 1).coerceIn(1, 24)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_rows"
            )
            StepperRow(
                label = "ROW GUTTER",
                valueText = fmt(activeGrid.rowGutter),
                canMinus = activeGrid.rowGutter > 0.05f,
                canPlus = activeGrid.rowGutter < maxDim - 0.05f,
                onMinus = { onUpdateLayoutGrid { g -> g.copy(rowGutter = stepped(g.rowGutter, -dimStep, 0f, maxDim)) } },
                onPlus = { onUpdateLayoutGrid { g -> g.copy(rowGutter = stepped(g.rowGutter, dimStep, 0f, maxDim)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_row_gutter"
            )
        }

        if (activeGrid.type == LayoutGridType.BASELINE) {
            val minBase = if (percent) 1f else 4f
            val maxBase = if (percent) 30f else 300f
            StepperRow(
                label = "BASELINE",
                valueText = fmt(activeGrid.baselineSpacing),
                canMinus = activeGrid.baselineSpacing > minBase + 0.05f,
                canPlus = activeGrid.baselineSpacing < maxBase - 0.05f,
                onMinus = { onUpdateLayoutGrid { g -> g.copy(baselineSpacing = stepped(g.baselineSpacing, -baseStep, minBase, maxBase)) } },
                onPlus = { onUpdateLayoutGrid { g -> g.copy(baselineSpacing = stepped(g.baselineSpacing, baseStep, minBase, maxBase)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_baseline"
            )
            StepperRow(
                label = "OFFSET",
                valueText = fmt(activeGrid.baselineOffset),
                canMinus = activeGrid.baselineOffset > 0.05f,
                canPlus = activeGrid.baselineOffset < maxBase - 0.05f,
                onMinus = { onUpdateLayoutGrid { g -> g.copy(baselineOffset = stepped(g.baselineOffset, -baseStep, 0f, maxBase)) } },
                onPlus = { onUpdateLayoutGrid { g -> g.copy(baselineOffset = stepped(g.baselineOffset, baseStep, 0f, maxBase)) } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_offset"
            )
        }

        var marginsLinked by remember(activeGrid.id) { mutableStateOf(true) }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelLabel("MARGINS", mutedInk, Modifier.weight(1f))
            QuickToggleChip(
                label = if (marginsLinked) "All linked" else "Link sides",
                active = marginsLinked,
                accentColor = accentColor,
                inkColor = chipInk,
                mutedColor = mutedInk,
                outlineColor = outline,
                testTag = "layout_margin_link",
                modifier = Modifier.width(104.dp),
                onClick = { marginsLinked = !marginsLinked }
            )
        }
        if (marginsLinked) {
            StepperRow(
                label = "ALL SIDES",
                valueText = fmt(activeGrid.marginLeft),
                canMinus = activeGrid.marginLeft > 0.05f,
                canPlus = activeGrid.marginLeft < maxDim - 0.05f,
                onMinus = { onUpdateLayoutGrid { g ->
                    val v = stepped(g.marginLeft, -dimStep, 0f, maxDim)
                    g.copy(marginTop = v, marginRight = v, marginBottom = v, marginLeft = v)
                } },
                onPlus = { onUpdateLayoutGrid { g ->
                    val v = stepped(g.marginLeft, dimStep, 0f, maxDim)
                    g.copy(marginTop = v, marginRight = v, marginBottom = v, marginLeft = v)
                } },
                accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                testTagPrefix = "layout_grid_margin_all"
            )
        } else {
            data class MarginSpec(val label: String, val key: String, val value: Float, val apply: (LayoutGrid, Float) -> LayoutGrid)
            val specs = listOf(
                MarginSpec("TOP", "top", activeGrid.marginTop) { g, v -> g.copy(marginTop = v) },
                MarginSpec("RIGHT", "right", activeGrid.marginRight) { g, v -> g.copy(marginRight = v) },
                MarginSpec("BOTTOM", "bottom", activeGrid.marginBottom) { g, v -> g.copy(marginBottom = v) },
                MarginSpec("LEFT", "left", activeGrid.marginLeft) { g, v -> g.copy(marginLeft = v) }
            )
            specs.forEach { spec ->
                StepperRow(
                    label = spec.label,
                    valueText = fmt(spec.value),
                    canMinus = spec.value > 0.05f,
                    canPlus = spec.value < maxDim - 0.05f,
                    onMinus = { onUpdateLayoutGrid { g -> spec.apply(g, stepped(spec.value, -dimStep, 0f, maxDim)) } },
                    onPlus = { onUpdateLayoutGrid { g -> spec.apply(g, stepped(spec.value, dimStep, 0f, maxDim)) } },
                    accentColor = accentColor, inkColor = chipInk, mutedColor = mutedInk, outlineColor = outline,
                    testTagPrefix = "layout_grid_margin_${spec.key}"
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelLabel("GRID OPACITY", mutedInk)
            Text(
                text = "${(activeGrid.opacity * 100f).roundToInt()}%",
                fontFamily = Mono,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                color = chipInk
            )
        }
        Slider(
            value = activeGrid.opacity.coerceIn(0f, 1f),
            onValueChange = { v -> onUpdateLayoutGrid { it.copy(opacity = v) } },
            valueRange = 0f..1f,
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp).testTag("layout_grid_opacity_slider"),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = outline
            )
        )

        PanelLabel("LINE COLOR", mutedInk, Modifier.padding(top = 2.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LAYOUT_GRID_COLORS.forEach { hex ->
                val selected = activeGrid.colorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clickable(role = Role.Button) { onUpdateLayoutGrid { it.copy(colorHex = hex) } }
                        .semantics {
                            contentDescription = "Line color $hex"
                            this.selected = selected
                        }
                        .testTag("layout_color_${hex.removePrefix("#").lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex, accentColor))
                            .border(if (selected) 2.dp else 1.dp, if (selected) accentColor else outline, CircleShape)
                    )
                }
            }
        }

        val check = LayoutGridMath.gapCheck(boardWidth, boardHeight, activeGrid)
        // Darker status colors on the light surface so the small text keeps 4.5:1 contrast.
        val okColor = if (themeDark) Color(0xFF34D399) else Color(0xFF047857)
        val warnColor = if (themeDark) Color(0xFFF59E0B) else Color(0xFFB45309)
        Text(
            text = if (check.even) "OK · ${check.message}" else "CHECK · ${check.message}",
            fontFamily = Mono,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (check.even) okColor else warnColor,
            modifier = Modifier.padding(top = 4.dp, end = 4.dp).testTag("layout_grid_check")
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, end = 4.dp)
                .minimumInteractiveComponentSize()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.20f))
                .border(1.dp, accentColor, RoundedCornerShape(12.dp))
                .clickable { onCreateGuides() }
                .testTag("layout_create_guides"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Create guides",
                fontFamily = Jakarta,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = chipInk
            )
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    canMinus: Boolean,
    canPlus: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    accentColor: Color,
    inkColor: Color,
    mutedColor: Color,
    outlineColor: Color,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = Mono,
            fontSize = 7.5.sp,
            letterSpacing = 0.8.sp,
            color = mutedColor,
            modifier = Modifier.weight(1f)
        )
        val name = label.lowercase()
        StepButton("−", canMinus, inkColor, mutedColor, outlineColor, "Decrease $name", "${testTagPrefix}_minus", onMinus)
        Text(
            text = valueText,
            fontFamily = Mono,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = inkColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 56.dp)
        )
        StepButton("+", canPlus, inkColor, mutedColor, outlineColor, "Increase $name", "${testTagPrefix}_plus", onPlus)
    }
}

@Composable
private fun StepButton(
    label: String,
    enabled: Boolean,
    inkColor: Color,
    mutedColor: Color,
    outlineColor: Color,
    description: String,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .width(44.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, outlineColor, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Mono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) inkColor else mutedColor.copy(alpha = 0.4f)
            )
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
            .heightIn(min = 48.dp)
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
