package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel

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
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            SheetInnerContent(activeTab = activeTab, state = state, vm = vm, isExpandedPane = false)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        SheetTab.EXPORT to "Export",
        SheetTab.ICONS to "Icons",
        SheetTab.FIGMA to "Plug-ins",
        SheetTab.MOTION to "Motion",
        SheetTab.LAYERS to "Layers",
        SheetTab.SHARE to "Share",
        SheetTab.STATES to "States",
        SheetTab.SETTINGS to "Settings"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(if (isExpandedPane) 1f else 0.72f)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { (tab, label) ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { vm.openSheet(tab) },
                    label = { Text(label, fontSize = 10.sp) },
                    modifier = Modifier.testTag("sheet_tab_${tab.name.lowercase()}")
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when (activeTab) {
            SheetTab.IMPORT -> ImportTabContent(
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
            SheetTab.ICONS -> IconsTabContent(
                onInsertIcon = vm::insertIconPath
            )
            SheetTab.SHARE -> ShareTabContent(
                state = state,
                onOpenExport = { vm.openSheet(SheetTab.EXPORT) },
                onOpenMotion = { vm.openSheet(SheetTab.MOTION) },
                onAnnounce = vm::announce
            )
            SheetTab.STATES -> StatesTabContent(
                state = state,
                onOpenShapes = { vm.openSheet(SheetTab.SHAPES) },
                onOpenLayers = { vm.openSheet(SheetTab.LAYERS) },
                onOpenPlugins = { vm.openSheet(SheetTab.FIGMA) },
                onOpenShare = { vm.openSheet(SheetTab.SHARE) }
            )
            SheetTab.SETTINGS -> SettingsTabContent(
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
