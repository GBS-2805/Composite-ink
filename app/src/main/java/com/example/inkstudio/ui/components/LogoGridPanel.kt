package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.touch.AxisGuideKind
import com.example.inkstudio.engine.touch.GridTab
import com.example.inkstudio.engine.touch.LogoGridMath
import com.example.inkstudio.engine.touch.LogoGridSettings
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class GridField {
    CELL, COUNT, RINGS, RING_SPACING, SPOKES, SPOKE_STEP, RAD_CX, RAD_CY,
    CIRCLE_D, CIRCLE_STEP, CIRCLE_COUNT, CIRCLE_CX, CIRCLE_CY,
    ROT_COUNT, ROT_TOTAL, FREE_ANGLE
}

private fun gridFmt(value: Float): String =
    if (abs(value - value.roundToInt()) < 0.05f) value.roundToInt().toString()
    else String.format(Locale.US, "%.1f", value)

/**
 * Logo grid builder card. Same compact card style as the spacing card: it sits
 * above the dock, closes back to the canvas, and every touch target is 48 dp.
 * Numbers can be typed on the number pad (tap) or scrubbed (horizontal drag).
 */
@Composable
fun LogoGridPanel(
    state: StudioUiState,
    onTab: (GridTab) -> Unit,
    onLogoGrid: ((LogoGridSettings) -> LogoGridSettings) -> Unit,
    onToggleGrid: () -> Unit,
    onToggleHide: () -> Unit,
    onRotateCount: (Int) -> Unit,
    onRotateTotal: (Float) -> Unit,
    onRotateAsGuides: (Boolean) -> Unit,
    onFreeAngle: (Float) -> Unit,
    onAddCircle: () -> Unit,
    onCopyCircles: () -> Unit,
    onAddAxis: (AxisGuideKind) -> Unit,
    onClearGuides: () -> Unit,
    onApplyRotate: () -> Unit,
    onUseShapeCentreRadial: () -> Unit = {},
    onUseShapeCentreCircle: () -> Unit = {},
    onSmartGuides: (Boolean) -> Unit = {},
    onSnapToGrid: (Boolean) -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.gridOpen) return
    val board = state.artboard
    val g = board.logoGrid
    val boardW = board.width
    val boardH = board.height
    val radCx = LogoGridMath.centreOrFallback(g.radialCx, boardW)
    val radCy = LogoGridMath.centreOrFallback(g.radialCy, boardH)
    val cirCx = LogoGridMath.centreOrFallback(g.circleCx, boardW)
    val cirCy = LogoGridMath.centreOrFallback(g.circleCy, boardH)

    var activeField by remember { mutableStateOf<GridField?>(null) }
    var buffer by remember { mutableStateOf("") }
    LaunchedEffect(state.gridOpen, state.gridTab) {
        activeField = null
        buffer = ""
    }

    val surface = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val errorColor = MaterialTheme.colorScheme.error

    fun openField(field: GridField, initial: String) {
        activeField = field
        buffer = initial
    }

    fun keyPress(key: String) {
        if (key == "back") {
            buffer = buffer.dropLast(1)
        } else if (key == ".") {
            if (!buffer.contains(".")) buffer = if (buffer.isEmpty()) "0." else buffer + "."
        } else if (key.length == 1 && key[0].isDigit()) {
            if (buffer.length < 7) buffer = if (buffer == "0") key else buffer + key
        }
    }

    fun commitBuffer() {
        val v = buffer.toFloatOrNull() ?: 0f
        when (activeField) {
            GridField.CELL -> onLogoGrid { it.copy(squareCell = v.coerceIn(LogoGridMath.MIN_CELL, 400f)) }
            GridField.COUNT -> onLogoGrid { it.copy(squareCount = v.roundToInt().coerceIn(1, 100)) }
            GridField.RINGS -> onLogoGrid { it.copy(rings = v.roundToInt().coerceIn(1, LogoGridMath.MAX_RINGS)) }
            GridField.RING_SPACING -> onLogoGrid { it.copy(ringSpacing = v.coerceIn(LogoGridMath.MIN_RING_SPACING, 400f)) }
            GridField.SPOKES -> onLogoGrid { it.copy(spokes = v.roundToInt().coerceIn(2, 120)) }
            GridField.SPOKE_STEP -> onLogoGrid { it.copy(spokeStep = v.coerceIn(1f, 180f)) }
            GridField.RAD_CX -> onLogoGrid { it.copy(radialCx = v.coerceIn(0f, boardW)) }
            GridField.RAD_CY -> onLogoGrid { it.copy(radialCy = v.coerceIn(0f, boardH)) }
            GridField.CIRCLE_D -> onLogoGrid { it.copy(circleDiameter = v.coerceIn(LogoGridMath.MIN_CIRCLE_DIAMETER, 2000f)) }
            GridField.CIRCLE_STEP -> onLogoGrid { it.copy(circleStep = v.coerceIn(-2000f, 2000f)) }
            GridField.CIRCLE_COUNT -> onLogoGrid { it.copy(circleCount = v.roundToInt().coerceIn(1, 24)) }
            GridField.CIRCLE_CX -> onLogoGrid { it.copy(circleCx = v.coerceIn(0f, boardW)) }
            GridField.CIRCLE_CY -> onLogoGrid { it.copy(circleCy = v.coerceIn(0f, boardH)) }
            GridField.ROT_COUNT -> onRotateCount(v.roundToInt())
            GridField.ROT_TOTAL -> onRotateTotal(v)
            GridField.FREE_ANGLE -> onFreeAngle(v)
            null -> Unit
        }
        activeField = null
        buffer = ""
    }

    val selectedCount = state.selectedIds.size
    val rotationCopies = if (g.hidden) 0 else ((state.gridRotateCount - 1) * maxOf(1, selectedCount)).let {
        if (state.gridRotateAsGuides) state.gridRotateCount - 1 else it
    }
    val keypadOpen = activeField != null

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 10.dp, end = 10.dp, bottom = 116.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(surface.copy(alpha = 0.98f))
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("grid_panel"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Header: title, grid on/off, hide all guides, close.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "LOGO GRID",
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Chip(
                    text = if (g.visible && !g.hidden) "Grid on" else "Grid off",
                    selected = g.visible && !g.hidden,
                    tag = "grid_toggle",
                    accent = accent, onAccent = onAccent, ink = ink, line = line
                ) { onToggleGrid() }
                Chip(
                    text = if (g.hidden) "Show guides" else "Hide guides",
                    selected = g.hidden,
                    tag = "grid_hide_all",
                    accent = accent, onAccent = onAccent, ink = ink, line = line
                ) { onToggleHide() }
                GridClose(tag = "grid_close", description = "Close logo grid", ink = ink) {
                    activeField = null
                    onClose()
                }
            }

            // Section tabs.
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GridTab.entries.forEach { tab ->
                    Chip(
                        text = tab.label,
                        selected = state.gridTab == tab,
                        tag = "grid_tab_${tab.name.lowercase()}",
                        accent = accent, onAccent = onAccent, ink = ink, line = line
                    ) { onTab(tab) }
                }
            }

            // Phase C: two toggles, one tap each, remembered per session.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Chip(
                    text = "Smart guides",
                    selected = state.smartGuidesEnabled,
                    tag = "grid_smart_guides",
                    accent = accent, onAccent = onAccent, ink = ink, line = line
                ) { onSmartGuides(!state.smartGuidesEnabled) }
                Chip(
                    text = "Snap to grid",
                    selected = state.snapToGrid,
                    tag = "grid_snap_to_grid",
                    accent = accent, onAccent = onAccent, ink = ink, line = line
                ) { onSnapToGrid(!state.snapToGrid) }
            }

            when (state.gridTab) {
                GridTab.SQUARE -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Chip("Square on", g.squareOn, "grid_square_on", accent, onAccent, ink, line) {
                            onLogoGrid { it.copy(squareOn = !it.squareOn, visible = true, hidden = false) }
                        }
                        Chip("Cell", !g.squareByCount, "grid_by_cell", accent, onAccent, ink, line) {
                            onLogoGrid { it.copy(squareByCount = false) }
                        }
                        Chip("Count", g.squareByCount, "grid_by_count", accent, onAccent, ink, line) {
                            onLogoGrid { it.copy(squareByCount = true) }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (g.squareByCount) {
                            NumBox(
                                label = "COUNT",
                                value = if (activeField == GridField.COUNT) buffer.ifEmpty { "0" } else g.squareCount.toString(),
                                tag = "grid_count",
                                active = activeField == GridField.COUNT,
                                accent = accent, ink = ink, line = line,
                                onTap = { openField(GridField.COUNT, g.squareCount.toString()) },
                                onScrub = { dp -> onLogoGrid { it.copy(squareCount = (it.squareCount + dp / 12f).roundToInt().coerceIn(1, 100)) } }
                            )
                            Text(
                                "cell ${LogoGridMath.cellLabel(boardW, g)}",
                                fontFamily = Mono, fontSize = 10.sp, color = ink.copy(alpha = 0.6f),
                                modifier = Modifier.testTag("grid_cell_label")
                            )
                        } else {
                            NumBox(
                                label = "CELL",
                                value = if (activeField == GridField.CELL) buffer.ifEmpty { "0" } else gridFmt(g.squareCell),
                                tag = "grid_cell",
                                active = activeField == GridField.CELL,
                                accent = accent, ink = ink, line = line,
                                onTap = { openField(GridField.CELL, gridFmt(g.squareCell)) },
                                onScrub = { dp -> onLogoGrid { it.copy(squareCell = (it.squareCell + dp).coerceIn(LogoGridMath.MIN_CELL, 400f)) } }
                            )
                            Text(
                                "${LogoGridMath.squareLines(boardW, boardH, g.copy(squareOn = true)).count { it.isVertical } + 1} x ${LogoGridMath.squareLines(boardW, boardH, g.copy(squareOn = true)).count { !it.isVertical } + 1} cells",
                                fontFamily = Mono, fontSize = 10.sp, color = ink.copy(alpha = 0.6f),
                                modifier = Modifier.testTag("grid_cells_label")
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { onLogoGrid { it.copy(snapToGrid = !it.snapToGrid) } }
                                .semantics { contentDescription = "Snap drawing and dragging to the grid lines" }
                                .testTag("grid_snap"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("Snap", fontFamily = Mono, fontSize = 9.sp, color = ink.copy(alpha = 0.7f))
                            Switch(
                                checked = g.snapToGrid,
                                onCheckedChange = { v -> onLogoGrid { it.copy(snapToGrid = v) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = onAccent, checkedTrackColor = accent)
                            )
                        }
                    }
                }

                GridTab.RADIAL -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Radial on", g.radialOn, "grid_radial_on", accent, onAccent, ink, line) {
                            onLogoGrid { it.copy(radialOn = !it.radialOn, visible = true, hidden = false) }
                        }
                        NumBox(
                            label = "RINGS",
                            value = if (activeField == GridField.RINGS) buffer.ifEmpty { "0" } else g.rings.toString(),
                            tag = "grid_rings",
                            active = activeField == GridField.RINGS,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.RINGS, g.rings.toString()) },
                            onScrub = { dp -> onLogoGrid { it.copy(rings = (it.rings + dp / 12f).roundToInt().coerceIn(1, LogoGridMath.MAX_RINGS)) } }
                        )
                        NumBox(
                            label = "SPACING",
                            value = if (activeField == GridField.RING_SPACING) buffer.ifEmpty { "0" } else gridFmt(g.ringSpacing),
                            tag = "grid_ring_spacing",
                            active = activeField == GridField.RING_SPACING,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.RING_SPACING, gridFmt(g.ringSpacing)) },
                            onScrub = { dp -> onLogoGrid { it.copy(ringSpacing = (it.ringSpacing + dp).coerceIn(LogoGridMath.MIN_RING_SPACING, 400f)) } }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumBox(
                            label = "SPOKES",
                            value = if (activeField == GridField.SPOKES) buffer.ifEmpty { "0" } else g.spokes.toString(),
                            tag = "grid_spokes",
                            active = activeField == GridField.SPOKES,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.SPOKES, g.spokes.toString()) },
                            onScrub = { dp -> onLogoGrid { it.copy(spokes = (it.spokes + dp / 12f).roundToInt().coerceIn(2, 120)) } }
                        )
                        NumBox(
                            label = "ANGLE",
                            value = if (activeField == GridField.SPOKE_STEP) buffer.ifEmpty { "0" } else gridFmt(g.spokeStep),
                            tag = "grid_spoke_step",
                            active = activeField == GridField.SPOKE_STEP,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.SPOKE_STEP, gridFmt(g.spokeStep)) },
                            onScrub = { dp -> onLogoGrid { it.copy(spokeStep = (it.spokeStep + dp / 4f).coerceIn(1f, 180f)) } }
                        )
                        NumBox(
                            label = "CX",
                            value = if (activeField == GridField.RAD_CX) buffer.ifEmpty { "0" } else gridFmt(radCx),
                            tag = "grid_radial_cx",
                            active = activeField == GridField.RAD_CX,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.RAD_CX, gridFmt(radCx)) },
                            onScrub = { dp -> onLogoGrid { it.copy(radialCx = (radCx + dp).coerceIn(0f, boardW)) } }
                        )
                        NumBox(
                            label = "CY",
                            value = if (activeField == GridField.RAD_CY) buffer.ifEmpty { "0" } else gridFmt(radCy),
                            tag = "grid_radial_cy",
                            active = activeField == GridField.RAD_CY,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.RAD_CY, gridFmt(radCy)) },
                            onScrub = { dp -> onLogoGrid { it.copy(radialCy = (radCy + dp).coerceIn(0f, boardH)) } }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Shape centre", false, "grid_shape_centre_radial", accent, onAccent, ink, line) {
                            activeField = null
                            onUseShapeCentreRadial()
                        }
                        Text(
                            "Copy the selected shape's centre into CX / CY",
                            fontFamily = Jakarta, fontSize = 10.5.sp, color = ink.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    state.gridError?.let { err ->
                        Text(err, fontFamily = Jakarta, fontSize = 12.sp, color = errorColor, modifier = Modifier.testTag("grid_error"))
                    }
                }

                GridTab.CIRCLES -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumBox(
                            label = "DIAMETER",
                            value = if (activeField == GridField.CIRCLE_D) buffer.ifEmpty { "0" } else gridFmt(g.circleDiameter),
                            tag = "grid_circle_diameter",
                            active = activeField == GridField.CIRCLE_D,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.CIRCLE_D, gridFmt(g.circleDiameter)) },
                            onScrub = { dp -> onLogoGrid { it.copy(circleDiameter = (it.circleDiameter + dp).coerceIn(LogoGridMath.MIN_CIRCLE_DIAMETER, 2000f)) } }
                        )
                        NumBox(
                            label = "STEP",
                            value = if (activeField == GridField.CIRCLE_STEP) buffer.ifEmpty { "0" } else gridFmt(g.circleStep),
                            tag = "grid_circle_step",
                            active = activeField == GridField.CIRCLE_STEP,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.CIRCLE_STEP, gridFmt(g.circleStep)) },
                            onScrub = { dp -> onLogoGrid { it.copy(circleStep = (it.circleStep + dp).coerceIn(-2000f, 2000f)) } }
                        )
                        NumBox(
                            label = "COPIES",
                            value = if (activeField == GridField.CIRCLE_COUNT) buffer.ifEmpty { "0" } else g.circleCount.toString(),
                            tag = "grid_circle_count",
                            active = activeField == GridField.CIRCLE_COUNT,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.CIRCLE_COUNT, g.circleCount.toString()) },
                            onScrub = { dp -> onLogoGrid { it.copy(circleCount = (it.circleCount + dp / 12f).roundToInt().coerceIn(1, 24)) } }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumBox(
                            label = "CX",
                            value = if (activeField == GridField.CIRCLE_CX) buffer.ifEmpty { "0" } else gridFmt(cirCx),
                            tag = "grid_circle_cx",
                            active = activeField == GridField.CIRCLE_CX,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.CIRCLE_CX, gridFmt(cirCx)) },
                            onScrub = { dp -> onLogoGrid { it.copy(circleCx = (cirCx + dp).coerceIn(0f, boardW)) } }
                        )
                        NumBox(
                            label = "CY",
                            value = if (activeField == GridField.CIRCLE_CY) buffer.ifEmpty { "0" } else gridFmt(cirCy),
                            tag = "grid_circle_cy",
                            active = activeField == GridField.CIRCLE_CY,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.CIRCLE_CY, gridFmt(cirCy)) },
                            onScrub = { dp -> onLogoGrid { it.copy(circleCy = (cirCy + dp).coerceIn(0f, boardH)) } }
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Shape centre", false, "grid_shape_centre_circle", accent, onAccent, ink, line) {
                            activeField = null
                            onUseShapeCentreCircle()
                        }
                        Text(
                            "Drag the round handle on the board, or set CX / CY",
                            fontFamily = Jakarta, fontSize = 10.5.sp, color = ink.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        GridButton("Add circle", "grid_add_circle", primary = false, enabled = true, accent, onAccent, line, ink, Modifier.weight(1f)) {
                            activeField = null
                            onAddCircle()
                        }
                        GridButton("Copy at step", "grid_copy_circles", primary = true, enabled = true, accent, onAccent, line, ink, Modifier.weight(1f)) {
                            activeField = null
                            onCopyCircles()
                        }
                    }
                    state.gridError?.let { err ->
                        Text(err, fontFamily = Jakarta, fontSize = 12.sp, color = errorColor, modifier = Modifier.testTag("grid_error"))
                    }
                }

                GridTab.ROTATE -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumBox(
                            label = "COUNT",
                            value = if (activeField == GridField.ROT_COUNT) buffer.ifEmpty { "0" } else state.gridRotateCount.toString(),
                            tag = "grid_rotate_count",
                            active = activeField == GridField.ROT_COUNT,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.ROT_COUNT, state.gridRotateCount.toString()) },
                            onScrub = { dp -> onRotateCount((state.gridRotateCount + dp / 12f).roundToInt()) }
                        )
                        NumBox(
                            label = "TOTAL°",
                            value = if (activeField == GridField.ROT_TOTAL) buffer.ifEmpty { "0" } else gridFmt(state.gridRotateTotal),
                            tag = "grid_rotate_total",
                            active = activeField == GridField.ROT_TOTAL,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.ROT_TOTAL, gridFmt(state.gridRotateTotal)) },
                            onScrub = { dp -> onRotateTotal(state.gridRotateTotal + dp / 4f) }
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Chip("Shapes", !state.gridRotateAsGuides, "grid_rotate_shapes", accent, onAccent, ink, line) {
                                    onRotateAsGuides(false)
                                }
                                Chip("Guides", state.gridRotateAsGuides, "grid_rotate_guides", accent, onAccent, ink, line) {
                                    onRotateAsGuides(true)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        GridButton(
                            text = if (rotationCopies > 0) "Add $rotationCopies ${if (rotationCopies == 1) "copy" else "copies"}" else "Add copies",
                            tag = "grid_apply_rotate",
                            primary = true,
                            enabled = rotationCopies > 0 && LogoGridMath.rotationError(state.gridRotateCount, state.gridRotateTotal) == null,
                            accent, onAccent, line, ink, Modifier.weight(1f)
                        ) {
                            activeField = null
                            onApplyRotate()
                        }
                    }
                    Text(
                        if (selectedCount == 0) "Select a shape or path first" else "Turns ${selectedCount} selected ${if (selectedCount == 1) "object" else "objects"} around the grid centre",
                        fontFamily = Jakarta, fontSize = 11.sp, color = ink.copy(alpha = 0.6f),
                        modifier = Modifier.testTag("grid_rotate_hint")
                    )
                    state.gridError?.let { err ->
                        Text(err, fontFamily = Jakarta, fontSize = 12.sp, color = errorColor, modifier = Modifier.testTag("grid_error"))
                    }
                }

                GridTab.LINES -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("Horizontal", false, "grid_line_h", accent, onAccent, ink, line) { onAddAxis(AxisGuideKind.HORIZONTAL) }
                        Chip("Vertical", false, "grid_line_v", accent, onAccent, ink, line) { onAddAxis(AxisGuideKind.VERTICAL) }
                        Chip("45°", false, "grid_line_45", accent, onAccent, ink, line) { onAddAxis(AxisGuideKind.DIAGONAL) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumBox(
                            label = "ANGLE",
                            value = if (activeField == GridField.FREE_ANGLE) buffer.ifEmpty { "0" } else gridFmt(state.gridFreeAngle),
                            tag = "grid_free_angle",
                            active = activeField == GridField.FREE_ANGLE,
                            accent = accent, ink = ink, line = line,
                            onTap = { openField(GridField.FREE_ANGLE, gridFmt(state.gridFreeAngle)) },
                            onScrub = { dp -> onFreeAngle(state.gridFreeAngle + dp / 4f) }
                        )
                        GridButton("Add angle", "grid_line_free", primary = false, enabled = true, accent, onAccent, line, ink, Modifier.weight(1f)) {
                            activeField = null
                            onAddAxis(AxisGuideKind.FREE)
                        }
                        GridButton("Clear", "grid_clear_guides", primary = false, enabled = true, accent, onAccent, line, ink, Modifier.weight(1f)) {
                            activeField = null
                            onClearGuides()
                        }
                    }
                    state.gridError?.let { err ->
                        Text(err, fontFamily = Jakarta, fontSize = 12.sp, color = errorColor, modifier = Modifier.testTag("grid_error"))
                    }
                }
            }

            if (keypadOpen) {
                GridNumberPad(buffer, accent, ink, line, onAccent, ::keyPress, ::commitBuffer)
            }
        }
    }
}

