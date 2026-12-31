package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale

/**
 * Upgraded Scene Stack section for the Layers tab:
 * - Search bar and type filter chips (All, Text, Shape, Block, Media)
 * - Batch multi-select actions (Hide/Show, Lock/Unlock, Delete with confirm)
 * - G3: 52 dp rows with a grip on the right; hold the grip and drag to reorder
 */
@Composable
fun SceneStackSection(
    state: StudioUiState,
    vm: StudioViewModel,
    surfaceColor: Color,
    surface2Color: Color,
    inkColor: Color,
    ink2Color: Color,
    mutedColor: Color,
    lineColor: Color,
    accentColor: Color,
    typeLabelFor: (SceneNode) -> String,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    val density = LocalDensity.current
    val rowStepPx = with(density) { 58.dp.toPx() }
    // Mockup 22: the mono type tag hides at 320 px so the name keeps room.
    val showTypeTag = LocalConfiguration.current.screenWidthDp > 320

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(LayerTree.LayerFilter.ALL) }
    var batchMode by remember { mutableStateOf(false) }
    var batchIds by remember { mutableStateOf(setOf<String>()) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var draggingNodeId by remember { mutableStateOf<String?>(null) }
    var dragVisualOffsetY by remember { mutableFloatStateOf(0f) }
    // Phase H3: the group row under the finger while a layer is dragged, and every row's root bounds.
    var dropGroupId by remember { mutableStateOf<String?>(null) }
    val rowBounds = remember { mutableStateMapOf<String, Rect>() }

    val boardNodes = remember(state.nodes, state.activeArtboardId) {
        state.nodes.filter { it.artboardId == state.activeArtboardId || it.artboardId.isBlank() }
    }
    val filteredNodes = remember(boardNodes, searchQuery, activeFilter) {
        LayerTree.filterNodes(boardNodes, searchQuery, activeFilter)
    }
    // Group rows sit above their layers. Search shows group children even while collapsed.
    val rows = remember(filteredNodes, state.groups, searchQuery) {
        val groupsForRows = if (searchQuery.isBlank()) state.groups else state.groups.map { it.copy(collapsed = false) }
        LayerTree.build(filteredNodes, groupsForRows)
    }
    val canDragReorder = searchQuery.isBlank() && activeFilter == LayerTree.LayerFilter.ALL && !batchMode
    // Live group rows for the drag handler (it outlives recompositions while the finger is down).
    val groupRowsRef by rememberUpdatedState(
        rows.mapNotNull { r -> r.group?.let { r.key to it } }.toMap()
    )
    val activeBatchNodes = remember(boardNodes, batchIds) {
        boardNodes.filter { it.id in batchIds }
    }
    val allSelectedHidden = activeBatchNodes.isNotEmpty() && activeBatchNodes.none { it.visible }
    val allSelectedLocked = activeBatchNodes.isNotEmpty() && activeBatchNodes.all { it.locked }
    val hiddenCount = remember(boardNodes) { boardNodes.count { !it.visible } }
    val lockedCount = remember(boardNodes) { boardNodes.count { it.locked } }
    val queryTypes: Set<com.example.inkstudio.model.NodeType> = when (activeFilter) {
        LayerTree.LayerFilter.ALL -> emptySet()
        LayerTree.LayerFilter.TEXT -> setOf(com.example.inkstudio.model.NodeType.TEXT)
        LayerTree.LayerFilter.SHAPE -> setOf(
            com.example.inkstudio.model.NodeType.RECT, com.example.inkstudio.model.NodeType.ELLIPSE,
            com.example.inkstudio.model.NodeType.POLYGON, com.example.inkstudio.model.NodeType.STAR,
            com.example.inkstudio.model.NodeType.PATH, com.example.inkstudio.model.NodeType.BLOB,
            com.example.inkstudio.model.NodeType.LINE
        )
        LayerTree.LayerFilter.BLOCK -> setOf(com.example.inkstudio.model.NodeType.COMPONENT)
        LayerTree.LayerFilter.MEDIA -> setOf(com.example.inkstudio.model.NodeType.IMAGE)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + Batch mode toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Scene Stack (${filteredNodes.size}/${boardNodes.size})",
                fontFamily = Jakarta,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = inkColor
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        batchMode = !batchMode
                        if (!batchMode) batchIds = emptySet()
                    }
                    .semantics { contentDescription = if (batchMode) "Exit batch selection" else "Batch select layers" }
                    .testTag("layers_batch_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (batchMode) accentColor.copy(alpha = 0.2f) else surface2Color)
                        .border(1.dp, if (batchMode) accentColor else lineColor, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (batchMode) "Done" else "Batch",
                        fontFamily = Mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (batchMode) accentColor else inkColor
                    )
                }
            }
        }

        // Named layer states and rule-based visibility query.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LAYER STATES (${state.layerStates.size})",
                fontFamily = Mono,
                fontSize = 9.5.sp,
                letterSpacing = 0.6.sp,
                color = mutedColor
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(surface2Color)
                    .border(1.dp, lineColor, RoundedCornerShape(999.dp))
                    .clickable { vm.saveLayerState() }
                    .padding(horizontal = 12.dp)
                    .testTag("layer_state_save"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save state",
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = inkColor
                )
            }
        }
        state.layerStates.forEach { st ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(surface2Color)
                    .border(1.dp, lineColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = st.name,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { vm.applyLayerState(st.id) }
                        .padding(vertical = 12.dp)
                        .testTag("layer_state_row_${st.id}"),
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    color = inkColor
                )
                Text(
                    text = "Delete",
                    modifier = Modifier
                        .clickable { vm.deleteLayerState(st.id) }
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    fontFamily = Jakarta,
                    fontSize = 11.sp,
                    color = mutedColor
                )
            }
        }
        val query = com.example.inkstudio.model.LayerQuery(
            nameContains = searchQuery.takeIf { it.isNotBlank() },
            types = queryTypes
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(surface2Color)
                .border(1.dp, lineColor, RoundedCornerShape(12.dp))
                .clickable { vm.applyLayerQuery(query) }
                .testTag("layer_query_apply"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Query: hide layers that do not match",
                fontFamily = Jakarta,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = inkColor
            )
        }

        // Search bar (48dp height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(surface2Color)
                .border(1.dp, lineColor, RoundedCornerShape(12.dp))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DottedIcon(name = "search", modifier = Modifier.size(18.dp), tint = mutedColor)
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = inkColor),
                    cursorBrush = SolidColor(accentColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("layers_search_input")
                )
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Search layers…",
                        fontFamily = Jakarta,
                        fontSize = 13.sp,
                        color = mutedColor
                    )
                }
            }
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { searchQuery = "" },
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layers_search_clear")
                ) {
                    DottedIcon(name = "close", contentDescription = "Clear search", tint = mutedColor, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Type filter chips (48dp touch height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LayerTree.LayerFilter.entries.forEach { f ->
                val active = activeFilter == f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeFilter = f
                        }
                        .clearAndSetSemantics { contentDescription = "Filter layers by ${f.label}" }
                        .testTag("layers_filter_${f.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) accentColor.copy(alpha = 0.2f) else surfaceColor)
                            .border(1.dp, if (active) accentColor else lineColor, RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = f.label,
                            fontFamily = Mono,
                            fontSize = 9.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) inkColor else mutedColor
                        )
                    }
                }
            }
        }

        // Quick status recovery bar when layers are hidden or locked
        if ((hiddenCount > 0 || lockedCount > 0) && !batchMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hiddenCount > 0) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(surface2Color)
                            .border(1.dp, lineColor, RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setBatchVisibility(boardNodes.filter { !it.visible }.map { it.id }.toSet(), visible = true)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("layers_show_all"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        DottedIcon(name = "eye", modifier = Modifier.size(18.dp), tint = ink2Color)
                        Text("Show $hiddenCount hidden", fontFamily = Mono, fontSize = 10.sp, color = inkColor, maxLines = 1)
                    }
                }
                if (lockedCount > 0) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(surface2Color)
                            .border(1.dp, lineColor, RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setBatchLocked(boardNodes.filter { it.locked }.map { it.id }.toSet(), locked = false)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("layers_unlock_all"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        DottedIcon(name = "unlock", modifier = Modifier.size(18.dp), tint = accentColor)
                        Text("Unlock $lockedCount", fontFamily = Mono, fontSize = 10.sp, color = inkColor, maxLines = 1)
                    }
                }
            }
        }

        // Batch actions bar
        if (batchMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .testTag("layers_batch_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clickable {
                            batchIds = if (batchIds.size == filteredNodes.size && filteredNodes.isNotEmpty()) {
                                emptySet()
                            } else {
                                filteredNodes.map { it.id }.toSet()
                            }
                        }
                        .padding(horizontal = 6.dp)
                        .testTag("layers_batch_select_all"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (batchIds.isEmpty()) "All (${filteredNodes.size})" else "${batchIds.size} sel",
                        fontFamily = Mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (batchIds.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setBatchVisibility(batchIds, visible = allSelectedHidden)
                            }
                        },
                        enabled = batchIds.isNotEmpty(),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layers_batch_visibility")
                    ) {
                        DottedIcon(
                            name = if (allSelectedHidden) "eye" else "eye-off",
                            contentDescription = if (allSelectedHidden) "Show selected layers" else "Hide selected layers",
                            tint = if (batchIds.isNotEmpty()) inkColor else mutedColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (batchIds.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.setBatchLocked(batchIds, locked = !allSelectedLocked)
                            }
                        },
                        enabled = batchIds.isNotEmpty(),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layers_batch_lock")
                    ) {
                        DottedIcon(
                            name = if (allSelectedLocked) "unlock" else "lock",
                            contentDescription = if (allSelectedLocked) "Unlock selected layers" else "Lock selected layers",
                            tint = if (batchIds.isNotEmpty()) inkColor else mutedColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (batchIds.isNotEmpty()) confirmBatchDelete = true
                        },
                        enabled = batchIds.isNotEmpty(),
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layers_batch_delete")
                    ) {
                        DottedIcon(
                            name = "trash",
                            contentDescription = "Delete selected layers",
                            tint = if (batchIds.isNotEmpty()) Color(0xFFDC2626) else mutedColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(surfaceColor)
                    .border(1.dp, lineColor, RoundedCornerShape(12.dp))
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (boardNodes.isEmpty()) "No layers on this artboard yet." else "No layers match your search or filter.",
                    fontFamily = Jakarta,
                    fontSize = 12.sp,
                    color = mutedColor
                )
            }
        } else {
            // Phase H3: the drag hint floats over the list (no layout shift while a layer is dragged)
            // and every row keeps its identity by key, so a reorder mid-drag does not cancel the drag.
            Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    key(row.key) {
                    val groupRow = row.group
                    val node = row.node
                    val dragActive = draggingNodeId != null
                    if (groupRow != null) {
                        val memberIds = LayerTree.descendantNodeIds(state.nodes, state.groups, groupRow.id)
                        val members = state.nodes.filter { it.id in memberIds }
                        val allHidden = members.isNotEmpty() && members.none { it.visible }
                        val allLocked = members.isNotEmpty() && members.all { it.locked }
                        val isDropTarget = dragActive && dropGroupId == groupRow.id
                        val allSel = memberIds.isNotEmpty() && if (batchMode) memberIds.all { it in batchIds } else memberIds.all { it in state.selectedIds }
                        val someSel = if (batchMode) memberIds.any { it in batchIds } else memberIds.any { it in state.selectedIds }
                        val rowShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = (row.depth * 12).dp)
                                .heightIn(min = 52.dp)
                                .clip(rowShape)
                                .background(
                                    when {
                                        isDropTarget -> accentColor.copy(alpha = 0.14f)
                                        allSel || someSel -> surface2Color
                                        else -> surfaceColor
                                    }
                                )
                                .border(
                                    width = if (isDropTarget) 2.dp else if (allSel || someSel) 1.4.dp else 0.8.dp,
                                    color = if (isDropTarget || allSel || someSel) accentColor else lineColor,
                                    shape = rowShape
                                )
                                .padding(start = 6.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                                .testTag("layer_group_row_${groupRow.id}")
                                .onGloballyPositioned { rowBounds[row.key] = it.boundsInRoot() },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (batchMode) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        batchIds = if (allSel) batchIds - memberIds else batchIds + memberIds
                                    },
                                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layer_group_check_${groupRow.id}")
                                ) {
                                    DottedIcon(
                                        name = if (allSel) "checkbox" else "checkbox-empty",
                                        contentDescription = if (allSel) "Deselect ${groupRow.name}" else "Select ${groupRow.name}",
                                        tint = if (allSel) accentColor else mutedColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.toggleGroupCollapsed(groupRow.id)
                                        }
                                        .semantics {
                                            contentDescription = if (row.collapsed) "Expand ${groupRow.name}" else "Collapse ${groupRow.name}"
                                        }
                                        .testTag("layer_group_toggle_${groupRow.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    DottedIcon(
                                        name = if (row.collapsed) "chevron" else "chevron-down",
                                        tint = ink2Color,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (allSel || someSel) accentColor.copy(alpha = 0.16f) else surface2Color)
                                    .border(
                                        1.dp,
                                        if (allSel || someSel) accentColor.copy(alpha = 0.5f) else lineColor,
                                        RoundedCornerShape(9.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                DottedIcon(
                                    name = if (row.collapsed) "folder" else "folder-open",
                                    tint = if (allSel || someSel) accentColor else ink2Color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 0.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        if (batchMode) {
                                            batchIds = if (allSel) batchIds - memberIds else batchIds + memberIds
                                        } else {
                                            vm.selectOnlyLayer(LayerTarget(groupId = groupRow.id))
                                            vm.openSheet(SheetTab.INSPECTOR)
                                        }
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = groupRow.name,
                                    fontFamily = Jakarta,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = inkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val badge = "GROUP · ${memberIds.size} LAYER" + (if (memberIds.size == 1) "" else "S") +
                                    (if (row.collapsed) " · COLLAPSED" else "") +
                                    (if (isDropTarget) " · DROP HERE" else "")
                                Text(
                                    text = badge,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 15.sp,
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("layer_group_tag_${groupRow.id}")
                                )
                            }
                            if (!batchMode) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            vm.ungroupGroup(groupRow.id)
                                        }
                                        .semantics { contentDescription = "Ungroup ${groupRow.name}" }
                                        .testTag("layer_group_ungroup_${groupRow.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Ungroup",
                                        fontFamily = Mono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accentColor.copy(alpha = 0.14f))
                                            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 6.dp)
                                    )
                                }
                                // Phase H3: the group lock applies to the whole group (every child).
                                LayerIconAction(
                                    icon = if (allLocked) "lock" else "unlock",
                                    contentDescription = if (allLocked) "Unlock ${groupRow.name}" else "Lock ${groupRow.name}",
                                    tint = if (allLocked) accentColor else ink2Color,
                                    bg = surface2Color,
                                    border = lineColor,
                                    tag = "layer_group_lock_${groupRow.id}",
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.toggleLayerLocked(LayerTarget(groupId = groupRow.id))
                                    }
                                )
                                LayerIconAction(
                                    icon = if (allHidden) "eye-off" else "eye",
                                    contentDescription = if (allHidden) "Show ${groupRow.name}" else "Hide ${groupRow.name}",
                                    tint = if (allHidden) mutedColor else ink2Color,
                                    bg = surface2Color,
                                    border = lineColor,
                                    tag = "layer_group_eye_${groupRow.id}",
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.toggleLayerVisibility(LayerTarget(groupId = groupRow.id))
                                    }
                                )
                            }
                        }
                    } else if (node != null) {
                    val isDragging = draggingNodeId == node.id
                    val isSel = if (batchMode) node.id in batchIds else state.selectedIds.contains(node.id)
                    val rowShape = RoundedCornerShape(12.dp)
                    val nodeIdRef by rememberUpdatedState(node.id)
                    var dragAccum by remember(node.id) { mutableFloatStateOf(0f) }
                    // Slot top of this row (measured before the drag translation), and where the finger
                    // started in root coordinates. phase H3 drop-on-group-row targeting uses these.
                    var slotTop by remember(node.id) { mutableFloatStateOf(0f) }
                    // Closing pass: the pointer input's onDragStart offset is not the finger position,
                    // so the drop target reads the handle's own root top plus the pointer's local y.
                    var dragHandleTop by remember(node.id) { mutableFloatStateOf(0f) }
                    var dragTravel by remember(node.id) { mutableFloatStateOf(0f) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .onGloballyPositioned { slotTop = it.positionInRoot().y }
                            .graphicsLayer {
                                translationY = if (isDragging) dragVisualOffsetY else 0f
                                shadowElevation = if (isDragging) 16f else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                                alpha = if (!node.visible && !isDragging) 0.58f else 1f
                            }
                            .heightIn(min = 52.dp)
                            .clip(rowShape)
                            .drawWithContent {
                                drawContent()
                                if (isDragging) {
                                    // G3: lavender dashed drop line at the target edge.
                                    val y = if (dragVisualOffsetY >= 0f) size.height - 2f else 2f
                                    val path = Path().apply {
                                        moveTo(0f, y)
                                        lineTo(size.width, y)
                                    }
                                    drawPath(
                                        path,
                                        accentColor,
                                        style = Stroke(
                                            width = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f))
                                        )
                                    )
                                }
                            }
                            .background(
                                when {
                                    isSel || isDragging -> surface2Color
                                    node.locked -> surface2Color.copy(alpha = 0.7f)
                                    else -> surfaceColor
                                }
                            )
                            .border(
                                width = if (isSel || isDragging) 1.4.dp else 0.8.dp,
                                color = when {
                                    isDragging -> accentColor
                                    isSel -> accentColor
                                    node.locked -> Color(0xFFF59E0B).copy(alpha = 0.55f)
                                    else -> lineColor
                                },
                                shape = rowShape
                            )
                            .padding(start = (6 + row.depth * 12).dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                            .testTag("layer_row_${node.id}")
                            .onGloballyPositioned { rowBounds[row.key] = it.boundsInRoot() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (batchMode) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    batchIds = if (node.id in batchIds) batchIds - node.id else batchIds + node.id
                                },
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("layer_check_${node.id}")
                            ) {
                                DottedIcon(
                                    name = if (node.id in batchIds) "checkbox" else "checkbox-empty",
                                    contentDescription = if (node.id in batchIds) "Deselect ${node.name}" else "Select ${node.name}",
                                    tint = if (node.id in batchIds) accentColor else mutedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Type icon (30 dp): accent when the row is selected.
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel || isDragging) accentColor.copy(alpha = 0.16f) else surface2Color)
                                .border(
                                    1.dp,
                                    if (isSel || isDragging) accentColor.copy(alpha = 0.5f) else lineColor,
                                    RoundedCornerShape(9.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            DottedIcon(
                                name = layerTypeIcon(node),
                                tint = if (isSel || isDragging) accentColor else ink2Color,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(min = 0.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (batchMode) {
                                        batchIds = if (node.id in batchIds) batchIds - node.id else batchIds + node.id
                                    } else {
                                        vm.selectOnlyLayer(LayerTarget(nodeId = node.id))
                                        vm.openSheet(SheetTab.INSPECTOR)
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = node.name,
                                fontFamily = Jakarta,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (node.visible) inkColor else mutedColor,
                                textDecoration = if (node.visible) TextDecoration.None else TextDecoration.LineThrough,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val tag = typeLabelFor(node).uppercase(Locale.US)
                            val badges = buildString {
                                if (showTypeTag) {
                                    append(tag)
                                    append(" · ")
                                }
                                append(Math.round(node.opacity * 100))
                                append('%')
                                if (!node.visible) append(" · HIDDEN")
                                if (node.locked) append(" · LOCKED")
                            }
                            Text(
                                text = badges,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                                color = if (node.locked) Color(0xFFF59E0B) else mutedColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("layer_tag_${node.id}")
                            )
                        }

                        LayerIconAction(
                            icon = if (node.visible) "eye" else "eye-off",
                            contentDescription = if (node.visible) "Hide ${node.name}" else "Show ${node.name}",
                            tint = if (node.visible) ink2Color else mutedColor,
                            bg = surface2Color,
                            border = lineColor,
                            tag = "layer_eye_${node.id}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleLayerVisibility(LayerTarget(nodeId = node.id))
                            }
                        )
                        LayerIconAction(
                            icon = if (node.locked) "lock" else "unlock",
                            contentDescription = if (node.locked) "Unlock ${node.name}" else "Lock ${node.name}",
                            tint = if (node.locked) accentColor else ink2Color,
                            bg = surface2Color,
                            border = lineColor,
                            tag = "layer_lock_${node.id}",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.toggleLayerLocked(LayerTarget(nodeId = node.id))
                            }
                        )
                        if (!batchMode) {
                            // G3: grip on the right. Hold it, then drag the row up or down.
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .alpha(if (canDragReorder) 1f else 0.25f)
                                    .onGloballyPositioned { dragHandleTop = it.positionInRoot().y }
                                    .pointerInput(node.id, canDragReorder) {
                                        if (!canDragReorder) return@pointerInput
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { _ ->
                                                draggingNodeId = nodeIdRef
                                                dragAccum = 0f
                                                dragVisualOffsetY = 0f
                                                dropGroupId = null
                                                dragTravel = 0f
                                                vm.beginLayerDrag(nodeIdRef)
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                // Phase H3: dropping over a group row moves the layer into that group.
                                                val targetGroup = dropGroupId
                                                draggingNodeId = null
                                                dropGroupId = null
                                                dragAccum = 0f
                                                dragVisualOffsetY = 0f
                                                vm.endLayerDrag(nodeIdRef)
                                                if (targetGroup != null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    vm.moveLayerToGroup(nodeIdRef, targetGroup)
                                                }
                                            },
                                            onDragCancel = {
                                                draggingNodeId = null
                                                dropGroupId = null
                                                dragAccum = 0f
                                                dragVisualOffsetY = 0f
                                                vm.endLayerDrag(nodeIdRef)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                // The finger's root Y: the handle's root top plus the pointer's local y.
                                                dragTravel += dragAmount.y
                                                val rootY = dragHandleTop + change.position.y
                                                val overGroup = groupRowsRef.entries.firstOrNull { (key, _) ->
                                                    rowBounds[key]?.let { b -> rootY >= b.top && rootY <= b.bottom } == true
                                                }?.value
                                                if (overGroup != null && overGroup.id != node.groupId) {
                                                    // Hovering a group row: highlight it and hold the reorder steps.
                                                    dragAccum = 0f
                                                    dragVisualOffsetY = 0f
                                                    if (dropGroupId != overGroup.id) {
                                                        dropGroupId = overGroup.id
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                } else {
                                                    dropGroupId = null
                                                    dragAccum += dragAmount.y
                                                    dragVisualOffsetY = dragAccum
                                                    val steps = (dragAccum / rowStepPx).toInt()
                                                    if (steps != 0) {
                                                        vm.moveLayerByDuringDrag(nodeIdRef, steps)
                                                        dragAccum -= steps * rowStepPx
                                                        dragVisualOffsetY = dragAccum
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    .semantics {
                                        contentDescription = "Reorder ${node.name}"
                                        // TalkBack cannot hold and drag the grip, so it gets
                                        // Move up / Move down actions instead.
                                        if (canDragReorder) {
                                            customActions = listOf(
                                                CustomAccessibilityAction("Move ${node.name} up") {
                                                    vm.reorderLayer(node.id, moveUp = true)
                                                    true
                                                },
                                                CustomAccessibilityAction("Move ${node.name} down") {
                                                    vm.reorderLayer(node.id, moveUp = false)
                                                    true
                                                }
                                            )
                                        }
                                    }
                                    .testTag("layer_drag_${node.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                DottedIcon(
                                    name = "grip",
                                    tint = if (isDragging) accentColor else ink2Color,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    }
                    }
                }
            }
            if (draggingNodeId != null) {
                Text(
                    text = "Hold the grip · drag the row · drop to place",
                    fontFamily = Mono,
                    fontSize = 10.sp,
                    color = accentColor,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(surfaceColor.copy(alpha = 0.96f))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("layers_dragging_hint")
                )
            }
            }
            // G3 hint line under the compact block list.
            Text(
                text = "Hold the grip · drag the row · rows are 52 dp",
                fontFamily = Mono,
                fontSize = 10.sp,
                color = mutedColor,
                modifier = Modifier
                    .padding(top = 8.dp, start = 4.dp)
                    .testTag("layers_reorder_hint")
            )
        }
    }

    if (confirmBatchDelete) {
        AlertDialog(
            onDismissRequest = { confirmBatchDelete = false },
            title = { Text("Delete ${batchIds.size} layers?", fontFamily = Jakarta, fontWeight = FontWeight.Bold) },
            text = { Text("You can undo this immediately from the timeline toolbar.", fontFamily = Jakarta) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteLayersByIds(batchIds)
                        batchIds = emptySet()
                        batchMode = false
                        confirmBatchDelete = false
                    }
                ) {
                    Text("Delete", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBatchDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/** Type glyph for a layer row (mockup 22): text, block, image or shape. */
private fun layerTypeIcon(node: SceneNode): String = when {
    node.benchoBlock != null || !node.htmlBlockId.isNullOrBlank() -> "card"
    else -> when (node.type) {
        com.example.inkstudio.model.NodeType.TEXT -> "text"
        com.example.inkstudio.model.NodeType.CARD -> "card"
        com.example.inkstudio.model.NodeType.COMPONENT -> "card"
        com.example.inkstudio.model.NodeType.IMAGE -> "image"
        com.example.inkstudio.model.NodeType.ELLIPSE -> "ellipse"
        com.example.inkstudio.model.NodeType.STAR -> "star"
        com.example.inkstudio.model.NodeType.LINE -> "line"
        com.example.inkstudio.model.NodeType.POLYGON -> "polygon"
        com.example.inkstudio.model.NodeType.BLOB -> "blob"
        com.example.inkstudio.model.NodeType.PATH -> "path"
        else -> "frame"
    }
}

/** 32 dp eye / lock button drawn inside a 48 dp touch target (mockup 22 + 48 dp rule). */
@Composable
private fun LayerIconAction(
    icon: String,
    contentDescription: String,
    tint: Color,
    bg: Color,
    border: Color,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(bg)
                .border(1.dp, border, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(name = icon, modifier = Modifier.size(18.dp), tint = tint)
        }
    }
}
