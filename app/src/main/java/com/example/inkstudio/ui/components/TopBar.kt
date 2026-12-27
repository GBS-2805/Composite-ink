package com.example.inkstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.sheets.BoardsSheetContent
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupSheetHandle
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.viewmodel.StudioUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioTopBar(
    state: StudioUiState,
    onDestinationChange: (StudioDestination) -> Unit,
    onSwitchArtboard: (String) -> Unit,
    onAddArtboard: (Artboard) -> Unit,
    onDeleteArtboard: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSheet: (SheetTab) -> Unit,
    onOpenFrame: () -> Unit = {},
    onDuplicateSelected: () -> Unit,
    onZoomFit: () -> Unit,
    onZoomOut: () -> Unit = {},
    onZoomIn: () -> Unit = {},
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onOpenBoard: (String) -> Unit,
    onCreateBoard: () -> Unit,
    onCreateBoardFromTemplate: (com.example.inkstudio.data.BoardTemplate) -> Unit = { onCreateBoard() },
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onOpenBoardLink: (String) -> Unit,
    onToggleTimelinePocket: () -> Unit,
    onSelectTool: (ToolId) -> Unit = {},
    onSaveAs: () -> Unit = {},
    onOpenBoardFile: () -> Unit = {},
    onExportBoardFile: () -> Unit = {},
    onExportBoardById: (String) -> Unit = { onExportBoardFile() },
    onExportPoster: () -> Unit = {},
    onExportSvg: () -> Unit = {},
    onOpenWheelSettings: () -> Unit = {},
    onToggleFocusMode: () -> Unit = {},
    onToggleGridMode: (() -> Unit)? = null,
    showArtboards: Boolean = false,
    onShowArtboardsChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (state.destination == StudioDestination.CANVAS) {
        WebBoardChromeTopBar(
            state = state,
            onDestinationChange = onDestinationChange,
            onSwitchArtboard = onSwitchArtboard,
            onAddArtboard = onAddArtboard,
            onDeleteArtboard = onDeleteArtboard,
            onDeleteSelected = onDeleteSelected,
            onToggleTheme = onToggleTheme,
            onToggleSheet = onToggleSheet,
            onOpenFrame = onOpenFrame,
            onDuplicateSelected = onDuplicateSelected,
            onZoomFit = onZoomFit,
            onZoomOut = onZoomOut,
            onZoomIn = onZoomIn,
            onUndo = onUndo,
            onRedo = onRedo,
            onSave = onSave,
            onOpenBoard = onOpenBoard,
            onCreateBoard = onCreateBoard,
            onCreateBoardFromTemplate = onCreateBoardFromTemplate,
            onRenameBoard = onRenameBoard,
            onDuplicateBoard = onDuplicateBoard,
            onDeleteBoard = onDeleteBoard,
            onOpenBoardLink = onOpenBoardLink,
            onToggleTimelinePocket = onToggleTimelinePocket,
            onSelectTool = onSelectTool,
            onSaveAs = onSaveAs,
            onOpenBoardFile = onOpenBoardFile,
            onExportBoardFile = onExportBoardFile,
            onExportBoardById = onExportBoardById,
            onExportPoster = onExportPoster,
            onExportSvg = onExportSvg,
            onOpenWheelSettings = onOpenWheelSettings,
            onToggleFocusMode = onToggleFocusMode,
            onToggleGridMode = onToggleGridMode,
            showArtboards = showArtboards,
            onShowArtboardsChange = onShowArtboardsChange,
            modifier = modifier
        )
        return
    }
    var showArtboards by remember { mutableStateOf(false) }
    var showBoards by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    // On a phone the name pill would push the More menu off the right edge.
    val compactTopBar = LocalConfiguration.current.screenWidthDp < 480

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Destination Switcher Pill: Canvas | Bench | Catalogue
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tabs = listOf(
                    Triple(StudioDestination.CANVAS, "Canvas", "nav_canvas"),
                    Triple(StudioDestination.BENCH, "Bench", "nav_bench"),
                    Triple(StudioDestination.CATALOGUE, "Catalogue", "nav_catalogue")
                )
                tabs.forEach { (dest, label, tag) ->
                    val selected = state.destination == dest
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { onDestinationChange(dest) }
                            .padding(horizontal = 9.dp)
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Right Utility Actions Pill
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.destination == StudioDestination.CANVAS) {
                    if (state.selectedIds.isNotEmpty()) {
                        IconButton(
                            onClick = onDeleteSelected,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("top_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                        }
                    }

                    if (!(compactTopBar && state.selectedIds.isNotEmpty())) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { showArtboards = true }
                                .padding(horizontal = 8.dp)
                                .testTag("artboard_menu_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (compactTopBar) {
                                Icon(Icons.Rounded.Dashboard, contentDescription = "Artboards", modifier = Modifier.size(18.dp))
                            } else {
                                Text(
                                    text = state.artboard.name.take(9),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )
                            }
                            Icon(Icons.Rounded.ExpandMore, contentDescription = "Artboards", modifier = Modifier.size(15.dp))
                        }
                    }

                    IconButton(
                        onClick = { onToggleSheet(SheetTab.INSPECTOR) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("top_inspector_button")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Inspector",
                            tint = if (state.activeSheet == SheetTab.INSPECTOR) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("top_theme_button")
                ) {
                    Icon(
                        if (state.themeDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle theme",
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (state.destination == StudioDestination.CANVAS) {
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("top_more_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More tools", modifier = Modifier.size(19.dp))
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Undo") },
                                enabled = state.canUndo,
                                onClick = { showMoreMenu = false; onUndo() }
                            )
                            DropdownMenuItem(
                                text = { Text("Redo") },
                                enabled = state.canRedo,
                                onClick = { showMoreMenu = false; onRedo() }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                                text = { Text("Boards") },
                                onClick = { showMoreMenu = false; showBoards = true },
                                modifier = Modifier.testTag("top_menu_boards")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                                text = { Text("Save project") },
                                onClick = { showMoreMenu = false; onSave() },
                                modifier = Modifier.testTag("top_menu_save")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null) },
                                text = { Text("Export") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.EXPORT) },
                                modifier = Modifier.testTag("top_menu_export")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                text = { Text("Share board") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.SHARE) },
                                modifier = Modifier.testTag("top_menu_share")
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null) },
                                text = { Text("Share code") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.MOTION) },
                                modifier = Modifier.testTag("top_menu_share_code")
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null) },
                                text = { Text("Layers (${state.nodes.size})") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.LAYERS) }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Animation, contentDescription = null) },
                                text = { Text("Motion Studio") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.MOTION) }
                            )
                            DropdownMenuItem(
                                text = { Text("Timeline") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.TIMELINE) },
                                modifier = Modifier.testTag("top_menu_timeline")
                            )
                            DropdownMenuItem(
                                text = { Text("Vector") },
                                onClick = { showMoreMenu = false; onToggleSheet(SheetTab.VECTOR) },
                                modifier = Modifier.testTag("top_menu_vector")
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.showTimelinePocket) "Hide Timeline Pocket" else "Show Timeline Pocket") },
                                onClick = { showMoreMenu = false; onToggleTimelinePocket() }
                            )
                            if (state.selectedIds.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Selection") },
                                    onClick = { showMoreMenu = false; onDuplicateSelected() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Zoom to Fit / Selection") },
                                onClick = { showMoreMenu = false; onZoomFit() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBoards) {
        ModalBottomSheet(
            onDismissRequest = { showBoards = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            BoardsSheetContent(
                state = state,
                onOpenBoard = { id -> showBoards = false; onOpenBoard(id) },
                onCreateBoard = onCreateBoard,
                onCreateBoardFromTemplate = { tpl -> showBoards = false; onCreateBoardFromTemplate(tpl) },
                onRenameBoard = onRenameBoard,
                onDuplicateBoard = onDuplicateBoard,
                onDeleteBoard = onDeleteBoard,
                onOpenBoardLink = { link -> showBoards = false; onOpenBoardLink(link) },
                onOpenBoardFile = { showBoards = false; onOpenBoardFile() },
                onExportBoardFile = { showBoards = false; onExportBoardFile() },
                onExportBoardById = { id -> showBoards = false; onExportBoardById(id) },
                onToggleTheme = onToggleTheme
            )
        }
    }

    if (showArtboards) {
        ModalBottomSheet(
            onDismissRequest = { showArtboards = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            ArtboardsSheetContent(
                state = state,
                onSwitchArtboard = onSwitchArtboard,
                onAddArtboard = onAddArtboard,
                onDeleteArtboard = onDeleteArtboard,
                onFit = onZoomFit
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MockupCanvasTopBar(
    state: StudioUiState,
    onDestinationChange: (StudioDestination) -> Unit,
    onSwitchArtboard: (String) -> Unit,
    onAddArtboard: (Artboard) -> Unit,
    onDeleteArtboard: (String) -> Unit,
    onDeleteSelected: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSheet: (SheetTab) -> Unit,
    onOpenFrame: () -> Unit = {},
    onDuplicateSelected: () -> Unit,
    onZoomFit: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onOpenBoard: (String) -> Unit,
    onCreateBoard: () -> Unit,
    onCreateBoardFromTemplate: (com.example.inkstudio.data.BoardTemplate) -> Unit = { onCreateBoard() },
    onRenameBoard: (String, String) -> Unit,
    onDuplicateBoard: (String) -> Unit,
    onDeleteBoard: (String) -> Unit,
    onOpenBoardLink: (String) -> Unit,
    onToggleTimelinePocket: () -> Unit,
    onSelectTool: (ToolId) -> Unit,
    onSaveAs: () -> Unit = {},
    onOpenBoardFile: () -> Unit = {},
    onExportBoardFile: () -> Unit = {},
    onExportBoardById: (String) -> Unit = { onExportBoardFile() },
    onExportPoster: () -> Unit = {},
    onExportSvg: () -> Unit = {},
    onOpenWheelSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showArtboards by remember { mutableStateOf(false) }
    var showBoards by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val board = state.artboard
    val zoomPct = (state.viewport.zoom * 100f).toInt()
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val surface = MaterialTheme.colorScheme.surface
    val line = MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(surface.copy(alpha = 0.6f))
                    .border(1.dp, line, CircleShape)
                    .clickable { showBoards = true }
                .testTag("top_back_button"),
            contentAlignment = Alignment.Center
        ) {
            // editor.html .di: dotted chevron mark, not a solid Android back arc.
            Canvas(modifier = Modifier.size(18.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.62f, size.height * 0.12f)
                    lineTo(size.width * 0.34f, size.height * 0.5f)
                    lineTo(size.width * 0.62f, size.height * 0.88f)
                }
                drawPath(
                    path = path,
                    color = ink,
                    style = Stroke(
                        width = 2.0.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.2f, 4.0.dp.toPx()), 0f)
                    )
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { showArtboards = true }
                .padding(horizontal = 2.dp, vertical = 4.dp)
                .testTag("artboard_menu_button")
        ) {
            Text(
                text = board.name,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${board.width.toInt()} × ${board.height.toInt()} · $zoomPct%",
                fontFamily = Mono,
                fontSize = 7.5.sp,
                letterSpacing = 0.6.sp,
                color = muted,
                maxLines = 1
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(surface.copy(alpha = 0.6f))
                    .border(1.dp, line, CircleShape)
                    .clickable(onClick = onToggleTheme)
                    .testTag("top_theme_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.themeDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Toggle theme",
                    tint = ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box {
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(surface.copy(alpha = 0.6f))
                        .border(1.dp, line, CircleShape)
                        .clickable { showMoreMenu = true }
                        .testTag("top_more_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text("•••", fontFamily = Mono, fontSize = 8.sp, color = ink, letterSpacing = 1.sp)
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    containerColor = surface
                ) {
                    @Composable
                    fun Item(label: String, enabled: Boolean = true, action: () -> Unit) {
                        DropdownMenuItem(
                            text = { Text(label, fontFamily = Jakarta, fontSize = 12.sp) },
                            enabled = enabled,
                            onClick = { showMoreMenu = false; action() }
                        )
                    }
                    Item("Artboards") { showArtboards = true }
                    Item("Boards") { showBoards = true }
                    Item("Inspector") { onToggleSheet(SheetTab.INSPECTOR) }
                    Item("Layers (${state.nodes.size})") { onToggleSheet(SheetTab.LAYERS) }
                    HorizontalDivider()
                    Item("Shapes") { onToggleSheet(SheetTab.SHAPES) }
                    Item("Wheel settings") { onOpenWheelSettings() }
                    Item("Icons") { onToggleSheet(SheetTab.ICONS) }
                    Item("Plug-ins") { onToggleSheet(SheetTab.FIGMA) }
                    Item("Text tool") { onSelectTool(ToolId.TEXT) }
                    Item("Eyedropper") { onSelectTool(ToolId.EYEDROPPER) }
                    HorizontalDivider()
                    Item("Bench", action = { onDestinationChange(StudioDestination.BENCH) })
                    Item("Catalogue", action = { onDestinationChange(StudioDestination.CATALOGUE) })
                    HorizontalDivider()
                    Item("Undo", enabled = state.canUndo) { onUndo() }
                    Item("Redo", enabled = state.canRedo) { onRedo() }
                    // The action fits the selection when there is one, else the whole board.
                    Item(if (state.selectedIds.isEmpty()) "Zoom to Fit" else "Zoom to Selection") { onZoomFit() }
                    Item("Save project") { onSave() }
                    Item("Save as…") { onSaveAs() }
                    Item("Save board file") { onExportBoardFile() }
                    Item("Open board file") { onOpenBoardFile() }
                    Item("Export poster") { onExportPoster() }
                    Item("Export SVG") { onExportSvg() }
                    Item("Export") { onToggleSheet(SheetTab.EXPORT) }
                    Item("Share board") { onToggleSheet(SheetTab.SHARE) }
                    Item("Share code") { onToggleSheet(SheetTab.MOTION) }
                    Item("Motion Studio") { onToggleSheet(SheetTab.MOTION) }
                    Item(if (state.showTimelinePocket) "Hide Timeline" else "Show Timeline") { onToggleTimelinePocket() }
                    if (state.selectedIds.isNotEmpty()) {
                        Item("Delete selection") { onDeleteSelected() }
                        Item("Duplicate selection") { onDuplicateSelected() }
                    }
                }
            }
        }
    }

    if (showBoards) {
        ModalBottomSheet(
            onDismissRequest = { showBoards = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            BoardsSheetContent(
                state = state,
                onOpenBoard = { id -> showBoards = false; onOpenBoard(id) },
                onCreateBoard = onCreateBoard,
                onCreateBoardFromTemplate = { tpl -> showBoards = false; onCreateBoardFromTemplate(tpl) },
                onRenameBoard = onRenameBoard,
                onDuplicateBoard = onDuplicateBoard,
                onDeleteBoard = onDeleteBoard,
                onOpenBoardLink = { link -> showBoards = false; onOpenBoardLink(link) },
                onOpenBoardFile = { showBoards = false; onOpenBoardFile() },
                onExportBoardFile = { showBoards = false; onExportBoardFile() },
                onExportBoardById = { id -> showBoards = false; onExportBoardById(id) },
                onToggleTheme = onToggleTheme
            )
        }
    }
    if (showArtboards) {
        ModalBottomSheet(
            onDismissRequest = { showArtboards = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = surface,
            dragHandle = { MockupSheetHandle() }
        ) {
            ArtboardsSheetContent(
                state = state,
                onSwitchArtboard = onSwitchArtboard,
                onAddArtboard = onAddArtboard,
                onDeleteArtboard = onDeleteArtboard,
                onFit = onZoomFit
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArtboardsSheetContent(
    state: StudioUiState,
    onSwitchArtboard: (String) -> Unit,
    onAddArtboard: (Artboard) -> Unit,
    onDeleteArtboard: (String) -> Unit,
    onFit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 580.dp)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    "ARTBOARDS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${state.artboards.size} boards · tap to switch",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onFit) {
                        Text("FIT ALL", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
            }
        }

        items(state.artboards, key = { it.id }) { board ->
            val active = board.id == state.activeArtboardId
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSwitchArtboard(board.id) }
                    .testTag("artboard_row_${board.id}")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            board.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${board.width.toInt()}×${board.height.toInt()} · ${board.group.uppercase()}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (board.tags.isNotEmpty()) {
                            Text(
                                board.tags.joinToString("  ") { "#$it" },
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (active) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = "Active artboard",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onDeleteArtboard(board.id) },
                        enabled = state.artboards.size > 1
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${board.name}",
                            tint = if (state.artboards.size > 1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(2.dp))
            Text(
                "ADD ARTBOARD · ${KitsRepository.ARTBOARD_PRESETS.size} PRESETS",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        KitsRepository.ARTBOARD_GROUPS.forEach { (group, presets) ->
            item {
                Text(
                    group.uppercase(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { onAddArtboard(preset) },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(preset.name, fontSize = 11.sp)
                                    Text(
                                        " ${preset.width.toInt()}×${preset.height.toInt()}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp
                                    )
                                }
                            },
                            modifier = Modifier.testTag("add_artboard_${preset.id}")
                        )
                    }
                }
            }
        }
    }
}
