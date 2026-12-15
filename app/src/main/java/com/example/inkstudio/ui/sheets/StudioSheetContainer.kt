package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.MockupMono
import com.example.inkstudio.ui.theme.MockupPill
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import com.example.inkstudio.ui.studio.CatalogueScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioSheetOverlay(
    state: StudioUiState,
    vm: StudioViewModel,
    isExpandedPane: Boolean,
    modifier: Modifier = Modifier
) {
    val activeTab = state.activeSheet ?: return

    BackHandler { vm.openSheet(null) }

    if (activeTab in FullPageSheetTabs && !isExpandedPane) {
        FullSheetOverlay(
            activeTab = activeTab,
            state = state,
            vm = vm,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    if (isExpandedPane) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            modifier = modifier.padding(top = 72.dp, end = 12.dp, bottom = 12.dp)
        ) {
            SheetInnerContent(activeTab = activeTab, state = state, vm = vm, isExpandedPane = true)
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.openSheet(null) },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 7.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            RoundedCornerShape(99.dp)
                        )
                )
            }
        ) {
            SheetInnerContent(activeTab = activeTab, state = state, vm = vm, isExpandedPane = false)
        }
    }
}

@Composable
private fun FullSheetOverlay(
    activeTab: SheetTab,
    state: StudioUiState,
    vm: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val close = { vm.openSheet(null) }
    val onTab: (SheetTab?) -> Unit = { tab ->
        if (tab == null) vm.openSheet(null) else vm.openSheet(tab)
    }
    when (activeTab) {
        SheetTab.KITS -> CatalogueScreen(
            state = state,
            onSearchChange = vm::setCatalogueSearch,
            onBrandSelect = vm::setCatalogueBrandFilter,
            onCategorySelect = vm::setCatalogueCategoryFilter,
            onEditInBench = { item ->
                vm.openSheet(null)
                vm.openItemInBench(item, navigateToBench = true)
            },
            onInspect = { vm.openCatalogueItemDetail(it) },
            onDropToCanvas = { vm.dropCatalogueItemOnCanvas(it) },
            onCopiedInstall = vm::announce,
            onBack = close,
            onOpenSheet = { vm.openSheet(it) },
            modifier = modifier
        )
        SheetTab.BLOCKS -> CatalogueScreen(
            state = state,
            onSearchChange = vm::setCatalogueSearch,
            onBrandSelect = vm::setCatalogueBrandFilter,
            onCategorySelect = vm::setCatalogueCategoryFilter,
            onEditInBench = { item ->
                vm.openSheet(null)
                vm.openItemInBench(item, navigateToBench = true)
            },
            onInspect = { vm.openCatalogueItemDetail(it) },
            onDropToCanvas = { vm.dropCatalogueItemOnCanvas(it) },
            onCopiedInstall = vm::announce,
            onBack = close,
            onOpenSheet = { vm.openSheet(it) },
            pageTitle = "Blocks",
            pageMeta = "ASSETS / BLOCK GRID",
            activeTab = SheetTab.BLOCKS,
            modifier = modifier
        )
        SheetTab.IMAGES -> FullImagesTab(
            state = state,
            onPickImageUri = vm::insertImageUri,
            onPickSvgUri = vm::importSvgUri,
            onImportDocument = vm::importDocumentUri,
            lastImportReport = state.lastImportReport,
            svgError = state.svgError,
            onClearSvgError = vm::clearSvgError,
            onOpenAssets = { vm.openSheet(SheetTab.ASSETS) },
            onBack = close,
            onTab = onTab
        )
        SheetTab.ASSETS -> FullAssetsTab(
            state = state,
            onPickImageUri = vm::insertImageUri,
            onPickSvgUri = vm::importSvgUri,
            onImportDocument = vm::importDocumentUri,
            lastImportReport = state.lastImportReport,
            svgError = state.svgError,
            onClearSvgError = vm::clearSvgError,
            onInsertIcon = vm::insertIconPath,
            onBack = close,
            onTab = onTab
        )
        SheetTab.COLORS -> FullColorsTab(
            state = state,
            onApplyTokens = vm::applyTokens,
            onOpenKits = { vm.openSheet(SheetTab.KITS) },
            onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
            onOpenBench = {
                vm.openSheet(null)
                vm.setDestination(com.example.inkstudio.model.StudioDestination.BENCH)
            },
            onBack = close,
            onTab = onTab
        )
        SheetTab.SHAPES -> FullShapesTab(
            state = state,
            onSelectTool = { tool ->
                vm.selectTool(tool)
                if (tool != ToolId.POLYGON) vm.openSheet(null)
            },
            onPolygonSidesChange = vm::setPolygonSides,
            onApplyBooleanOp = vm::applyBooleanOp,
            onBack = close,
            onTab = onTab
        )
        SheetTab.FIGMA -> FullPluginsTab(
            state = state,
            onImportRaw = vm::importFigmaOrSvg,
            onFetchUrl = vm::fetchPluginFromUrl,
            onRunPlugin = vm::runInstalledPlugin,
            onRemovePlugin = vm::removeInstalledPlugin,
            onBack = close,
            onTab = onTab
        )
        SheetTab.STYLES -> FullStylesTab(
            state = state,
            onApplyTokens = vm::applyTokens,
            onSaveStyleSet = vm::saveStyleSet,
            onApplyStyleSet = vm::applyStyleSet,
            onDeleteStyleSet = vm::deleteStyleSet,
            onOpenKits = { vm.openSheet(SheetTab.KITS) },
            onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.MOTION -> FullMotionTab(
            state = state,
            onSetMotionParams = vm::setMotionParams,
            onSetMotionLoop = vm::setMotionLoop,
            onAddKeyframe = vm::addKeyframeAtCurrentTime,
            onApplyKineticPreset = vm::applyKineticPresetToSelected,
            onApplyBreathingSpring = vm::applyBreathingSpringToSelected,
            onToggleEffectAtom = vm::toggleEffectAtomOnSelected,
            onTogglePlay = vm::togglePlayback,
            onScrubTime = vm::setTimelineScrub,
            onOpenTimeline = { vm.openSheet(SheetTab.TIMELINE) },
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.TIMELINE -> FullTimelineTab(
            state = state,
            onTogglePlay = vm::togglePlayback,
            onScrubTime = vm::setTimelineScrub,
            onSetMotionParams = vm::setMotionParams,
            onSetMotionLoop = vm::setMotionLoop,
            onAddKeyframe = vm::addKeyframeAtCurrentTime,
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.INSPECTOR -> FullInspectorTab(
            state = state,
            onUpdateSelected = vm::updateSelectedNode,
            onBringFront = vm::bringSelectionToFront,
            onSendBack = vm::sendSelectionToBack,
            onDuplicate = vm::duplicateSelected,
            onDelete = vm::deleteSelected,
            onSetGridMode = vm::setGridMode,
            onSetSnapGrid = vm::setSnapToGrid,
            onSetSnapPixel = vm::setSnapToPixel,
            onSetSmartGuides = vm::setSmartGuidesEnabled,
            onSelectArtboard = vm::setArtboard,
            onAlign = vm::alignSelection,
            onDistribute = vm::distributeSelection,
            onToggleEffectAtom = vm::toggleEffectAtomOnSelected,
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.LAYERS -> FullLayersTab(
            state = state,
            onSelectLayer = vm::toggleLayerSelection,
            onSelectOnly = vm::selectOnlyLayer,
            onToggleVisible = vm::toggleLayerVisibility,
            onToggleLocked = vm::toggleLayerLocked,
            onMoveLayer = vm::moveLayerBy,
            onRename = vm::renameLayer,
            onSetOpacity = vm::setLayerOpacity,
            onSetBlend = vm::setLayerBlendMode,
            onDuplicateSelected = vm::duplicateSelected,
            onDeleteSelected = vm::deleteSelected,
            onGroupSelected = vm::groupSelected,
            onUngroupSelected = vm::ungroupSelected,
            onSelectArtboard = vm::setArtboard,
            onBack = close,
            onTab = onTab
        )
        SheetTab.EXPORT -> FullExportTab(
            state = state,
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.SHARE -> FullShareTab(
            state = state,
            onOpenExport = { vm.openSheet(SheetTab.EXPORT) },
            onOpenMotion = { vm.openSheet(SheetTab.MOTION) },
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.VECTOR -> FullVectorTab(
            state = state,
            onApplyBooleanOp = vm::applyBooleanOp,
            onGroupSelected = vm::groupSelected,
            onUngroupSelected = vm::ungroupSelected,
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        SheetTab.BLOCK_DETAIL -> FullBlockDetailTab(
            state = state,
            onDrop = { vm.dropCatalogueItemOnCanvas(it) },
            onEditInBench = { item ->
                vm.openSheet(null)
                vm.openItemInBench(item, navigateToBench = true)
            },
            onAnnounce = vm::announce,
            onBack = close,
            onTab = onTab
        )
        else -> Unit
    }
}

@Composable
private fun SheetInnerContent(
    activeTab: SheetTab,
    state: StudioUiState,
    vm: StudioViewModel,
    isExpandedPane: Boolean
) {
    // Web order first: Import, Inspector, Colors, Shapes, Styles, Kits, Images,
    // Export, Icons, Plug-ins, Motion, Layers, Share, States, Settings.
    // Blocks is the native-only tab and stays after Kits.
    val tabs = listOf(
        SheetTab.IMPORT to "Import",
        SheetTab.INSPECTOR to "Inspector",
        SheetTab.COLORS to "Colors",
        SheetTab.SHAPES to "Shapes",
        SheetTab.STYLES to "Styles",
        SheetTab.KITS to "Kits",
        SheetTab.BLOCKS to "Blocks",
        SheetTab.IMAGES to "Images",
        SheetTab.ASSETS to "Assets",
        SheetTab.EXPORT to "Export",
        SheetTab.ICONS to "Icons",
        SheetTab.FIGMA to "Plug-ins",
        SheetTab.MOTION to "Motion",
        SheetTab.LAYERS to "Layers",
        SheetTab.SHARE to "Share",
        SheetTab.STATES to "States",
        SheetTab.SETTINGS to "Settings"
    )

    val detail = when (activeTab) {
        SheetTab.IMPORT -> "FILES / SOURCES"
        SheetTab.INSPECTOR -> "${state.selectedIds.size} SELECTED"
        SheetTab.COLORS -> state.tokens.name.uppercase()
        SheetTab.SHAPES -> state.activeTool.label.uppercase()
        SheetTab.STYLES -> "${state.styleSets.size} SETS"
        SheetTab.KITS -> "ASSETS / BLOCK KITS"
        SheetTab.BLOCKS -> "${state.catalogueItems.size} BLOCKS"
        SheetTab.IMAGES -> "${state.nodes.count { it.imageUri != null }} IMAGES"
        SheetTab.ASSETS -> "LIBRARY / ALL MEDIA"
        SheetTab.EXPORT -> "PNG / SVG / CODE"
        SheetTab.ICONS -> "24-GRID MARKS"
        SheetTab.FIGMA -> "PLUG-INS / VECTOR"
        SheetTab.MOTION -> "${state.motion.bpm} BPM"
        SheetTab.TIMELINE -> "MOTION / KEYFRAMES"
        SheetTab.VECTOR -> "DIRECT SELECT"
        SheetTab.BLOCK_DETAIL -> "BLOCK / SOURCE"
        SheetTab.LAYERS -> "${state.nodes.size} LAYERS"
        SheetTab.SHARE -> "LINK / COPY"
        SheetTab.STATES -> "${state.artboards.size} BOARDS"
        SheetTab.SETTINGS -> "APP / CANVAS"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(if (isExpandedPane) 1f else 0.72f)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = tabs.first { it.first == activeTab }.second,
                fontFamily = Jakarta,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.7).sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            MockupMono(
                text = detail,
                size = 7.5.sp,
                tracking = 0.8.sp,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        LazyRow(
            modifier = Modifier.padding(top = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(tabs, key = { it.first }) { (tab, label) ->
                MockupPill(
                    label = label,
                    selected = activeTab == tab,
                    onClick = { vm.openSheet(tab) },
                    height = 26.dp,
                    fontSize = 7.5.sp,
                    testTag = "sheet_tab_${tab.name.lowercase()}"
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when (activeTab) {
            SheetTab.IMPORT -> MockupImportTab(
                state = state,
                onOpenImages = { vm.openSheet(SheetTab.IMAGES) },
                onOpenPlugins = { vm.openSheet(SheetTab.FIGMA) },
                onImportDocument = vm::importDocumentUri
            )
            SheetTab.COLORS -> ColorsTabContent(
                state = state,
                onApplyTokens = vm::applyTokens,
                onOpenKits = { vm.openSheet(SheetTab.KITS) },
                onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
                onOpenBench = { vm.setDestination(com.example.inkstudio.model.StudioDestination.BENCH) }
            )
            SheetTab.STYLES -> StylesTabContent(
                state = state,
                onApplyTokens = vm::applyTokens,
                onSaveStyleSet = vm::saveStyleSet,
                onApplyStyleSet = vm::applyStyleSet,
                onDeleteStyleSet = vm::deleteStyleSet,
                onOpenKits = { vm.openSheet(SheetTab.KITS) },
                onOpenInspector = { vm.openSheet(SheetTab.INSPECTOR) },
                onAnnounce = vm::announce
            )
            SheetTab.SHAPES -> ShapesTabContent(
                state = state,
                onSelectTool = {
                    vm.selectTool(it)
                    if (it != ToolId.POLYGON) vm.openSheet(null)
                },
                onPolygonSidesChange = vm::setPolygonSides,
                onApplyBooleanOp = vm::applyBooleanOp
            )
            SheetTab.KITS -> KitsTabContent(
                state = state,
                onApplyTokens = vm::applyTokens,
                onInsertKit = vm::insertKit
            )
            SheetTab.BLOCKS -> BlocksQuickTabContent(
                items = state.catalogueItems,
                onDropBlock = { vm.dropCatalogueItemOnCanvas(it) },
                onEditInBench = {
                    vm.openSheet(null)
                    vm.openItemInBench(it, navigateToBench = true)
                }
            )
            SheetTab.IMAGES -> ImagesTabContent(
                onPickImageUri = vm::insertImageUri,
                onPickSvgUri = vm::importSvgUri,
                onImportDocument = vm::importDocumentUri,
                lastImportReport = state.lastImportReport,
                svgError = state.svgError,
                onClearSvgError = vm::clearSvgError
            )
            SheetTab.FIGMA -> FigmaTabContent(
                state = state,
                onImportRaw = vm::importFigmaOrSvg,
                onFetchUrl = vm::fetchPluginFromUrl,
                onRunPlugin = vm::runInstalledPlugin,
                onRemovePlugin = vm::removeInstalledPlugin
            )
            SheetTab.INSPECTOR -> InspectorTabContent(
                state = state,
                onUpdateSelected = vm::updateSelectedNode,
                onBringFront = vm::bringSelectionToFront,
                onSendBack = vm::sendSelectionToBack,
                onDuplicate = vm::duplicateSelected,
                onDelete = vm::deleteSelected,
                onSetGridMode = vm::setGridMode,
                onSetSnapGrid = vm::setSnapToGrid,
                onSetSnapPixel = vm::setSnapToPixel,
                onSetSmartGuides = vm::setSmartGuidesEnabled,
                onSelectArtboard = vm::setArtboard,
                onAlign = vm::alignSelection,
                onDistribute = vm::distributeSelection
            )
            SheetTab.LAYERS -> LayersTabContent(
                state = state,
                onSelectLayer = vm::toggleLayerSelection,
                onSelectOnly = vm::selectOnlyLayer,
                onToggleGroupCollapsed = vm::toggleGroupCollapsed,
                onToggleVisible = vm::toggleLayerVisibility,
                onToggleLocked = vm::toggleLayerLocked,
                onMoveLayer = vm::moveLayerBy,
                onRename = vm::renameLayer,
                onSetOpacity = vm::setLayerOpacity,
                onSetBlend = vm::setLayerBlendMode,
                onDuplicateSelected = vm::duplicateSelected,
                onDeleteSelected = vm::deleteSelected,
                onGroupSelected = vm::groupSelected,
                onUngroupSelected = vm::ungroupSelected
            )
            SheetTab.TIMELINE -> Unit
            SheetTab.VECTOR -> Unit
            SheetTab.BLOCK_DETAIL -> Unit
            SheetTab.ASSETS -> Unit
            SheetTab.MOTION -> MotionTabContent(
                state = state,
                onSetMotionParams = vm::setMotionParams,
                onSetMotionLoop = vm::setMotionLoop,
                onAddKeyframe = vm::addKeyframeAtCurrentTime,
                onApplyKineticPreset = vm::applyKineticPresetToSelected,
                onApplyBreathingSpring = vm::applyBreathingSpringToSelected,
                onToggleEffectAtom = vm::toggleEffectAtomOnSelected
            )
            SheetTab.EXPORT -> ExportTabContent(
                state = state,
                onAnnounce = vm::announce
            )
            SheetTab.ICONS -> MockupIconsTab(
                onInsertIcon = vm::insertIconPath
            )
            SheetTab.SHARE -> ShareTabContent(
                state = state,
                onOpenExport = { vm.openSheet(SheetTab.EXPORT) },
                onOpenMotion = { vm.openSheet(SheetTab.MOTION) },
                onAnnounce = vm::announce
            )
            SheetTab.STATES -> MockupStatesTab(
                state = state,
                onOpenShapes = { vm.openSheet(SheetTab.SHAPES) },
                onOpenLayers = { vm.openSheet(SheetTab.LAYERS) },
                onOpenPlugins = { vm.openSheet(SheetTab.FIGMA) },
                onOpenShare = { vm.openSheet(SheetTab.SHARE) }
            )
            SheetTab.SETTINGS -> MockupSettingsTab(
                state = state,
                onToggleTheme = vm::toggleTheme,
                onSetWheelPalette = vm::setWheelPalette,
                onSetGridMode = vm::setGridMode,
                onSetSnapGrid = vm::setSnapToGrid,
                onSetSnapPixel = vm::setSnapToPixel,
                onSetSmartGuides = vm::setSmartGuidesEnabled,
                onToggleTimeline = vm::toggleTimelinePocketVisible,
                onOpenMotion = { vm.openSheet(SheetTab.MOTION) }
            )
        }
        }
        Spacer(Modifier.height(8.dp))
    }
}
