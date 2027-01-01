package com.example.inkstudio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.AlignHorizontalRight
import androidx.compose.material.icons.rounded.AlignVerticalBottom
import androidx.compose.material.icons.rounded.AlignVerticalCenter
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import com.example.inkstudio.R
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.MULTI_SELECT_BAR_BOTTOM_DP
import com.example.inkstudio.ui.canvas.SELECTION_BAR_BOTTOM_DP
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import kotlin.math.roundToInt

/* ------------------------------------------------------------ editor chrome */

/** The mockup's right-edge layers chip with a real layer count badge. */
@Composable
fun EditorLayersChip(
    count: Int,
    themeDark: Boolean = true,
    badgeColor: Color = Color(0xFFF59E0B),
    badgeInk: Color = Color(0xFF190D06),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Dotted / lighter: flat opaque surface and a hairline, no glass.
    val chipBg = if (themeDark) Color(0xFF18181B) else Color(0xFFFFFFFF)
    val chipLine = if (themeDark) Color(0x24F2EEE6) else Color(0x24121211)
    val chipInk = if (themeDark) Color(0xFFF2EEE6) else Color(0xFF121211)
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Chip right edge at 365 dp, badge right edge at 369 dp: 24 dp
                // clear of the 393 dp screen edge, 10 dp above the wheel box top
                // (642 dp) and 56 dp above the measured blob top edge (~688 dp).
                .padding(bottom = 220.dp, end = 28.dp)
                // Fixed 48dp box: the chip fills it and the parent has a bounded size.
                .size(48.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(chipBg)
                    .border(1.dp, chipLine, RoundedCornerShape(14.dp))
                    .clickable(onClick = onClick)
                    .testTag("layers_chip"),
                contentAlignment = Alignment.Center
            ) {
                DottedIcon(
                    name = "layers",
                    modifier = Modifier.size(22.dp),
                    tint = chipInk,
                    contentDescription = "Layers"
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .size(14.dp)
                    .background(badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = count.toString(),
                    fontFamily = Mono,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeInk
                )
            }
        }
    }
}

