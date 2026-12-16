package com.example.inkstudio.ui.canvas

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas as FoundationCanvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.HtmlBlockCatalogue
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.BlockDomSnapshot
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.studio.BlockAtomsState
import com.example.inkstudio.ui.studio.BlockPreviewStore
import com.example.inkstudio.ui.studio.EditableBlockRenderer
import com.example.inkstudio.ui.studio.LiveBlockWebSurface
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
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


private fun selectedIdsSizeOne(ids: List<String>): Boolean = ids.size == 1

@Composable
fun VectorCanvasView(
    state: StudioUiState,
    onViewportChange: (CanvasViewport) -> Unit,
    onSelectNodes: (List<String>) -> Unit,
    onLiveGuides: (List<SmartGuide>) -> Unit,
    onMutateNodes: (Boolean, (List<SceneNode>) -> List<SceneNode>) -> Unit,
    onAddNode: (SceneNode) -> Unit,
    onStartTextEdit: (String?) -> Unit,
    onCommitTextEdit: (String, String) -> Unit,
    onAppendPenAnchor: (PathAnchor) -> Unit,
    onUpdateLastPenAnchor: ((PathAnchor) -> PathAnchor) -> Unit,
    onCommitPenDraft: (Boolean) -> Unit,
    onCancelPenDraft: () -> Unit,
    onSampleColor: (SceneNode) -> Unit,
    onZoomFitOrSelection: () -> Unit,
    onToolReturnSelect: () -> Unit,
    onOpenEditSheet: () -> Unit,
    onBlockEngineState: (String, BlockAtomsState) -> Unit = { _, _ -> },
    onEnterAtomMode: (String) -> Unit = {},
    onPickAtom: (String, String) -> Unit = { _, _ -> },
    onClearAtomPick: () -> Unit = {},
    onExitAtomMode: () -> Unit = {},
    onCanvasSizeChange: (Float, Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val latestState by rememberUpdatedState(state)
    val latestOnViewportChange by rememberUpdatedState(onViewportChange)
    val latestOnSelectNodes by rememberUpdatedState(onSelectNodes)
    val latestOnLiveGuides by rememberUpdatedState(onLiveGuides)
    val latestOnMutateNodes by rememberUpdatedState(onMutateNodes)
    val latestOnAddNode by rememberUpdatedState(onAddNode)
    val latestOnStartTextEdit by rememberUpdatedState(onStartTextEdit)
    val latestOnCommitTextEdit by rememberUpdatedState(onCommitTextEdit)
    val latestOnAppendPenAnchor by rememberUpdatedState(onAppendPenAnchor)
    val latestOnUpdateLastPenAnchor by rememberUpdatedState(onUpdateLastPenAnchor)
    val latestOnCommitPenDraft by rememberUpdatedState(onCommitPenDraft)
    val latestOnSampleColor by rememberUpdatedState(onSampleColor)
    val latestOnZoomFitOrSelection by rememberUpdatedState(onZoomFitOrSelection)
    val latestOnToolReturnSelect by rememberUpdatedState(onToolReturnSelect)
    val latestOnOpenEditSheet by rememberUpdatedState(onOpenEditSheet)
    val latestOnBlockEngineState by rememberUpdatedState(onBlockEngineState)
    val latestOnEnterAtomMode by rememberUpdatedState(onEnterAtomMode)
    val latestOnPickAtom by rememberUpdatedState(onPickAtom)
    val latestOnClearAtomPick by rememberUpdatedState(onClearAtomPick)
    val latestOnExitAtomMode by rememberUpdatedState(onExitAtomMode)

    val gestureMachine = remember { CanvasGestureMachine() }
    var marqueeRect by remember { mutableStateOf<Rect?>(null) }
    var draftShapeRect by remember { mutableStateOf<Rect?>(null) }
    val context = LocalContext.current
    val blockPreviewImages = BlockPreviewStore.images
    val previewIds = state.nodes.mapNotNull { it.htmlBlockId }.distinct()
    LaunchedEffect(previewIds) {
        previewIds.forEach { id ->
            HtmlBlockCatalogue.find(context, id)?.let { rec -> BlockPreviewStore.ensure(context, rec) }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val densityScale = density.density
        val canvasWidthPx = constraints.maxWidth.toFloat()
        val canvasHeightPx = constraints.maxHeight.toFloat()
        val canvasWidthDp = canvasWidthPx / densityScale
        val canvasHeightDp = canvasHeightPx / densityScale
        LaunchedEffect(canvasWidthDp, canvasHeightDp) { onCanvasSizeChange(canvasWidthDp, canvasHeightDp) }
        val zoom = state.viewport.zoom
        val renderScale = zoom * densityScale
        val activeBoard = state.artboard
        val boardCenterX = activeBoard.x + activeBoard.width / 2f
        val boardCenterY = activeBoard.y + activeBoard.height / 2f
        val originX = canvasWidthPx / 2f + state.viewport.panX * densityScale - boardCenterX * renderScale
        val originY = canvasHeightPx / 2f + state.viewport.panY * densityScale - boardCenterY * renderScale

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
                                is CanvasGestureAction.SetNodes -> latestOnMutateNodes(action.recordHistory) { action.nodes }
                                is CanvasGestureAction.SetGuides -> latestOnLiveGuides(action.guides)
                                is CanvasGestureAction.SetMarquee -> marqueeRect = action.rect?.toComposeRect()
                                is CanvasGestureAction.SetDraftShape -> draftShapeRect = action.rect?.toComposeRect()
                                is CanvasGestureAction.StartTextEdit -> latestOnStartTextEdit(action.nodeId)
                                CanvasGestureAction.OpenEditSheet -> latestOnOpenEditSheet()
                                CanvasGestureAction.ZoomToSelection -> latestOnZoomFitOrSelection()
                                is CanvasGestureAction.EnterAtomMode -> latestOnEnterAtomMode(action.nodeId)
                                CanvasGestureAction.ExitAtomMode -> latestOnExitAtomMode()
                                is CanvasGestureAction.PickAtom -> latestOnPickAtom(action.nodeId, action.atomId)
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
                            }
                        }
                    }

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val layoutW = this@pointerInput.size.width / d
                            val layoutH = this@pointerInput.size.height / d
                            for (change in event.changes) {
                                val st = latestState
                                val ctx = CanvasGestureContext(
                                    canvasWidth = layoutW,
                                    canvasHeight = layoutH,
                                    artboard = st.artboard,
                                    viewport = st.viewport,
                                    nodes = st.nodes,
                                    selectedIds = st.selectedIds,
                                    activeTool = st.activeTool,
                                    snapToGrid = st.snapToGrid,
                                    snapToPixel = st.snapToPixel,
                                    smartGuidesEnabled = st.smartGuidesEnabled,
                                    gridSpacing = st.gridSize,
                                    isEditingText = st.editingTextNodeId != null,
                                    isPlaying = st.motion.isPlaying,
                                    penDraftAnchors = st.penDraftAnchors,
                                    atomModeNodeId = st.atomModeNodeId,
                                    blockAtoms = st.blockAtoms,
                                    blockAtomNatH = st.blockAtomNatH
                                )
                                val x = change.position.x / d
                                val y = change.position.y / d
                                val pointerId = change.id.value.toInt()
                                val time = change.uptimeMillis
                                val actions = when {
                                    change.pressed && !change.previousPressed ->
                                        machine.onPointerDown(ctx, pointerId, x, y, time)
                                    change.pressed ->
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
            }

        Canvas(modifier = Modifier.fillMaxSize()) {
            with(CanvasRenderer) {
                val gridVp = CanvasViewport(
                    panX = canvasWidthPx / 2f + state.viewport.panX * densityScale,
                    panY = canvasHeightPx / 2f + state.viewport.panY * densityScale,
                    zoom = renderScale,
                    rotation = 0f
                )
                drawInfiniteGrid(state.gridMode, gridVp, state.themeDark, state.gridSize)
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
                    state.artboards.forEach { board ->
                        drawArtboard(
                            artboard = board,
                            themeDark = state.themeDark,
                            textMeasurer = textMeasurer,
                            fontScale = densityScale,
                            showLabel = false
                        )
                    }
                    state.artboards.forEach { board ->
                        clipRect(
                            left = board.x,
                            top = board.y,
                            right = board.x + board.width,
                            bottom = board.y + board.height
                        ) {
                            state.nodes.forEachIndexed { idx, node ->
                                val owner = node.artboardId.ifBlank { state.activeArtboardId }
                                if (owner == board.id) {
                                    // Web VectorCanvas.tsx line 1794: keyframes only apply
                                    // while playing or after time has moved past 0.
                                    val eval = if (state.motion.isPlaying || state.motion.currentTimeMs > 0L) {
                                        MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx)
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
                                    drawSceneNode(node, eval, textMeasurer, state.themeDark, densityScale, node.htmlBlockId?.let { blockPreviewImages[it] })
                                }
                            }
                        }
                    }
                    drawSmartGuides(state.liveGuides, renderScale, textMeasurer, densityScale)
                    drawPenDraftOverlay(state.penDraftAnchors, renderScale)

                    marqueeRect?.let { r ->
                        drawRect(
                            color = com.example.inkstudio.ui.theme.StudioColors.ThermalCyan.copy(alpha = 0.14f),
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height)
                        )
                        drawRect(
                            color = com.example.inkstudio.ui.theme.StudioColors.ThermalCyan,
                            topLeft = Offset(r.left, r.top),
                            size = Size(r.width, r.height),
                            style = Stroke(1.5f / renderScale)
                        )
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
            }
        }

        // One live block at a time: the selected HTML block, or the last HTML block on the active board.
        val blockRecords = state.htmlBlocks.associateBy { it.id }
        val htmlNodesOnActiveBoard = state.nodes.filter {
            it.visible && !it.htmlBlockId.isNullOrBlank() && it.artboardId.ifBlank { state.activeArtboardId } == state.activeArtboardId
        }
        val liveNode = htmlNodesOnActiveBoard.lastOrNull { it.id in state.selectedIds } ?: htmlNodesOnActiveBoard.lastOrNull()
        // Do not key on node bounds: the block engine updates the node height
        // after measuring the page, and remounting on that change would reload
        // the WebView in a loop (web LKLayer keeps the iframe mounted).
        val liveKey = liveNode?.let { n -> "${n.id}|${n.htmlBlockId}|${state.motion.isPlaying}" }
        var boardResting by remember { mutableStateOf(true) }
        LaunchedEffect(liveKey) {
            if (liveNode != null) {
                boardResting = false
                delay(130)
                boardResting = true
            }
        }

        // Compose overlay for IMAGE & COMPONENT layers, clipped to the owning artboard.
        state.artboards.forEach { board ->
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
                    .size(boardWidthDp.dp, boardHeightDp.dp)
                    .clipToBounds()
            ) {
                state.nodes.forEachIndexed { idx, node ->
                    if (!node.visible) return@forEachIndexed
                    if (node.type != NodeType.COMPONENT && node.type != NodeType.IMAGE) return@forEachIndexed
                    val owner = node.artboardId.ifBlank { state.activeArtboardId }
                    if (owner != board.id) return@forEachIndexed
                    val eval = if (state.motion.isPlaying || state.motion.currentTimeMs > 0L) {
                        MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx)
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
                    val liveVisible = isHtmlBlock && (node.id == liveNode?.id || node.pieceClip != null) &&
                        blockRecords[node.htmlBlockId] != null && boardResting && state.activeSheet == null
                    val atomsVisible = isHtmlBlock && node.id == state.atomModeNodeId &&
                        node.id == liveNode?.id && state.activeSheet == null
                    val atomsPillVisible = isHtmlBlock && node.id in state.selectedIds &&
                        node.id != state.atomModeNodeId && state.activeSheet == null &&
                        selectedIdsSizeOne(state.selectedIds)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(relativePx.x.roundToInt(), relativePx.y.roundToInt()) }
                            // requiredSize keeps the web drop's 420-wide card at its real
                            // size when it extends past the 390-wide phone artboard.
                            .requiredSize(widthDp.dp, heightDp.dp)
                            .graphicsLayer {
                                rotationZ = eval.rotation
                                alpha = if (!isHtmlBlock) 1f else if (boardResting) eval.opacity else 0f
                                clip = true
                                shape = nodeShape
                            }
                    ) {
                        // Web LKLayer: the block wrapper is white and clips to the card radius.
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(nodeShape)
                                .clipToBounds()
                                .background(if (isHtmlBlock) Color.White else Color.Transparent)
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
                                    uriString = node.imageUri,
                                    fit = node.imageFit,
                                    alpha = eval.opacity,
                                    blendMode = CanvasRenderer.toComposeBlendMode(node.blendMode),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (atomsVisible) {
                            // Web LKLayer ATOMS overlay: dashed rects in natural coordinates.
                            val accent = Color(0xFFE3B4F5)
                            // The live page is 520 CSS wide at its natural height; the
                            // node keeps the same aspect ratio, so one scale fits both axes.
                            val sx = widthDp / 520f
                            val sy = sx
                            state.blockAtoms[node.id].orEmpty().filter { it.id != "bg" }.forEach { a ->
                                val on = state.atomSelectedId == a.id
                                FoundationCanvas(
                                    modifier = Modifier
                                        .offset(x = (a.x * sx).dp, y = (a.y * sy).dp)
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
                        if (atomsPillVisible) {
                            // Web LKLayer ATOMS pill: top -30, left 30, minHeight 24, radius 999.
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = 30.dp, y = (-30).dp)
                                    .heightIn(min = 24.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xD113151A))
                                    .border(1.dp, Color(0xFFE3B4F5).copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "ATOMS",
                                    color = Color(0xFFE3B4F5),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.72.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selection chrome and gesture input sit above the live block overlay.
        Canvas(modifier = gestureOverlayModifier) {
            with(CanvasRenderer) {
                val selected = state.nodes.filter { it.id in state.selectedIds }
                val selection = selectionBoxOf(selected)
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
                        drawSelectionChrome(
                            boxX = selection.x,
                            boxY = selection.y,
                            boxW = selection.width,
                            boxH = selection.height,
                            rotation = selection.rotation,
                            activeTool = state.activeTool,
                            zoom = zoom,
                            singleNode = selection.single
                        )
                    }
                }
            }
        }

        // Pen Draft action bar
        if (state.penDraftAnchors.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${state.penDraftAnchors.size} pts", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = onCancelPenDraft, modifier = Modifier.height(48.dp)) {
                        Text("Cancel", fontSize = 11.sp)
                    }
                    if (state.penDraftAnchors.size >= 2) {
                        OutlinedButton(
                            onClick = { onCommitPenDraft(false) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Open", fontSize = 11.sp)
                        }
                    }
                    if (state.penDraftAnchors.size >= 3) {
                        Button(
                            onClick = { onCommitPenDraft(true) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Close Path", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Web-style inline text HUD, placed near the top and keyboard-safe.
        val editingNode = state.nodes.find { it.id == state.editingTextNodeId }
        if (editingNode != null) {
            BackHandler { onStartTextEdit(null) }
            val editorFocus = remember(editingNode.id) { FocusRequester() }
            LaunchedEffect(editingNode.id) {
                runCatching { editorFocus.requestFocus() }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(top = 118.dp, start = 16.dp, end = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (editingNode.type == NodeType.CARD) "Edit Card Title" else "Edit Text",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    onStartTextEdit(null)
                                    onOpenEditSheet()
                                },
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Fonts & Style", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onStartTextEdit(null) },
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Done", fontSize = 11.sp)
                            }
                        }
                        BasicTextField(
                            value = editingNode.text.orEmpty(),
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
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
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
            fill = FillValue("transparent"), strokeHex = state.activeColorHex, strokeWidth = 3f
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
            cornerRadius = state.tokens.radius,
            tokenBound = true,
            kitId = "kit-card",
            cardEyebrow = "INK STUDIO",
            cardTitle = "New Surface",
            cardSubtitle = "Token-bound card ready to customize",
            cardAction = "Inspect ->"
        )
        ToolId.TEXT -> SceneNode(
            VectorMath.uid("txt"), "Text", NodeType.TEXT, x, y, max(140f, w), max(38f, h),
            fill = FillValue(state.tokens.surfaceHex),
            text = "Double-tap to edit",
            fontSize = 22f
        )
        else -> null
    }
}

@Composable
private fun UriImageLayer(
    uriString: String,
    fit: String = "fill",
    alpha: Float = 1f,
    blendMode: BlendMode = BlendMode.SrcOver,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(initialValue = null, uriString) {
        value = withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } catch (_: Throwable) {
                null
            }
        }
    }
    if (bmp != null) {
        val image = bmp!!
        Canvas(modifier = modifier) {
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
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("IMG", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
