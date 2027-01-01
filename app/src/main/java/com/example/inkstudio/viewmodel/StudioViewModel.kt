package com.example.inkstudio.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.data.ArtboardScene
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardIndex
import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.BoardMeta
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.engine.touch.SpacingAlign
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingBox
import com.example.inkstudio.engine.touch.SpacingFrom
import com.example.inkstudio.engine.touch.SpacingMath
import com.example.inkstudio.engine.touch.SpacingMode
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.data.DriveAssetKind
import com.example.inkstudio.data.DriveAssets
import com.example.inkstudio.data.DriveAuthException
import com.example.inkstudio.data.DriveDragState
import com.example.inkstudio.data.DriveFetchException
import com.example.inkstudio.data.DriveFolder
import com.example.inkstudio.data.DriveItem
import com.example.inkstudio.data.DriveSamples
import com.example.inkstudio.data.ExploreFetch
import com.example.inkstudio.data.ExploreSources
import com.example.inkstudio.data.Freehand
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.data.ImageStore
import com.example.inkstudio.data.ImportLimits
import com.example.inkstudio.data.KitDefinition
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.Lasso
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.data.LoadedBoard
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.PageModel
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.SavedAsset
import com.example.inkstudio.data.SavedAssetRules
import com.example.inkstudio.data.SavedAssetStore
import com.example.inkstudio.data.SavedStyleSet
import com.example.inkstudio.data.StyleSetStore
import com.example.inkstudio.data.SvgImport
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.data.ToolColor
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.engine.BlendMath
import com.example.inkstudio.engine.ImageTrace
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.engine.DocumentImporter
import com.example.inkstudio.engine.FigmaBridge
import com.example.inkstudio.engine.HistoryDag
import com.example.inkstudio.engine.HistoryStep
import com.example.inkstudio.engine.HtmlBlockRules
import com.example.inkstudio.engine.IllustratorImporter
import com.example.inkstudio.engine.InspectorSubTab
import com.example.inkstudio.engine.LayoutGridMath
import com.example.inkstudio.engine.LayerFx
import com.example.inkstudio.model.LayerFx as LayerFxModel
import com.example.inkstudio.engine.PhotoFx
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.PdfVectorImporter
import com.example.inkstudio.engine.PsdImporter
import com.example.inkstudio.engine.QuickFlowMath
import com.example.inkstudio.engine.QuickItemKind
import com.example.inkstudio.engine.StrokeOutline
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.engine.imports.ImportGrouping
import com.example.inkstudio.engine.imports.ImportReport
import com.example.inkstudio.engine.imports.ImportedArtwork
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.LayoutGridType
import com.example.inkstudio.model.PinnedGuide
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.model.ParagraphStyle
import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.AtomEdit
import com.example.inkstudio.model.AtomFingerprint
import com.example.inkstudio.model.AtomPick
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.PieceClip
import com.example.inkstudio.model.PieceMotion
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.ImageCrop
import com.example.inkstudio.model.PhotoAdjust
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.BrandInfo
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.ContrastPair
import com.example.inkstudio.model.CopiedLayerStyle
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.EditorSnapshot
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.model.InstalledPlugin
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.SavedComponent
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.LeftWheelAsset
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.MotionState
import com.example.inkstudio.model.NodeClip
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.StudioBlock
import com.example.inkstudio.model.StudioDestination
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.CanvasViewportMath
import com.example.inkstudio.ui.canvas.canvasScreenToWorld
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.canvas.viewportRevealingNode
import com.example.inkstudio.ui.sheets.SheetMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class StudioUiState(
    val destination: StudioDestination = StudioDestination.CANVAS,
    val themeDark: Boolean = true,
    val tokens: DesignTokens = KitsRepository.STARTER_TOKENS,
    val artboards: List<Artboard> = listOf(KitsRepository.ARTBOARD_PRESETS.first()),
    val activeArtboardId: String = KitsRepository.ARTBOARD_PRESETS.first().id,
    val nodes: List<SceneNode> = KitsRepository.createInitialScene(KitsRepository.STARTER_TOKENS)
        .map { it.copy(artboardId = KitsRepository.ARTBOARD_PRESETS.first().id) },
    val groups: List<LayerGroup> = emptyList(),
    /** Phase G1: document pages, one per artboard, in page order. */
    val pages: List<Page> = emptyList(),
    val pageSheetOpen: Boolean = false,
    /** Phase G2: text stories held by text frames. */
    val stories: List<TextStory> = emptyList(),
    /** Phase G3: named paragraph and character styles of this board. */
    val paragraphStyles: List<ParagraphStyle> = emptyList(),
    val characterStyles: List<CharacterStyle> = emptyList(),
    val groupStyles: List<com.example.inkstudio.model.GroupStyle> = emptyList(),
    val layerStates: List<com.example.inkstudio.model.LayerState> = emptyList(),
    /** Phase G2: the "Link to this frame" offer after a frame is drawn next to a full frame. */
    val linkCandidate: FrameLinkCandidate? = null,
    /** Phase G7: preflight sheet. Open while a pending export has unresolved items. */
    val preflightOpen: Boolean = false,
    val preflightKind: String = "",
    /** Phase G7: preflight items the user chose to ignore (item ids). */
    val preflightIgnored: Set<String> = emptySet(),
    val boards: List<BoardMeta> = emptyList(),
    val activeBoardId: String = "",
    val selectedIds: List<String> = emptyList(),
    /** Anchor picked with Direct Select on the single selected path; null when none. */
    val selectedAnchorIndex: Int? = null,
    val activeTool: ToolId = ToolId.SELECT,
    val lastPrimarySelectTool: ToolId = ToolId.SELECT,
    val lastPrimaryPenTool: ToolId = ToolId.PEN,
    val activeLeftAsset: LeftWheelAsset = LeftWheelAsset.SHAPES,
    val activeSheet: SheetTab? = null,
    val sheetHeightPercent: Float = 50f,
    /** Closing pass: last sheet height the user chose per tab, so a tab reopens where it was left. */
    val sheetTabPercents: Map<SheetTab, Float> = emptyMap(),
    val recentDeviceIds: List<String> = emptyList(),
    val focusArtboardName: Boolean = false,
    val activeColorHex: String = KitsRepository.STARTER_TOKENS.primaryHex,
    val polygonSides: Int = 6,
    val gridMode: GridMode = GridMode.DOTS,
    val gridSize: Float = 8f,
    val gridOpacity: Float = 1f,
    /** Layout grid selected in the Snap & Grid panel for the active artboard. */
    val activeLayoutGridId: String? = null,
    /** Last layout grid the user edited; template for new grids. */
    val layoutGridDefaults: LayoutGrid? = null,
    val defaultBoardPresetId: String = "ab-first",
    val exportIncludeCropMarks: Boolean = false,
    val exportBackgroundMode: String = "paper",
    val snapToGrid: Boolean = true,
    val snapToPixel: Boolean = true,
    val smartGuidesEnabled: Boolean = true,
    /** Settings > Editing > Haptics; read by rememberGatedHaptic(). */
    val hapticsEnabled: Boolean = true,
    /** Settings > Accessibility > Colour-blind safe palette. */
    val colorBlindMode: Boolean = false,
    /** Settings > Accessibility > Reduce motion. */
    val reduceMotion: Boolean = false,
    /** Settings > Accessibility > High contrast. */
    val highContrast: Boolean = false,
    /** Floating one-handed right-edge tool strip on canvas. */
    val compactToolStrip: Boolean = false,
    val snapThreshold: Float = 6f,
    val recentColors: List<String> = emptyList(),
    val liveGuides: List<SmartGuide> = emptyList(),
    val viewport: CanvasViewport = CanvasViewport(),
    /** False until the saved board and its viewport are ready; the canvas draws nothing before that. */
    val viewportReady: Boolean = false,
    val motion: MotionState = MotionState(),
    /** Scrub tween: captured current and target transforms, blended by progress. */
    val motionTweenActive: Boolean = false,
    val motionTweenProgress: Float = 0f,
    val motionTweenFrom: Map<String, MotionEngine.EvaluatedTransform> = emptyMap(),
    val motionTweenTo: Map<String, MotionEngine.EvaluatedTransform> = emptyMap(),
    /** Render output blocks: main export and preview, loaded with the scene. */
    val outputs: com.example.inkstudio.model.SceneOutputs = com.example.inkstudio.model.SceneOutputs(),
    val showTimelinePocket: Boolean = false,
    val editingTextNodeId: String? = null,
    val penDraftAnchors: List<PathAnchor> = emptyList(),
    /** Phase H1: lasso mode: "freehand" or "polygon". */
    val lassoMode: String = "freehand",
    /** Phase H1: lasso action: "new", "add" or "subtract". */
    val lassoAction: String = "new",
    /** Phase H1: polygon lasso points placed so far (world coords). */
    val lassoDraft: List<androidx.compose.ui.geometry.Offset> = emptyList(),
    /** Phase H1: pencil and brush stroke width in px. */
    val freehandWidth: Float = 8f,
    /** Phase H1: brush taper on / off. */
    val brushTaper: Boolean = true,
    /** Phase H1: magic wand and paint bucket colour tolerance, 0..100. */
    val colorTolerance: Int = 20,
    /** Phase H2 item 16: crop frame corners in world coords (top-left, top-right, bottom-right, bottom-left) while the Crop tool is active. */
    val cropFrame: List<androidx.compose.ui.geometry.Offset> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val announcement: String = "",
    val announcementUndoable: Boolean = false,
    // Catalogue & Studio Bench state
    val brands: List<BrandInfo> = emptyList(),
    val catalogueItems: List<CatalogueItem> = emptyList(),
    val catalogueSearch: String = "",
    val catalogueBrandFilter: BrandId? = null,
    val catalogueCategoryFilter: String? = null,
    val catalogueDetailId: String? = null,
    val benchBlocks: List<StudioBlock> = emptyList(),
    val selectedBenchBlockId: String? = null,
    val benchStageWidth: Int? = null, // null = Block intrinsic, 375, 768, 1280
    // Figma plugins
    val installedPlugins: List<InstalledPlugin> = emptyList(),
    val isFetchingPlugin: Boolean = false,
    val pluginError: String? = null,
    val svgError: String? = null,
    val lastImportReport: ImportReport? = null,
    val wheelPalette: WheelPalette = WheelPalette.GOO,
    // Web wheelSettings.ts: wheel feel, icon visibility, size and corner inset.
    val magneticDock: Boolean = true,
    val flingInertia: Boolean = true,
    val fadeUnused: Boolean = true,
    val showIcons: Boolean = true,
    val wheelSize: Float = 1f,
    val cornerDistance: Float = 4f,
    val favoriteBlockIds: List<String> = emptyList(),
    val recentBlockIds: List<String> = emptyList(),
    // Stay hidden until persisted settings load so returning users never see a flash.
    val onboardingDismissed: Boolean = true,
    val styleSets: List<SavedStyleSet> = emptyList(),
    // Real HTML block catalogue, runtime bridge state and source panel
    val htmlBlocks: List<HtmlBlockRecord> = emptyList(),
    val blockDomSnapshots: Map<String, BlockDomSnapshot> = emptyMap(),
    val canvasWidthDp: Float = 393f,
    val canvasHeightDp: Float = 852f,
    /** Canvas origin inside the root window, in dp. Used to drop Drive assets at the pointer. */
    val canvasOriginX: Float = 0f,
    val canvasOriginY: Float = 0f,
    // Asset Yard / Google Drive browser
    val driveToken: String? = null,
    val drivePath: List<DriveFolder> = emptyList(),
    val driveFolders: List<DriveItem> = emptyList(),
    val driveItems: List<DriveItem> = emptyList(),
    val driveNextPageToken: String? = null,
    val driveLoading: Boolean = false,
    val driveError: String? = null,
    val driveQuery: String = "",
    val driveFilter: String = "all",
    val drivePlacingId: String? = null,
    val driveDrag: DriveDragState? = null,
    val sourcePanelNodeId: String? = null,
    val sourcePanelText: String = "",
    val sourcePanelTitle: String = "",
    val sourcePanelMeta: String = "",
    // Web atom picking: live block pieces, atom mode node and the picked piece.
    val blockAtoms: Map<String, List<BlockAtom>> = emptyMap(),
    val blockAtomNatH: Map<String, Float> = emptyMap(),
    val blockContentBox: Map<String, com.example.inkstudio.model.BlockContentBox> = emptyMap(),
    val pendingNaturalFit: Set<String> = emptySet(),
    val atomModeNodeId: String? = null,
    val atomSelectedId: String? = null,
    val atomPick: AtomPick? = null,
    // Web LKLayer inline text edit: the text atom being edited on the canvas.
    val atomInlineEdit: AtomInlineEdit? = null,
    // Web TesterOverlay: open state, CVD mode and live contrast readouts.
    val testerOpen: Boolean = false,
    val testerMode: String = "none",
    val testerContrast: List<ContrastPair> = emptyList(),
    // Pass 6: Prototype links, motion overlays, style clipboard, symbols & live token sync.
    val copiedStyle: CopiedLayerStyle? = null,
    val showMotionPaths: Boolean = false,
    val showOnionSkin: Boolean = false,
    val showPrototypeLinks: Boolean = true,
    val prototypePreviewOpen: Boolean = false,
    val savedComponents: List<SavedComponent> = emptyList(),
    val liveTokenSyncEnabled: Boolean = true,
    // Pass 7: Phone-first quick flow.
    val inspectorSubTab: InspectorSubTab = InspectorSubTab.LAYOUT,
    val stayOpenOnDrop: Boolean = false,
    // Pass 8: On-canvas precision nudge pad.
    val nudgePadVisible: Boolean = false,
    val nudgeStepPx: Float = 8f,
    // Phase A: Even spacing (bottom panel section).
    val spacingOpen: Boolean = false,
    val spacingAxis: SpacingAxis = SpacingAxis.HORIZONTAL,
    val spacingMode: SpacingMode = SpacingMode.EQUAL_GAPS,
    val spacingFrom: SpacingFrom = SpacingFrom.FIRST,
    val spacingAlign: SpacingAlign = SpacingAlign.START,
    val spacingGap: Float = 24f,
    val spacingStep: Float = 0f,
    val spacingError: String? = null,
    /** Selection order captured when the panel opens; drives the numbered dots. */
    val spacingOrder: List<String> = emptyList(),
    // Phase A: Step and repeat (bottom panel section).
    val repeatOpen: Boolean = false,
    val repeatGrid: Boolean = false,
    val repeatCountX: Int = 3,
    val repeatCountY: Int = 2,
    val repeatDx: Float = 40f,
    val repeatDy: Float = 40f,
    val repeatLive: Boolean = true,
    val repeatError: String? = null,
    val repeatNote: String? = null,
    /** True while the one undoable repeat result exists (for tests and UI). */
    val repeatAppliedCopies: Int = 0,
    /** Phase B: logo grid builder card. */
    val gridOpen: Boolean = false,
    val gridTab: com.example.inkstudio.engine.touch.GridTab = com.example.inkstudio.engine.touch.GridTab.SQUARE,
    val gridError: String? = null,
    /** Phase D: Outline stroke options (one undo step per batch). */
    val outlineJoin: String = "round",
    val outlineCap: String = "round",
    val outlineRemoveStroke: Boolean = true,
    val outlineKeepOriginal: Boolean = false,
    /** Phase D: corner that the slider and number pad edit when "link all" is off. */
    val cornerActiveIndex: Int = 0,
    /** Phase E: offset path options. Delta is signed document units (-100..+200). */
    val offsetDelta: Float = 10f,
    val offsetJoin: String = "round",
    /** Live preview shape for the Offset section (never saved, never part of the undo stack). */
    val offsetPreview: SceneNode? = null,
    /** Clamp or error message from the last offset preview, shown in the Offset section. */
    val offsetMessage: String = "",
    /** Phase E: blend steps (1..100) and its live preview shapes. */
    val blendSteps: Int = 3,
    val blendPreview: List<SceneNode>? = null,
    /** Phase F: image trace settings per image node id ("colors,removeBg,detail,smooth"). */
    val imageTrace: Map<String, String> = emptyMap(),
    val traceBusy: Boolean = false,
    val traceMessage: String = "",
    /** Explore page: CC0 library, saved traced assets and the Trace sheet. */
    val exploreSources: List<com.example.inkstudio.data.ExploreSource> = emptyList(),
    val savedAssets: List<SavedAsset> = emptyList(),
    val explore: ExploreUiState = ExploreUiState(),
    val gridRotateCount: Int = 6,
    val gridRotateTotal: Float = 360f,
    val gridRotateAsGuides: Boolean = false,
    val gridFreeAngle: Float = 30f
) {
    val artboard: Artboard
        get() = artboards.firstOrNull { it.id == activeArtboardId } ?: artboards.first()
}

data class AtomInlineEdit(
    val nodeId: String,
    val atomId: String,
    val initialText: String
)

/** Phase G2: a full frame next to a newly drawn frame; the chip links the two. */
data class FrameLinkCandidate(
    val fromFrameId: String,
    val newFrameId: String
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    override fun onCleared() {
        stopPlaybackClock()
        super.onCleared()
    }

    private val history = HistoryDag<EditorSnapshot>()
    // Phase A: session memory for the spacing panel and live preview bases.
    private var lastSpacingGap: Float = 24f
    private var lastSpacingMode: SpacingMode = SpacingMode.EQUAL_GAPS
    private var lastSpacingAxis: SpacingAxis? = null
    private var spacingBase: List<SceneNode>? = null
    private var spacingIds: List<String> = emptyList()
    private var repeatBase: SceneNode? = null
    private var repeatBaseNodes: List<SceneNode>? = null
    // Job 143: playback frame ticks come from a dedicated timer thread; missed
    // frames are dropped so the playhead follows the elapsed time.
    private var playbackTicker: com.example.inkstudio.engine.PlaybackTicker? = null
    private var tweenJob: Job? = null
    private var viewportJob: Job? = null
    private val motionTween = com.example.inkstudio.engine.MotionTween()
    private var announcementJob: Job? = null
    private var lastRefitSignature: String = ""
    // Cold start: the canvas reports its real box, the board loads in the background,
    // and exactly one fit runs after both are ready (or the saved viewport is restored).
    private var canvasMeasured = false
    private var boardLoaded = false
    private var pendingFit = false
    private val boardIo = Mutex()
    private val deletedBoardIds = ConcurrentHashMap.newKeySet<String>()

    init {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val loaded = withContext(Dispatchers.IO) {
                BoardStore.loadOrCreate(context, snapshotOf(_uiState.value))
            }
            val savedViewport = sanitizeViewport(loaded.file.project.viewport)
            _uiState.update { s ->
                s.copy(
                    nodes = loaded.file.project.nodes,
                    artboards = ArtboardScene.sizedAll(loaded.file.project.artboards),
                    activeArtboardId = loaded.file.project.activeArtboardId,
                    tokens = loaded.file.project.tokens,
                    groups = loaded.file.project.groups,
                    pages = PageModel.normalize(ArtboardScene.sizedAll(loaded.file.project.artboards), loaded.file.project.pages),
                    stories = loaded.file.project.stories,
                    paragraphStyles = loaded.file.project.paragraphStyles,
                    characterStyles = loaded.file.project.characterStyles,
                    groupStyles = loaded.file.project.groupStyles,
                    layerStates = loaded.file.project.layerStates,
                    motion = loaded.file.project.motion.toState(),
                    outputs = loaded.file.project.outputs,
                    viewport = savedViewport ?: s.viewport,
                    boards = loaded.index.boards,
                    activeBoardId = loaded.file.id
                )
            }
            boardLoaded = true
            if (savedViewport != null) {
                pendingFit = false
                _uiState.update { it.copy(viewportReady = true) }
            } else {
                pendingFit = true
                applyPendingFitIfReady()
            }
            val appSettings = withContext(Dispatchers.IO) { AppSettingsStore.load(context) }
            val styleSets = withContext(Dispatchers.IO) { StyleSetStore.load(context) }
            _uiState.update {
                it.copy(
                    wheelPalette = appSettings.wheelPalette,
                    magneticDock = appSettings.magneticDock,
                    flingInertia = appSettings.flingInertia,
                    fadeUnused = appSettings.fadeUnused,
                    showIcons = appSettings.showIcons,
                    wheelSize = appSettings.wheelSize.coerceIn(0.7f, 1.3f),
                    cornerDistance = appSettings.cornerDistance.coerceIn(2f, 24f),
                    favoriteBlockIds = appSettings.favoriteBlockIds,
                    recentBlockIds = appSettings.recentBlockIds,
                    onboardingDismissed = appSettings.onboardingDismissed,
                    imageTrace = appSettings.imageTrace,
                    snapThreshold = appSettings.snapThreshold.coerceIn(1f, 32f),
                    gridOpacity = appSettings.gridOpacity.coerceIn(0f, 1f),
                    gridMode = appSettings.gridMode,
                    gridSize = appSettings.gridSize.coerceIn(1f, 256f),
                    layoutGridDefaults = appSettings.layoutGridDefaults,
                    defaultBoardPresetId = appSettings.defaultBoardPresetId,
                    exportIncludeCropMarks = appSettings.exportIncludeCropMarks,
                    exportBackgroundMode = appSettings.exportBackgroundMode,
                    recentColors = appSettings.recentColors.take(12),
                    savedComponents = appSettings.savedComponents,
                    liveTokenSyncEnabled = appSettings.liveTokenSyncEnabled,
                    stayOpenOnDrop = appSettings.stayOpenOnDrop,
                    hapticsEnabled = appSettings.hapticsEnabled,
                    colorBlindMode = appSettings.colorBlindMode,
                    reduceMotion = appSettings.reduceMotion,
                    highContrast = appSettings.highContrast,
                    smartGuidesEnabled = appSettings.snapToGuides,
                    snapToGrid = appSettings.snapToGrid,
                    snapToPixel = appSettings.snapToPixel,
                    compactToolStrip = appSettings.compactToolStrip,
                    styleSets = styleSets
                )
            }
            val (brands, items) = withContext(Dispatchers.IO) {
                CatalogueRepository.loadBrands(context) to CatalogueRepository.loadItems(context)
            }
            val starterBench = CatalogueRepository.createStarterBenchBlocks(items)
            val htmlBlocks = withContext(Dispatchers.IO) { HtmlBlockCatalogue.load(context) }
            _uiState.update {
                it.copy(
                    brands = brands,
                    catalogueItems = items,
                    benchBlocks = starterBench,
                    selectedBenchBlockId = starterBench.firstOrNull()?.id,
                    htmlBlocks = htmlBlocks
                )
            }
            _uiState.collectLatest { state ->
                // An open spacing or repeat preview is never saved. Apply and
                // Cancel close the panel, and the committed state saves then.
                if (state.spacingOpen || state.repeatOpen || !boardLoaded) return@collectLatest
                val boardId = state.activeBoardId
                if (boardId.isBlank() || boardId in deletedBoardIds) return@collectLatest
                val name = boardNameOf(state)
                // No deep distinctUntilChanged here: comparing two snapshots walks
                // all 1,628 nodes on the main thread on every pan/zoom frame. The
                // debounce already coalesces a burst of changes into one save.
                delay(450L)
                withContext(Dispatchers.IO) {
                    boardIo.withLock {
                        persistLocked(context, PersistRequest(boardId, name, snapshotOf(state)))
                    }
                }
            }
        }
    }

    private data class PersistRequest(
        val boardId: String,
        val name: String,
        val project: ProjectSnapshot
    )

    private fun snapshotOf(state: StudioUiState) = ProjectSnapshot(
        nodes = state.nodes,
        artboards = state.artboards,
        activeArtboardId = state.activeArtboardId,
        tokens = state.tokens,
        groups = state.groups,
        motion = MotionSnapshot.from(state.motion),
        pages = PageModel.normalize(state.artboards, state.pages),
        stories = state.stories,
        paragraphStyles = state.paragraphStyles,
        characterStyles = state.characterStyles,
        groupStyles = state.groupStyles,
        layerStates = state.layerStates,
        outputs = state.outputs,
        viewport = state.viewport
    )

    private fun boardNameOf(state: StudioUiState): String =
        state.boards.firstOrNull { it.id == state.activeBoardId }?.name
            ?.takeIf { it.isNotBlank() }
            ?: state.artboards.firstOrNull()?.name
            ?: "My first board"

    private fun persistLocked(context: Application, request: PersistRequest) {
        if (request.boardId.isBlank() || request.boardId in deletedBoardIds) return
        val now = System.currentTimeMillis()
        val file = BoardFile(
            id = request.boardId,
            name = request.name,
            savedAt = now,
            project = request.project
        )
        if (!BoardStore.saveBoard(context, file)) return
        val old = BoardStore.readIndex(context)
        val current = old?.boards?.firstOrNull { it.id == file.id }
        val meta = BoardStore.metaOf(file).copy(createdAt = current?.createdAt ?: now)
        val boards = old?.boards?.map { if (it.id == file.id) meta else it }
            ?: listOf(meta)
        BoardStore.writeIndex(context, BoardIndex(boards = boards, activeId = file.id))
        // The legacy project.json copy is no longer written on every save: it
        // duplicated the whole board (7.5 MB) after the board file was written.
    }

    private suspend fun persistState(state: StudioUiState) {
        // Never save an open preview; Apply or Cancel will save the committed state.
        if (state.spacingOpen || state.repeatOpen) return
        val context = getApplication<Application>()
        val request = PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state))
        withContext(Dispatchers.IO) { boardIo.withLock { persistLocked(context, request) } }
    }

    fun setDestination(dest: StudioDestination) {
        _uiState.update { it.copy(destination = dest, editingTextNodeId = null) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(themeDark = !it.themeDark) }
    }

    // ------------------------------------------------------------------
    // Phase A: Even spacing (spaceEvenly) and Step and repeat
    // ------------------------------------------------------------------

    /** Node box in board space, including rotation extents. Groups and blocks use the same box. */
    private fun nodeBox(n: SceneNode): SpacingBox {
        if (n.rotation == 0f) return SpacingBox(n.id, n.x, n.y, n.width, n.height)
        val rad = Math.toRadians(n.rotation.toDouble())
        val cx = n.x + n.width / 2f
        val cy = n.y + n.height / 2f
        val cosR = kotlin.math.cos(rad).toFloat()
        val sinR = kotlin.math.sin(rad).toFloat()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for ((px, py) in listOf(
            n.x to n.y,
            n.x + n.width to n.y,
            n.x + n.width to n.y + n.height,
            n.x to n.y + n.height
        )) {
            val rx = cx + (px - cx) * cosR - (py - cy) * sinR
            val ry = cy + (px - cx) * sinR + (py - cy) * cosR
            if (rx < minX) minX = rx
            if (rx > maxX) maxX = rx
            if (ry < minY) minY = ry
            if (ry > maxY) maxY = ry
        }
        return SpacingBox(n.id, minX, minY, maxX - minX, maxY - minY)
    }

    private fun newCopyNode(orig: SceneNode, dx: Float, dy: Float, preview: Boolean = false): SceneNode =
        orig.copy(
            // Preview copies are never hit-tested or saved; applied copies are real layers.
            id = (if (preview) "prev-" else "rep-") + java.util.UUID.randomUUID().toString().replace("-", "").take(10),
            x = orig.x + dx,
            y = orig.y + dy
        )

    private fun formatGap(gap: Float): String =
        if (abs(gap - gap.roundToInt()) < 0.05f) gap.roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", gap)

    private fun resetSpacingSession() {
        spacingBase = null
        spacingIds = emptyList()
    }

    private fun resetRepeatSession() {
        repeatBase = null
        repeatBaseNodes = null
    }

    /** Opens the Even spacing section for the current selection (2 or more). */
    fun openSpacingPanel() {
        val s = _uiState.value
        if (s.repeatOpen) cancelRepeat()
        val ids = s.selectedIds.filter { id -> s.nodes.any { it.id == id } }
        if (ids.size < 2) {
            announce("Select 2 or more")
            return
        }
        val boxes = ids.mapNotNull { id -> s.nodes.firstOrNull { it.id == id }?.let { nodeBox(it) } }
        val axis = lastSpacingAxis ?: SpacingMath.defaultAxis(boxes)
        spacingBase = s.nodes
        spacingIds = ids
        _uiState.update {
            it.copy(
                spacingOpen = true,
                activeSheet = null,
                spacingAxis = axis,
                spacingMode = lastSpacingMode,
                spacingGap = lastSpacingGap,
                spacingOrder = ids,
                spacingStep = 0f,
                spacingError = null
            )
        }
        refreshSpacingPreview()
    }

    fun setSpacingAxis(axis: SpacingAxis) {
        if (!_uiState.value.spacingOpen) return
        lastSpacingAxis = axis
        _uiState.update { it.copy(spacingAxis = axis) }
        refreshSpacingPreview()
    }

    fun setSpacingMode(mode: SpacingMode) {
        if (!_uiState.value.spacingOpen) return
        lastSpacingMode = mode
        _uiState.update { it.copy(spacingMode = mode) }
        refreshSpacingPreview()
    }

    fun setSpacingFrom(from: SpacingFrom) {
        if (!_uiState.value.spacingOpen) return
        _uiState.update { it.copy(spacingFrom = from) }
        refreshSpacingPreview()
    }

    fun setSpacingAlign(align: SpacingAlign) {
        if (!_uiState.value.spacingOpen) return
        _uiState.update { it.copy(spacingAlign = align) }
        refreshSpacingPreview()
    }

    fun setSpacingGap(gap: Float) {
        if (!_uiState.value.spacingOpen) return
        val clean = if (gap.isNaN() || gap.isInfinite()) 0f else gap.coerceIn(0f, 100000f)
        lastSpacingGap = clean
        _uiState.update { it.copy(spacingGap = clean) }
        refreshSpacingPreview()
    }

    /** Live preview on the board: only the selected items move, sizes stay. */
    private fun refreshSpacingPreview() {
        val base = spacingBase ?: return
        val s = _uiState.value
        val boxes = spacingIds.mapNotNull { id -> base.firstOrNull { it.id == id }?.let { nodeBox(it) } }
        val result = SpacingMath.spaceEvenly(
            boxes, s.spacingAxis, s.spacingGap, s.spacingMode, s.spacingFrom, s.spacingAlign
        )
        if (!result.ok) {
            _uiState.update { it.copy(nodes = base, spacingError = result.error, spacingStep = 0f) }
            return
        }
        val next = base.map { n ->
            val p = result.positions[n.id]
            if (p != null) n.copy(x = p.first, y = p.second) else n
        }
        _uiState.update { it.copy(nodes = next, spacingError = null, spacingStep = result.step) }
    }

    /** Commits the live preview as ONE undo step and announces the gap. */
    fun applySpacing() {
        val s = _uiState.value
        if (!s.spacingOpen) return
        val base = spacingBase ?: return
        val ids = spacingIds
        val boxes = ids.mapNotNull { id -> base.firstOrNull { it.id == id }?.let { nodeBox(it) } }
        val result = SpacingMath.spaceEvenly(
            boxes, s.spacingAxis, s.spacingGap, s.spacingMode, s.spacingFrom, s.spacingAlign
        )
        if (!result.ok) {
            announce(result.error ?: "Cannot space")
            return
        }
        val finalNodes = s.nodes
        lastSpacingGap = s.spacingGap
        lastSpacingMode = s.spacingMode
        lastSpacingAxis = s.spacingAxis
        // One undo step: snapshot the pre-preview nodes, then keep the spaced result.
        _uiState.update { it.copy(nodes = base) }
        pushSnapshot()
        _uiState.update { it.copy(nodes = finalNodes, spacingOpen = false, spacingError = null, spacingOrder = emptyList()) }
        resetSpacingSession()
        announce("${ids.size} objects spaced, gap ${formatGap(s.spacingGap)}", undoable = true)
    }

    /** Closes the spacing section and restores the nodes it previewed. */
    fun cancelSpacing() {
        if (!_uiState.value.spacingOpen) return
        val base = spacingBase
        resetSpacingSession()
        _uiState.update {
            it.copy(
                nodes = base ?: it.nodes,
                spacingOpen = false,
                spacingError = null,
                spacingOrder = emptyList()
            )
        }
    }

    /** Opens the Step and repeat section for the selected object. */
    fun openRepeatPanel() {
        val s = _uiState.value
        if (s.spacingOpen) cancelSpacing()
        val sel = s.selectedIds.singleOrNull()?.let { id -> s.nodes.firstOrNull { it.id == id } }
        if (sel == null) {
            announce("Select 1 object")
            return
        }
        repeatBase = sel
        repeatBaseNodes = s.nodes
        _uiState.update {
            it.copy(
                repeatOpen = true,
                activeSheet = null,
                repeatLive = true,
                repeatError = null,
                repeatNote = null
            )
        }
        refreshRepeatPreview()
    }

    private fun repeatCountYNow(s: StudioUiState): Int = if (s.repeatGrid) s.repeatCountY else 1

    fun setRepeatGrid(grid: Boolean) {
        if (!_uiState.value.repeatOpen) return
        _uiState.update { it.copy(repeatGrid = grid) }
        refreshRepeatPreview()
    }

    fun setRepeatCountX(count: Int) {
        if (!_uiState.value.repeatOpen) return
        _uiState.update { it.copy(repeatCountX = count.coerceIn(1, 999)) }
        refreshRepeatPreview()
    }

    fun setRepeatCountY(count: Int) {
        if (!_uiState.value.repeatOpen) return
        _uiState.update { it.copy(repeatCountY = count.coerceIn(1, 999)) }
        refreshRepeatPreview()
    }

    fun setRepeatDx(dx: Float) {
        if (!_uiState.value.repeatOpen) return
        val clean = if (dx.isNaN() || dx.isInfinite()) 0f else dx.coerceIn(-20000f, 20000f)
        _uiState.update { it.copy(repeatDx = clean) }
        refreshRepeatPreview()
    }

    fun setRepeatDy(dy: Float) {
        if (!_uiState.value.repeatOpen) return
        val clean = if (dy.isNaN() || dy.isInfinite()) 0f else dy.coerceIn(-20000f, 20000f)
        _uiState.update { it.copy(repeatDy = clean) }
        refreshRepeatPreview()
    }

    fun setRepeatLive(live: Boolean) {
        if (!_uiState.value.repeatOpen) return
        _uiState.update { it.copy(repeatLive = live) }
    }

    /** Live preview: real copy nodes follow the offsets, capped at 200 copies. */
    private fun refreshRepeatPreview() {
        val baseNodes = repeatBaseNodes ?: return
        val orig = repeatBase ?: return
        val s = _uiState.value
        val result = SpacingMath.stepAndRepeat(
            box = nodeBox(orig),
            dx = s.repeatDx,
            dy = s.repeatDy,
            countX = s.repeatCountX,
            countY = repeatCountYNow(s),
            maxCopies = SpacingMath.MAX_LIVE_COPIES
        )
        if (!result.ok) {
            _uiState.update {
                it.copy(nodes = baseNodes, repeatError = result.error, repeatNote = null, repeatAppliedCopies = 0)
            }
            return
        }
        val preview = result.copies.map { c -> newCopyNode(orig, c.dx, c.dy, preview = true) }
        _uiState.update {
            it.copy(
                nodes = baseNodes + preview,
                repeatError = null,
                repeatNote = result.note,
                repeatAppliedCopies = preview.size
            )
        }
    }

    /** Adds the previewed copies as real paths; the copies stay selected as one multi-selection. */
    fun applyRepeat() {
        val s = _uiState.value
        if (!s.repeatOpen) return
        val orig = repeatBase ?: return
        val baseNodes = repeatBaseNodes ?: return
        val result = SpacingMath.stepAndRepeat(
            box = nodeBox(orig),
            dx = s.repeatDx,
            dy = s.repeatDy,
            countX = s.repeatCountX,
            countY = repeatCountYNow(s),
            maxCopies = SpacingMath.MAX_LIVE_COPIES
        )
        if (!result.ok) {
            announce(result.error ?: "Cannot repeat")
            return
        }
        if (result.copies.isEmpty()) {
            announce("No copies to add")
            return
        }
        val copies = result.copies.map { c -> newCopyNode(orig, c.dx, c.dy) }
        resetRepeatSession()
        // One undo step removes every copy: snapshot the state without preview copies.
        _uiState.update { it.copy(nodes = baseNodes) }
        pushSnapshot()
        _uiState.update {
            it.copy(
                nodes = baseNodes + copies,
                selectedIds = copies.map { c -> c.id },
                repeatOpen = false,
                repeatError = null,
                repeatNote = null,
                repeatAppliedCopies = copies.size,
                editingTextNodeId = null
            )
        }
        val msg = if (result.capped) "${copies.size} copies added, limited to ${SpacingMath.MAX_LIVE_COPIES}"
        else "${copies.size} copies added"
        announce(msg, undoable = true)
    }

    /** Closes the repeat section and removes the preview copies. */
    fun cancelRepeat() {
        if (!_uiState.value.repeatOpen) return
        val baseNodes = repeatBaseNodes
        resetRepeatSession()
        _uiState.update {
            it.copy(
                nodes = baseNodes ?: it.nodes,
                repeatOpen = false,
                repeatError = null,
                repeatNote = null,
                repeatAppliedCopies = 0
            )
        }
    }

    // ---- Phase B: logo grid builder (guides layer) ----

    private fun activeLogoGrid() = _uiState.value.artboard.logoGrid

    /** Changes logo grid settings on the active board. Settings save with the board and are not undo steps. */
    fun setLogoGrid(transform: (com.example.inkstudio.engine.touch.LogoGridSettings) -> com.example.inkstudio.engine.touch.LogoGridSettings) {
        updateActiveArtboard(recordHistory = false) { it.copy(logoGrid = transform(it.logoGrid)) }
    }

    fun openGridPanel() {
        val s = _uiState.value
        if (s.spacingOpen) cancelSpacing()
        if (s.repeatOpen) cancelRepeat()
        _uiState.update { it.copy(gridOpen = true, activeSheet = null, gridError = null) }
    }

    fun closeGridPanel() {
        _uiState.update { it.copy(gridOpen = false, gridError = null) }
    }

    fun setGridTab(tab: com.example.inkstudio.engine.touch.GridTab) {
        _uiState.update { it.copy(gridTab = tab, gridError = null) }
    }

    /** Grid on/off in one tap. Turning the grid on also lifts "hide all guides". */
    fun toggleLogoGrid() {
        setLogoGrid { g -> g.copy(visible = !g.visible, hidden = false) }
    }

    /** "Hide all guides" in one tap: hides the grid and every guide on the board. */
    fun toggleHideAllGuides() {
        setLogoGrid { g -> g.copy(hidden = !g.hidden) }
    }

    fun setGridRotateCount(count: Int) {
        _uiState.update { it.copy(gridRotateCount = count.coerceIn(2, com.example.inkstudio.engine.touch.LogoGridMath.MAX_ROTATION_COPIES), gridError = null) }
    }

    fun setGridRotateTotal(deg: Float) {
        _uiState.update { it.copy(gridRotateTotal = if (deg.isNaN() || deg.isInfinite()) 360f else deg.coerceIn(-360f, 360f), gridError = null) }
    }

    fun setGridRotateAsGuides(asGuides: Boolean) {
        _uiState.update { it.copy(gridRotateAsGuides = asGuides, gridError = null) }
    }

    fun setGridFreeAngle(deg: Float) {
        _uiState.update { it.copy(gridFreeAngle = if (deg.isNaN() || deg.isInfinite()) 0f else deg.coerceIn(-180f, 180f)) }
    }

    private fun guideCentre(board: Artboard): Pair<Float, Float> {
        val w = board.width
        val h = board.height
        val g = board.logoGrid
        // The radial centre anchors radial rings, construction circles and rotation copies.
        if (g.radialCx < 0f && g.radialCy < 0f) return w / 2f to h / 2f
        return com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.radialCx, w) to
            com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.radialCy, h)
    }

    /** Adds one construction circle guide at the chosen diameter. One undo step. */
    fun addConstructionCircle() {
        val s = _uiState.value
        val board = s.artboard
        val g = board.logoGrid
        if (g.circleDiameter < com.example.inkstudio.engine.touch.LogoGridMath.MIN_CIRCLE_DIAMETER) {
            _uiState.update { it.copy(gridError = "Diameter must be 8 or more") }
            announce("Diameter must be 8 or more")
            return
        }
        val cx = com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.circleCx, board.width)
        val cy = com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.circleCy, board.height)
        val guide = com.example.inkstudio.engine.touch.LogoGridMath.circleGuide(VectorMath.uid("gc"), cx, cy, g.circleDiameter)
        updateActiveArtboard(recordHistory = true) {
            it.copy(guides = it.guides + guide, logoGrid = it.logoGrid.copy(visible = true, hidden = false))
        }
        _uiState.update { it.copy(gridError = null) }
        announce("Construction circle added", undoable = true)
    }

    /**
     * Copies the last construction circle at the chosen step using the Step and
     * repeat maths on guides only. One undo step.
     */
    fun copyCirclesAtStep() {
        val s = _uiState.value
        val board = s.artboard
        val g = board.logoGrid
        val source = board.guides.lastOrNull { guide ->
            guide.kind == com.example.inkstudio.engine.touch.GuideKind.ARC &&
                kotlin.math.abs(guide.sweepAngle - 360f) < 0.5f
        } ?: com.example.inkstudio.engine.touch.LogoGridMath.circleGuide(
            "seed",
            com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.circleCx, board.width),
            com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(g.circleCy, board.height),
            g.circleDiameter
        )
        val count = g.circleCount.coerceIn(1, 24)
        if (kotlin.math.abs(g.circleStep) < 0.01f) {
            _uiState.update { it.copy(gridError = "Step cannot be 0") }
            announce("Step cannot be 0")
            return
        }
        val all = com.example.inkstudio.engine.touch.LogoGridMath.circleStepGuides(
            idPrefix = VectorMath.uid("gs"),
            cx = source.x,
            cy = source.y,
            diameter = source.radius * 2f,
            count = count + 1,
            stepX = g.circleStep,
            stepY = 0f
        )
        if (all == null || all.size < 2) {
            _uiState.update { it.copy(gridError = "Cannot copy circles") }
            announce("Cannot copy circles")
            return
        }
        val copies = all.drop(1)
        updateActiveArtboard(recordHistory = true) {
            it.copy(guides = it.guides + copies, logoGrid = it.logoGrid.copy(visible = true, hidden = false))
        }
        _uiState.update { it.copy(gridError = null) }
        announce("${copies.size} circle ${if (copies.size == 1) "copy" else "copies"} added", undoable = true)
    }

    /** Adds a horizontal, vertical, 45 degree or free angle guide through the grid centre. One undo step. */
    fun addAxisGuide(kind: com.example.inkstudio.engine.touch.AxisGuideKind) {
        val board = _uiState.value.artboard
        val (cx, cy) = guideCentre(board)
        val angle = com.example.inkstudio.engine.touch.LogoGridMath.axisAngle(kind, _uiState.value.gridFreeAngle)
        val guide = com.example.inkstudio.engine.touch.LogoGridMath.axisGuide(
            VectorMath.uid("ga"), cx, cy, angle, board.width, board.height, kind
        )
        updateActiveArtboard(recordHistory = true) {
            it.copy(guides = it.guides + guide, logoGrid = it.logoGrid.copy(visible = true, hidden = false))
        }
        announce("${if (kind == com.example.inkstudio.engine.touch.AxisGuideKind.FREE) "${fmtG(angle)}°" else kind.label} guide added", undoable = true)
    }

    /** Removes every guide on the active board. One undo step. */
    fun clearLogoGuides() {
        val board = _uiState.value.artboard
        if (board.guides.isEmpty()) {
            announce("No guides to clear")
            return
        }
        updateActiveArtboard(recordHistory = true) { it.copy(guides = emptyList()) }
        announce("Guides cleared", undoable = true)
    }

    /**
     * Rotation copies for symmetry: turns the selected shape or path around the
     * grid centre and places the copies as guides or as real shapes. One undo step.
     */
    fun applyRotationCopies() {
        val s = _uiState.value
        val ids = s.selectedIds.filter { id -> s.nodes.any { it.id == id } }
        if (ids.isEmpty()) {
            _uiState.update { it.copy(gridError = "Select a shape or path first") }
            announce("Select a shape or path first")
            return
        }
        val err = com.example.inkstudio.engine.touch.LogoGridMath.rotationError(s.gridRotateCount, s.gridRotateTotal)
        if (err != null) {
            _uiState.update { it.copy(gridError = err) }
            return
        }
        val board = s.artboard
        val (cx, cy) = guideCentre(board)
        val angles = com.example.inkstudio.engine.touch.LogoGridMath.rotationAngles(s.gridRotateCount, s.gridRotateTotal)
        val selected = s.nodes.filter { it.id in ids }
        if (s.gridRotateAsGuides) {
            val minX = selected.minOf { it.x }
            val minY = selected.minOf { it.y }
            val maxX = selected.maxOf { it.x + it.width }
            val maxY = selected.maxOf { it.y + it.height }
            val prefix = VectorMath.uid("gr")
            val guides = ArrayList<com.example.inkstudio.engine.touch.EditorGuide>(angles.size * 4)
            angles.forEachIndexed { idx, a ->
                guides += com.example.inkstudio.engine.touch.LogoGridMath.outlineGuides(
                    "$prefix-$idx", minX, minY, maxX - minX, maxY - minY, cx, cy, a
                )
            }
            updateActiveArtboard(recordHistory = true) {
                it.copy(guides = it.guides + guides, logoGrid = it.logoGrid.copy(visible = true, hidden = false))
            }
            _uiState.update { it.copy(gridError = null) }
            announce("${angles.size} guide ${if (angles.size == 1) "copy" else "copies"} added", undoable = true)
        } else {
            pushSnapshot()
            val copies = ArrayList<SceneNode>(angles.size * selected.size)
            for (a in angles) {
                for (n in selected) {
                    val ncx = n.x + n.width / 2f
                    val ncy = n.y + n.height / 2f
                    val (rx, ry) = com.example.inkstudio.engine.touch.LogoGridMath.rotatePoint(ncx, ncy, cx, cy, a)
                    val rot = ((n.rotation + a + 180f) % 360f + 360f) % 360f - 180f
                    copies += n.copy(
                        id = "rot-" + java.util.UUID.randomUUID().toString().replace("-", "").take(10),
                        name = n.name + " copy",
                        x = rx - n.width / 2f,
                        y = ry - n.height / 2f,
                        rotation = rot,
                        groupId = null
                    )
                }
            }
            _uiState.update {
                it.copy(
                    nodes = it.nodes + copies,
                    selectedIds = copies.map { c -> c.id },
                    gridError = null,
                    canUndo = true,
                    canRedo = false
                )
            }
            announce("${copies.size} rotation ${if (copies.size == 1) "copy" else "copies"} added", undoable = true)
        }
    }

    /**
     * Phase C follow-up: drags the construction circle's handle. The handle only
     * exists while the Grid card is open; guides are still never layer-picked.
     * The first move records one history step for the whole drag.
     */
    fun moveConstructionCircle(cx: Float, cy: Float, recordHistory: Boolean) {
        updateActiveArtboard(recordHistory = recordHistory) { a ->
            a.copy(
                logoGrid = a.logoGrid.copy(
                    circleCx = cx.coerceIn(0f, a.width),
                    circleCy = cy.coerceIn(0f, a.height)
                )
            )
        }
    }

    /** Centre of the selected shapes (union of their boxes); null when nothing is selected. */
    fun selectionCentre(): Pair<Float, Float>? {
        val s = _uiState.value
        val picked = s.nodes.filter { it.id in s.selectedIds }
        if (picked.isEmpty()) return null
        val left = picked.minOf { it.x }
        val top = picked.minOf { it.y }
        val right = picked.maxOf { it.x + it.width }
        val bottom = picked.maxOf { it.y + it.height }
        return ((left + right) / 2f) to ((top + bottom) / 2f)
    }

    /** Copies the selected shape's centre into the radial grid centre (also the rotation centre). */
    fun useShapeCentreForRadial() {
        val c = selectionCentre()
        if (c == null) {
            _uiState.update { it.copy(gridError = "Select a shape first") }
            return
        }
        setLogoGrid { it.copy(radialCx = c.first, radialCy = c.second) }
        _uiState.update { it.copy(gridError = null) }
    }

    /** Copies the selected shape's centre into the construction circle centre. */
    fun useShapeCentreForCircle() {
        val c = selectionCentre()
        if (c == null) {
            _uiState.update { it.copy(gridError = "Select a shape first") }
            return
        }
        setLogoGrid { it.copy(circleCx = c.first, circleCy = c.second) }
        _uiState.update { it.copy(gridError = null) }
    }

    // ---- Phase D: live round corners ------------------------------------------------

    /** Sets one corner's radius (or all four when the layer's link flag is on). */
    fun setCornerRadius(index: Int, value: Float, recordHistory: Boolean = true) {
        val s = _uiState.value
        val has = s.nodes.any { it.id in s.selectedIds && CornerMath.supportsCorners(it.type) }
        if (!has) return
        if (recordHistory) pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id in cur.selectedIds && CornerMath.supportsCorners(n.type)) {
                    val base = CornerMath.radiiOf(n)
                    val next = CornerMath.edit(base, index, value, n.cornerLink, n.width, n.height)
                    n.copy(cornerRadii = next.list, cornerRadius = next.list.maxOrNull() ?: 0f)
                } else n
            })
        }
    }

    /**
     * Phase H3: one radius for all four corners of every selected shape, in one undo step.
     * Works whatever the link flag says; the four corner values are all set to the clamped value.
     */
    fun setCornerAllCorners(value: Float, recordHistory: Boolean = true) {
        val s = _uiState.value
        val has = s.nodes.any { it.id in s.selectedIds && CornerMath.supportsCorners(it.type) }
        if (!has) return
        if (recordHistory) pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id in cur.selectedIds && CornerMath.supportsCorners(n.type)) {
                    val next = CornerMath.clampAll(CornerMath.Radii(value, value, value, value), n.width, n.height)
                    n.copy(cornerRadii = next.list, cornerRadius = next.tl)
                } else n
            })
        }
    }

    /** Link-all toggle for corner edits on the selected layers. Preference only: no undo step. */
    fun setCornerLink(linked: Boolean) {
        val s = _uiState.value
        if (s.nodes.none { it.id in s.selectedIds && CornerMath.supportsCorners(it.type) }) return
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id in cur.selectedIds && CornerMath.supportsCorners(n.type)) n.copy(cornerLink = linked) else n
            })
        }
    }

    /** Corner curve mode: "round" or "smooth". Preference only: no undo step. */
    fun setCornerMode(mode: String) {
        val m = if (mode == CornerMath.MODE_SMOOTH) CornerMath.MODE_SMOOTH else CornerMath.MODE_ROUND
        val s = _uiState.value
        if (s.nodes.none { it.id in s.selectedIds && CornerMath.supportsCorners(it.type) }) return
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id in cur.selectedIds && CornerMath.supportsCorners(n.type)) n.copy(cornerMode = m) else n
            })
        }
    }

    /** Which corner the slider and number pad edit while "link all" is off. */
    fun setCornerActiveIndex(index: Int) {
        _uiState.update { it.copy(cornerActiveIndex = index.coerceIn(0, 3)) }
    }

    // ---- Phase D: outline stroke ----------------------------------------------------

    fun setOutlineOptions(
        join: String? = null,
        cap: String? = null,
        removeStroke: Boolean? = null,
        keepOriginal: Boolean? = null
    ) {
        _uiState.update { cur ->
            cur.copy(
                outlineJoin = join ?: cur.outlineJoin,
                outlineCap = cap ?: cur.outlineCap,
                outlineRemoveStroke = removeStroke ?: cur.outlineRemoveStroke,
                outlineKeepOriginal = keepOriginal ?: cur.outlineKeepOriginal
            )
        }
    }

    /**
     * Outline stroke for one or many selected layers in one tap. Each stroked layer becomes
     * a filled PATH with the stroke colour, in the same stacking slot. One undo step for the
     * whole batch; the toast carries Undo. Layers with no stroke or a hairline stroke are left
     * alone and a clear message says why.
     */
    fun outlineSelection(
        join: String = _uiState.value.outlineJoin,
        cap: String = _uiState.value.outlineCap,
        removeStrokeAfter: Boolean = _uiState.value.outlineRemoveStroke,
        keepOriginal: Boolean = _uiState.value.outlineKeepOriginal
    ) {
        val s = _uiState.value
        val pickedIds = s.selectedIds.toSet()
        if (pickedIds.isEmpty() || s.nodes.none { it.id in pickedIds }) {
            announce("Select a shape with a stroke first")
            return
        }
        val newNodes = ArrayList<SceneNode>(s.nodes.size + 2)
        val newSelection = ArrayList<String>()
        var outlined = 0
        var skipped = 0
        var firstMessage: String? = null
        for (n in s.nodes) {
            if (n.id !in pickedIds) {
                newNodes.add(n)
                continue
            }
            val res = StrokeOutline.outline(n, join = join, cap = cap)
            if (!res.ok) {
                skipped++
                if (firstMessage == null) firstMessage = res.message
                newNodes.add(n)
                continue
            }
            outlined++
            val all = res.contours.flatten()
            val minX = all.minOf { it.x }
            val minY = all.minOf { it.y }
            val maxX = all.maxOf { it.x }
            val maxY = all.maxOf { it.y }
            val shifted = res.contours.map { c ->
                c.map { a ->
                    a.copy(
                        x = a.x - minX, y = a.y - minY,
                        inX = a.inX - minX, inY = a.inY - minY,
                        outX = a.outX - minX, outY = a.outY - minY
                    )
                }
            }
            val colour = if (!n.strokeHex.isBlank() && !n.strokeHex.equals("transparent", true)) n.strokeHex else n.fill.solidHex
            val outlineNode = n.copy(
                id = VectorMath.uid("outline"),
                name = "${n.name} outline",
                type = NodeType.PATH,
                x = n.x + minX,
                y = n.y + minY,
                width = max(1f, maxX - minX),
                height = max(1f, maxY - minY),
                fill = FillValue(colour),
                strokeHex = "transparent",
                strokeWidth = 0f,
                dashOn = 0f,
                dashOff = 0f,
                strokeAlign = "center",
                cornerRadii = null,
                cornerRadius = 0f,
                cornerLink = true,
                cornerMode = CornerMath.MODE_ROUND,
                anchors = shifted.first(),
                anchorsModified = true,
                extraContours = shifted.drop(1).ifEmpty { null },
                evenOddFill = res.evenOdd,
                closed = true,
                clip = null,
                text = null
            )
            when {
                keepOriginal -> {
                    newNodes.add(n)
                    newNodes.add(outlineNode)
                }
                removeStrokeAfter -> newNodes.add(outlineNode)
                else -> {
                    newNodes.add(n.copy(strokeWidth = 0f, strokeHex = "transparent"))
                    newNodes.add(outlineNode)
                }
            }
            newSelection.add(outlineNode.id)
        }
        if (outlined == 0) {
            announce(firstMessage ?: "Nothing to outline")
            return
        }
        pushSnapshot()
        _uiState.update { cur -> cur.copy(nodes = newNodes, selectedIds = newSelection) }
        val noun = if (outlined == 1) "stroke" else "strokes"
        if (skipped > 0 && firstMessage != null) {
            announce("$outlined $noun outlined · $skipped skipped: $firstMessage", undoable = true)
        } else {
            announce("$outlined $noun outlined", undoable = true)
        }
    }

    // ---- Phase E: offset path ---------------------------------------------------------

    private fun offsetNode(
        source: SceneNode,
        res: StrokeOutline.OffsetResult,
        id: String,
        name: String,
        preview: Boolean
    ): SceneNode {
        val all = res.contours.flatten()
        val minX = all.minOf { it.x }
        val minY = all.minOf { it.y }
        val maxX = all.maxOf { it.x }
        val maxY = all.maxOf { it.y }
        val shifted = res.contours.map { c ->
            c.map { a ->
                a.copy(
                    x = a.x - minX, y = a.y - minY,
                    inX = a.inX - minX, inY = a.inY - minY,
                    outX = a.outX - minX, outY = a.outY - minY
                )
            }
        }
        val coloured = !source.strokeHex.isBlank() && !source.strokeHex.equals("transparent", true)
        val raw = source.copy(
            id = id,
            name = name,
            type = NodeType.PATH,
            x = source.x + minX,
            y = source.y + minY,
            width = max(1f, maxX - minX),
            height = max(1f, maxY - minY),
            rotation = 0f,
            scaleX = 1f,
            scaleY = 1f,
            fill = source.fill,
            strokeHex = if (preview) "#FF4D1A" else if (coloured) source.strokeHex else "transparent",
            strokeWidth = if (preview) 1.5f else source.strokeWidth,
            dashOn = if (preview) 4f else 0f,
            dashOff = if (preview) 3f else 0f,
            cornerRadius = 0f,
            cornerRadii = null,
            cornerLink = true,
            cornerMode = CornerMath.MODE_ROUND,
            anchors = shifted.first(),
            anchorsModified = true,
            extraContours = shifted.drop(1).ifEmpty { null },
            evenOddFill = res.evenOdd,
            closed = true,
            clip = null,
            text = null,
            keyframes = emptyMap(),
            groupId = null
        )
        if (preview) return raw
        // Self-intersection cleanup through the boolean simplify path (union of the shape with itself).
        val simplified = VectorMath.performBooleanOp(listOf(raw, raw), BooleanOp.UNION)
        return if (simplified != null) {
            simplified.copy(
                id = id,
                name = name,
                fill = source.fill,
                strokeHex = raw.strokeHex,
                strokeWidth = raw.strokeWidth,
                strokeCap = source.strokeCap,
                strokeJoin = source.strokeJoin,
                strokeAlign = source.strokeAlign,
                dashOn = 0f,
                dashOff = 0f,
                cornerRadius = 0f,
                cornerRadii = null,
                cornerLink = true,
                cornerMode = CornerMath.MODE_ROUND,
                extraContours = null,
                evenOddFill = false,
                closed = true,
                keyframes = emptyMap(),
                groupId = null,
                artboardId = source.artboardId
            )
        } else raw
    }

    /** Signed delta for Offset (document units), clamped to -100..+200. */
    fun setOffsetDelta(value: Float) {
        _uiState.update { it.copy(offsetDelta = value.coerceIn(-100f, 200f)) }
        refreshOffsetPreview()
    }

    /** Offset join: "round" or "sharp" (miter). */
    fun setOffsetJoin(join: String) {
        val j = if (join == "sharp" || join == "miter") "sharp" else "round"
        _uiState.update { it.copy(offsetJoin = j) }
        refreshOffsetPreview()
    }

    /** Keeps the live Offset and Blend previews in step with the scene after an edit. */
    private fun refreshLivePreviews() {
        val s = _uiState.value
        if (s.offsetPreview != null) refreshOffsetPreview()
        if (s.blendPreview != null) refreshBlendPreview()
    }

    /** Recomputes the live offset preview for the single selected shape. */
    fun refreshOffsetPreview() {
        val s = _uiState.value
        val node = s.nodes.filter { it.id in s.selectedIds }.singleOrNull()
        if (node == null || node.type == NodeType.TEXT) {
            _uiState.update { it.copy(offsetPreview = null, offsetMessage = if (node?.type == NodeType.TEXT) "Outline text first" else "") }
            return
        }
        val res = StrokeOutline.offsetPath(node, s.offsetDelta, s.offsetJoin)
        val preview = if (res.ok) offsetNode(node, res, "offset_preview", "Offset preview", true) else null
        _uiState.update { it.copy(offsetPreview = preview, offsetMessage = res.message ?: "") }
    }

    /** Offset copy: adds the offset path as a new layer after the original. One undo step. */
    fun offsetMakeCopy() {
        val s = _uiState.value
        val node = s.nodes.filter { it.id in s.selectedIds }.singleOrNull()
        if (node == null) {
            announce("Select one shape to offset")
            return
        }
        val res = StrokeOutline.offsetPath(node, s.offsetDelta, s.offsetJoin)
        if (!res.ok) {
            announce(res.message ?: "Nothing to offset")
            return
        }
        pushSnapshot()
        val out = offsetNode(node, res, VectorMath.uid("offset"), "${node.name} offset ${fmtG(res.appliedDelta)}", false)
        val next = ArrayList<SceneNode>(s.nodes.size + 1)
        for (n in s.nodes) {
            next.add(n)
            if (n.id == node.id) next.add(out)
        }
        val msg = res.message
        _uiState.update { it.copy(nodes = next, selectedIds = listOf(out.id), offsetPreview = null, offsetMessage = msg ?: "") }
        announce(if (msg != null) "Offset copy · $msg" else "Offset copy made", undoable = true)
    }

    /** Offset replace: swaps the selected shape for its offset path in the same stacking slot. One undo step. */
    fun offsetReplace() {
        val s = _uiState.value
        val node = s.nodes.filter { it.id in s.selectedIds }.singleOrNull()
        if (node == null) {
            announce("Select one shape to offset")
            return
        }
        val res = StrokeOutline.offsetPath(node, s.offsetDelta, s.offsetJoin)
        if (!res.ok) {
            announce(res.message ?: "Nothing to offset")
            return
        }
        pushSnapshot()
        val out = offsetNode(node, res, VectorMath.uid("offset"), node.name, false)
        val next = s.nodes.map { if (it.id == node.id) out else it }
        val msg = res.message
        _uiState.update { it.copy(nodes = next, selectedIds = listOf(out.id), offsetPreview = null, offsetMessage = msg ?: "") }
        announce(if (msg != null) "Offset applied · $msg" else "Offset applied", undoable = true)
    }

    // ---- Phase E: blend ---------------------------------------------------------------

    private fun blendPair(): Pair<SceneNode, SceneNode>? {
        val s = _uiState.value
        val sel = s.nodes.filter { it.id in s.selectedIds }
        if (sel.size != 2) return null
        if (!BlendMath.supportsBlend(sel[0].type) || !BlendMath.supportsBlend(sel[1].type)) return null
        return sel[0] to sel[1]
    }

    /** Blend steps 1..100; refreshes the live preview. */
    fun setBlendSteps(steps: Int) {
        _uiState.update { it.copy(blendSteps = steps.coerceIn(1, BlendMath.MAX_STEPS)) }
        refreshBlendPreview()
    }

    /** Recomputes the live blend preview for exactly two selected closed shapes. */
    fun refreshBlendPreview() {
        val pair = blendPair()
        if (pair == null) {
            _uiState.update { it.copy(blendPreview = null) }
            return
        }
        val res = BlendMath.blend(pair.first, pair.second, _uiState.value.blendSteps)
        val preview = if (res.ok) res.nodes.map { it.copy(groupId = null) } else null
        _uiState.update { it.copy(blendPreview = preview) }
    }

    /** Blend: adds the N intermediate shapes as one group; both ends stay and join the group. One undo step. */
    fun blendSelection() {
        val s = _uiState.value
        val sel = s.nodes.filter { it.id in s.selectedIds }
        if (sel.size != 2) {
            announce("Select exactly two shapes to blend")
            return
        }
        val res = BlendMath.blend(sel[0], sel[1], s.blendSteps)
        if (!res.ok) {
            announce(res.message ?: "Can not blend these shapes")
            return
        }
        pushSnapshot()
        val gid = res.groupId!!
        val lastIdx = maxOf(s.nodes.indexOfFirst { it.id == sel[0].id }, s.nodes.indexOfFirst { it.id == sel[1].id })
        val grouped = s.nodes.map {
            if (it.id == sel[0].id || it.id == sel[1].id) it.copy(groupId = gid) else it
        }
        val next = ArrayList<SceneNode>(grouped.size + res.nodes.size)
        grouped.forEachIndexed { i, n ->
            next.add(n)
            if (i == lastIdx) next.addAll(res.nodes)
        }
        _uiState.update {
            it.copy(
                nodes = next,
                selectedIds = res.nodes.map { n -> n.id },
                blendPreview = null
            )
        }
        val noun = if (res.nodes.size == 1) "shape" else "shapes"
        announce("${res.nodes.size} $noun blended", undoable = true)
    }

    /** Use as animation: the same steps become MORPH keyframes on the start shape across the board duration. */
    fun blendAsAnimation() {
        val s = _uiState.value
        val sel = s.nodes.filter { it.id in s.selectedIds }
        if (sel.size != 2) {
            announce("Select exactly two shapes to blend")
            return
        }
        val dur = s.motion.durationMs
        val res = BlendMath.blend(sel[0], sel[1], s.blendSteps, durationMs = dur, animate = true)
        val anim = res.animationNode
        if (!res.ok || anim == null) {
            announce(res.message ?: "Can not blend these shapes")
            return
        }
        pushSnapshot()
        val next = s.nodes.map { if (it.id == sel[0].id) anim else it }
        _uiState.update { it.copy(nodes = next, selectedIds = listOf(anim.id), blendPreview = null) }
        announce("Blend as animation · ${s.blendSteps + 2} keyframes over $dur ms", undoable = true)
    }

    private fun fmtG(v: Float): String =
        if (abs(v - v.roundToInt()) < 0.05f) v.roundToInt().toString() else String.format(java.util.Locale.US, "%.1f", v)

    fun announce(msg: String, undoable: Boolean = false) {
        _uiState.update { it.copy(announcement = msg, announcementUndoable = undoable) }
        announcementJob?.cancel()
        announcementJob = viewModelScope.launch {
            delay(if (undoable) 5000L else 2400L)
            _uiState.update {
                if (it.announcement == msg) it.copy(announcement = "", announcementUndoable = false) else it
            }
        }
    }

    private fun editorSnapshotOf(s: StudioUiState): EditorSnapshot = EditorSnapshot(
        s.nodes, s.selectedIds, s.artboards, s.activeArtboardId, s.tokens,
        s.groups, s.pages, s.stories, s.paragraphStyles, s.characterStyles, s.groupStyles, s.layerStates
    )

    private fun historyResources(snap: EditorSnapshot): Map<String, String> = mapOf(
        "nodes" to Integer.toHexString(snap.nodes.hashCode()),
        "artboards" to Integer.toHexString(snap.artboards.hashCode()),
        "tokens" to Integer.toHexString(snap.tokens.hashCode()),
        "stories" to Integer.toHexString(snap.stories.hashCode()),
        "selection" to Integer.toHexString(snap.selectedIds.hashCode())
    )

    private fun restoreHistoryStep(step: HistoryStep<EditorSnapshot>, message: String) {
        val cur = _uiState.value
        val prev = step.snapshot
        _uiState.update {
            it.copy(
                nodes = keepCornerPrefs(prev.nodes, cur.nodes),
                selectedIds = prev.selectedIds,
                artboards = prev.artboards,
                activeArtboardId = prev.activeArtboardId,
                tokens = prev.tokens,
                groups = prev.groups,
                pages = PageModel.normalize(prev.artboards, prev.pages),
                stories = prev.stories,
                paragraphStyles = prev.paragraphStyles,
                characterStyles = prev.characterStyles,
                groupStyles = prev.groupStyles,
                layerStates = prev.layerStates,
                linkCandidate = null,
                canUndo = history.parentOfHead() != null,
                canRedo = history.newestChild(step.id) != null,
                editingTextNodeId = null
            )
        }
        // Undo and redo restore geometry, so a live Offset or Blend preview must be
        // rebuilt from the restored layers, or it shows the old position.
        refreshLivePreviews()
        if (message.isNotEmpty()) announce(message)
    }

    private fun pushSnapshot() {
        val s = _uiState.value
        // Undo-step boundary: close pending save hot ops into one interaction.
        BoardStore.endBoardInteraction(s.activeBoardId)
        ProjectStore.endProjectInteraction()
        val snap = editorSnapshotOf(s)
        val head = history.head()
        if (head == null || head.snapshot != snap) {
            history.append(snap, historyResources(snap))
        }
        _uiState.update { it.copy(canUndo = history.headId != null, canRedo = false) }
    }

    /** Number of live steps in the branchable history. */
    fun historyStepCount(): Int = history.size

    /** Live branch tips. A new edit after undo keeps the old branch as a tip. */
    fun historyTips(): Set<Int> = history.tips

    fun historySteps(): List<Int> = history.stepsInOrder().map { it.id }

    fun historyResourceHash(name: String): String? = history.resourceHash(name)

    /** Moves the head to a step as a preview. No step is committed. */
    fun previewHistoryStep(stepId: Int): Boolean {
        val step = history.step(stepId) ?: return false
        history.moveHead(stepId)
        restoreHistoryStep(step, "Preview step ${step.rev}")
        return true
    }

    fun removeHistoryStep(stepId: Int): Boolean = history.removeStep(stepId)

    fun restoreHistoryStep(stepId: Int): Boolean = history.restoreStep(stepId)

    /**
     * Phase D follow-up: link-all and Round/Smooth are preferences, not geometry. Undo and
     * redo restore geometry only, so a node keeps the corner preferences it has right now.
     */
    private fun keepCornerPrefs(restored: List<SceneNode>, current: List<SceneNode>): List<SceneNode> {
        if (restored.isEmpty() || current.isEmpty()) return restored
        val byId = current.associateBy { it.id }
        return restored.map { n ->
            val c = byId[n.id]
            if (c != null && (c.cornerLink != n.cornerLink || c.cornerMode != n.cornerMode)) {
                n.copy(cornerLink = c.cornerLink, cornerMode = c.cornerMode)
            } else n
        }
    }

    fun undo() {
        if (_uiState.value.repeatOpen) cancelRepeat()
        if (_uiState.value.spacingOpen) cancelSpacing()
        val cur = _uiState.value
        val head = history.head() ?: return
        BoardStore.endBoardInteraction(cur.activeBoardId)
        ProjectStore.endProjectInteraction()
        val curSnap = editorSnapshotOf(cur)
        if (head.snapshot != curSnap) {
            history.append(curSnap, historyResources(curSnap))
        }
        val target = history.parentOfHead() ?: return
        history.moveHead(target.id)
        restoreHistoryStep(target, "Undid change")
    }

    fun redo() {
        if (_uiState.value.repeatOpen) cancelRepeat()
        if (_uiState.value.spacingOpen) cancelSpacing()
        val cur = _uiState.value
        val head = history.head() ?: return
        val target = history.newestChild(head.id) ?: return
        BoardStore.endBoardInteraction(cur.activeBoardId)
        ProjectStore.endProjectInteraction()
        history.moveHead(target.id)
        restoreHistoryStep(target, "Redid change")
    }

    // --- Wheel Interactions (Strict Left/Right behavior) ---

    /**
     * Left Wheel (ASSETS):
     * - Double-tap MUST NOT exist.
     * - Single tap on any orb selects it and opens its Assets sheet (web parity).
     * - Single-tapping the orb whose sheet is open closes that sheet again.
     * - Snapping alone never auto-opens drawers; it only selects the orb.
     */
    fun selectLeftWheelAsset(asset: LeftWheelAsset, fromTap: Boolean) {
        val current = _uiState.value
        if (fromTap) {
            val nextSheet = if (current.activeSheet == asset.tab) null else asset.tab
            _uiState.update { it.copy(activeLeftAsset = asset, activeSheet = nextSheet) }
        } else {
            _uiState.update { it.copy(activeLeftAsset = asset) }
        }
    }

    /**
     * Right Wheel (TOOLS): Single-tap selects tool; Double-tap toggles sub-modes only (Select <-> Direct Select, Pen <-> Curvature Pen).
     */
    fun selectTool(tool: ToolId) {
        _uiState.update {
            it.copy(
                activeTool = tool,
                lastPrimarySelectTool = if (tool == ToolId.SELECT || tool == ToolId.DIRECT_SELECT) tool else it.lastPrimarySelectTool,
                lastPrimaryPenTool = if (tool == ToolId.PEN || tool == ToolId.CURVATURE_PEN) tool else it.lastPrimaryPenTool,
                editingTextNodeId = if (tool != ToolId.SELECT && tool != ToolId.TEXT) null else it.editingTextNodeId,
                // A tool change drops an unfinished pen path so the draft bar
                // cannot outlive Pen mode.
                penDraftAnchors = if (tool == ToolId.PEN || tool == ToolId.CURVATURE_PEN) it.penDraftAnchors else emptyList(),
                // Phase H1: an unfinished polygon lasso belongs to the Lasso tool only.
                lassoDraft = if (tool == ToolId.LASSO) it.lassoDraft else emptyList()
            )
        }
    }

    fun doubleTapRightWheelSlot(slotIndex: Int) {
        val cur = _uiState.value
        when (slotIndex) {
            0 -> {
                val next = if (cur.activeTool == ToolId.DIRECT_SELECT) ToolId.SELECT else ToolId.DIRECT_SELECT
                selectTool(next)
                announce(next.label)
            }
            1 -> {
                val next = if (cur.activeTool == ToolId.CURVATURE_PEN) ToolId.PEN else ToolId.CURVATURE_PEN
                selectTool(next)
                announce(next.label)
            }
        }
    }

    fun openSheet(tab: SheetTab?) {
        _uiState.update {
            val openPercent = if (tab != null && it.activeSheet == null) {
                SheetMetrics.openPercent(it.sheetTabPercents[tab])
            } else {
                it.sheetHeightPercent
            }
            it.copy(
                activeSheet = tab,
                focusArtboardName = false,
                sheetHeightPercent = openPercent,
                atomInlineEdit = if (tab != null) null else it.atomInlineEdit
            )
        }
    }

    /** Opens the Frame tab from the phone title, tag chip, or bottom bar. */
    fun openFramePicker(focusName: Boolean = false) {
        _uiState.update {
            it.copy(
                activeSheet = SheetTab.FRAME,
                focusArtboardName = focusName,
                sheetHeightPercent = if (it.activeSheet == null) {
                    SheetMetrics.openPercent(it.sheetTabPercents[SheetTab.FRAME])
                } else {
                    it.sheetHeightPercent
                },
                atomInlineEdit = null
            )
        }
    }

    fun clearFrameNameFocus() {
        _uiState.update { it.copy(focusArtboardName = false) }
    }

    /** Renames the active board only; pushes one undo snapshot for a valid change. */
    fun renameArtboard(rawName: String) {
        val name = rawName.trim().take(60)
        val current = _uiState.value.artboard
        if (name.isEmpty() || name == current.name) return
        pushSnapshot()
        updateActiveArtboard(recordHistory = false) { it.copy(name = name) }
        announce("Renamed board to $name", undoable = true)
    }

    /** Keeps the last four picked device frames, newest first and without repeats. */
    private fun rememberDevice(deviceId: String) {
        if (deviceId.isBlank()) return
        _uiState.update { s ->
            s.copy(recentDeviceIds = (listOf(deviceId) + s.recentDeviceIds.filterNot { it == deviceId }).take(4))
        }
    }

    fun setSheetHeightPercent(percent: Float) {
        val next = percent.coerceIn(24f, 92f)
        _uiState.update { s ->
            val tab = s.activeSheet
            s.copy(
                sheetHeightPercent = next,
                sheetTabPercents = if (tab != null) s.sheetTabPercents + (tab to next) else s.sheetTabPercents
            )
        }
    }

    /**
     * Closing pass (item 19): while a sheet is open, keep the single selected node and its
     * corner dots inside the band of board that stays visible above the sheet. [sheetTopDp]
     * is the sheet top in screen dp, measured by the sheet overlay.
     */
    fun revealSelectionAboveSheet(sheetTopDp: Float) {
        val s = _uiState.value
        if (s.activeSheet == null) return
        val id = s.selectedIds.singleOrNull() ?: return
        val node = s.nodes.firstOrNull { it.id == id } ?: return
        if (node.artboardId.isNotBlank() && node.artboardId != s.activeArtboardId) return
        val visibleBottom = (sheetTopDp - s.canvasOriginY).coerceIn(0f, s.canvasHeightDp)
        val vp = viewportRevealingNode(
            node = node,
            board = s.artboard,
            viewport = s.viewport,
            canvasW = s.canvasWidthDp,
            canvasH = s.canvasHeightDp,
            visibleBottom = visibleBottom
        ) ?: return
        _uiState.update { it.copy(viewport = vp) }
    }

    /**
     * Re-fits the board after a rotation or window resize. The first call is the
     * cold start: that one is handled by the load path so the old default viewport
     * never flashes. Later calls wait for the new measured canvas box.
     */
    fun refitForConfiguration(orientation: Int, widthDp: Int) {
        val signature = "$orientation:$widthDp"
        if (signature == lastRefitSignature) return
        val first = lastRefitSignature.isEmpty()
        lastRefitSignature = signature
        if (!first) pendingFit = true
    }

    private fun sanitizeViewport(vp: CanvasViewport?): CanvasViewport? {
        if (vp == null) return null
        if (!vp.zoom.isFinite() || vp.zoom <= 0.01f) return null
        if (!vp.panX.isFinite() || !vp.panY.isFinite() || !vp.rotation.isFinite()) return null
        return vp
    }

    private fun applyPendingFitIfReady() {
        if (!pendingFit || !boardLoaded || !canvasMeasured) return
        pendingFit = false
        fitBoard(announce = false)
    }

    /**
     * Phase G1: a single-page document fits its page exactly as before. With more pages the
     * fit leaves a peek of the neighbour page on each existing side, so neighbours show at
     * low detail beside the current page.
     */
    private fun fitTargetFor(s: StudioUiState): Artboard {
        val ab = s.artboard
        if (s.pages.size <= 1) return ab
        val idx = PageModel.indexOf(s.pages, ab.id)
        if (idx < 0) return ab
        // A peek of a neighbour on both sides keeps the page centred and the neighbours visible
        // (the first page has no left neighbour and the last page has no right neighbour).
        val peek = ab.width * 0.24f
        return ab.copy(x = ab.x - peek, width = ab.width + peek * 2f)
    }

    fun toggleSheet(tab: SheetTab) {
        _uiState.update {
            val next = if (it.activeSheet == tab) null else tab
            it.copy(
                activeSheet = next,
                sheetHeightPercent = if (next != null && it.activeSheet == null) {
                    SheetMetrics.openPercent(it.sheetTabPercents[next])
                } else {
                    it.sheetHeightPercent
                }
            )
        }
    }

    // --- Canvas & Nodes ---

    fun setViewport(viewport: CanvasViewport) {
        viewportJob?.cancel()
        viewportJob = null
        pendingFit = false
        _uiState.update { it.copy(viewport = viewport, viewportReady = true) }
    }

    /** Animates the viewport with geometric zoom and a derived pan weight. */
    fun animateViewportTo(target: CanvasViewport, durationMs: Long = 220L) {
        val from = _uiState.value.viewport
        viewportJob?.cancel()
        pendingFit = false
        if (durationMs <= 0L || com.example.inkstudio.engine.ViewportAnimation.same(from, target)) {
            viewportJob = null
            _uiState.update { it.copy(viewport = target, viewportReady = true) }
            return
        }
        viewportJob = viewModelScope.launch {
            val frames = (durationMs / 16L).coerceAtLeast(1L).toInt()
            for (i in 1..frames) {
                delay(16L)
                val t = i.toFloat() / frames
                _uiState.update {
                    it.copy(viewport = com.example.inkstudio.engine.ViewportAnimation.interpolate(from, target, t))
                }
            }
            _uiState.update { it.copy(viewport = target, viewportReady = true) }
            viewportJob = null
        }
    }

    fun zoomBy(factor: Float) {
        val next = _uiState.value.viewport.let {
            it.copy(zoom = CanvasViewportMath.clampZoom(it.zoom * factor))
        }
        setViewport(next)
    }

    /** Web App.tsx handleZoomToFit: fit the active board with the web formula. */
    fun fitBoard(announce: Boolean = false) {
        // Fit to the measured canvas box, not the full display: full-screen metrics
        // include the status bar and top bar and pushed the board under the chrome.
        val s = _uiState.value
        val vp = CanvasViewportMath.fitBoard(
            s.canvasWidthDp,
            s.canvasHeightDp,
            fitTargetFor(s)
        )
        if (announce) animateViewportTo(vp) else setViewport(vp)
        if (announce) announce("Zoomed to fit board")
    }

    /** Web App.tsx handleZoomToSelection; falls back to fit when nothing is selected. */
    fun zoomToFitOrSelection() {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.isEmpty()) {
            fitBoard(announce = true)
            return
        }
        val vp = CanvasViewportMath.zoomToSelection(
            s.canvasWidthDp,
            s.canvasHeightDp,
            s.artboard,
            s.nodes,
            s.selectedIds
        )
        animateViewportTo(vp)
        announce("Zoomed to selection")
    }

    fun setGridMode(mode: GridMode) {
        _uiState.update { it.copy(gridMode = mode) }
        persistSettings()
    }
    fun setGridSize(v: Float) {
        val next = v.coerceIn(1f, 256f)
        _uiState.update { it.copy(gridSize = next) }
        persistSettings()
    }
    fun setDefaultBoardPresetId(presetId: String) {
        _uiState.update { it.copy(defaultBoardPresetId = presetId) }
        persistSettings()
    }
    fun setExportIncludeCropMarks(include: Boolean) {
        _uiState.update { it.copy(exportIncludeCropMarks = include) }
        persistSettings()
    }
    /** Change the saved main or preview output block. The scene autosaves it. */
    fun updateSceneOutputs(updater: (com.example.inkstudio.model.SceneOutputs) -> com.example.inkstudio.model.SceneOutputs) {
        _uiState.update { s -> s.copy(outputs = updater(s.outputs).sanitized()) }
    }
    fun setExportBackgroundMode(mode: String) {
        _uiState.update { it.copy(exportBackgroundMode = mode) }
        persistSettings()
    }
    fun setSnapToGrid(v: Boolean) {
        _uiState.update { it.copy(snapToGrid = v) }
        persistSettings()
    }
    fun setSnapToPixel(v: Boolean) {
        _uiState.update { it.copy(snapToPixel = v) }
        persistSettings()
    }
    fun setSmartGuidesEnabled(v: Boolean) {
        _uiState.update { it.copy(smartGuidesEnabled = v) }
        persistSettings()
    }
    fun setHapticsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(hapticsEnabled = enabled) }
        persistSettings()
    }
    fun setColorBlindMode(enabled: Boolean) {
        _uiState.update { it.copy(colorBlindMode = enabled) }
        persistSettings()
    }
    fun setReduceMotion(enabled: Boolean) {
        _uiState.update { it.copy(reduceMotion = enabled) }
        persistSettings()
    }
    fun setHighContrast(enabled: Boolean) {
        _uiState.update { it.copy(highContrast = enabled) }
        persistSettings()
    }
    fun setSnapThreshold(v: Float) {
        _uiState.update { it.copy(snapThreshold = v.coerceIn(1f, 32f)) }
        persistSettings()
    }
    fun setGridOpacity(v: Float) {
        val next = v.coerceIn(0f, 1f)
        _uiState.update { s ->
            val mode = if (next > 0.02f && s.gridMode == GridMode.NONE) GridMode.DOTS else s.gridMode
            s.copy(gridOpacity = next, gridMode = mode)
        }
        persistSettings()
    }

    fun updateActiveArtboard(recordHistory: Boolean = true, updater: (Artboard) -> Artboard) {
        val cur = _uiState.value
        if (cur.artboards.none { it.id == cur.activeArtboardId }) return
        if (recordHistory) pushSnapshot()
        _uiState.update { s ->
            s.copy(artboards = s.artboards.map { if (it.id == s.activeArtboardId) updater(it) else it })
        }
    }
    fun setPolygonSides(sides: Int) = _uiState.update { it.copy(polygonSides = sides.coerceIn(3, 24)) }
    fun setLiveGuides(guides: List<SmartGuide>) = _uiState.update { it.copy(liveGuides = guides) }

    fun addPinnedGuide(isVertical: Boolean) {
        val board = _uiState.value.artboard
        val pos = if (isVertical) (board.width / 2f) else (board.height / 2f)
        val guide = com.example.inkstudio.model.PinnedGuide(
            id = VectorMath.uid("gd"),
            isVertical = isVertical,
            position = pos.coerceAtLeast(0f)
        )
        updateActiveArtboard(recordHistory = true) { it.copy(pinnedGuides = it.pinnedGuides + guide) }
        announce(if (isVertical) "Added vertical guide — drag handle to move" else "Added horizontal guide — drag handle to move")
    }

    fun movePinnedGuide(guideId: String, localPosition: Float, recordHistory: Boolean = false) {
        val board = _uiState.value.artboard
        val maxPos = board.let { g ->
            val target = g.pinnedGuides.firstOrNull { it.id == guideId } ?: return
            if (target.isVertical) g.width else g.height
        }
        val clamped = localPosition.coerceIn(0f, maxPos.coerceAtLeast(1f))
        updateActiveArtboard(recordHistory = recordHistory) { ab ->
            ab.copy(
                pinnedGuides = ab.pinnedGuides.map { pg ->
                    if (pg.id == guideId) pg.copy(position = clamped) else pg
                }
            )
        }
    }

    fun removePinnedGuide(guideId: String) {
        updateActiveArtboard(recordHistory = true) { ab ->
            ab.copy(pinnedGuides = ab.pinnedGuides.filterNot { it.id == guideId })
        }
        announce("Removed guide")
    }

    fun clearPinnedGuides() {
        val board = _uiState.value.artboard
        if (board.pinnedGuides.isEmpty()) return
        updateActiveArtboard(recordHistory = true) { it.copy(pinnedGuides = emptyList()) }
        announce("Cleared all guides")
    }

    // ---- Parametric layout grids (columns, modular, baseline) ----

    fun activeLayoutGrid(s: StudioUiState = _uiState.value): LayoutGrid? =
        s.artboard.layoutGrids.firstOrNull { it.id == s.activeLayoutGridId }
            ?: s.artboard.layoutGrids.firstOrNull()

    fun selectLayoutGrid(id: String?) {
        _uiState.update { it.copy(activeLayoutGridId = id) }
    }

    fun addLayoutGrid(type: LayoutGridType) {
        val cur = _uiState.value
        if (cur.artboard.layoutGrids.size >= 4) {
            announce("At most 4 layout grids per artboard")
            return
        }
        val grid = (cur.layoutGridDefaults ?: LayoutGrid()).copy(
            id = VectorMath.uid("lg"),
            type = type,
            visible = true
        )
        updateActiveArtboard(recordHistory = true) { it.copy(layoutGrids = it.layoutGrids + grid) }
        _uiState.update { it.copy(activeLayoutGridId = grid.id) }
        persistSettings()
        announce("Added ${type.label} grid")
    }

    fun updateLayoutGrid(recordHistory: Boolean = false, updater: (LayoutGrid) -> LayoutGrid) {
        val cur = _uiState.value
        val target = activeLayoutGrid(cur) ?: return
        updateActiveArtboard(recordHistory = recordHistory) { ab ->
            ab.copy(layoutGrids = ab.layoutGrids.map { g ->
                if (g.id == target.id) updater(g).copy(id = g.id) else g
            })
        }
        persistSettings()
    }

    /** Applies a grid library preset to the active grid; adds a grid when the artboard has none. */
    fun applyLayoutGridPreset(preset: LayoutGridMath.Preset) {
        val cur = _uiState.value
        val existing = activeLayoutGrid(cur)
        if (existing != null) {
            updateActiveArtboard(recordHistory = true) { ab ->
                ab.copy(layoutGrids = ab.layoutGrids.map { g ->
                    if (g.id == existing.id) LayoutGridMath.applyPreset(g, preset) else g
                })
            }
        } else {
            if (cur.artboard.layoutGrids.size >= 4) {
                announce("At most 4 layout grids per artboard")
                return
            }
            val grid = LayoutGridMath.applyPreset(null, preset).copy(id = VectorMath.uid("lg"))
            updateActiveArtboard(recordHistory = true) { it.copy(layoutGrids = it.layoutGrids + grid) }
            _uiState.update { it.copy(activeLayoutGridId = grid.id) }
        }
        persistSettings()
        announce("Layout grid · ${preset.name}")
    }

    fun setLayoutGridVisible(id: String, visible: Boolean) {
        updateActiveArtboard(recordHistory = true) { ab ->
            ab.copy(layoutGrids = ab.layoutGrids.map { if (it.id == id) it.copy(visible = visible) else it })
        }
        persistSettings()
    }

    fun removeLayoutGrid(id: String? = null) {
        val cur = _uiState.value
        val targetId = id ?: activeLayoutGrid(cur)?.id ?: return
        if (cur.artboard.layoutGrids.none { it.id == targetId }) return
        updateActiveArtboard(recordHistory = true) { ab ->
            ab.copy(layoutGrids = ab.layoutGrids.filterNot { it.id == targetId })
        }
        _uiState.update { s ->
            s.copy(activeLayoutGridId = s.artboard.layoutGrids.firstOrNull { it.id != targetId }?.id)
        }
        persistSettings()
        announce("Removed layout grid")
    }

    /** Turns the lines of all visible layout grids into draggable pinned guides. */
    fun createGuidesFromLayoutGrids() {
        val cur = _uiState.value
        val board = cur.artboard
        val lines = LayoutGridMath.guideLines(board.width, board.height, board.layoutGrids)
        if (lines.isEmpty()) {
            announce("No visible layout grid to convert")
            return
        }
        val merged = board.pinnedGuides.toMutableList()
        var added = 0
        for (line in lines) {
            val dup = merged.any { it.isVertical == line.isVertical && abs(it.position - line.position) <= 0.5f }
            if (dup) continue
            val pos = line.position.coerceIn(0f, if (line.isVertical) board.width else board.height)
            merged.add(PinnedGuide(id = VectorMath.uid("gd"), isVertical = line.isVertical, position = pos))
            added++
        }
        if (added == 0) {
            announce("Guides already match the layout grid")
            return
        }
        updateActiveArtboard(recordHistory = true) { it.copy(pinnedGuides = merged) }
        announce("Created $added ${if (added == 1) "guide" else "guides"} from layout grid")
    }

    fun recordRecentColor(hex: String) {
        val norm = com.example.inkstudio.engine.LayoutMath.normalizeHex6(hex) ?: return
        _uiState.update { s ->
            val next = (listOf(norm) + s.recentColors.filterNot { it.equals(norm, ignoreCase = true) }).take(12)
            s.copy(recentColors = next)
        }
        persistSettings()
    }

    /** Applies a preset size/name/tags to the active artboard. It does not add a board. */
    fun setArtboard(preset: Artboard) {
        val current = _uiState.value
        val idx = current.artboards.indexOfFirst { it.id == current.activeArtboardId }
        if (idx < 0) return
        pushSnapshot()
        val next = current.artboards.toMutableList()
        val cur = next[idx]
        val frame = DeviceFrames.find(preset.device)
        next[idx] = cur.copy(
            name = preset.name,
            width = frame?.screenWidth ?: preset.width,
            height = frame?.screenHeight ?: preset.height,
            backgroundHex = preset.backgroundHex,
            group = preset.group,
            tags = preset.tags,
            device = frame?.id ?: "",
            deviceFinish = ""
        )
        _uiState.update { it.copy(artboards = next, pages = PageModel.normalize(next, it.pages)) }
        if (frame != null) rememberDevice(frame.id)
        // A device preset changes the board size and adds a frame around it;
        // refit so the whole mockup stays visible right away.
        fitBoard(announce = false)
        announce("${preset.name} · ${preset.group}", undoable = true)
    }

    /** Puts a device frame around the active artboard, or removes it when the id is blank. */
    fun setDevice(deviceId: String) {
        val frame = DeviceFrames.find(deviceId)
        updateActiveArtboard { ab ->
            if (frame != null) {
                // A device artboard always takes the model's real screen size,
                // and its name, group and tags match the model's preset.
                val preset = KitsRepository.devicePresetFor(frame.id)
                ab.copy(
                    name = preset?.name ?: frame.name,
                    group = preset?.group ?: ab.group,
                    tags = preset?.tags ?: ab.tags,
                    device = frame.id,
                    width = frame.screenWidth,
                    height = frame.screenHeight,
                    deviceFinish = ab.deviceFinish
                )
            } else {
                ab.copy(device = "", deviceFinish = "")
            }
        }
        if (frame != null) rememberDevice(frame.id)
        fitBoard(announce = false)
        announce(if (frame != null) "Frame: ${frame.name}" else "Frame removed", undoable = true)
    }

    /** Changes the metal colour of the active device frame; blank returns to the model colour. */
    fun setDeviceFinish(finishId: String) {
        val finish = DeviceFrames.FINISHES.firstOrNull { it.id == finishId }
        updateActiveArtboard { ab ->
            ab.copy(deviceFinish = if (ab.device.isBlank()) "" else finish?.id ?: "")
        }
        announce(if (finish != null) "Frame colour: ${finish.name}" else "Frame colour: model default", undoable = true)
    }

    /** Adds a preset board to the right of the last board and makes it active. */
    fun addArtboard(preset: Artboard) {
        pushSnapshot()
        _uiState.update { s ->
            val next = ArtboardScene.add(s.artboards, preset, VectorMath.uid("ab"))
            val added = next.last()
            s.copy(
                artboards = next,
                pages = PageModel.normalize(next, s.pages),
                activeArtboardId = added.id,
                selectedIds = emptyList(),
                editingTextNodeId = null
            )
        }
        fitBoard(announce = false)
        announce("Added ${preset.name} artboard")
    }

    /** Deletes a board and its layers. The last board cannot be deleted. */
    fun deleteArtboard(id: String) {
        val s = _uiState.value
        if (!ArtboardScene.canDelete(s.artboards)) {
            announce("Keep at least one artboard")
            return
        }
        val target = s.artboards.find { it.id == id } ?: return
        val idx = s.artboards.indexOfFirst { it.id == id }
        pushSnapshot()
        _uiState.update { cur ->
            val left = ArtboardScene.delete(cur.artboards, id)
            val nextActive = if (cur.activeArtboardId == id) {
                left.getOrNull(idx.coerceAtMost(left.lastIndex))?.id ?: left.first().id
            } else cur.activeArtboardId
            val remaining = cur.nodes.filterNot { it.artboardId == id }
            cur.copy(
                artboards = left,
                pages = PageModel.normalize(left, cur.pages),
                activeArtboardId = nextActive,
                nodes = remaining,
                groups = LayerTree.pruneGroups(cur.groups, remaining),
                selectedIds = emptyList(),
                editingTextNodeId = null
            )
        }
        announce("Deleted ${target.name} and its layers")
    }

    /** Switches the active board without changing the scene. */
    fun selectArtboard(id: String) {
        if (_uiState.value.artboards.none { it.id == id }) return
        _uiState.update { it.copy(activeArtboardId = id, selectedIds = emptyList(), editingTextNodeId = null) }
    }

    // ---- Phase G1: pages ----------------------------------------------------------------

    /** Opens or closes the page sheet (thumbnails and page actions). */
    fun setPageSheetOpen(open: Boolean) {
        _uiState.update { it.copy(pageSheetOpen = open) }
    }

    fun togglePageSheet() {
        _uiState.update { it.copy(pageSheetOpen = !it.pageSheetOpen) }
    }

    /** Index of the active page (0-based), or 0 when the list is empty. */
    fun activePageIndex(): Int = PageModel.indexOf(_uiState.value.pages, _uiState.value.activeArtboardId).coerceAtLeast(0)

    /** Switches to page [index], clears the selection and refits. Out of range does nothing. */
    fun goToPage(index: Int) {
        val s = _uiState.value
        val target = s.pages.getOrNull(index) ?: return
        if (target.id == s.activeArtboardId) return
        _uiState.update { it.copy(activeArtboardId = target.id, selectedIds = emptyList(), editingTextNodeId = null, activeSheet = null) }
        fitBoard(announce = false)
        announce("Page ${index + 1} of ${s.pages.size}")
    }

    fun previousPage() {
        goToPage(activePageIndex() - 1)
    }

    fun nextPage() {
        goToPage(activePageIndex() + 1)
    }

    /** Adds a page of the same size as the current one at the end of the document. One undo step. */
    /**
     * Page size editor: sets the width and height of one page (the active page from the page
     * sheet). Other pages keep their size; the pages re-lay left to right and one undo puts
     * the old size and layout back.
     */
    fun updatePageSize(pageId: String, width: Float, height: Float) {
        val s = _uiState.value
        val ab = s.artboards.firstOrNull { it.id == pageId } ?: return
        val w = width.coerceIn(PageModel.MIN_SIZE, PageModel.MAX_SIZE)
        val h = height.coerceIn(PageModel.MIN_SIZE, PageModel.MAX_SIZE)
        if (ab.width == w && ab.height == h) return
        pushSnapshot()
        val boards = PageModel.layOut(s.artboards.map { if (it.id == pageId) it.copy(width = w, height = h) else it })
        val pages = PageModel.normalize(boards, PageModel.normalize(s.artboards, s.pages))
        _uiState.update { it.copy(artboards = boards, pages = pages) }
        if (pageId == s.activeArtboardId) fitBoard(announce = false)
        announce("Page size ${Math.round(w)} × ${Math.round(h)}")
    }

    // ---------------- Phase G3: named paragraph and character styles ----------------

    /** The selected text frame (or plain text layer), when exactly one is selected. */
    private fun selectedTextNode(s: StudioUiState): SceneNode? =
        s.nodes.firstOrNull { it.id in s.selectedIds && it.type == NodeType.TEXT }

    private fun styleUid(prefix: String): String =
        prefix + java.util.UUID.randomUUID().toString().replace("-", "").take(8)

    private fun nextStyleName(base: String, taken: List<String>): String {
        val used = taken.toSet()
        var n = 1
        while ("$base $n" in used) n++
        return "$base $n"
    }

    private fun nodeWithParagraphStyle(n: SceneNode, style: ParagraphStyle): SceneNode = n.copy(
        paragraphStyleId = style.id,
        fontFamily = style.fontFamily,
        fontWeight = style.fontWeight,
        fontSize = style.fontSize,
        lineHeightMultiplier = style.lineHeight,
        letterSpacingEm = style.letterSpacingEm,
        textAlign = style.align,
        textColorHex = style.colorHex,
        spaceBefore = style.spaceBefore,
        spaceAfter = style.spaceAfter
    )

    private fun nodeWithCharacterStyle(n: SceneNode, style: CharacterStyle): SceneNode = n.copy(
        characterStyleId = style.id,
        fontFamily = style.fontFamily,
        fontWeight = style.fontWeight,
        fontSize = style.fontSize,
        letterSpacingEm = style.letterSpacingEm,
        textTransform = style.textTransform,
        textColorHex = style.colorHex
    )

    private fun paragraphWithChoice(
        n: SceneNode,
        newStyle: ParagraphStyle,
        s: StudioUiState,
        choice: com.example.inkstudio.engine.StyleOverrideChoice
    ): SceneNode {
        val oldRaw = n.paragraphStyleId?.let { id -> s.paragraphStyles.firstOrNull { it.id == id } }
        val oldResolved = oldRaw?.let { com.example.inkstudio.engine.TextStyleOps.resolveParagraph(it, s.paragraphStyles) }
        var updated = nodeWithParagraphStyle(n, newStyle)
        if (choice == com.example.inkstudio.engine.StyleOverrideChoice.KEEP_LOCAL_AND_CHARACTER && oldResolved != null) {
            // Fields that differ from the old style are local edits; keep them.
            updated = updated.copy(
                fontFamily = if (n.fontFamily != oldResolved.fontFamily) n.fontFamily else updated.fontFamily,
                fontWeight = if (n.fontWeight != oldResolved.fontWeight) n.fontWeight else updated.fontWeight,
                fontSize = if (n.fontSize != oldResolved.fontSize) n.fontSize else updated.fontSize,
                lineHeightMultiplier = if (n.lineHeightMultiplier != oldResolved.lineHeight) n.lineHeightMultiplier else updated.lineHeightMultiplier,
                letterSpacingEm = if (n.letterSpacingEm != oldResolved.letterSpacingEm) n.letterSpacingEm else updated.letterSpacingEm,
                textAlign = if (n.textAlign != oldResolved.align) n.textAlign else updated.textAlign,
                textColorHex = if (n.textColorHex != oldResolved.colorHex) n.textColorHex else updated.textColorHex,
                spaceBefore = if (n.spaceBefore != oldResolved.spaceBefore) n.spaceBefore else updated.spaceBefore,
                spaceAfter = if (n.spaceAfter != oldResolved.spaceAfter) n.spaceAfter else updated.spaceAfter
            )
        }
        val char = if (choice != com.example.inkstudio.engine.StyleOverrideChoice.DROP_ALL) {
            n.characterStyleId?.let { id -> s.characterStyles.firstOrNull { it.id == id } }
                ?.let { com.example.inkstudio.engine.TextStyleOps.resolveCharacter(it, s.characterStyles) }
        } else null
        if (char != null) {
            updated = nodeWithCharacterStyle(updated, char)
        } else if (choice == com.example.inkstudio.engine.StyleOverrideChoice.DROP_ALL) {
            updated = updated.copy(characterStyleId = null, textTransform = "none")
        }
        return updated
    }

    /** New from selection: makes a paragraph style from the selected frame's settings and applies it. */
    fun newParagraphStyleFromSelection(): ParagraphStyle? {
        val s = _uiState.value
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return null }
        pushSnapshot()
        val style = ParagraphStyle(
            id = styleUid("ps_"),
            name = nextStyleName("Paragraph", s.paragraphStyles.map { it.name }),
            fontFamily = n.fontFamily,
            fontWeight = n.fontWeight,
            fontSize = n.fontSize,
            lineHeight = n.lineHeightMultiplier,
            letterSpacingEm = n.letterSpacingEm,
            align = n.textAlign,
            colorHex = n.textColorHex ?: n.fill.solidHex,
            spaceBefore = n.spaceBefore,
            spaceAfter = n.spaceAfter
        )
        val updated = nodeWithParagraphStyle(n, style)
        _uiState.update { st ->
            st.copy(
                paragraphStyles = st.paragraphStyles + style,
                nodes = st.nodes.map { if (it.id == updated.id) updated else it }
            )
        }
        announce("Made paragraph style ${style.name}")
        return style
    }

    /** New from selection: makes a character style from the selected frame's text settings and applies it. */
    fun newCharacterStyleFromSelection(): CharacterStyle? {
        val s = _uiState.value
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return null }
        pushSnapshot()
        val style = CharacterStyle(
            id = styleUid("cs_"),
            name = nextStyleName("Character", s.characterStyles.map { it.name }),
            fontFamily = n.fontFamily,
            fontWeight = n.fontWeight,
            fontSize = n.fontSize,
            letterSpacingEm = n.letterSpacingEm,
            textTransform = n.textTransform,
            colorHex = n.textColorHex ?: n.fill.solidHex
        )
        val updated = nodeWithCharacterStyle(n, style)
        _uiState.update { st ->
            st.copy(
                characterStyles = st.characterStyles + style,
                nodes = st.nodes.map { if (it.id == updated.id) updated else it }
            )
        }
        announce("Made character style ${style.name}")
        return style
    }

    /** Applies a resolved paragraph style with the chosen local and character override policy. */
    fun applyParagraphStyle(
        styleId: String,
        choice: com.example.inkstudio.engine.StyleOverrideChoice = com.example.inkstudio.engine.StyleOverrideChoice.KEEP_LOCAL_AND_CHARACTER
    ) {
        val s = _uiState.value
        val raw = s.paragraphStyles.firstOrNull { it.id == styleId } ?: return
        val style = com.example.inkstudio.engine.TextStyleOps.resolveParagraph(raw, s.paragraphStyles)
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return }
        pushSnapshot()
        val updated = paragraphWithChoice(n, style, s, choice)
        _uiState.update { st -> st.copy(nodes = st.nodes.map { if (it.id == updated.id) updated else it }) }
        announce("Applied ${style.name} (${choice.label})")
    }

    /** Applies a character style to the selected frame's text. One undo step. */
    fun applyCharacterStyle(styleId: String) {
        val s = _uiState.value
        val raw = s.characterStyles.firstOrNull { it.id == styleId } ?: return
        val style = com.example.inkstudio.engine.TextStyleOps.resolveCharacter(raw, s.characterStyles)
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return }
        pushSnapshot()
        val updated = nodeWithCharacterStyle(n, style)
        _uiState.update { st -> st.copy(nodes = st.nodes.map { if (it.id == updated.id) updated else it }) }
        announce("Applied ${style.name}")
    }

    /** Makes a new paragraph style based on an existing one; no fields are overridden yet. */
    fun deriveParagraphStyleFrom(sourceId: String): ParagraphStyle? {
        val s = _uiState.value
        val source = s.paragraphStyles.firstOrNull { it.id == sourceId } ?: return null
        pushSnapshot()
        val style = source.copy(
            id = styleUid("ps_"),
            name = nextStyleName("${source.name} copy", s.paragraphStyles.map { it.name }),
            basedOnId = source.id,
            overrides = emptySet()
        )
        _uiState.update { st -> st.copy(paragraphStyles = st.paragraphStyles + style) }
        announce("Made ${style.name} based on ${source.name}")
        return style
    }

    /** Makes a group style from the selected frame's current paragraph and character styles. */
    fun newGroupStyleFromSelection(): com.example.inkstudio.model.GroupStyle? {
        val s = _uiState.value
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return null }
        if (n.paragraphStyleId == null && n.characterStyleId == null) {
            announce("Apply a text style first")
            return null
        }
        pushSnapshot()
        val group = com.example.inkstudio.model.GroupStyle(
            id = styleUid("gs_"),
            name = nextStyleName("Group", s.groupStyles.map { it.name }),
            paragraphStyleIds = listOfNotNull(n.paragraphStyleId),
            characterStyleIds = listOfNotNull(n.characterStyleId)
        )
        _uiState.update { st -> st.copy(groupStyles = st.groupStyles + group) }
        announce("Made group style ${group.name}")
        return group
    }

    /** Applies a group style: its paragraph then character styles win on the selected frame. */
    fun applyGroupStyle(groupId: String) {
        val s = _uiState.value
        val raw = s.groupStyles.firstOrNull { it.id == groupId } ?: return
        val group = com.example.inkstudio.engine.TextStyleOps.resolveGroup(raw, s.groupStyles)
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return }
        var updated = n
        for (pid in group.paragraphStyleIds) {
            val p = s.paragraphStyles.firstOrNull { it.id == pid } ?: continue
            updated = nodeWithParagraphStyle(updated, com.example.inkstudio.engine.TextStyleOps.resolveParagraph(p, s.paragraphStyles))
        }
        for (cid in group.characterStyleIds) {
            val c = s.characterStyles.firstOrNull { it.id == cid } ?: continue
            updated = nodeWithCharacterStyle(updated, com.example.inkstudio.engine.TextStyleOps.resolveCharacter(c, s.characterStyles))
        }
        pushSnapshot()
        _uiState.update { st -> st.copy(nodes = st.nodes.map { if (it.id == updated.id) updated else it }) }
        announce("Applied group style ${group.name}")
    }

    /** Applies the Next Style of the selected frame's paragraph style. */
    fun applyNextParagraphStyle() {
        val s = _uiState.value
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return }
        val current = n.paragraphStyleId?.let { id -> s.paragraphStyles.firstOrNull { it.id == id } }
        val nextId = current?.nextStyleId
        if (nextId == null || s.paragraphStyles.none { it.id == nextId }) {
            announce("This paragraph style has no Next Style")
            return
        }
        applyParagraphStyle(nextId, com.example.inkstudio.engine.StyleOverrideChoice.DROP_LOCAL_KEEP_CHARACTER)
    }

    /** Applies a style chain to selected text frames in one undo step (Next Style order). */
    fun applyParagraphStyleSequence(startStyleId: String) {
        val s = _uiState.value
        if (s.paragraphStyles.none { it.id == startStyleId }) return
        val frames = s.nodes.filter { it.id in s.selectedIds && it.type == NodeType.TEXT }
            .sortedWith(compareBy({ it.y }, { it.x }))
        if (frames.isEmpty()) {
            announce("Select text frames first")
            return
        }
        pushSnapshot()
        var styleId: String? = startStyleId
        val byId = frames.map { it.id }.toMutableSet()
        val updatedNodes = s.nodes.map { n ->
            if (n.id !in byId) return@map n
            val raw = styleId?.let { id -> s.paragraphStyles.firstOrNull { it.id == id } }
            if (raw == null) return@map n
            val resolved = com.example.inkstudio.engine.TextStyleOps.resolveParagraph(raw, s.paragraphStyles)
            styleId = raw.nextStyleId ?: raw.id
            paragraphWithChoice(n, resolved, s, com.example.inkstudio.engine.StyleOverrideChoice.DROP_LOCAL_KEEP_CHARACTER)
        }
        _uiState.update { st -> st.copy(nodes = updatedNodes) }
        announce("Applied style chain to ${frames.size} frame(s)")
    }

    /** Re-applies the named styles and removes local formatting without losing the style ids. */
    fun clearLocalFormatting() {
        val s = _uiState.value
        val n = selectedTextNode(s) ?: run { announce("Select a text frame first"); return }
        val p = n.paragraphStyleId?.let { id -> s.paragraphStyles.firstOrNull { it.id == id } }
        val c = n.characterStyleId?.let { id -> s.characterStyles.firstOrNull { it.id == id } }
        if (p == null && c == null) {
            announce("Apply a style before clearing local formatting")
            return
        }
        var updated = n
        if (p != null) updated = nodeWithParagraphStyle(updated, com.example.inkstudio.engine.TextStyleOps.resolveParagraph(p, s.paragraphStyles))
        if (c != null) updated = nodeWithCharacterStyle(updated, com.example.inkstudio.engine.TextStyleOps.resolveCharacter(c, s.characterStyles))
        pushSnapshot()
        _uiState.update { st -> st.copy(nodes = st.nodes.map { if (it.id == updated.id) updated else it }) }
        announce("Cleared local formatting")
    }

    /** Long-press edit: changes a paragraph style and every frame that uses it; one undo step. */
    fun updateParagraphStyle(style: ParagraphStyle) {
        val s = _uiState.value
        if (s.paragraphStyles.none { it.id == style.id }) return
        pushSnapshot()
        val old = s.paragraphStyles.first { it.id == style.id }
        val base = style.basedOnId?.let { id -> s.paragraphStyles.firstOrNull { it.id == id } }
        val stored = if (base != null) {
            val ops = com.example.inkstudio.engine.TextStyleOps
            val resolvedBase = ops.resolveParagraph(base, s.paragraphStyles)
            style.copy(overrides = ops.mergeOverrides(
                old.overrides,
                ops.paragraphFields(old),
                ops.paragraphFields(style),
                ops.paragraphFields(resolvedBase)
            ))
        } else style.copy(overrides = emptySet())
        val nextList = s.paragraphStyles.map { if (it.id == style.id) stored else it }
        _uiState.update { st ->
            st.copy(
                paragraphStyles = nextList,
                nodes = st.nodes.map { n ->
                    val pid = n.paragraphStyleId
                    val ops = com.example.inkstudio.engine.TextStyleOps
                    if (pid != null && style.id in ops.paragraphChain(pid, nextList)) {
                        val p = nextList.firstOrNull { it.id == pid } ?: return@map n
                        nodeWithParagraphStyle(n, ops.resolveParagraph(p, nextList))
                    } else n
                }
            )
        }
        announce("Updated ${style.name}")
    }

    /** Long-press edit: changes a character style and every text layer that uses it; one undo step. */
    fun updateCharacterStyle(style: CharacterStyle) {
        val s = _uiState.value
        if (s.characterStyles.none { it.id == style.id }) return
        pushSnapshot()
        val old = s.characterStyles.first { it.id == style.id }
        val base = style.basedOnId?.let { id -> s.characterStyles.firstOrNull { it.id == id } }
        val stored = if (base != null) {
            val ops = com.example.inkstudio.engine.TextStyleOps
            val resolvedBase = ops.resolveCharacter(base, s.characterStyles)
            style.copy(overrides = ops.mergeOverrides(
                old.overrides,
                ops.characterFields(old),
                ops.characterFields(style),
                ops.characterFields(resolvedBase)
            ))
        } else style.copy(overrides = emptySet())
        val nextList = s.characterStyles.map { if (it.id == style.id) stored else it }
        _uiState.update { st ->
            st.copy(
                characterStyles = nextList,
                nodes = st.nodes.map { n ->
                    val cid = n.characterStyleId
                    val ops = com.example.inkstudio.engine.TextStyleOps
                    if (cid != null && style.id in ops.characterChain(cid, nextList)) {
                        val c = nextList.firstOrNull { it.id == cid } ?: return@map n
                        nodeWithCharacterStyle(n, ops.resolveCharacter(c, nextList))
                    } else n
                }
            )
        }
        announce("Updated ${style.name}")
    }

    // ---------------- Layer states and rule-based queries ----------------

    private fun layerStateUid(): String =
        "ls_" + java.util.UUID.randomUUID().toString().replace("-", "").take(8)

    /** Saves current visibility and effects of the active board layers as a named state. */
    fun saveLayerState(name: String? = null): com.example.inkstudio.model.LayerState? {
        val s = _uiState.value
        val boardNodes = s.nodes.filter { it.artboardId == s.activeArtboardId || it.artboardId.isBlank() }
        if (boardNodes.isEmpty()) {
            announce("Add layers before saving a layer state")
            return null
        }
        val label = name?.takeIf { it.isNotBlank() }
            ?: nextStyleName("State", s.layerStates.map { it.name })
        val state = com.example.inkstudio.engine.LayerStateOps.capture(layerStateUid(), label, boardNodes)
        pushSnapshot()
        _uiState.update { it.copy(layerStates = it.layerStates + state) }
        announce("Saved layer state ${state.name}")
        return state
    }

    /** Applies a named layer state and keeps it undoable. */
    fun applyLayerState(stateId: String) {
        val s = _uiState.value
        val state = s.layerStates.firstOrNull { it.id == stateId } ?: return
        pushSnapshot()
        _uiState.update { st ->
            st.copy(nodes = com.example.inkstudio.engine.LayerStateOps.apply(state, st.nodes))
        }
        announce("Applied layer state ${state.name}")
    }

    fun deleteLayerState(stateId: String) {
        val s = _uiState.value
        if (s.layerStates.none { it.id == stateId }) return
        pushSnapshot()
        _uiState.update { st -> st.copy(layerStates = st.layerStates.filterNot { it.id == stateId }) }
        announce("Deleted layer state")
    }

    /**
     * Applies a rule-based query: matching layers are shown, non-matching
     * layers inside the scope are hidden. Layers outside the scope stay as they are.
     */
    fun applyLayerQuery(
        query: com.example.inkstudio.model.LayerQuery,
        scope: com.example.inkstudio.model.LayerQueryScope = com.example.inkstudio.model.LayerQueryScope.DOCUMENT
    ): Int {
        val s = _uiState.value
        val scopedIds: Set<String> = when (scope) {
            com.example.inkstudio.model.LayerQueryScope.DOCUMENT -> s.nodes.map { it.id }.toSet()
            com.example.inkstudio.model.LayerQueryScope.SELECTION -> s.selectedIds.toSet()
            com.example.inkstudio.model.LayerQueryScope.ARTBOARD -> s.nodes.filter {
                it.artboardId == s.activeArtboardId || it.artboardId.isBlank()
            }.map { it.id }.toSet()
        }
        val matched = com.example.inkstudio.engine.LayerStateOps.query(
            query, s.nodes, scope, s.selectedIds, s.activeArtboardId
        ).map { it.id }.toSet()
        if (matched.isEmpty() && query != com.example.inkstudio.model.LayerQuery()) {
            announce("No layers match the query")
            return 0
        }
        pushSnapshot()
        _uiState.update { st ->
            st.copy(nodes = st.nodes.map { n ->
                if (n.id !in scopedIds) n else n.copy(visible = n.id in matched)
            })
        }
        announce("Query matched ${matched.size} layer(s)")
        return matched.size
    }

    // ---------------- Phase G4: text wrap around shapes ----------------

    private var wrapDragNodeId: String? = null
    private var wrapDragPushed: Boolean = false

    private fun updateNodeWrap(nodeId: String, recordHistory: Boolean, updater: (SceneNode) -> SceneNode) {
        if (recordHistory) pushSnapshot()
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == nodeId) updater(it) else it }) }
    }

    /** Wrap mode of a shape: "none", "box" or "shape". One undo step. */
    fun setWrapMode(nodeId: String, mode: String) {
        val n = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        if (n.type == NodeType.TEXT || n.type == NodeType.IMAGE) return
        if (n.wrapMode == mode) return
        updateNodeWrap(nodeId, recordHistory = true) { it.copy(wrapMode = mode) }
        announce(
            when (mode) {
                "box" -> "Wrap: Around box"
                "shape" -> "Wrap: Around shape"
                else -> "Wrap: None"
            }
        )
    }

    /** Start of an offset drag: the first live change pushes the one undo snapshot. */
    fun setWrapOffsetLive(nodeId: String, offset: Float) {
        val n = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        val value = offset.coerceIn(0f, 200f)
        if (wrapDragNodeId != nodeId) {
            wrapDragNodeId = nodeId
            wrapDragPushed = false
        }
        if (n.wrapOffset == value) return
        if (!wrapDragPushed) {
            pushSnapshot()
            wrapDragPushed = true
        }
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == nodeId) it.copy(wrapOffset = value) else it }) }
    }

    /** End of the offset drag: announce the value; the whole drag is one undo step. */
    fun endWrapOffsetDrag() {
        val id = wrapDragNodeId
        val pushed = wrapDragPushed
        wrapDragNodeId = null
        wrapDragPushed = false
        if (id != null && pushed) {
            val n = _uiState.value.nodes.firstOrNull { it.id == id }
            if (n != null) announce("Wrap offset ${Math.round(n.wrapOffset)} px")
        }
    }

    /** Phase G7: the preflight items of the current document. */
    fun preflightItems(): List<com.example.inkstudio.data.Preflight.Item> {
        val s = _uiState.value
        val ctx = getApplication<Application>()
        return com.example.inkstudio.data.Preflight.run(
            com.example.inkstudio.data.Preflight.Source(
                nodes = s.nodes,
                stories = s.stories,
                artboards = s.artboards,
                pages = s.pages,
                flows = TextFlow.flowsOf(s.stories, s.nodes),
                linkMissing = { n -> com.example.inkstudio.data.AssetLinks.probeUri(ctx, n.imageUri) == null },
                fontKnown = { f -> com.example.inkstudio.ui.theme.StudioFonts.isKnown(f) }
            )
        )
    }

    private var pendingExport: (() -> Unit)? = null

    /** Phase G7: run preflight first. Export runs at once when nothing is unresolved; else the sheet opens. */
    fun requestExport(kind: String, run: () -> Unit) {
        val s = _uiState.value
        val blocking = com.example.inkstudio.data.Preflight.blocking(preflightItems(), s.preflightIgnored)
        if (blocking.isEmpty()) {
            pendingExport = null
            run()
            return
        }
        pendingExport = run
        _uiState.update { it.copy(preflightOpen = true, preflightKind = kind) }
        announce("Preflight found ${blocking.size} item${if (blocking.size == 1) "" else "s"}")
    }

    /** Phase G7: run the pending export once nothing unresolved is left. */
    fun continuePreflight() {
        val run = pendingExport
        pendingExport = null
        _uiState.update { it.copy(preflightOpen = false, preflightKind = "", preflightIgnored = emptySet()) }
        run?.invoke()
    }

    /** Phase G7: stop the pending export. */
    fun cancelPreflight() {
        if (pendingExport == null && !_uiState.value.preflightOpen) return
        pendingExport = null
        _uiState.update { it.copy(preflightOpen = false, preflightKind = "", preflightIgnored = emptySet()) }
        announce("Export stopped")
    }

    /** Phase G7: ignore one preflight item for this export run. */
    fun ignorePreflightItem(id: String) {
        _uiState.update { it.copy(preflightIgnored = it.preflightIgnored + id) }
    }

    /** Phase G7: apply the fix of one preflight item. One undo step. */
    fun fixPreflightItem(item: com.example.inkstudio.data.Preflight.Item) {
        val s = _uiState.value
        val node = item.nodeId?.let { id -> s.nodes.firstOrNull { it.id == id } } ?: return
        when (item.kind) {
            com.example.inkstudio.data.Preflight.OVERSET -> {
                val story = node.storyId?.let { sid -> s.stories.firstOrNull { it.id == sid } } ?: return
                val frames = TextFlow.framesOf(s.nodes).filter { f ->
                    s.nodes.firstOrNull { it.id == f.id }?.storyId == story.id
                }
                val size = com.example.inkstudio.data.Preflight.fitFontSize(story, frames, node.fontSize)
                if (size >= node.fontSize) return
                pushSnapshot()
                _uiState.update { cur -> cur.copy(nodes = cur.nodes.map { if (it.id == node.id) it.copy(fontSize = size) else it }) }
                announce("Fitted text to ${size.toInt()} px", undoable = true)
            }
            com.example.inkstudio.data.Preflight.MISSING_LINK -> {
                pushSnapshot()
                _uiState.update { cur ->
                    cur.copy(nodes = cur.nodes.map {
                        if (it.id == node.id) com.example.inkstudio.data.AssetLinks.embedded(it) else it
                    })
                }
                announce("Embedded ${com.example.inkstudio.data.AssetLinks.fileName(node)}", undoable = true)
            }
            com.example.inkstudio.data.Preflight.MISSING_FONT -> {
                pushSnapshot()
                _uiState.update { cur ->
                    cur.copy(nodes = cur.nodes.map {
                        if (it.id == node.id) it.copy(fontFamily = com.example.inkstudio.data.Preflight.DEFAULT_FONT) else it
                    })
                }
                announce("Font set to ${com.example.inkstudio.data.Preflight.DEFAULT_FONT}", undoable = true)
            }
            com.example.inkstudio.data.Preflight.EMPTY_FRAME -> {
                val storyId = node.storyId
                pushSnapshot()
                _uiState.update { cur ->
                    val rest = cur.nodes.filterNot { it.id == node.id }
                    val stillUsed = storyId != null && rest.any { it.storyId == storyId }
                    cur.copy(
                        nodes = rest,
                        stories = if (storyId != null && !stillUsed) cur.stories.filterNot { it.id == storyId } else cur.stories,
                        selectedIds = cur.selectedIds - node.id
                    )
                }
                announce("Removed empty frame", undoable = true)
            }
            com.example.inkstudio.data.Preflight.IMAGE_BLEED -> {
                val firstBoardId = s.artboards.firstOrNull()?.id.orEmpty()
                val board = s.artboards.firstOrNull { it.id == node.artboardId.ifBlank { firstBoardId } } ?: return
                val fitted = com.example.inkstudio.data.Preflight.fitInsidePage(node, board)
                if (fitted == node) return
                pushSnapshot()
                _uiState.update { cur -> cur.copy(nodes = cur.nodes.map { if (it.id == node.id) fitted else it }) }
                announce("Image fitted to page", undoable = true)
            }
        }
    }

    /** Phase G6: relink a placed image to a new file. One undo step. */
    fun relinkAsset(nodeId: String, newUriString: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val n = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return@launch
            if (!com.example.inkstudio.data.AssetLinks.isLink(n) && n.type != NodeType.IMAGE) return@launch
            val result = withContext(Dispatchers.IO) {
                val localUri = com.example.inkstudio.data.ImageStore.copyToAppStorage(context, newUriString)
                if (localUri == null) return@withContext null
                val state = com.example.inkstudio.data.AssetLinks.probeUri(context, localUri)
                if (state == null) return@withContext null
                Triple(localUri, newUriString, state)
            }
            if (result == null) {
                announce("Could not read that file")
                return@launch
            }
            // Keep the picked file's display name so the link row shows the new file name.
            val displayName = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.query(
                        android.net.Uri.parse(newUriString),
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                }.getOrNull()
            }
            pushSnapshot()
            _uiState.update { s ->
                s.copy(nodes = s.nodes.map {
                    if (it.id == nodeId) {
                        val relinked = com.example.inkstudio.data.AssetLinks.relinked(it, result.first, result.second, result.third)
                        if (!displayName.isNullOrBlank()) relinked.copy(name = displayName) else relinked
                    } else it
                })
            }
            announce("Relinked ${displayName?.takeIf { it.isNotBlank() } ?: com.example.inkstudio.data.AssetLinks.fileName(n)}", undoable = true)
        }
    }

    /** Phase G6: embed the copy into the document, so the image no longer depends on a source. One undo step. */
    fun embedAsset(nodeId: String) {
        val n = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        if (!com.example.inkstudio.data.AssetLinks.isLink(n)) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map {
                if (it.id == nodeId) com.example.inkstudio.data.AssetLinks.embedded(it) else it
            })
        }
        announce("Embedded ${com.example.inkstudio.data.AssetLinks.fileName(n)}", undoable = true)
    }

    /** Phase G5: show this object on every page (master) or on its own page only. One undo step. */
    fun setMaster(nodeId: String, on: Boolean) {
        val n = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        if (n.master == on) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map {
                if (it.id == nodeId) it.copy(master = on, masterOffPages = if (on) it.masterOffPages else emptyList()) else it
            })
        }
        announce(if (on) "Shows on every page" else "Shows on this page only", undoable = true)
    }

    /** Phase G5: turn a master object on or off for one page. One undo step. */
    fun setMasterOnPage(nodeId: String, pageId: String, on: Boolean) {
        val s0 = _uiState.value
        val n = s0.nodes.firstOrNull { it.id == nodeId } ?: return
        if (!n.master) return
        val off = n.masterOffPages
        val next = if (on) off - pageId else if (pageId in off) off else off + pageId
        if (next == off) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == nodeId) it.copy(masterOffPages = next) else it }) }
        val no = com.example.inkstudio.data.MasterPages.pageNumber(s0.pages, s0.artboards, pageId)
        announce(if (on) "${n.name} on page $no" else "${n.name} off page $no", undoable = true)
    }

    fun addPage() {
        val s = _uiState.value
        val src = s.artboard
        val id = VectorMath.uid("pg")
        val name = PageModel.uniqueName("Page ${s.pages.size + 1}", s.pages)
        val preset = Artboard(
            id = id,
            name = name,
            width = src.width,
            height = src.height,
            backgroundHex = src.backgroundHex,
            group = src.group,
            tags = src.tags
        )
        pushSnapshot()
        val artboards = PageModel.layOut(ArtboardScene.add(s.artboards, preset, id))
        val newPage = PageModel.newPage(id, name, src.width, src.height)
        val pages = PageModel.normalize(artboards, s.pages + newPage)
        _uiState.update {
            it.copy(
                artboards = artboards,
                pages = pages,
                activeArtboardId = id,
                selectedIds = emptyList(),
                editingTextNodeId = null,
                activeSheet = null
            )
        }
        fitBoard(announce = false)
        announce("Added page ${PageModel.indexOf(pages, id) + 1} of ${pages.size}", undoable = true)
    }

    /** Copies the page, its layers and its groups right after it. One undo step. */
    fun duplicatePage(sourceId: String = _uiState.value.activeArtboardId) {
        val s = _uiState.value
        val ordered = PageModel.normalize(s.artboards, s.pages)
        val srcIdx = PageModel.indexOf(ordered, sourceId)
        if (srcIdx < 0) return
        val srcBoard = s.artboards.first { it.id == sourceId }
        val srcPage = ordered[srcIdx]
        val newId = VectorMath.uid("pg")
        val baseName = "${srcPage.name} copy"
        val used = s.pages.map { it.name } + s.artboards.map { it.name }
        var name = baseName
        var suffix = 2
        while (name in used) { name = "$baseName $suffix"; suffix++ }

        val firstBoardId = s.artboards.first().id
        val copies = s.nodes.filter { it.artboardId == sourceId || (it.artboardId.isBlank() && sourceId == firstBoardId) }
        val groupRemap = LinkedHashMap<String, String>()
        copies.forEach { n -> n.groupId?.let { if (it !in groupRemap) groupRemap[it] = VectorMath.uid("grp") } }
        val newGroups = s.groups.filter { it.id in groupRemap }.map { g ->
            g.copy(
                id = groupRemap[g.id]!!,
                parentGroupId = g.parentGroupId?.let { p -> groupRemap[p] ?: p },
                collapsed = false
            )
        }
        // The copy sits at its own place on the board: shift the copied layers by the move
        // of their page so they stay inside the new page frame.
        val rawBoards = s.artboards.toMutableList().also { it.add(srcIdx + 1, srcBoard.copy(id = newId, name = name)) }
        val artboards = PageModel.layOut(rawBoards)
        val newBoard = artboards.first { it.id == newId }
        val dx = newBoard.x - srcBoard.x
        val dy = newBoard.y - srcBoard.y
        val newNodes = copies.map { n ->
            val prefix = n.id.substringBefore('_').ifBlank { "n" }
            n.copy(
                id = VectorMath.uid(prefix),
                x = n.x + dx,
                y = n.y + dy,
                artboardId = newId,
                groupId = n.groupId?.let { groupRemap[it] }
            )
        }

        pushSnapshot()
        val rawPages = ordered.toMutableList().also { it.add(srcIdx + 1, srcPage.copy(id = newId, name = name)) }
        val pages = PageModel.normalize(artboards, rawPages)
        _uiState.update { cur ->
            cur.copy(
                artboards = artboards,
                pages = pages,
                nodes = cur.nodes + newNodes,
                groups = cur.groups + newGroups,
                activeArtboardId = newId,
                selectedIds = emptyList(),
                editingTextNodeId = null,
                activeSheet = null
            )
        }
        fitBoard(announce = false)
        announce("Duplicated ${srcPage.name}", undoable = true)
    }

    /** Moves page [id] by [by] places (-1 earlier, +1 later). One undo step. */
    fun reorderPage(id: String, by: Int) {
        val s = _uiState.value
        val pages0 = PageModel.normalize(s.artboards, s.pages)
        val from = PageModel.indexOf(pages0, id)
        if (from < 0) return
        val to = (from + by).coerceIn(0, pages0.lastIndex)
        if (to == from) return
        pushSnapshot()
        val artboards = PageModel.layOut(PageModel.reorderArtboards(s.artboards, id, to))
        val pages = PageModel.normalize(artboards, PageModel.reorder(pages0, id, to))
        _uiState.update { it.copy(artboards = artboards, pages = pages) }
        fitBoard(announce = false)
        announce("Moved page to position ${to + 1} of ${pages.size}", undoable = true)
    }

    /** Deletes page [id] with its layers. The last page cannot be deleted. One undo step. */
    fun deletePage(id: String = _uiState.value.activeArtboardId) {
        val s = _uiState.value
        val ordered = PageModel.normalize(s.artboards, s.pages)
        val idx = PageModel.indexOf(ordered, id)
        if (idx < 0) return
        if (ordered.size <= 1) {
            announce("Keep at least one page")
            return
        }
        val target = ordered[idx]
        val firstBoardId = s.artboards.first().id
        pushSnapshot()
        val left = PageModel.layOut(s.artboards.filterNot { it.id == id })
        val pages = PageModel.normalize(left, ordered.filterNot { it.id == id })
        val remaining = s.nodes.filterNot { it.artboardId == id || (it.artboardId.isBlank() && id == firstBoardId) }
        val nextActive = if (s.activeArtboardId == id) pages.getOrNull(idx.coerceAtMost(pages.lastIndex))?.id ?: pages.first().id else s.activeArtboardId
        _uiState.update { cur ->
            cur.copy(
                artboards = left,
                pages = pages,
                activeArtboardId = nextActive,
                nodes = remaining,
                groups = LayerTree.pruneGroups(cur.groups, remaining),
                selectedIds = emptyList(),
                editingTextNodeId = null
            )
        }
        fitBoard(announce = false)
        announce("Deleted ${target.name}", undoable = true)
    }

    /** Sets print margins and bleed on page [id]. One undo step. */
    fun updatePageMargins(id: String, margin: Float? = null, bleed: Float? = null) {
        val s = _uiState.value
        val pages0 = PageModel.normalize(s.artboards, s.pages)
        val idx = PageModel.indexOf(pages0, id)
        if (idx < 0) return
        val old = pages0[idx]
        val m = (margin ?: old.marginTop).coerceIn(0f, 400f)
        val b = (bleed ?: old.bleed).coerceIn(0f, 100f)
        if (old.marginTop == m && old.marginLeft == m && old.marginRight == m && old.marginBottom == m && old.bleed == b) return
        pushSnapshot()
        val next = pages0.toMutableList()
        next[idx] = old.copy(marginTop = m, marginRight = m, marginBottom = m, marginLeft = m, bleed = b)
        _uiState.update { it.copy(pages = next) }
        announce("Page margins ${Math.round(m)} px, bleed ${Math.round(b)} px", undoable = true)
    }

    fun applyTokens(tokens: DesignTokens) {
        pushSnapshot()
        _uiState.update { s ->
            val updatedNodes = if (s.liveTokenSyncEnabled) {
                com.example.inkstudio.engine.LayoutMath.syncTokensToNodes(s.nodes, tokens)
            } else {
                KitsRepository.applyTokensToScene(s.nodes, tokens)
            }
            s.copy(
                tokens = tokens,
                activeColorHex = tokens.primaryHex,
                gridSize = tokens.gridSize.coerceIn(1f, 256f),
                nodes = updatedNodes
            )
        }
        persistSettings()
        announce("Applied ${tokens.name} tokens")
    }

    /** Edits one colour of the board token set and re-applies it to token-bound layers. */
    fun updateTokenColor(key: String, hex: String) {
        val s = _uiState.value
        val t = s.tokens
        val next = when (key) {
            "primary" -> t.copy(primaryHex = hex)
            "accent" -> t.copy(accentHex = hex)
            "surface" -> t.copy(surfaceHex = hex)
            "ink" -> t.copy(inkHex = hex)
            "muted" -> t.copy(mutedHex = hex)
            else -> return
        }
        pushSnapshot()
        _uiState.update { cur ->
            val updatedNodes = if (cur.liveTokenSyncEnabled) {
                com.example.inkstudio.engine.LayoutMath.syncTokensToNodes(cur.nodes, next)
            } else {
                KitsRepository.applyTokensToScene(cur.nodes, next)
            }
            cur.copy(
                tokens = next,
                activeColorHex = if (key == "primary") hex else cur.activeColorHex,
                nodes = updatedNodes
            )
        }
        recordRecentColor(hex)
        announce("${key.replaceFirstChar { it.uppercase() }} token set to $hex")
    }

    fun setLiveTokenSyncEnabled(enabled: Boolean) {
        _uiState.update { it.copy(liveTokenSyncEnabled = enabled) }
        persistSettings()
        if (enabled) syncTokensToAllBlocks()
        else announce("Live token sync paused")
    }

    fun syncTokensToAllBlocks() {
        val s = _uiState.value
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = com.example.inkstudio.engine.LayoutMath.syncTokensToNodes(cur.nodes, cur.tokens))
        }
        announce("Synced tokens across all blocks")
    }

    fun setWheelPalette(palette: WheelPalette) {
        _uiState.update { it.copy(wheelPalette = palette) }
        persistSettings()
        announce(if (palette == WheelPalette.GOO) "Wheel palette: Goo" else "Wheel palette: Thermal")
    }

    /** Web WheelSettingsSheet: wheel feel toggles, size (0.7..1.3) and corner inset (2..24). */
    fun setWheelSetting(
        magneticDock: Boolean? = null,
        flingInertia: Boolean? = null,
        fadeUnused: Boolean? = null,
        showIcons: Boolean? = null,
        wheelSize: Float? = null,
        cornerDistance: Float? = null
    ) {
        _uiState.update { s ->
            s.copy(
                magneticDock = magneticDock ?: s.magneticDock,
                flingInertia = flingInertia ?: s.flingInertia,
                fadeUnused = fadeUnused ?: s.fadeUnused,
                showIcons = showIcons ?: s.showIcons,
                wheelSize = (wheelSize ?: s.wheelSize).coerceIn(0.7f, 1.3f),
                cornerDistance = (cornerDistance ?: s.cornerDistance).coerceIn(2f, 24f)
            )
        }
        persistSettings()
    }

    private fun persistSettings() {
        val s = _uiState.value
        val settings = AppSettings(
            wheelPalette = s.wheelPalette,
            magneticDock = s.magneticDock,
            flingInertia = s.flingInertia,
            fadeUnused = s.fadeUnused,
            showIcons = s.showIcons,
            wheelSize = s.wheelSize,
            cornerDistance = s.cornerDistance,
            favoriteBlockIds = s.favoriteBlockIds,
            recentBlockIds = s.recentBlockIds,
            onboardingDismissed = s.onboardingDismissed,
            snapThreshold = s.snapThreshold,
            gridOpacity = s.gridOpacity,
            gridMode = s.gridMode,
            gridSize = s.gridSize,
            layoutGridDefaults = s.artboard.layoutGrids.firstOrNull { it.id == s.activeLayoutGridId }
                ?: s.artboard.layoutGrids.firstOrNull()
                ?: s.layoutGridDefaults,
            defaultBoardPresetId = s.defaultBoardPresetId,
            exportIncludeCropMarks = s.exportIncludeCropMarks,
            exportBackgroundMode = s.exportBackgroundMode,
            recentColors = s.recentColors,
            savedComponents = s.savedComponents,
            liveTokenSyncEnabled = s.liveTokenSyncEnabled,
            stayOpenOnDrop = s.stayOpenOnDrop,
            hapticsEnabled = s.hapticsEnabled,
            colorBlindMode = s.colorBlindMode,
            reduceMotion = s.reduceMotion,
            highContrast = s.highContrast,
            snapToGuides = s.smartGuidesEnabled,
            snapToGrid = s.snapToGrid,
            snapToPixel = s.snapToPixel,
            compactToolStrip = s.compactToolStrip,
            imageTrace = s.imageTrace
        )
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) { AppSettingsStore.save(context, settings) }
        }
    }

    fun dismissOnboardingTips() {
        _uiState.update { it.copy(onboardingDismissed = true) }
        persistSettings()
    }

    fun showOnboardingTips() {
        _uiState.update { it.copy(onboardingDismissed = false, activeSheet = null) }
        persistSettings()
    }

    fun toggleFavoriteBlock(blockId: String) {
        val added = blockId !in _uiState.value.favoriteBlockIds
        _uiState.update { s ->
            val next = if (added) listOf(blockId) + s.favoriteBlockIds.filterNot { it == blockId }
            else s.favoriteBlockIds.filterNot { it == blockId }
            s.copy(favoriteBlockIds = next)
        }
        persistSettings()
        announce(if (added) "Saved to favorites" else "Removed from favorites")
    }

    fun recordRecentBlock(blockId: String) {
        _uiState.update { s ->
            val next = (listOf(blockId) + s.recentBlockIds.filterNot { it == blockId }).take(20)
            s.copy(recentBlockIds = next)
        }
        persistSettings()
    }

    /** Saves the selected component block style and the current board tokens. */
    fun saveStyleSet(rawName: String) {
        val name = rawName.trim().take(48)
        if (name.isBlank()) return
        val state = _uiState.value
        val selectedBlock = state.nodes.firstOrNull { it.id in state.selectedIds && it.blockStyle != null }
        val set = SavedStyleSet(
            id = VectorMath.uid("style"),
            name = name,
            savedAt = System.currentTimeMillis(),
            tokens = state.tokens,
            blockStyle = selectedBlock?.blockStyle
        )
        val next = (listOf(set) + state.styleSets.filterNot { it.name.equals(name, ignoreCase = true) })
            .take(24)
        _uiState.update { it.copy(styleSets = next) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) { StyleSetStore.save(context, next) }
        }
        announce(if (selectedBlock == null) "Saved token style $name" else "Saved ${selectedBlock.name} style as $name")
    }

    fun applyStyleSet(id: String) {
        val state = _uiState.value
        val set = state.styleSets.firstOrNull { it.id == id } ?: return
        val target = state.nodes.firstOrNull { it.id in state.selectedIds && it.blockStyle != null }
        if (target != null && set.blockStyle != null) {
            pushSnapshot()
            val style = set.blockStyle
            _uiState.update { s ->
                s.copy(nodes = s.nodes.map { if (it.id == target.id) it.copy(blockStyle = style) else it })
            }
            announce("Applied ${set.name} to ${target.name}")
        } else {
            applyTokens(set.tokens)
            announce("Applied ${set.name} board tokens")
        }
    }

    fun deleteStyleSet(id: String) {
        val state = _uiState.value
        val set = state.styleSets.firstOrNull { it.id == id } ?: return
        val next = state.styleSets.filterNot { it.id == id }
        _uiState.update { it.copy(styleSets = next) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) { StyleSetStore.save(context, next) }
        }
        announce("Deleted style ${set.name}")
    }

    fun selectNodes(ids: List<String>) {
        if (_uiState.value.repeatOpen) cancelRepeat()
        if (_uiState.value.spacingOpen) cancelSpacing()
        _uiState.update { s ->
            val expanded = ids.flatMap { id ->
                val gid = s.nodes.firstOrNull { it.id == id }?.groupId
                if (gid != null) LayerTree.descendantNodeIds(s.nodes, s.groups, gid).toList() else listOf(id)
            }
            val nextIds = expanded.distinct()
            // An empty-canvas tap is the web's "tap outside" close gesture.
            val closeSheet = nextIds.isEmpty() && s.activeSheet != null
            val pick = s.atomPick?.takeIf { p -> p.nodeId in nextIds }
            val atomMode = s.atomModeNodeId?.takeIf { it in nextIds }
            s.copy(
                selectedIds = nextIds,
                editingTextNodeId = null,
                activeSheet = if (closeSheet) null else s.activeSheet,
                atomPick = pick,
                atomModeNodeId = atomMode,
                atomSelectedId = if (pick != null) s.atomSelectedId else null,
                atomInlineEdit = s.atomInlineEdit?.takeIf { it.nodeId in nextIds },
                // Stage 4: the nudge pad closes with the last selection.
                nudgePadVisible = s.nudgePadVisible && nextIds.isNotEmpty(),
                testerContrast = if (nextIds == s.selectedIds) s.testerContrast else emptyList()
            )
        }
        // Phase E: keep the Offset and Blend previews in step with the selection.
        refreshOffsetPreview()
        refreshBlendPreview()
    }

    // --- Web TesterOverlay (accessibility tester for Bencho blocks) ---

    fun setTesterOpen(open: Boolean) = _uiState.update { it.copy(testerOpen = open) }

    fun setTesterMode(mode: String) {
        val allowed = setOf("none", "prot", "deut", "trit", "achro")
        val next = if (mode in allowed) mode else "none"
        _uiState.update { it.copy(testerMode = next, testerContrast = emptyList()) }
    }

    /** Parses the contrast JSON sent by the live block page (web readContrastPairs). */
    fun updateTesterContrast(nodeId: String, json: String) {
        val s = _uiState.value
        val selectedBencho = s.selectedIds.singleOrNull()?.let { id ->
            s.nodes.firstOrNull { it.id == id && !it.benchoBlock.isNullOrBlank() }
        }
        if (selectedBencho == null || selectedBencho.id != nodeId) return
        val pairs = runCatching {
            val arr = org.json.JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name")
                val ratio = o.optDouble("ratio", Double.NaN).toFloat()
                if (name.isBlank() || ratio.isNaN()) null else ContrastPair(name, ratio)
            }
        }.getOrDefault(emptyList())
        _uiState.update { it.copy(testerContrast = pairs) }
    }

    /**
     * Phase F multi-select decision: long-press adds the hit item to the current selection or
     * removes it from it. The count chip and the dock read selectedIds, so they update at once.
     */
    fun toggleSelection(ids: List<String>, add: Boolean) {
        val s = _uiState.value
        val known = s.nodes.map { it.id }.toSet()
        val want = ids.filter { it in known }
        if (want.isEmpty()) return
        val next = if (add) (s.selectedIds + want).distinct() else s.selectedIds - want.toSet()
        selectNodes(next)
        announce(if (add) "Added, ${next.size} selected" else "Removed, ${next.size} selected")
    }

    // --- Phase F item 11: image trace -------------------------------------------------

    private fun encodeTrace(s: ImageTrace.Settings): String =
        "${s.colors},${if (s.removeBackground) 1 else 0},${if (s.highDetail) 1 else 0},${if (s.smooth) 1 else 0}"

    private fun decodeTrace(raw: String?): ImageTrace.Settings {
        val parts = raw?.split(",") ?: return ImageTrace.Settings()
        return runCatching {
            ImageTrace.Settings(
                colors = parts.getOrNull(0)?.toIntOrNull() ?: 4,
                removeBackground = parts.getOrNull(1) == "1",
                highDetail = parts.getOrNull(2) == "1",
                smooth = parts.getOrNull(3) != "0"
            )
        }.getOrDefault(ImageTrace.Settings())
    }

    /** Settings for the Trace panel, remembered per image id. */
    fun traceSettingsOf(nodeId: String): ImageTrace.Settings = decodeTrace(_uiState.value.imageTrace[nodeId])

    private fun setTraceSettings(nodeId: String, settings: ImageTrace.Settings) {
        _uiState.update { it.copy(imageTrace = it.imageTrace + (nodeId to encodeTrace(settings)), traceMessage = "") }
        persistSettings()
    }

    fun setTraceColors(nodeId: String, colors: Int) {
        val pick = ImageTrace.COLOR_MODES.minByOrNull { kotlin.math.abs(it - colors) } ?: colors
        setTraceSettings(nodeId, traceSettingsOf(nodeId).copy(colors = pick))
    }

    fun setTraceRemoveBackground(nodeId: String, on: Boolean) =
        setTraceSettings(nodeId, traceSettingsOf(nodeId).copy(removeBackground = on))

    fun setTraceHighDetail(nodeId: String, on: Boolean) =
        setTraceSettings(nodeId, traceSettingsOf(nodeId).copy(highDetail = on))

    fun setTraceSmooth(nodeId: String, on: Boolean) =
        setTraceSettings(nodeId, traceSettingsOf(nodeId).copy(smooth = on))

    /**
     * Traces the selected image into one compound path per colour. The decode, the trace
     * pipeline and the curve fitting run off the main thread. Result: a group over the
     * original image; the original is hidden (not deleted) and Undo removes the group.
     */
    fun traceSelectedImage() {
        val s = _uiState.value
        if (s.traceBusy) return
        val node = s.nodes.singleOrNull { it.id in s.selectedIds && it.type == NodeType.IMAGE }
        if (node == null) {
            announce("Select one image to trace")
            return
        }
        val uri = node.imageUri
        if (uri.isNullOrBlank()) {
            _uiState.update { it.copy(traceMessage = ImageTrace.FAIL_MESSAGE) }
            announce(ImageTrace.FAIL_MESSAGE)
            return
        }
        val settings = traceSettingsOf(node.id)
        _uiState.update { it.copy(traceBusy = true, traceMessage = "Tracing…") }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching {
                    val ctx = getApplication<Application>()
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    ctx.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it, null, bounds) }
                    val srcW = bounds.outWidth
                    val srcH = bounds.outHeight
                    if (srcW <= 0 || srcH <= 0) return@runCatching null
                    val (gw, gh) = ImageTrace.workingGrid(srcW, srcH, settings.highDetail)
                    // Decode smaller than the source when it is much larger than the grid.
                    var sample = 1
                    while (srcW / (sample * 2) >= gw && srcH / (sample * 2) >= gh) sample *= 2
                    val decodeOpts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inSampleSize = sample
                    }
                    val bmp = ctx.contentResolver.openInputStream(Uri.parse(uri))?.use {
                        BitmapFactory.decodeStream(it, null, decodeOpts)
                    } ?: return@runCatching null
                    val dw = bmp.width
                    val dh = bmp.height
                    val raw = IntArray(dw * dh)
                    bmp.getPixels(raw, 0, dw, 0, 0, dw, dh)
                    val grid = if (dw == gw && dh == gh) raw else ImageTrace.scaleToGrid(raw, dw, dh, gw, gh)
                    val res = ImageTrace.trace(grid, gw, gh, settings)
                    TraceOutcome(res, srcW, srcH)
                }.getOrNull()
            }
            val cur = _uiState.value
            val live = cur.nodes.firstOrNull { it.id == node.id }
            if (outcome == null || live == null) {
                _uiState.update { it.copy(traceBusy = false, traceMessage = ImageTrace.FAIL_MESSAGE) }
                announce(ImageTrace.FAIL_MESSAGE)
                return@launch
            }
            val res = outcome.result
            if (!res.ok || res.layers.isEmpty()) {
                val msg = res.message.ifBlank { ImageTrace.FAIL_MESSAGE }
                _uiState.update { it.copy(traceBusy = false, traceMessage = msg) }
                announce(msg)
                return@launch
            }
            // Map working-grid pixels to node-local space with the same fit the renderer uses,
            // so the trace sits exactly over the image and the aspect ratio is kept.
            val boxW = live.width.coerceAtLeast(1f)
            val boxH = live.height.coerceAtLeast(1f)
            val fit = if (live.imageFit == "fit") {
                minOf(boxW / outcome.srcW, boxH / outcome.srcH)
            } else {
                maxOf(boxW / outcome.srcW, boxH / outcome.srcH)
            }
            val offX = (boxW - outcome.srcW * fit) / 2f
            val offY = (boxH - outcome.srcH * fit) / 2f
            val kx = (outcome.srcW.toFloat() / res.gridWidth) * fit
            val ky = (outcome.srcH.toFloat() / res.gridHeight) * fit
            fun mapAnchor(a: PathAnchor): PathAnchor = a.copy(
                x = offX + a.x * kx, y = offY + a.y * ky,
                inX = offX + a.inX * kx, inY = offY + a.inY * ky,
                outX = offX + a.outX * kx, outY = offY + a.outY * ky
            )
            val groupId = VectorMath.uid("tracegrp")
            val traced = res.layers.mapIndexed { i, layer ->
                SceneNode(
                    id = VectorMath.uid("trace"),
                    name = "Trace ${i + 1} · ${layer.colorHex}",
                    type = NodeType.PATH,
                    x = live.x,
                    y = live.y,
                    width = boxW,
                    height = boxH,
                    fill = FillValue(layer.colorHex),
                    strokeHex = "transparent",
                    strokeWidth = 0f,
                    anchors = layer.anchors.map(::mapAnchor),
                    extraContours = layer.extraContours.map { c -> c.map(::mapAnchor) }.ifEmpty { null },
                    evenOddFill = true,
                    closed = true,
                    artboardId = live.artboardId,
                    groupId = groupId
                )
            }
            pushSnapshot()
            val out = ArrayList<SceneNode>(cur.nodes.size + traced.size)
            for (n in cur.nodes) {
                if (n.id == live.id) {
                    out += n.copy(visible = false, groupId = groupId)
                    out += traced
                } else out += n
            }
            val total = traced.sumOf { t -> (t.anchors?.size ?: 0) + (t.extraContours?.sumOf { it.size } ?: 0) }
            val colours = traced.size
            _uiState.update {
                it.copy(
                    nodes = out,
                    groups = it.groups + LayerGroup(groupId, "Trace · ${live.name}"),
                    selectedIds = traced.map { t -> t.id },
                    traceBusy = false,
                    traceMessage = "$colours colours · $total points · ${res.gridWidth}×${res.gridHeight} px grid"
                )
            }
            announce("Traced $colours colours", undoable = true)
        }
    }

    private data class TraceOutcome(val result: ImageTrace.Result, val srcW: Int, val srcH: Int)

    // --- Explore: CC0 library, Trace sheet, Saved assets -------------------------------

    private val savedAssetStore: SavedAssetStore by lazy { SavedAssetStore(getApplication()) }
    private var traceExploreJob: Job? = null
    private val OFFLINE_MESSAGE: String = "No network. Connect and try again."

    private fun persistSaved(next: List<SavedAsset>) {
        viewModelScope.launch { withContext(Dispatchers.IO) { savedAssetStore.save(next) } }
    }

    /** Loads the static CC0 list and the saved assets once. */
    fun ensureExploreLoaded() {
        if (_uiState.value.explore.loaded) return
        viewModelScope.launch {
            val app = getApplication<Application>()
            val loaded = withContext(Dispatchers.IO) { ExploreSources.load(app) to savedAssetStore.load() }
            _uiState.update { s ->
                s.copy(
                    exploreSources = loaded.first,
                    savedAssets = loaded.second.sortedByDescending { it.createdAt },
                    explore = s.explore.copy(loaded = true)
                )
            }
        }
    }

    /** Chip: "All", a type label, or "Saved". Saved assets never show under any other chip. */
    fun setExploreChip(chip: String) {
        _uiState.update { s ->
            val same = s.explore.chip == chip
            s.copy(explore = s.explore.copy(chip = chip, query = if (same) s.explore.query else "", menuOpen = false))
        }
    }

    fun setExploreQuery(q: String) = _uiState.update { it.copy(explore = it.explore.copy(query = q)) }

    fun setExploreMenu(open: Boolean) = _uiState.update { it.copy(explore = it.explore.copy(menuOpen = open)) }

    fun openTraceSheet(sourceId: String) {
        _uiState.update {
            it.copy(
                explore = it.explore.copy(
                    traceSourceId = sourceId, traceDoc = null, traceMessage = "", traceEngineLine = "",
                    traceSavedId = null, traceBusy = false, traceProgress = 0f, traceProgressLabel = "",
                    traceName = "", tracePreviewPath = null, menuOpen = false
                )
            )
        }
        // Prefetch the image for the sheet preview (the trace fetches again when it runs).
        val source = _uiState.value.exploreSources.firstOrNull { it.id == sourceId } ?: return
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            if (!ExploreFetch.isOnline(ctx)) return@launch
            val fetched = withContext(Dispatchers.IO) { ExploreFetch.fetch(source.imageUrl) }
            if (fetched is ExploreFetch.Result.Ok) {
                val path = withContext(Dispatchers.IO) {
                    runCatching {
                        val file = java.io.File(ctx.cacheDir, "explore_preview_${source.id}.img")
                        file.writeBytes(fetched.bytes)
                        file.absolutePath
                    }.getOrNull()
                }
                _uiState.update { s ->
                    if (s.explore.traceSourceId == sourceId && s.explore.tracePreviewPath == null) {
                        s.copy(explore = s.explore.copy(tracePreviewPath = path))
                    } else s
                }
            }
        }
    }

    fun closeTraceSheet() {
        traceExploreJob?.cancel()
        _uiState.update {
            it.copy(explore = it.explore.copy(traceSourceId = null, traceBusy = false, traceDoc = null, traceMessage = "", traceProgress = 0f))
        }
    }

    fun updateTraceSettings(transform: (com.example.inkstudio.engine.TraceSettings) -> com.example.inkstudio.engine.TraceSettings) {
        _uiState.update { s ->
            if (s.explore.traceBusy) s else s.copy(
                explore = s.explore.copy(traceSettings = transform(s.explore.traceSettings), traceMessage = "", traceSavedId = null)
            )
        }
    }

    fun setTraceName(name: String) = _uiState.update { it.copy(explore = it.explore.copy(traceName = name)) }

    private fun traceExploreImage(
        bytes: ByteArray,
        settings: com.example.inkstudio.engine.TraceSettings,
        fullQuality: Boolean = false,
        onProgress: (String, Float) -> Unit = { _, _ -> }
    ): com.example.inkstudio.engine.TraceEngine.Outcome? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null
        val (gw, gh) = if (fullQuality) com.example.inkstudio.engine.TraceEngine.workingGrid(srcW, srcH, settings.highDetail) else com.example.inkstudio.engine.TraceEngine.quickWorkingGrid(srcW, srcH)
        var sample = 1
        while (srcW / (sample * 2) >= gw && srcH / (sample * 2) >= gh) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = sample
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val dw = bmp.width
        val dh = bmp.height
        val raw = IntArray(dw * dh)
        bmp.getPixels(raw, 0, dw, 0, 0, dw, dh)
        bmp.recycle()
        var grid = if (dw == gw && dh == gh) raw else ImageTrace.scaleToGrid(raw, dw, dh, gw, gh)
        if (settings.smooth && settings.mode == com.example.inkstudio.engine.TraceMode.COLOURS) {
            grid = ImageTrace.boxBlur3x3(grid, gw, gh)
        }
        return com.example.inkstudio.engine.TraceEngine.trace(grid, gw, gh, settings, onProgress)
    }

    /**
     * Trace sheet: fetch the CC0 image by URL, decode it, resample to the working grid and run
     * the engines off the main thread. Progress and the result go into [StudioUiState.explore].
     * [fullQuality] runs the full (up to 1600 px) trace; otherwise a quick 600 px pass is used.
     */
    fun runExploreTrace(fullQuality: Boolean = false) {
        val s = _uiState.value
        val e = s.explore
        if (e.traceBusy) return
        val source = s.exploreSources.firstOrNull { it.id == e.traceSourceId } ?: return
        val settings = e.traceSettings
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(
                explore = it.explore.copy(
                    traceBusy = true, traceProgress = 0f, traceProgressLabel = "Fetching image",
                    traceMessage = "", traceDoc = null, traceSavedId = null, traceEngineLine = ""
                )
            )
        }
        traceExploreJob = viewModelScope.launch {
            if (!ExploreFetch.isOnline(ctx)) {
                _uiState.update { it.copy(explore = it.explore.copy(traceBusy = false, traceMessage = OFFLINE_MESSAGE)) }
                return@launch
            }
            val fetched = withContext(Dispatchers.IO) { ExploreFetch.fetch(source.imageUrl) }
            val bytes = when (fetched) {
                is ExploreFetch.Result.Ok -> fetched.bytes
                ExploreFetch.Result.Offline -> {
                    _uiState.update { it.copy(explore = it.explore.copy(traceBusy = false, traceMessage = OFFLINE_MESSAGE)) }
                    return@launch
                }
                is ExploreFetch.Result.Failed -> {
                    _uiState.update { it.copy(explore = it.explore.copy(traceBusy = false, traceMessage = "Could not load the image: ${fetched.reason}")) }
                    return@launch
                }
            }
            // Cache the source image for the sheet preview.
            val previewPath = withContext(Dispatchers.IO) {
                runCatching {
                    val file = java.io.File(ctx.cacheDir, "explore_preview_${source.id}.img")
                    file.writeBytes(bytes)
                    file.absolutePath
                }.getOrNull()
            }
            _uiState.update {
                it.copy(explore = it.explore.copy(tracePreviewPath = previewPath, traceProgressLabel = "Preparing image", traceProgress = 0.04f))
            }
            val ticker = launch {
                while (true) {
                    val p = com.example.inkstudio.engine.VtracerNative.progress()
                    // After vtracer reports done (4000) the engine callback drives the bar: parse and DrPTrace fit.
                    if (p in 1..3999) {
                        val phase = p / 1000
                        val frac = (p % 1000) / 1000f
                        val triple = when (phase) {
                            1 -> Triple("Tracing colours", 0.08f, 0.62f)
                            2 -> Triple("Fitting curves", 0.70f, 0.16f)
                            3 -> Triple("Cleaning up", 0.86f, 0.08f)
                            else -> Triple("Finishing", 0.94f, 0.06f)
                        }
                        _uiState.update {
                            it.copy(explore = it.explore.copy(traceProgressLabel = triple.first, traceProgress = triple.second + triple.third * frac))
                        }
                    }
                    delay(120)
                }
            }
            val outcome = withContext(Dispatchers.Default) {
                traceExploreImage(bytes, settings, fullQuality) { label, f ->
                    _uiState.update { it.copy(explore = it.explore.copy(traceProgressLabel = label, traceProgress = f)) }
                }
            }
            ticker.cancel()
            if (outcome == null) {
                _uiState.update { it.copy(explore = it.explore.copy(traceBusy = false, traceProgress = 0f, traceMessage = "Could not decode this image")) }
                return@launch
            }
            if (!outcome.ok || outcome.doc == null) {
                val msg = outcome.message.ifBlank { com.example.inkstudio.engine.TraceEngine.FAIL_MESSAGE }
                _uiState.update { it.copy(explore = it.explore.copy(traceBusy = false, traceProgress = 0f, traceMessage = msg)) }
                return@launch
            }
            val doc = outcome.doc
            val nativePart = if (outcome.nativeMs > 0L) ", vtracer ${outcome.nativeMs} ms" else ""
            val fitPart = if (outcome.totalPaths > 0) ", fit ${outcome.fitMs} ms (${outcome.refinedPaths}/${outcome.totalPaths} big paths)" else ""
            val line = "${doc.engine} · ${doc.pointCount} points · ${outcome.elapsedMs} ms$nativePart$fitPart · ${doc.width}×${doc.height} grid"
            _uiState.update {
                it.copy(
                    explore = it.explore.copy(
                        traceBusy = false, traceProgress = 1f, traceProgressLabel = "Done", traceDoc = doc,
                        traceEngineLine = line, traceName = source.displayTitle, traceMessage = "",
                        traceSettings = if (outcome.threshold in 1..254 && settings.mode != com.example.inkstudio.engine.TraceMode.COLOURS)
                            it.explore.traceSettings.copy(threshold = outcome.threshold, autoThreshold = false)
                        else it.explore.traceSettings
                    )
                )
            }
            announce("Traced ${doc.colourCount} colours, ${doc.pointCount} points")
        }
    }

    /** Saves the current Trace sheet result to Saved (only the Saved chip shows it). */
    fun saveTraceResult() {
        val s = _uiState.value
        val e = s.explore
        val doc = e.traceDoc ?: return
        val source = s.exploreSources.firstOrNull { it.id == e.traceSourceId } ?: return
        val name = e.traceName.trim().ifBlank { source.displayTitle }
        val asset = SavedAsset(
            id = VectorMath.uid("saved"),
            name = name,
            sourceId = source.id,
            sourceTitle = source.title,
            sourceDate = source.date,
            collection = source.collection,
            credit = source.credit,
            recordUrl = source.recordUrl,
            imageUrl = source.imageUrl,
            license = "CC0",
            licenseProof = source.licenseProof,
            mode = e.traceSettings.mode.name.replace('_', ' '),
            pointCount = doc.pointCount,
            palette = doc.palette,
            width = doc.width,
            height = doc.height,
            layers = doc.layers,
            engine = doc.engine,
            createdAt = System.currentTimeMillis()
        )
        val next = SavedAssetRules.add(s.savedAssets, asset)
        _uiState.update {
            it.copy(savedAssets = next, explore = it.explore.copy(traceSavedId = asset.id, traceMessage = "Saved to Saved · ${asset.colourLabel}"))
        }
        persistSaved(next)
        announce("Saved to Saved")
    }

    fun openSavedAsset(id: String) {
        _uiState.update { it.copy(explore = it.explore.copy(detailId = id, detailNameDraft = null, menuOpen = false)) }
    }

    fun closeSavedAsset() {
        _uiState.update { it.copy(explore = it.explore.copy(detailId = null, detailNameDraft = null, menuOpen = false)) }
    }

    fun setSavedNameDraft(name: String?) =
        _uiState.update { it.copy(explore = it.explore.copy(detailNameDraft = name)) }

    fun renameSavedAsset(id: String, name: String) {
        val next = SavedAssetRules.rename(_uiState.value.savedAssets, id, name)
        _uiState.update { it.copy(savedAssets = next, explore = it.explore.copy(detailNameDraft = null)) }
        persistSaved(next)
        announce("Renamed to ${name.trim()}")
    }

    fun deleteSavedAsset(id: String) {
        val next = SavedAssetRules.remove(_uiState.value.savedAssets, id)
        _uiState.update {
            it.copy(
                savedAssets = next,
                explore = it.explore.copy(detailId = if (it.explore.detailId == id) null else it.explore.detailId, menuOpen = false)
            )
        }
        persistSaved(next)
        announce("Deleted from Saved", undoable = false)
    }

    /** Writes the asset SVG to the export folder and opens the share sheet. */
    fun exportSavedAssetSvg(id: String) {
        val asset = SavedAssetRules.find(_uiState.value.savedAssets, id) ?: return
        val ctx = getApplication<Application>()
        val svg = com.example.inkstudio.engine.TraceSvg.ofAsset(asset)
        val file = com.example.inkstudio.data.ExportFiles.write(ctx, "${asset.name}-trace.svg", svg.toByteArray(Charsets.UTF_8))
        val ok = com.example.inkstudio.data.ExportFiles.share(ctx, listOf(file), "image/svg+xml", "Export SVG")
        announce(if (ok) "SVG exported" else "Could not share the SVG")
    }

    fun openMuseumRecord(url: String) {
        if (url.isBlank()) return
        val ctx = getApplication<Application>()
        runCatching {
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /**
     * Places a saved asset on the board again: one PATH node per layer, in a group when there is
     * more than one layer, at 60% of the board width and centred. Returns to the canvas.
     */
    fun placeSavedAssetOnCanvas(id: String) {
        val s = _uiState.value
        val asset = SavedAssetRules.find(s.savedAssets, id) ?: return
        if (asset.layers.isEmpty() || asset.width <= 0 || asset.height <= 0) return
        val ab = s.artboard
        val scale = (ab.width * 0.6f) / asset.width.toFloat()
        val boxW = asset.width * scale
        val boxH = asset.height * scale
        val ox = ab.x + (ab.width - boxW) / 2f
        val oy = ab.y + (ab.height - boxH) / 2f
        val sx = boxW / asset.width.toFloat()
        val sy = boxH / asset.height.toFloat()
        fun map(a: PathAnchor): PathAnchor = a.copy(
            x = ox + a.x * sx, y = oy + a.y * sy,
            inX = ox + a.inX * sx, inY = oy + a.inY * sy,
            outX = ox + a.outX * sx, outY = oy + a.outY * sy
        )
        // One node per paint (one per colour, or one ink node for B&W and line art): vtracer
        // splits one paint into many shapes, they all join the same compound path here, so a B&W
        // trace lands on the board as one clean vector path with no white box.
        val groupId = VectorMath.uid("tracedgrp")
        data class PaintGroup(val fillHex: String?, val strokeWidth: Float, val contours: MutableList<List<com.example.inkstudio.model.PathAnchor>>)
        val groups = LinkedHashMap<String, PaintGroup>()
        for (layer in asset.layers) {
            val key = layer.fillHex?.let { "f:$it" } ?: "s:${layer.strokeWidth}"
            val g = groups.getOrPut(key) { PaintGroup(layer.fillHex, layer.strokeWidth, ArrayList()) }
            for (p in layer.paths) if (p.anchors.size >= 2) g.contours.add(p.anchors)
        }
        val paints = groups.values.filter { it.contours.isNotEmpty() }
        val grouped = paints.size > 1
        val nodes = paints.mapIndexedNotNull { i, g ->
            val first = g.contours.first()
            SceneNode(
                id = VectorMath.uid("trace"),
                name = if (!grouped) asset.name else "${asset.name} ${i + 1}",
                type = NodeType.PATH,
                x = ox,
                y = oy,
                width = boxW,
                height = boxH,
                fill = FillValue(g.fillHex ?: "transparent"),
                strokeHex = if (g.fillHex == null) "#000000" else "transparent",
                strokeWidth = g.strokeWidth * scale,
                anchors = first.map(::map),
                extraContours = g.contours.drop(1).map { c -> c.map(::map) }.ifEmpty { null },
                evenOddFill = g.fillHex != null,
                closed = g.fillHex != null,
                artboardId = ab.id,
                groupId = if (grouped) groupId else null
            )
        }
        if (nodes.isEmpty()) return
        // Imported (traced) art is authored for white paper; flip dark inks on the dark board so a
        // B&W trace is visible instead of black-on-near-black.
        val placedNodes = if (s.themeDark) nodes.map { com.example.inkstudio.engine.InkOnDark.flipNodeInk(it, true) } else nodes
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes + placedNodes,
                groups = if (grouped) cur.groups + LayerGroup(groupId, asset.name) else cur.groups,
                selectedIds = placedNodes.map { it.id },
                destination = StudioDestination.CANVAS,
                activeSheet = null,
                editingTextNodeId = null,
                explore = cur.explore.copy(detailId = null, traceSourceId = null, traceDoc = null, menuOpen = false)
            )
        }
        fitBoard(announce = false)
        announce("Added ${asset.name} to canvas", undoable = true)
    }

    fun toggleSelectNode(id: String) {
        _uiState.update { s ->
            val node = s.nodes.firstOrNull { it.id == id } ?: return@update s
            val ids = node.groupId?.let { gid -> LayerTree.descendantNodeIds(s.nodes, s.groups, gid).toList() } ?: listOf(id)
            val next = if (id in s.selectedIds) s.selectedIds - ids.toSet() else (s.selectedIds + ids).distinct()
            s.copy(selectedIds = next, editingTextNodeId = null)
        }
    }

    /** Tapping a layer row adds or removes its nodes. A group row uses all its descendants. */
    fun toggleLayerSelection(target: LayerTarget) {
        _uiState.update { s ->
            val ids = targetNodeIds(target, s)
            if (ids.isEmpty()) return@update s
            val allSelected = ids.all { it in s.selectedIds }
            val next = if (allSelected) s.selectedIds - ids.toSet() else (s.selectedIds + ids).distinct()
            s.copy(selectedIds = next, editingTextNodeId = null)
        }
    }

    fun selectOnlyLayer(target: LayerTarget) {
        _uiState.update { s ->
            val ids = targetNodeIds(target, s)
            s.copy(selectedIds = ids, editingTextNodeId = null)
        }
    }

    private fun targetNodeIds(target: LayerTarget, s: StudioUiState): List<String> =
        target.groupId?.let { LayerTree.descendantNodeIds(s.nodes, s.groups, it).toList() }
            ?: target.nodeId?.let { listOf(it) }
            ?: emptyList()

    fun renameLayer(target: LayerTarget, newName: String) {
        val name = newName.trim()
        if (name.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            if (target.groupId != null) {
                s.copy(groups = s.groups.map { if (it.id == target.groupId) it.copy(name = name) else it })
            } else {
                s.copy(nodes = s.nodes.map { if (it.id == target.nodeId) it.copy(name = name) else it })
            }
        }
    }

    fun toggleLayerVisibility(target: LayerTarget) {
        val ids = targetNodeIds(target, _uiState.value).toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val nextVisible = !s.nodes.filter { it.id in ids }.all { it.visible }
            s.copy(nodes = s.nodes.map { if (it.id in ids) it.copy(visible = nextVisible) else it })
        }
    }

    fun toggleLayerLocked(target: LayerTarget) {
        val ids = targetNodeIds(target, _uiState.value).toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val nextLocked = !s.nodes.filter { it.id in ids }.all { it.locked }
            s.copy(nodes = s.nodes.map { if (it.id in ids) it.copy(locked = nextLocked) else it })
        }
    }

    fun setLayerOpacity(target: LayerTarget, value: Float) {
        val ids = targetNodeIds(target, _uiState.value).toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id in ids) it.copy(opacity = value.coerceIn(0.05f, 1f)) else it })
        }
    }

    fun setLayerBlendMode(target: LayerTarget, mode: com.example.inkstudio.model.BlendModeType) {
        val ids = targetNodeIds(target, _uiState.value).toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id in ids) it.copy(blendMode = mode) else it })
        }
    }

    /** Moves a layer by visible rows. Positive is down the Layers panel. */
    fun moveLayerBy(nodeId: String, delta: Int) {
        val s = _uiState.value
        val visibleTopFirst = s.nodes
            .filter { it.artboardId == s.activeArtboardId || it.artboardId.isBlank() }
            .map { it.id }
            .asReversed()
        val next = LayerTree.moveBy(s.nodes, visibleTopFirst, nodeId, delta)
        if (next == s.nodes) return
        pushSnapshot()
        _uiState.update { it.copy(nodes = next) }
    }

    /** G3: the whole grip drag is one undo step. */
    private var layerDragBase: List<SceneNode>? = null

    fun beginLayerDrag(nodeId: String) {
        layerDragBase = _uiState.value.nodes
    }

    /** Live reorder while the grip is held; no undo step is pushed until the drop. */
    fun moveLayerByDuringDrag(nodeId: String, delta: Int) {
        val s = _uiState.value
        val visibleTopFirst = s.nodes
            .filter { it.artboardId == s.activeArtboardId || it.artboardId.isBlank() }
            .map { it.id }
            .asReversed()
        val next = LayerTree.moveBy(s.nodes, visibleTopFirst, nodeId, delta)
        if (next == s.nodes) return
        if (layerDragBase == null) pushSnapshot()
        _uiState.update { it.copy(nodes = next, canUndo = true, canRedo = false) }
    }

    /** Ends a grip drag: pushes the pre-drag order once and announces the new place. */
    fun endLayerDrag(nodeId: String) {
        val base = layerDragBase ?: return
        layerDragBase = null
        val cur = _uiState.value
        if (cur.nodes == base) return
        val baseSnap = EditorSnapshot(base, cur.selectedIds, cur.artboards, cur.activeArtboardId, cur.tokens, cur.groups, cur.pages, cur.stories, cur.paragraphStyles, cur.characterStyles, cur.groupStyles, cur.layerStates)
        if (history.head()?.snapshot != baseSnap) history.append(baseSnap, historyResources(baseSnap))
        val topFirst = cur.nodes
            .filter { it.artboardId == cur.activeArtboardId || it.artboardId.isBlank() }
            .map { it.id }
            .asReversed()
        val moved = cur.nodes.firstOrNull { it.id == nodeId }
        val pos = topFirst.indexOf(nodeId)
        if (moved != null && pos >= 0) announce("Moved ${moved.name} to ${pos + 1} of ${topFirst.size}")
        _uiState.update { it.copy(canUndo = true, canRedo = false) }
    }

    /**
     * Phase H3: drag a layer onto a group row. Moves the layer into that group,
     * expands the group and counts as one undo step. No-op when it is already inside.
     */
    fun moveLayerToGroup(nodeId: String, groupId: String) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        val group = s.groups.firstOrNull { it.id == groupId } ?: return
        if (node.groupId == groupId) return
        val next = LayerTree.moveIntoGroup(s.nodes, nodeId, groupId)
        if (next == s.nodes) return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = next,
                groups = cur.groups.map { if (it.id == groupId) it.copy(collapsed = false) else it }
            )
        }
        announce("Moved ${node.name} into ${group.name}")
    }

    fun setBatchVisibility(ids: Collection<String>, visible: Boolean) {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id in idSet) it.copy(visible = visible) else it })
        }
        announce(if (visible) "Shown ${idSet.size} layers" else "Hidden ${idSet.size} layers")
    }

    fun setBatchLocked(ids: Collection<String>, locked: Boolean) {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id in idSet) it.copy(locked = locked) else it })
        }
        announce(if (locked) "Locked ${idSet.size} layers" else "Unlocked ${idSet.size} layers")
    }

    fun deleteLayersByIds(ids: Collection<String>) {
        val idSet = ids.toSet()
        if (idSet.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val nextNodes = s.nodes.filterNot { it.id in idSet }
            s.copy(
                nodes = nextNodes,
                groups = LayerTree.pruneGroups(s.groups, nextNodes),
                selectedIds = s.selectedIds.filterNot { it in idSet },
                editingTextNodeId = s.editingTextNodeId?.takeUnless { it in idSet }
            )
        }
        announce("Deleted ${idSet.size} layers")
    }

    fun setEditingTextNode(nodeId: String?) {
        val s0 = _uiState.value
        // Phase G2: editing a text frame edits its story. The whole edit is one undo step.
        val frame = nodeId?.let { id -> s0.nodes.firstOrNull { it.id == id && it.storyId != null } }
        if (frame != null && s0.editingTextNodeId != nodeId) pushSnapshot()
        _uiState.update { it.copy(editingTextNodeId = nodeId, linkCandidate = null) }
    }

    fun commitTextEdit(nodeId: String, newText: String) {
        _uiState.update { s ->
            val node = s.nodes.firstOrNull { it.id == nodeId } ?: return@update s
            val storyId = node.storyId
            if (storyId != null) {
                // A frame edits its story; the box is separate from the text.
                s.copy(stories = s.stories.map { if (it.id == storyId) it.copy(text = newText) else it })
            } else {
                val nextNodes = s.nodes.map { n ->
                    if (n.id == nodeId) n.copy(text = newText, name = newText.take(22).ifBlank { "Text" }) else n
                }
                s.copy(nodes = nextNodes)
            }
        }
    }

    // ------------------------------------------------------------------
    // Phase G2: text frames, story links and the flow
    // ------------------------------------------------------------------

    /** Story text shown by a frame, or the plain text of a text layer. */
    fun storyTextOf(s: StudioUiState, node: SceneNode): String =
        node.storyId?.let { id -> s.stories.firstOrNull { it.id == id }?.text } ?: node.text.orEmpty()

    /** Flows for every story right now (same engine the canvas draws with). */
    fun textFlowsNow(): Map<String, com.example.inkstudio.data.StoryFlow> {
        val s = _uiState.value
        return TextFlow.flowsOf(s.stories, s.nodes)
    }

    /** Phase G2: link a frame to the next frame of its story (same page or another page). One undo step. */
    fun linkFrameToNext(fromFrameId: String, toFrameId: String? = null) {
        val s = _uiState.value
        val from = s.nodes.firstOrNull { it.id == fromFrameId } ?: return
        if (from.type != NodeType.TEXT || from.storyId.isNullOrBlank()) {
            announce("Select a text frame to link")
            return
        }
        val to = toFrameId ?: s.linkCandidate?.newFrameId ?: return
        val target = s.nodes.firstOrNull { it.id == to } ?: return
        if (to == fromFrameId || target.type != NodeType.TEXT || target.storyId.isNullOrBlank()) return
        val fromStory = from.storyId
        val oldStoryId = target.storyId
        var nextStories = s.stories
        if (oldStoryId != fromStory) {
            val oldStory = s.stories.firstOrNull { it.id == oldStoryId }
            if (oldStory != null && oldStory.text.isNotEmpty()) {
                announce("That frame already holds a story")
                return
            }
            // The new frame joins the story of the frame it follows; its empty story goes away.
            nextStories = s.stories.filterNot { it.id == oldStoryId }
        }
        pushSnapshot()
        _uiState.update { st ->
            st.copy(
                nodes = st.nodes.map { n ->
                    when (n.id) {
                        fromFrameId -> n.copy(nextFrameId = to)
                        to -> n.copy(storyId = fromStory)
                        else -> n
                    }
                },
                stories = nextStories,
                linkCandidate = null
            )
        }
        announce("Linked frames")
    }

    /** Phase G2: the chip action. Links the offered full frame to the new frame. */
    fun acceptFrameLink() {
        val c = _uiState.value.linkCandidate ?: return
        linkFrameToNext(c.fromFrameId, c.newFrameId)
    }

    fun dismissFrameLink() {
        _uiState.update { it.copy(linkCandidate = null) }
    }

    /** Phase G2: remove the link from a frame. The rest of the story becomes overset there. One undo step. */
    fun unlinkFrame(frameId: String) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == frameId } ?: return
        if (node.nextFrameId == null) return
        pushSnapshot()
        _uiState.update { st ->
            st.copy(
                nodes = st.nodes.map { if (it.id == frameId) it.copy(nextFrameId = null) else it },
                linkCandidate = null
            )
        }
        announce("Link removed")
    }

    fun commitLiveNodeMutation(recordHistory: Boolean, transform: (List<SceneNode>) -> List<SceneNode>) {
        val s0 = _uiState.value
        val orig = repeatBase
        val base = repeatBaseNodes
        if (s0.repeatOpen && s0.repeatLive && orig != null && base != null) {
            // Step and repeat live mode: dragging the object on the board sets the
            // offset and the copies follow; the original returns to its place.
            val moved = transform(base).firstOrNull { it.id == orig.id }
            if (moved != null) {
                val dx = moved.x - orig.x
                val dy = moved.y - orig.y
                if (dx != 0f || dy != 0f) {
                    _uiState.update { it.copy(repeatDx = dx, repeatDy = dy) }
                    refreshRepeatPreview()
                    return
                }
            }
        }
        if (recordHistory) pushSnapshot()
        _uiState.update { s -> s.copy(nodes = transform(s.nodes)) }
        refreshLivePreviews()
    }

    fun updateSelectedNode(recordHistory: Boolean = true, updater: (SceneNode) -> SceneNode) {
        if (_uiState.value.selectedIds.isEmpty()) return
        if (recordHistory) pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id in s.selectedIds) updater(it) else it })
        }
        refreshLivePreviews()
    }

    // --- Real HTML blocks (beUI / blocks.so) ---

    fun setCanvasSize(widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        canvasMeasured = true
        _uiState.update { s ->
            if (abs(s.canvasWidthDp - widthDp) < 0.5f && abs(s.canvasHeightDp - heightDp) < 0.5f) s
            else s.copy(canvasWidthDp = widthDp, canvasHeightDp = heightDp)
        }
        applyPendingFitIfReady()
    }

    fun dropHtmlBlock(record: HtmlBlockRecord) {
        val s = _uiState.value
        val zone = HtmlBlockRules.dropZone(s.artboard, s.viewport, s.canvasWidthDp, s.canvasHeightDp)
        val existing = s.nodes.filter {
            !it.htmlBlockId.isNullOrBlank() && (it.artboardId == s.activeArtboardId || it.artboardId.isBlank())
        }
        val benchoSlug = if (record.brand == "bencho" || record.id.startsWith("bencho-")) {
            record.id.removePrefix("bencho-")
        } else null
        val fitClass = com.example.inkstudio.data.BlockFitClasses.classFor(record, null)
        val node = HtmlBlockRules.buildHtmlBlockNode(
            recordId = record.id,
            recordName = record.name,
            artboardId = s.activeArtboardId,
            zone = zone,
            existing = existing,
            benchoBlock = benchoSlug,
            artboard = s.artboard,
            fitClass = fitClass
        )
        pushSnapshot()
        val dropZoom = minOf(s.viewport.zoom, HtmlBlockRules.DROP_ZOOM).coerceAtLeast(0.25f)
        recordRecentBlock(record.id)
        _uiState.update { it.copy(
            nodes = it.nodes + node,
            viewport = it.viewport.copy(zoom = dropZoom, panX = 0f, panY = 0f),
            selectedIds = listOf(node.id),
            destination = StudioDestination.CANVAS,
            activeSheet = null,
            blockDomSnapshots = it.blockDomSnapshots - node.id,
            pendingNaturalFit = if (fitClass == com.example.inkstudio.data.BlockFitClass.COMPACT) it.pendingNaturalFit + node.id else it.pendingNaturalFit,
            atomPick = null,
            atomModeNodeId = null,
            atomSelectedId = null,
            atomInlineEdit = null
        ) }
        announce("Added ${record.name} block")
    }

    /** Fit action for live blocks: LAYOUT fills the board; COMPACT Fit centres at natural size, Fill fills the board. */
    fun fitBlockToBoard(nodeId: String, fill: Boolean) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.htmlBlockId.isNullOrBlank()) return
        val board = s.artboards.firstOrNull { it.id == (node.artboardId.ifBlank { s.activeArtboardId }) } ?: s.artboard
        val box = s.blockContentBox[nodeId]
        val record = s.htmlBlocks.firstOrNull { it.id == node.htmlBlockId }
        val fitClass = if (record != null) {
            com.example.inkstudio.data.BlockFitClasses.classFor(record, box)
        } else com.example.inkstudio.data.BlockFitClass.LAYOUT
        val natural = box?.w ?: (com.example.inkstudio.engine.HtmlBlockRules.DEFAULT_WIDTH)
        val bw = when {
            fitClass == com.example.inkstudio.data.BlockFitClass.LAYOUT -> board.width
            fill -> board.width
            else -> natural.coerceAtMost(board.width)
        }.coerceAtLeast(12f)
        val bh = if (box != null && box.w >= 1f && box.h >= 1f) {
            (box.h * bw / box.w).coerceAtLeast(8f)
        } else node.height * (bw / node.width.coerceAtLeast(1f))
        val bx = if (fitClass == com.example.inkstudio.data.BlockFitClass.LAYOUT || fill) {
            board.x
        } else board.x + (board.width - bw) / 2f
        val by = node.y.coerceIn(board.y, maxOf(board.y, board.y + board.height - bh))
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { if (it.id == nodeId) it.copy(x = bx, y = by, width = bw, height = bh) else it },
                pendingNaturalFit = cur.pendingNaturalFit - nodeId,
                selectedIds = listOf(nodeId)
            )
        }
        val label = when {
            fitClass == com.example.inkstudio.data.BlockFitClass.LAYOUT -> "Fit to board"
            fill -> "Filled board width"
            else -> "Fit content"
        }
        announce(label)
    }

    /** Inspector width edit for a live block: width and derived height change in one update. */
    fun setBlockWidth(nodeId: String, width: Float) {
        val w = width.coerceIn(12f, 4000f)
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        val box = s.blockContentBox[nodeId]
        val h = if (box != null && box.w >= 1f && box.h >= 1f) {
            maxOf(8f, box.h * w / box.w)
        } else node.height * (w / node.width.coerceAtLeast(1f))
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { if (it.id == nodeId) it.copy(width = w, height = h) else it },
                pendingNaturalFit = cur.pendingNaturalFit - nodeId
            )
        }
    }

    // --- Web blockAtoms engine results, atom picking and atom edits ---

    fun updateBlockEngineState(
        nodeId: String,
        natH: Float,
        atoms: List<BlockAtom>,
        pieceIds: Map<String, String>,
        contentBox: com.example.inkstudio.model.BlockContentBox? = null
    ) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.pieceClip != null) return
        var nextNodes = s.nodes
        var changedNodes = false
        if (pieceIds.isNotEmpty() && pieceIds != node.pieceIds) {
            nextNodes = nextNodes.map { if (it.id == nodeId) it.copy(pieceIds = pieceIds) else it }
            changedNodes = true
        }
        val target = nextNodes.firstOrNull { it.id == nodeId } ?: node
        val box = contentBox?.takeIf { it.w >= 1f && it.h >= 1f }
        // Settle a freshly dropped COMPACT block at natural size once measured.
        if (box != null && nodeId in s.pendingNaturalFit) {
            val board = s.artboards.firstOrNull { it.id == (target.artboardId.ifBlank { s.activeArtboardId }) } ?: s.artboard
            val naturalW = box.w.coerceAtMost(board.width).coerceAtLeast(12f)
            val naturalH = maxOf(8f, box.h * naturalW / box.w)
            val nx = board.x + (board.width - naturalW) / 2f
            val ny = target.y.coerceIn(board.y, maxOf(board.y, board.y + board.height - naturalH))
            nextNodes = nextNodes.map {
                if (it.id == nodeId) it.copy(x = nx, y = ny, width = naturalW, height = naturalH) else it
            }
            changedNodes = true
        } else {
            val currentBox = box ?: s.blockContentBox[nodeId]
            val h = if (currentBox != null && currentBox.w >= 1f && currentBox.h >= 1f) {
                maxOf(8f, currentBox.h * target.width / currentBox.w)
            } else if (natH >= 1f && natH < 4200f) {
                maxOf(8f, natH * (target.width / 520f))
            } else null
            if (h != null && abs(h - target.height) > 1f) {
                nextNodes = nextNodes.map { if (it.id == nodeId) it.copy(height = h) else it }
                changedNodes = true
            }
        }
        val atomsChanged = s.blockAtoms[nodeId] != atoms
        val natChanged = s.blockAtomNatH[nodeId] != natH
        val boxChanged = contentBox != null && s.blockContentBox[nodeId] != contentBox
        if (!changedNodes && !atomsChanged && !natChanged && !boxChanged) return
        _uiState.update { cur ->
            val pick = cur.atomPick
            val freshPick = if (pick != null && pick.nodeId == nodeId) {
                atoms.firstOrNull { it.id == pick.atomId }?.let { pick.copy(atom = it) } ?: pick
            } else pick
            cur.copy(
                nodes = if (changedNodes) nextNodes else cur.nodes,
                blockAtoms = if (atomsChanged) cur.blockAtoms + (nodeId to atoms) else cur.blockAtoms,
                blockAtomNatH = if (natChanged) cur.blockAtomNatH + (nodeId to natH) else cur.blockAtomNatH,
                blockContentBox = if (boxChanged) cur.blockContentBox + (nodeId to contentBox!!) else cur.blockContentBox,
                pendingNaturalFit = cur.pendingNaturalFit - nodeId,
                atomPick = freshPick
            )
        }
    }

    /** Web LKLayer openAtoms: select the block, enter atom mode and clear any old piece. */
    fun enterAtomMode(nodeId: String) {
        _uiState.update {
            it.copy(
                selectedIds = listOf(nodeId),
                atomModeNodeId = nodeId,
                atomSelectedId = null,
                atomPick = null,
                atomInlineEdit = null
            )
        }
    }

    fun exitAtomMode() {
        _uiState.update {
            it.copy(atomModeNodeId = null, atomSelectedId = null, atomPick = null, atomInlineEdit = null)
        }
    }

    /** Web LKLayer.beginInlineText: pick a text atom and edit its text on the canvas. */
    fun beginAtomTextEdit(nodeId: String, atomId: String) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.htmlBlockId.isNullOrBlank() || node.pieceClip != null) return
        val atom = s.blockAtoms[nodeId]?.firstOrNull { it.id == atomId } ?: return
        val initial = node.atomEdits[atomId]?.text ?: atom.text
        _uiState.update {
            it.copy(
                selectedIds = listOf(nodeId),
                atomModeNodeId = nodeId,
                atomSelectedId = atomId,
                atomPick = AtomPick(nodeId, atomId, atom),
                atomInlineEdit = AtomInlineEdit(nodeId, atomId, initial)
            )
        }
    }

    /** Web LKLayer commit: write the edited text to atomEdits and close the inline editor. */
    fun commitAtomTextEdit(nodeId: String, atomId: String, value: String) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId }
        val atom = s.blockAtoms[nodeId]?.firstOrNull { it.id == atomId }
        val text = value.replace(Regex("\\s+"), " ").trim()
        if (node != null && atom != null && text.isNotEmpty()) {
            val current = node.atomEdits[atomId]?.text
            val original = atom.text.replace(Regex("\\s+"), " ").trim()
            if (text != (current ?: original)) {
                setAtomText(nodeId, atomId, text, AtomFingerprint(atom.tag, original, atom.kind))
            }
        }
        _uiState.update {
            val e = it.atomInlineEdit
            if (e != null && e.nodeId == nodeId && e.atomId == atomId) it.copy(atomInlineEdit = null) else it
        }
    }

    fun cancelAtomTextEdit() {
        _uiState.update { it.copy(atomInlineEdit = null) }
    }

    /**
     * Web LKLayer explodeBlock: replace one live block with clipped clones of
     * itself, one per measured atom (except the page background). Each clone
     * renders the same web block page inside its own atom rect.
     */
    fun separateBlock(nodeId: String) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.htmlBlockId.isNullOrBlank() || node.pieceClip != null) return
        val rects = s.blockAtoms[nodeId].orEmpty()
            .filter { it.id != "bg" && it.w >= 10f && it.h >= 8f }
        if (rects.isEmpty()) {
            announce("Block parts are still loading")
            return
        }
        val scale = node.width / 520f
        val stamp = System.currentTimeMillis().toString(36)
        val made = rects.mapIndexed { i, atom ->
            val px = node.x + atom.x * scale
            val py = node.y + atom.y * scale
            node.copy(
                id = "u$stamp$i",
                name = if (node.name.isNotBlank()) "${node.name} ${atom.id}" else atom.id,
                x = Math.round(px * 10f) / 10f,
                y = Math.round(py * 10f) / 10f,
                width = maxOf(14f, Math.round(atom.w * scale).toFloat()),
                height = maxOf(10f, Math.round(atom.h * scale).toFloat()),
                groupId = null,
                pieceClip = PieceClip(atom.x, atom.y, atom.w, atom.h, blockW = node.width, blockH = node.height)
            )
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.filter { it.id != nodeId } + made,
                selectedIds = emptyList(),
                atomModeNodeId = null,
                atomSelectedId = null,
                atomPick = null,
                atomInlineEdit = null,
                blockAtoms = cur.blockAtoms - nodeId,
                blockDomSnapshots = cur.blockDomSnapshots - nodeId
            )
        }
        announce("Ungrouped block into pieces")
    }

    /** A real tap hit an atom inside the live block: pick it and show the Inspector. */
    fun pickBlockAtom(nodeId: String, atomId: String) {
        val s = _uiState.value
        val atom = s.blockAtoms[nodeId]?.firstOrNull { it.id == atomId }
        _uiState.update {
            it.copy(
                selectedIds = listOf(nodeId),
                atomModeNodeId = nodeId,
                atomSelectedId = atomId,
                atomPick = if (atom != null) AtomPick(nodeId, atomId, atom) else it.atomPick,
                atomInlineEdit = null,
                activeSheet = SheetTab.INSPECTOR
            )
        }
    }

    fun clearAtomPick() {
        _uiState.update { it.copy(atomPick = null, atomSelectedId = null, atomInlineEdit = null) }
    }

    /** Web App.tsx handleAtomEdit: merge a patch into the piece, pin the first fingerprint. */
    fun updateAtomEdit(
        nodeId: String,
        atomId: String,
        recordHistory: Boolean = true,
        cssSet: Boolean = false,
        css: Map<String, String>? = null,
        textSet: Boolean = false,
        text: String? = null,
        iconSet: Boolean = false,
        icon: String? = null,
        srcSet: Boolean = false,
        src: String? = null,
        motionSet: Boolean = false,
        motion: PieceMotion? = null,
        fp: AtomFingerprint? = null
    ) {
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        val prev = node.atomEdits[atomId] ?: AtomEdit()
        val merged = AtomEdit(
            css = if (cssSet) css else prev.css,
            text = if (textSet) text else prev.text,
            icon = if (iconSet) icon else prev.icon,
            src = if (srcSet) src else prev.src,
            fp = prev.fp ?: fp,
            motion = if (motionSet) motion else prev.motion
        )
        val cleaned = merged.copy(
            css = merged.css?.takeIf { it.isNotEmpty() },
            icon = merged.icon?.takeIf { it.isNotBlank() },
            src = merged.src?.takeIf { it.isNotBlank() }
        )
        if (recordHistory) pushSnapshot()
        _uiState.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id != nodeId) n else n.copy(atomEdits = n.atomEdits + (atomId to cleaned))
                }
            )
        }
    }

    fun setAtomCss(nodeId: String, atomId: String, prop: String, value: String?) {
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        val css = (node.atomEdits[atomId]?.css ?: emptyMap()).toMutableMap()
        if (value == null) css.remove(prop) else css[prop] = value
        updateAtomEdit(nodeId, atomId, cssSet = true, css = css.ifEmpty { null })
    }

    fun setAtomText(nodeId: String, atomId: String, value: String, fp: AtomFingerprint?) {
        updateAtomEdit(nodeId, atomId, textSet = true, text = value.ifEmpty { null }, fp = fp)
    }

    fun setAtomIcon(nodeId: String, atomId: String, icon: String?, fp: AtomFingerprint?) {
        updateAtomEdit(nodeId, atomId, iconSet = true, icon = icon, fp = fp)
    }

    fun setAtomSrc(nodeId: String, atomId: String, src: String?) {
        updateAtomEdit(nodeId, atomId, srcSet = true, src = src)
    }

    fun setAtomMotion(nodeId: String, atomId: String, motion: PieceMotion?) {
        updateAtomEdit(nodeId, atomId, motionSet = true, motion = motion)
    }

    fun updateBlockDomState(nodeId: String, snapshot: BlockDomSnapshot) {
        _uiState.update { s ->
            if (s.blockDomSnapshots[nodeId] == snapshot) return@update s
            s.copy(blockDomSnapshots = s.blockDomSnapshots + (nodeId to snapshot))
        }
    }

    fun openHtmlBlockSource(nodeId: String) {
        val context = getApplication<Application>()
        val node = _uiState.value.nodes.firstOrNull { it.id == nodeId } ?: return
        val record = HtmlBlockCatalogue.find(context, node.htmlBlockId) ?: return
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { HtmlBlockCatalogue.sourceHtml(context, record) }
            _uiState.update {
                it.copy(
                    sourcePanelNodeId = nodeId,
                    sourcePanelText = text,
                    sourcePanelTitle = record.name,
                    sourcePanelMeta = "${record.brandLabel} / ${record.slug}.html"
                )
            }
        }
    }

    fun closeSourcePanel() {
        _uiState.update { it.copy(sourcePanelNodeId = null) }
    }

    fun addNode(node: SceneNode, selectNew: Boolean = true) {
        val active = _uiState.value.activeArtboardId
        val owned = ArtboardScene.assign(listOf(node), active).first()
        val storyId = owned.storyId
        pushSnapshot()
        _uiState.update { s ->
            val nextNodes = s.nodes + owned
            val nextStories = if (storyId != null && s.stories.none { it.id == storyId }) {
                s.stories + TextStory(storyId, owned.text.orEmpty())
            } else s.stories
            // Phase G2: a frame drawn next to a full frame offers the one-tap link chip.
            val candidate = if (storyId != null) {
                TextFlow.linkCandidate(TextFlow.frameOf(owned)!!, nextNodes, nextStories)
                    ?.let { FrameLinkCandidate(it, owned.id) }
            } else s.linkCandidate
            s.copy(
                nodes = nextNodes,
                stories = nextStories,
                selectedIds = if (selectNew) listOf(owned.id) else s.selectedIds,
                linkCandidate = candidate
            )
        }
    }

    fun addNodes(
        newNodes: List<SceneNode>,
        label: String? = null,
        newGroups: List<LayerGroup> = emptyList()
    ) {
        if (newNodes.isEmpty()) return
        val active = _uiState.value.activeArtboardId
        val owned = ArtboardScene.assign(newNodes, active)
        pushSnapshot()
        _uiState.update { s ->
            val nodes = s.nodes + owned
            s.copy(
                nodes = nodes,
                groups = if (newGroups.isEmpty()) s.groups else LayerTree.pruneGroups(s.groups + newGroups, nodes),
                selectedIds = owned.map { it.id }
            )
        }
        if (label != null) announce(label)
    }

    fun insertKit(kit: KitDefinition) {
        val ab = _uiState.value.artboard
        val created = kit.buildNodes(_uiState.value.tokens, ab.x + ab.width / 2f, ab.y + ab.height / 2f)
        addNodes(created, "Inserted ${kit.name}")
        openSheet(null)
    }

    /** Drops a web Icons mark as a real path on the active board. */
    private fun variantLabel(ov: Map<String, JsonElement>): String {
        val first = ov.values.firstOrNull() as? JsonPrimitive ?: return "Original"
        val id = first.contentOrNull ?: return "Original"
        val entry = com.example.inkstudio.ui.studio.WebIcons.entries(getApplication()).firstOrNull { it.id == id }
        return entry?.name ?: "Original"
    }

    /** Web App.tsx handleCycleVariant: cycle the selected node through its variant group's icon overrides. */
    fun cycleVariant(dir: Int) {
        val s = _uiState.value
        val sel = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: return
        val gid = sel.variantGroupId ?: return
        val group = s.nodes.filter { it.variantGroupId == gid }
        val configs = mutableListOf<Map<String, JsonElement>>()
        group.forEach { m ->
            if (configs.none { it.toString() == m.iconOverrides.toString() }) configs.add(m.iconOverrides)
        }
        if (configs.size < 2) return
        val cur = sel.iconOverrides.toString()
        val at = configs.indexOfFirst { it.toString() == cur }.coerceAtLeast(0)
        val pick = configs[((at + dir) % configs.size + configs.size) % configs.size]
        val label = variantLabel(pick)
        pushSnapshot()
        _uiState.update { st ->
            st.copy(nodes = st.nodes.map { n -> if (n.id == sel.id) n.copy(iconOverrides = pick) else n })
        }
        announce("Switched variant to $label")
    }

    /** Web SwapIconSheet path pick: replace a path's anchors with a catalog icon. */
    fun swapSelectedIcon(iconId: String, nodeId: String? = null) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull {
            it.type == NodeType.PATH && (if (nodeId != null) it.id == nodeId else it.id in s.selectedIds)
        } ?: return
        val entry = com.example.inkstudio.ui.studio.WebIcons.entries(getApplication())
            .firstOrNull { it.id == iconId } ?: return
        if (entry.anchors.isEmpty()) return
        val sx = if (node.width > 0f) node.width / 96f else 1f
        val sy = if (node.height > 0f) node.height / 96f else 1f
        val anchors = entry.anchors.map { a ->
            PathAnchor(
                id = a.id,
                x = a.x * sx,
                y = a.y * sy,
                inX = a.inX * sx,
                inY = a.inY * sy,
                outX = a.outX * sx,
                outY = a.outY * sy,
                mode = if (a.mode == "smooth") AnchorMode.SMOOTH else AnchorMode.CORNER
            )
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id == node.id) {
                    n.copy(
                        anchors = anchors,
                        anchorsModified = true,
                        closed = false,
                        name = entry.name,
                        iconId = entry.id
                    )
                } else n
            })
        }
        announce("Swapped icon to ${entry.name}")
    }

    fun insertIconPath(name: String, anchors: List<PathAnchor>) {
        if (anchors.isEmpty()) return
        val state = _uiState.value
        val ab = state.artboard
        val node = SceneNode(
            id = VectorMath.uid("icon"),
            name = name,
            type = NodeType.PATH,
            x = ab.x + ab.width / 2f - 48f,
            y = ab.y + ab.height / 2f - 48f,
            width = 96f,
            height = 96f,
            fill = FillValue("transparent"),
            strokeHex = state.activeColorHex,
            strokeWidth = 8f,
            closed = false,
            anchors = anchors,
            anchorsModified = true,
            iconId = com.example.inkstudio.ui.studio.WebIcons.entries(getApplication())
                .firstOrNull { it.name == name }?.id
        )
        addNode(node)
        openSheet(null)
        announce("Added $name icon")
    }

    /** Drops one dotted brand icon on the active board as an editable vector layer. */
    fun insertDottedIcon(name: String) {
        val state = _uiState.value
        val ab = state.artboard
        val size = 96f
        val node = com.example.inkstudio.ui.theme.DottedVectors.node(
            name = name,
            x = ab.x + ab.width / 2f - size / 2f,
            y = ab.y + ab.height / 2f - size / 2f,
            size = size,
            colorHex = state.activeColorHex,
            id = VectorMath.uid("icon")
        ) ?: return
        addNode(node)
        openSheet(null)
        announce("Added $name icon")
    }

    /**
     * Web StudioSheet shapes tab dropShapeAtCenter: original size (112 x 112,
     * line 160 x 4), board centre, active colour, 8 px radius on rectangle and
     * a goo effect on the organic blob. Adds the real path anchors and selects it.
     */
    fun dropWebShape(shapeId: String, label: String) {
        val state = _uiState.value
        val ab = state.artboard
        val w = if (shapeId == "line") 160f else 112f
        val h = if (shapeId == "line") 4f else 112f
        val type = when (shapeId) {
            "polygon" -> NodeType.POLYGON
            "ellipse" -> NodeType.ELLIPSE
            "star" -> NodeType.STAR
            "line" -> NodeType.LINE
            "blob" -> NodeType.BLOB
            else -> NodeType.RECT
        }
        val line = shapeId == "line"
        val blob = shapeId == "blob"
        val raw = SceneNode(
            id = VectorMath.uid(shapeId),
            name = label,
            type = type,
            x = Math.round(ab.x + ab.width / 2f - w / 2f).toFloat(),
            y = Math.round(ab.y + ab.height / 2f - h / 2f).toFloat(),
            width = w,
            height = h,
            fill = FillValue(if (line) "transparent" else state.activeColorHex),
            strokeHex = if (line) state.activeColorHex else "transparent",
            strokeWidth = if (line) state.tokens.strokeWidth.coerceAtLeast(1f) else 0f,
            cornerRadius = if (shapeId == "rect") state.tokens.radius else 0f,
            sides = if (shapeId == "polygon") state.polygonSides else 6,
            pointsCount = 5,
            innerRadius = 0.45f,
            closed = !line,
            effects = if (blob) listOf(MotionAtomType.METABALL_GOO) else emptyList()
        )
        val anchors = VectorMath.nodeToAnchors(raw).first
        val node = raw.copy(anchors = anchors)
        addNode(node)
        selectTool(ToolId.SELECT)
        if (!state.stayOpenOnDrop) openSheet(null)
        announce(if (state.stayOpenOnDrop) "Added $label (kept open)" else "Added $label to board")
    }

    fun setInspectorSubTab(tab: InspectorSubTab) {
        _uiState.update { it.copy(inspectorSubTab = tab) }
    }

    fun toggleNudgePad() {
        _uiState.update { it.copy(nudgePadVisible = !it.nudgePadVisible) }
    }

    fun setNudgePadVisible(visible: Boolean) {
        _uiState.update { it.copy(nudgePadVisible = visible) }
    }

    fun cycleNudgeStep() {
        val steps = listOf(1f, 4f, 8f, 16f)
        val cur = _uiState.value.nudgeStepPx
        val idx = steps.indexOfFirst { kotlin.math.abs(it - cur) < 0.25f }
        val next = steps[(idx + 1) % steps.size]
        _uiState.update { it.copy(nudgeStepPx = next) }
        announce("Nudge step ${next.roundToInt()}px")
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        _uiState.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id in ids && !n.locked) n.copy(x = n.x + dx, y = n.y + dy)
                    else n
                }
            )
        }
    }

    fun toggleStayOpenOnDrop() {
        val next = !_uiState.value.stayOpenOnDrop
        _uiState.update { it.copy(stayOpenOnDrop = next) }
        persistSettings()
        announce(if (next) "Drawer stays open when dropping items" else "Drawer closes after dropping")
    }

    fun toggleCompactToolStrip() {
        val next = !_uiState.value.compactToolStrip
        _uiState.update { it.copy(compactToolStrip = next) }
        persistSettings()
        announce(if (next) "Tool strip pinned" else "Tool strip hidden")
    }

    fun dropQuickItem(kind: QuickItemKind) {
        val s = _uiState.value
        val item = QuickFlowMath.createQuickItem(
            kind = kind,
            artboard = s.artboard,
            tokens = s.tokens,
            offsetIndex = s.nodes.size
        )
        val anchors = VectorMath.nodeToAnchors(item).first
        addNode(item.copy(anchors = anchors))
        selectTool(ToolId.SELECT)
        if (!s.stayOpenOnDrop) openSheet(null)
        announce("Added ${kind.label}")
    }

    fun batchFillSelected(hex: String) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = QuickFlowMath.applyBatchFill(s.nodes, ids, hex)) }
        recordRecentColor(hex)
        announce("Applied $hex to ${ids.size} layer(s)")
    }

    /** Applies one blend mode to every selected layer. */
    fun setSelectedBlendMode(mode: BlendModeType) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { n -> if (n.id in ids) n.copy(blendMode = mode) else n })
        }
        announce("Blend mode ${mode.label}")
    }

    fun setSelectedOpacity(value: Float) {
        if (_uiState.value.selectedIds.isEmpty()) return
        val v = value.coerceIn(0.05f, 1f)
        updateSelectedNode(true) { it.copy(opacity = v) }
    }

    fun cycleSelectedOpacity() {
        val s = _uiState.value
        val ids = s.selectedIds.toSet()
        if (ids.isEmpty()) return
        val first = s.nodes.firstOrNull { it.id in ids } ?: return
        val steps = listOf(1f, 0.75f, 0.5f, 0.25f)
        val curIdx = steps.indexOfFirst { kotlin.math.abs(it - first.opacity) < 0.08f }
        val nextOp = steps[(curIdx + 1) % steps.size]
        pushSnapshot()
        _uiState.update { cur -> cur.copy(nodes = QuickFlowMath.applyBatchOpacity(cur.nodes, ids, nextOp)) }
        announce("Opacity ${(nextOp * 100).roundToInt()}%")
    }

    fun batchOpacitySelected(opacity: Float, recordHistory: Boolean) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        if (recordHistory) pushSnapshot()
        _uiState.update { s -> s.copy(nodes = QuickFlowMath.applyBatchOpacity(s.nodes, ids, opacity)) }
    }

    fun batchRadiusSelected(radius: Float, recordHistory: Boolean) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        if (recordHistory) pushSnapshot()
        _uiState.update { s -> s.copy(nodes = QuickFlowMath.applyBatchRadius(s.nodes, ids, radius)) }
    }

    fun batchStrokeSelected(strokeWidth: Float, strokeHex: String? = null) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val resolvedHex = strokeHex ?: s.tokens.inkHex
            s.copy(nodes = QuickFlowMath.applyBatchStroke(s.nodes, ids, strokeWidth = strokeWidth, strokeHex = if (strokeWidth > 0f) resolvedHex else "transparent"))
        }
        announce(if (strokeWidth > 0f) "Stroke ${strokeWidth.roundToInt()}px" else "Stroke removed")
    }

    fun batchSpaceSelected(gap: Float, horizontal: Boolean) {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.size < 2) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = QuickFlowMath.applyBatchSpacing(s.nodes, ids, gap, horizontal)) }
        announce("Spaced ${gap.roundToInt()}px ${if (horizontal) "horizontally" else "vertically"}")
    }

    fun centerSelectedOnArtboard() {
        val s = _uiState.value
        val ids = s.selectedIds.toSet()
        if (ids.isEmpty()) return
        val ab = s.artboard
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id !in ids) n
                else n.copy(
                    x = ab.x + (ab.width - n.width) / 2f,
                    y = ab.y + (ab.height - n.height) / 2f
                )
            })
        }
        announce("Centered on artboard")
    }

    fun fullWidthSelected() {
        val s = _uiState.value
        val ids = s.selectedIds.toSet()
        if (ids.isEmpty()) return
        val ab = s.artboard
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n ->
                if (n.id !in ids) n
                else n.copy(x = ab.x + 16f, width = (ab.width - 32f).coerceAtLeast(32f))
            })
        }
        announce("Matched board width")
    }

    /** Web Images tab dropPlate: 240 x 150 image at board centre, corner 12. */
    fun insertPlate(assetFile: String, title: String) {
        val ab = _uiState.value.artboard
        viewModelScope.launch {
            val context = getApplication<Application>()
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = java.io.File(context.filesDir, "plates").apply { mkdirs() }
                    val target = java.io.File(dir, assetFile)
                    context.assets.open("plates/$assetFile").use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    target
                }.getOrNull()
            }
            if (file == null) {
                announce("Could not read that image")
                return@launch
            }
            val node = SceneNode(
                id = VectorMath.uid("img"),
                name = title,
                type = NodeType.IMAGE,
                x = Math.round(ab.x + ab.width / 2f - 120f).toFloat(),
                y = Math.round(ab.y + ab.height / 2f - 75f).toFloat(),
                width = 240f,
                height = 150f,
                fill = FillValue("#18181B"),
                cornerRadius = 12f,
                imageUri = Uri.fromFile(file).toString()
            )
            addNode(node)
            openSheet(null)
            announce("Added $title")
        }
    }

    /** Web Colors tab onUpdateNode({ blockProps.colors / color prop }). */
    fun setBlockColors(nodeId: String, colors: Map<String, String>, label: String? = null) {
        val state = _uiState.value
        val node = state.nodes.firstOrNull { it.id == nodeId } ?: return
        if (node.blockColors == colors) return
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map { if (it.id == nodeId) it.copy(blockColors = colors) else it })
        }
        val changed = colors.entries.firstOrNull { node.blockColors[it.key] != it.value }?.value
        if (changed != null) recordRecentColor(changed)
        if (label != null) announce(label)
    }

    /** Writes the active named board, then keeps the old project.json backup. */
    fun saveNow() {
        val state = _uiState.value
        viewModelScope.launch {
            persistState(state)
            announce("Project saved")
        }
    }

    // --- Named board files ---

    private fun uniqueBoardName(base: String, boards: List<BoardMeta>): String {
        val stem = base.trim().ifBlank { "Untitled board" }.take(56)
        if (boards.none { it.name.equals(stem, ignoreCase = true) }) return stem
        var n = 2
        while (boards.any { it.name.equals("$stem $n", ignoreCase = true) }) n++
        return "$stem $n"
    }

    private fun blankProject(state: StudioUiState, name: String): ProjectSnapshot {
        val artboard = Artboard(
            id = VectorMath.uid("ab"),
            name = name,
            width = 1080f,
            height = 1080f,
            backgroundHex = "transparent",
            group = "Canvas & Print",
            tags = listOf("canvas", "poster")
        )
        return ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = state.tokens,
            groups = emptyList(),
            motion = MotionSnapshot(
                durationMs = state.motion.durationMs,
                bpm = state.motion.bpm,
                beatSnap = state.motion.beatSnap,
                cutOnMotion = state.motion.cutOnMotion,
                loop = state.motion.loop
            ),
            outputs = state.outputs
        )
    }

    private fun applyBoard(file: BoardFile, boards: List<BoardMeta>, message: String) {
        stopPlaybackClock()
        history.clear()
        val project = file.project
        val activeId = project.activeArtboardId
            .takeIf { id -> project.artboards.any { it.id == id } }
            ?: project.artboards.firstOrNull()?.id
            ?: ""
        _uiState.update { s ->
            s.copy(
                nodes = project.nodes,
                artboards = ArtboardScene.sizedAll(project.artboards),
                activeArtboardId = activeId,
                tokens = project.tokens,
                groups = project.groups,
                pages = PageModel.normalize(ArtboardScene.sizedAll(project.artboards), project.pages),
                stories = project.stories,
                paragraphStyles = project.paragraphStyles,
                characterStyles = project.characterStyles,
                linkCandidate = null,
                pageSheetOpen = false,
                motion = project.motion.toState(),
                outputs = project.outputs,
                boards = boards,
                activeBoardId = file.id,
                selectedIds = emptyList(),
                activeSheet = null,
                editingTextNodeId = null,
                canUndo = false,
                canRedo = false
            )
        }
        announce(message)
    }

    fun openBoard(id: String) {
        val state = _uiState.value
        if (id.isBlank() || id == state.activeBoardId) return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val file = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    persistLocked(
                        context,
                        PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state))
                    )
                    BoardStore.loadBoard(context, id)
                }
            }
            if (file == null) {
                announce("Board file not found")
                return@launch
            }
            val boards = withContext(Dispatchers.IO) {
                val meta = BoardStore.metaOf(file)
                val next = state.boards.map { if (it.id == meta.id) meta else it }
                BoardStore.writeIndex(context, BoardIndex(next, meta.id))
                next
            }
            deletedBoardIds.remove(file.id)
            applyBoard(file, boards, "Opened ${file.name}")
        }
    }

    fun createBoard() {
        createBoardFromTemplate(com.example.inkstudio.data.BoardTemplate.BLANK)
    }

    fun createBoardFromTemplate(template: com.example.inkstudio.data.BoardTemplate) {
        val state = _uiState.value
        viewModelScope.launch {
            val context = getApplication<Application>()
            val baseName = if (template == com.example.inkstudio.data.BoardTemplate.BLANK) "Untitled board" else template.title
            val name = uniqueBoardName(baseName, state.boards)
            val artboard = Artboard(
                id = VectorMath.uid("ab"),
                name = name,
                width = template.width,
                height = template.height,
                backgroundHex = template.backgroundHex,
                group = template.group,
                tags = template.tags,
                device = template.device,
                deviceFinish = template.deviceFinish
            )
            val nodes = KitsRepository.createTemplateScene(template, state.tokens, artboard.id)
            val project = ProjectSnapshot(
                nodes = nodes,
                artboards = listOf(artboard),
                activeArtboardId = artboard.id,
                tokens = state.tokens,
                groups = emptyList(),
                motion = MotionSnapshot(
                    durationMs = state.motion.durationMs,
                    bpm = state.motion.bpm,
                    beatSnap = state.motion.beatSnap,
                    cutOnMotion = state.motion.cutOnMotion,
                    loop = state.motion.loop
                )
            )
            val now = System.currentTimeMillis()
            val file = BoardFile(
                id = VectorMath.uid("board"),
                name = name,
                savedAt = now,
                project = project
            )
            val boards = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    persistLocked(
                        context,
                        PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state))
                    )
                    BoardStore.saveBoard(context, file)
                    val meta = BoardStore.metaOf(file).copy(createdAt = now)
                    val next = state.boards + meta
                    BoardStore.writeIndex(context, BoardIndex(next, file.id))
                    next
                }
            }
            deletedBoardIds.remove(file.id)
            applyBoard(file, boards, if (template == com.example.inkstudio.data.BoardTemplate.BLANK) "New board started" else "Created ${template.title}")
        }
    }

    fun renameBoard(id: String, rawName: String) {
        val name = rawName.trim().take(60)
        if (name.isBlank()) return
        val state = _uiState.value
        if (state.boards.none { it.id == id }) return
        val nextBoards = state.boards.map { if (it.id == id) it.copy(name = name) else it }
        _uiState.update { s ->
            s.copy(
                boards = nextBoards,
                artboards = if (id == s.activeBoardId) {
                    s.artboards.mapIndexed { index, board -> if (index == 0) board.copy(name = name) else board }
                } else s.artboards
                , pages = if (id == s.activeBoardId) {
                    PageModel.normalize(s.artboards.mapIndexed { index, board -> if (index == 0) board.copy(name = name) else board }, s.pages)
                } else s.pages
            )
        }
        viewModelScope.launch {
            val context = getApplication<Application>()
            withContext(Dispatchers.IO) {
                boardIo.withLock {
                    if (id == _uiState.value.activeBoardId) {
                        persistLocked(
                            context,
                            PersistRequest(id, name, snapshotOf(_uiState.value))
                        )
                    } else {
                        BoardStore.renameBoard(context, id, name)
                        val index = BoardStore.readIndex(context) ?: return@withLock
                        val next = index.boards.map { if (it.id == id) it.copy(name = name) else it }
                        BoardStore.writeIndex(context, index.copy(boards = next))
                    }
                }
            }
            announce("Board renamed")
        }
    }

    fun duplicateBoard(id: String) {
        val state = _uiState.value
        val source = state.boards.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            val context = getApplication<Application>()
            val sourceProject = if (id == state.activeBoardId) {
                snapshotOf(state)
            } else {
                withContext(Dispatchers.IO) { BoardStore.loadBoard(context, id)?.project }
            }
            if (sourceProject == null) {
                announce("Board file not found")
                return@launch
            }
            val name = uniqueBoardName("${source.name} copy", state.boards)
            val copyProject = sourceProject.copy(
                artboards = sourceProject.artboards.mapIndexed { index, board ->
                    if (index == 0) board.copy(name = name) else board
                }
            )
            val now = System.currentTimeMillis()
            val copy = BoardFile(
                id = VectorMath.uid("board"),
                name = name,
                savedAt = now,
                project = copyProject
            )
            val boards = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    BoardStore.saveBoard(context, copy)
                    val meta = BoardStore.metaOf(copy).copy(createdAt = now)
                    val next = state.boards + meta
                    BoardStore.writeIndex(context, BoardIndex(next, state.activeBoardId))
                    next
                }
            }
            deletedBoardIds.remove(copy.id)
            _uiState.update { it.copy(boards = boards) }
            announce("Duplicated ${source.name}")
        }
    }

    fun deleteBoard(id: String) {
        val state = _uiState.value
        val target = state.boards.firstOrNull { it.id == id } ?: return
        val deletingActive = id == state.activeBoardId
        val remaining = state.boards.filterNot { it.id == id }
        deletedBoardIds.add(id)

        if (!deletingActive) {
            // Delete only this row. Do not write the other board files: the active
            // board may have unsaved edits, and its next autosave will keep them.
            _uiState.update { it.copy(boards = remaining) }
            viewModelScope.launch {
                val context = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    boardIo.withLock {
                        BoardStore.deleteBoard(context, id)
                        BoardStore.writeIndex(context, BoardIndex(remaining, state.activeBoardId))
                    }
                }
                announce("Deleted ${target.name}")
            }
            return
        }

        viewModelScope.launch {
            val context = getApplication<Application>()
            val loaded = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    BoardStore.deleteBoard(context, id)
                    if (remaining.isEmpty()) {
                        val name = "My first board"
                        val project = blankProject(state, name)
                        val now = System.currentTimeMillis()
                        val file = BoardFile(
                            id = VectorMath.uid("board"),
                            name = name,
                            savedAt = now,
                            project = project
                        )
                        BoardStore.saveBoard(context, file)
                        val index = BoardIndex(listOf(BoardStore.metaOf(file).copy(createdAt = now)), file.id)
                        BoardStore.writeIndex(context, index)
                        LoadedBoard(index, file)
                    } else {
                        val nextFile = remaining.firstNotNullOfOrNull { BoardStore.loadBoard(context, it.id) }
                        if (nextFile == null) {
                            val nextMeta = remaining.first()
                            val file = BoardFile(
                                id = nextMeta.id,
                                name = nextMeta.name,
                                savedAt = System.currentTimeMillis(),
                                project = blankProject(state, nextMeta.name)
                            )
                            BoardStore.saveBoard(context, file)
                            val index = BoardIndex(remaining, file.id)
                            BoardStore.writeIndex(context, index)
                            LoadedBoard(index, file)
                        } else {
                            val meta = BoardStore.metaOf(nextFile)
                            val boards = remaining.map { if (it.id == meta.id) meta else it }
                            val index = BoardIndex(boards, meta.id)
                            BoardStore.writeIndex(context, index)
                            LoadedBoard(index, nextFile)
                        }
                    }
                }
            }
            applyBoard(loaded.file, loaded.index.boards, "Deleted ${target.name}")
        }
    }

    /** Save as…: clone the current board under a new name and switch to it. */
    fun saveBoardAs(rawName: String) {
        val name = rawName.trim().take(60)
        if (name.isBlank()) return
        val state = _uiState.value
        val unique = uniqueBoardName(name, state.boards)
        val project = snapshotOf(state).copy(
            artboards = state.artboards.mapIndexed { index, board ->
                if (index == 0) board.copy(name = unique) else board
            }
        )
        val now = System.currentTimeMillis()
        val file = BoardFile(id = VectorMath.uid("board"), name = unique, savedAt = now, project = project)
        viewModelScope.launch {
            val context = getApplication<Application>()
            val boards = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    persistLocked(context, PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state)))
                    BoardStore.saveBoard(context, file)
                    val meta = BoardStore.metaOf(file).copy(createdAt = now)
                    val next = state.boards + meta
                    BoardStore.writeIndex(context, BoardIndex(next, file.id))
                    next
                }
            }
            deletedBoardIds.remove(file.id)
            applyBoard(file, boards, "Saved as $unique")
        }
    }

    /** Open board file: read a web .motionlab.json envelope, add it as a board and switch to it. */
    fun openBoardFile(rawText: String) {
        val parsed = com.example.inkstudio.data.BoardLink.decodeBoardFile(rawText)
        if (parsed == null) {
            announce("That is not an Ink Studio board file")
            return
        }
        val (rawName, project) = parsed
        val state = _uiState.value
        val name = uniqueBoardName(rawName, state.boards)
        val nextProject = project.copy(
            artboards = project.artboards.mapIndexed { index, board ->
                if (index == 0) board.copy(name = name) else board
            }
        )
        val now = System.currentTimeMillis()
        val file = BoardFile(id = VectorMath.uid("board"), name = name, savedAt = now, project = nextProject)
        viewModelScope.launch {
            val context = getApplication<Application>()
            val boards = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    persistLocked(context, PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state)))
                    BoardStore.saveBoard(context, file)
                    val meta = BoardStore.metaOf(file).copy(createdAt = now)
                    val next = state.boards + meta
                    BoardStore.writeIndex(context, BoardIndex(next, file.id))
                    next
                }
            }
            deletedBoardIds.remove(file.id)
            applyBoard(file, boards, "Opened $name")
        }
    }

    /** Web downloadBoardFile: file name and text for the current board. */
    fun currentBoardFile(): Pair<String, String> {
        val s = _uiState.value
        val name = boardNameOf(s)
        return com.example.inkstudio.data.BoardLink.boardFileName(name) to
            com.example.inkstudio.data.BoardLink.encodeBoardFile(snapshotOf(s), name)
    }

    suspend fun boardFileForExport(id: String): Pair<String, String>? {
        val s = _uiState.value
        if (id == s.activeBoardId) return currentBoardFile()
        val context = getApplication<Application>()
        return withContext(Dispatchers.IO) {
            val loaded = BoardStore.loadBoard(context, id) ?: return@withContext null
            com.example.inkstudio.data.BoardLink.boardFileName(loaded.name) to
                com.example.inkstudio.data.BoardLink.encodeBoardFile(loaded.project, loaded.name)
        }
    }

    fun openBoardLink(raw: String?) {
        val project = BoardLink.decode(raw)
        if (project == null) {
            announce("That board link is not valid")
            return
        }
        val state = _uiState.value
        val baseName = project.artboards.firstOrNull()?.name?.trim().orEmpty()
            .ifBlank { "Shared board" }
        val name = uniqueBoardName("$baseName (link)", state.boards)
        val sharedProject = project.copy(
            artboards = project.artboards.mapIndexed { index, board ->
                if (index == 0) board.copy(name = name) else board
            },
            activeArtboardId = project.artboards.firstOrNull()?.id ?: project.activeArtboardId
        )
        val now = System.currentTimeMillis()
        val file = BoardFile(
            id = VectorMath.uid("board"),
            name = name,
            savedAt = now,
            project = sharedProject
        )
        viewModelScope.launch {
            val context = getApplication<Application>()
            val boards = withContext(Dispatchers.IO) {
                boardIo.withLock {
                    persistLocked(
                        context,
                        PersistRequest(state.activeBoardId, boardNameOf(state), snapshotOf(state))
                    )
                    BoardStore.saveBoard(context, file)
                    val meta = BoardStore.metaOf(file).copy(createdAt = now)
                    val next = state.boards + meta
                    BoardStore.writeIndex(context, BoardIndex(next, file.id))
                    next
                }
            }
            deletedBoardIds.remove(file.id)
            applyBoard(file, boards, "Opened shared board")
        }
    }

    fun insertImageUri(uriString: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val localUri = withContext(Dispatchers.IO) {
                ImageStore.copyToAppStorage(context, uriString)
            }
            if (localUri == null) {
                val maxMb = com.example.inkstudio.data.ImportLimits.MAX_IMAGE_BYTES / (1024 * 1024)
                announce("Could not read that image, or it is larger than $maxMb MB")
                return@launch
            }
            val ab = _uiState.value.artboard
            // Real pixel size: keep the image's own aspect ratio so the whole
            // picture shows on the board instead of a 220 x 170 fill crop.
            val bounds = withContext(Dispatchers.IO) {
                runCatching {
                    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    val uri = android.net.Uri.parse(localUri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        android.graphics.BitmapFactory.decodeStream(stream, null, opts)
                    }
                    opts.outWidth to opts.outHeight
                }.getOrNull()
            }
            val imgW = (bounds?.first ?: 0).takeIf { it > 0 } ?: 4
            val imgH = (bounds?.second ?: 0).takeIf { it > 0 } ?: 3
            val maxW = minOf(ab.width * 0.82f, 360f).coerceAtLeast(40f)
            val maxH = (ab.height * 0.62f).coerceAtLeast(40f)
            val scale = minOf(maxW / imgW, maxH / imgH, 2f)
            val w = (imgW * scale).coerceAtLeast(24f)
            val h = (imgH * scale).coerceAtLeast(24f)
            val node = SceneNode(
                id = VectorMath.uid("img"),
                name = "Photo Layer",
                type = NodeType.IMAGE,
                x = ab.x + (ab.width - w) / 2f,
                y = ab.y + (ab.height - h) / 2f,
                width = w,
                height = h,
                fill = FillValue("#27272A"),
                cornerRadius = _uiState.value.tokens.radius,
                imageUri = localUri,
                imageFit = "fit"
            )
            // Phase G6: the placed image keeps its source id, checksum and modified time.
            val linkedNode = withContext(Dispatchers.IO) {
                com.example.inkstudio.data.AssetLinks.linkAll(
                    listOf(node),
                    { n -> com.example.inkstudio.data.AssetLinks.probeUri(context, n.imageUri) }
                ).single()
            }
            addNode(linkedNode)
            openSheet(null)
            announce("Added image to canvas")
            persistState(_uiState.value)
        }
    }

    /**
     * PSD and PDF-compatible AI are real imports: PSD layers become grouped image
     * nodes and AI pages become native boards with editable vector paths. A PDF
     * page 1 with painted vectors becomes editable paths on a new artboard; a PDF
     * without extractable vectors falls back to a flat page-1 image with a report.
     */
    fun importDocumentUri(uriString: String) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val uri = Uri.parse(uriString)
            val current = _uiState.value
            val displayName = withContext(Dispatchers.IO) { queryDocumentName(context, uri) }
            val lower = displayName.lowercase()
            val kind = when {
                lower.endsWith(".psd") -> "PSD"
                lower.endsWith(".ai") -> "AI"
                else -> "PDF"
            }
            _uiState.update { it.copy(lastImportReport = null) }
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    when {
                        lower.endsWith(".psd") -> PsdImporter.import(
                            context,
                            uri,
                            displayName,
                            current.artboard,
                            darkTheme = current.themeDark
                        )

                        lower.endsWith(".ai") -> IllustratorImporter.import(
                            context,
                            uri,
                            displayName,
                            current.artboards,
                            darkTheme = current.themeDark
                        )

                        else -> importPdfArtwork(context, uri, displayName, current)
                    }
                }
            }
            val artwork = result.getOrNull()
            if (artwork == null) {
                val message = result.exceptionOrNull()?.message ?: "Could not import that $kind file."
                _uiState.update {
                    it.copy(lastImportReport = ImportReport(fileName = displayName, kind = kind, error = message))
                }
                announce(message)
                return@launch
            }
            if (artwork.report.error != null || artwork.report.imported <= 0) {
                val message = artwork.report.error ?: "No usable $kind content was found."
                _uiState.update {
                    it.copy(lastImportReport = artwork.report.copy(error = message))
                }
                announce(message)
                return@launch
            }
            mergeImported(artwork)
        }
    }

    private fun importPdfArtwork(
        context: Context,
        uri: Uri,
        displayName: String,
        state: StudioUiState
    ): ImportedArtwork {
        val vector = PdfVectorImporter.import(
            context,
            uri,
            displayName,
            state.artboards,
            darkTheme = state.themeDark
        )
        vector.artwork?.let { return it }
        return flatPdfArtwork(context, uri, displayName, state, vector.fallbackReason)
    }

    private fun flatPdfArtwork(
        context: Context,
        uri: Uri,
        displayName: String,
        state: StudioUiState,
        fallbackReason: String?
    ): ImportedArtwork {
        val document = DocumentImporter.import(context, uri, displayName)
        val ab = state.artboard
        var width = minOf(360f, ab.width * 0.72f)
        var height = width / (document.width.toFloat() / document.height.coerceAtLeast(1))
        val maxHeight = ab.height * 0.72f
        if (height > maxHeight) {
            height = maxHeight
            width = height * (document.width.toFloat() / document.height.coerceAtLeast(1))
        }
        val node = SceneNode(
            id = VectorMath.uid("doc"),
            name = "PDF page 1",
            type = NodeType.IMAGE,
            x = ab.x + (ab.width - width) / 2f,
            y = ab.y + (ab.height - height) / 2f,
            width = width,
            height = height,
            fill = FillValue("transparent"),
            imageUri = document.uri,
            artboardId = ab.id
        )
        return ImportedArtwork(
            nodes = listOf(node),
            report = ImportReport(
                fileName = displayName,
                kind = "PDF",
                imported = 1,
                notes = listOfNotNull(
                    fallbackReason ?: "PDF vector extraction did not find usable paths on page 1.",
                    "PDF page 1 of ${document.pages} opened as a flat image (only page 1 is shown)."
                )
            )
        )
    }

    private suspend fun mergeImported(artwork: ImportedArtwork) {
        pushSnapshot()
        _uiState.update { s ->
            val nextActive = artwork.artboards.firstOrNull()?.id ?: s.activeArtboardId
            val fallbackName = artwork.report.fileName.ifBlank { "Import" }
            // One group per board keeps each page of an import together and still lets
            // Ungroup work on the active board. PSD layer groups stay inside that group.
            val boardIds = artwork.nodes.map { it.artboardId.ifBlank { nextActive } }.distinct()
            // Phase G6: imported image files keep their source id, checksum and modified time.
            val importContext = getApplication<Application>()
            var importNodes = withContext(Dispatchers.IO) {
                com.example.inkstudio.data.AssetLinks.linkAll(
                    artwork.nodes,
                    probe = { node -> com.example.inkstudio.data.AssetLinks.probeUri(importContext, node.imageUri) }
                )
            }
            var importGroups = artwork.groups
            boardIds.forEach { boardId ->
                val ids = artwork.nodes
                    .filter { it.artboardId.ifBlank { nextActive } == boardId }
                    .map { it.id }
                    .toSet()
                val boardName = artwork.artboards.firstOrNull { it.id == boardId }?.name
                val groupName = if (boardIds.size == 1) fallbackName else (boardName ?: fallbackName)
                val wrapped = ImportGrouping.wrap(
                    nodes = importNodes,
                    groups = importGroups,
                    nodeIds = ids,
                    groupId = VectorMath.uid("grp"),
                    groupName = groupName
                )
                importNodes = wrapped.nodes
                importGroups = wrapped.groups
            }
            val nodes = s.nodes + importNodes
            val selected = importNodes.filter { it.artboardId.ifBlank { nextActive } == nextActive }
                .map { it.id }
                .ifEmpty { importNodes.map { it.id } }
            val nextArtboards = s.artboards + ArtboardScene.sizedAll(artwork.artboards)
            s.copy(
                nodes = nodes,
                artboards = nextArtboards,
                pages = PageModel.normalize(nextArtboards, s.pages),
                groups = LayerTree.pruneGroups(s.groups + importGroups, nodes),
                activeArtboardId = nextActive,
                selectedIds = selected,
                activeSheet = null,
                editingTextNodeId = null,
                lastImportReport = artwork.report
            )
        }
        if (artwork.artboards.isNotEmpty()) zoomToFitOrSelection()
        announce(artwork.report.headline)
        persistState(_uiState.value)
    }

    private fun queryDocumentName(context: Context, uri: Uri): String {
        val resolver = context.contentResolver
        val queried = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        val name = queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "document"
        if (name.substringAfterLast('.', "").lowercase() in setOf("pdf", "ai", "psd")) return name
        val extension = when (runCatching { resolver.getType(uri) }.getOrNull()?.lowercase()) {
            "application/postscript", "application/illustrator" -> "ai"
            "image/vnd.adobe.photoshop" -> "psd"
            else -> "pdf"
        }
        return "$name.$extension"
    }

    fun importSvgUri(uriString: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(svgError = null, lastImportReport = null) }
            val context = getApplication<Application>()
            val uri = Uri.parse(uriString)
            val displayName = withContext(Dispatchers.IO) { queryDocumentName(context, uri) }
            fun fail(message: String) {
                _uiState.update {
                    it.copy(
                        svgError = message,
                        lastImportReport = ImportReport(fileName = displayName, kind = "SVG", error = message)
                    )
                }
                announce(message)
            }
            val read = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Could not open that SVG file.")
                    stream.use {
                        com.example.inkstudio.data.ImportLimits.readTextWithLimit(
                            it,
                            com.example.inkstudio.data.ImportLimits.MAX_SVG_BYTES
                        )
                    }
                }
            }
            val text = read.getOrNull()
            if (text.isNullOrBlank() || !SvgImport.looksLikeSvg(text)) {
                fail(read.exceptionOrNull()?.message ?: "That file is not a valid SVG.")
                return@launch
            }
            val created = withContext(Dispatchers.IO) {
                runCatching { FigmaBridge.importSvgString(text) }.getOrDefault(emptyList())
            }
            if (created.isEmpty()) {
                fail("That file is not a valid SVG.")
                return@launch
            }
            val ab = _uiState.value.artboard
            val shift = SvgImport.centerShift(
                left = created.minOf { it.x },
                top = created.minOf { it.y },
                right = created.maxOf { it.x + it.width },
                bottom = created.maxOf { it.y + it.height },
                artboardX = ab.x,
                artboardY = ab.y,
                artboardWidth = ab.width,
                artboardHeight = ab.height
            )
            val placed = created.map { it.copy(x = it.x + shift.dx, y = it.y + shift.dy) }
            val grouped = ImportGrouping.wrap(
                nodes = placed,
                groups = emptyList(),
                nodeIds = placed.map { it.id }.toSet(),
                groupId = VectorMath.uid("grp"),
                groupName = displayName
            )
            addNodes(grouped.nodes, "Imported ${placed.size} SVG shapes", grouped.groups)
            _uiState.update {
                it.copy(
                    activeSheet = null,
                    svgError = null,
                    lastImportReport = ImportReport(fileName = displayName, kind = "SVG", imported = placed.size)
                )
            }
        }
    }

    fun clearSvgError() {
        _uiState.update {
            if (it.svgError == null && it.lastImportReport?.kind != "SVG") it
            else it.copy(
                svgError = null,
                lastImportReport = it.lastImportReport?.takeIf { report -> report.kind != "SVG" }
            )
        }
    }

    fun deleteSelected() {
        val ids = _uiState.value.selectedIds
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        pushSnapshot()
        _uiState.update { s ->
            // Phase G2: a deleted frame takes its links with it; stories with no frame left go too.
            val remaining = s.nodes.filterNot { it.id in idSet }
                .map { n -> if (n.nextFrameId in idSet) n.copy(nextFrameId = null) else n }
            val usedStories = remaining.mapNotNull { it.storyId }.toSet()
            s.copy(
                nodes = remaining,
                groups = LayerTree.pruneGroups(s.groups, remaining),
                stories = s.stories.filter { it.id in usedStories },
                selectedIds = emptyList(),
                editingTextNodeId = null,
                linkCandidate = s.linkCandidate?.takeIf { it.newFrameId !in idSet && it.fromFrameId !in idSet }
            )
        }
        announce("Deleted ${ids.size} layer(s)")
    }

    fun duplicateSelected() {
        val s = _uiState.value
        if (s.nodes.none { it.id in s.selectedIds }) return
        pushSnapshot()
        val result = LayerTree.duplicateSelection(
            nodes = s.nodes,
            groups = s.groups,
            selectedIds = s.selectedIds,
            newNodeId = { VectorMath.uid("dup") },
            newGroupId = { VectorMath.uid("grp") }
        )
        _uiState.update {
            it.copy(
                nodes = result.nodes,
                groups = result.groups,
                selectedIds = result.selectedNodeIds
            )
        }
        announce("Duplicated selection")
    }

    fun groupSelected() {
        val s = _uiState.value
        val name = LayerTree.nextGroupName(s.groups)
        val result = LayerTree.group(
            nodes = s.nodes,
            groups = s.groups,
            selectedIds = s.selectedIds,
            activeArtboardId = s.activeArtboardId,
            newGroupId = VectorMath.uid("grp"),
            newGroupName = name
        )
        if (result == null) {
            announce("Select 2+ layers to group")
            return
        }
        pushSnapshot()
        _uiState.update {
            it.copy(
                nodes = result.nodes,
                groups = result.groups,
                selectedIds = result.selectedNodeIds
            )
        }
        announce("$name · ${result.selectedNodeIds.size} layers")
    }

    fun ungroupSelected() {
        val s = _uiState.value
        val result = LayerTree.ungroup(
            nodes = s.nodes,
            groups = s.groups,
            selectedIds = s.selectedIds,
            activeArtboardId = s.activeArtboardId
        )
        if (result == null) return
        pushSnapshot()
        _uiState.update {
            it.copy(
                nodes = result.nodes,
                groups = result.groups,
                selectedIds = result.selectedNodeIds
            )
        }
        announce("Ungrouped layers")
    }

    /** Releases one group from the Layers sheet, without a prior selection. */
    fun ungroupGroup(groupId: String) {
        val s = _uiState.value
        val ids = LayerTree.descendantNodeIds(s.nodes, s.groups, groupId).toList()
        if (ids.isEmpty()) return
        val result = LayerTree.ungroup(
            nodes = s.nodes,
            groups = s.groups,
            selectedIds = ids,
            activeArtboardId = s.activeArtboardId
        ) ?: return
        pushSnapshot()
        _uiState.update {
            it.copy(
                nodes = result.nodes,
                groups = result.groups,
                selectedIds = result.selectedNodeIds
            )
        }
        announce("Ungrouped layers")
    }

    fun alignSelection(mode: AlignMode) {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.isEmpty()) return
        val frame = if (selected.size == 1) {
            val ab = s.artboard
            floatArrayOf(ab.x, ab.y, ab.width, ab.height)
        } else {
            val left = selected.minOf { it.x }
            val top = selected.minOf { it.y }
            floatArrayOf(
                left,
                top,
                selected.maxOf { it.x + it.width } - left,
                selected.maxOf { it.y + it.height } - top
            )
        }
        pushSnapshot()
        _uiState.update { st ->
            st.copy(nodes = st.nodes.map { n ->
                if (n.id !in st.selectedIds) n
                else when (mode) {
                    AlignMode.LEFT -> n.copy(x = frame[0])
                    AlignMode.CENTER_X -> n.copy(x = frame[0] + (frame[2] - n.width) / 2f)
                    AlignMode.RIGHT -> n.copy(x = frame[0] + frame[2] - n.width)
                    AlignMode.TOP -> n.copy(y = frame[1])
                    AlignMode.CENTER_Y -> n.copy(y = frame[1] + (frame[3] - n.height) / 2f)
                    AlignMode.BOTTOM -> n.copy(y = frame[1] + frame[3] - n.height)
                }
            })
        }
        announce("${mode.label} aligned")
    }

    /** Matches every selected layer's width (or height) to the first selected layer. */
    fun matchSelectionSize(matchWidth: Boolean) {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.size < 2) return
        val ref = s.nodes.firstOrNull { it.id == s.selectedIds.first() } ?: return
        val targetVal = if (matchWidth) ref.width else ref.height
        pushSnapshot()
        _uiState.update { st ->
            st.copy(nodes = st.nodes.map { n ->
                if (n.id !in st.selectedIds || n.id == ref.id) n
                else if (matchWidth) n.copy(width = targetVal)
                else n.copy(height = targetVal)
            })
        }
        announce(if (matchWidth) "Matched widths" else "Matched heights")
    }

    fun distributeSelection(horizontal: Boolean) {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.size < 3) {
            announce("Select 3+ layers to distribute")
            return
        }
        pushSnapshot()
        val sorted = selected.sortedBy { if (horizontal) it.x + it.width / 2f else it.y + it.height / 2f }
        val start = if (horizontal) sorted.first().x else sorted.first().y
        val end = if (horizontal) sorted.last().x + sorted.last().width
        else sorted.last().y + sorted.last().height
        val total = if (horizontal) sorted.sumOf { it.width.toDouble() }.toFloat()
        else sorted.sumOf { it.height.toDouble() }.toFloat()
        val gap = (end - start - total) / (sorted.size - 1)
        var cursor = start
        val positions = mutableMapOf<String, Float>()
        sorted.forEachIndexed { index, node ->
            if (index != sorted.lastIndex) {
                positions[node.id] = cursor
                cursor += (if (horizontal) node.width else node.height) + gap
            }
        }
        _uiState.update { st ->
            st.copy(nodes = st.nodes.map { n ->
                val pos = positions[n.id] ?: return@map n
                if (horizontal) n.copy(x = pos) else n.copy(y = pos)
            })
        }
        announce(if (horizontal) "Distributed horizontally" else "Distributed vertically")
    }

    fun reorderLayer(nodeId: String, moveUp: Boolean) {
        moveLayerBy(nodeId, if (moveUp) -1 else 1)
        val cur = _uiState.value
        val topFirst = cur.nodes
            .filter { it.artboardId == cur.activeArtboardId || it.artboardId.isBlank() }
            .map { it.id }
            .asReversed()
        val moved = cur.nodes.firstOrNull { it.id == nodeId }
        val pos = topFirst.indexOf(nodeId)
        if (moved != null && pos >= 0) announce("Moved ${moved.name} to ${pos + 1} of ${topFirst.size}")
    }

    fun toggleGroupCollapsed(groupId: String) {
        _uiState.update { s ->
            s.copy(groups = s.groups.map { if (it.id == groupId) it.copy(collapsed = !it.collapsed) else it })
        }
    }

    fun bringSelectionToFront() {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val rest = s.nodes.filterNot { it.id in ids }
            val picked = s.nodes.filter { it.id in ids }
            s.copy(nodes = rest + picked)
        }
    }

    fun sendSelectionToBack() {
        val ids = _uiState.value.selectedIds.toSet()
        if (ids.isEmpty()) return
        pushSnapshot()
        _uiState.update { s ->
            val rest = s.nodes.filterNot { it.id in ids }
            val picked = s.nodes.filter { it.id in ids }
            s.copy(nodes = picked + rest)
        }
    }

    fun applyBooleanOp(op: BooleanOp) {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.size < 2) {
            announce("Select 2 or more shapes for ${op.label}")
            return
        }
        // Phase H3: Trim and Divide can make several paths; the other modes make one.
        val results: List<SceneNode> = if (op == BooleanOp.TRIM || op == BooleanOp.DIVIDE) {
            VectorMath.performBooleanOpAll(selected, op)
        } else {
            listOfNotNull(VectorMath.performBooleanOp(selected, op))
        }
        if (results.isEmpty()) {
            announce("Shapes do not form a valid ${op.label}")
            return
        }
        pushSnapshot()
        val removeIds = selected.map { it.id }.toSet()
        val ownedResults = results.map { it.copy(artboardId = s.activeArtboardId) }
        _uiState.update {
            it.copy(
                nodes = it.nodes.filterNot { n -> n.id in removeIds } + ownedResults,
                selectedIds = ownedResults.map { n -> n.id },
                selectedAnchorIndex = null
            )
        }
        announce(
            if (ownedResults.size == 1) "Applied ${op.label} to ${selected.size} shapes"
            else "Applied ${op.label} · ${ownedResults.size} paths"
        )
    }

    // --- Pen Drafting Session ---

    fun appendPenDraftAnchor(anchor: PathAnchor) {
        _uiState.update { it.copy(penDraftAnchors = it.penDraftAnchors + anchor) }
    }

    fun updateLastPenDraftAnchor(updater: (PathAnchor) -> PathAnchor) {
        _uiState.update { s ->
            if (s.penDraftAnchors.isEmpty()) s
            else s.copy(penDraftAnchors = s.penDraftAnchors.dropLast(1) + updater(s.penDraftAnchors.last()))
        }
    }

    fun commitPenDraft(closed: Boolean) {
        val draft = _uiState.value.penDraftAnchors
        if (draft.size < 2) {
            _uiState.update { it.copy(penDraftAnchors = emptyList()) }
            return
        }
        val isCurvature = _uiState.value.activeTool == ToolId.CURVATURE_PEN
        val finalAnchors = if (isCurvature) {
            VectorMath.fitCatmullRomAnchors(draft.map { Offset(it.x, it.y) }, closed)
        } else {
            draft
        }
        val raw = SceneNode(
            id = VectorMath.uid("path"),
            name = if (closed) "Vector Path" else "Open Stroke",
            type = NodeType.PATH,
            x = 0f,
            y = 0f,
            width = 100f,
            height = 100f,
            fill = if (closed) FillValue(_uiState.value.activeColorHex) else FillValue("transparent"),
            strokeHex = if (closed) "transparent" else _uiState.value.activeColorHex,
            strokeWidth = if (closed) 0f else _uiState.value.tokens.strokeWidth.coerceAtLeast(1f),
            anchors = finalAnchors,
            closed = closed
        )
        val normalized = VectorMath.normalizeNodeFromAnchors(raw)
        addNode(normalized)
        // Match web commitPenPath: the new path is selected and the editor
        // returns to Select. The corner Tools wheel is hidden while a drawing
        // tool is active, so staying in Pen would leave no way back.
        _uiState.update { it.copy(penDraftAnchors = emptyList(), activeTool = ToolId.SELECT) }
        announce((if (closed) "Closed path created" else "Open path committed") + " · Switched to Select")
    }

    /** Phone escape hatch: Cancel drops the draft and returns to Select. The corner
     *  Tools wheel is paused while a pen tool is active, so Pen has no other exit
     *  when the draft has fewer than 3 points (no Close Path ring to tap). */
    fun cancelPenDraft() {
        _uiState.update { it.copy(penDraftAnchors = emptyList(), activeTool = ToolId.SELECT) }
    }

    // --- Phase H1: lasso, freehand pencil / brush, magic wand, paint bucket ---

    private fun activePageId(s: StudioUiState): String =
        s.artboards.firstOrNull { it.id == s.activeArtboardId }?.id ?: s.artboards.firstOrNull()?.id.orEmpty()

    fun setLassoMode(mode: String) {
        val next = if (mode == "polygon") "polygon" else "freehand"
        _uiState.update { it.copy(lassoMode = next, lassoDraft = if (next == "polygon") it.lassoDraft else emptyList()) }
    }

    fun setLassoAction(action: String) {
        _uiState.update { it.copy(lassoAction = when (action) { "add", "subtract" -> action; else -> "new" }) }
    }

    fun setFreehandWidth(width: Float) {
        _uiState.update { it.copy(freehandWidth = width.coerceIn(1f, 64f)) }
    }

    fun setBrushTaper(on: Boolean) {
        _uiState.update { it.copy(brushTaper = on) }
    }

    fun setColorTolerance(value: Int) {
        _uiState.update { it.copy(colorTolerance = value.coerceIn(0, 100)) }
    }

    /** Adds one point to the polygon lasso draft (world coords). */
    fun addLassoDraftPoint(p: Offset) {
        val s = _uiState.value
        if (s.activeTool != ToolId.LASSO || s.lassoMode != "polygon") return
        _uiState.update { it.copy(lassoDraft = it.lassoDraft + p) }
        announce("Lasso point ${_uiState.value.lassoDraft.size}")
    }

    /** Closes the polygon lasso and applies its selection. */
    fun closeLassoPolygon() {
        val s = _uiState.value
        val pts = s.lassoDraft
        if (pts.size < 3) {
            announce("Add 3 or more points to close the lasso")
            return
        }
        _uiState.update { it.copy(lassoDraft = emptyList()) }
        commitLasso(pts)
    }

    /** Clears the polygon lasso draft without selecting. */
    fun clearLassoDraft() {
        if (_uiState.value.lassoDraft.isEmpty()) return
        _uiState.update { it.copy(lassoDraft = emptyList()) }
        announce("Lasso cancelled")
    }

    /** Phase H1 item 13: applies a closed lasso loop as a selection. One undo step. */
    fun commitLasso(points: List<Offset>) {
        val s = _uiState.value
        if (points.size < 3) {
            announce("Draw a loop to select")
            return
        }
        val page = activePageId(s)
        val hits = Lasso.hits(s.nodes, page, page, points)
        val next = Lasso.apply(hits, s.selectedIds, s.lassoAction)
        if (next == s.selectedIds) {
            announce("Lasso: ${hits.size} layer${if (hits.size == 1) "" else "s"} hit")
            return
        }
        pushSnapshot()
        _uiState.update { it.copy(selectedIds = next, selectedAnchorIndex = null) }
        announce("Lasso selected ${next.size} layer${if (next.size == 1) "" else "s"}", undoable = true)
    }

    /** Phase H1 item 14: pencil and brush. Turns the finger path into a real editable PATH node. One undo step. */
    fun commitFreehandStroke(points: List<Offset>) {
        val s = _uiState.value
        val clean = Freehand.clean(points)
        if (clean.size < 2) return
        val minX = clean.minOf { it.x }
        val maxX = clean.maxOf { it.x }
        val minY = clean.minOf { it.y }
        val maxY = clean.maxOf { it.y }
        if (maxX - minX < 2f && maxY - minY < 2f) return
        val brush = s.activeTool == ToolId.BRUSH
        val raw = if (brush) {
            val outline = Freehand.brushOutline(points, s.freehandWidth, s.brushTaper)
            val anchors = VectorMath.fitFreeformLoop(outline, 0f, 0f, "br")
            SceneNode(
                id = VectorMath.uid("brush"),
                name = "Brush Stroke",
                type = NodeType.PATH,
                x = 0f,
                y = 0f,
                width = 100f,
                height = 100f,
                fill = FillValue(s.activeColorHex),
                strokeHex = "transparent",
                strokeWidth = 0f,
                anchors = anchors,
                closed = true
            )
        } else {
            val anchors = Freehand.fitStroke(points, closed = false)
            if (anchors.isEmpty()) return
            SceneNode(
                id = VectorMath.uid("pencil"),
                name = "Pencil Stroke",
                type = NodeType.PATH,
                x = 0f,
                y = 0f,
                width = 100f,
                height = 100f,
                fill = FillValue("transparent"),
                strokeHex = s.activeColorHex,
                strokeWidth = s.freehandWidth.coerceAtLeast(1f),
                anchors = anchors,
                closed = false
            )
        }
        val normalized = VectorMath.normalizeNodeFromAnchors(raw)
            .copy(artboardId = s.activeArtboardId, anchorsModified = true)
        if (normalized.anchors.isNullOrEmpty()) return
        addNode(normalized)
        announce(
            (if (brush) "Brush stroke" else "Pencil stroke") +
                " · ${normalized.anchors!!.size} nodes · direct select to edit",
            undoable = true
        )
    }

    /** Decodes the image of a node to a mutable ARGB bitmap (for wand sampling and bucket fill). */
    private fun decodeNodeBitmap(node: SceneNode): Bitmap? {
        val uriString = node.imageUri ?: return null
        return runCatching {
            val uri = Uri.parse(uriString)
            val decoded = if (uri.scheme == "file") {
                BitmapFactory.decodeFile(uri.path)
            } else {
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
            decoded?.copy(Bitmap.Config.ARGB_8888, true)
        }.getOrNull()
    }

    /** Pixel colour under a world point of an image node, as #RRGGBB. */
    private fun sampleImageHex(node: SceneNode, wx: Float, wy: Float): String? {
        val bmp = decodeNodeBitmap(node) ?: return null
        return try {
            val u = ((wx - node.x) / node.width.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
            val v = ((wy - node.y) / node.height.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
            val px = (u * bmp.width).toInt().coerceIn(0, bmp.width - 1)
            val py = (v * bmp.height).toInt().coerceIn(0, bmp.height - 1)
            ToolColor.argbToHex(bmp.getPixel(px, py))
        } finally {
            bmp.recycle()
        }
    }

    /** Phase H1 item 15: magic wand tap at a world point. Selects the clicked object and touching objects with a similar fill. */
    fun wandTapAt(x: Float, y: Float) {
        val s = _uiState.value
        val page = activePageId(s)
        val seed = ToolColor.hitNode(s.nodes, page, page, x, y)
        if (seed == null) {
            announce("Tap a shape or an image")
            return
        }
        val targetHex = if (seed.type == NodeType.IMAGE) {
            sampleImageHex(seed, x, y) ?: run {
                announce("Could not read the image colour")
                return
            }
        } else {
            ToolColor.fillHex(seed) ?: run {
                announce("${seed.name} has no fill colour to match")
                return
            }
        }
        val ids = ToolColor.wandSelected(s.nodes, page, page, seed.id, targetHex, s.colorTolerance)
        if (ids == s.selectedIds) {
            announce("Magic wand matched ${ids.size} layer${if (ids.size == 1) "" else "s"}")
            return
        }
        pushSnapshot()
        _uiState.update { it.copy(selectedIds = ids, selectedAnchorIndex = null) }
        announce("Magic wand selected ${ids.size} layer${if (ids.size == 1) "" else "s"} · $targetHex", undoable = true)
    }

    /** Phase H1 item 15: paint bucket tap at a world point. Fills the clicked closed shape or image colour region. */
    fun bucketTapAt(x: Float, y: Float) {
        val s = _uiState.value
        val page = activePageId(s)
        val shape = ToolColor.closedShapeAt(s.nodes, page, page, x, y)
        if (shape != null) {
            val hex = s.activeColorHex
            if (ToolColor.parse(hex) == null) {
                announce("Pick a fill colour first")
                return
            }
            if (ToolColor.fillHex(shape) == hex) {
                announce("Already filled $hex")
                return
            }
            pushSnapshot()
            _uiState.update { cur -> cur.copy(nodes = cur.nodes.map { if (it.id == shape.id) it.copy(fill = FillValue(hex)) else it }) }
            announce("Filled ${shape.name} · $hex", undoable = true)
            return
        }
        val image = ToolColor.hitNode(s.nodes, page, page, x, y)?.takeIf { it.type == NodeType.IMAGE }
        if (image == null) {
            announce("Tap inside a shape or an image")
            return
        }
        fillImageRegion(image, x, y)
    }

    private fun fillImageRegion(node: SceneNode, wx: Float, wy: Float) {
        val rgb = ToolColor.parse(_uiState.value.activeColorHex) ?: run {
            announce("Pick a fill colour first")
            return
        }
        val newArgb = ToolColor.rgbToArgb(rgb)
        val tolerance = _uiState.value.colorTolerance
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = decodeNodeBitmap(node)
            var changed = 0
            var outFile: java.io.File? = null
            if (bmp != null) {
                val w = bmp.width
                val h = bmp.height
                val u = ((wx - node.x) / node.width.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
                val v = ((wy - node.y) / node.height.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
                val sx = (u * w).toInt().coerceIn(0, w - 1)
                val sy = (v * h).toInt().coerceIn(0, h - 1)
                val pixels = IntArray(w * h)
                bmp.getPixels(pixels, 0, w, 0, 0, w, h)
                changed = ToolColor.replaceRegion(pixels, w, h, sx, sy, newArgb, tolerance)
                if (changed > 0) {
                    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
                    val dir = java.io.File(getApplication<Application>().filesDir, "images").apply { mkdirs() }
                    val file = java.io.File(dir, "bucket-${System.currentTimeMillis()}.png")
                    file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    outFile = file
                }
                bmp.recycle()
            }
            val file = outFile
            val count = changed
            withContext(Dispatchers.Main) {
                val live = _uiState.value.nodes.firstOrNull { it.id == node.id }
                if (file != null && live != null && count > 0) {
                    pushSnapshot()
                    val newUri = Uri.fromFile(file).toString()
                    _uiState.update { cur -> cur.copy(nodes = cur.nodes.map { if (it.id == node.id) it.copy(imageUri = newUri) else it }) }
                    announce("Filled colour region · $count px", undoable = true)
                } else {
                    announce("No pixels in tolerance")
                }
            }
        }
    }

    fun sampleColorFromNode(node: SceneNode) {
        val sampledHex = node.fill.gradient?.stops?.firstOrNull()?.colorHex ?: node.fill.solidHex
        if (_uiState.value.selectedIds.isNotEmpty()) {
            updateSelectedNode { it.copy(fill = FillValue(sampledHex)) }
        }
        recordRecentColor(sampledHex)
        _uiState.update { it.copy(activeColorHex = sampledHex, activeTool = ToolId.SELECT) }
        announce("Sampled $sampledHex")
    }

    // --- Motion & Keyframes ---

    private fun discardMotionTween() {
        tweenJob?.cancel()
        tweenJob = null
        motionTween.discard()
    }

    fun setTimelineScrub(timeMs: Long) {
        val clamped = timeMs.coerceIn(0L, _uiState.value.motion.durationMs)
        // Normal frame call: stop playback and discard any scrub tween.
        stopPlaybackClock()
        discardMotionTween()
        _uiState.update {
            it.copy(
                motionTweenActive = false,
                motionTweenProgress = 0f,
                motionTweenFrom = emptyMap(),
                motionTweenTo = emptyMap(),
                motion = it.motion.copy(
                    currentTimeMs = clamped,
                    isPlaying = false
                )
            )
        }
    }

    /**
     * Scrub tween: capture each keyframed node at the current clock, evaluate
     * the target frame, then blend by progress. With no keyframes or a zero
     * duration it falls back to a normal frame. The next normal scrub discards it.
     */
    fun tweenTimelineTo(targetTimeMs: Long, durationMs: Long = 180L): Boolean {
        val s = _uiState.value
        val target = targetTimeMs.coerceIn(0L, s.motion.durationMs)
        val fromTime = s.motion.currentTimeMs
        if (target == fromTime) {
            discardMotionTween()
            return false
        }
        val keyed = s.nodes.withIndex().filter { it.value.keyframes.isNotEmpty() }
        if (keyed.isEmpty() || durationMs <= 0L) {
            setTimelineScrub(target)
            return false
        }
        stopPlaybackClock()
        val continuing = motionTween.active
        val previousProgress = motionTween.progress
        val previousFrom = s.motionTweenFrom
        val previousTo = s.motionTweenTo
        discardMotionTween()
        for ((index, node) in keyed) {
            val oldFrom = previousFrom[node.id]
            val oldTo = previousTo[node.id]
            val start = if (continuing && oldFrom != null && oldTo != null) {
                MotionEngine.blendTransform(oldFrom, oldTo, previousProgress)
            } else {
                MotionEngine.evaluateNodeAtTime(node, fromTime, index)
            }
            motionTween.capture(
                node.id,
                start,
                MotionEngine.evaluateNodeAtTime(node, target, index)
            )
        }
        motionTween.begin(0f)
        _uiState.update {
            it.copy(
                motionTweenActive = true,
                motionTweenProgress = 0f,
                motionTweenFrom = motionTween.fromMap(),
                motionTweenTo = motionTween.toMap(),
                motion = it.motion.copy(currentTimeMs = fromTime, isPlaying = false)
            )
        }
        tweenJob = viewModelScope.launch {
            val started = System.currentTimeMillis()
            var progress = 0f
            while (progress < 1f) {
                delay(16L)
                progress = ((System.currentTimeMillis() - started).toFloat() / durationMs).coerceIn(0f, 1f)
                motionTween.setProgress(progress)
                _uiState.update { it.copy(motionTweenProgress = progress) }
            }
            motionTween.discard()
            _uiState.update {
                it.copy(
                    motionTweenActive = false,
                    motionTweenProgress = 0f,
                    motionTweenFrom = emptyMap(),
                    motionTweenTo = emptyMap(),
                    motion = it.motion.copy(currentTimeMs = target, isPlaying = false)
                )
            }
        }
        return true
    }

    fun toggleTimelinePocketVisible() {
        _uiState.update { it.copy(showTimelinePocket = !it.showTimelinePocket) }
    }

    fun setMotionParams(durationMs: Long? = null, bpm: Int? = null, beatSnap: Boolean? = null, cutOnMotion: Boolean? = null) {
        _uiState.update { s ->
            s.copy(
                motion = s.motion.copy(
                    durationMs = durationMs ?: s.motion.durationMs,
                    bpm = bpm ?: s.motion.bpm,
                    beatSnap = beatSnap ?: s.motion.beatSnap,
                    cutOnMotion = cutOnMotion ?: s.motion.cutOnMotion
                )
            )
        }
    }

    fun setMotionLoop(loop: Boolean) {
        val mode = if (loop) PlaybackLoopMode.LOOP else PlaybackLoopMode.ONCE
        _uiState.update { it.copy(motion = it.motion.copy(loop = loop, loopMode = mode)) }
    }

    fun setPlaybackLoopMode(mode: PlaybackLoopMode) {
        _uiState.update {
            it.copy(motion = it.motion.copy(loopMode = mode, loop = mode != PlaybackLoopMode.ONCE))
        }
        announce("Playback: ${mode.label}")
    }

    fun cyclePlaybackLoopMode() {
        setPlaybackLoopMode(_uiState.value.motion.loopMode.next())
    }

    fun toggleMotionPaths() {
        val next = !_uiState.value.showMotionPaths
        _uiState.update { it.copy(showMotionPaths = next) }
        announce(if (next) "Motion paths on" else "Motion paths off")
    }

    fun toggleOnionSkin() {
        val next = !_uiState.value.showOnionSkin
        _uiState.update { it.copy(showOnionSkin = next) }
        announce(if (next) "Onion-skin trails on" else "Onion-skin trails off")
    }

    fun togglePrototypeLinks() {
        val next = !_uiState.value.showPrototypeLinks
        _uiState.update { it.copy(showPrototypeLinks = next) }
        announce(if (next) "Prototype links visible" else "Prototype links hidden")
    }

    fun setPrototypePreviewOpen(open: Boolean) {
        if (open) {
            stopPlaybackClock()
            _uiState.update {
                it.copy(
                    prototypePreviewOpen = true,
                    activeSheet = null,
                    editingTextNodeId = null,
                    motion = it.motion.copy(isPlaying = false)
                )
            }
        } else {
            _uiState.update { it.copy(prototypePreviewOpen = false) }
        }
    }

    fun setPrototypeLink(
        nodeId: String,
        targetArtboardId: String?,
        transition: PrototypeTransition = PrototypeTransition.SLIDE,
        trigger: com.example.inkstudio.model.PrototypeTrigger = com.example.inkstudio.model.PrototypeTrigger.TAP,
        delayMs: Long = 1200L
    ) {
        pushSnapshot()
        val safeDelay = com.example.inkstudio.engine.PrototypeMath.clampedDelayMs(delayMs)
        _uiState.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id == nodeId) {
                        n.copy(
                            linkTargetArtboardId = targetArtboardId,
                            linkTransition = transition,
                            linkTrigger = trigger,
                            linkDelayMs = safeDelay
                        )
                    } else n
                }
            )
        }
        val label = when {
            targetArtboardId == null -> "Link removed"
            com.example.inkstudio.engine.PrototypeMath.isBackTarget(targetArtboardId) -> "Linked Back (${trigger.label})"
            else -> {
                val targetName = _uiState.value.artboards.firstOrNull { it.id == targetArtboardId }?.name ?: "board"
                "Linked to $targetName (${trigger.label} · ${transition.label})"
            }
        }
        announce(label)
    }

    fun setPrototypeStartBoard(boardId: String) {
        pushSnapshot()
        _uiState.update { s ->
            s.copy(
                artboards = s.artboards.map { ab ->
                    ab.copy(isPrototypeStart = ab.id == boardId)
                }
            )
        }
        val name = _uiState.value.artboards.firstOrNull { it.id == boardId }?.name ?: "Artboard"
        announce("$name set as prototype start board")
    }

    fun applySimpleAnimationPreset(preset: MotionEngine.SimplePresetId) {
        val s = _uiState.value
        if (s.selectedIds.isEmpty()) {
            announce("Select a layer first")
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id in cur.selectedIds) MotionEngine.applySimplePreset(n, preset, cur.motion.durationMs)
                    else n
                }
            )
        }
        announce("Applied ${preset.label}")
    }

    fun clearSelectedKeyframes() {
        val s = _uiState.value
        if (s.selectedIds.isEmpty()) return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id in cur.selectedIds) MotionEngine.clearKeyframes(n) else n
                }
            )
        }
        announce("Cleared keyframes")
    }

    fun copySelectedStyle() {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.firstOrNull() } ?: run {
            announce("Select a layer first")
            return
        }
        val style = com.example.inkstudio.engine.LayoutMath.copyStyleFrom(node)
        _uiState.update { it.copy(copiedStyle = style) }
        announce("Copied style from ${node.name}")
    }

    fun pasteStyleToSelected() {
        val s = _uiState.value
        val style = s.copiedStyle ?: run {
            announce("Copy a layer style first")
            return
        }
        if (s.selectedIds.isEmpty()) {
            announce("Select a layer to paste style")
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id in cur.selectedIds) com.example.inkstudio.engine.LayoutMath.applyStyleTo(n, style)
                    else n
                }
            )
        }
        announce("Pasted style to ${s.selectedIds.size} layer(s)")
    }

    fun repeatSelectedGrid(rows: Int, cols: Int, gapX: Float, gapY: Float) {
        val s = _uiState.value
        val source = s.nodes.firstOrNull { it.id == s.selectedIds.firstOrNull() } ?: return
        val dupes = com.example.inkstudio.engine.LayoutMath.generateRepeatGrid(source, rows, cols, gapX, gapY)
        if (dupes.isEmpty()) return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes + dupes,
                selectedIds = listOf(source.id) + dupes.map { it.id }
            )
        }
        announce("Created ${rows}×${cols} repeat grid")
    }

    fun repeatSelectedRadial(count: Int, radius: Float, rotateEach: Boolean = true) {
        val s = _uiState.value
        val source = s.nodes.firstOrNull { it.id == s.selectedIds.firstOrNull() } ?: return
        val dupes = com.example.inkstudio.engine.LayoutMath.generateRadialDuplicates(source, count, radius, rotateEach)
        if (dupes.isEmpty()) return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes + dupes,
                selectedIds = dupes.map { it.id }
            )
        }
        announce("Created $count radial copies")
    }

    fun updateGradientFill(nodeId: String, gradient: LinearGradientFill, recordHistory: Boolean = false) {
        if (recordHistory) pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id == nodeId) n.copy(fill = n.fill.copy(gradient = gradient, radial = null))
                    else n
                }
            )
        }
    }

    fun updateRadialGradientFill(nodeId: String, radial: RadialGradientFill, recordHistory: Boolean = false) {
        if (recordHistory) pushSnapshot()
        _uiState.update { s ->
            s.copy(
                nodes = s.nodes.map { n ->
                    if (n.id == nodeId) n.copy(fill = n.fill.copy(radial = radial, gradient = null)) else n
                }
            )
        }
    }

    /** Anchor editing (Direct Select): pick, delete, and close/open path. */
    fun selectAnchor(index: Int) {
        _uiState.update { it.copy(selectedAnchorIndex = index) }
    }

    /** Converts the selected anchor to Sharp, Smooth or Smart and keeps the path selected. */
    fun convertSelectedAnchor(type: com.example.inkstudio.engine.PathNodeType) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one path in Direct Select")
            return
        }
        if (!isPathEditable(node.type)) {
            announce("This layer has no anchors")
            return
        }
        val index = s.selectedAnchorIndex ?: run {
            announce("Tap an anchor on the canvas first")
            return
        }
        val parsed = VectorMath.nodeToAnchors(node)
        val anchors = if (!node.anchors.isNullOrEmpty()) node.anchors!! else parsed.first
        val closed = if (!node.anchors.isNullOrEmpty()) node.closed else parsed.second
        if (index !in anchors.indices) return
        val converted = com.example.inkstudio.engine.PathNodeOps.convert(anchors, index, type, closed)
        pushSnapshot()
        val updated = VectorMath.normalizeNodeFromAnchors(
            node.copy(anchors = converted, anchorsModified = true, closed = closed)
        )
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { if (it.id == node.id) updated else it })
        }
        announce("Smooth curve: anchor ${index + 1} is ${type.label}")
    }

    fun deleteSelectedAnchor(mode: com.example.inkstudio.engine.NodeDeleteMode = com.example.inkstudio.engine.NodeDeleteMode.KEEP_GEOMETRY) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one path in Direct Select")
            return
        }
        if (!isPathEditable(node.type)) {
            announce("This layer has no anchors")
            return
        }
        val index = s.selectedAnchorIndex ?: run {
            announce("Tap an anchor on the canvas first")
            return
        }
        val parsed = VectorMath.nodeToAnchors(node)
        val anchors = if (!node.anchors.isNullOrEmpty()) node.anchors!! else parsed.first
        val closed = if (!node.anchors.isNullOrEmpty()) node.closed else parsed.second
        if (index !in anchors.indices) {
            announce("Tap an anchor on the canvas first")
            return
        }
        val (remaining, nextClosed) = com.example.inkstudio.engine.PathNodeOps.delete(anchors, index, closed, mode)
        pushSnapshot()
        if (remaining.size < 2) {
            _uiState.update { cur ->
                cur.copy(nodes = cur.nodes.filterNot { it.id == node.id }, selectedIds = emptyList(), selectedAnchorIndex = null)
            }
            announce("Removed the last anchors and deleted ${node.name}")
            return
        }
        val updated = VectorMath.normalizeNodeFromAnchors(
            node.copy(anchors = remaining, anchorsModified = true, closed = nextClosed)
        )
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { if (it.id == node.id) updated else it },
                selectedAnchorIndex = null
            )
        }
        announce("${mode.label}: removed anchor ${index + 1} of ${node.name}")
    }

    private fun isPathEditable(type: NodeType): Boolean =
        type == NodeType.PATH || type == NodeType.POLYGON || type == NodeType.STAR ||
            type == NodeType.BLOB || type == NodeType.LINE

    /** Closes an open path or opens a closed one (needs at least 3 anchors to close). */
    fun toggleSelectedPathClosed() {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one path first")
            return
        }
        if (!isPathEditable(node.type)) {
            announce("This layer has no path to close")
            return
        }
        val parsed = VectorMath.nodeToAnchors(node)
        val anchors = if (!node.anchors.isNullOrEmpty()) node.anchors!! else parsed.first
        val closed = if (!node.anchors.isNullOrEmpty()) node.closed else parsed.second
        if (!closed && anchors.size < 3) {
            announce("A path needs 3 anchors to close")
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id == node.id) n.copy(anchors = anchors, anchorsModified = true, closed = !closed) else n
                }
            )
        }
        announce(if (closed) "Opened ${node.name}" else "Closed ${node.name}")
    }

    /** Converts the selected closed shape or curve into an editable text frame. */
    fun convertSelectedShapeToTextFrame() {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one shape first")
            return
        }
        if (!com.example.inkstudio.data.TextFrames.canBecomeFrame(node)) {
            announce("Select a closed shape or curve to convert")
            return
        }
        val storyId = VectorMath.uid("story")
        val frame = com.example.inkstudio.data.TextFrames.shapeToFrame(node, storyId) ?: return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { if (it.id == node.id) frame else it },
                stories = cur.stories + TextStory(storyId, node.text.orEmpty()),
                selectedIds = listOf(node.id)
            )
        }
        announce("Converted ${node.name} to a text frame", undoable = true)
    }

    /** Changes the selected artistic text layer into frame text and moves its text to a story. */
    fun convertSelectedArtisticTextToFrame() {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one text layer first")
            return
        }
        if (!com.example.inkstudio.data.TextFrames.isArtisticText(node)) {
            announce("Select artistic text to convert")
            return
        }
        val storyId = VectorMath.uid("story")
        val frame = com.example.inkstudio.data.TextFrames.artisticToFrame(node, storyId) ?: return
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { if (it.id == node.id) frame else it },
                stories = cur.stories + TextStory(storyId, node.text.orEmpty()),
                selectedIds = listOf(node.id)
            )
        }
        announce("Converted ${node.name} to a text frame", undoable = true)
    }

    /** Which text object type the selected layer is, if it is text. */
    fun selectedTextKind(): com.example.inkstudio.data.TextObjectKind? =
        _uiState.value.nodes.firstOrNull { it.id == _uiState.value.selectedIds.singleOrNull() }
            ?.let { com.example.inkstudio.data.TextFrames.kindOf(it) }

    /** Turns the selected text layer into editable vector outlines. */
    fun outlineSelectedText() {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.singleOrNull() } ?: run {
            announce("Select one text layer")
            return
        }
        if (node.type != NodeType.TEXT) {
            announce("Select a text layer to outline")
            return
        }
        val font = com.example.inkstudio.engine.FontFiles.trueTypeFont(getApplication(), node.fontFamily, node.fontWeight) ?: run {
            announce("The font file for ${node.fontFamily} could not be read")
            return
        }
        val contours = com.example.inkstudio.engine.TextOutliner.contours(node, font) ?: run {
            announce("This text has no outline to create")
            return
        }
        val all = contours.flatten()
        val minX = all.minOf { min(it.x, min(it.inX, it.outX)) }
        val minY = all.minOf { min(it.y, min(it.inY, it.outY)) }
        val maxX = all.maxOf { max(it.x, max(it.inX, it.outX)) }
        val maxY = all.maxOf { max(it.y, max(it.inY, it.outY)) }
        val shifted = contours.map { contour ->
            contour.map { a -> a.copy(x = a.x - minX, y = a.y - minY, inX = a.inX - minX, inY = a.inY - minY, outX = a.outX - minX, outY = a.outY - minY) }
        }
        val hex = node.textColorHex ?: node.fill.solidHex
        val outlined = node.copy(
            id = VectorMath.uid("path"),
            name = "${node.name} Outlines",
            type = NodeType.PATH,
            x = node.x + minX,
            y = node.y + minY,
            width = max(4f, maxX - minX),
            height = max(4f, maxY - minY),
            rotation = node.rotation,
            fill = FillValue(hex),
            strokeHex = "transparent",
            strokeWidth = 0f,
            anchors = shifted.first(),
            anchorsModified = true,
            extraContours = shifted.drop(1).ifEmpty { null },
            // TrueType contours use winding direction for holes, not even-odd. Overlapping
            // contours (b, 4, R, ...) must stay solid, and hole contours stay empty.
            evenOddFill = false,
            closed = true,
            text = null,
            clip = null
        )
        pushSnapshot()
        _uiState.update { cur ->
            val replaced = cur.nodes.map { if (it.id == node.id) outlined else it }
            cur.copy(nodes = replaced, selectedIds = listOf(outlined.id))
        }
        announce("Outlined ${node.name} into ${contours.size} vector shapes in one layer")
    }

    /** Uses the topmost selected layer as a clip mask for the other selected layers. */
    fun makeClipMask() {
        val s = _uiState.value
        val selected = s.nodes.filter { it.id in s.selectedIds }
        if (selected.size < 2) {
            announce("Select the mask shape on top and the layers to clip below it")
            return
        }
        val mask = selected.last()
        val targets = selected.dropLast(1)
        val targetIds = targets.map { it.id }.toSet()
        val clipId = VectorMath.uid("clip")
        var applied = 0
        val next = s.nodes.mapNotNull { n ->
            if (n.id == mask.id) return@mapNotNull null
            if (n.id !in targetIds) return@mapNotNull n
            val contours = VectorMath.clipContoursFor(mask, n)
            if (contours.isEmpty()) n else {
                applied++
                n.copy(
                    clip = NodeClip(
                        id = clipId,
                        anchors = contours.first(),
                        extraContours = contours.drop(1),
                        evenOdd = true
                    )
                )
            }
        }
        if (applied == 0) {
            announce("The top shape made no clip mask")
            return
        }
        pushSnapshot()
        _uiState.update {
            it.copy(nodes = next, selectedIds = targets.map { t -> t.id })
        }
        announce("Made a clipping mask from ${mask.name} for $applied layer(s)")
    }

    /** Removes the clip mask from the selected layers. */
    fun releaseClipMask() {
        val s = _uiState.value
        val clipped = s.nodes.filter { it.id in s.selectedIds && it.clip != null }
        if (clipped.isEmpty()) {
            announce("Select a clipped layer first")
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map { n -> if (n.id in cur.selectedIds && n.clip != null) n.copy(clip = null) else n })
        }
        announce("Released the clip mask on ${clipped.size} layer(s)")
    }

    fun saveSelectedAsComponent(customName: String? = null) {
        val s = _uiState.value
        val node = s.nodes.firstOrNull { it.id == s.selectedIds.firstOrNull() } ?: run {
            announce("Select a layer first")
            return
        }
        val cleanName = (customName?.trim()?.ifBlank { null } ?: node.name.ifBlank { "Symbol" }).take(40)
        val saved = SavedComponent(
            id = VectorMath.uid("sym"),
            name = cleanName,
            node = node.copy(groupId = null, linkTargetArtboardId = null),
            createdAt = System.currentTimeMillis()
        )
        _uiState.update { cur ->
            cur.copy(savedComponents = (listOf(saved) + cur.savedComponents).take(24))
        }
        persistSettings()
        announce("Saved symbol \"$cleanName\"")
    }

    fun insertSavedComponent(componentId: String) {
        val s = _uiState.value
        val comp = s.savedComponents.firstOrNull { it.id == componentId } ?: return
        val board = s.artboard
        val placed = comp.node.copy(
            id = VectorMath.uid("inst"),
            artboardId = board.id,
            x = board.x + (board.width - comp.node.width) / 2f,
            y = board.y + (board.height - comp.node.height) / 2f
        )
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes + placed,
                selectedIds = listOf(placed.id),
                activeSheet = if (cur.stayOpenOnDrop) cur.activeSheet else null
            )
        }
        announce("Inserted ${comp.name}")
    }

    fun deleteSavedComponent(componentId: String) {
        _uiState.update { cur ->
            cur.copy(savedComponents = cur.savedComponents.filterNot { it.id == componentId })
        }
        persistSettings()
        announce("Removed symbol")
    }

    /** Stops the playback clock and its timer thread; the playhead stays where it is. */
    private fun stopPlaybackClock() {
        playbackTicker?.stop()
        playbackTicker = null
    }

    /** Job 1: subframe switch exposed to callers; off by default shows integer frames. */
    fun setSubframeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(motion = it.motion.copy(subframe = enabled)) }
    }

    fun togglePlayback() {
        val nextPlaying = !_uiState.value.motion.isPlaying
        if (nextPlaying) {
            discardMotionTween()
            _uiState.update {
                it.copy(
                    motionTweenActive = false,
                    motionTweenProgress = 0f,
                    motionTweenFrom = emptyMap(),
                    motionTweenTo = emptyMap(),
                    motion = it.motion.copy(isPlaying = true)
                )
            }
        } else {
            _uiState.update { it.copy(motion = it.motion.copy(isPlaying = nextPlaying)) }
        }
        stopPlaybackClock()
        if (!nextPlaying) return
        val initial = _uiState.value.motion
        val preview = com.example.inkstudio.engine.OutputPlan.previewPlayback(
            _uiState.value.outputs,
            initial.durationMs
        )
        // The live preview plays the saved `preview` range at its frame rate;
        // without one the whole timeline plays at 60 fps (12 fps with Cut on motion).
        val usePreviewRange = !preview.legacyDefaults
        val clock = if (usePreviewRange) {
            com.example.inkstudio.engine.PlaybackClock(
                preview.startMs,
                preview.startMs + preview.spanMs,
                initial.loopMode
            )
        } else {
            com.example.inkstudio.engine.PlaybackClock(0L, initial.durationMs.coerceAtLeast(100L), initial.loopMode)
        }
        clock.seek(initial.currentTimeMs)
        val frameDelayMs = if (usePreviewRange) preview.frameDelayMs
            else if (initial.cutOnMotion) 83L else 16L
        // Job 1: the clock keeps the raw floating frame; the displayed frame is
        // truncated by default (or kept fractional with subframe on), clamped to
        // the animation and segment, and the same frame is not rendered again.
        val playbackFps = (if (usePreviewRange) preview.fps else if (initial.cutOnMotion) 12 else 60)
            .coerceAtLeast(1).toFloat()
        fun frameAt(ms: Long): Float = (ms * playbackFps / 1000f).roundToInt().toFloat()
        val framePosition = com.example.inkstudio.engine.FramePosition(
            firstFrame = 0f,
            segmentStart = frameAt(clock.current.startMs),
            segmentEnd = frameAt(clock.current.endMs),
            totalFrames = frameAt(initial.durationMs)
        )
        framePosition.seek(initial.currentTimeMs * playbackFps / 1000f)
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        var appliedElapsedMs = 0L
        val ticker = com.example.inkstudio.engine.PlaybackTicker(
            frameDelayMs = frameDelayMs,
            onTick = onTick@{ tick ->
                val m = _uiState.value.motion
                if (!m.isPlaying) {
                    playbackTicker?.stop()
                    return@onTick
                }
                framePosition.setSubframe(m.subframe)
                // The tick only moves the playhead. A tick that arrives while the
                // last picture is still being drawn replaces the pending one, so
                // the delta covers the time since the last applied tick.
                val delta = (tick.elapsedMs - appliedElapsedMs).coerceAtLeast(0L)
                if (delta <= 0L) return@onTick
                appliedElapsedMs = tick.elapsedMs
                clock.loopMode = m.loopMode
                val event = clock.advance(delta)
                framePosition.segmentStart = frameAt(clock.current.startMs)
                framePosition.segmentEnd = frameAt(clock.current.endMs)
                framePosition.totalFrames = frameAt(m.durationMs)
                framePosition.seek(event.timeMs * playbackFps / 1000f)
                val shown = framePosition.gotoFrame()
                if (shown != null) {
                    val displayMs = framePosition.timeMs(playbackFps).coerceIn(0L, m.durationMs)
                    _uiState.update { s ->
                        s.copy(motion = s.motion.copy(currentTimeMs = displayMs, isPlaying = !event.done))
                    }
                } else if (event.done) {
                    _uiState.update { s -> s.copy(motion = s.motion.copy(isPlaying = false)) }
                }
                if (event.done) playbackTicker?.stop()
            },
            deliver = { runnable -> mainHandler.post(runnable) }
        )
        playbackTicker = ticker
        ticker.start()
    }

    private fun snappedKeyframeTime(s: StudioUiState): Long =
        if (s.motion.beatSnap && s.motion.bpm > 0) {
            val beatMs = (60000f / s.motion.bpm).roundToInt().coerceAtLeast(100)
            ((s.motion.currentTimeMs.toFloat() / beatMs).roundToInt() * beatMs).toLong()
        } else s.motion.currentTimeMs

    /**
     * Diamond button: remove the keyframe at the snapped time when every selected
     * layer has one, otherwise add one (web timeline keyframe toggle).
     */
    fun toggleKeyframeAtCurrentTime(property: KeyframeProperty? = null) {
        val s = _uiState.value
        if (s.selectedIds.isEmpty()) {
            announce("Select a layer first")
            return
        }
        val t = snappedKeyframeTime(s)
        val props = if (property != null) listOf(property) else listOf(
            KeyframeProperty.X, KeyframeProperty.Y, KeyframeProperty.SCALE, KeyframeProperty.ROTATION, KeyframeProperty.OPACITY
        )
        val selected = s.nodes.filter { it.id in s.selectedIds }
        val allHave = selected.isNotEmpty() && selected.all { n ->
            props.all { p -> (n.keyframes[p] ?: emptyList()).any { abs(it.timeMs - t) < 30L } }
        }
        if (!allHave) {
            addKeyframeAtCurrentTime(property)
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id !in cur.selectedIds) n
                    else {
                        val tracks = n.keyframes.toMutableMap()
                        props.forEach { p ->
                            val list = (tracks[p] ?: emptyList()).filterNot { abs(it.timeMs - t) < 30L }
                            if (list.isEmpty()) tracks.remove(p) else tracks[p] = list
                        }
                        n.copy(keyframes = tracks)
                    }
                }
            )
        }
        announce("Keyframe removed at ${(t / 100f).roundToInt() / 10f}s")
    }

    fun addKeyframeAtCurrentTime(property: KeyframeProperty? = null, easing: EasingType = EasingType.EXPO_OUT) {
        val s = _uiState.value
        val t = snappedKeyframeTime(s)

        if (s.selectedIds.isEmpty()) {
            announce("Select a layer first")
            return
        }
        pushSnapshot()
        _uiState.update { cur ->
            cur.copy(
                nodes = cur.nodes.map { n ->
                    if (n.id !in cur.selectedIds) n
                    else {
                        val props = if (property != null) listOf(property) else listOf(KeyframeProperty.X, KeyframeProperty.Y, KeyframeProperty.SCALE, KeyframeProperty.ROTATION, KeyframeProperty.OPACITY)
                        val tracks = n.keyframes.toMutableMap()
                        props.forEach { p ->
                            val list = (tracks[p] ?: emptyList()).filterNot { abs(it.timeMs - t) < 30L }.toMutableList()
                            val valNum = when (p) {
                                KeyframeProperty.X -> n.x
                                KeyframeProperty.Y -> n.y
                                KeyframeProperty.SCALE -> 1f
                                KeyframeProperty.ROTATION -> n.rotation
                                KeyframeProperty.OPACITY -> n.opacity
                                KeyframeProperty.MORPH -> 1f
                            }
                            val morphPts = if (p == KeyframeProperty.MORPH) VectorMath.nodeToAnchors(n).first else null
                            list.add(Keyframe(VectorMath.uid("kf"), t, valNum, easing, morphPts))
                            tracks[p] = list.sortedBy { it.timeMs }
                        }
                        n.copy(keyframes = tracks)
                    }
                }
            )
        }
        announce("Keyframe set at ${(t / 100f).roundToInt() / 10f}s")
    }

    fun applyKineticPresetToSelected(preset: MotionEngine.KineticPresetId) {
        if (_uiState.value.selectedIds.isEmpty()) {
            announce("Select a layer to apply ${preset.label}")
            return
        }
        updateSelectedNode { MotionEngine.applyKineticPreset(it, preset) }
        announce("Applied ${preset.label}")
    }

    fun applyBreathingSpringToSelected() {
        if (_uiState.value.selectedIds.isEmpty()) {
            announce("Select a layer to apply Breathing Spring")
            return
        }
        updateSelectedNode { MotionEngine.applySpringBreathingPreset(it) }
        announce("Applied Breathing Spring")
    }

    fun toggleEffectAtomOnSelected(atom: MotionAtomType) {
        if (_uiState.value.selectedIds.isEmpty()) {
            announce("Select a layer for ${atom.title}")
            return
        }
        updateSelectedNode { n ->
            val next = if (atom in n.effects) n.effects - atom else n.effects + atom
            n.copy(effects = next)
        }
        announce("Toggled ${atom.title}")
    }

    // --- Catalogue & Editable Block Bench ---

    fun setCatalogueSearch(q: String) = _uiState.update { it.copy(catalogueSearch = q) }
    fun setCatalogueBrandFilter(b: BrandId?) = _uiState.update { it.copy(catalogueBrandFilter = b, catalogueCategoryFilter = null) }
    fun setCatalogueCategoryFilter(c: String?) = _uiState.update { it.copy(catalogueCategoryFilter = c) }

    fun openCatalogueItemDetail(item: CatalogueItem) {
        _uiState.update { it.copy(catalogueDetailId = item.id, activeSheet = SheetTab.BLOCK_DETAIL, destination = StudioDestination.CANVAS) }
    }

    fun setBenchStageWidth(width: Int?) = _uiState.update { it.copy(benchStageWidth = width) }
    fun selectBenchBlock(id: String?) = _uiState.update { it.copy(selectedBenchBlockId = id) }

    fun openItemInBench(item: CatalogueItem, navigateToBench: Boolean = true) {
        val style = CatalogueRepository.defaultStyleFor(item)
        val newBlock = StudioBlock(id = VectorMath.uid("blk"), itemId = item.id, style = style)
        _uiState.update { s ->
            s.copy(
                benchBlocks = listOf(newBlock) + s.benchBlocks,
                selectedBenchBlockId = newBlock.id,
                destination = if (navigateToBench) StudioDestination.BENCH else s.destination
            )
        }
        announce("Opened ${item.name} in Bench")
    }

    fun patchBenchBlockStyle(blockId: String, updater: (BlockStyle) -> BlockStyle) {
        _uiState.update { s ->
            s.copy(
                benchBlocks = s.benchBlocks.map { blk ->
                    if (blk.id == blockId) blk.copy(style = updater(blk.style)) else blk
                }
            )
        }
    }

    fun duplicateBenchBlock(blockId: String) {
        _uiState.update { s ->
            val src = s.benchBlocks.find { it.id == blockId } ?: return@update s
            val copy = src.copy(id = VectorMath.uid("blk"))
            val idx = s.benchBlocks.indexOf(src)
            val next = s.benchBlocks.toMutableList().apply { add(idx + 1, copy) }
            s.copy(benchBlocks = next, selectedBenchBlockId = copy.id)
        }
    }

    fun moveBenchBlock(blockId: String, up: Boolean) {
        _uiState.update { s ->
            val list = s.benchBlocks.toMutableList()
            val idx = list.indexOfFirst { it.id == blockId }
            if (idx == -1) return@update s
            val target = if (up) idx - 1 else idx + 1
            if (target !in list.indices) return@update s
            val moved = list.removeAt(idx)
            list.add(target, moved)
            s.copy(benchBlocks = list)
        }
    }

    fun removeBenchBlock(blockId: String) {
        _uiState.update { s ->
            val next = s.benchBlocks.filterNot { it.id == blockId }
            val nextSel = if (s.selectedBenchBlockId == blockId) next.firstOrNull()?.id else s.selectedBenchBlockId
            s.copy(benchBlocks = next, selectedBenchBlockId = nextSel)
        }
    }

    fun dropCatalogueItemOnCanvas(item: CatalogueItem, customStyle: BlockStyle? = null) {
        // Every dropped block must be editable. Only a live HTML node has atoms,
        // so route Catalogue drops and Bench "Drop on board" through the same
        // WebView path as Kits/Blocks. The native renderer stays for
        // thumbnails and the Bench preview, and for legacy saved static nodes.
        val record = HtmlBlockCatalogue.find(getApplication(), item.id)
        if (record != null) {
            dropHtmlBlock(record)
            return
        }
        val ab = _uiState.value.artboard
        val style = customStyle ?: CatalogueRepository.defaultStyleFor(item)
        val w = (item.frame?.coerceIn(220, 340) ?: 280).toFloat()
        val h = if (item.kind == "atom") 132f else 196f
        val node = SceneNode(
            id = VectorMath.uid("cmp"),
            name = style.title.ifBlank { item.name },
            type = NodeType.COMPONENT,
            x = (ab.x + ab.width / 2f - w / 2f).roundToInt().toFloat(),
            y = (ab.y + ab.height / 2f - h / 2f).roundToInt().toFloat(),
            width = w,
            height = h,
            fill = FillValue(style.surfaceHex),
            strokeHex = style.accentHex,
            strokeWidth = style.border.toFloat(),
            cornerRadius = style.radius.toFloat(),
            blockItemId = item.id,
            blockStyle = style,
            tokenBound = false
        )
        addNode(node)
        _uiState.update {
            it.copy(
                destination = StudioDestination.CANVAS,
                activeSheet = null
            )
        }
        announce("Dropped ${item.name} onto Canvas")
    }

    fun promoteBenchBlockToCanvas(block: StudioBlock) {
        val item = _uiState.value.catalogueItems.find { it.id == block.itemId } ?: return
        dropCatalogueItemOnCanvas(item, block.style)
    }

    // --- Figma Bridge & Plugins ---

    fun importFigmaOrSvg(rawText: String): Int {
        val trimmed = rawText.trim()
        val imported = when {
            trimmed.startsWith("<") -> FigmaBridge.importSvgString(trimmed)
            trimmed.startsWith("{") || trimmed.startsWith("[") -> FigmaBridge.importFigmaJson(trimmed)
            else -> emptyList()
        }
        if (imported.isNotEmpty()) {
            val source = if (trimmed.startsWith("<")) "SVG" else "Figma JSON"
            val grouped = ImportGrouping.wrap(
                nodes = imported,
                groups = emptyList(),
                nodeIds = imported.map { it.id }.toSet(),
                groupId = VectorMath.uid("grp"),
                groupName = "Imported $source"
            )
            addNodes(grouped.nodes, "Imported ${imported.size} vector(s)", grouped.groups)
        } else {
            announce("Could not parse Figma JSON or SVG")
        }
        return imported.size
    }

    fun fetchPluginFromUrl(url: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingPlugin = true, pluginError = null) }
            val result = FigmaBridge.importFromUrl(url)
            _uiState.update { s ->
                val updatedPlugins = if (result.plugin != null) {
                    listOf(result.plugin) + s.installedPlugins.filter { it.sourceUrl != result.plugin.sourceUrl && it.id != result.plugin.id }
                } else s.installedPlugins
                val err = if (result.plugin == null && result.importedNodes.isEmpty()) {
                    result.error ?: "Could not fetch plugin from that link."
                } else null
                s.copy(isFetchingPlugin = false, installedPlugins = updatedPlugins, pluginError = err)
            }
            if (result.importedNodes.isNotEmpty()) {
                val nodes = result.importedNodes
                val grouped = ImportGrouping.wrap(
                    nodes = nodes,
                    groups = emptyList(),
                    nodeIds = nodes.map { it.id }.toSet(),
                    groupId = VectorMath.uid("grp"),
                    groupName = result.plugin?.name?.takeIf { it.isNotBlank() } ?: "Link import"
                )
                addNodes(grouped.nodes, "Imported ${nodes.size} node(s) from URL", grouped.groups)
            } else if (result.plugin != null) {
                announce("Installed plugin: ${result.plugin.name}")
            } else {
                announce(result.error ?: "Import failed")
            }
        }
    }

    fun runInstalledPlugin(plugin: InstalledPlugin) {
        val s = _uiState.value
        val result = FigmaBridge.executePluginScript(plugin.codeJs ?: plugin.rawPayload.orEmpty(), s.artboard, s.tokens)
        addNodes(result.nodes, result.message)
    }

    fun removeInstalledPlugin(pluginId: String) {
        _uiState.update { s -> s.copy(installedPlugins = s.installedPlugins.filterNot { it.id == pluginId }) }
    }

    // --- Asset Yard: Google Drive assets (read-only) ---

    private var driveJob: Job? = null
    private var driveSearchJob: Job? = null

    fun setCanvasOrigin(xDp: Float, yDp: Float) {
        _uiState.update { s ->
            if (abs(s.canvasOriginX - xDp) < 0.5f && abs(s.canvasOriginY - yDp) < 0.5f) s
            else s.copy(canvasOriginX = xDp, canvasOriginY = yDp)
        }
    }

    fun setDriveToken(token: String) {
        _uiState.update { it.copy(driveToken = token, driveError = null) }
        driveRefresh()
    }

    fun driveDisconnect() {
        driveJob?.cancel()
        driveSearchJob?.cancel()
        _uiState.update {
            it.copy(
                driveToken = null,
                drivePath = emptyList(),
                driveFolders = emptyList(),
                driveItems = emptyList(),
                driveNextPageToken = null,
                driveLoading = false,
                driveError = null,
                driveQuery = "",
                driveFilter = "all",
                driveDrag = null,
                drivePlacingId = null
            )
        }
        announce("Disconnected Drive")
    }

    fun driveAuthError(message: String) {
        _uiState.update { it.copy(driveError = message, driveLoading = false) }
    }

    /** Clears the Drive error when a new sign-in attempt starts. */
    fun driveClearError() {
        _uiState.update { if (it.driveError == null) it else it.copy(driveError = null) }
    }

    private fun driveFail(error: Throwable) {
        val message = error.message ?: "Could not load Drive assets."
        _uiState.update {
            it.copy(
                driveLoading = false,
                driveError = message,
                // An expired token sends the user back to the Connect button.
                driveToken = if (error is DriveAuthException) null else it.driveToken
            )
        }
    }

    private fun currentDriveFolderId(s: StudioUiState): String = s.drivePath.lastOrNull()?.id ?: DriveAssets.ROOT_ID

    /** Loads the current Drive view: search results, or the open folder, or My Drive root. */
    fun driveRefresh() {
        val start = _uiState.value
        val token = start.driveToken ?: return
        driveJob?.cancel()
        _uiState.update {
            it.copy(driveLoading = true, driveError = null, driveNextPageToken = null, driveDrag = null)
        }
        driveJob = viewModelScope.launch {
            try {
                val fresh = _uiState.value
                val query = fresh.driveQuery.trim()
                if (query.isNotEmpty()) {
                    val page = DriveAssets.search(token, query, fresh.driveFilter)
                    _uiState.update {
                        it.copy(
                            driveLoading = false,
                            driveFolders = emptyList(),
                            driveItems = page.items.filter { i -> i.placeable },
                            driveNextPageToken = page.nextPageToken,
                            driveError = null
                        )
                    }
                } else {
                    val folderId = currentDriveFolderId(fresh)
                    val atRoot = fresh.drivePath.isEmpty()
                    val folders = DriveAssets.listFolders(token, folderId)
                    val page = if (atRoot) {
                        DriveAssets.recent(token, fresh.driveFilter)
                    } else {
                        DriveAssets.listFolderFiles(token, folderId, fresh.driveFilter)
                    }
                    _uiState.update {
                        it.copy(
                            driveLoading = false,
                            driveFolders = folders,
                            driveItems = page.items,
                            driveNextPageToken = page.nextPageToken,
                            driveError = null
                        )
                    }
                }
            } catch (e: DriveFetchException) {
                driveFail(e)
            } catch (e: DriveAuthException) {
                driveFail(e)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                driveFail(e)
            }
        }
    }

    /** Loads the next page of the current Drive list and appends it. */
    fun driveLoadMore() {
        val s = _uiState.value
        val token = s.driveToken ?: return
        val pageToken = s.driveNextPageToken ?: return
        if (s.driveLoading) return
        driveJob?.cancel()
        _uiState.update { it.copy(driveLoading = true, driveError = null) }
        driveJob = viewModelScope.launch {
            try {
                val fresh = _uiState.value
                val query = fresh.driveQuery.trim()
                val page = when {
                    query.isNotEmpty() -> DriveAssets.search(token, query, fresh.driveFilter, pageToken)
                    fresh.drivePath.isEmpty() -> DriveAssets.recent(token, fresh.driveFilter, pageToken)
                    else -> DriveAssets.listFolderFiles(token, currentDriveFolderId(fresh), fresh.driveFilter, pageToken)
                }
                _uiState.update {
                    it.copy(
                        driveLoading = false,
                        driveItems = it.driveItems + page.items,
                        driveNextPageToken = page.nextPageToken,
                        driveError = null
                    )
                }
            } catch (e: DriveFetchException) {
                driveFail(e)
            } catch (e: DriveAuthException) {
                driveFail(e)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                driveFail(e)
            }
        }
    }

    fun driveOpenFolder(folder: DriveItem) {
        if (!folder.isFolder) return
        _uiState.update {
            it.copy(drivePath = it.drivePath + DriveFolder(folder.id, folder.title), driveQuery = "", driveDrag = null)
        }
        driveRefresh()
    }

    /** Jumps to a breadcrumb: -1 = My Drive root, otherwise that index of the open path. */
    fun driveNavigateTo(index: Int) {
        _uiState.update { s ->
            val path = if (index < 0) emptyList() else s.drivePath.take(index + 1)
            s.copy(drivePath = path, driveQuery = "", driveDrag = null)
        }
        driveRefresh()
    }

    fun driveSetQuery(query: String) {
        _uiState.update { it.copy(driveQuery = query) }
        driveSearchJob?.cancel()
        driveSearchJob = viewModelScope.launch {
            delay(380)
            driveRefresh()
        }
    }

    fun driveSetFilter(filter: String) {
        if (_uiState.value.driveFilter == filter) return
        _uiState.update { it.copy(driveFilter = filter) }
        driveRefresh()
    }

    fun driveClearSearch() {
        driveSearchJob?.cancel()
        if (_uiState.value.driveQuery.isEmpty()) return
        _uiState.update { it.copy(driveQuery = "") }
        driveRefresh()
    }

    private fun defaultDriveTarget(s: StudioUiState): CanvasPoint {
        val cw = max(1f, s.canvasWidthDp)
        val ch = max(1f, s.canvasHeightDp)
        val ab = s.artboard
        // Use the part of the artboard that is visible above the open Drive sheet.
        val tl = canvasWorldToScreen(CanvasPoint(ab.x, ab.y), s.viewport, ab, cw, ch)
        val br = canvasWorldToScreen(CanvasPoint(ab.x + ab.width, ab.y + ab.height), s.viewport, ab, cw, ch)
        val x1 = tl.x.coerceAtLeast(8f)
        val x2 = br.x.coerceAtMost(cw - 8f)
        val sheetTop = if (s.activeSheet != null) {
            ch * (1f - s.sheetHeightPercent.coerceIn(24f, 94f) / 100f)
        } else {
            ch
        }
        val y1 = tl.y.coerceAtLeast(8f)
        val y2 = br.y.coerceAtMost(sheetTop - 8f)
        if (x2 - x1 < 40f || y2 - y1 < 40f) {
            // Artboard is almost fully behind the sheet: fall back to the sheet-free drop zone.
            val zone = HtmlBlockRules.dropZone(ab, s.viewport, cw, ch)
            return CanvasPoint(zone.centerX, zone.centerY)
        }
        return canvasScreenToWorld(CanvasPoint((x1 + x2) / 2f, (y1 + y2) / 2f), s.viewport, ab, cw, ch)
    }

    /** Tap action: downloads a Drive asset and places it on the visible part of the board. */
    fun addDriveAsset(item: DriveItem) {
        placeDriveAsset(item, null, null)
    }

    /** Downloads a Drive asset and adds it at the given board point, or the visible center. */
    fun placeDriveAsset(item: DriveItem, worldX: Float?, worldY: Float?) {
        val token = _uiState.value.driveToken
        if (token == null && !item.isSample) {
            announce("Connect Google Drive first")
            return
        }
        if (!item.placeable) {
            announce("Only SVG, images, PDF and AI files can be placed")
            return
        }
        if (_uiState.value.drivePlacingId != null) {
            announce("Still adding the last item")
            return
        }
        _uiState.update { it.copy(drivePlacingId = item.id, driveError = null) }
        viewModelScope.launch {
            val context = getApplication<Application>()
            val result = runCatching {
                val limit = when (item.kind) {
                    DriveAssetKind.SVG -> ImportLimits.MAX_SVG_BYTES
                    DriveAssetKind.IMAGE -> ImportLimits.MAX_IMAGE_BYTES
                    else -> ImportLimits.MAX_DOCUMENT_BYTES
                }
                val bytes = if (item.isSample) {
                    DriveSamples.bytes(context, item)
                } else {
                    DriveAssets.download(token.orEmpty(), item.id, limit)
                }
                when (item.kind) {
                    DriveAssetKind.SVG -> placeDriveSvg(item, bytes, worldX, worldY)
                    DriveAssetKind.IMAGE -> placeDriveImage(context, item, bytes, worldX, worldY)
                    DriveAssetKind.PDF, DriveAssetKind.AI -> {
                        val file = withContext(Dispatchers.IO) { DriveAssets.saveImportFile(context, item, bytes) }
                            ?: error("Could not save that file.")
                        importDocumentUri(Uri.fromFile(file).toString())
                    }
                    else -> error("Only SVG, images, PDF and AI files can be placed")
                }
            }
            _uiState.update { it.copy(drivePlacingId = null) }
            result.onFailure { error ->
                val message = error.message ?: "Could not add that Drive file"
                if (error is DriveAuthException) {
                    _uiState.update { it.copy(driveToken = null, driveError = message) }
                }
                announce(message)
            }
        }
    }

    private fun scaleAnchor(anchor: PathAnchor, k: Float): PathAnchor = anchor.copy(
        x = anchor.x * k,
        y = anchor.y * k,
        inX = anchor.inX * k,
        inY = anchor.inY * k,
        outX = anchor.outX * k,
        outY = anchor.outY * k
    )

    private suspend fun placeDriveSvg(item: DriveItem, bytes: ByteArray, worldX: Float?, worldY: Float?) {
        val text = bytes.toString(Charsets.UTF_8)
        val created = FigmaBridge.importSvgString(text)
        if (created.isEmpty()) error("That SVG could not be parsed.")
        val s = _uiState.value
        val ab = s.artboard
        val left = created.minOf { it.x }
        val top = created.minOf { it.y }
        val right = created.maxOf { it.x + it.width }
        val bottom = created.maxOf { it.y + it.height }
        val w = (right - left).coerceAtLeast(1f)
        val h = (bottom - top).coerceAtLeast(1f)
        val fallback = defaultDriveTarget(s)
        val targetX = worldX ?: fallback.x
        val targetY = worldY ?: fallback.y
        val maxDim = minOf(ab.width * 0.72f, 360f).coerceAtLeast(48f)
        val k = if (max(w, h) > maxDim) maxDim / max(w, h) else 1f
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        fun sx(v: Float): Float = targetX + (v - cx) * k
        fun sy(v: Float): Float = targetY + (v - cy) * k
        val placed = created.map { n ->
            var copy = n.copy(
                x = sx(n.x),
                y = sy(n.y),
                width = n.width * k,
                height = n.height * k
            )
            if (k != 1f) {
                copy = copy.copy(
                    anchors = n.anchors?.map { scaleAnchor(it, k) },
                    extraContours = n.extraContours?.map { loop -> loop.map { scaleAnchor(it, k) } },
                    clip = n.clip?.let { c ->
                        c.copy(
                            anchors = c.anchors.map { scaleAnchor(it, k) },
                            extraContours = c.extraContours.map { loop -> loop.map { scaleAnchor(it, k) } }
                        )
                    }
                )
            }
            copy
        }
        val name = item.title.take(42)
        val grouped = ImportGrouping.wrap(
            nodes = placed,
            groups = emptyList(),
            nodeIds = placed.map { it.id }.toSet(),
            groupId = VectorMath.uid("grp"),
            groupName = name
        )
        addNodes(grouped.nodes, "Added $name to canvas", grouped.groups)
        persistState(_uiState.value)
    }

    private suspend fun placeDriveImage(
        context: Context,
        item: DriveItem,
        bytes: ByteArray,
        worldX: Float?,
        worldY: Float?
    ) {
        val localUri = DriveAssets.saveImage(context, item, bytes) ?: error("Could not save that image.")
        val bounds = runCatching {
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            opts.outWidth to opts.outHeight
        }.getOrNull()
        val imgW = (bounds?.first ?: 0).takeIf { it > 0 } ?: 4
        val imgH = (bounds?.second ?: 0).takeIf { it > 0 } ?: 3
        val s = _uiState.value
        val ab = s.artboard
        val fallback = defaultDriveTarget(s)
        val targetX = worldX ?: fallback.x
        val targetY = worldY ?: fallback.y
        val maxW = minOf(ab.width * 0.72f, 360f).coerceAtLeast(40f)
        val maxH = (ab.height * 0.6f).coerceAtLeast(40f)
        val scale = minOf(maxW / imgW, maxH / imgH, 2f)
        val w = (imgW * scale).coerceAtLeast(24f)
        val h = (imgH * scale).coerceAtLeast(24f)
        val name = item.title.take(42)
        val node = SceneNode(
            id = VectorMath.uid("img"),
            name = name,
            type = NodeType.IMAGE,
            x = targetX - w / 2f,
            y = targetY - h / 2f,
            width = w,
            height = h,
            fill = FillValue("#27272A"),
            cornerRadius = s.tokens.radius,
            imageUri = localUri,
            imageFit = "fit"
        )
        // Phase G6: the placed image keeps its source id, checksum and modified time.
        val linkedNode = com.example.inkstudio.data.AssetLinks.linkAll(
            listOf(node),
            { n -> com.example.inkstudio.data.AssetLinks.probeUri(context, n.imageUri) }
        ).single()
        addNode(linkedNode)
        announce("Added $name to canvas")
        persistState(_uiState.value)
    }

    // --- Drag from a Drive tile onto the canvas ---

    fun beginDriveDrag(item: DriveItem, xDp: Float, yDp: Float) {
        if (!item.placeable) return
        _uiState.update { it.copy(driveDrag = DriveDragState(item, xDp, yDp)) }
    }

    fun moveDriveDrag(xDp: Float, yDp: Float) {
        _uiState.update { s ->
            val drag = s.driveDrag ?: return@update s
            s.copy(driveDrag = drag.copy(x = xDp, y = yDp))
        }
    }

    fun cancelDriveDrag() {
        _uiState.update { it.copy(driveDrag = null) }
    }

    /** Drops the dragged item where the finger is, if it is above the sheet on the canvas. */
    fun dropDriveDrag() {
        val s = _uiState.value
        val drag = s.driveDrag ?: return
        _uiState.update { it.copy(driveDrag = null) }
        if (drag.y < 0f) return
        val sheetTopDp = s.canvasOriginY + s.canvasHeightDp * (1f - s.sheetHeightPercent.coerceIn(24f, 94f) / 100f)
        if (drag.y >= sheetTopDp) {
            announce("Drop on the canvas above the sheet")
            return
        }
        val local = CanvasPoint(drag.x - s.canvasOriginX, drag.y - s.canvasOriginY)
        val world = canvasScreenToWorld(local, s.viewport, s.artboard, s.canvasWidthDp, s.canvasHeightDp)
        placeDriveAsset(drag.item, world.x, world.y)
    }

    // ---- Phase H2 item 16: image crop, straighten and photo adjustments ----

    private var cropBase: PhotoFx.CropBase? = null
    private var cropNodeId: String? = null
    private var cropDragRecorded = false
    private var cropBounds: Pair<Int, Int>? = null
    private var fxChangeActive = false

    private fun singleSelectedNode(): SceneNode? {
        val s = _uiState.value
        val id = s.selectedIds.singleOrNull() ?: return null
        return s.nodes.firstOrNull { it.id == id }
    }

    private fun imageBounds(uriString: String?): Pair<Int, Int>? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (uri.scheme == "file") BitmapFactory.decodeFile(uri.path, opts)
            else getApplication<Application>().contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
        }.getOrNull()
    }

    /** Recomputes the crop frame of the selected image for the Crop tool; clears it for any other state. */
    fun refreshCropFrame() {
        val s = _uiState.value
        val n = singleSelectedNode()
        if (s.activeTool != ToolId.CROP || n == null || n.type != NodeType.IMAGE || n.imageUri.isNullOrBlank()) {
            cropBase = null
            cropNodeId = null
            if (s.cropFrame.isNotEmpty()) _uiState.update { it.copy(cropFrame = emptyList()) }
            return
        }
        val bounds = imageBounds(n.imageUri)
        if (bounds == null) {
            cropBase = null
            cropNodeId = null
            if (s.cropFrame.isNotEmpty()) _uiState.update { it.copy(cropFrame = emptyList()) }
            return
        }
        val base = PhotoFx.cropBase(n.crop, n.x, n.y, n.width, n.height, bounds.first, bounds.second)
        cropBase = base
        cropNodeId = n.id
        cropBounds = bounds
        val c = base.crop
        val corners = listOf(
            Offset(PhotoFx.cornerWorld(base, c.left, c.top).first, PhotoFx.cornerWorld(base, c.left, c.top).second),
            Offset(PhotoFx.cornerWorld(base, c.right, c.top).first, PhotoFx.cornerWorld(base, c.right, c.top).second),
            Offset(PhotoFx.cornerWorld(base, c.right, c.bottom).first, PhotoFx.cornerWorld(base, c.right, c.bottom).second),
            Offset(PhotoFx.cornerWorld(base, c.left, c.bottom).first, PhotoFx.cornerWorld(base, c.left, c.bottom).second)
        )
        if (s.cropFrame != corners) _uiState.update { it.copy(cropFrame = corners) }
    }

    /** One crop drag: the frame follows the handle, the source image stays put; a single undo step per drag. */
    fun beginCropDrag(handle: Int) {
        val s = _uiState.value
        if (s.activeTool != ToolId.CROP) return
        val n = singleSelectedNode() ?: return
        if (n.type != NodeType.IMAGE) return
        if (cropNodeId != n.id || cropBase == null) refreshCropFrame()
        cropDragRecorded = false
    }

    fun cropDragTo(handle: Int, wx: Float, wy: Float) {
        val base = cropBase ?: return
        val id = cropNodeId ?: return
        val s = _uiState.value
        val n = s.nodes.firstOrNull { it.id == id } ?: return
        val upd = PhotoFx.dragCropCorner(base, handle, wx, wy)
        if (n.x == upd.x && n.y == upd.y && n.width == upd.w && n.height == upd.h && n.crop == upd.crop) return
        if (!cropDragRecorded) {
            pushSnapshot()
            cropDragRecorded = true
        }
        _uiState.update { cur ->
            cur.copy(nodes = cur.nodes.map {
                if (it.id == id) it.copy(x = upd.x, y = upd.y, width = upd.w, height = upd.h, crop = upd.crop) else it
            })
        }
        val c = upd.crop
        val corners = listOf(
            Offset(PhotoFx.cornerWorld(base, c.left, c.top).first, PhotoFx.cornerWorld(base, c.left, c.top).second),
            Offset(PhotoFx.cornerWorld(base, c.right, c.top).first, PhotoFx.cornerWorld(base, c.right, c.top).second),
            Offset(PhotoFx.cornerWorld(base, c.right, c.bottom).first, PhotoFx.cornerWorld(base, c.right, c.bottom).second),
            Offset(PhotoFx.cornerWorld(base, c.left, c.bottom).first, PhotoFx.cornerWorld(base, c.left, c.bottom).second)
        )
        _uiState.update { it.copy(cropFrame = corners) }
    }

    fun endCropDrag() {
        if (cropDragRecorded) announce("Crop applied", undoable = true)
        cropDragRecorded = false
    }

    /** Straighten by [delta] degrees (-45..45), one undo step per call. */
    fun cropStraighten(delta: Float) {
        val n = singleSelectedNode() ?: return
        if (n.type != NodeType.IMAGE) {
            announce("Select an image to crop")
            return
        }
        val cur = n.crop ?: ImageCrop()
        val next = cur.copy(angle = (cur.angle + delta).coerceIn(-PhotoFx.ANGLE_MAX, PhotoFx.ANGLE_MAX))
        if (next == cur) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(crop = next) else it }) }
        if (_uiState.value.activeTool == ToolId.CROP) refreshCropFrame()
        announce("Straighten ${next.angle.roundToInt()}°", undoable = true)
    }

    /** Reset crop: back to the whole image, angle 0, whole image visible in the node box. */
    fun resetImageCrop() {
        val n = singleSelectedNode() ?: return
        if (n.type != NodeType.IMAGE) return
        val bounds = imageBounds(n.imageUri) ?: cropBounds ?: return
        val full = PhotoFx.fullImageBox(n.crop, n.x, n.y, n.width, n.height, bounds.first, bounds.second)
        pushSnapshot()
        _uiState.update { s ->
            s.copy(nodes = s.nodes.map {
                if (it.id == n.id) it.copy(x = full.x, y = full.y, width = full.w, height = full.h, crop = null) else it
            })
        }
        cropBase = null
        cropNodeId = null
        refreshCropFrame()
        announce("Crop reset", undoable = true)
    }

    /** One photo adjustment step (field: brightness, contrast, saturation, temperature, exposure; value -100..100). */
    fun setImageAdjust(field: String, value: Float) {
        val n = singleSelectedNode() ?: return
        if (n.type != NodeType.IMAGE) return
        val v = value.coerceIn(PhotoFx.ADJUST_MIN, PhotoFx.ADJUST_MAX)
        val cur = n.adjust ?: PhotoAdjust()
        val next = cur.with(field, v)
        if (next == cur && n.adjust != null) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(adjust = if (next.isNeutral) null else next) else it }) }
        announce("${field.replaceFirstChar { it.uppercase() }} ${v.roundToInt()}", undoable = true)
    }

    /** Reset all photo adjustments of the selected image. */
    fun resetImageAdjust() {
        val n = singleSelectedNode() ?: return
        if (n.type != NodeType.IMAGE || n.adjust == null) return
        pushSnapshot()
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(adjust = null) else it }) }
        announce("Adjustments reset", undoable = true)
    }

    // ---- Phase H2 item 17: layer effects (blur, grain, texture) ----

    private fun storedFx(fx: LayerFxModel): LayerFxModel? = if (fx.blur < 0.5f && fx.grain <= 0f && fx.texture == null) null else fx

    /** Starts a continuous change (slider drag): the next [setLayerFx] records the undo snapshot. */
    fun beginFxChange() {
        fxChangeActive = false
    }

    fun endFxChange() {
        fxChangeActive = false
    }

    /** Blur radius (0..40), grain amount (0..100), grain size (1..8) or texture amount (0..100). */
    fun setLayerFx(field: String, value: Float) {
        val n = singleSelectedNode() ?: return
        val cur = n.fx ?: LayerFxModel()
        val next = when (field) {
            "blur" -> cur.copy(blur = value.coerceIn(0f, LayerFx.BLUR_MAX))
            "grain" -> cur.copy(grain = value.coerceIn(0f, LayerFx.GRAIN_MAX))
            "grainSize" -> cur.copy(grainSize = value.coerceIn(LayerFx.GRAIN_SIZE_MIN, LayerFx.GRAIN_SIZE_MAX))
            "textureAmount" -> cur.copy(textureAmount = value.coerceIn(0f, LayerFx.TEXTURE_AMOUNT_MAX))
            else -> cur
        }
        if (next == cur && n.fx != null) return
        if (!fxChangeActive) {
            pushSnapshot()
            fxChangeActive = true
        }
        val stored = storedFx(next)
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(fx = stored) else it }) }
    }

    /** Picks a built-in texture (null clears it): one undo step. */
    fun setLayerFxTexture(name: String?) {
        val n = singleSelectedNode() ?: return
        val cur = n.fx ?: LayerFxModel()
        val next = cur.copy(texture = name)
        if (next == cur && n.fx != null) return
        if (n.fx == null && storedFx(next) == null) return
        pushSnapshot()
        fxChangeActive = false
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(fx = storedFx(next)) else it }) }
        announce("Texture ${LayerFx.textureLabel(name)}", undoable = true)
    }

    /** Blend mode of the texture overlay: one undo step. */
    fun setLayerFxTextureBlend(mode: BlendModeType) {
        val n = singleSelectedNode() ?: return
        val cur = n.fx ?: return
        if (cur.textureBlend == mode) return
        pushSnapshot()
        fxChangeActive = false
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(fx = cur.copy(textureBlend = mode)) else it }) }
        announce("Texture blend ${PhotoFx.blendLabel(mode)}", undoable = true)
    }

    /** Clears blur, grain and texture on the selected node. */
    fun resetLayerFx() {
        val n = singleSelectedNode() ?: return
        if (n.fx == null) return
        pushSnapshot()
        fxChangeActive = false
        _uiState.update { s -> s.copy(nodes = s.nodes.map { if (it.id == n.id) it.copy(fx = null) else it }) }
        announce("Effects cleared", undoable = true)
    }

}