@Composable
private fun Chip(
    text: String,
    selected: Boolean,
    tag: String,
    accent: Color,
    onAccent: Color,
    ink: Color,
    line: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent else Color.Transparent)
            .border(1.dp, if (selected) accent else line, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = text
                role = Role.Button
            }
            .testTag(tag)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) onAccent else ink,
            maxLines = 1
        )
    }
}

@Composable
private fun GridButton(
    text: String,
    tag: String,
    primary: Boolean,
    enabled: Boolean,
    accent: Color,
    onAccent: Color,
    line: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> line.copy(alpha = 0.35f)
        primary -> accent
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> ink.copy(alpha = 0.45f)
        primary -> onAccent
        else -> ink
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, if (primary && enabled) accent else line, RoundedCornerShape(16.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = text
                role = Role.Button
            }
            .testTag(tag)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
    }
}

@Composable
private fun GridClose(tag: String, description: String, ink: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                contentDescription = description
                role = Role.Button
            }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text("✕", fontFamily = Jakarta, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink.copy(alpha = 0.8f))
    }
}

@Composable
private fun NumBox(
    label: String,
    value: String,
    tag: String,
    active: Boolean,
    accent: Color,
    ink: Color,
    line: Color,
    onTap: () -> Unit,
    onScrub: (Float) -> Unit
) {
    val density = LocalDensity.current.density
    Column(verticalArrangement = Arrangement.Center) {
        Text(label, fontFamily = Mono, fontSize = 8.5.sp, letterSpacing = 0.6.sp, color = ink.copy(alpha = 0.6f))
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .heightIn(min = 48.dp)
                .widthIn(min = 62.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) accent.copy(alpha = 0.18f) else Color.Transparent)
                .border(1.dp, if (active) accent else line, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTap
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        onScrub(dragAmount / density)
                    }
                }
                .semantics {
                    contentDescription = "$label $value. Tap to type, drag to change"
                    role = Role.Button
                }
                .testTag(tag)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(value, fontFamily = Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
        }
    }
}

