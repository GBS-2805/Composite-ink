package com.example.inkstudio.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
            SheetInnerContent(activeTab = activeTab, state = state, vm = vm)
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { vm.openSheet(null) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            SheetInnerContent(activeTab = activeTab, state = state, vm = vm)
        }
    }
}

@Composable
private fun SheetInnerContent(
    activeTab: SheetTab,
    state: StudioUiState,
    vm: StudioViewModel
) {
    val tabs = listOf(
        SheetTab.SHAPES to "Shapes",
        SheetTab.KITS to "Kits",
        SheetTab.BLOCKS to "Blocks",
        SheetTab.IMAGES to "Images",
        SheetTab.FIGMA to "Plug-ins",
        SheetTab.INSPECTOR to "Inspector",
        SheetTab.LAYERS to "Layers",
        SheetTab.MOTION to "Motion",
        SheetTab.EXPORT to "Export"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(tabs) { (tab, label) ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { vm.openSheet(tab) },
                    label = { Text(label, fontSize = 11.sp) },
                    modifier = Modifier.testTag("sheet_tab_${tab.name.lowercase()}")
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (activeTab) {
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
                onAddKeyframe = vm::addKeyframeAtCurrentTime,
                onApplyKineticPreset = vm::applyKineticPresetToSelected,
                onApplyBreathingSpring = vm::applyBreathingSpringToSelected,
                onToggleEffectAtom = vm::toggleEffectAtomOnSelected
            )
            SheetTab.EXPORT -> ExportTabContent(
                state = state,
                onAnnounce = vm::announce
            )
        }
        Spacer(Modifier.height(14.dp))
    }
}