/** Phone one-thumb bar: Undo, Redo, Fit, Layers and Frame, each a 48dp target. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun EditorBottomControls(
    canUndo: Boolean,
    canRedo: Boolean,
    themeDark: Boolean,
    layersEnabled: Boolean = true,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomIn: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenFrame: () -> Unit,
    onOpenGrid: () -> Unit = {},
    gridActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Dotted / lighter dock: flat opaque surface and a hairline, no glass.
    val surface = if (themeDark) Color(0xFF18181B) else Color(0xFFFFFFFF)
    val line = if (themeDark) Color(0x24F2EEE6) else Color(0x24121211)
    val ink = if (themeDark) Color(0xFFF1F1F2) else Color(0xFF141414)
    Box(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(surface)
                .border(1.dp, line, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .testTag("thumb_bar"),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThumbBarItem("Undo", "undo", "undo_button", "thumb_undo_word", 30, ink, themeDark, canUndo, onUndo, Modifier.weight(1f))
            ThumbBarItem("Redo", "redo", "redo_button", "thumb_redo_word", 30, ink, themeDark, canRedo, onRedo, Modifier.weight(1f))
            ThumbBarItem("Fit", "fit", "zoom_fit_button", "thumb_fit_word", 18, ink, themeDark, true, onZoomFit, Modifier.weight(1f))
            ThumbBarItem("Layers", "layers", "thumb_layers_button", "thumb_layers_word", 36, ink, themeDark, layersEnabled, onOpenLayers, Modifier.weight(1f))
            ThumbBarItem("Grid", "grid", "thumb_grid_button", "thumb_grid_word", 30, ink, themeDark, true, onOpenGrid, Modifier.weight(1f), active = gridActive)
            ThumbBarItem("Frame", "review", "thumb_frame_button", "thumb_frame_word", 34, ink, themeDark, true, onOpenFrame, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ThumbBarItem(
    label: String,
    icon: String,
    tag: String,
    wordTag: String,
    wordWidth: Int,
    ink: Color,
    themeDark: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(tag)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DottedIcon(name = icon, modifier = Modifier.size(22.dp), tint = if (active) accent else ink)
        Spacer(Modifier.height(2.dp))
        ToolWordCanvas(
            word = label,
            themeDark = themeDark,
            width = wordWidth.dp,
            height = 14.dp,
            fontSize = 10.sp,
            fontWeight = 650,
            radius = 18.dp,
            testTagValue = wordTag
        )
    }
}

/** Selection actions above the thumb bar: Edit, Duplicate, Delete and More. */
@Composable
fun SelectionActionBar(
    canGroup: Boolean,
    canUngroup: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onGroup: () -> Unit,
    onUngroup: () -> Unit,
    onOpenLayers: () -> Unit,
    onOpenFrame: () -> Unit,
    liveBlockFit: String? = null,
    onFitBlock: (() -> Unit)? = null,
    onFillBlock: (() -> Unit)? = null,
    currentFillHex: String? = null,
    currentOpacity: Float? = null,
    hasCopiedStyle: Boolean = false,
    onPickFill: ((String) -> Unit)? = null,
    onCycleOpacity: (() -> Unit)? = null,
    onSetOpacity: ((Float) -> Unit)? = null,
    onStartPick: (() -> Unit)? = null,
    onCopyStyle: (() -> Unit)? = null,
    onPasteStyle: (() -> Unit)? = null,
    nudgePadActive: Boolean = false,
    onToggleNudgePad: (() -> Unit)? = null,
    onOpenRepeat: (() -> Unit)? = null,
    leadLabel: String? = null,
    // E6 Smart 3: one selected block shows Edit + one type action + Delete + More.
    singleSelection: Boolean = false,
    /** B9: right-hand layout puts the Edit pill at the right end of the Smart 3 bar. */
    editOnRight: Boolean = false,
    smartSecondLabel: String? = null,
    smartSecondIcon: String? = null,
    onSmartSecond: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var moreOpen by remember { mutableStateOf(false) }
    var showFillPicker by remember { mutableStateOf(false) }
    val surface = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val error = MaterialTheme.colorScheme.error

    // E6: Smart 3 row and its full action list under More.
    @Composable
    fun BoxScope.SmartRow() {
        val itemText: @Composable (String, Color) -> Unit = { label, tint ->
            Text(label, fontFamily = Jakarta, fontSize = 12.sp, color = tint, maxLines = 1)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = SELECTION_BAR_BOTTOM_DP.dp, start = 10.dp, end = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(surface)
                .border(1.dp, line, RoundedCornerShape(26.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("selection_action_bar"),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Edit (cream pill).
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onEdit)
                    .clearAndSetSemantics { contentDescription = "Edit selection" }
                    .testTag("sel_action_edit")
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(name = "pencil", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "Edit",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
            // 2. Type-specific second action (Blend / Photo), fallback Copy.
            val secondLabel = smartSecondLabel ?: "Copy"
            val secondIcon = smartSecondIcon ?: "copy"
            val secondAction = onSmartSecond ?: onDuplicate
            val secondTag = if (onSmartSecond != null) "sel_action_smart" else "sel_action_duplicate"
            val secondDesc = if (onSmartSecond != null) "$secondLabel selection" else "Duplicate selection"
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = secondAction)
                    .clearAndSetSemantics { contentDescription = secondDesc }
                    .testTag(secondTag)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(name = secondIcon, modifier = Modifier.size(20.dp), tint = ink)
                Spacer(Modifier.size(4.dp))
                Text(
                    text = secondLabel,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ink,
                    maxLines = 1
                )
            }
            // 3. Delete (red).
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onDelete)
                    .clearAndSetSemantics { contentDescription = "Delete selection" }
                    .testTag("sel_action_delete")
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(name = "trash", modifier = Modifier.size(20.dp), tint = error)
                Spacer(Modifier.size(4.dp))
                Text(
                    text = "Delete",
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = error,
                    maxLines = 1
                )
            }
            // 4. More: the full list.
            Box {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable { moreOpen = !moreOpen }
                        .semantics { contentDescription = "More selection actions" }
                        .testTag("sel_action_more"),
                    contentAlignment = Alignment.Center
                ) {
                    DottedIcon(name = "more", modifier = Modifier.size(22.dp), tint = ink)
                }
                DropdownMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false },
                    containerColor = surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, line),
                    modifier = Modifier.testTag("selection_more_menu")
                ) {
                    if (liveBlockFit == "board" && onFitBlock != null) {
                        DropdownMenuItem(text = { itemText("Fit block to board", ink) }, onClick = { moreOpen = false; onFitBlock() }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    if (liveBlockFit == "compact" && onFitBlock != null) {
                        DropdownMenuItem(text = { itemText("Fit block content", ink) }, onClick = { moreOpen = false; onFitBlock() }, modifier = Modifier.heightIn(min = 48.dp))
                        if (onFillBlock != null) {
                            DropdownMenuItem(text = { itemText("Fill board width", ink) }, onClick = { moreOpen = false; onFillBlock() }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    if (onOpenRepeat != null) {
                        DropdownMenuItem(text = { itemText("Repeat", ink) }, onClick = { moreOpen = false; onOpenRepeat() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_repeat"))
                    }
                    if (onPickFill != null) {
                        DropdownMenuItem(text = { itemText("Color", ink) }, onClick = { moreOpen = false; showFillPicker = true }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_color"))
                    }
                    if (onCycleOpacity != null && currentOpacity != null) {
                        val pct = Math.round(currentOpacity * 100f)
                        DropdownMenuItem(text = { itemText("Fade · $pct%", ink) }, onClick = { moreOpen = false; onCycleOpacity() }, modifier = Modifier.heightIn(min = 48.dp))
                        if (onSetOpacity != null) {
                            DropdownMenuItem(text = { itemText("Opacity 100%", ink) }, onClick = { moreOpen = false; onSetOpacity(1f) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                    if (onToggleNudgePad != null) {
                        DropdownMenuItem(text = { itemText(if (nudgePadActive) "Hide nudge pad" else "Nudge pad", ink) }, onClick = { moreOpen = false; onToggleNudgePad() }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    DropdownMenuItem(text = { itemText("Copy", ink) }, onClick = { moreOpen = false; onDuplicate() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_action_duplicate"))
                    if (canGroup) {
                        DropdownMenuItem(text = { itemText("Group", ink) }, onClick = { moreOpen = false; onGroup() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_group"))
                    }
                    if (canUngroup) {
                        DropdownMenuItem(text = { itemText("Ungroup", ink) }, onClick = { moreOpen = false; onUngroup() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_ungroup"))
                    }
                    DropdownMenuItem(text = { itemText("Arrange in Layers", ink) }, onClick = { moreOpen = false; onOpenLayers() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_layers"))
                    if (onCopyStyle != null) {
                        DropdownMenuItem(text = { itemText("Copy style", ink) }, onClick = { moreOpen = false; onCopyStyle() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_copy_style"))
                    }
                    if (hasCopiedStyle && onPasteStyle != null) {
                        DropdownMenuItem(text = { itemText("Paste style", ink) }, onClick = { moreOpen = false; onPasteStyle() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_paste_style"))
                    }
                    DropdownMenuItem(text = { itemText("Frame options", ink) }, onClick = { moreOpen = false; onOpenFrame() }, modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_frame"))
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (singleSelection) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    if (editOnRight) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr
            ) {
                SmartRow()
            }
        } else Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                // Sits above the Add / Tools pills row, which starts at 74 dp.
                .padding(bottom = SELECTION_BAR_BOTTOM_DP.dp, start = 10.dp, end = 10.dp)
                // Equal shares: every action stays on screen at any phone width (no cut Delete).
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(surface)
                .border(1.dp, line, RoundedCornerShape(26.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("selection_action_bar"),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!leadLabel.isNullOrBlank()) {
                Text(
                    text = leadLabel,
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = ink.copy(alpha = 0.66f),
                    maxLines = 1,
                    modifier = Modifier
                        .padding(start = 8.dp, end = 4.dp)
                        .testTag("selection_lead_label")
                )
            }
            if (liveBlockFit == "board" && onFitBlock != null) {
                SelectionActionItem("Fit", "fit", "Fit block to board", "sel_action_fit_board", ink, onFitBlock, modifier = Modifier.weight(1f))
            }
            if (liveBlockFit == "compact" && onFitBlock != null) {
                SelectionActionItem("Fit", "fit", "Fit block content", "sel_action_fit_content", ink, onFitBlock, modifier = Modifier.weight(1f))
                if (onFillBlock != null) {
                    SelectionActionItem("Fill", "expand", "Fill board width", "sel_action_fill_width", ink, onFillBlock, modifier = Modifier.weight(1f))
                }
            }
            SelectionActionItem("Edit", "pencil", "Edit selection", "sel_action_edit", MaterialTheme.colorScheme.onPrimary, onEdit, edit = true, modifier = Modifier.weight(1f))
                if (onOpenRepeat != null) {
                    SelectionActionItem("Repeat", "grid", "Step and repeat", "sel_action_repeat", ink, onOpenRepeat, modifier = Modifier.weight(1f))
                }
            if (onPickFill != null) {
                val swatchHex = currentFillHex?.takeIf { it.startsWith("#") } ?: "#6366F1"
                val swatchColor = com.example.inkstudio.ui.theme.parseHexColor(swatchHex, MaterialTheme.colorScheme.primary)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showFillPicker = true }
                        .semantics { contentDescription = "Quick fill color" }
                        .testTag("sel_action_color"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(swatchColor)
                            .border(1.5.dp, ink.copy(alpha = 0.35f), androidx.compose.foundation.shape.CircleShape)
                    )
                    Spacer(Modifier.height(1.dp))
                    Text("Color", fontFamily = Jakarta, fontSize = 8.5.sp, color = ink, maxLines = 1)
                }
            }
            if (onCycleOpacity != null && currentOpacity != null) {
                val pct = Math.round(currentOpacity * 100f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onCycleOpacity)
                        .semantics { contentDescription = "Cycle opacity, currently $pct percent" }
                        .testTag("sel_action_opacity"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("$pct%", fontFamily = com.example.inkstudio.ui.theme.Mono, fontSize = 10.sp, color = ink, maxLines = 1)
                    Text("Fade", fontFamily = Jakarta, fontSize = 8.5.sp, color = ink.copy(alpha = 0.72f), maxLines = 1)
                }
            }
            if (onToggleNudgePad != null) {
                SelectionActionItem(
                    label = "Nudge",
                    icon = "move",
                    description = if (nudgePadActive) "Hide nudge pad" else "Show on-canvas nudge pad",
                    tag = "sel_action_nudge",
                    ink = if (nudgePadActive) MaterialTheme.colorScheme.onPrimary else ink,
                    onClick = onToggleNudgePad,
                    edit = nudgePadActive,
                    modifier = Modifier.weight(1f)
                )
            }
            SelectionActionItem("Copy", "copy", "Duplicate selection", "sel_action_duplicate", ink, onDuplicate, modifier = Modifier.weight(1f))
            SelectionActionItem("Delete", "trash", "Delete selection", "sel_action_delete", error, onDelete, modifier = Modifier.weight(1f))
            Box(modifier = Modifier.weight(1f)) {
                SelectionActionItem("More", "more", "More selection actions", "sel_action_more", ink, { moreOpen = !moreOpen }, modifier = Modifier.fillMaxWidth())
                DropdownMenu(
                    expanded = moreOpen,
                    onDismissRequest = { moreOpen = false },
                    containerColor = surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, line),
                    modifier = Modifier.testTag("selection_more_menu")
                ) {
                    val itemText: @Composable (String) -> Unit = { label ->
                        Text(label, fontFamily = Jakarta, fontSize = 12.sp, color = ink, maxLines = 1)
                    }
                    if (canGroup) {
                        DropdownMenuItem(
                            text = { itemText("Group") },
                            onClick = { moreOpen = false; onGroup() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_group")
                        )
                    }
                    if (canUngroup) {
                        DropdownMenuItem(
                            text = { itemText("Ungroup") },
                            onClick = { moreOpen = false; onUngroup() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_ungroup")
                        )
                    }
                    DropdownMenuItem(
                        text = { itemText("Arrange in Layers") },
                        onClick = { moreOpen = false; onOpenLayers() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_layers")
                    )
                    if (onCopyStyle != null) {
                        DropdownMenuItem(
                            text = { itemText("Copy style") },
                            onClick = { moreOpen = false; onCopyStyle() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_copy_style")
                        )
                    }
                    if (hasCopiedStyle && onPasteStyle != null) {
                        DropdownMenuItem(
                            text = { itemText("Paste style") },
                            onClick = { moreOpen = false; onPasteStyle() },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_paste_style")
                        )
                    }
                    DropdownMenuItem(
                        text = { itemText("Frame options") },
                        onClick = { moreOpen = false; onOpenFrame() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sel_more_frame")
                    )
                }
            }
        }
    }
    if (showFillPicker && onPickFill != null) {
        com.example.inkstudio.ui.sheets.SheetColorPickerDialog(
            target = com.example.inkstudio.ui.sheets.ColorPickTarget(
                key = "quick_bar_fill",
                label = "Quick Fill Color",
                current = currentFillHex ?: "#6366F1",
                isProp = false
            ),
            onDismiss = { showFillPicker = false },
            onPick = { picked ->
                showFillPicker = false
                onPickFill(picked)
            },
            alpha = currentOpacity,
            onAlphaChange = onSetOpacity?.let { set -> { v: Float -> set(v) } },
            onStartPick = onStartPick?.let { start ->
                {
                    showFillPicker = false
                    start()
                }
            }
        )
    }
}

/**
 * Floating phone-first quick-edit pill bar shown directly above SelectionActionBar when
 * 2 or more layers are selected. Gives one-tap Align, Distribute (3+), Match W/H, and Group.
 */
@Composable
fun MultiSelectQuickEditBar(
    selectedCount: Int,
    canGroup: Boolean,
    onAlign: (com.example.inkstudio.model.AlignMode) -> Unit,
    onDistribute: (horizontal: Boolean) -> Unit,
    onMatchWidth: () -> Unit,
    onMatchHeight: () -> Unit,
    onGroup: () -> Unit,
    onOpenSpacing: (() -> Unit)? = null,
    onOpenRepeat: (() -> Unit)? = null,
    onUnite: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (selectedCount < 2) return
    var alignMenuOpen by remember { mutableStateOf(false) }
    val surface = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val haptic = rememberGatedHaptic()

    Box(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                // Floats directly above SelectionActionBar.
                .padding(bottom = MULTI_SELECT_BAR_BOTTOM_DP.dp, start = 12.dp, end = 12.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(surface)
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 2.dp)
                .testTag("multi_select_quick_bar"),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$selectedCount SEL",
                fontFamily = Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accent,
                maxLines = 1,
                modifier = Modifier
                    .padding(start = 8.dp, end = 6.dp)
                    .testTag("multi_sel_count")
            )
            if (onOpenSpacing != null) {
                SelectionActionItem(
                    label = "Space",
                    icon = "space",
                    description = "Even spacing of selected layers",
                    tag = "multi_sel_space",
                    ink = accent,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onOpenSpacing()
                    }
                )
            }
            if (onOpenRepeat != null) {
                SelectionActionItem(
                    label = "Repeat",
                    icon = "grid",
                    description = "Step and repeat selected layers",
                    tag = "multi_sel_repeat",
                    ink = accent,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onOpenRepeat()
                    }
                )
            }
            Box {
                SelectionActionItem(
                    label = "Align",
                    icon = "align-center-x",
                    description = "Align selected layers",
                    tag = "multi_sel_align",
                    ink = ink,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        alignMenuOpen = true
                    }
                )
                DropdownMenu(
                    expanded = alignMenuOpen,
                    onDismissRequest = { alignMenuOpen = false },
                    containerColor = surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 2.dp,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, line),
                    modifier = Modifier.testTag("multi_sel_align_menu")
                ) {
                    listOf(
                        Triple(com.example.inkstudio.model.AlignMode.LEFT, "Align left", "align-left"),
                        Triple(com.example.inkstudio.model.AlignMode.CENTER_X, "Center horizontal", "align-center-x"),
                        Triple(com.example.inkstudio.model.AlignMode.RIGHT, "Align right", "align-right"),
                        Triple(com.example.inkstudio.model.AlignMode.TOP, "Align top", "align-top"),
                        Triple(com.example.inkstudio.model.AlignMode.CENTER_Y, "Center vertical", "align-center-y"),
                        Triple(com.example.inkstudio.model.AlignMode.BOTTOM, "Align bottom", "align-bottom")
                    ).forEach { (mode, label, icon) ->
                        DropdownMenuItem(
                            leadingIcon = { DottedIcon(name = icon, modifier = Modifier.size(20.dp), tint = ink) },
                            text = { Text(label, fontFamily = Jakarta, fontSize = 12.5.sp, color = ink) },
                            onClick = {
                                alignMenuOpen = false
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onAlign(mode)
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("multi_align_${mode.name.lowercase()}")
                        )
                    }
                    if (selectedCount >= 3) {
                        DropdownMenuItem(
                            text = { Text("Distribute horizontally", fontFamily = Jakarta, fontSize = 12.5.sp, color = accent) },
                            onClick = {
                                alignMenuOpen = false
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onDistribute(true)
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("multi_dist_h")
                        )
                        DropdownMenuItem(
                            text = { Text("Distribute vertically", fontFamily = Jakarta, fontSize = 12.5.sp, color = accent) },
                            onClick = {
                                alignMenuOpen = false
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onDistribute(false)
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("multi_dist_v")
                        )
                    }
                }
            }
            SelectionActionItem(
                label = "Match W",
                icon = "swap",
                description = "Match widths",
                tag = "multi_sel_match_w",
                ink = ink,
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onMatchWidth()
                }
            )
            SelectionActionItem(
                label = "Match H",
                icon = "swap-v",
                description = "Match heights",
                tag = "multi_sel_match_h",
                ink = ink,
                onClick = {
                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    onMatchHeight()
                }
            )
            // Phase H3: two-object boolean quick action (only when exactly 2 closed shapes are selected).
            if (onUnite != null) {
                SelectionActionItem(
                    label = "Unite",
                    icon = "link",
                    description = "Unite the 2 selected shapes into one path",
                    tag = "multi_sel_unite",
                    ink = accent,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onUnite()
                    }
                )
            }
            if (canGroup) {
                SelectionActionItem(
                    label = "Group",
                    icon = "layers",
                    description = "Group selected layers",
                    tag = "multi_sel_group",
                    ink = accent,
                    onClick = {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                        onGroup()
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectionActionItem(
    label: String,
    icon: String,
    description: String,
    tag: String,
    ink: Color,
    onClick: () -> Unit,
    edit: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (edit) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DottedIcon(name = icon, modifier = Modifier.size(20.dp), tint = ink)
        Spacer(Modifier.height(1.dp))
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

/* --------------------------------------------------------- corner wheels */

private data class WheelSlot(
    val label: String,
    val icon: ImageVector,
    val cx: Dp,
    val cy: Dp,
    val tag: String
)

/**
 * Mockup corner fans: three asset tools bottom-left (ASSETS) and three right tools
 * bottom-right (TOOLS) on a thermal blob. The remaining tools live in the More menu.
 */
@Composable
fun MockupCornerWheels(
    activeLeftAsset: LeftWheelAsset,
    activeTool: ToolId,
    themeDark: Boolean,
    isDrawerOpen: Boolean,
    onLeftAssetTap: (LeftWheelAsset, Boolean) -> Unit,
    onRightToolTap: (Int) -> Unit,
    onRightToolDoubleTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val leftAssets = listOf(LeftWheelAsset.IMAGES, LeftWheelAsset.BLOCKS, LeftWheelAsset.KITS)
    val leftSlots = listOf(
        WheelSlot("Images", Icons.Rounded.Image, 25.dp, 137.dp, "left_wheel_orb_images"),
        WheelSlot("Blocks", Icons.Rounded.GridView, 45.dp, 161.dp, "left_wheel_orb_blocks"),
        WheelSlot("Kits", Icons.Rounded.Widgets, 50.dp, 188.dp, "left_wheel_orb_kits")
    )
    val rightSlots = listOf(
        WheelSlot("Pen", Icons.Rounded.Edit, 140.dp, 132.dp, "right_wheel_orb_pen"),
        WheelSlot(
            if (activeTool == ToolId.DIRECT_SELECT) "Direct" else "Select",
            if (activeTool == ToolId.DIRECT_SELECT) Icons.Rounded.TouchApp else Icons.Rounded.NearMe,
            131.dp, 161.dp, "right_wheel_orb_select"
        ),
        WheelSlot("Curve", Icons.Rounded.Draw, 124.dp, 188.dp, "right_wheel_orb_curve")
    )
    val activeLeftIndex = leftAssets.indexOf(activeLeftAsset)
    val activeRightIndex = when (activeTool) {
        ToolId.PEN -> 0
        ToolId.CURVATURE_PEN -> 2
        else -> 1
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Left ASSETS fan
        Box(modifier = Modifier.align(Alignment.BottomStart).size(172.dp, 210.dp)) {
            Image(
                painter = painterResource(if (themeDark) R.drawable.wheel_left_goo_dark else R.drawable.wheel_left_goo_light),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = "ASSETS",
                fontFamily = Mono,
                fontSize = 6.2.sp,
                letterSpacing = 1.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 9.dp, top = 84.dp)
            )
            leftSlots.forEachIndexed { idx, slot ->
                WheelOrb(
                    slot = slot,
                    active = idx == activeLeftIndex || (isDrawerOpen && idx == activeLeftIndex),
                    onClick = { onLeftAssetTap(leftAssets[idx], idx == activeLeftIndex) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = slot.cx - 24.dp, y = slot.cy - 24.dp)
                )
            }
        }
        // Right TOOLS fan
        Box(modifier = Modifier.align(Alignment.BottomEnd).size(172.dp, 210.dp)) {
            Image(
                painter = painterResource(if (themeDark) R.drawable.wheel_right_goo_dark else R.drawable.wheel_right_goo_light),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = "TOOLS",
                fontFamily = Mono,
                fontSize = 6.2.sp,
                letterSpacing = 1.sp,
                color = Color(0xFFF2EEE6),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 9.dp, top = 84.dp)
            )
            rightSlots.forEachIndexed { idx, slot ->
                WheelOrb(
                    slot = slot,
                    active = idx == activeRightIndex,
                    onClick = { onRightToolTap(idx) },
                    onDoubleTap = { onRightToolDoubleTap(idx) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = slot.cx - 24.dp, y = slot.cy - 24.dp)
                )
            }
        }
    }
}

@Composable
private fun WheelOrb(
    slot: WheelSlot,
    active: Boolean,
    onClick: () -> Unit,
    onDoubleTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .pointerInput(slot.tag, active, onDoubleTap) {
                if (onDoubleTap != null) {
                    detectTapGestures(onTap = { onClick() }, onDoubleTap = { onDoubleTap() })
                } else {
                    detectTapGestures(onTap = { onClick() })
                }
            }
            .semantics { contentDescription = slot.label }
            .testTag(slot.tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = if (active) 0.30f else 0.16f))
                .then(
                    if (active) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = slot.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (active) 1f else 0.86f),
                modifier = Modifier.size(if (active) 22.dp else 20.dp)
            )
        }
    }
}