@Composable
internal fun GridNumberPad(
    buffer: String,
    accent: Color,
    ink: Color,
    line: Color,
    onAccent: Color,
    onKey: (String) -> Unit,
    onDone: () -> Unit
) {
    val keys = listOf(
        "7", "8", "9", "⌫",
        "4", "5", "6", "0",
        "1", "2", "3", "Done"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .testTag("grid_number_pad")
    ) {
        keys.chunked(4).forEach { rowKeys ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                rowKeys.forEach { key ->
                    val isDone = key == "Done"
                    val isBack = key == "⌫"
                    val bg = if (isDone) accent else ink.copy(alpha = 0.06f)
                    val fg = if (isDone) onAccent else ink
                    Box(
                        modifier = Modifier
                            .weight(if (isDone) 1.6f else 1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(1.dp, if (isDone) accent else line.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                when {
                                    isDone -> onDone()
                                    isBack -> onKey("back")
                                    else -> onKey(key)
                                }
                            }
                            .semantics {
                                contentDescription = when {
                                    isDone -> "Done typing ${buffer.ifEmpty { "0" }}"
                                    isBack -> "Backspace"
                                    else -> key
                                }
                                role = Role.Button
                            }
                            .testTag(if (isDone) "grid_pad_done" else if (isBack) "grid_pad_back" else "grid_pad_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            key,
                            fontFamily = if (isDone) Jakarta else Mono,
                            fontSize = if (isDone) 13.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}
