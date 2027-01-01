package com.example.inkstudio.ui.canvas

import com.example.inkstudio.ui.components.rememberGatedHaptic

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas as FoundationCanvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.SceneFrameDamageTracker
import com.example.inkstudio.engine.SceneNonce
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.studio.BlockAtomsState
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.ui.studio.EditableBlockRenderer
import com.example.inkstudio.ui.sheets.SwapIconSheet
import com.example.inkstudio.ui.studio.LiveBlockTouchController
import com.example.inkstudio.ui.studio.LiveBlockWebSurface
import com.example.inkstudio.ui.studio.WebIcons
import com.example.inkstudio.ui.theme.WheelChrome
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private fun CanvasRect.toComposeRect(): Rect = Rect(left, top, right, bottom)

private data class SelectionBox(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float,
    val single: SceneNode?
)

/** Per-scene draw lookups (grouping, master placements, link probes), built once. */
private class CanvasDrawCache(
    val nodesByBoard: Map<String, List<SceneNode>>,
    val lowDetailByBoard: Map<String, List<SceneNode>>,
    val placedByBoard: Map<String, List<com.example.inkstudio.data.MasterPages.Placed>>,
    val contrastByBoard: Map<String, List<SceneNode>>,
    val componentNodesByBoard: Map<String, List<Pair<Int, SceneNode>>>,
    val blockStateNodes: List<SceneNode>,
    val linkStatuses: Map<String, String>
)

private fun selectionBoxOf(nodes: List<SceneNode>): SelectionBox? {
    if (nodes.isEmpty()) return null
    if (nodes.size == 1) {
        val n = nodes[0]
        return SelectionBox(n.x, n.y, n.width, n.height, n.rotation, n)
    }
    val minX = nodes.minOf { it.x }
    val minY = nodes.minOf { it.y }
    val maxX = nodes.maxOf { it.x + it.width }
    val maxY = nodes.maxOf { it.y + it.height }
    return SelectionBox(minX, minY, maxX - minX, maxY - minY, 0f, null)
}


@Composable
private fun DamageCanvas(
    modifier: Modifier,
    damage: List<com.example.inkstudio.engine.DirtyRect>,
    content: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit
) {
    Canvas(modifier = modifier) {
        val clip = DamageClip.pathFor(damage, size.width, size.height)
        if (clip == null) content() else clipPath(clip) { content() }
    }
}

