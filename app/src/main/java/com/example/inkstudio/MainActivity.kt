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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasAtomsPill
import com.example.inkstudio.ui.canvas.CanvasTextEditHud
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.ui.canvas.VectorCanvasView
import com.example.inkstudio.ui.components.ArtboardTagRow
import com.example.inkstudio.ui.components.AssetYardTab
import com.example.inkstudio.ui.components.EditorBottomControls
import com.example.inkstudio.ui.components.EditorLayersChip
import com.example.inkstudio.ui.components.CornerThermalWheelsOverlay
import com.example.inkstudio.ui.components.StudioTopBar
import com.example.inkstudio.ui.components.TesterOverlay
import com.example.inkstudio.ui.components.TimelinePocketAndHistory
import com.example.inkstudio.ui.sheets.BlockSourcePanelOverlay
import com.example.inkstudio.ui.sheets.StudioSheetOverlay
import com.example.inkstudio.ui.studio.BenchEditorScreen
import com.example.inkstudio.ui.studio.BlockPreviewHost
import com.example.inkstudio.ui.studio.CatalogueScreen
import com.example.inkstudio.ui.theme.InkStudioTheme
import com.example.inkstudio.ui.theme.WheelChrome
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
}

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
    val exportScope = rememberCoroutineScope()
    val fontResolver = LocalFontFamilyResolver.current
    val exportTextMeasurer = remember(fontResolver) { TextMeasurer(fontResolver, Density(1f, 1f), LayoutDirection.Ltr) }
    var showSaveAsDialog by rememberSaveable { mutableStateOf(false) }
    var saveAsName by remember { mutableStateOf("") }
    val openBoardFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            exportScope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        hostContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text != null) vm.openBoardFile(text) else vm.announce("Could not read that file")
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
                    textMeasurer = exportTextMeasurer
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
                    timeMs = s.motion.currentTimeMs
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
    val hostIntent = (hostContext as? MainActivity)?.intent
    val initialBoardLink = hostIntent?.dataString
    // Debug-only proof clock: `--es wheel_clock_ms 150` freezes the wobble
    // and grain phase at an exact web timestamp without changing UI or timings.
    val debuggable = (hostContext.applicationInfo.flags and
        android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val wheelClockOverrideMs = if (debuggable) {
        hostIntent?.getStringExtra("wheel_clock_ms")?.toLongOrNull()
    } else {
        null
    }
    var boardLinkHandled by rememberSaveable { mutableStateOf(false) }
    var showArtboardsSheet by rememberSaveable { mutableStateOf(false) }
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

    InkStudioTheme(darkTheme = state.themeDark, wheelPalette = state.wheelPalette) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as Activity).window
                val bars = androidx.core.view.WindowCompat.getInsetsController(window, view)
                bars.isAppearanceLightStatusBars = !state.themeDark
                bars.isAppearanceLightNavigationBars = !state.themeDark
                // Web sheets and the board canvas start at the top of the
                // 393x852 viewport with no Android status bar pushing the
                // web-copied SiteChrome header down.
                if (isPhase2Sheet || state.destination == StudioDestination.CANVAS) {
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
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.destination) {
                        StudioDestination.CANVAS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(if (state.themeDark) Color(0xFF0E0E10) else Color(0xFFF9F9F9))
                            ) {
                                // SiteChrome row: 56dp + 1dp bottom border, matching web.
                                Spacer(modifier = Modifier.fillMaxWidth().height(57.dp))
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
                                onZoomFitOrSelection = vm::zoomToFitOrSelection,
                                onToolReturnSelect = { vm.selectTool(ToolId.SELECT) },
                                onOpenEditSheet = { vm.openSheet(SheetTab.INSPECTOR) },
                                onDuplicateSelected = vm::duplicateSelected,
                                onDeleteSelected = vm::deleteSelected,
                                onGroupSelected = vm::groupSelected,
                                onUngroupSelected = vm::ungroupSelected,
                                onSeparateBlock = vm::separateBlock,
                                onSwapIcon = { nodeId, iconId -> vm.swapSelectedIcon(iconId, nodeId) },
                                onCycleVariant = vm::cycleVariant,
                                onBlockContrast = vm::updateTesterContrast,
                                onBlockEngineState = { nodeId, st ->
                                    vm.updateBlockEngineState(nodeId, st.natH, st.atoms, st.pieceIds)
                                },
                                onEnterAtomMode = vm::enterAtomMode,
                                onPickAtom = vm::pickBlockAtom,
                                onBeginAtomTextEdit = vm::beginAtomTextEdit,
                                onClearAtomPick = vm::clearAtomPick,
                                onExitAtomMode = vm::exitAtomMode,
                                onCanvasSizeChange = vm::setCanvasSize,
                                modifier = Modifier.fillMaxSize()
                            )

                            if (state.showTimelinePocket) {
                                TimelinePocketAndHistory(
                                    state = state,
                                    onUndo = vm::undo,
                                    onRedo = vm::redo,
                                    onTogglePlay = vm::togglePlayback,
                                    onScrubTime = vm::setTimelineScrub,
                                    onAddKeyframe = { vm.toggleKeyframeAtCurrentTime() },
                                    onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
                                    onOpenMotionSheet = { vm.openSheet(SheetTab.MOTION) },
                                    onSelectNode = { id -> vm.selectNodes(listOf(id)) },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }

                            // Web corner wheels: same 172 x 210 goo box, three visible
                            // orbs and ASSETS / TOOLS captions as GooeyToolWheel.tsx.
                            CornerThermalWheelsOverlay(
                                activeLeftAsset = state.activeLeftAsset,
                                activeTool = state.activeTool,
                                themeDark = state.themeDark,
                                palette = state.wheelPalette,
                                isDrawerOpen = state.activeSheet == state.activeLeftAsset.tab,
                                paused = state.activeSheet != null,
                                magneticDock = state.magneticDock,
                                flingInertia = state.flingInertia,
                                fadeUnused = state.fadeUnused,
                                showIcons = state.showIcons,
                                wheelSize = state.wheelSize,
                                cornerDistance = state.cornerDistance,
                                onLeftAssetTap = vm::selectLeftWheelAsset,
                                onRightToolTap = { slotIdx ->
                                    when (slotIdx) {
                                        0 -> vm.selectTool(
                                            if (state.activeTool == ToolId.DIRECT_SELECT) ToolId.DIRECT_SELECT else ToolId.SELECT
                                        )
                                        1 -> vm.selectTool(
                                            if (state.activeTool == ToolId.PEN || state.activeTool == ToolId.CURVATURE_PEN) {
                                                ToolId.SELECT
                                            } else {
                                                state.lastPrimaryPenTool
                                            }
                                        )
                                        2 -> vm.selectTool(
                                            if (state.activeTool == ToolId.TEXT) ToolId.SELECT else ToolId.TEXT
                                        )
                                        3 -> vm.selectTool(
                                            if (state.activeTool == ToolId.EYEDROPPER) ToolId.SELECT else ToolId.EYEDROPPER
                                        )
                                    }
                                },
                                onRightToolDoubleTap = { slotIdx ->
                                    when (slotIdx) {
                                        0 -> vm.selectTool(
                                            if (state.activeTool == ToolId.DIRECT_SELECT) ToolId.SELECT else ToolId.DIRECT_SELECT
                                        )
                                        1 -> vm.selectTool(
                                            if (state.activeTool == ToolId.CURVATURE_PEN) ToolId.PEN else ToolId.CURVATURE_PEN
                                        )
                                        else -> Unit
                                    }
                                },
                                wheelClockOverrideMs = wheelClockOverrideMs,
                                modifier = Modifier.fillMaxSize()
                            )

                            // editor.html: layers chip at the right edge, zoom pill and undo/redo at the bottom.
                            EditorLayersChip(
                                count = state.nodes.count {
                                    it.artboardId == state.activeArtboardId || it.artboardId.isBlank()
                                },
                                themeDark = state.themeDark,
                                badgeColor = WheelChrome.accent(state.wheelPalette, state.themeDark),
                                badgeInk = when (state.wheelPalette) {
                                    WheelPalette.GOO -> if (state.themeDark) Color(0xFF24152E) else Color(0xFF2A1735)
                                    WheelPalette.THERMAL -> if (state.themeDark) Color(0xFF1A1206) else Color.White
                                },
                                onClick = { vm.openSheet(SheetTab.LAYERS) },
                                modifier = Modifier.fillMaxSize()
                            )

                            EditorBottomControls(
                                canUndo = state.canUndo,
                                canRedo = state.canRedo,
                                themeDark = state.themeDark,
                                onUndo = vm::undo,
                                onRedo = vm::redo,
                                onZoomOut = {
                                    vm.setViewport(state.viewport.copy(zoom = CanvasViewportMath.clampZoom(state.viewport.zoom / 1.18f)))
                                },
                                onZoomFit = vm::zoomToFitOrSelection,
                                onZoomIn = {
                                    vm.setViewport(state.viewport.copy(zoom = CanvasViewportMath.clampZoom(state.viewport.zoom * 1.18f)))
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Web artboard tag row: MY accent chip + add chip above the board.
                            ArtboardTagRow(
                                state = state,
                                onTagClick = { id ->
                                    if (id != state.activeArtboardId) vm.selectArtboard(id)
                                    vm.openFramePicker()
                                },
                                onAddArtboard = { vm.addArtboard(KitsRepository.ARTBOARD_PRESETS.first()) },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Web right-edge asset yard tab (top 38%, 32x36), which
                            // also sits over the right end of the Review resource line.
                            AssetYardTab(
                                themeDark = state.themeDark,
                                onClick = { vm.openSheet(SheetTab.IMAGES) },
                                modifier = Modifier.fillMaxSize()
                            )

                            // ATOMS pill sits above the canvas chrome and outside
                            // the artboard clip; it places itself below the tag row.
                            CanvasAtomsPill(
                                state = state,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Text edit HUDs sit above every canvas chip and wheel.
                            // They place themselves below the artboard tag row.
                            CanvasTextEditHud(
                                state = state,
                                onStartTextEdit = vm::setEditingTextNode,
                                onOpenEditSheet = { vm.openSheet(SheetTab.INSPECTOR) },
                                onCommitTextEdit = vm::commitTextEdit,
                                onCommitAtomText = vm::commitAtomTextEdit,
                                onCancelAtomTextEdit = vm::cancelAtomTextEdit,
                                modifier = Modifier.fillMaxSize()
                            )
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
                                onCopied = vm::announce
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
                                }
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

            if (state.destination == StudioDestination.CANVAS) {
                StudioTopBar(
                    state = state,
                    onDestinationChange = { dest ->
                        if (dest == StudioDestination.CATALOGUE) {
                            // Phase 3A: the catalogue entry opens the real beUI / blocks.so catalogue.
                            vm.setDestination(StudioDestination.CANVAS)
                            vm.openSheet(SheetTab.KITS)
                        } else {
                            vm.setDestination(dest)
                        }
                    },
                    onSwitchArtboard = vm::selectArtboard,
                    onAddArtboard = vm::addArtboard,
                    onDeleteArtboard = vm::deleteArtboard,
                    onDeleteSelected = vm::deleteSelected,
                    onToggleTheme = vm::toggleTheme,
                    onToggleSheet = vm::toggleSheet,
                    onDuplicateSelected = vm::duplicateSelected,
                    onZoomFit = vm::zoomToFitOrSelection,
                    onUndo = vm::undo,
                    onRedo = vm::redo,
                    onSave = vm::saveNow,
                    onOpenBoard = vm::openBoard,
                    onCreateBoard = vm::createBoard,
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
                    onOpenBoardFile = { openBoardFileLauncher.launch(arrayOf("*/*")) },
                    onExportBoardFile = { exportBoardFileShortcut() },
                    onExportPoster = { exportPosterShortcut() },
                    onExportSvg = { exportSvgShortcut() },
                    onOpenWheelSettings = { vm.openSheet(SheetTab.SETTINGS) },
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
            }

            AnimatedVisibility(
                visible = state.announcement.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 112.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                ) {
                    Text(
                        text = state.announcement,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            if (!isExpanded && state.activeSheet != null && state.destination == StudioDestination.CANVAS) {
                StudioSheetOverlay(
                    state = state,
                    vm = vm,
                    isExpandedPane = false
                )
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
        }
    }
}
