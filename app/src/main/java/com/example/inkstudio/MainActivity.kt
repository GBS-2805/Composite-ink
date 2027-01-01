package com.example.inkstudio

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.data.GuidePrefs
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.ARTBOARD_SWITCHER_TOP_PADDING_DP
import com.example.inkstudio.ui.canvas.CanvasAtomsPill
import com.example.inkstudio.ui.canvas.CanvasQuickMenuKind
import com.example.inkstudio.ui.canvas.CanvasQuickMenuOverlay
import com.example.inkstudio.ui.canvas.CanvasQuickMenuState
import com.example.inkstudio.ui.canvas.CanvasRotateHud
import com.example.inkstudio.ui.canvas.ROTATE_HUD_HEIGHT_DP
import com.example.inkstudio.ui.canvas.STUDIO_TOP_CHROME_DP
import com.example.inkstudio.ui.canvas.ROTATE_HUD_MIN_TOP_DP
import com.example.inkstudio.ui.canvas.rotateHudShapeBoxDp
import com.example.inkstudio.ui.canvas.rotateHudTopDp
import com.example.inkstudio.ui.canvas.CanvasTextEditHud
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.ui.canvas.VectorCanvasView
import com.example.inkstudio.ui.canvas.rotateNodesAroundCenter
import com.example.inkstudio.ui.components.AssetYardTab
import com.example.inkstudio.ui.components.BlankBoardPlaceholder
import com.example.inkstudio.ui.components.CanvasBottomState
import com.example.inkstudio.ui.components.CanvasPopSide
import com.example.inkstudio.ui.components.CanvasToolDock
import com.example.inkstudio.ui.components.SpacingNumberedDots
import com.example.inkstudio.ui.components.LogoGridPanel
import com.example.inkstudio.ui.components.SpacingToolsPanel
import com.example.inkstudio.ui.components.FrameLinkChip
import com.example.inkstudio.ui.components.CompactOneHandToolStrip
import com.example.inkstudio.ui.components.EditorBottomControls
import com.example.inkstudio.ui.components.FirstRunTipsOverlay
import com.example.inkstudio.ui.components.MultiSelectQuickEditBar
import com.example.inkstudio.ui.components.PagePillBar
import com.example.inkstudio.ui.components.PageSheet
import com.example.inkstudio.ui.components.SelectionActionBar
import com.example.inkstudio.ui.canvas.liveBlockScreenRects
import com.example.inkstudio.ui.canvas.showsBottomChrome
import com.example.inkstudio.ui.components.canvasBottomState
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.ui.components.selectionLeadLabel
import com.example.inkstudio.ui.components.StudioTopBar
import com.example.inkstudio.ui.components.TesterOverlay
import com.example.inkstudio.ui.components.TimelinePocketAndHistory
import com.example.inkstudio.ui.sheets.BlockSourcePanelOverlay
import com.example.inkstudio.ui.sheets.StudioSheetOverlay
import com.example.inkstudio.ui.studio.BenchEditorScreen
import com.example.inkstudio.ui.studio.BlockPreviewHost
import com.example.inkstudio.ui.studio.CatalogueScreen
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.InkStudioTheme
import com.example.inkstudio.ui.theme.WheelChrome
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.viewmodel.StudioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val widthClass = calculateWindowSizeClass(this).widthSizeClass
            val vm: StudioViewModel = viewModel()
            InkStudioApp(vm = vm, widthClass = widthClass)
        }
    }

    // Job 110: the system reports a memory shortage here (and when the app goes
    // to the background). Drop the oldest unreferenced block preview images.
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        com.example.inkstudio.ui.studio.BlockPreviewStore.onTrimMemory(level)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun InkStudioApp(
    vm: StudioViewModel,
    widthClass: WindowWidthSizeClass
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val isExpanded = widthClass == WindowWidthSizeClass.Expanded
    // One sheet stack: every tab opens the full-screen web phone sheet.
    val isPhase2Sheet = state.activeSheet != null
    val configuration = LocalConfiguration.current
    LaunchedEffect(configuration.orientation, configuration.screenWidthDp) {
        vm.refitForConfiguration(configuration.orientation, configuration.screenWidthDp)
    }
    val hostContext = androidx.compose.ui.platform.LocalContext.current
    var showGuide by rememberSaveable { mutableStateOf(false) }
    // Stage 11: show the coach once. Settings > Help resets GuidePrefs and closes
    // the sheet, which lands here and shows the guide again.
    LaunchedEffect(isExpanded, state.destination, state.activeSheet, state.prototypePreviewOpen) {
        if (!isExpanded && state.destination == StudioDestination.CANVAS && state.activeSheet == null && !state.prototypePreviewOpen) {
            if (!GuidePrefs.isDone(hostContext)) showGuide = true
        }
    }
    val exportScope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    var showSaveAsDialog by rememberSaveable { mutableStateOf(false) }
    var saveAsName by remember { mutableStateOf("") }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    var expandedSide by rememberSaveable { mutableStateOf<String?>(null) }
    var quickMenu by remember { mutableStateOf<CanvasQuickMenuState?>(null) }
    // A6: block id whose contextual chip row is open (long-press on a block).
    var ctxMenu by remember { mutableStateOf<String?>(null) }
    // H3: first-run coach marks (shown once, then never again).
    var showH3 by remember { mutableStateOf(com.example.inkstudio.ui.components.CoachMarksPrefs.shouldShow(hostContext)) }
    // B9: controls side (left / right hand).
    val controlsSide by com.example.inkstudio.ui.components.rememberControlsSide()
    var openPop by remember { mutableStateOf<CanvasPopSide?>(null) }
    var rotateDragLast by remember { mutableStateOf<Float?>(null) }
    var rotateDragPushed by remember { mutableStateOf(false) }
    var rotateStepLast by remember { mutableStateOf<Int?>(null) }
    // Haptics follow Settings > Editing > Haptics (shared with rememberGatedHaptic()).
    val rawHaptic = LocalHapticFeedback.current
    val hapticsOn = state.hapticsEnabled
    val systemReduceMotion = remember(hostContext) {
        runCatching {
            android.provider.Settings.Global.getFloat(hostContext.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) == 0f
    }
    val reduceMotion = state.reduceMotion || systemReduceMotion
    val hapticFeedback = remember(rawHaptic, hapticsOn) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (hapticsOn) rawHaptic.performHapticFeedback(hapticFeedbackType)
            }
        }
    }
    // Measured dock pill bounds so the coach ring and nudge pad anchor to the real pills.
    var toolsPillRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val selectedNodes = state.nodes.filter { it.id in state.selectedIds }
    val selOneGroup = selectedNodes.isNotEmpty() &&
        selectedNodes.all { !it.groupId.isNullOrBlank() } &&
        selectedNodes.map { it.groupId }.distinct().size == 1
    val canGroup = selectedNodes.size >= 2 && !selOneGroup
    val selBlockOne = selectedNodes.size == 1 &&
        !selectedNodes[0].htmlBlockId.isNullOrBlank() &&
        selectedNodes[0].benchoBlock == null &&
        selectedNodes[0].pieceClip == null
    val canUngroup = selOneGroup || selBlockOne
    val thumbChromeVisible = !focusMode && state.activeSheet == null && expandedSide == null
    // Stage 12: the keyboard replaces the pills, dock, selection bar and quick bar
    // while a text layer or a block atom is edited.
    val bottomChrome = showsBottomChrome(state)
    val showSelectionBar = thumbChromeVisible && bottomChrome && state.selectedIds.isNotEmpty() && !state.nudgePadVisible
    val sheetOpenNow = !isExpanded && state.activeSheet != null && state.destination == StudioDestination.CANVAS
    // Phase D follow-up: the toast pill stays visible while the Inspector sheet is open,
    // and it sits above the sheet so the sheet and its scrim never hide it.
    val showSnackbar = !focusMode && expandedSide == null && state.announcement.isNotBlank() &&
        (state.activeSheet == null || state.destination == StudioDestination.CANVAS)
    val zoomOut = {
        vm.setViewport(state.viewport.copy(zoom = CanvasViewportMath.clampZoom(state.viewport.zoom / 1.18f)))
    }
    val zoomIn = {
        vm.setViewport(state.viewport.copy(zoom = CanvasViewportMath.clampZoom(state.viewport.zoom * 1.18f)))
    }
    val singleSelectedNode = selectedNodes.singleOrNull()
    val showRotateHud = singleSelectedNode != null &&
        state.activeTool == ToolId.SELECT &&
        thumbChromeVisible &&
        state.editingTextNodeId == null &&
        quickMenu == null &&
        !focusMode &&
        state.atomModeNodeId == null &&
        // Stage 4: the nudge pad owns the bottom of the canvas while it is open.
        !state.nudgePadVisible &&
        // Phase A: the spacing and repeat panels own the bottom of the canvas.
        !state.spacingOpen &&
        !state.repeatOpen &&
        // Phase B: the logo grid card owns the bottom of the canvas.
        !state.gridOpen &&
        // Stage 1b: an open Add / Tools pop-up owns the space above its pill.
        openPop == null
    val hudBottom = when {
        showSnackbar -> 252.dp
        showSelectionBar -> 188.dp
        else -> 126.dp
    }
    // Stage 1f: the active board's layer count picks the bottom state.
    // Phase G5: master objects placed on the active page count as layers there.
    val activeBoardLayerCount = com.example.inkstudio.data.MasterPages
        .placedOn(state.nodes, state.artboards, state.activeArtboardId).size
    val bottomState = canvasBottomState(activeBoardLayerCount, state.selectedIds.size)
    val emptyBoard = bottomState == CanvasBottomState.EMPTY_BOARD
    val hintStartTool = remember { state.activeTool }
    var hintCleared by remember { mutableStateOf(false) }
    val hintVisible = thumbChromeVisible && bottomChrome && bottomState == CanvasBottomState.NO_SELECTION &&
        state.editingTextNodeId == null && openPop == null && !hintCleared &&
        !state.gridOpen && !state.spacingOpen && !state.repeatOpen &&
        state.activeTool == hintStartTool
    LaunchedEffect(state.activeTool) {
        quickMenu = null
        openPop = null
        if (state.activeTool != hintStartTool) hintCleared = true
    }
    LaunchedEffect(state.selectedIds) {
        quickMenu = null
        if (state.selectedIds.isNotEmpty()) hintCleared = true
    }
    LaunchedEffect(state.nudgePadVisible) { if (state.nudgePadVisible) openPop = null }
    // Stage 4: the pad closes with the last selection.
    LaunchedEffect(state.selectedIds.isEmpty()) {
        if (state.selectedIds.isEmpty() && state.nudgePadVisible) vm.setNudgePadVisible(false)
    }
    LaunchedEffect(singleSelectedNode?.id) {
        rotateDragLast = null
        rotateDragPushed = false
        rotateStepLast = null
    }
    LaunchedEffect(state.activeSheet) {
        if (state.activeSheet != null) {
            focusMode = false
            quickMenu = null
            openPop = null
        }
    }
    val openBoardFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            exportScope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        val maxBytes = 10 * 1024 * 1024
                        hostContext.contentResolver.openInputStream(uri)?.use { stream ->
                            val buf = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(8192)
                            var total = 0
                            while (true) {
                                val read = stream.read(chunk)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) return@use null
                                buf.write(chunk, 0, read)
                            }
                            buf.toString(Charsets.UTF_8.name())
                        }
                    }.getOrNull()
                }
                if (text != null) vm.openBoardFile(text) else vm.announce("Could not read that file (max 10 MB)")
            }
        }
    }
    fun exportPosterShortcut() {
        val s = vm.uiState.value
        exportScope.launch {
            val file = runCatching {
                ExportFiles.posterFile(
                    context = hostContext,
                    artboard = s.artboard,
                    nodes = s.nodes,
                    themeDark = s.themeDark,
                    timeMs = s.motion.currentTimeMs,
                    fontResolver = fontResolver,
                    outputs = s.outputs,
                    sceneDurationMs = s.motion.durationMs
                )
            }.getOrNull()
            if (file != null) {
                ExportFiles.share(hostContext, listOf(file), "image/png", "Export poster")
                vm.announce("Exported ${file.name}")
            } else {
                vm.announce("Could not render poster")
            }
        }
    }
    fun exportSvgShortcut() {
        val s = vm.uiState.value
        exportScope.launch {
            val files = runCatching {
                ExportFiles.svgFiles(
                    context = hostContext,
                    artboards = listOf(s.artboard),
                    nodes = s.nodes,
                    includeBackground = true,
                    timeMs = s.motion.currentTimeMs,
                    outputs = s.outputs,
                    sceneDurationMs = s.motion.durationMs
                )
            }.getOrNull()
            val first = files?.firstOrNull()
            if (first != null) {
                ExportFiles.share(hostContext, listOf(first.first), "image/svg+xml", "Export SVG")
                vm.announce("Exported ${first.first.name}")
            } else {
                vm.announce("Could not export SVG")
            }
        }
    }
    fun exportBoardFileShortcut() {
        exportScope.launch {
            val (fileName, text) = vm.currentBoardFile()
            val file = withContext(Dispatchers.IO) {
                ExportFiles.write(hostContext, fileName, text.toByteArray(Charsets.UTF_8))
            }
            ExportFiles.share(hostContext, listOf(file), "application/json", "Save board file")
            vm.announce("Saved ${file.name}")
        }
    }
    fun exportBoardByIdShortcut(id: String) {
        exportScope.launch {
            val pair = vm.boardFileForExport(id)
            if (pair == null) {
                vm.announce("Board file not found")
                return@launch
            }
            val (fileName, text) = pair
            val file = withContext(Dispatchers.IO) {
                ExportFiles.write(hostContext, fileName, text.toByteArray(Charsets.UTF_8))
            }
            ExportFiles.share(hostContext, listOf(file), "application/json", "Export board JSON")
            vm.announce("Exported ${file.name}")
        }
    }
    val hostIntent = (hostContext as? MainActivity)?.intent
    val initialBoardLink = hostIntent?.dataString
    var boardLinkHandled by rememberSaveable { mutableStateOf(false) }
    var showArtboardsSheet by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf(false) }
    LaunchedEffect(initialBoardLink, state.activeBoardId) {
        // Wait for the on-device board list before opening a cold-start link.
        if (!boardLinkHandled && !initialBoardLink.isNullOrBlank() && state.activeBoardId.isNotBlank()) {
            boardLinkHandled = true
            vm.openBoardLink(initialBoardLink)
        }
    }

    if (state.destination != StudioDestination.CANVAS && state.activeSheet == null) {
        BackHandler {
            vm.setDestination(StudioDestination.CANVAS)
        }
    }
    if (focusMode) {
        BackHandler { focusMode = false }
    }
    // Back closes a quick pop-up first (Stage 1b).
    if (openPop != null) {
        BackHandler { openPop = null }
    }

    InkStudioTheme(darkTheme = state.themeDark, wheelPalette = state.wheelPalette, highContrast = state.highContrast, colorBlindMode = state.colorBlindMode) {
      CompositionLocalProvider(
          com.example.inkstudio.ui.components.LocalHapticsEnabled provides state.hapticsEnabled
      ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            val hideStatusBars = isPhase2Sheet
            LaunchedEffect(state.themeDark, hideStatusBars) {
                var ctx: android.content.Context? = view.context
                while (ctx is android.content.ContextWrapper && ctx !is Activity) {
                    ctx = ctx.baseContext
                }
                val window = (ctx as? Activity)?.window ?: return@LaunchedEffect
                val bars = androidx.core.view.WindowCompat.getInsetsController(window, view)
                bars.isAppearanceLightStatusBars = !state.themeDark
                bars.isAppearanceLightNavigationBars = !state.themeDark
                // Keep the status bar visible on the canvas so the top bar sits
                // clear of the camera cutout; Phase 2 web sheets keep full height.
                if (hideStatusBars) {
                    bars.hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                } else {
                    bars.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .semantics { testTagsAsResourceId = true }
        ) {
            if (pendingDelete) {
                AlertDialog(
                    onDismissRequest = { pendingDelete = false },
                    title = { Text("Delete selected layers?") },
                    text = { Text("This can be undone with Undo.") },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingDelete = false
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            vm.deleteSelected()
                        }) { Text("Delete") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDelete = false }) { Text("Cancel") }
                    }
                )
            }
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.destination) {
                        StudioDestination.CANVAS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (state.themeDark) Color(0xFF0E0E10) else Color(0xFFF9F9F9))
                            ) {
                                // Reserve the full top chrome: site bar + board bar.
                                if (!focusMode) {
                                    val topInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
                                    Spacer(modifier = Modifier.fillMaxWidth().height(STUDIO_TOP_CHROME_DP.dp + topInset))
                                }
                                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            VectorCanvasView(
                                state = state,
                                onViewportChange = vm::setViewport,
                                onSelectNodes = vm::selectNodes,
                                onLiveGuides = vm::setLiveGuides,
                                onMutateNodes = vm::commitLiveNodeMutation,
                                onAddNode = { vm.addNode(it) },
                                onStartTextEdit = vm::setEditingTextNode,
                                onAppendPenAnchor = vm::appendPenDraftAnchor,
                                onUpdateLastPenAnchor = vm::updateLastPenDraftAnchor,
                                onCommitPenDraft = vm::commitPenDraft,
                                onCancelPenDraft = vm::cancelPenDraft,
                                onSampleColor = vm::sampleColorFromNode,
                                onLassoCommit = { pts -> vm.commitLasso(pts.map { androidx.compose.ui.geometry.Offset(it.x, it.y) }) },
                                onLassoPoint = { p -> vm.addLassoDraftPoint(androidx.compose.ui.geometry.Offset(p.x, p.y)) },
                                onFreehandCommit = { pts -> vm.commitFreehandStroke(pts.map { androidx.compose.ui.geometry.Offset(it.x, it.y) }) },
                                onWandAt = { x, y -> vm.wandTapAt(x, y) },
                                onBucketAt = { x, y -> vm.bucketTapAt(x, y) },
                                onCropRefresh = { vm.refreshCropFrame() },
                                onCropDragStart = { h -> vm.beginCropDrag(h) },
                                onCropDragTo = { h, wx, wy -> vm.cropDragTo(h, wx, wy) },
                                onCropDragEnd = { vm.endCropDrag() },
                                onZoomFitOrSelection = vm::zoomToFitOrSelection,
                                onSelectAnchor = vm::selectAnchor,
                                onToolReturnSelect = { vm.selectTool(ToolId.SELECT) },
                                onOpenEditSheet = { vm.openSheet(SheetTab.INSPECTOR) },
                                onLongPressEmpty = { x, y ->
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    quickMenu = CanvasQuickMenuState(CanvasQuickMenuKind.EMPTY, x, y)
                                },
                                onLongPressSelection = { x, y ->
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    quickMenu = CanvasQuickMenuState(CanvasQuickMenuKind.SELECTION, x, y)
                                },
                                onBlockContextMenu = { id, _, _ ->
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    quickMenu = null
                                    ctxMenu = id
                                },
                                onToggleSelection = { ids, add ->
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.toggleSelection(ids, add)
                                },
                                onDuplicateSelected = vm::duplicateSelected,
                                onDeleteSelected = vm::deleteSelected,
                                onGroupSelected = vm::groupSelected,
                                onUngroupSelected = vm::ungroupSelected,
                                onSeparateBlock = vm::separateBlock,
                                onSwapIcon = { nodeId, iconId -> vm.swapSelectedIcon(iconId, nodeId) },
                                onCycleVariant = vm::cycleVariant,
                                onBlockContrast = vm::updateTesterContrast,
                                onBlockEngineState = { nodeId, st ->
                                    vm.updateBlockEngineState(nodeId, st.natH, st.atoms, st.pieceIds, st.contentBox)
                                },
                                onEnterAtomMode = vm::enterAtomMode,
                                onPickAtom = vm::pickBlockAtom,
                                onBeginAtomTextEdit = vm::beginAtomTextEdit,
                                onClearAtomPick = vm::clearAtomPick,
                                onExitAtomMode = vm::exitAtomMode,
                                onCanvasSizeChange = vm::setCanvasSize,
                                onCanvasOriginChange = vm::setCanvasOrigin,
                                onMovePinnedGuide = vm::movePinnedGuide,
                                onRemovePinnedGuide = vm::removePinnedGuide,
                                onUpdateGradient = vm::updateGradientFill,
                                onMoveLogoCircle = { cx, cy, rec -> vm.moveConstructionCircle(cx, cy, rec) },
                                onCornerRadius = { idx, value, rec -> vm.setCornerRadius(idx, value, rec) },
                                onInteractionChange = { active ->
                                    if (active) {
                                        expandedSide = null
                                        openPop = null
                                    }
                                },
                                focusMode = focusMode,
                                legacySelectionPill = false,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (state.showTimelinePocket && !focusMode) {
                                TimelinePocketAndHistory(
                                    state = state,
                                    onUndo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.undo() },
                                    onRedo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.redo() },
                                    onTogglePlay = vm::togglePlayback,
                                    onScrubTime = { vm.tweenTimelineTo(it) },
                                    onAddKeyframe = { vm.toggleKeyframeAtCurrentTime() },
                                    onTogglePropertyKeyframe = { prop -> vm.toggleKeyframeAtCurrentTime(prop) },
                                    onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
                                    onOpenMotionSheet = { vm.openSheet(SheetTab.MOTION) },
                                    onSelectNode = { id -> vm.selectNodes(listOf(id)) },
                                    onDuplicateSelected = vm::duplicateSelected,
                                    onDeleteSelected = vm::deleteSelected,
                                    onToggleLockSelected = {
                                        val firstId = state.selectedIds.firstOrNull()
                                        if (firstId != null) {
                                            vm.toggleLayerLocked(com.example.inkstudio.model.LayerTarget(nodeId = firstId))
                                        }
                                    },
                                    onBringForwardSelected = {
                                        val firstId = state.selectedIds.firstOrNull()
                                        if (firstId != null) vm.reorderLayer(firstId, moveUp = true)
                                    },
                                    onSendBackwardSelected = {
                                        val firstId = state.selectedIds.firstOrNull()
                                        if (firstId != null) vm.reorderLayer(firstId, moveUp = false)
                                    },
                                    onGroupSelected = vm::groupSelected,
                                    onUngroupSelected = vm::ungroupSelected,
                                    onAlignSelected = vm::alignSelection,
                                    onDistributeSelected = vm::distributeSelection,
                                    onCycleLoopMode = vm::cyclePlaybackLoopMode,
                                    onToggleMotionPaths = vm::toggleMotionPaths,
                                    onToggleOnionSkin = vm::toggleOnionSkin,
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }

                            if (!focusMode) {
                                // ATOMS pill sits above the canvas chrome and outside
                                // the artboard clip; it places itself below the tag row.
                                CanvasAtomsPill(
                                    state = state,
                                    modifier = Modifier.fillMaxSize()
                                )

                                com.example.inkstudio.ui.components.ArtboardSwitcherStrip(
                                    artboards = state.artboards,
                                    activeArtboardId = state.activeArtboardId,
                                    nodes = state.nodes,
                                    themeDark = state.themeDark,
                                    accentColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                    onSelectArtboard = { id ->
                                        vm.selectArtboard(id)
                                        vm.zoomToFitOrSelection()
                                    },
                                    onOpenBoardsManager = { vm.openFramePicker(focusName = true) },
                                    onPreviewPrototype = { vm.setPrototypePreviewOpen(true) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = ARTBOARD_SWITCHER_TOP_PADDING_DP.dp)
                                )

                                com.example.inkstudio.ui.components.SnapGridToolbar(
                                    smartGuidesEnabled = state.smartGuidesEnabled,
                                    snapToGrid = state.snapToGrid,
                                    snapThreshold = state.snapThreshold,
                                    gridMode = state.gridMode,
                                    gridOpacity = state.gridOpacity,
                                    gridSize = state.gridSize,
                                    themeDark = state.themeDark,
                                    accentColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                    onToggleGuides = { vm.setSmartGuidesEnabled(!state.smartGuidesEnabled) },
                                    onToggleSnapToGrid = { vm.setSnapToGrid(!state.snapToGrid) },
                                    onCycleGridMode = {
                                        val modes = com.example.inkstudio.model.GridMode.entries
                                        val next = modes[(modes.indexOf(state.gridMode) + 1) % modes.size]
                                        vm.setGridMode(next)
                                    },
                                    onSnapThresholdChange = vm::setSnapThreshold,
                                    onGridOpacityChange = vm::setGridOpacity,
                                    onGridSizeChange = vm::setGridSize,
                                    pinnedGuideCount = state.artboard.pinnedGuides.size,
                                    onAddVerticalGuide = { vm.addPinnedGuide(isVertical = true) },
                                    onAddHorizontalGuide = { vm.addPinnedGuide(isVertical = false) },
                                    onClearPinnedGuides = vm::clearPinnedGuides,
                                    layoutGrids = state.artboard.layoutGrids,
                                    activeLayoutGridId = state.activeLayoutGridId,
                                    boardWidth = state.artboard.width,
                                    boardHeight = state.artboard.height,
                                    onSelectLayoutGrid = vm::selectLayoutGrid,
                                    onAddLayoutGrid = vm::addLayoutGrid,
                                    onApplyLayoutGridPreset = vm::applyLayoutGridPreset,
                                    onUpdateLayoutGrid = { updater -> vm.updateLayoutGrid(updater = updater) },
                                    onRemoveLayoutGrid = vm::removeLayoutGrid,
                                    onSetLayoutGridVisible = vm::setLayoutGridVisible,
                                    onCreateGuidesFromLayoutGrids = vm::createGuidesFromLayoutGrids,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (thumbChromeVisible && emptyBoard) {
                                BlankBoardPlaceholder(modifier = Modifier.fillMaxSize())
                            }

                            if (thumbChromeVisible && bottomChrome) {
                                EditorBottomControls(
                                    canUndo = state.canUndo,
                                    canRedo = state.canRedo,
                                    themeDark = state.themeDark,
                                    layersEnabled = !emptyBoard,
                                    onUndo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.undo() },
                                    onRedo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.redo() },
                                    onZoomOut = zoomOut,
                                    onZoomFit = vm::zoomToFitOrSelection,
                                    onZoomIn = zoomIn,
                                    onOpenLayers = { vm.openSheet(SheetTab.LAYERS) },
                                    onOpenFrame = { vm.openSheet(SheetTab.FRAME) },
                                    onOpenGrid = { if (state.gridOpen) vm.closeGridPanel() else vm.openGridPanel() },
                                    gridActive = state.gridOpen,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (showSelectionBar) {
                                key(state.selectedIds) {
                                    val liveSelNode = selectedNodes.singleOrNull()?.takeIf { !it.htmlBlockId.isNullOrBlank() }
                                    val liveSelClass = liveSelNode?.let { ln ->
                                        val rec = state.htmlBlocks.firstOrNull { it.id == ln.htmlBlockId }
                                        if (rec != null) com.example.inkstudio.data.BlockFitClasses.classFor(rec, state.blockContentBox[ln.id])
                                        else com.example.inkstudio.data.BlockFitClass.LAYOUT
                                    }
                                    SelectionActionBar(
                                        canGroup = canGroup,
                                        canUngroup = canUngroup,
                                        liveBlockFit = when (liveSelClass) {
                                            com.example.inkstudio.data.BlockFitClass.COMPACT -> "compact"
                                            com.example.inkstudio.data.BlockFitClass.LAYOUT -> "board"
                                            null -> null
                                        },
                                        onFitBlock = liveSelNode?.let { ln -> { vm.fitBlockToBoard(ln.id, fill = liveSelClass == com.example.inkstudio.data.BlockFitClass.LAYOUT) } },
                                        onFillBlock = liveSelNode?.let { ln -> { vm.fitBlockToBoard(ln.id, fill = true) } },
                                        onEdit = { vm.openSheet(SheetTab.INSPECTOR) },
                                        onDuplicate = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.duplicateSelected() },
                                        onDelete = { pendingDelete = true },
                                        onGroup = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.groupSelected() },
                                        onUngroup = {
                                            if (selOneGroup) vm.ungroupSelected()
                                            else selectedNodes.firstOrNull()?.let { vm.separateBlock(it.id) }
                                        },
                                        onOpenLayers = { vm.openSheet(SheetTab.LAYERS) },
                                        onOpenFrame = { vm.openSheet(SheetTab.FRAME) },
                                        currentFillHex = selectedNodes.firstOrNull()?.let { n ->
                                            if (n.type == com.example.inkstudio.model.NodeType.TEXT) n.textColorHex ?: n.fill.solidHex
                                            else n.fill.solidHex
                                        },
                                        currentOpacity = selectedNodes.firstOrNull()?.opacity,
                                        hasCopiedStyle = state.copiedStyle != null,
                                        onPickFill = vm::batchFillSelected,
                                        onCycleOpacity = vm::cycleSelectedOpacity,
                                        onCopyStyle = vm::copySelectedStyle,
                                        onPasteStyle = vm::pasteStyleToSelected,
                                        onSetOpacity = vm::setSelectedOpacity,
                                        onStartPick = {
                                            vm.selectTool(ToolId.EYEDROPPER)
                                            vm.announce("Tap a layer to sample its colour")
                                        },
                                        nudgePadActive = state.nudgePadVisible,
                                        onToggleNudgePad = vm::toggleNudgePad,
                                        onOpenRepeat = vm::openRepeatPanel,
                                        leadLabel = selectionLeadLabel(selectedNodes),
                                        // E6 Smart 3: single block → Edit, Blend (or Photo), Delete, More.
                                        singleSelection = selectedNodes.size == 1,
                                        editOnRight = controlsSide == com.example.inkstudio.ui.components.ControlsSide.RIGHT,
                                        smartSecondLabel = if (selectedNodes.singleOrNull()?.type == com.example.inkstudio.model.NodeType.IMAGE) "Photo" else "Blend",
                                        smartSecondIcon = if (selectedNodes.singleOrNull()?.type == com.example.inkstudio.model.NodeType.IMAGE) "trace" else "layers",
                                        onSmartSecond = { vm.openSheet(SheetTab.INSPECTOR) },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                if (state.selectedIds.size >= 2 && !state.spacingOpen && !state.repeatOpen && !state.gridOpen) {
                                    MultiSelectQuickEditBar(
                                        selectedCount = state.selectedIds.size,
                                        canGroup = canGroup,
                                        onAlign = vm::alignSelection,
                                        onDistribute = vm::distributeSelection,
                                        onMatchWidth = { vm.matchSelectionSize(matchWidth = true) },
                                        onMatchHeight = { vm.matchSelectionSize(matchWidth = false) },
                                        onGroup = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.groupSelected() },
                                        onOpenSpacing = vm::openSpacingPanel,
                                        onOpenRepeat = vm::openRepeatPanel,
                                        // Phase H3: two-object quick action — only for exactly 2 closed shapes.
                                        onUnite = if (selectedNodes.size == 2 && selectedNodes.all { VectorMath.supportsBoolean(it) }) {
                                            ({ vm.applyBooleanOp(BooleanOp.UNION) })
                                        } else null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // Phase B: logo grid builder card (guides layer), same compact style.
                            if (state.gridOpen) {
                                LogoGridPanel(
                                    state = state,
                                    onTab = vm::setGridTab,
                                    onLogoGrid = { vm.setLogoGrid(it) },
                                    onToggleGrid = vm::toggleLogoGrid,
                                    onToggleHide = vm::toggleHideAllGuides,
                                    onRotateCount = vm::setGridRotateCount,
                                    onRotateTotal = vm::setGridRotateTotal,
                                    onRotateAsGuides = vm::setGridRotateAsGuides,
                                    onFreeAngle = vm::setGridFreeAngle,
                                    onAddCircle = vm::addConstructionCircle,
                                    onCopyCircles = vm::copyCirclesAtStep,
                                    onAddAxis = vm::addAxisGuide,
                                    onClearGuides = vm::clearLogoGuides,
                                    onApplyRotate = vm::applyRotationCopies,
                                    onUseShapeCentreRadial = vm::useShapeCentreForRadial,
                                    onUseShapeCentreCircle = vm::useShapeCentreForCircle,
                                    onSmartGuides = vm::setSmartGuidesEnabled,
                                    onSnapToGrid = vm::setSnapToGrid,
                                    onClose = vm::closeGridPanel,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Phase A: Even spacing and Step and repeat live in one compact
                            // bottom panel section; numbered dots show selection order for 0.4 s.
                            SpacingNumberedDots(state = state, modifier = Modifier.fillMaxSize())
                            if (state.spacingOpen || state.repeatOpen) {
                                SpacingToolsPanel(
                                    state = state,
                                    onSpacingAxis = vm::setSpacingAxis,
                                    onSpacingMode = vm::setSpacingMode,
                                    onSpacingFrom = vm::setSpacingFrom,
                                    onSpacingAlign = vm::setSpacingAlign,
                                    onSpacingGap = vm::setSpacingGap,
                                    onApplySpacing = vm::applySpacing,
                                    onCancelSpacing = vm::cancelSpacing,
                                    onRepeatGrid = vm::setRepeatGrid,
                                    onRepeatCountX = vm::setRepeatCountX,
                                    onRepeatCountY = vm::setRepeatCountY,
                                    onRepeatDx = vm::setRepeatDx,
                                    onRepeatDy = vm::setRepeatDy,
                                    onRepeatLive = vm::setRepeatLive,
                                    onApplyRepeat = vm::applyRepeat,
                                    onCancelRepeat = vm::cancelRepeat,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Phase G1: the page pill shares the Add / Tools row.
                            // Phase G2: one-tap frame chips above the page pill.
                            if (thumbChromeVisible && bottomChrome && !state.pageSheetOpen && state.activeSheet == null && state.editingTextNodeId == null) {
                                val candidate = state.linkCandidate
                                val selFrame = state.nodes.firstOrNull { it.id == state.selectedIds.singleOrNull() }
                                if (candidate != null) {
                                    FrameLinkChip(
                                        label = "Link to this frame",
                                        tag = "link_to_frame_chip",
                                        themeDark = state.themeDark,
                                        accentColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                        onClick = { vm.acceptFrameLink() },
                                        onDismiss = { vm.dismissFrameLink() },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else if (selFrame != null && selFrame.type == com.example.inkstudio.model.NodeType.TEXT && selFrame.nextFrameId != null) {
                                    FrameLinkChip(
                                        label = "Unlink frame",
                                        tag = "unlink_frame_chip",
                                        themeDark = state.themeDark,
                                        accentColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                        onClick = { vm.unlinkFrame(selFrame.id) },
                                        onDismiss = null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            // Stage 4: the pad sits in its own layer; the selection bar
                            // and the quick bar hide while it is open.
                            if (thumbChromeVisible && bottomChrome && state.nudgePadVisible && state.selectedIds.isNotEmpty()) {
                                val firstSel = selectedNodes.firstOrNull()
                                val padLabel = if (selectedNodes.size == 1 && firstSel != null) {
                                    firstSel.name.uppercase()
                                } else {
                                    "${selectedNodes.size} LAYERS"
                                }
                                val boxX = selectedNodes.minOfOrNull { it.x } ?: 0f
                                val boxY = selectedNodes.minOfOrNull { it.y } ?: 0f
                                val densityPx = androidx.compose.ui.platform.LocalDensity.current.density
                                val liveRectsPx = remember(
                                    state.nodes,
                                    state.activeArtboardId,
                                    state.artboard,
                                    state.viewport,
                                    state.canvasWidthDp,
                                    state.canvasHeightDp,
                                    densityPx
                                ) {
                                    liveBlockScreenRects(
                                        nodes = state.nodes,
                                        artboardId = state.activeArtboardId,
                                        boardX = state.artboard.x,
                                        boardY = state.artboard.y,
                                        boardW = state.artboard.width,
                                        boardH = state.artboard.height,
                                        panX = state.viewport.panX,
                                        panY = state.viewport.panY,
                                        zoom = state.viewport.zoom,
                                        canvasW = state.canvasWidthDp,
                                        canvasH = state.canvasHeightDp
                                    ).map { r ->
                                        com.example.inkstudio.ui.canvas.CoachRect(
                                            left = r.left * densityPx,
                                            top = r.top * densityPx,
                                            right = r.right * densityPx,
                                            bottom = r.bottom * densityPx
                                        )
                                    }
                                }
                                com.example.inkstudio.ui.components.OnCanvasNudgePad(
                                    stepPx = state.nudgeStepPx,
                                    selectionLabel = padLabel,
                                    coordsLabel = if (selectedNodes.isEmpty()) "" else "X ${Math.round(boxX)} · Y ${Math.round(boxY)}",
                                    onNudge = vm::nudgeSelected,
                                    onCycleStep = vm::cycleNudgeStep,
                                    onCenter = vm::centerSelectedOnArtboard,
                                    onClose = { vm.setNudgePadVisible(false) },
                                    onOpenLayers = {
                                        vm.setNudgePadVisible(false)
                                        vm.openSheet(SheetTab.LAYERS)
                                    },
                                    pillTopPx = toolsPillRect?.top,
                                    liveBlockRects = liveRectsPx,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (thumbChromeVisible && bottomChrome && state.compactToolStrip && !state.nudgePadVisible) {
                                CompactOneHandToolStrip(
                                    activeTool = state.activeTool,
                                    canUndo = state.canUndo,
                                    onPickTool = { tool ->
                                        openPop = null
                                        vm.selectTool(tool)
                                    },
                                    onOpenShapes = {
                                        openPop = null
                                        vm.openSheet(SheetTab.SHAPES)
                                    },
                                    onUndo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.undo() },
                                    onClose = vm::toggleCompactToolStrip,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Stage 1b: tap outside a quick pop-up to close it.
                            if (openPop != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) { openPop = null }
                                        .testTag("canvas_pop_dismiss")
                                )
                            }
                            if (thumbChromeVisible && bottomChrome) {
                                CanvasToolDock(
                                    open = openPop,
                                    activeTool = state.activeTool,
                                    themeDark = state.themeDark,
                                    showHint = hintVisible,
                                    onAddClick = {
                                        if (state.nudgePadVisible) vm.setNudgePadVisible(false)
                                        openPop = if (openPop == CanvasPopSide.ADD) null else CanvasPopSide.ADD
                                    },
                                    onToolsClick = {
                                        if (state.nudgePadVisible) vm.setNudgePadVisible(false)
                                        openPop = if (openPop == CanvasPopSide.TOOLS) null else CanvasPopSide.TOOLS
                                    },
                                    onPickAsset = { rowId ->
                                        openPop = null
                                        com.example.inkstudio.ui.components.CanvasToolPopModel
                                            .assetTab(rowId)?.let { vm.openSheet(it) }
                                    },
                                    onPickTool = { tool ->
                                        openPop = null
                                        vm.selectTool(tool)
                                    },
                                    onToolsPillRect = { toolsPillRect = it },
                                    compactStripPinned = state.compactToolStrip,
                                    onToggleCompactStrip = {
                                        openPop = null
                                        vm.toggleCompactToolStrip()
                                    },
                                    pagePill = if (!state.pageSheetOpen) {
                                        {
                                            PagePillBar(
                                                count = state.pages.size,
                                                index = state.pages.indexOfFirst { it.id == state.activeArtboardId }.coerceAtLeast(0),
                                                themeDark = state.themeDark,
                                                onPrev = vm::previousPage,
                                                onNext = vm::nextPage,
                                                onOpenSheet = { vm.setPageSheetOpen(true) }
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (showRotateHud && singleSelectedNode != null) {
                                val hudNode = singleSelectedNode
                                // Closing pass: the wheel stays above the selection bar unless that slot
                                // would cover the selected shape or its corner dots; then it sits beside them.
                                val hudShapeBox = rotateHudShapeBoxDp(
                                    node = hudNode,
                                    board = state.artboard,
                                    panX = state.viewport.panX,
                                    panY = state.viewport.panY,
                                    zoom = state.viewport.zoom,
                                    canvasW = state.canvasWidthDp,
                                    canvasH = state.canvasHeightDp
                                )
                                val hudBottomSlotTop = state.canvasHeightDp - hudBottom.value - ROTATE_HUD_HEIGHT_DP - 28f
                                val hudTop = rotateHudTopDp(
                                    shape = hudShapeBox,
                                    canvasH = state.canvasHeightDp,
                                    bottomSlotTop = hudBottomSlotTop,
                                    minTop = ROTATE_HUD_MIN_TOP_DP,
                                    hudHeight = ROTATE_HUD_HEIGHT_DP
                                )
                                val hudAtBottomSlot = kotlin.math.abs(hudTop - hudBottomSlotTop) < 0.5f
                                CanvasRotateHud(
                                    rotation = hudNode.rotation,
                                    onRotateBy = { delta ->
                                        vm.commitLiveNodeMutation(recordHistory = true) { nodes ->
                                            rotateNodesAroundCenter(nodes, listOf(hudNode.id), delta)
                                        }
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onRotationChange = { target ->
                                        val prev = rotateDragLast ?: hudNode.rotation
                                        val delta = target - prev
                                        if (delta != 0f) {
                                            val record = !rotateDragPushed
                                            vm.commitLiveNodeMutation(recordHistory = record) { nodes ->
                                                rotateNodesAroundCenter(nodes, listOf(hudNode.id), delta)
                                            }
                                            rotateDragPushed = true
                                            rotateDragLast = target
                                            val prevStep = rotateStepLast ?: Math.round(hudNode.rotation / 15f)
                                            val nextStep = Math.round(target / 15f)
                                            if (nextStep != prevStep) {
                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            rotateStepLast = nextStep
                                        }
                                    },
                                    onRotationChangeFinished = {
                                        rotateDragLast = null
                                        rotateDragPushed = false
                                        rotateStepLast = null
                                    },
                                    modifier = (if (hudAtBottomSlot) Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(bottom = hudBottom)
                                    else Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = hudTop.dp))
                                )
                            }

                            if (thumbChromeVisible && bottomChrome && state.pageSheetOpen) {
                                PageSheet(
                                    pages = state.pages,
                                    activeId = state.activeArtboardId,
                                    artboards = state.artboards,
                                    nodes = state.nodes,
                                    themeDark = state.themeDark,
                                    accentColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                    onSelect = { i ->
                                        vm.goToPage(i)
                                        vm.setPageSheetOpen(false)
                                    },
                                    onAdd = vm::addPage,
                                    onDuplicate = { vm.duplicatePage() },
                                    onMoveEarlier = { vm.reorderPage(state.activeArtboardId, -1) },
                                    onMoveLater = { vm.reorderPage(state.activeArtboardId, 1) },
                                    onDelete = { vm.deletePage() },
                                    onMargin = { m -> vm.updatePageMargins(state.activeArtboardId, margin = m) },
                                    onBleed = { b -> vm.updatePageMargins(state.activeArtboardId, bleed = b) },
                                    onSize = { w, h -> vm.updatePageSize(state.activeArtboardId, w, h) },
                                    onMasterOnPage = { id, on -> vm.setMasterOnPage(id, state.activeArtboardId, on) },
                                    onClose = { vm.setPageSheetOpen(false) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            quickMenu?.let { menu ->

                                CanvasQuickMenuOverlay(
                                    state = menu,
                                    themeDark = state.themeDark,
                                    onDismiss = { quickMenu = null },
                                    onAddText = { quickMenu = null; vm.selectTool(ToolId.TEXT) },
                                    onShapes = { quickMenu = null; vm.openSheet(SheetTab.SHAPES) },
                                    onFrame = { quickMenu = null; vm.openSheet(SheetTab.FRAME) },
                                    onFit = { quickMenu = null; vm.zoomToFitOrSelection() },
                                    onDuplicate = { quickMenu = null; vm.duplicateSelected() },
                                    onDelete = { quickMenu = null; vm.deleteSelected() },
                                    onEdit = { quickMenu = null; vm.openSheet(SheetTab.INSPECTOR) },
                                    onArrange = { quickMenu = null; vm.openSheet(SheetTab.LAYERS) },
                                    onCopyStyle = if (state.selectedIds.isNotEmpty()) {
                                        { quickMenu = null; vm.copySelectedStyle() }
                                    } else null,
                                    onPasteStyle = if (state.copiedStyle != null && state.selectedIds.isNotEmpty()) {
                                        { quickMenu = null; vm.pasteStyleToSelected() }
                                    } else null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // A6: contextual chip row above the block (long-press on a block).
                            ctxMenu?.let { ctxId ->
                                val ctxNode = state.nodes.firstOrNull { it.id == ctxId }
                                if (ctxNode != null) {
                                    val dctx = androidx.compose.ui.platform.LocalDensity.current.density
                                    val zctx = if (state.viewport.zoom < 0.0001f) 1f else state.viewport.zoom
                                    val ab = state.artboard
                                    val cx = state.canvasWidthDp / 2f + state.viewport.panX
                                    val cy = state.canvasHeightDp / 2f + state.viewport.panY
                                    val bx = ab.x + ab.width / 2f
                                    val by = ab.y + ab.height / 2f
                                    val anchor = androidx.compose.ui.geometry.Rect(
                                        left = (cx + (ctxNode.x - bx) * zctx) * dctx,
                                        top = (cy + (ctxNode.y - by) * zctx) * dctx,
                                        right = (cx + (ctxNode.x + ctxNode.width - bx) * zctx) * dctx,
                                        bottom = (cy + (ctxNode.y + ctxNode.height - by) * zctx) * dctx
                                    )
                                    com.example.inkstudio.ui.canvas.BlockContextMenu(
                                        anchor = anchor,
                                        nodeName = ctxNode.name,
                                        dark = state.themeDark,
                                        canWrap = ctxNode.type != com.example.inkstudio.model.NodeType.TEXT && ctxNode.type != com.example.inkstudio.model.NodeType.IMAGE,
                                        canLink = true,
                                        onEdit = { ctxMenu = null; vm.selectNodes(listOf(ctxId)); vm.openSheet(SheetTab.INSPECTOR) },
                                        onDuplicate = { ctxMenu = null; vm.selectNodes(listOf(ctxId)); vm.duplicateSelected() },
                                        onLink = {
                                            ctxMenu = null
                                            vm.selectNodes(listOf(ctxId))
                                            vm.openSheet(SheetTab.INSPECTOR)
                                            vm.announce("Link: open Flow in Edit")
                                        },
                                        onWrap = {
                                            ctxMenu = null
                                            vm.setWrapMode(ctxId, if (ctxNode.wrapMode == "none") "box" else "none")
                                        },
                                        onDelete = { ctxMenu = null; vm.selectNodes(listOf(ctxId)); vm.deleteSelected() },
                                        onMore = {
                                            ctxMenu = null
                                            vm.selectNodes(listOf(ctxId))
                                            vm.openSheet(SheetTab.LAYERS)
                                        },
                                        onDismiss = { ctxMenu = null },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                                }
                            }
                        }

                        StudioDestination.BENCH -> {
                            BenchEditorScreen(
                                state = state,
                                onStageWidthChange = vm::setBenchStageWidth,
                                onSelectBlock = vm::selectBenchBlock,
                                onAddCatalogueItem = { vm.openItemInBench(it, navigateToBench = false) },
                                onMoveBlock = vm::moveBenchBlock,
                                onDuplicateBlock = vm::duplicateBenchBlock,
                                onRemoveBlock = vm::removeBenchBlock,
                                onPromoteToCanvas = vm::promoteBenchBlockToCanvas,
                                onPatchStyle = vm::patchBenchBlockStyle,
                                onBack = { vm.setDestination(StudioDestination.CANVAS) },
                                onOpenSheet = { tab ->
                                    vm.setDestination(StudioDestination.CANVAS)
                                    vm.openSheet(tab)
                                },
                                onCopied = vm::announce,
                                onToggleFavorite = vm::toggleFavoriteBlock,
                                onResetStyle = { blockId ->
                                    val block = state.benchBlocks.find { it.id == blockId }
                                    val item = state.catalogueItems.find { it.id == block?.itemId }
                                    if (item != null) {
                                        val defaults = com.example.inkstudio.data.CatalogueRepository.defaultStyleFor(item)
                                        vm.patchBenchBlockStyle(blockId) { defaults }
                                        vm.announce("Style reset to default")
                                    }
                                }
                            )
                        }

                        StudioDestination.EXPLORE -> {
                            com.example.inkstudio.ui.explore.ExploreScreen(
                                state = state,
                                vm = vm,
                                onBack = { vm.setDestination(StudioDestination.CANVAS) }
                            )
                        }

                        StudioDestination.CATALOGUE -> {
                            CatalogueScreen(
                                state = state,
                                onSearchChange = vm::setCatalogueSearch,
                                onBrandSelect = vm::setCatalogueBrandFilter,
                                onCategorySelect = vm::setCatalogueCategoryFilter,
                                onEditInBench = { vm.openItemInBench(it, navigateToBench = true) },
                                onInspect = { vm.openCatalogueItemDetail(it) },
                                onDropToCanvas = { vm.dropCatalogueItemOnCanvas(it) },
                                onCopiedInstall = vm::announce,
                                onBack = { vm.setDestination(StudioDestination.CANVAS) },
                                onOpenSheet = { tab ->
                                    vm.setDestination(StudioDestination.CANVAS)
                                    vm.openSheet(tab)
                                },
                                onToggleFavorite = vm::toggleFavoriteBlock,
                                onRecordRecent = vm::recordRecentBlock
                            )
                        }
                    }
                }

                if (isExpanded && state.activeSheet != null && state.destination == StudioDestination.CANVAS) {
                    StudioSheetOverlay(
                        state = state,
                        vm = vm,
                        isExpandedPane = true,
                        modifier = Modifier.width(360.dp).fillMaxHeight()
                    )
                }
            }

            if (state.destination == StudioDestination.CANVAS && !focusMode) {
                StudioTopBar(
                    state = state,
                    onDestinationChange = { dest ->
                        vm.setDestination(dest)
                    },
                    onSwitchArtboard = vm::selectArtboard,
                    onAddArtboard = vm::addArtboard,
                    onDeleteArtboard = vm::deleteArtboard,
                    onDeleteSelected = vm::deleteSelected,
                    onToggleTheme = vm::toggleTheme,
                    onToggleSheet = vm::toggleSheet,
                    onOpenFrame = { vm.openFramePicker(focusName = true) },
                    onDuplicateSelected = vm::duplicateSelected,
                    onZoomFit = vm::zoomToFitOrSelection,
                    onZoomOut = zoomOut,
                    onZoomIn = zoomIn,
                    onUndo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.undo() },
                    onRedo = { hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove); vm.redo() },
                    onSave = vm::saveNow,
                    onOpenBoard = vm::openBoard,
                    onCreateBoard = vm::createBoard,
                    onCreateBoardFromTemplate = vm::createBoardFromTemplate,
                    onRenameBoard = vm::renameBoard,
                    onDuplicateBoard = vm::duplicateBoard,
                    onDeleteBoard = vm::deleteBoard,
                    onOpenBoardLink = vm::openBoardLink,
                    onToggleTimelinePocket = vm::toggleTimelinePocketVisible,
                    onSelectTool = vm::selectTool,
                    onSaveAs = {
                        saveAsName = "${state.artboard.name} copy"
                        showSaveAsDialog = true
                    },
                    onOpenBoardFile = { openBoardFileLauncher.launch(arrayOf("application/json", "*/*")) },
                    onExportBoardFile = { exportBoardFileShortcut() },
                    onExportBoardById = { exportBoardByIdShortcut(it) },
                    onExportPoster = { exportPosterShortcut() },
                    onExportSvg = { exportSvgShortcut() },
                    onOpenWheelSettings = { vm.openSheet(SheetTab.SETTINGS) },
                    onToggleFocusMode = { focusMode = !focusMode },
                    onToggleGridMode = {
                        vm.setGridMode(
                            if (state.gridMode == com.example.inkstudio.model.GridMode.NONE) {
                                com.example.inkstudio.model.GridMode.DOTS
                            } else {
                                com.example.inkstudio.model.GridMode.NONE
                            }
                        )
                    },
                    showArtboards = showArtboardsSheet,
                    onShowArtboardsChange = { showArtboardsSheet = it },
                    modifier = Modifier.align(Alignment.TopCenter)
                )
                TesterOverlay(
                    state = state,
                    onSetOpen = vm::setTesterOpen,
                    onSetMode = vm::setTesterMode,
                    modifier = Modifier.align(Alignment.TopStart)
                )
                // Web right-edge asset yard tab: image icon, flush right, top 38% of the window.
                AssetYardTab(
                    themeDark = state.themeDark,
                    onClick = { vm.openSheet(SheetTab.DRIVE) },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Text edit HUDs sit above the top bar, so a tap on "Done" takes the tap itself
            // and never reaches the top bar buttons under it. The HUD keeps the canvas
            // area's origin: the full app header spacer is removed here.
            if (state.destination == StudioDestination.CANVAS) {
                val editTopPad = if (focusMode) 0.dp else {
                    val topInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
                    STUDIO_TOP_CHROME_DP.dp + topInset
                }
                CanvasTextEditHud(
                    state = state,
                    onStartTextEdit = vm::setEditingTextNode,
                    onOpenEditSheet = { vm.openSheet(SheetTab.INSPECTOR) },
                    onCommitTextEdit = vm::commitTextEdit,
                    onCommitAtomText = vm::commitAtomTextEdit,
                    onCancelAtomTextEdit = vm::cancelAtomTextEdit,
                    modifier = Modifier.fillMaxSize().padding(top = editTopPad)
                )
            }

            if (focusMode && state.destination == StudioDestination.CANVAS) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                        .clickable { focusMode = false }
                        .semantics { contentDescription = "Exit Focus mode" }
                        .testTag("focus_exit_button")
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DottedIcon(
                            name = "eye",
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Exit Focus",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!isExpanded && state.activeSheet != null && state.destination == StudioDestination.CANVAS) {
                StudioSheetOverlay(
                    state = state,
                    vm = vm,
                    isExpandedPane = false
                )
            }

            AnimatedVisibility(
                visible = showSnackbar,
                enter = if (reduceMotion) EnterTransition.None else fadeIn(),
                exit = if (reduceMotion) ExitTransition.None else fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(
                        start = 10.dp,
                        end = 10.dp,
                        bottom = if (sheetOpenNow) {
                            // Closing pass: the toast sits above the sheet, but never over the top bar.
                            // A tall sheet pushes the toast down to just below the 57 dp header.
                            val topBarInsetDp = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()
                            val aboveSheet = (configuration.screenHeightDp * (state.sheetHeightPercent / 100f)).dp + 14.dp
                            val belowTopBar = (configuration.screenHeightDp.dp - STUDIO_TOP_CHROME_DP.dp - topBarInsetDp - 74.dp).coerceAtLeast(0.dp)
                            minOf(aboveSheet, belowTopBar)
                        } else if (showSelectionBar) 190.dp else 172.dp
                    )
            ) {
                val canUndoNow = state.announcementUndoable && state.canUndo
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                        // TalkBack reads the toast line (for example "Added, 2 selected").
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("announcement_snackbar")
                ) {
                    Row(
                        modifier = Modifier.padding(
                            start = 14.dp,
                            end = if (canUndoNow) 4.dp else 14.dp,
                            top = if (canUndoNow) 4.dp else 10.dp,
                            bottom = if (canUndoNow) 4.dp else 10.dp
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.announcement,
                            fontFamily = Mono,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (canUndoNow) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .widthIn(min = 48.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable { vm.undo() }
                                    .semantics { contentDescription = "Undo" }
                                    .testTag("toast_undo")
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Undo",
                                    fontFamily = Jakarta,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Floating ghost while a Drive asset is dragged from the Asset Yard toward the canvas.
            val activeDriveDrag = state.driveDrag
            if (activeDriveDrag != null) {
                val ghostShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .offset(x = (activeDriveDrag.x - 34f).dp, y = (activeDriveDrag.y - 34f).dp)
                        .size(68.dp)
                        .clip(ghostShape)
                        .background(Color(0xE6141418))
                        .border(1.5.dp, Color(0xFFE2B6F6), ghostShape)
                        .testTag("drive_drag_ghost"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeDriveDrag.item.kind.badge,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (showSaveAsDialog) {
                AlertDialog(
                    onDismissRequest = { showSaveAsDialog = false },
                    title = { Text("Save as…") },
                    text = {
                        OutlinedTextField(
                            value = saveAsName,
                            onValueChange = { saveAsName = it },
                            singleLine = true,
                            label = { Text("Board name") },
                            modifier = Modifier.fillMaxWidth().testTag("save_as_name")
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showSaveAsDialog = false
                            vm.saveBoardAs(saveAsName)
                        }) { Text("Save") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel") }
                    }
                )
            }

            // One offscreen renderer WebView for real block catalogue previews.
            BlockPreviewHost()

            if (state.sourcePanelNodeId != null) {
                BlockSourcePanelOverlay(
                    state = state,
                    onClose = vm::closeSourcePanel
                )
            }

            if (showGuide && !isExpanded && state.destination == StudioDestination.CANVAS && state.activeSheet == null) {
                FirstRunTipsOverlay(
                    onDismiss = {
                        GuidePrefs.markDone(hostContext)
                        showGuide = false
                    },
                    measuredPillBounds = toolsPillRect
                )
            }

            // H3: first-run coach marks (three bubbles, once per install).
            if (showH3 && !isExpanded && state.destination == StudioDestination.CANVAS && state.activeSheet == null && !showGuide) {
                com.example.inkstudio.ui.components.CoachMarksOverlay(
                    dark = state.themeDark,
                    show = true,
                    onDone = { showH3 = false },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Phase G7: preflight sheet, above the open export sheet. Export continues on its own
            // once nothing is left to resolve.
            if (state.preflightOpen) {
                val pfItems = remember(state.nodes, state.stories, state.pages, state.artboards, state.preflightIgnored) {
                    vm.preflightItems()
                }
                com.example.inkstudio.ui.components.PreflightSheet(
                    kind = state.preflightKind,
                    items = pfItems,
                    ignored = state.preflightIgnored,
                    themeDark = state.themeDark,
                    onFix = vm::fixPreflightItem,
                    onIgnore = { item -> vm.ignorePreflightItem(item.id) },
                    onCancel = vm::cancelPreflight,
                    onContinue = vm::continuePreflight,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (state.prototypePreviewOpen) {
                com.example.inkstudio.ui.components.PrototypePreviewOverlay(
                    state = state,
                    onClose = { vm.setPrototypePreviewOpen(false) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
      }
    }
}