@Composable
fun VectorCanvasView(
    state: StudioUiState,
    onViewportChange: (CanvasViewport) -> Unit,
    onSelectNodes: (List<String>) -> Unit,
    onLiveGuides: (List<SmartGuide>) -> Unit,
    onMutateNodes: (Boolean, (List<SceneNode>) -> List<SceneNode>) -> Unit,
    onAddNode: (SceneNode) -> Unit,
    onStartTextEdit: (String?) -> Unit,
    onAppendPenAnchor: (PathAnchor) -> Unit,
    onUpdateLastPenAnchor: ((PathAnchor) -> PathAnchor) -> Unit,
    onCommitPenDraft: (Boolean) -> Unit,
    onCancelPenDraft: () -> Unit,
    onSampleColor: (SceneNode) -> Unit,
    /** Phase H1: lasso loop closed, polygon vertex tapped, freehand stroke finished, wand and bucket taps. */
    onLassoCommit: (List<CanvasPoint>) -> Unit = {},
    onLassoPoint: (CanvasPoint) -> Unit = {},
    onFreehandCommit: (List<CanvasPoint>) -> Unit = {},
    onWandAt: (Float, Float) -> Unit = { _, _ -> },
    onBucketAt: (Float, Float) -> Unit = { _, _ -> },
    /** Phase H2 item 16: crop frame handle drag (handle 0..3 from top-left clockwise) and frame refresh. */
    onCropRefresh: () -> Unit = {},
    onCropDragStart: (Int) -> Unit = {},
    onCropDragTo: (Int, Float, Float) -> Unit = { _, _, _ -> },
    onCropDragEnd: () -> Unit = {},
    onZoomFitOrSelection: () -> Unit,
    onSelectAnchor: (Int) -> Unit = {},
    onToolReturnSelect: () -> Unit,
    onOpenEditSheet: () -> Unit,
    onLongPressEmpty: (Float, Float) -> Unit = { _, _ -> },
    onLongPressSelection: (Float, Float) -> Unit = { _, _ -> },
    /** A6: long-press on a block opens the contextual chip row (id, touch x, touch y in canvas px). */
    onBlockContextMenu: ((String, Float, Float) -> Unit)? = null,
    onToggleSelection: (List<String>, Boolean) -> Unit = { _, _ -> },
    onDuplicateSelected: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    onGroupSelected: () -> Unit = {},
    onUngroupSelected: () -> Unit = {},
    onSeparateBlock: (String) -> Unit = {},
    onSwapIcon: (String, String) -> Unit = { _, _ -> },
    onCycleVariant: (Int) -> Unit = {},
    onBlockContrast: (String, String) -> Unit = { _, _ -> },
    onBlockEngineState: (String, BlockAtomsState) -> Unit = { _, _ -> },
    onEnterAtomMode: (String) -> Unit = {},
    onPickAtom: (String, String) -> Unit = { _, _ -> },
    onBeginAtomTextEdit: (String, String) -> Unit = { _, _ -> },
    onClearAtomPick: () -> Unit = {},
    onExitAtomMode: () -> Unit = {},
    onCanvasSizeChange: (Float, Float) -> Unit = { _, _ -> },
    onCanvasOriginChange: (Float, Float) -> Unit = { _, _ -> },
    onMovePinnedGuide: (String, Float, Boolean) -> Unit = { _, _, _ -> },
    onRemovePinnedGuide: (String) -> Unit = {},
    onUpdateGradient: (String, com.example.inkstudio.model.LinearGradientFill, Boolean) -> Unit = { _, _, _ -> },
    onMoveLogoCircle: (Float, Float, Boolean) -> Unit = { _, _, _ -> },
    /** Phase D: corner dot drag -> (cornerIndex 0..3 clockwise from TL, new radius px, recordHistory). */
    onCornerRadius: (Int, Float, Boolean) -> Unit = { _, _, _ -> },
    onInteractionChange: (Boolean) -> Unit = {},
    focusMode: Boolean = false,
    legacySelectionPill: Boolean = true,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    // Phase G2: story flow is cached. It is laid out again only when the story text,
    // a frame box (position, size, link) or a wrap setting changes.
    val storyFlowCache = remember { com.example.inkstudio.data.TextFlowCache() }
    // Phase G5: the {page} token resolves to the active page number before stories are laid out.
    val storyFlows by androidx.compose.runtime.derivedStateOf {
        val pageNo = com.example.inkstudio.data.MasterPages.pageNumber(state.pages, state.artboards, state.activeArtboardId)
        val stories = state.stories.map {
            if (com.example.inkstudio.data.MasterPages.TOKEN in it.text) {
                it.copy(text = com.example.inkstudio.data.MasterPages.resolveText(it.text, pageNo))
            } else it
        }
        storyFlowCache.flows(stories, state.nodes)
    }
    // I5: ids of frames whose story text does not fit (preflight error).
    val oversetFrameIds by androidx.compose.runtime.derivedStateOf {
        storyFlows.values.filter { it.isOverset }.mapNotNull { it.oversetFrameId }.toSet()
    }
    val density = LocalDensity.current
    // Loading guard: while the board and its viewport are being restored, report the
    // real canvas size and draw nothing. The first frame stays cheap, and the old
    // default viewport never flashes before the fitted one is applied.
    if (!state.viewportReady) {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val densityScale = density.density
            val w = constraints.maxWidth / densityScale
            val h = constraints.maxHeight / densityScale
            LaunchedEffect(w, h) { onCanvasSizeChange(w, h) }
        }
        return
    }
    // Cheap identity keys: remember()/LaunchedEffect() keys use equals(), so keying
    // on the node list itself deep-compares every node (and its anchors) per frame.
    val nodesKey = System.identityHashCode(state.nodes)
    val artboardsKey = System.identityHashCode(state.artboards)
    val latestState by rememberUpdatedState(state)
    val latestOnViewportChange by rememberUpdatedState(onViewportChange)
    val latestOnSelectNodes by rememberUpdatedState(onSelectNodes)
    val latestOnLassoCommit by rememberUpdatedState(onLassoCommit)
    val latestOnLassoPoint by rememberUpdatedState(onLassoPoint)
    val latestOnFreehandCommit by rememberUpdatedState(onFreehandCommit)
    val latestOnWandAt by rememberUpdatedState(onWandAt)
    val latestOnBucketAt by rememberUpdatedState(onBucketAt)
    val latestOnCropRefresh by rememberUpdatedState(onCropRefresh)
    val latestOnCropDragStart by rememberUpdatedState(onCropDragStart)
    val latestOnCropDragTo by rememberUpdatedState(onCropDragTo)
    val latestOnCropDragEnd by rememberUpdatedState(onCropDragEnd)
    // Phase H2 item 17: blur layers for nodes with a blur radius (GraphicsLayer, API 31+).
    val fxLayers = listOf(
        androidx.compose.ui.graphics.rememberGraphicsLayer(),
        androidx.compose.ui.graphics.rememberGraphicsLayer(),
        androidx.compose.ui.graphics.rememberGraphicsLayer(),
        androidx.compose.ui.graphics.rememberGraphicsLayer()
    )
    LaunchedEffect(state.activeTool, state.selectedIds, state.cropFrame, nodesKey, state.nodes.size) {
        latestOnCropRefresh()
    }
    val latestOnLiveGuides by rememberUpdatedState(onLiveGuides)
    val latestOnMutateNodes by rememberUpdatedState(onMutateNodes)
    val latestOnAddNode by rememberUpdatedState(onAddNode)
    val latestOnStartTextEdit by rememberUpdatedState(onStartTextEdit)
    val latestOnAppendPenAnchor by rememberUpdatedState(onAppendPenAnchor)
    val latestOnUpdateLastPenAnchor by rememberUpdatedState(onUpdateLastPenAnchor)
    val latestOnCommitPenDraft by rememberUpdatedState(onCommitPenDraft)
    val latestOnCancelPenDraft by rememberUpdatedState(onCancelPenDraft)
    val latestOnSampleColor by rememberUpdatedState(onSampleColor)
    val latestOnZoomFitOrSelection by rememberUpdatedState(onZoomFitOrSelection)
    val latestOnSelectAnchor by rememberUpdatedState(onSelectAnchor)
    val latestOnToolReturnSelect by rememberUpdatedState(onToolReturnSelect)
    val latestOnOpenEditSheet by rememberUpdatedState(onOpenEditSheet)
    val latestOnLongPressEmpty by rememberUpdatedState(onLongPressEmpty)
    val latestOnLongPressSelection by rememberUpdatedState(onLongPressSelection)
    val latestOnBlockContextMenu by rememberUpdatedState(onBlockContextMenu)
    val latestOnToggleSelection by rememberUpdatedState(onToggleSelection)
    val latestOnBlockEngineState by rememberUpdatedState(onBlockEngineState)
    val latestOnEnterAtomMode by rememberUpdatedState(onEnterAtomMode)
    val latestOnPickAtom by rememberUpdatedState(onPickAtom)
    val latestOnBeginAtomTextEdit by rememberUpdatedState(onBeginAtomTextEdit)
    val latestOnClearAtomPick by rememberUpdatedState(onClearAtomPick)
    val latestOnExitAtomMode by rememberUpdatedState(onExitAtomMode)
    val latestOnMoveGuide by rememberUpdatedState(onMovePinnedGuide)
    val latestOnRemoveGuide by rememberUpdatedState(onRemovePinnedGuide)
    val latestOnInteractionChange by rememberUpdatedState(onInteractionChange)
    val latestOnMoveLogoCircle by rememberUpdatedState(onMoveLogoCircle)
    val latestOnCornerRadius by rememberUpdatedState(onCornerRadius)
    DisposableEffect(Unit) {
        onDispose { latestOnInteractionChange(false) }
    }

    val gestureMachine = remember { CanvasGestureMachine() }
    // Job 363: metadata of the last drawn frame. Written by the draw pass and
    // read by the gesture hit test, so a click uses the bounds that were painted.
    val renderMetaRef = remember { object { var value: com.example.inkstudio.engine.RenderMetadata? = null } }
    val frameDamageTracker = remember { SceneFrameDamageTracker() }
    val sceneNonce = remember { SceneNonce() }
    // A6: long-press on a block opens the contextual chip row when a listener is set.
    gestureMachine.blockContextMenuEnabled = onBlockContextMenu != null
    gestureMachine.onBlockContextMenu = { id, x, y -> latestOnBlockContextMenu?.invoke(id, x, y) }
    val haptic = rememberGatedHaptic()
    var lastRotationSnapStep by remember { mutableStateOf<Int?>(null) }
    var marqueeRect by remember { mutableStateOf<Rect?>(null) }
    var draftShapeRect by remember { mutableStateOf<Rect?>(null) }
    // Phase H1: live lasso loop and pencil / brush stroke in world coords.
    var lassoPath by remember { mutableStateOf<List<CanvasPoint>?>(null) }
    var freehandPath by remember { mutableStateOf<List<CanvasPoint>?>(null) }
    val context = LocalContext.current
    val latestOriginChange by rememberUpdatedState(onCanvasOriginChange)
    val previewIds = remember(nodesKey, state.nodes.size) {
        state.nodes.mapNotNull { it.htmlBlockId }.distinct()
    }
    LaunchedEffect(previewIds) {
        // The previews of the blocks on this board are referenced; memory pressure
        // may drop every other preview first.
        BlockPreviewStore.setPinned(previewIds)
        previewIds.forEach { id ->
            HtmlBlockCatalogue.find(context, id)?.let { rec -> BlockPreviewStore.ensure(context, rec) }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                latestOriginChange(pos.x / density.density, pos.y / density.density)
            }
    ) {
        val densityScale = density.density
        val canvasWidthPx = constraints.maxWidth.toFloat()
        val canvasHeightPx = constraints.maxHeight.toFloat()
        val canvasWidthDp = canvasWidthPx / densityScale
        val canvasHeightDp = canvasHeightPx / densityScale
        LaunchedEffect(canvasWidthDp, canvasHeightDp) { onCanvasSizeChange(canvasWidthDp, canvasHeightDp) }
        val latestOnCanvasOriginChange by rememberUpdatedState(onCanvasOriginChange)
        LaunchedEffect(Unit) {
            // Report the canvas origin once; it only moves with window inset changes.
        }
        val zoom = state.viewport.zoom
        val renderScale = zoom * densityScale
        val activeBoard = state.artboard
        val boardCenterX = activeBoard.x + activeBoard.width / 2f
        val boardCenterY = activeBoard.y + activeBoard.height / 2f
        val originX = canvasWidthPx / 2f + state.viewport.panX * densityScale - boardCenterX * renderScale
        val originY = canvasHeightPx / 2f + state.viewport.panY * densityScale - boardCenterY * renderScale
        val renderSceneNonce = remember(
            nodesKey, state.nodes.size,
            artboardsKey, state.artboards.size,
            state.activeArtboardId,
            System.identityHashCode(state.tokens),
            System.identityHashCode(state.pages), state.pages.size,
            System.identityHashCode(state.stories), state.stories.size,
            System.identityHashCode(state.paragraphStyles), state.paragraphStyles.size,
            System.identityHashCode(state.characterStyles), state.characterStyles.size
        ) { sceneNonce.triggerUpdate() }
        val renderFrameId = renderSceneNonce * 31 + state.motion.currentTimeMs.toInt()
        // Job 5: parent placement times local placement, cached per frame.
        val placementCache = remember { com.example.inkstudio.engine.PlacementCache<String>() }
        // Element nonce: SceneNode is immutable and every edit replaces the instance,
        // so identity is enough. Computed once per node list, never per pan/zoom frame.
        val elementNonces = remember(nodesKey, state.nodes.size) {
            val out = HashMap<String, Int>(state.nodes.size * 2)
            for (node in state.nodes) out[node.id] = System.identityHashCode(node)
            out
        }

        // Web VectorCanvas selAccent follows the wheel palette.
        val selAccent = WheelChrome.selectionAccent(state.wheelPalette)
        val selectedNodes = remember(nodesKey, state.nodes.size, state.selectedIds) {
            if (state.selectedIds.isEmpty()) emptyList() else state.nodes.filter { it.id in state.selectedIds }
        }
        val selectedIdSet = if (state.selectedIds.isEmpty()) emptySet() else state.selectedIds.toHashSet()
        val motionActive = state.motion.isPlaying || state.motion.currentTimeMs > 0L || state.motionTweenActive

        // Every HTML block on the active board is live while the board rests and no sheet is open.
        val blockRecords = remember(System.identityHashCode(state.htmlBlocks), state.htmlBlocks.size) {
            state.htmlBlocks.associateBy { it.id }
        }
        val htmlNodesOnActiveBoard = remember(nodesKey, state.nodes.size, state.activeArtboardId) {
            state.nodes.filter {
                it.visible && !it.htmlBlockId.isNullOrBlank() && it.artboardId.ifBlank { state.activeArtboardId } == state.activeArtboardId
            }
        }

        // Viewport culling and per-page grouping, computed once per scene or camera
        // change. A frame then only draws the active page and visible neighbour pages.
        val visibleWorld = remember(state.viewport, activeBoard, canvasWidthDp, canvasHeightDp) {
            CanvasCull.visibleWorldRect(state.viewport, activeBoard, canvasWidthDp, canvasHeightDp)
        }
        val visibleBoards = remember(state.artboards, visibleWorld) {
            state.artboards.filter { CanvasCull.isBoardVisible(it, visibleWorld) }
        }
        val lowDetailColors = remember { HashMap<String, Color>() }
        val drawCache = remember(nodesKey, state.nodes.size, artboardsKey, state.artboards.size, state.activeArtboardId) {
            val placedByBoard = HashMap<String, List<com.example.inkstudio.data.MasterPages.Placed>>(state.artboards.size)
            for (board in state.artboards) {
                placedByBoard[board.id] = com.example.inkstudio.data.MasterPages.placedOn(state.nodes, state.artboards, board.id)
            }
            val componentNodes = HashMap<String, MutableList<Pair<Int, SceneNode>>>()
            state.nodes.forEachIndexed { idx, node ->
                if (node.type != NodeType.COMPONENT && node.type != NodeType.IMAGE) return@forEachIndexed
                val owner = node.artboardId.ifBlank { state.activeArtboardId }
                componentNodes.getOrPut(owner) { ArrayList() }.add(idx to node)
            }
            CanvasDrawCache(
                nodesByBoard = CanvasCull.nodesByBoard(state.nodes, state.artboards),
                lowDetailByBoard = CanvasCull.lowDetailNodesByBoard(state.nodes, state.artboards),
                placedByBoard = placedByBoard,
                contrastByBoard = placedByBoard.mapValues { entry -> entry.value.map { it.node } },
                componentNodesByBoard = componentNodes,
                blockStateNodes = CanvasCull.blockStateNodes(state.nodes, state.activeArtboardId),
                linkStatuses = state.nodes
                    .filter { it.type == NodeType.IMAGE && com.example.inkstudio.data.AssetLinks.isLink(it) }
                    .associate { n ->
                        n.id to com.example.inkstudio.data.AssetLinks.statusOf(n) { x ->
                            com.example.inkstudio.data.AssetLinks.probeUri(context, x.imageUri)
                        }
                    }
            )
        }
        // Do not key on node bounds: the block engine updates the node height
        // after measuring the page, and remounting on that change would reload
        // the WebView in a loop (web LKLayer keeps the iframe mounted).
        val liveKey = htmlNodesOnActiveBoard.joinToString("|") { n -> "${n.id}:${n.htmlBlockId}" } +
            "|${state.motion.isPlaying}"
        var boardResting by remember { mutableStateOf(true) }
        LaunchedEffect(liveKey) {
            if (htmlNodesOnActiveBoard.isNotEmpty()) {
                boardResting = false
                delay(130)
                boardResting = true
            }
        }
        // Web LKLayer: one selected live block gets pointer events; its own
        // controls work on the canvas. The canvas keeps the border, handles and
        // everything outside the block.
        val liveTouchNode = interactiveLiveNode(state, boardResting)
        val liveTouchController = remember { LiveBlockTouchController() }
        // Leaving live interaction (deselect, atoms mode, a sheet, text edit)
        // releases the block's input and closes the keyboard.
        LaunchedEffect(liveTouchNode?.id) {
            liveTouchController.clearFocus()
        }

        val selectionBox = selectionBoxOf(selectedNodes)
        // Screen-space AABB of the selection (dp), used by the selection pill and swap chip.
        val selectionScreenBox: Rect? = selectionBox?.let { box ->
            val cx = box.x + box.width / 2f
            val cy = box.y + box.height / 2f
            val rad = Math.toRadians(box.rotation.toDouble())
            val cos = kotlin.math.cos(rad).toFloat()
            val sin = kotlin.math.sin(rad).toFloat()
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            listOf(
                box.x to box.y,
                box.x + box.width to box.y,
                box.x to box.y + box.height,
                box.x + box.width to box.y + box.height
            ).forEach { (wx, wy) ->
                val dx = wx - cx
                val dy = wy - cy
                val p = canvasWorldToScreen(
                    CanvasPoint(cx + dx * cos - dy * sin, cy + dx * sin + dy * cos),
                    state.viewport,
                    activeBoard,
                    canvasWidthDp,
                    canvasHeightDp
                )
                if (p.x < minX) minX = p.x
                if (p.y < minY) minY = p.y
                if (p.x > maxX) maxX = p.x
                if (p.y > maxY) maxY = p.y
            }
            Rect(minX, minY, maxX, maxY)
        }
        var pillSize by remember { mutableStateOf(IntSize.Zero) }
        var swapTargetNodeId by remember { mutableStateOf<String?>(null) }

        val gestureOverlayModifier = Modifier
            .fillMaxSize()
            .testTag("vector_canvas")
            .pointerInput(Unit) {
                    val d = density.density
                    val machine = gestureMachine

                    fun applyActions(actions: List<CanvasGestureAction>) {
                        for (action in actions) {
                            when (action) {
                                is CanvasGestureAction.SetViewport -> latestOnViewportChange(action.viewport)
                                is CanvasGestureAction.Select -> latestOnSelectNodes(action.ids)
                                is CanvasGestureAction.SelectAnchor -> latestOnSelectAnchor(action.index)
                                is CanvasGestureAction.SetNodes -> {
                                    val selId = latestState.selectedIds.singleOrNull()
                                    val prevRot = selId?.let { id -> latestState.nodes.firstOrNull { it.id == id }?.rotation }
                                    latestOnMutateNodes(action.recordHistory) { action.nodes }
                                    val nextRot = selId?.let { id -> action.nodes.firstOrNull { it.id == id }?.rotation }
                                    if (prevRot != null && nextRot != null && abs(nextRot - prevRot) > 0.01f) {
                                        val step = Math.round(nextRot / 15f)
                                        if (lastRotationSnapStep != null && lastRotationSnapStep != step) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        lastRotationSnapStep = step
                                    }
                                }
                                is CanvasGestureAction.SetGuides -> latestOnLiveGuides(action.guides)
                                is CanvasGestureAction.SetMarquee -> marqueeRect = action.rect?.toComposeRect()
                                is CanvasGestureAction.SetDraftShape -> draftShapeRect = action.rect?.toComposeRect()
                                is CanvasGestureAction.SetLassoPath -> lassoPath = action.points
                                is CanvasGestureAction.LassoPolygonPoint -> latestOnLassoPoint(CanvasPoint(action.x, action.y))
                                is CanvasGestureAction.CommitLasso -> {
                                    lassoPath = null
                                    latestOnLassoCommit(action.points)
                                }
                                is CanvasGestureAction.SetFreehandStroke -> freehandPath = action.points
                                is CanvasGestureAction.CommitFreehandStroke -> {
                                    freehandPath = null
                                    latestOnFreehandCommit(action.points)
                                }
                                is CanvasGestureAction.WandAt -> latestOnWandAt(action.x, action.y)
                                is CanvasGestureAction.BucketAt -> latestOnBucketAt(action.x, action.y)
                                is CanvasGestureAction.StartTextEdit -> latestOnStartTextEdit(action.nodeId)
                                CanvasGestureAction.OpenEditSheet -> latestOnOpenEditSheet()
                                CanvasGestureAction.ZoomToSelection -> latestOnZoomFitOrSelection()
                                is CanvasGestureAction.EnterAtomMode -> latestOnEnterAtomMode(action.nodeId)
                                CanvasGestureAction.ExitAtomMode -> latestOnExitAtomMode()
                                is CanvasGestureAction.PickAtom -> {
                                    val atom = latestState.blockAtoms[action.nodeId]?.firstOrNull { it.id == action.atomId }
                                    // Web LKLayer: a text atom opens inline editing on the
                                    // canvas; other atoms open the Inspector piece card.
                                    if (atom?.kind == "text") {
                                        latestOnBeginAtomTextEdit(action.nodeId, action.atomId)
                                    } else {
                                        latestOnPickAtom(action.nodeId, action.atomId)
                                    }
                                }
                                is CanvasGestureAction.ClearAtomPick -> latestOnClearAtomPick()
                                is CanvasGestureAction.SampleNode -> {
                                    latestState.nodes.firstOrNull { it.id == action.nodeId }
                                        ?.let { latestOnSampleColor(it) }
                                }
                                is CanvasGestureAction.AppendPenPoint -> {
                                    latestOnAppendPenAnchor(
                                        PathAnchor(
                                            id = VectorMath.uid("p"),
                                            x = action.x,
                                            y = action.y,
                                            inX = action.x,
                                            inY = action.y,
                                            outX = action.x,
                                            outY = action.y,
                                            mode = AnchorMode.CORNER
                                        )
                                    )
                                }
                                is CanvasGestureAction.UpdatePenPull -> {
                                    latestOnUpdateLastPenAnchor { a ->
                                        val dx = action.x - a.x
                                        val dy = action.y - a.y
                                        a.copy(
                                            outX = a.x + dx,
                                            outY = a.y + dy,
                                            inX = a.x - dx,
                                            inY = a.y - dy,
                                            mode = AnchorMode.SYMMETRIC
                                        )
                                    }
                                }
                                CanvasGestureAction.CommitClosedPenDraft -> latestOnCommitPenDraft(true)
                                is CanvasGestureAction.CommitDrawnShape -> {
                                    val start = action.start
                                    val current = action.current
                                    val minX = min(start.x, current.x)
                                    val minY = min(start.y, current.y)
                                    var w = abs(current.x - start.x)
                                    var h = abs(current.y - start.y)
                                    if (w < 12f && h < 12f) {
                                        w = when (action.tool) {
                                            ToolId.CARD -> 220f
                                            ToolId.TEXT -> 180f
                                            else -> 96f
                                        }
                                        h = when (action.tool) {
                                            ToolId.CARD -> 112f
                                            ToolId.TEXT -> 44f
                                            ToolId.LINE -> 4f
                                            else -> 96f
                                        }
                                    }
                                    var x = minX
                                    var y = minY
                                    if (current.x < start.x && w == 96f) x = start.x - w / 2f
                                    if (current.y < start.y && h == 96f) y = start.y - h / 2f
                                    createShapeNode(
                                        latestState,
                                        action.tool,
                                        x.roundToInt().toFloat(),
                                        y.roundToInt().toFloat(),
                                        w.roundToInt().toFloat(),
                                        h.roundToInt().toFloat()
                                    )?.let { node -> latestOnAddNode(node) }
                                }
                                CanvasGestureAction.ReturnToSelect -> latestOnToolReturnSelect()
                                is CanvasGestureAction.ToggleSelection -> latestOnToggleSelection(action.ids, action.add)
                                is CanvasGestureAction.ShowQuickMenu -> {
                                    if (action.kind == CanvasQuickMenuKind.SELECTION) {
                                        latestOnLongPressSelection(action.x, action.y)
                                    } else {
                                        latestOnLongPressEmpty(action.x, action.y)
                                    }
                                }
                            }
                        }
                    }

                    // The state is immutable, so the block-fit map only needs rebuilding when the
                    // state instance changes, not on every touch event.
                    var cachedFitState: StudioUiState? = null
                    var cachedBlockFit: Map<String, com.example.inkstudio.data.BlockFitClass> = emptyMap()
                    fun ctxFor(s: StudioUiState, w: Float, h: Float): CanvasGestureContext {
                        if (cachedFitState !== s) {
                            cachedBlockFit = com.example.inkstudio.data.BlockFitClasses.fitMapFor(
                                s.htmlBlocks,
                                s.nodes,
                                s.blockContentBox
                            )
                            cachedFitState = s
                        }
                        return CanvasGestureContext(
                            canvasWidth = w,
                            canvasHeight = h,
                            artboard = s.artboard,
                            viewport = s.viewport,
                            nodes = s.nodes,
                            selectedIds = s.selectedIds,
                            activeTool = s.activeTool,
                            snapToGrid = s.snapToGrid,
                            snapToPixel = s.snapToPixel,
                            smartGuidesEnabled = s.smartGuidesEnabled,
                            gridSpacing = s.gridSize,
                            snapThreshold = s.snapThreshold,
                            layoutGrids = s.artboard.layoutGrids,
                            blockContentBox = s.blockContentBox,
                            blockFit = cachedBlockFit,
                            isEditingText = s.editingTextNodeId != null,
                            isPlaying = s.motion.isPlaying,
                            nudgePadVisible = s.nudgePadVisible,
                            penDraftAnchors = s.penDraftAnchors,
                            lassoMode = s.lassoMode,
                            atomModeNodeId = s.atomModeNodeId,
                            blockAtoms = s.blockAtoms,
                            blockAtomNatH = s.blockAtomNatH,
                            renderMeta = renderMetaRef.value
                        )
                    }
                    val livePointers = mutableSetOf<Int>()
                    val activePointerIds = mutableSetOf<Int>()
                    var longPressJob: Job? = null
                    var longPressPointerId = -1
                    var longPressX = 0f
                    var longPressY = 0f
                    var longPressTime = 0L
                    var lastLayoutW = 0f
                    var lastLayoutH = 0f
                    // Construction-circle handle drag (only while the Grid card is open).
                    var logoHandlePointer = -1
                    var logoHandleStartX = 0f
                    var logoHandleStartY = 0f
                    var logoHandleBaseX = 0f
                    var logoHandleBaseY = 0f
                    var logoHandleRecorded = false
                    // Phase D: corner dot drag (radius edit, one undo step per drag).
                    var cornerDotPointer = -1
                    var cornerDotIndex = -1
                    var cornerDotStartRadius = 0f
                    var cornerDotStartWX = 0f
                    var cornerDotStartWY = 0f
                    var cornerDotRecorded = false
                    // Phase H2 item 16: crop frame handle drag (one undo step per drag).
                    var cropPointer = -1
                    var cropHandle = -1
                    coroutineScope {
                    val timerScope = this
                    try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val layoutW = this@pointerInput.size.width / d
                            val layoutH = this@pointerInput.size.height / d
                            lastLayoutW = layoutW
                            lastLayoutH = layoutH
                            for (change in event.changes) {
                                val st = latestState
                                val x = change.position.x / d
                                val y = change.position.y / d
                                val pointerId = change.id.value.toInt()
                                val time = change.uptimeMillis
                                val isDown = change.pressed && !change.previousPressed
                                val isUp = !change.pressed && change.previousPressed
                                if (isDown) {
                                    activePointerIds.add(pointerId)
                                    if (activePointerIds.size == 1) {
                                        latestOnInteractionChange(true)
                                        longPressJob?.cancel()
                                        longPressJob = null
                                        longPressPointerId = pointerId
                                        longPressX = x
                                        longPressY = y
                                        longPressTime = time
                                        val canLongPress = st.activeTool == ToolId.SELECT &&
                                            !st.motion.isPlaying &&
                                            st.editingTextNodeId == null &&
                                            st.atomModeNodeId == null
                                        if (canLongPress) {
                                            longPressJob = timerScope.launch {
                                                delay(LONG_PRESS_MS)
                                                if (activePointerIds.size == 1 && longPressPointerId == pointerId) {
                                                    val sNow = latestState
                                                    val acts = machine.onTick(
                                                        ctxFor(sNow, lastLayoutW, lastLayoutH),
                                                        longPressX,
                                                        longPressY,
                                                        longPressTime + LONG_PRESS_MS
                                                    )
                                                    if (acts.isNotEmpty()) applyActions(acts)
                                                }
                                            }
                                        }
                                    } else {
                                        longPressJob?.cancel()
                                        longPressJob = null
                                    }
                                }
                                if (!change.pressed) {
                                    longPressJob?.cancel()
                                    longPressJob = null
                                }
                                if (!change.pressed && activePointerIds.remove(pointerId) && activePointerIds.isEmpty()) {
                                    latestOnInteractionChange(false)
                                    lastRotationSnapStep = null
                                }
                                val liveTouch = interactiveLiveNode(st, boardResting)
                                // Live multi-touch bridge: every active pointer inside
                                // the block body goes straight to its WebView. Other
                                // pointers are ignored while a live gesture is active,
                                // so the canvas never starts pinch, pan or marquee.
                                fun liveFractionFor(node: SceneNode): Pair<Float, Float>? {
                                    val chrome = liveBlockChromeHit(
                                        node, x, y, st.viewport, st.artboard, layoutW, layoutH,
                                        gripEnabled = !st.nudgePadVisible
                                    )
                                    if (chrome == LiveBlockChrome.RESIZE || chrome == LiveBlockChrome.ROTATE ||
                                        chrome == LiveBlockChrome.MOVE_GRIP || chrome == LiveBlockChrome.MOVE_BAND
                                    ) return null
                                    val onAtomsPill = st.activeSheet == null &&
                                        st.atomModeNodeId == null &&
                                        atomsPillContains(node, st.viewport, st.artboard, layoutW, layoutH, x, y)
                                    if (onAtomsPill) return null
                                    return liveBlockTouchFraction(node, x, y, st.viewport, st.artboard, layoutW, layoutH)
                                }
                                if (livePointers.isNotEmpty()) {
                                    if (liveTouch == null) {
                                        liveTouchController.cancel(time)
                                        livePointers.clear()
                                    } else if (pointerId in livePointers) {
                                        val frac = liveBlockFractionAnywhere(
                                            liveTouch, x, y, st.viewport, st.artboard, layoutW, layoutH
                                        )
                                        when {
                                            isUp -> {
                                                liveTouchController.up(pointerId, frac.first, frac.second, time)
                                                livePointers.remove(pointerId)
                                            }
                                            change.pressed -> liveTouchController.move(pointerId, frac.first, frac.second, time)
                                            else -> {
                                                liveTouchController.up(pointerId, frac.first, frac.second, time)
                                                livePointers.remove(pointerId)
                                            }
                                        }
                                    } else if (isDown) {
                                        val frac = liveFractionFor(liveTouch)
                                        if (frac != null) {
                                            livePointers.add(pointerId)
                                            liveTouchController.down(pointerId, frac.first, frac.second, time)
                                            longPressJob?.cancel()
                                            longPressJob = null
                                        }
                                    }
                                    change.consume()
                                    continue
                                }
                                if (isDown && liveTouch != null) {
                                    val frac = liveFractionFor(liveTouch)
                                    if (frac != null) {
                                        livePointers.add(pointerId)
                                        liveTouchController.down(pointerId, frac.first, frac.second, time)
                                        longPressJob?.cancel()
                                        longPressJob = null
                                        change.consume()
                                        continue
                                    }
                                    // Outside corner handles, move grip, outer band and
                                    // the ATOMS pill belong to the editor.
                                }
                                if (isDown) liveTouchController.clearFocus()
                                // Phase C follow-up: the construction-circle handle. It only
                                // exists while the Grid card is open and never picks a layer.
                                if (st.gridOpen && st.activeTool == ToolId.SELECT && !st.motion.isPlaying &&
                                    st.editingTextNodeId == null && st.atomModeNodeId == null && layoutW > 0f
                                ) {
                                    val zoomH = st.viewport.zoom.coerceAtLeast(0.001f)
                                    val boardH = st.artboard
                                    val bcx = boardH.x + boardH.width / 2f
                                    val bcy = boardH.y + boardH.height / 2f
                                    val gset = boardH.logoGrid
                                    val hwx = boardH.x + com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(gset.circleCx, boardH.width)
                                    val hwy = boardH.y + com.example.inkstudio.engine.touch.LogoGridMath.centreOrFallback(gset.circleCy, boardH.height)
                                    val hsx = layoutW / 2f + st.viewport.panX + (hwx - bcx) * zoomH
                                    val hsy = layoutH / 2f + st.viewport.panY + (hwy - bcy) * zoomH
                                    if (isDown && logoHandlePointer < 0 && hypot(x - hsx, y - hsy) <= 26f) {
                                        logoHandlePointer = pointerId
                                        logoHandleStartX = bcx + (x - layoutW / 2f - st.viewport.panX) / zoomH
                                        logoHandleStartY = bcy + (y - layoutH / 2f - st.viewport.panY) / zoomH
                                        logoHandleBaseX = hwx - boardH.x
                                        logoHandleBaseY = hwy - boardH.y
                                        logoHandleRecorded = false
                                        longPressJob?.cancel()
                                        longPressJob = null
                                        change.consume()
                                        continue
                                    }
                                    if (logoHandlePointer == pointerId) {
                                        if (change.pressed) {
                                            val wx = bcx + (x - layoutW / 2f - st.viewport.panX) / zoomH
                                            val wy = bcy + (y - layoutH / 2f - st.viewport.panY) / zoomH
                                            latestOnMoveLogoCircle(
                                                logoHandleBaseX + (wx - logoHandleStartX),
                                                logoHandleBaseY + (wy - logoHandleStartY),
                                                !logoHandleRecorded
                                            )
                                            logoHandleRecorded = true
                                        } else {
                                            logoHandlePointer = -1
                                        }
                                        change.consume()
                                        continue
                                    }
                                }
                                // Phase D: draggable corner dots on the single selected shape. The dot
                                // wins over the shape body; the outer corner tip still resizes.
                                if (st.activeTool == ToolId.SELECT && !st.motion.isPlaying &&
                                    st.editingTextNodeId == null && st.atomModeNodeId == null && layoutW > 0f
                                ) {
                                    val dotNode = st.nodes.firstOrNull {
                                        it.id == st.selectedIds.singleOrNull() && it.visible && !it.locked &&
                                            com.example.inkstudio.engine.CornerMath.supportsCorners(it.type)
                                    }
                                    if (dotNode != null && cornerDotPointer < 0 && isDown) {
                                        val zoomD = st.viewport.zoom.coerceAtLeast(0.001f)
                                        val boardD = st.artboard
                                        val bcx = boardD.x + boardD.width / 2f
                                        val bcy = boardD.y + boardD.height / 2f
                                        val nw = maxOf(2f, dotNode.width)
                                        val nh = maxOf(2f, dotNode.height)
                                        val ncx = dotNode.x + nw / 2f
                                        val ncy = dotNode.y + nh / 2f
                                        val radD = Math.toRadians(dotNode.rotation.toDouble())
                                        val csR = kotlin.math.cos(radD).toFloat()
                                        val snR = kotlin.math.sin(radD).toFloat()
                                        fun toScreen(lx: Float, ly: Float): Pair<Float, Float> {
                                            val dx = lx - nw / 2f
                                            val dy = ly - nh / 2f
                                            val wx = ncx + dx * csR - dy * snR
                                            val wy = ncy + dx * snR + dy * csR
                                            return (layoutW / 2f + st.viewport.panX + (wx - bcx) * zoomD) to
                                                (layoutH / 2f + st.viewport.panY + (wy - bcy) * zoomD)
                                        }
                                        val dotsD = com.example.inkstudio.engine.CornerMath.cornerDots(nw, nh, zoomD)
                                        val radiiD = com.example.inkstudio.engine.CornerMath.radiiOf(dotNode)
                                        var hitDot = false
                                        for (d in dotsD) {
                                            val (sx, sy) = toScreen(d.x, d.y)
                                            val cornerX = if (d.index == 0 || d.index == 3) 0f else nw
                                            val cornerY = if (d.index == 0 || d.index == 1) 0f else nh
                                            val (csx, csy) = toScreen(cornerX, cornerY)
                                            val dDot = hypot(x - sx, y - sy)
                                            if (dDot <= com.example.inkstudio.engine.CornerMath.DOT_TOUCH_DP && dDot <= hypot(x - csx, y - csy)) {
                                                cornerDotPointer = pointerId
                                                cornerDotIndex = d.index
                                                cornerDotStartRadius = radiiD[d.index]
                                                cornerDotStartWX = bcx + (x - layoutW / 2f - st.viewport.panX) / zoomD
                                                cornerDotStartWY = bcy + (y - layoutH / 2f - st.viewport.panY) / zoomD
                                                cornerDotRecorded = false
                                                longPressJob?.cancel()
                                                longPressJob = null
                                                hitDot = true
                                                break
                                            }
                                        }
                                        if (hitDot) {
                                            change.consume()
                                            continue
                                        }
                                    }
                                    if (cornerDotPointer == pointerId) {
                                        if (change.pressed) {
                                            val zoomD = st.viewport.zoom.coerceAtLeast(0.001f)
                                            val boardD = st.artboard
                                            val bcx = boardD.x + boardD.width / 2f
                                            val bcy = boardD.y + boardD.height / 2f
                                            val wx = bcx + (x - layoutW / 2f - st.viewport.panX) / zoomD
                                            val wy = bcy + (y - layoutH / 2f - st.viewport.panY) / zoomD
                                            val nextR = com.example.inkstudio.engine.CornerMath.dragRadius(
                                                cornerDotStartRadius, cornerDotIndex, wx - cornerDotStartWX, wy - cornerDotStartWY
                                            )
                                            latestOnCornerRadius(cornerDotIndex, nextR, !cornerDotRecorded)
                                            cornerDotRecorded = true
                                        } else {
                                            cornerDotPointer = -1
                                        }
                                        change.consume()
                                        continue
                                    }
                                }
                                // Phase H2 item 16: crop frame handles on the selected image when the Crop tool is active.
                                // The handles win over the gesture machine; the frame moves, the image stays in place.
                                if (st.activeTool == ToolId.CROP && st.editingTextNodeId == null && layoutW > 0f && st.cropFrame.size == 4) {
                                    val zoomC = st.viewport.zoom.coerceAtLeast(0.001f)
                                    val boardC = st.artboard
                                    val bcxC = boardC.x + boardC.width / 2f
                                    val bcyC = boardC.y + boardC.height / 2f
                                    fun cropScreen(h: Offset): Pair<Float, Float> =
                                        (layoutW / 2f + st.viewport.panX + (h.x - bcxC) * zoomC) to
                                            (layoutH / 2f + st.viewport.panY + (h.y - bcyC) * zoomC)
                                    if (cropPointer < 0 && isDown) {
                                        var best = -1
                                        var bestD = 24f
                                        st.cropFrame.forEachIndexed { i, h ->
                                            val (sx, sy) = cropScreen(h)
                                            val dd = hypot(x - sx, y - sy)
                                            if (dd <= bestD) { bestD = dd; best = i }
                                        }
                                        if (best >= 0) {
                                            cropPointer = pointerId
                                            cropHandle = best
                                            latestOnCropDragStart(best)
                                            longPressJob?.cancel()
                                            longPressJob = null
                                            change.consume()
                                            continue
                                        }
                                    }
                                    if (cropPointer == pointerId) {
                                        if (change.pressed) {
                                            val wx = bcxC + (x - layoutW / 2f - st.viewport.panX) / zoomC
                                            val wy = bcyC + (y - layoutH / 2f - st.viewport.panY) / zoomC
                                            latestOnCropDragTo(cropHandle, wx, wy)
                                        } else {
                                            cropPointer = -1
                                            cropHandle = -1
                                            latestOnCropDragEnd()
                                        }
                                        change.consume()
                                        continue
                                    }
                                }
                                val ctx = ctxFor(st, layoutW, layoutH)
                                if (isDown) {
                                    val ss = st.selectedIds.singleOrNull()
                                    lastRotationSnapStep = ss?.let { id ->
                                        Math.round((st.nodes.firstOrNull { it.id == id }?.rotation ?: 0f) / 15f)
                                    }
                                }
                                if (change.pressed && change.previousPressed && longPressJob != null &&
                                    activePointerIds.size == 1 &&
                                    hypot(x - longPressX, y - longPressY) > LONG_PRESS_SLOP_DP
                                ) {
                                    longPressJob?.cancel()
                                    longPressJob = null
                                }
                                val actions = when {
                                    isDown ->
                                        machine.onPointerDown(ctx, pointerId, x, y, time)
                                    change.pressed && change.previousPressed ->
                                        machine.onPointerMove(ctx, pointerId, x, y, time)
                                    change.previousPressed ->
                                        machine.onPointerUp(ctx, pointerId, x, y, time)
                                    else -> emptyList()
                                }
                                if (actions.isNotEmpty()) applyActions(actions)
                                change.consume()
                            }
                        }
                    }
                    } finally {
                        if (livePointers.isNotEmpty()) {
                            liveTouchController.cancel(android.os.SystemClock.uptimeMillis())
                            livePointers.clear()
                        }
                        longPressJob?.cancel()
                        longPressJob = null
                        lastRotationSnapStep = null
                        if (activePointerIds.isNotEmpty()) {
                            activePointerIds.clear()
                            latestOnInteractionChange(false)
                        }
                    }
                    }
            }

        val rotationRad = Math.toRadians(state.viewport.rotation.toDouble())
        val rotationCos = kotlin.math.cos(rotationRad).toFloat()
        val rotationSin = kotlin.math.sin(rotationRad).toFloat()
        // Cheap visual signature: comparing the whole state on every frame used to
        // deep-compare the catalogue and block lists. Node edits are covered by the
        // scene nonce and element nonces; these are the fields that change pixels.
        val frameSignature = listOf(
            state.viewport,
            state.activeArtboardId,
            state.activeTool,
            state.artboards,
            state.pages,
            state.tokens,
            state.themeDark,
            state.gridMode,
            state.gridSize,
            state.gridOpacity,
            state.showOnionSkin,
            state.showMotionPaths,
            state.showPrototypeLinks,
            state.selectedIds,
            state.selectedAnchorIndex,
            state.cropFrame,
            state.cornerActiveIndex,
            state.motion.isPlaying,
            state.motion.currentTimeMs,
            state.motion.durationMs,
            state.motionTweenActive,
            state.motionTweenProgress,
            state.motionTweenFrom,
            state.motionTweenTo,
            state.offsetPreview,
            state.blendPreview,
            state.stories,
            state.paragraphStyles,
            state.characterStyles,
            state.groupStyles,
            state.layerStates,
            state.outputs,
            state.wheelPalette,
            state.gridOpen,
            state.activeSheet,
            state.canvasWidthDp,
            state.canvasHeightDp,
            state.activeLayoutGridId,
            state.editingTextNodeId,
            state.atomModeNodeId,
            state.liveGuides.size,
            System.identityHashCode(state.htmlBlocks),
            state.htmlBlocks.size
        )
        val frameDamage = frameDamageTracker.compute(
            width = canvasWidthPx.roundToInt().coerceAtLeast(1),
            height = canvasHeightPx.roundToInt().coerceAtLeast(1),
            signature = frameSignature,
            nodes = state.nodes,
            bounded = state.motion.currentTimeMs == 0L && !state.motion.isPlaying,
            // Selection chrome (handles and rotate knob) sits outside the node box.
            screenPadding = 120f * densityScale,
            worldToScreen = { wx, wy ->
                val dx = wx - boardCenterX
                val dy = wy - boardCenterY
                val rx = boardCenterX + dx * rotationCos - dy * rotationSin
                val ry = boardCenterY + dx * rotationSin + dy * rotationCos
                (originX + rx * renderScale) to (originY + ry * renderScale)
            },
            sceneNonce = renderSceneNonce,
            elementNonces = elementNonces
        )
        DamageCanvas(modifier = Modifier.fillMaxSize(), damage = frameDamage) {
            val paintCamera = CanvasRenderer.cameraEpochFor(originX, originY, renderScale, state.viewport.rotation)
            with(CanvasRenderer) {
                val gridVp = CanvasViewport(
                    panX = canvasWidthPx / 2f + state.viewport.panX * densityScale,
                    panY = canvasHeightPx / 2f + state.viewport.panY * densityScale,
                    zoom = renderScale,
                    rotation = 0f
                )
                drawInfiniteGrid(state.gridMode, gridVp, state.themeDark, state.gridSize, state.gridOpacity)
                // Job 371: transform the world layer really has (camera), and the
                // per-frame canvas context wrapper over the native canvas.
                val worldBase = com.example.inkstudio.engine.Affine2D.camera(
                    originX, originY, renderScale, state.viewport.rotation, boardCenterX, boardCenterY
                )
                val worldCtx = worldCanvasContext(worldBase)
                val metaLayers = ArrayList<com.example.inkstudio.engine.LayerRenderMetadata>()
                withTransform({
                    translate(left = originX, top = originY)
                    scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                    if (abs(state.viewport.rotation) > 0.01f) {
                        rotate(
                            degrees = state.viewport.rotation,
                            pivot = Offset(boardCenterX, boardCenterY)
                        )
                    }
                }) {
                    visibleBoards.forEach { board ->
                        drawArtboard(
                            artboard = board,
                            themeDark = state.themeDark,
                            textMeasurer = textMeasurer,
                            fontScale = densityScale,
                            showLabel = false
                        )
                    }
                    visibleBoards.forEach { board ->
                        // Phase G1: neighbour pages draw at low detail; the current page draws full detail.
                        val isNeighbourPage = state.pages.size > 1 && board.id != state.activeArtboardId
                        clipRect(
                            left = board.x,
                            top = board.y,
                            right = board.x + board.width,
                            bottom = board.y + board.height
                        ) {
                            if (isNeighbourPage) {
                                drawLowDetailPage(
                                    board = board,
                                    nodes = drawCache.lowDetailByBoard[board.id].orEmpty(),
                                    dark = state.themeDark,
                                    visibleWorld = visibleWorld,
                                    colorCache = lowDetailColors
                                )
                                return@clipRect
                            }
                            if (state.showOnionSkin) {
                                val offsets = listOf(-240L to 0.14f, -120L to 0.24f, 120L to 0.16f)
                                state.nodes.forEachIndexed { idx, node ->
                                    val owner = node.artboardId.ifBlank { state.activeArtboardId }
                                    if (owner != board.id || !node.visible || node.keyframes.isEmpty()) return@forEachIndexed
                                    offsets.forEach { (dt, ghostMul) ->
                                        val sampleT = (state.motion.currentTimeMs + dt).coerceIn(0L, state.motion.durationMs.coerceAtLeast(1L))
                                        if (sampleT == state.motion.currentTimeMs) return@forEach
                                        val ghostEval = MotionEngine.evaluateNodeAtTime(node, sampleT, idx)
                                        drawSceneNode(
                                            node = node,
                                            eval = ghostEval.copy(opacity = (ghostEval.opacity * ghostMul).coerceIn(0.04f, 0.35f)),
                                            textMeasurer = textMeasurer,
                                            themeDark = state.themeDark,
                                            fontScale = densityScale,
                                            htmlPreview = null,
                                            cameraEpoch = paintCamera,
                                            canvasCtx = worldCtx
                                        )
                                    }
                                }
                            }
                            // Phase G5: own nodes plus the master objects that show on this page.
                            // The placement list and the contrast list are cached per scene.
                            val placedNodes = drawCache.placedByBoard[board.id].orEmpty()
                            val pageNumber = com.example.inkstudio.data.MasterPages.pageNumber(state.pages, state.artboards, board.id)
                            val boardNodesForContrast = drawCache.contrastByBoard[board.id].orEmpty()
                            val boardBgHex = if (board.device.isNotBlank()) {
                                com.example.inkstudio.data.DeviceFrames.screenFillHex(board.backgroundHex, state.themeDark)
                            } else if (board.backgroundHex.equals("transparent", ignoreCase = true)) {
                                if (state.themeDark) "#0E0E10" else "#F9F9F9"
                            } else {
                                board.backgroundHex
                            }
                            // Phase E: live previews (offset copy, blend steps) belong to the
                            // inspector. Each preview draws in the stacking slot of the layer it
                            // previews, never on top of unrelated layers: an offset preview of a
                            // background card must not cover the page content above it.
                            val inspectorOpen = state.activeSheet == SheetTab.INSPECTOR
                            val offsetPreviewNode = if (inspectorOpen) state.offsetPreview else null
                            val blendPreviewNodes = if (inspectorOpen) state.blendPreview.orEmpty() else emptyList()
                            val previewIds = HashSet<String>(1 + blendPreviewNodes.size)
                            val drawnPlaced: List<com.example.inkstudio.data.MasterPages.Placed> = if (offsetPreviewNode == null && blendPreviewNodes.isEmpty()) {
                                placedNodes
                            } else {
                                val out = ArrayList<com.example.inkstudio.data.MasterPages.Placed>(placedNodes.size + 1 + blendPreviewNodes.size)
                                var offsetInserted = offsetPreviewNode == null
                                var blendInserted = blendPreviewNodes.isEmpty()
                                val lastSelectedIdx = placedNodes.indexOfLast { it.node.id in selectedIdSet }
                                for ((i, placed) in placedNodes.withIndex()) {
                                    out.add(placed)
                                    if (!offsetInserted && placed.node.id in selectedIdSet) {
                                        val p = offsetPreviewNode!!
                                        previewIds.add(p.id)
                                        out.add(com.example.inkstudio.data.MasterPages.Placed(p))
                                        offsetInserted = true
                                    }
                                    if (!blendInserted && i == lastSelectedIdx) {
                                        blendPreviewNodes.forEach { p ->
                                            previewIds.add(p.id)
                                            out.add(com.example.inkstudio.data.MasterPages.Placed(p))
                                        }
                                        blendInserted = true
                                    }
                                }
                                if (!offsetInserted) {
                                    val p = offsetPreviewNode!!
                                    previewIds.add(p.id)
                                    out.add(com.example.inkstudio.data.MasterPages.Placed(p))
                                }
                                if (!blendInserted) {
                                    blendPreviewNodes.forEach { p ->
                                        previewIds.add(p.id)
                                        out.add(com.example.inkstudio.data.MasterPages.Placed(p))
                                    }
                                }
                                out
                            }
                            var blurSlot = 0
                            drawnPlaced.forEachIndexed { idx, placed ->
                                val node = placed.node
                                // Preview shapes stay in the scene, so they are never culled.
                                if (node.id !in previewIds && !CanvasCull.isPlacedVisible(placed, visibleWorld, selectedIdSet, motionActive)) {
                                    return@forEachIndexed
                                }
                                run {
                                    // Web VectorCanvas.tsx line 1794: keyframes only apply
                                    // while playing or after time has moved past 0.
                                    val rawEvalFrame = if (state.motion.isPlaying || state.motion.currentTimeMs > 0L) {
                                        MotionEngine.evaluateNodeFrame(node, state.motion.currentTimeMs, idx, renderFrameId)
                                    } else {
                                        MotionEngine.FrameEvaluation(
                                            MotionEngine.EvaluatedTransform(
                                                x = node.x,
                                                y = node.y,
                                                scaleX = node.scaleX,
                                                scaleY = node.scaleY,
                                                rotation = node.rotation,
                                                opacity = node.opacity,
                                                anchors = node.anchors
                                            ),
                                            true
                                        )
                                    }
                                    val tweenFrom = state.motionTweenFrom[node.id]
                                    val tweenTo = state.motionTweenTo[node.id]
                                    val evalFrame = if (state.motionTweenActive && tweenFrom != null && tweenTo != null && node.keyframes.isNotEmpty()) {
                                        MotionEngine.FrameEvaluation(
                                            MotionEngine.blendTransform(tweenFrom, tweenTo, state.motionTweenProgress),
                                            true
                                        )
                                    } else rawEvalFrame
                                    val eval = evalFrame.transform
                                    val liveCovers = boardResting && state.activeSheet == null &&
                                        node.htmlBlockId != null && blockRecords[node.htmlBlockId] != null
                                    val preview = if (liveCovers) null else node.htmlBlockId?.let { BlockPreviewStore.image(it) }
                                    val backdropHex = if (!state.themeDark && node.type == NodeType.TEXT) {
                                        com.example.inkstudio.engine.CanvasContrastMath.backdropHexBehind(node, boardNodesForContrast)
                                    } else null
                                    // Job 5: the drawn node transform and the metadata use
                                    // the same cached page placement and node local placement.
                                    val placementFrame = state.motion.currentTimeMs
                                    val placementPageKey = com.example.inkstudio.engine.NodePlacement.pageKey(
                                        board.id, placed.dx, placed.dy
                                    )
                                    placementCache.placement(
                                        placementPageKey,
                                        null,
                                        placementFrame,
                                        com.example.inkstudio.engine.NodePlacement.pageToken(placed.dx, placed.dy)
                                    ) { com.example.inkstudio.engine.NodePlacement.pageLocal(placed.dx, placed.dy) }
                                    // Job 363: report the layer that is about to be drawn
                                    // with the transform it is drawn with.
                                    if (node.visible && node.id !in previewIds && board.id == state.activeArtboardId) {
                                        metaLayers.add(
                                            com.example.inkstudio.engine.RenderMetadataCollector.layerForNode(
                                                node = node,
                                                eval = eval,
                                                boardId = board.id,
                                                drawIndex = idx,
                                                offsetX = placed.dx,
                                                offsetY = placed.dy,
                                                camera = worldBase,
                                                frameTimeMs = placementFrame,
                                                placementCache = placementCache
                                            )
                                        )
                                    }
                                    val drawOne: androidx.compose.ui.graphics.drawscope.DrawScope.(com.example.inkstudio.engine.CanvasContext?) -> Unit = { nodeCtx ->
                                        drawSceneNode(
                                            node = node,
                                            eval = eval,
                                            textMeasurer = textMeasurer,
                                            themeDark = state.themeDark,
                                            fontScale = densityScale,
                                            htmlPreview = preview,
                                            artboardBgHex = boardBgHex,
                                            backdropHex = backdropHex,
                                            storyFlows = storyFlows,
                                            pageNumber = pageNumber,
                                            cameraEpoch = paintCamera,
                                            sceneNonce = renderSceneNonce,
                                            elementNonce = elementNonces[node.id] ?: 0,
                                            evalModified = evalFrame.modified,
                                            canvasCtx = nodeCtx,
                                            placementCache = placementCache,
                                            placementParentKey = placementPageKey,
                                            placementFrame = placementFrame
                                        )
                                    }
                                    val blurPx = if (android.os.Build.VERSION.SDK_INT >= 31) (node.fx?.blur ?: 0f).coerceIn(0f, 40f) else 0f
                                    if (blurPx > 0.5f && node.type != NodeType.IMAGE && node.htmlBlockId == null) {
                                        // Phase H2 item 17: gaussian blur through a GraphicsLayer render effect.
                                        val pad = blurPx * 2f + 4f
                                        val layer = fxLayers[blurSlot++ % fxLayers.size]
                                        layer.renderEffect = androidx.compose.ui.graphics.BlurEffect(blurPx / 2f, blurPx / 2f, TileMode.Clamp)
                                        val lw = (node.width + pad * 2f).coerceAtLeast(2f).roundToInt()
                                        val lh = (node.height + pad * 2f).coerceAtLeast(2f).roundToInt()
                                        layer.record(size = IntSize(lw, lh)) {
                                            // The layer records into its own canvas: keep the plain path.
                                            translate(left = pad - eval.x + placed.dx, top = pad - eval.y + placed.dy) { drawOne(null) }
                                        }
                                        layer.topLeft = IntOffset((eval.x - pad).roundToInt(), (eval.y - pad).roundToInt())
                                        drawLayer(layer)
                                    } else {
                                        // The page offset comes from the cached parent
                                        // placement, so no separate translate wrapper is needed.
                                        drawOne(worldCtx)
                                    }
                                }
                            }
                            // Job 363: publish the metadata of the active page with the frame.
                            if (board.id == state.activeArtboardId) {
                                renderMetaRef.value = com.example.inkstudio.engine.RenderMetadata(
                                    boardId = board.id,
                                    camera = worldBase,
                                    frameTimeMs = state.motion.currentTimeMs,
                                    layers = metaLayers.toList()
                                )
                            }
                        }
                    }
                    visibleBoards.forEach { board ->
                        with(CanvasRenderer) {
                            drawLogoGrid(board, renderScale, state.themeDark, showCircleHandle = state.gridOpen && board.id == state.activeArtboardId)
                        }
                    }
                    visibleBoards.forEach { board ->
                        with(CanvasRenderer) {
                            drawLayoutGrids(board, renderScale)
                        }
                    }
                    visibleBoards.forEach { board ->
                        with(CanvasRenderer) {
                            drawPinnedGuides(board, renderScale, textMeasurer, densityScale)
                        }
                    }
                    if (state.showMotionPaths) {
                        val pathStroke = PathEffect.dashPathEffect(floatArrayOf(6f / renderScale, 5f / renderScale), 0f)
                        state.nodes.forEachIndexed { idx, node ->
                            if (!node.visible || node.keyframes.isEmpty()) return@forEachIndexed
                            val pts = MotionEngine.sampleMotionPath(node, state.motion.durationMs, 24, idx)
                            if (pts.size >= 2) {
                                val mp = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(pts.first().first, pts.first().second)
                                    for (i in 1 until pts.size) lineTo(pts[i].first, pts[i].second)
                                }
                                drawPath(
                                    path = mp,
                                    color = Color(0xFFA855F7).copy(alpha = 0.85f),
                                    style = Stroke(width = 1.6f / renderScale, pathEffect = pathStroke)
                                )
                                MotionEngine.getUniqueKeyframeTimes(node).forEach { kt ->
                                    val ev = MotionEngine.evaluateNodeAtTime(node, kt, idx)
                                    drawCircle(
                                        color = Color(0xFFA855F7),
                                        radius = 3.6f / renderScale,
                                        center = Offset(ev.x + node.width / 2f, ev.y + node.height / 2f)
                                    )
                                }
                            }
                        }
                    }
                    if (state.showPrototypeLinks) {
                        state.nodes.forEach { node ->
                            val targetId = node.linkTargetArtboardId ?: return@forEach
                            val start = Offset(node.x + node.width, node.y + node.height / 2f)
                            if (com.example.inkstudio.engine.PrototypeMath.isBackTarget(targetId)) {
                                val backColor = Color(0xFFF59E0B)
                                drawCircle(color = backColor, radius = 6.0f / renderScale, center = start)
                                drawCircle(color = Color.White, radius = 2.4f / renderScale, center = start)
                                return@forEach
                            }
                            val targetBoard = state.artboards.firstOrNull { it.id == targetId } ?: return@forEach
                            val protoColor = when (node.linkTrigger) {
                                com.example.inkstudio.model.PrototypeTrigger.AUTO_DELAY -> Color(0xFF10B981)
                                com.example.inkstudio.model.PrototypeTrigger.SWIPE_LEFT,
                                com.example.inkstudio.model.PrototypeTrigger.SWIPE_RIGHT -> Color(0xFFA855F7)
                                else -> Color(0xFF38BDF8)
                            }
                            val end = Offset(targetBoard.x, targetBoard.y + min(targetBoard.height * 0.25f, 120f))
                            val bend = max(48f, abs(end.x - start.x) * 0.45f)
                            val noodle = androidx.compose.ui.graphics.Path().apply {
                                moveTo(start.x, start.y)
                                cubicTo(start.x + bend, start.y, end.x - bend, end.y, end.x, end.y)
                            }
                            drawPath(
                                path = noodle,
                                color = protoColor.copy(alpha = 0.82f),
                                style = Stroke(width = 2.0f / renderScale)
                            )
                            drawCircle(color = protoColor, radius = 4.5f / renderScale, center = start)
                            drawCircle(color = Color.White, radius = 2.0f / renderScale, center = start)
                            drawCircle(color = protoColor, radius = 5.0f / renderScale, center = end)
                        }
                    }
                }
            }
        }

        val selectedBenchoId = selectedNodes.singleOrNull()?.takeIf { !it.benchoBlock.isNullOrBlank() }?.id
        val liveNode = htmlNodesOnActiveBoard.lastOrNull { it.id in state.selectedIds } ?: htmlNodesOnActiveBoard.lastOrNull()

        if (state.atomModeNodeId != null) {
            BackHandler { latestOnExitAtomMode() }
        }
        // Move grip overlay: a 72 x 26 dp pill centred above the rotate knob
        // (-74..-48 dp), leaving the knob at -24 dp free. Touches are handled
        // by the gesture machine (liveBlockChromeHit MOVE_GRIP); this Box only draws.
        // The pill sits in a Popup, so it would draw over the on-canvas nudge pad and
        // cover its step chip. Hide it while the pad is open.
        run {
            val gripNode = selectedNodes.singleOrNull()?.takeIf {
                !it.htmlBlockId.isNullOrBlank() && it.visible && !it.locked &&
                    state.atomModeNodeId == null && state.activeSheet == null && !focusMode &&
                    !state.nudgePadVisible
            }
            if (gripNode != null) {
                val grip = moveGripPlacement(
                    gripNode, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp
                )
                // Hoisted into a Popup so the pill draws above live HTML blocks
                // (AndroidView/WebView), which paint over Compose overlays.
                Popup(
                    offset = IntOffset(
                        (grip.left * densityScale).roundToInt(),
                        (grip.top * densityScale).roundToInt()
                    ),
                    properties = PopupProperties(focusable = false, dismissOnBackPress = false, dismissOnClickOutside = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(grip.width.dp, grip.height.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF1A1917).copy(alpha = 0.92f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                            .testTag("block_move_grip"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "⋮⋮",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }

        // On-canvas draggable linear gradient handle for a single selected gradient-filled layer.
        val gradNode = selectedNodes.singleOrNull()?.takeIf {
            it.fill.gradient != null && !state.motion.isPlaying && !focusMode
        }
        val gradFill = gradNode?.fill?.gradient
        if (gradNode != null && gradFill != null) {
            val latestOnUpdateGrad by rememberUpdatedState(onUpdateGradient)
            val gradAngleRad = gradFill.angle * (kotlin.math.PI / 180.0)
            val cx = gradNode.x + gradNode.width / 2f
            val cy = gradNode.y + gradNode.height / 2f
            val halfLen = min(gradNode.width, gradNode.height).coerceAtLeast(36f) * 0.42f
            val dx = (kotlin.math.cos(gradAngleRad) * halfLen).toFloat()
            val dy = (kotlin.math.sin(gradAngleRad) * halfLen).toFloat()
            val startWorld = CanvasPoint(cx - dx, cy - dy)
            val endWorld = CanvasPoint(cx + dx, cy + dy)
            val startDp = canvasWorldToScreen(startWorld, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp)
            val endDp = canvasWorldToScreen(endWorld, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp)
            val startColor = parseHexColor(gradFill.stops.firstOrNull()?.colorHex ?: "#FFFFFF", Color.White)
            val endColor = parseHexColor(gradFill.stops.lastOrNull()?.colorHex ?: "#000000", Color.Black)

            FoundationCanvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(startDp.x * densityScale, startDp.y * densityScale),
                    end = Offset(endDp.x * densityScale, endDp.y * densityScale),
                    strokeWidth = 2.5f * densityScale
                )
            }

            listOf(Triple(true, startDp, startColor), Triple(false, endDp, endColor)).forEach { (isStart, ptDp, swatch) ->
                val gradFillRef by rememberUpdatedState(gradFill)
                val cxRef by rememberUpdatedState(cx)
                val cyRef by rememberUpdatedState(cy)
                val endPtRef by rememberUpdatedState(ptDp)
                Box(
                    modifier = Modifier
                        .offset(x = (ptDp.x - 24f).dp, y = (ptDp.y - 24f).dp)
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .pointerInput(gradNode.id, isStart) {
                            var curScreenX = 0f
                            var curScreenY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    curScreenX = endPtRef.x
                                    curScreenY = endPtRef.y
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    curScreenX += dragAmount.x / densityScale
                                    curScreenY += dragAmount.y / densityScale
                                    val wPt = canvasScreenToWorld(
                                        CanvasPoint(curScreenX, curScreenY),
                                        latestState.viewport,
                                        activeBoard,
                                        canvasWidthDp,
                                        canvasHeightDp
                                    )
                                    val vx = if (isStart) cxRef - wPt.x else wPt.x - cxRef
                                    val vy = if (isStart) cyRef - wPt.y else wPt.y - cyRef
                                    val deg = (kotlin.math.atan2(vy.toDouble(), vx.toDouble()) * 180.0 / kotlin.math.PI).toFloat()
                                    val norm = ((deg % 360f) + 360f) % 360f
                                    latestOnUpdateGrad(gradNode.id, gradFillRef.copy(angle = norm), false)
                                }
                            )
                        }
                        .semantics { contentDescription = if (isStart) "Drag gradient start angle" else "Drag gradient end angle" }
                        .testTag(if (isStart) "gradient_handle_start" else "gradient_handle_end"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(2.5.dp, Color.White, CircleShape)
                    )
                }
            }
        }

        // Compose overlay for IMAGE & COMPONENT layers, clipped to the owning artboard.
        visibleBoards.forEach { board ->
            val boardTopDp = canvasWorldToScreen(
                CanvasPoint(board.x, board.y),
                state.viewport,
                activeBoard,
                canvasWidthDp,
                canvasHeightDp
            )
            val boardTopPx = Offset(boardTopDp.x * densityScale, boardTopDp.y * densityScale)
            val boardWidthDp = max(1f, board.width * zoom)
            val boardHeightDp = max(1f, board.height * zoom)
            Box(
                modifier = Modifier
                    .offset { IntOffset(boardTopPx.x.roundToInt(), boardTopPx.y.roundToInt()) }
                    // requiredSize with unbounded wrap keeps the clip box at the
                    // full artboard size. Plain size() gets clamped to the canvas
                    // when the board is larger than the screen (zoomed in), which
                    // cut off images and live blocks left of / right of that box.
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(boardWidthDp.dp, boardHeightDp.dp)
                    .clipToBounds()
            ) {
                // Phase G6: link status of each image on this page; a missing link draws a placeholder with a badge.
                val linkStatuses = drawCache.linkStatuses
                drawCache.componentNodesByBoard[board.id].orEmpty().forEach { (idx, node) ->
                    if (!node.visible) return@forEach
                    val rawEval = if (state.motion.isPlaying || state.motion.currentTimeMs > 0L) {
                        MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx, renderFrameId)
                    } else {
                        MotionEngine.EvaluatedTransform(
                            x = node.x,
                            y = node.y,
                            scaleX = node.scaleX,
                            scaleY = node.scaleY,
                            rotation = node.rotation,
                            opacity = node.opacity,
                            anchors = node.anchors
                        )
                    }
                    val tweenFrom = state.motionTweenFrom[node.id]
                    val tweenTo = state.motionTweenTo[node.id]
                    val eval = if (state.motionTweenActive && tweenFrom != null && tweenTo != null && node.keyframes.isNotEmpty()) {
                        MotionEngine.blendTransform(tweenFrom, tweenTo, state.motionTweenProgress)
                    } else rawEval
                    val screenTopDp = canvasWorldToScreen(
                        CanvasPoint(eval.x, eval.y),
                        state.viewport,
                        activeBoard,
                        canvasWidthDp,
                        canvasHeightDp
                    )
                    val relativePx = Offset(
                        (screenTopDp.x - boardTopDp.x) * densityScale,
                        (screenTopDp.y - boardTopDp.y) * densityScale
                    )
                    val widthDp = max(1f, node.width * zoom * eval.scaleX)
                    val heightDp = max(1f, node.height * zoom * eval.scaleY)

                    val isHtmlBlock = !node.htmlBlockId.isNullOrBlank()
                    val nodeShape = RoundedCornerShape((node.cornerRadius * zoom).dp)
                    val liveVisible = isHtmlBlock && blockRecords[node.htmlBlockId] != null &&
                        boardResting && state.activeSheet == null
                    val atomsVisible = isHtmlBlock && node.id == state.atomModeNodeId &&
                        node.id == liveNode?.id && state.activeSheet == null
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(relativePx.x.roundToInt(), relativePx.y.roundToInt()) }
                            // requiredSize keeps the web drop's 420-wide card at its real
                            // size when it extends past the 390-wide phone artboard.
                            // wrapContentSize(TopStart, unbounded) stops requiredSize from
                            // centering an oversized block inside the artboard, which
                            // mispositioned the live WebView of tall blocks.
                            .wrapContentSize(Alignment.TopStart, unbounded = true)
                            .requiredSize(widthDp.dp, heightDp.dp)
                            .graphicsLayer {
                                rotationZ = eval.rotation
                                alpha = if (!isHtmlBlock) 1f else if (boardResting) eval.opacity else 0f
                            }
                    ) {
                        // True block drop: no white card or page viewport behind
                        // the block; the WebView is transparent so only the block's
                        // own code shows on the artboard.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(nodeShape)
                                .clipToBounds()
                        ) {
                            if (isHtmlBlock) {
                                val record = blockRecords[node.htmlBlockId]
                                if (liveVisible && record != null) {
                                    key(node.id, record.id) {
                                        LiveBlockWebSurface(
                                            record = record,
                                            nodeId = node.id,
                                            pieceIds = node.pieceIds,
                                            atomEdits = node.atomEdits,
                                            pieceClip = node.pieceClip,
                                            benchoBlock = node.benchoBlock,
                                            blockColors = node.blockColors,
                                            cvdMode = if (node.id == selectedBenchoId) state.testerMode else null,
                                            contentHeightDp = state.blockAtomNatH[node.id]
                                                ?: (node.height * 520f / max(1f, node.width)),
                                            contentBox = state.blockContentBox[node.id],
                                            interactive = node.id == liveTouchNode?.id,
                                            atomMode = node.id == state.atomModeNodeId,
                                            touchController = if (node.id == liveTouchNode?.id) liveTouchController else null,
                                            onContrast = { json -> onBlockContrast(node.id, json) },
                                            onEngineState = { st -> latestOnBlockEngineState(node.id, st) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            } else if (node.type == NodeType.COMPONENT && node.blockStyle != null) {
                                val catItem = state.catalogueItems.find { it.id == node.blockItemId }
                                EditableBlockRenderer(
                                    item = catItem,
                                    style = node.blockStyle,
                                    interactive = false,
                                    modifier = Modifier
                                        .requiredSize(node.width.dp, node.height.dp)
                                        .graphicsLayer {
                                            scaleX = zoom * eval.scaleX
                                            scaleY = zoom * eval.scaleY
                                            transformOrigin = TransformOrigin(0f, 0f)
                                        }
                                )
                            } else if (node.type == NodeType.IMAGE && !node.imageUri.isNullOrBlank()) {
                                UriImageLayer(
                                    node = node,
                                    uriString = node.imageUri,
                                    fit = node.imageFit,
                                    alpha = eval.opacity,
                                    blendMode = CanvasRenderer.toComposeBlendMode(node.blendMode),
                                    linkStatus = linkStatuses[node.id],
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (!isHtmlBlock && node.type == NodeType.COMPONENT && node.blockStyle != null) {
                            // Legacy blockStyle drops use the static Compose block renderer,
                            // not the live WebView. Label them on the canvas.
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = 8.dp, y = 8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xE613151A))
                                    .border(1.dp, WheelChrome.StaticBadge, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("static_block_badge"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(WheelChrome.StaticBadge)
                                )
                                Text(
                                    text = "STATIC · NOT LIVE",
                                    color = WheelChrome.StaticBadge,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.72.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        if (atomsVisible) {
                            // Web LKLayer ATOMS overlay: dashed rects in natural coordinates.
                            val accent = selAccent
                            // The live page is drawn through its measured content box:
                            // page CSS (box.x, box.y, box.w) maps to the node rectangle.
                            // Atom rects are in page CSS pixels, so apply the same mapping
                            // here as ScaledBlockContainer does, or the dashed boxes sit
                            // off the atoms they belong to.
                            val cbox = state.blockContentBox[node.id]
                            val boxX = cbox?.x ?: 0f
                            val boxY = cbox?.y ?: 0f
                            val boxW = (cbox?.w ?: 520f).coerceAtLeast(1f)
                            val sx = widthDp / boxW
                            val sy = sx
                            // Clip to the block box: atoms of content scrolled out
                            // of a block's inner scroller must not draw over
                            // other blocks on the board.
                            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                            state.blockAtoms[node.id].orEmpty().filter { it.id != "bg" }.forEach { a ->
                                val on = state.atomSelectedId == a.id
                                FoundationCanvas(
                                    modifier = Modifier
                                        .offset(x = ((a.x - boxX) * sx).dp, y = ((a.y - boxY) * sy).dp)
                                        .size((a.w * sx).coerceAtLeast(1f).dp, (a.h * sy).coerceAtLeast(1f).dp)
                                ) {
                                    val radius = CornerRadius(4.dp.toPx())
                                    if (on) {
                                        drawRoundRect(color = accent.copy(alpha = 0.12f), cornerRadius = radius)
                                    }
                                    drawRoundRect(
                                        color = accent.copy(alpha = if (on) 1f else 0.65f),
                                        cornerRadius = radius,
                                        style = Stroke(
                                            width = (if (on) 2.dp else 1.5.dp).toPx(),
                                            pathEffect = if (on) null else PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                                        )
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            }
        }

        // Device mockup frames sit above the live block overlay and below the
        // selection chrome: bezel, buttons, notch/island, home indicator, deck.
        Canvas(modifier = Modifier.fillMaxSize()) {
            with(CanvasRenderer) {
                withTransform({
                    translate(left = originX, top = originY)
                    scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                    if (abs(state.viewport.rotation) > 0.01f) {
                        rotate(
                            degrees = state.viewport.rotation,
                            pivot = Offset(boardCenterX, boardCenterY)
                        )
                    }
                }) {
                    visibleBoards.forEach { board ->
                        drawDeviceOverlay(
                            artboard = board,
                            themeDark = state.themeDark,
                            active = board.id == state.activeArtboardId
                        )
                    }
                }
            }
        }

        // Selection chrome and gesture input sit above the live block overlay.
        Canvas(modifier = gestureOverlayModifier) {
            with(CanvasRenderer) {
                // Transient overlays (snap lines, marquee, lasso, crop and draft
                // shapes) draw on the overlay canvas, so pointer moves do not
                // redraw the committed content canvas.
                withTransform({
                    translate(left = originX, top = originY)
                    scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                    if (abs(state.viewport.rotation) > 0.01f) {
                        rotate(
                            degrees = state.viewport.rotation,
                            pivot = Offset(boardCenterX, boardCenterY)
                        )
                    }
                }) {
                    if (state.smartGuidesEnabled && state.liveGuides.isNotEmpty() && selectedNodes.size == 1) {
                        val moving = selectedNodes[0]
                        val others = state.nodes.filter {
                            (it.artboardId.isBlank() || it.artboardId == activeBoard.id) && it.id != moving.id
                        }
                        val measurements = com.example.inkstudio.engine.LayoutMath.computeSpacingMeasurements(moving, activeBoard, others)
                        with(CanvasRenderer) {
                            drawSpacingMeasurements(measurements, renderScale, textMeasurer, densityScale)
                        }
                    }
                    drawSmartGuides(state.liveGuides, renderScale, textMeasurer, densityScale, state.themeDark)
                    drawPenDraftOverlay(state.penDraftAnchors, renderScale)

                    marqueeRect?.let { r ->
                        // Web marquee: #2563EB at 8% fill, 1.2 px stroke.
                        drawRect(
                            color = WheelChrome.AnchorStroke.copy(alpha = 0.08f),
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height)
                        )
                        drawRect(
                            color = WheelChrome.AnchorStroke,
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height),
                            style = Stroke(1.2f / renderScale)
                        )
                    }
                    // Phase H1: lasso loop and freehand stroke preview, in the wheel accent colour.
                    run {
                        val loopColor = WheelChrome.accent(state.wheelPalette, state.themeDark)
                        val loop: List<CanvasPoint> = when {
                            lassoPath != null -> lassoPath!!
                            state.activeTool == ToolId.LASSO && state.lassoMode == "polygon" && state.lassoDraft.isNotEmpty() ->
                                state.lassoDraft.map { CanvasPoint(it.x, it.y) }
                            else -> emptyList()
                        }
                        // These overlays draw in world coordinates (the canvas is translated and scaled).
                        if (loop.isNotEmpty()) {
                            val pts = loop
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(pts[0].x, pts[0].y)
                            for (i in 1 until pts.size) path.lineTo(pts[i].x, pts[i].y)
                            if (pts.size >= 3) {
                                path.close()
                                drawPath(path, color = loopColor.copy(alpha = 0.12f))
                            }
                            drawPath(
                                path = path,
                                color = loopColor,
                                style = Stroke(
                                    width = 1.6f / renderScale,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                                        floatArrayOf(7f / renderScale, 5f / renderScale), 0f
                                    )
                                )
                            )
                            if (state.lassoMode == "polygon") {
                                pts.forEach { drawCircle(color = loopColor, radius = 3.2f / renderScale, center = Offset(it.x, it.y)) }
                            }
                        }
                        freehandPath?.takeIf { it.size >= 2 }?.let { pts ->
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(pts[0].x, pts[0].y)
                            for (i in 1 until pts.size) path.lineTo(pts[i].x, pts[i].y)
                            val brush = state.activeTool == ToolId.BRUSH
                            val w = if (brush) state.freehandWidth else (state.freehandWidth * 0.6f).coerceAtLeast(1.5f)
                            drawPath(
                                path = path,
                                color = if (brush) state.activeColorHex.takeIf { it.startsWith("#") }?.let { parseHexColor(it) } ?: loopColor else loopColor,
                                style = Stroke(width = w, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                            )
                        }
                    }
                    // Phase H2 item 16: crop frame and corner handles for the selected image (world coords).
                    if (state.activeTool == ToolId.CROP && state.cropFrame.size == 4) {
                        val cr = WheelChrome.accent(state.wheelPalette, state.themeDark)
                        val f = state.cropFrame
                        val cpath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(f[0].x, f[0].y); lineTo(f[1].x, f[1].y); lineTo(f[2].x, f[2].y); lineTo(f[3].x, f[3].y); close()
                        }
                        drawPath(cpath, color = cr.copy(alpha = 0.12f))
                        drawPath(cpath, color = cr, style = Stroke(2f / renderScale))
                        // Thirds guide lines.
                        for (k in 1..2) {
                            val t = k / 3f
                            drawLine(cr.copy(alpha = 0.55f), Offset(f[0].x + (f[1].x - f[0].x) * t, f[0].y + (f[1].y - f[0].y) * t), Offset(f[3].x + (f[2].x - f[3].x) * t, f[3].y + (f[2].y - f[3].y) * t), strokeWidth = 1f / renderScale)
                            drawLine(cr.copy(alpha = 0.55f), Offset(f[0].x + (f[3].x - f[0].x) * t, f[0].y + (f[3].y - f[0].y) * t), Offset(f[1].x + (f[2].x - f[1].x) * t, f[1].y + (f[2].y - f[1].y) * t), strokeWidth = 1f / renderScale)
                        }
                        f.forEach { p ->
                            drawCircle(color = Color.White, radius = 8f / renderScale, center = Offset(p.x, p.y))
                            drawCircle(color = cr, radius = 8f / renderScale, center = Offset(p.x, p.y), style = Stroke(2.4f / renderScale))
                        }
                    }
                    draftShapeRect?.let { r ->
                        val amber = parseHexColor(state.activeColorHex)
                        drawRect(
                            color = amber.copy(alpha = 0.25f),
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height)
                        )
                        drawRect(
                            color = amber,
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height),
                            style = Stroke(1.8f / renderScale)
                        )
                    }
                }

                val selection = selectionBox
                if (selection != null) {
                    withTransform({
                        translate(left = originX, top = originY)
                        scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                        if (abs(state.viewport.rotation) > 0.01f) {
                            rotate(
                                degrees = state.viewport.rotation,
                                pivot = Offset(boardCenterX, boardCenterY)
                            )
                        }
                    }) {
                        val knobOffsetDp = selection.single?.let { n ->
                            effectiveRotateKnobOffsetDp(
                                n, state.viewport, activeBoard,
                                canvasWidthDp, canvasHeightDp
                            )
                        } ?: ROTATE_KNOB_OFFSET_DP
                        drawSelectionChrome(
                            boxX = selection.x,
                            boxY = selection.y,
                            boxW = selection.width,
                            boxH = selection.height,
                            rotation = selection.rotation,
                            activeTool = state.activeTool,
                            zoom = zoom,
                            singleNode = selection.single,
                            accent = selAccent,
                            isPlaying = state.motion.isPlaying,
                            rotateKnobOffsetDp = knobOffsetDp
                        )
                        // Phase D: small corner dots on the single selected shape (drag to round).
                        val dotNode = selection.single?.takeIf {
                            com.example.inkstudio.engine.CornerMath.supportsCorners(it.type) &&
                                state.activeTool == ToolId.SELECT && !state.motion.isPlaying &&
                                state.editingTextNodeId == null && state.atomModeNodeId == null
                        }
                        if (dotNode != null) {
                            drawCornerDots(dotNode, zoom, selAccent, state.cornerActiveIndex)
                        }
                    }
                }
                // I5: block state visuals (linked / wrapped / preflight) sit over the board.
                if (state.nodes.isNotEmpty() && renderScale > 0.01f) {
                    withTransform({
                        translate(left = originX, top = originY)
                        scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                        if (abs(state.viewport.rotation) > 0.01f) {
                            rotate(
                                degrees = state.viewport.rotation,
                                pivot = Offset(boardCenterX, boardCenterY)
                            )
                        }
                    }) {
                        drawBlockStateVisuals(
                            nodes = drawCache.blockStateNodes,
                            artboardId = state.activeArtboardId,
                            oversetIds = oversetFrameIds,
                            themeDark = state.themeDark,
                            worldPerDp = densityScale / renderScale
                        )
                    }
                }
            }
        }

        // Draggable 48dp handle pills for pinned ruler guides on the active artboard (above gesture overlay; double-tap to delete).
        if (activeBoard.pinnedGuides.isNotEmpty()) {
            val baseAvoidRects = buildList {
                val sel = selectedNodes.singleOrNull()?.takeIf {
                    it.visible && !it.locked && state.atomModeNodeId == null &&
                        state.activeSheet == null && !focusMode
                }
                if (sel != null) {
                    add(rotateKnobScreenRect(sel, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp, extraPaddingDp = 4f))
                    if (!sel.htmlBlockId.isNullOrBlank()) {
                        add(moveGripPlacement(sel, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp).toRect())
                        add(atomsPillPlacement(sel, state.viewport, activeBoard, canvasWidthDp, canvasHeightDp).toRect())
                    }
                }
            }
            val placedGuideRects = baseAvoidRects.toMutableList()
            activeBoard.pinnedGuides.forEach { pg ->
                val centerDp = pinnedGuideHandleCenter(
                    guide = pg,
                    artboard = activeBoard,
                    viewport = state.viewport,
                    canvasWidth = canvasWidthDp,
                    canvasHeight = canvasHeightDp,
                    avoidRects = placedGuideRects
                )
                placedGuideRects.add(
                    CanvasRect(
                        centerDp.x - PINNED_GUIDE_HANDLE_HALF_DP,
                        centerDp.y - PINNED_GUIDE_HANDLE_HALF_DP,
                        centerDp.x + PINNED_GUIDE_HANDLE_HALF_DP,
                        centerDp.y + PINNED_GUIDE_HANDLE_HALF_DP
                    )
                )
                val hx = (centerDp.x - PINNED_GUIDE_HANDLE_HALF_DP).dp
                val hy = (centerDp.y - PINNED_GUIDE_HANDLE_HALF_DP).dp
                val guidePosRef by rememberUpdatedState(pg.position)
                val zoomRef by rememberUpdatedState(zoom)
                Box(
                    modifier = Modifier
                        .offset(x = hx, y = hy)
                        .size(PINNED_GUIDE_HANDLE_SIZE_DP.dp)
                        .pointerInput(pg.id, pg.isVertical) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaWorld = if (pg.isVertical) {
                                        dragAmount.x / (density.density * zoomRef.coerceAtLeast(0.1f))
                                    } else {
                                        dragAmount.y / (density.density * zoomRef.coerceAtLeast(0.1f))
                                    }
                                    latestOnMoveGuide(pg.id, guidePosRef + deltaWorld, false)
                                }
                            )
                        }
                        .pointerInput(pg.id) {
                            detectTapGestures(onDoubleTap = { latestOnRemoveGuide(pg.id) })
                        }
                        .semantics {
                            contentDescription = if (pg.isVertical) {
                                "Vertical guide at ${pg.position.roundToInt()}, drag to move, double tap to remove"
                            } else {
                                "Horizontal guide at ${pg.position.roundToInt()}, drag to move, double tap to remove"
                            }
                        }
                        .testTag("pinned_guide_handle_${pg.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = if (pg.isVertical) 24.dp else 30.dp, height = 18.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF06B6D4))
                            .border(1.dp, Color.White, RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (pg.isVertical) "↕${pg.position.roundToInt()}" else "↔${pg.position.roundToInt()}",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Web variant chip (App.tsx 500-521): only for a single node in a variant
        // group that has 2+ distinct iconOverrides configs.
        val variantChip: Triple<Int, Int, String>? = run {
            val sel = selectedNodes.singleOrNull()
            val gid = sel?.variantGroupId
            if (sel == null || gid == null) null
            else {
                val group = state.nodes.filter { it.variantGroupId == gid }
                val configs = mutableListOf<Map<String, JsonElement>>()
                group.forEach { m ->
                    if (configs.none { it.toString() == m.iconOverrides.toString() }) configs.add(m.iconOverrides)
                }
                if (configs.size < 2) null
                else {
                    val idx = configs.indexOfFirst { it.toString() == sel.iconOverrides.toString() }.coerceAtLeast(0)
                    val first = configs[idx].values.firstOrNull() as? JsonPrimitive
                    val id = first?.contentOrNull
                    val label = if (id != null) {
                        WebIcons.entries(context).firstOrNull { it.id == id }?.name ?: "Original"
                    } else "Original"
                    Triple(idx, configs.size, label)
                }
            }
        }

        // Web phone selection bubble (App.tsx 2059-2113): edit / duplicate /
        // group / ungroup / delete, placed below the selection and above the zoom pill.
        val showSelectionPill = legacySelectionPill && !focusMode && state.selectedIds.isNotEmpty() && state.activeSheet == null &&
            state.editingTextNodeId == null
        if (showSelectionPill) {
            val selOneGroup = selectedNodes.isNotEmpty() &&
                selectedNodes.all { !it.groupId.isNullOrBlank() } &&
                selectedNodes.map { it.groupId }.distinct().size == 1
            val canGroup = selectedNodes.size >= 2 && !selOneGroup
            val selBlockOne = selectedNodes.size == 1 &&
                !selectedNodes[0].htmlBlockId.isNullOrBlank() &&
                selectedNodes[0].benchoBlock == null &&
                selectedNodes[0].pieceClip == null
            val canUngroup = selOneGroup || selBlockOne
            val bw = pillSize.width / densityScale
            val bh = pillSize.height / densityScale
            var bubbleLeft = canvasWidthDp / 2f
            var bubbleTop = canvasHeightDp - 87f - bh
            if (selectionScreenBox != null) {
                bubbleLeft = minOf(maxOf(selectionScreenBox.center.x, bw / 2f + 10f), canvasWidthDp - bw / 2f - 10f)
                bubbleTop = maxOf(minOf(selectionScreenBox.bottom + 8f, canvasHeightDp - 87f - bh - 8f), 118f)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            ((bubbleLeft - bw / 2f) * densityScale).roundToInt(),
                            (bubbleTop * densityScale).roundToInt()
                        )
                    }
                    .onSizeChanged { pillSize = it }
                    .testTag("selection_pill"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (variantChip != null) {
                    Row(
                                                    modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CircleShape).clickable { onCycleVariant(-1) }.testTag("variant_prev"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("‹", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            variantChip.third.uppercase(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.widthIn(min = 74.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(selAccent)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "${variantChip.first + 1}/${variantChip.second}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF18181B)
                            )
                        }
                        Box(
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(CircleShape).clickable { onCycleVariant(1) }.testTag("variant_next"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillIconButton("selection_edit", "Edit selection", "pencil", MaterialTheme.colorScheme.onSurface) {
                        onOpenEditSheet()
                    }
                    PillIconButton("selection_duplicate", "Duplicate selection", "copy", MaterialTheme.colorScheme.onSurface) {
                        onDuplicateSelected()
                    }
                    if (canGroup) {
                        PillTextButton("selection_group", "Group") { onGroupSelected() }
                    }
                    if (canUngroup) {
                        PillTextButton("selection_ungroup", "Ungroup") {
                            if (selOneGroup) onUngroupSelected()
                            else selectedNodes.firstOrNull()?.let { onSeparateBlock(it.id) }
                        }
                    }
                    PillIconButton("selection_delete", "Delete selection", "trash", MaterialTheme.colorScheme.error) {
                        onDeleteSelected()
                    }
                }
            }
        }

        // Web icon swap chip: a lone selected icon path gets a "swap icon" pill under it.
        val swapNode = if (!focusMode && selectedNodes.size == 1 && state.activeSheet == null && state.editingTextNodeId == null) {
            selectedNodes[0].takeIf { n ->
                n.type == NodeType.PATH &&
                    (n.iconId != null || WebIcons.entries(context).any { e -> e.name == n.name })
            }
        } else null
        if (swapNode != null && selectionScreenBox != null) {
            val chipW = 112f
            val chipH = 30f
            val cx = selectionScreenBox.center.x.coerceIn(chipW / 2f + 8f, maxOf(chipW / 2f + 8f, canvasWidthDp - chipW / 2f - 8f))
            /* Sit under the selection bubble so the two pills never overlap. */
            val pillBottom = selectionScreenBox.bottom + 8f + pillSize.height / densityScale
            val top = (pillBottom + 6f).coerceAtMost(maxOf(8f, canvasHeightDp - chipH - 8f))
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            ((cx - chipW / 2f) * densityScale).roundToInt(),
                            (top * densityScale).roundToInt()
                        )
                    }
                    .width(112.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xF016161C))
                    .border(1.dp, WheelChrome.SwapIconStroke.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                    .clickable { swapTargetNodeId = swapNode.id }
                    .testTag("swap_icon_chip"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DottedIcon(
                    name = "swap",
                    contentDescription = null,
                    tint = WheelChrome.SwapIconStroke,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("swap icon", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        if (swapTargetNodeId != null) {
            SwapIconSheet(
                themeDark = state.themeDark,
                currentIconId = swapNode?.iconId,
                onPick = { iconId ->
                    val target = swapTargetNodeId
                    swapTargetNodeId = null
                    if (target != null) onSwapIcon(target, iconId)
                },
                onDismiss = { swapTargetNodeId = null }
            )
        }

        // Phone Back leaves Pen mode: drop the draft and return to Select. The
        // corner Tools wheel is paused while a pen tool is active.
        val penModeActive = state.activeTool == ToolId.PEN || state.activeTool == ToolId.CURVATURE_PEN
        BackHandler(enabled = penModeActive || state.penDraftAnchors.isNotEmpty()) {
            latestOnCancelPenDraft()
            latestOnToolReturnSelect()
        }

        // Stage 2: the PEN bar is always on while a pen tool is active, not only
        // when a draft has points. Open needs 2 points, Close Path needs 3.
        val penBar = PenBarState(state.penDraftAnchors.size)
        if (penModeActive) {
            // Same guard as the text edit bar: artboard tags hang 26 dp above the frame
            // and are pushed below the 74 dp header guard, so sit 10 dp under their edge.
            val board = state.artboard
            val tagTop = maxOf(
                canvasWorldToScreen(
                    CanvasPoint(board.x, board.y), state.viewport, board, canvasWidthDp, canvasHeightDp
                ).y - 26f,
                74f
            )
            val barTop = (tagTop + 24f + 10f).coerceIn(106f, 300f)
            val compact = canvasWidthDp < 340f
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = barTop.dp, start = 8.dp, end = 8.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                    .testTag("pen_mode_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "PEN",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = penBar.countLabel(compact),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    OutlinedButton(
                        onClick = { onCommitPenDraft(false) },
                        enabled = penBar.canOpen,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pen_open_button")
                    ) {
                        Text("Open", fontSize = 11.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onCommitPenDraft(true) },
                        enabled = penBar.canClose,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pen_close_button")
                    ) {
                        Text("Close Path", fontSize = 11.sp, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            if (penBar.doneCommits) onCommitPenDraft(false) else onCancelPenDraft()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pen_done_button")
                    ) {
                        Text("Done", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }

        // TalkBack: the canvas draws layers with no accessibility nodes, so add one
        // selectable node per visible layer on the active board.
        //
        // - The nodes are one traversal group, ordered like the Layers panel (top
        //   layer first), so linear swipe reads the layers in list order and no other
        //   canvas control comes between them. The boxes still follow draw order (bottom
        //   first), so touch focus picks the top layer.
        // - A layer gets a box of at least MinLayerA11yBoxDp on each side (the 48dp touch
        //   target), grown from the layer's top-left corner and kept inside the canvas.
        //   Compose drops a node whose box is fully covered by the touch target of a layer
        //   above it (Nav Active Pill lies under Nav Home). Boxes grown from the top-left
        //   are not centred on the layer, so a layer that lies under another layer keeps an
        //   edge strip that TalkBack can focus.
        if (!focusMode && state.activeSheet == null) {
            val layers = remember(nodesKey, state.nodes.size, state.activeArtboardId) {
                state.nodes.filter { node ->
                    val owner = node.artboardId.ifBlank { state.activeArtboardId }
                    owner == state.activeArtboardId && node.visible && node.width > 0f && node.height > 0f
                }
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .semantics { isTraversalGroup = true }
                    .testTag("canvas_layers_a11y")
            ) {
                layers.forEachIndexed { index, node ->
                    val tl = canvasWorldToScreen(
                        CanvasPoint(node.x, node.y), state.viewport, activeBoard,
                        canvasWidthDp, canvasHeightDp
                    )
                    val br = canvasWorldToScreen(
                        CanvasPoint(node.x + node.width, node.y + node.height), state.viewport, activeBoard,
                        canvasWidthDp, canvasHeightDp
                    )
                    val left = tl.x.coerceAtLeast(0f)
                    val top = tl.y.coerceAtLeast(0f)
                    val right = br.x.coerceAtMost(canvasWidthDp)
                    val bottom = br.y.coerceAtMost(canvasHeightDp)
                    if (right <= left || bottom <= top) return@forEachIndexed
                    val boxW = maxOf(right - left, MinLayerA11yBoxDp)
                    val boxH = maxOf(bottom - top, MinLayerA11yBoxDp)
                    val boxLeft = left.coerceIn(0f, (canvasWidthDp - boxW).coerceAtLeast(0f))
                    val boxTop = top.coerceIn(0f, (canvasHeightDp - boxH).coerceAtLeast(0f))
                    Box(
                        modifier = Modifier
                            .offset(x = boxLeft.dp, y = boxTop.dp)
                            .size(boxW.dp, boxH.dp)
                            .semantics {
                                contentDescription = canvasLayerA11yLabel(node)
                                selected = node.id in state.selectedIds
                                role = Role.Button
                                traversalIndex = (layers.size - 1 - index).toFloat()
                                onClick(label = "Select ${node.name}") {
                                    latestOnSelectNodes(listOf(node.id))
                                    true
                                }
                            }
                            .testTag("canvas_layer_a11y_${node.id}")
                    )
                }
            }
        }

    }
}

/** Smallest side of a canvas layer TalkBack box, in dp: the 48dp system touch target. */
private const val MinLayerA11yBoxDp = 48f

/** Speech label for one canvas layer: its name and kind, for example `Weekly report, CARD layer`. */
private fun canvasLayerA11yLabel(node: SceneNode): String =
    "${node.name.ifBlank { "Layer" }}, ${LayerTree.typeTag(node)} layer"

/**
 * Web LKLayer ATOMS pill for the single selected live block.
 * The host draws this above the canvas chrome, outside the artboard clip.
 * [atomsPillPlacement] keeps it fully visible: 30 dp right and 30 dp above
 * the block top-left, clamped below the artboard tag row (CANVAS chip and add
 * chip) and inside the canvas edges.
 */
@Composable
fun CanvasAtomsPill(
    state: StudioUiState,
    modifier: Modifier = Modifier
) {
    if (state.selectedIds.size != 1) return
    if (state.activeSheet != null || state.atomModeNodeId != null) return
    val node = state.nodes.firstOrNull { it.id == state.selectedIds[0] } ?: return
    if (node.htmlBlockId.isNullOrBlank() || !node.visible) return
    val owner = node.artboardId.ifBlank { state.activeArtboardId }
    if (owner != state.activeArtboardId) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthDp = constraints.maxWidth / density.density
        val heightDp = constraints.maxHeight / density.density
        val place = atomsPillPlacement(
            node,
            state.viewport,
            state.artboard,
            widthDp,
            heightDp
        )
        val selAccent = WheelChrome.selectionAccent(state.wheelPalette)
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (place.left * density.density).roundToInt(),
                        (place.top * density.density).roundToInt()
                    )
                }
                .heightIn(min = 24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xD113151A))
                .border(1.dp, selAccent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 2.dp)
                .testTag("atoms_pill"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "ATOMS",
                color = selAccent,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.72.sp,
                maxLines = 1
            )
        }
    }
}

/**
 * Canvas text edit HUDs (native text/card and live block atom text).
 * The host draws this above the canvas chrome, and the HUD sits below the
 * artboard tag row so the top bar, CANVAS chip and add chip never cover its
 * label or its Done button. Keyboard-safe through imePadding.
 */
@Composable
fun CanvasTextEditHud(
    state: StudioUiState,
    onStartTextEdit: (String?) -> Unit,
    onOpenEditSheet: () -> Unit,
    onCommitTextEdit: (String, String) -> Unit,
    onCommitAtomText: (String, String, String) -> Unit,
    onCancelAtomTextEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val editingNode = state.nodes.find { it.id == state.editingTextNodeId }
    val atomEdit = state.atomInlineEdit?.takeIf { state.activeSheet == null }
    val atomEditNode = atomEdit?.let { e -> state.nodes.firstOrNull { it.id == e.nodeId } }
    if (editingNode == null && (atomEdit == null || atomEditNode == null)) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthDp = constraints.maxWidth / density.density
        val heightDp = constraints.maxHeight / density.density
        val activeBoard = state.artboard
        val boardTop = canvasWorldToScreen(
            CanvasPoint(activeBoard.x, activeBoard.y),
            state.viewport,
            activeBoard,
            widthDp,
            heightDp
        )
        // The bar sits at the top, under the board strip. The inline field stays
        // below the artboard tag row, like the old HUD did.
        val tagTop = maxOf(boardTop.y - 26f, 74f)
        val fieldTop = (tagTop + 24f + 10f).coerceIn(106f, 300f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(top = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            if (editingNode != null) {
                BackHandler { onStartTextEdit(null) }
                val editorFocus = remember(editingNode.id) { FocusRequester() }
                LaunchedEffect(editingNode.id) {
                    runCatching { editorFocus.requestFocus() }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextEditTopBar(
                        tag = "text_edit_hud",
                        title = textBarLabel(editingNode),
                        doneTag = "text_bar_done",
                        onDone = { onStartTextEdit(null) }
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .padding(top = (fieldTop - 6f).coerceAtLeast(0f).dp, start = 12.dp, end = 12.dp)
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        BasicTextField(
                            value = editingNode.storyId?.let { id -> state.stories.firstOrNull { it.id == id }?.text } ?: editingNode.text.orEmpty(),
                            onValueChange = { onCommitTextEdit(editingNode.id, it) },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onStartTextEdit(null) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(editorFocus)
                                .testTag("inline_text_editor")
                                .padding(12.dp)
                        )
                    }
                }
            } else if (atomEdit != null && atomEditNode != null) {
                // Web LKLayer inline text edit: a tapped text atom in atoms mode opens
                // the top TEXT bar and keypad. Done or the IME action saves the text.
                BackHandler { onCancelAtomTextEdit() }
                val atomEditorFocus = remember(atomEdit.nodeId, atomEdit.atomId) { FocusRequester() }
                var atomText by remember(atomEdit.nodeId, atomEdit.atomId) { mutableStateOf(atomEdit.initialText) }
                val commitAtom = { onCommitAtomText(atomEdit.nodeId, atomEdit.atomId, atomText) }
                LaunchedEffect(atomEdit.nodeId, atomEdit.atomId) {
                    runCatching { atomEditorFocus.requestFocus() }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TextEditTopBar(
                        tag = "atom_edit_hud",
                        title = ATOM_TEXT_BAR_LABEL,
                        doneTag = "atom_text_done",
                        onDone = { commitAtom() }
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .padding(top = (fieldTop - 6f).coerceAtLeast(0f).dp, start = 12.dp, end = 12.dp)
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    ) {
                        BasicTextField(
                            value = atomText,
                            onValueChange = { atomText = it },
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { commitAtom() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(atomEditorFocus)
                                .testTag("atom_text_editor")
                                .padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Stage 12: full-width top bar while text is edited. One TEXT badge, the
 * edited layer name, and one filled Done. No Cancel.
 */
@Composable
private fun TextEditTopBar(tag: String, title: String, doneTag: String, onDone: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "TEXT",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            Text(
                text = title,
                fontFamily = Jakarta,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onDone,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag(doneTag)
            ) {
                Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

/**
 * Web LKLayer: only a single selected live block is interactive on the canvas,
 * and never while a sheet, atoms mode, text editing or playback is active.
 */
private fun interactiveLiveNode(state: StudioUiState, boardResting: Boolean = true): SceneNode? {
    if (state.activeSheet != null || state.atomModeNodeId != null ||
        state.editingTextNodeId != null || state.atomInlineEdit != null ||
        state.activeTool != ToolId.SELECT || state.motion.isPlaying
    ) return null
    if (state.selectedIds.size != 1) return null
    val node = state.nodes.firstOrNull { it.id == state.selectedIds[0] } ?: return null
    if (node.htmlBlockId.isNullOrBlank() || !node.visible || node.locked) return null
    if (node.artboardId.isNotBlank() && node.artboardId != state.activeArtboardId) return null
    if (state.htmlBlocks.none { it.id == node.htmlBlockId }) return null
    return node
}

@Composable
private fun PillIconButton(
    tag: String,
    description: String,
    icon: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(name = icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PillTextButton(tag: String, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .shadow(6.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun createShapeNode(
    state: StudioUiState,
    tool: ToolId,
    x: Float,
    y: Float,
    w: Float,
    h: Float
): SceneNode? {
    val fill = FillValue(state.activeColorHex)
    return when (tool) {
        ToolId.RECT -> SceneNode(
            VectorMath.uid("rect"), "Rectangle", NodeType.RECT, x, y, w, h,
            fill = fill, cornerRadius = state.tokens.radius
        )
        ToolId.ELLIPSE -> SceneNode(
            VectorMath.uid("ell"), "Ellipse", NodeType.ELLIPSE, x, y, w, h, fill = fill
        )
        ToolId.LINE -> SceneNode(
            VectorMath.uid("line"), "Line", NodeType.LINE, x, y, max(4f, w), max(4f, h),
            fill = FillValue("transparent"), strokeHex = state.activeColorHex,
            strokeWidth = state.tokens.strokeWidth.coerceAtLeast(1f)
        )
        ToolId.POLYGON -> SceneNode(
            VectorMath.uid("poly"), "Polygon", NodeType.POLYGON, x, y, w, h,
            fill = fill, sides = state.polygonSides
        )
        ToolId.STAR -> SceneNode(
            VectorMath.uid("star"), "Star", NodeType.STAR, x, y, w, h,
            fill = fill, pointsCount = 5, innerRadius = 0.45f
        )
        ToolId.BLOB -> SceneNode(
            VectorMath.uid("blob"), "Blob", NodeType.BLOB, x, y, w, h,
            fill = fill, anchors = VectorMath.generateBlobAnchors(w, h, 7), closed = true
        )
        ToolId.CARD -> SceneNode(
            VectorMath.uid("card"), "Token Card", NodeType.CARD, x, y, max(180f, w), max(120f, h),
            fill = FillValue(state.tokens.surfaceHex),
            strokeHex = state.tokens.mutedHex,
            strokeWidth = state.tokens.strokeWidth,
            cornerRadius = state.tokens.radius,
            fontFamily = state.tokens.bodyFont,
            textColorHex = state.tokens.inkHex,
            tokenBound = true,
            kitId = "kit-card",
            cardEyebrow = "INK STUDIO",
            cardTitle = "New Surface",
            cardSubtitle = "Token-bound card ready to customize",
            cardAction = "Inspect ->"
        )
        // Phase G2: the text tool draws a frame. The frame holds a new, empty story;
        // the story text is stored apart from the frame box.
        ToolId.TEXT -> SceneNode(
            VectorMath.uid("txt"), "Text frame", NodeType.TEXT, x, y, max(140f, w), max(38f, h),
            fill = FillValue(state.tokens.surfaceHex),
            fontFamily = state.tokens.displayFont,
            textColorHex = state.tokens.inkHex,
            text = null,
            storyId = VectorMath.uid("story"),
            fontSize = 22f
        )
        else -> null
    }
}

@Composable
private fun UriImageLayer(
    node: SceneNode,
    uriString: String,
    fit: String = "fill",
    alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver,
    /** Phase G6: link status of the image (ok / missing / changed); null when not a link. */
    linkStatus: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Phase H2 items 16 and 17: the bitmap is cropped, straightened, adjusted and effected off the main thread.
    // The previous frame stays visible until the new one is ready, so sliders read as live.
    val crop = node.crop
    val adjust = node.adjust
    val fx = node.fx
    val boxW = node.width
    val boxH = node.height
    var bmp by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString, crop, adjust, fx, boxW, boxH) {
        val next = withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val src = BitmapFactory.decodeStream(stream)
                    if (src == null) null else com.example.inkstudio.engine.PhotoFx.apply(
                        src,
                        node.copy(crop = crop, adjust = adjust, fx = fx, width = boxW, height = boxH)
                    ).asImageBitmap()
                }
            } catch (_: Throwable) {
                null
            }
        }
        if (next != null) bmp = next else if (uriString.isBlank()) bmp = null
    }
    if (bmp != null) {
        val image = bmp!!
        Box(modifier = modifier) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val scale = if (fit == "fit") {
                    min(size.width / image.width, size.height / image.height)
                } else {
                    max(size.width / image.width, size.height / image.height)
                }
                val drawWidth = image.width * scale
                val drawHeight = image.height * scale
                val left = (size.width - drawWidth) / 2f
                val top = (size.height - drawHeight) / 2f
                drawImage(
                    image = image,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(image.width, image.height),
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt()),
                    alpha = alpha,
                    blendMode = blendMode,
                    filterQuality = FilterQuality.High
                )
            }
            // Phase G6: the source file changed since the image was placed.
            if (linkStatus == com.example.inkstudio.data.AssetLinks.CHANGED) {
                LinkBadge(text = "~ CHANGED", color = Color(0xFFF59E0B), description = "Linked file changed")
            }
        }
    } else if (linkStatus == com.example.inkstudio.data.AssetLinks.MISSING) {
        // Phase G6: a missing link draws a placeholder with a badge; the document still opens.
        Box(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, Color(0xFFE5484D), RoundedCornerShape(4.dp))
                .semantics { contentDescription = "Missing linked image" },
            contentAlignment = Alignment.Center
        ) {
            Text("Missing image", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinkBadge(text = "✕ MISSING LINK", color = Color(0xFFE5484D), description = "Missing linked file")
        }
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("IMG", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Phase G6: a small badge pinned to the top left of a linked image layer. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.LinkBadge(text: String, color: Color, description: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(4.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(color)
            .semantics { contentDescription = description }
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
    }
}


/**
 * Phase G1: a neighbour page drawn at low detail: flat fills (no gradients, shadows, strokes
 * or images) and text as two bars, with a light veil over the page so it reads as a preview.
 * The current page keeps the full renderer.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLowDetailPage(
    board: com.example.inkstudio.model.Artboard,
    nodes: List<SceneNode>,
    dark: Boolean,
    visibleWorld: WorldRect,
    colorCache: MutableMap<String, Color>
) {
    val fallback = if (dark) Color(0xFFF4F4F5) else Color(0xFF121211)
    nodes.forEach { node ->
        if (!node.visible) return@forEach
        // Only the part of the neighbour page that the viewport can touch is drawn.
        if (!CanvasCull.isLowDetailVisible(node, visibleWorld)) return@forEach
        // Color parsing was repeated for every layer on every frame; cache by hex.
        val colorKey = (if (dark) "d:" else "l:") + node.fill.solidHex
        val col = colorCache.getOrPut(colorKey) {
            runCatching { Color(android.graphics.Color.parseColor(node.fill.solidHex)) }.getOrNull() ?: fallback
        }
        val alpha = (0.46f * node.opacity.coerceIn(0f, 1f)).coerceAtLeast(0.05f)
        val dim = col.copy(alpha = alpha)
        if (node.type == NodeType.TEXT) {
            val barH = (node.height * 0.32f).coerceAtLeast(2f)
            drawRoundRect(
                color = dim,
                topLeft = Offset(node.x, node.y + node.height * 0.16f),
                size = Size(node.width * 0.82f, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
            drawRoundRect(
                color = dim.copy(alpha = alpha * 0.7f),
                topLeft = Offset(node.x, node.y + node.height * 0.60f),
                size = Size(node.width * 0.56f, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
        } else {
            val r = node.cornerRadius.coerceIn(0f, minOf(node.width, node.height) / 2f)
            drawRoundRect(
                color = dim,
                topLeft = Offset(node.x, node.y),
                size = Size(node.width.coerceAtLeast(0f), node.height.coerceAtLeast(0f)),
                cornerRadius = CornerRadius(r, r)
            )
        }
    }
    // Soft veil over the neighbour page.
    val veil = if (dark) Color(0xFF0E0E10) else Color(0xFFF9F9F9)
    drawRect(
        color = veil.copy(alpha = 0.36f),
        topLeft = Offset(board.x, board.y),
        size = Size(board.width, board.height)
    )
}
