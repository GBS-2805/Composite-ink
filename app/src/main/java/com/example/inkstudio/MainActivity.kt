package com.example.inkstudio

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.ui.canvas.VectorCanvasView
import com.example.inkstudio.ui.components.ArtboardTagRow
import com.example.inkstudio.ui.components.AssetYardTab
import com.example.inkstudio.ui.components.EditorBottomControls
import com.example.inkstudio.ui.components.EditorLayersChip
import com.example.inkstudio.ui.components.CornerThermalWheelsOverlay
import com.example.inkstudio.ui.components.StudioTopBar
import com.example.inkstudio.ui.components.TimelinePocketAndHistory
import com.example.inkstudio.ui.sheets.BlockSourcePanelOverlay
import com.example.inkstudio.ui.sheets.Phase2SheetTabs
import com.example.inkstudio.ui.sheets.StudioSheetOverlay
import com.example.inkstudio.ui.studio.BenchEditorScreen
import com.example.inkstudio.ui.studio.BlockPreviewHost
import com.example.inkstudio.ui.studio.CatalogueScreen
import com.example.inkstudio.ui.theme.InkStudioTheme
import com.example.inkstudio.viewmodel.StudioViewModel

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
    val isPhase2Sheet = state.activeSheet?.let { it in Phase2SheetTabs || it == SheetTab.BLOCKS } == true
    val configuration = LocalConfiguration.current
    LaunchedEffect(configuration.orientation, configuration.screenWidthDp) {
        vm.refitForConfiguration(configuration.orientation, configuration.screenWidthDp)
    }
    val hostContext = androidx.compose.ui.platform.LocalContext.current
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
                                onCommitTextEdit = vm::commitTextEdit,
                                onAppendPenAnchor = vm::appendPenDraftAnchor,
                                onUpdateLastPenAnchor = vm::updateLastPenDraftAnchor,
                                onCommitPenDraft = vm::commitPenDraft,
                                onCancelPenDraft = vm::cancelPenDraft,
                                onSampleColor = vm::sampleColorFromNode,
                                onZoomFitOrSelection = vm::zoomToFitOrSelection,
                                onToolReturnSelect = { vm.selectTool(ToolId.SELECT) },
                                onOpenEditSheet = { vm.openSheet(SheetTab.INSPECTOR) },
                                onBlockEngineState = { nodeId, st ->
                                    vm.updateBlockEngineState(nodeId, st.natH, st.atoms, st.pieceIds)
                                },
                                onEnterAtomMode = vm::enterAtomMode,
                                onPickAtom = vm::pickBlockAtom,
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
                                    onAddKeyframe = { vm.addKeyframeAtCurrentTime() },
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
                                onTagClick = { showArtboardsSheet = true },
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

                if (isExpanded && !isPhase2Sheet && state.activeSheet != null && state.destination == StudioDestination.CANVAS) {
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
                    showArtboards = showArtboardsSheet,
                    onShowArtboardsChange = { showArtboardsSheet = it },
                    modifier = Modifier.align(Alignment.TopCenter)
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

            if ((!isExpanded || isPhase2Sheet) && state.activeSheet != null && state.destination == StudioDestination.CANVAS) {
                StudioSheetOverlay(
                    state = state,
                    vm = vm,
                    isExpandedPane = false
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
