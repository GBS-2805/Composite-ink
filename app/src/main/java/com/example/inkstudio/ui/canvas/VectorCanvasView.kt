package com.example.inkstudio.ui.canvas

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.studio.EditableBlockRenderer
import com.example.inkstudio.ui.theme.StudioColors
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class DragMode {
    NONE,
    PAN,
    MOVE_NODE,
    RESIZE_NODE,
    ROTATE_NODE,
    POLYGON_SIDES,
    ANCHOR_POINT,
    ANCHOR_IN,
    ANCHOR_OUT,
    MARQUEE,
    DRAW_SHAPE,
    PEN_PULL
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
    onCommitTextEdit: (String, String) -> Unit,
    onAppendPenAnchor: (PathAnchor) -> Unit,
    onUpdateLastPenAnchor: ((PathAnchor) -> PathAnchor) -> Unit,
    onCommitPenDraft: (Boolean) -> Unit,
    onCancelPenDraft: () -> Unit,
    onSampleColor: (SceneNode) -> Unit,
    onZoomFitOrSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val worldScale = density.density
    val latestState by rememberUpdatedState(state)
    var fittedBoardId by remember { mutableStateOf("") }

    var marqueeRect by remember { mutableStateOf<Rect?>(null) }
    var draftShapeRect by remember { mutableStateOf<Rect?>(null) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    fun screenToWorld(screen: Offset, vp: CanvasViewport): Offset {
        val scale = vp.zoom * worldScale
        val sx = (screen.x - vp.panX) / scale
        val sy = (screen.y - vp.panY) / scale
        if (abs(vp.rotation) < 0.01f) return Offset(sx, sy)
        val rad = -VectorMath.degToRad(vp.rotation)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return Offset(sx * c - sy * s, sx * s + sy * c)
    }

    fun worldToScreen(world: Offset, vp: CanvasViewport): Offset {
        val rx: Float
        val ry: Float
        if (abs(vp.rotation) < 0.01f) {
            rx = world.x; ry = world.y
        } else {
            val rad = VectorMath.degToRad(vp.rotation)
            val c = cos(rad).toFloat()
            val s = sin(rad).toFloat()
            rx = world.x * c - world.y * s
            ry = world.x * s + world.y * c
        }
        val scale = vp.zoom * worldScale
        return Offset(rx * scale + vp.panX, ry * scale + vp.panY)
    }

    fun hitNode(nodes: List<SceneNode>, worldPt: Offset): SceneNode? {
        for (i in nodes.indices.reversed()) {
            val n = nodes[i]
            if (!n.visible || n.locked) continue
            val local = VectorMath.worldToLocal(n, worldPt)
            if (local.x in -8f..(n.width + 8f) && local.y in -8f..(n.height + 8f)) {
                return n
            }
        }
        return null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val renderScale = state.viewport.zoom * worldScale
        LaunchedEffect(state.activeArtboardId, constraints.maxWidth, constraints.maxHeight) {
            if (fittedBoardId == state.activeArtboardId || constraints.maxWidth <= 0 || constraints.maxHeight <= 0) {
                return@LaunchedEffect
            }
            val board = state.artboard
            // Mockup editor.html: a 240 x 520 dp portrait paper at top 112, centred.
            val frameW = with(density) { 240.dp.toPx() }
            val frameH = with(density) { 520.dp.toPx() }
            val top = with(density) { 112.dp.toPx() }
            val left = (constraints.maxWidth - frameW) / 2f
            val zoom = min(
                frameW / (board.width * worldScale),
                frameH / (board.height * worldScale)
            ).coerceIn(0.1f, 2.5f)
            val panX = left + (frameW - board.width * worldScale * zoom) / 2f - board.x * worldScale * zoom
            val panY = top + (frameH - board.height * worldScale * zoom) / 2f - board.y * worldScale * zoom
            onViewportChange(CanvasViewport(panX = panX, panY = panY, zoom = zoom, rotation = 0f))
            fittedBoardId = state.activeArtboardId
        }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("vector_canvas")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val downTime = System.currentTimeMillis()
                        val isDoubleTap = (downTime - lastTapTime) < 280L &&
                            hypot(firstDown.position.x - lastTapPos.x, firstDown.position.y - lastTapPos.y) < 36f
                        lastTapTime = downTime
                        lastTapPos = firstDown.position

                        val st0 = latestState
                        val vp0 = st0.viewport
                        val world0 = screenToWorld(firstDown.position, vp0)
                        var dragMode = DragMode.NONE
                        var activeNodeId: String? = null
                        var activeAnchorIdx = -1
                        var resizeCornerIdx = -1
                        var initialNodeSnapshot: SceneNode? = null
                        var initialNodesMap: Map<String, SceneNode> = emptyMap()
                        var recordedDragHistory = false
                        var moved = false

                        val primarySel = st0.nodes.find { it.id == st0.selectedIds.firstOrNull() }

                        when (st0.activeTool) {
                            ToolId.HAND -> dragMode = DragMode.PAN
                            ToolId.EYEDROPPER -> {
                                hitNode(st0.nodes, world0)?.let { onSampleColor(it) }
                                dragMode = DragMode.NONE
                            }
                            ToolId.PEN, ToolId.CURVATURE_PEN -> {
                                val firstDraft = st0.penDraftAnchors.firstOrNull()
                                if (firstDraft != null && st0.penDraftAnchors.size >= 3 &&
                                    hypot(world0.x - firstDraft.x, world0.y - firstDraft.y) < 18f / vp0.zoom
                                ) {
                                    onCommitPenDraft(true)
                                    dragMode = DragMode.NONE
                                } else {
                                    onAppendPenAnchor(PathAnchor(VectorMath.uid("p"), world0.x, world0.y, world0.x, world0.y, world0.x, world0.y, AnchorMode.CORNER))
                                    dragMode = DragMode.PEN_PULL
                                }
                            }
                            ToolId.DIRECT_SELECT -> {
                                if (primarySel != null) {
                                    val (anchors, closed) = VectorMath.nodeToAnchors(primarySel)
                                    val local = VectorMath.worldToLocal(primarySel, world0)
                                    val tol = 18f / vp0.zoom
                                    for (i in anchors.indices) {
                                        val a = anchors[i]
                                        if (hypot(local.x - a.inX, local.y - a.inY) < tol) {
                                            dragMode = DragMode.ANCHOR_IN; activeAnchorIdx = i; break
                                        }
                                        if (hypot(local.x - a.outX, local.y - a.outY) < tol) {
                                            dragMode = DragMode.ANCHOR_OUT; activeAnchorIdx = i; break
                                        }
                                        if (hypot(local.x - a.x, local.y - a.y) < tol) {
                                            if (isDoubleTap) {
                                                val toggled = VectorMath.toggleAnchorCornerSmooth(anchors, i, closed)
                                                onMutateNodes(true) { list ->
                                                    list.map { if (it.id == primarySel.id) it.copy(anchors = toggled, anchorsModified = true, type = NodeType.PATH) else it }
                                                }
                                            } else {
                                                dragMode = DragMode.ANCHOR_POINT; activeAnchorIdx = i
                                            }
                                            break
                                        }
                                    }
                                    if (dragMode == DragMode.NONE) {
                                        for (i in anchors.indices) {
                                            if (!closed && i == anchors.lastIndex) break
                                            val a = anchors[i]
                                            val b = anchors[(i + 1) % anchors.size]
                                            val mx = (a.x + b.x) / 2f
                                            val my = (a.y + b.y) / 2f
                                            if (hypot(local.x - mx, local.y - my) < tol) {
                                                val inserted = VectorMath.insertAnchorAtSegment(anchors, i, closed)
                                                onMutateNodes(true) { list ->
                                                    list.map { if (it.id == primarySel.id) it.copy(anchors = inserted, anchorsModified = true, type = NodeType.PATH) else it }
                                                }
                                                dragMode = DragMode.ANCHOR_POINT
                                                activeAnchorIdx = i + 1
                                                break
                                            }
                                        }
                                    }
                                    activeNodeId = primarySel.id
                                    if (dragMode == DragMode.NONE) {
                                        hitNode(st0.nodes, world0)?.let { hit ->
                                            onSelectNodes(listOf(hit.id))
                                        } ?: onSelectNodes(emptyList())
                                    }
                                } else {
                                    hitNode(st0.nodes, world0)?.let { hit -> onSelectNodes(listOf(hit.id)) }
                                }
                            }
                            ToolId.SELECT -> {
                                if (primarySel != null && !primarySel.locked) {
                                    val local = VectorMath.worldToLocal(primarySel, world0)
                                    val tol = 18f / vp0.zoom
                                    val rotHandle = Offset(primarySel.width / 2f, -26f / vp0.zoom)
                                    val corners = listOf(
                                        Offset(0f, 0f),
                                        Offset(primarySel.width, 0f),
                                        Offset(primarySel.width, primarySel.height),
                                        Offset(0f, primarySel.height)
                                    )
                                    val polyHandle = VectorMath.getPolygonSidesHandleLocal(primarySel)
                                    when {
                                        hypot(local.x - rotHandle.x, local.y - rotHandle.y) < tol -> {
                                            dragMode = DragMode.ROTATE_NODE
                                            activeNodeId = primarySel.id
                                            initialNodeSnapshot = primarySel
                                        }
                                        primarySel.type == NodeType.POLYGON && hypot(local.x - polyHandle.x, local.y - polyHandle.y) < tol -> {
                                            dragMode = DragMode.POLYGON_SIDES
                                            activeNodeId = primarySel.id
                                            initialNodeSnapshot = primarySel
                                        }
                                        else -> {
                                            val cIdx = corners.indexOfFirst { hypot(local.x - it.x, local.y - it.y) < tol }
                                            if (cIdx != -1) {
                                                dragMode = DragMode.RESIZE_NODE
                                                resizeCornerIdx = cIdx
                                                activeNodeId = primarySel.id
                                                initialNodeSnapshot = primarySel
                                            }
                                        }
                                    }
                                }

                                if (dragMode == DragMode.NONE) {
                                    val activeNodes = st0.nodes.filter { it.artboardId == st0.activeArtboardId || it.artboardId.isBlank() }
                                    val hit = hitNode(activeNodes, world0)
                                    if (hit != null) {
                                        if (isDoubleTap && hit.type == NodeType.TEXT) {
                                            onSelectNodes(listOf(hit.id))
                                            onStartTextEdit(hit.id)
                                        } else {
                                            val groupIds = hit.groupId?.let { gid ->
                                                st0.nodes.filter { it.groupId == gid }.map { it.id }
                                            } ?: emptyList()
                                            val nextSel = when {
                                                groupIds.isNotEmpty() -> groupIds
                                                hit.id in st0.selectedIds -> st0.selectedIds
                                                else -> listOf(hit.id)
                                            }
                                            onSelectNodes(nextSel)
                                            dragMode = DragMode.MOVE_NODE
                                            initialNodesMap = st0.nodes.filter { it.id in nextSel }.associateBy { it.id }
                                        }
                                    } else {
                                        if (isDoubleTap) {
                                            onZoomFitOrSelection()
                                        } else {
                                            onSelectNodes(emptyList())
                                            dragMode = DragMode.MARQUEE
                                        }
                                    }
                                }
                            }
                            else -> {
                                dragMode = DragMode.DRAW_SHAPE
                                draftShapeRect = Rect(world0, world0)
                            }
                        }

                        var totalPan = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break

                            if (pressed.size >= 2) {
                                // Two-finger transform (pan + pinch zoom + twist rotate)
                                marqueeRect = null
                                draftShapeRect = null
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val rotChange = event.calculateRotation()
                                val centroid = event.calculateCentroid(useCurrent = false)
                                val curVp = latestState.viewport
                                val nextZoom = VectorMath.clamp(curVp.zoom * zoomChange, 0.25f, 5f)
                                val ratio = nextZoom / curVp.zoom
                                val nextPanX = centroid.x - (centroid.x - curVp.panX) * ratio + panChange.x
                                val nextPanY = centroid.y - (centroid.y - curVp.panY) * ratio + panChange.y
                                onViewportChange(
                                    curVp.copy(
                                        panX = nextPanX,
                                        panY = nextPanY,
                                        zoom = nextZoom,
                                        rotation = curVp.rotation + rotChange
                                    )
                                )
                                pressed.forEach { it.consume() }
                                continue
                            }

                            val ch = pressed.first()
                            val deltaScreen = ch.position - ch.previousPosition
                            if (hypot(deltaScreen.x, deltaScreen.y) > 0.5f) moved = true
                            totalPan += deltaScreen
                            val curSt = latestState
                            val curVp = curSt.viewport
                            val curWorld = screenToWorld(ch.position, curVp)

                            when (dragMode) {
                                DragMode.PAN -> {
                                    onViewportChange(curVp.copy(panX = curVp.panX + deltaScreen.x, panY = curVp.panY + deltaScreen.y))
                                }
                                DragMode.MOVE_NODE -> {
                                    val deltaWorld = totalPan / curVp.zoom
                                    val leadInit = initialNodesMap.values.firstOrNull()
                                    if (leadInit != null) {
                                        val others = curSt.nodes.filter { (it.artboardId == curSt.activeArtboardId || it.artboardId.isBlank()) && it.id !in initialNodesMap.keys }
                                        val snap = VectorMath.computeSnap(
                                            targetX = leadInit.x + deltaWorld.x,
                                            targetY = leadInit.y + deltaWorld.y,
                                            targetW = leadInit.width,
                                            targetH = leadInit.height,
                                            otherNodes = others,
                                            artboard = curSt.artboard,
                                            tool = curSt.activeTool,
                                            snapToGrid = curSt.snapToGrid,
                                            snapToPixel = curSt.snapToPixel,
                                            smartGuides = curSt.smartGuidesEnabled
                                        )
                                        onLiveGuides(snap.guides)
                                        val dx = snap.x - leadInit.x
                                        val dy = snap.y - leadInit.y
                                        val rec = !recordedDragHistory
                                        recordedDragHistory = true
                                        onMutateNodes(rec) { list ->
                                            list.map { n ->
                                                val init = initialNodesMap[n.id] ?: return@map n
                                                n.copy(x = init.x + dx, y = init.y + dy)
                                            }
                                        }
                                    }
                                }
                                DragMode.RESIZE_NODE -> {
                                    val init = initialNodeSnapshot
                                    val nid = activeNodeId
                                    if (init != null && nid != null) {
                                        val dw = (curWorld.x - world0.x)
                                        val dh = (curWorld.y - world0.y)
                                        var nx = init.x; var ny = init.y; var nw = init.width; var nh = init.height
                                        when (resizeCornerIdx) {
                                            0 -> { nx = min(init.x + init.width - 16f, init.x + dw); ny = min(init.y + init.height - 16f, init.y + dh); nw = init.width - (nx - init.x); nh = init.height - (ny - init.y) }
                                            1 -> { nw = max(16f, init.width + dw); ny = min(init.y + init.height - 16f, init.y + dh); nh = init.height - (ny - init.y) }
                                            2 -> { nw = max(16f, init.width + dw); nh = max(16f, init.height + dh) }
                                            3 -> { nx = min(init.x + init.width - 16f, init.x + dw); nw = init.width - (nx - init.x); nh = max(16f, init.height + dh) }
                                        }
                                        val rec = !recordedDragHistory; recordedDragHistory = true
                                        onMutateNodes(rec) { list -> list.map { if (it.id == nid) it.copy(x = nx, y = ny, width = nw, height = nh) else it } }
                                    }
                                }
                                DragMode.ROTATE_NODE -> {
                                    val init = initialNodeSnapshot
                                    val nid = activeNodeId
                                    if (init != null && nid != null) {
                                        val cx = init.x + init.width / 2f
                                        val cy = init.y + init.height / 2f
                                        val deg = Math.toDegrees(atan2((curWorld.y - cy).toDouble(), (curWorld.x - cx).toDouble())).toFloat() + 90f
                                        val snapped = VectorMath.snapAngle15(deg)
                                        val rec = !recordedDragHistory; recordedDragHistory = true
                                        onMutateNodes(rec) { list -> list.map { if (it.id == nid) it.copy(rotation = snapped) else it } }
                                    }
                                }
                                DragMode.POLYGON_SIDES -> {
                                    val nid = activeNodeId
                                    if (nid != null) {
                                        val delta = ((curWorld.x - world0.x) / 14f).roundToInt()
                                        val nextSides = ((initialNodeSnapshot?.sides ?: 6) + delta).coerceIn(3, 16)
                                        val rec = !recordedDragHistory; recordedDragHistory = true
                                        onMutateNodes(rec) { list -> list.map { if (it.id == nid) it.copy(sides = nextSides) else it } }
                                    }
                                }
                                DragMode.ANCHOR_POINT, DragMode.ANCHOR_IN, DragMode.ANCHOR_OUT -> {
                                    val nid = activeNodeId
                                    if (nid != null && activeAnchorIdx >= 0) {
                                        val rec = !recordedDragHistory; recordedDragHistory = true
                                        onMutateNodes(rec) { list ->
                                            list.map { node ->
                                                if (node.id != nid) node
                                                else {
                                                    val (anchors, _) = VectorMath.nodeToAnchors(node)
                                                    val local = VectorMath.worldToLocal(node, curWorld)
                                                    val updated = anchors.mapIndexed { idx, a ->
                                                        if (idx != activeAnchorIdx) a
                                                        else when (dragMode) {
                                                            DragMode.ANCHOR_POINT -> {
                                                                val dx = local.x - a.x; val dy = local.y - a.y
                                                                a.copy(x = local.x, y = local.y, inX = a.inX + dx, inY = a.inY + dy, outX = a.outX + dx, outY = a.outY + dy)
                                                            }
                                                            DragMode.ANCHOR_IN -> a.copy(inX = local.x, inY = local.y, mode = AnchorMode.SMOOTH)
                                                            else -> a.copy(outX = local.x, outY = local.y, mode = AnchorMode.SMOOTH)
                                                        }
                                                    }
                                                    node.copy(anchors = updated, anchorsModified = true, type = NodeType.PATH)
                                                }
                                            }
                                        }
                                    }
                                }
                                DragMode.PEN_PULL -> {
                                    onUpdateLastPenAnchor { a ->
                                        val dx = curWorld.x - a.x; val dy = curWorld.y - a.y
                                        a.copy(outX = a.x + dx, outY = a.y + dy, inX = a.x - dx, inY = a.y - dy, mode = AnchorMode.SYMMETRIC)
                                    }
                                }
                                DragMode.MARQUEE -> {
                                    marqueeRect = Rect(
                                        min(world0.x, curWorld.x),
                                        min(world0.y, curWorld.y),
                                        max(world0.x, curWorld.x),
                                        max(world0.y, curWorld.y)
                                    )
                                }
                                DragMode.DRAW_SHAPE -> {
                                    draftShapeRect = Rect(
                                        min(world0.x, curWorld.x),
                                        min(world0.y, curWorld.y),
                                        max(world0.x, curWorld.x),
                                        max(world0.y, curWorld.y)
                                    )
                                }
                                DragMode.NONE -> Unit
                            }
                            ch.consume()
                        }

                        // On Pointer Release
                        onLiveGuides(emptyList())
                        if (dragMode == DragMode.MARQUEE && marqueeRect != null) {
                            val r = marqueeRect!!
                            val hits = latestState.nodes.filter { n ->
                                (n.artboardId == latestState.activeArtboardId || n.artboardId.isBlank()) &&
                                    n.visible && !n.locked && n.x < r.right && n.x + n.width > r.left && n.y < r.bottom && n.y + n.height > r.top
                            }.map { it.id }
                            onSelectNodes(hits)
                            marqueeRect = null
                        }
                        if (dragMode == DragMode.DRAW_SHAPE) {
                            val r = draftShapeRect
                            draftShapeRect = null
                            val w = if (r != null && moved && r.width > 16f) r.width else 120f
                            val h = if (r != null && moved && r.height > 16f) r.height else if (latestState.activeTool == ToolId.TEXT) 36f else 92f
                            val sx = if (r != null && moved && r.width > 16f) r.left else world0.x - w / 2f
                            val sy = if (r != null && moved && r.height > 16f) r.top else world0.y - h / 2f
                            createShapeNode(latestState, sx, sy, w, h)?.let { node ->
                                onAddNode(node)
                                if (node.type == NodeType.TEXT) onStartTextEdit(node.id)
                            }
                        }
                        if ((dragMode == DragMode.ANCHOR_POINT || dragMode == DragMode.ANCHOR_IN || dragMode == DragMode.ANCHOR_OUT) && activeNodeId != null) {
                            onMutateNodes(false) { list ->
                                list.map { if (it.id == activeNodeId) VectorMath.normalizeNodeFromAnchors(it) else it }
                            }
                        }
                    }
                }
        ) {
            with(CanvasRenderer) {
                drawInfiniteGrid(state.gridMode, state.viewport.copy(zoom = renderScale), state.themeDark)
                val activeFrame = state.artboard
                val frameWWorld = (240.dp.toPx()) / renderScale
                val frameHWorld = (520.dp.toPx()) / renderScale
                val frameX = activeFrame.x + activeFrame.width / 2f - frameWWorld / 2f
                val frameY = activeFrame.y + activeFrame.height / 2f - frameHWorld / 2f
                val paper = Color(0xFFF3EFE6)
                val amber = if (state.themeDark) Color(0xFFFF6A2B) else Color(0xFFE75911)
                val frameRadius = (26.dp.toPx()) / renderScale
                withTransform({
                    translate(left = state.viewport.panX, top = state.viewport.panY)
                    scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                    rotate(degrees = state.viewport.rotation, pivot = Offset(state.artboard.width / 2f, state.artboard.height / 2f))
                }) {
                    // The mockup keeps the board on cream paper in both themes.
                    drawRoundRect(
                        color = paper,
                        topLeft = Offset(frameX, frameY),
                        size = Size(frameWWorld, frameHWorld),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(frameRadius, frameRadius)
                    )
                    state.artboards.forEach { board ->
                        if (board.id != state.activeArtboardId) {
                            drawArtboard(
                                artboard = board,
                                themeDark = state.themeDark,
                                textMeasurer = textMeasurer,
                                fontScale = worldScale,
                                showLabel = false
                            )
                        }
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
                                    val eval = MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx)
                                    drawSceneNode(node, eval, textMeasurer, state.themeDark, worldScale)
                                }
                            }
                        }
                    }
                    // Mockup orange outline 3 dp outside the paper, with four 7 dp corner handles.
                    val outlinePad = (3.dp.toPx()) / renderScale
                    drawRoundRect(
                        color = amber,
                        topLeft = Offset(frameX - outlinePad, frameY - outlinePad),
                        size = Size(frameWWorld + outlinePad * 2f, frameHWorld + outlinePad * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(frameRadius + outlinePad, frameRadius + outlinePad),
                        style = Stroke(width = (1.dp.toPx()) / renderScale)
                    )
                    val handleSize = (7.dp.toPx()) / renderScale
                    val handleHalf = handleSize / 2f
                    val handleCorners = listOf(
                        Offset(frameX, frameY),
                        Offset(frameX + frameWWorld, frameY),
                        Offset(frameX, frameY + frameHWorld),
                        Offset(frameX + frameWWorld, frameY + frameHWorld)
                    )
                    val handleFill = if (state.themeDark) Color(0xFF0A0A0C) else Color(0xFFEFECE4)
                    handleCorners.forEach { corner ->
                        val topLeft = Offset(corner.x - handleHalf, corner.y - handleHalf)
                        drawRoundRect(
                            color = handleFill,
                            topLeft = topLeft,
                            size = Size(handleSize, handleSize),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx() / renderScale, 2.dp.toPx() / renderScale)
                        )
                        drawRoundRect(
                            color = amber,
                            topLeft = topLeft,
                            size = Size(handleSize, handleSize),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx() / renderScale, 2.dp.toPx() / renderScale),
                            style = Stroke(width = (1.6.dp.toPx()) / renderScale)
                        )
                    }
                    drawSmartGuides(state.liveGuides, renderScale, textMeasurer, worldScale)
                    drawPenDraftOverlay(state.penDraftAnchors, renderScale)

                    marqueeRect?.let { r ->
                        drawRect(StudioColors.ThermalCyan.copy(alpha = 0.14f), Offset(r.left, r.top), Size(r.width, r.height))
                        drawRect(StudioColors.ThermalCyan, Offset(r.left, r.top), Size(r.width, r.height), style = Stroke(1.5f / renderScale))
                    }
                    draftShapeRect?.let { r ->
                        drawRect(parseHexColor(state.activeColorHex).copy(alpha = 0.25f), Offset(r.left, r.top), Size(r.width, r.height))
                        drawRect(amber, Offset(r.left, r.top), Size(r.width, r.height), style = Stroke(1.8f / renderScale))
                    }
                }
            }
        }

        // Compose overlay for IMAGE & COMPONENT layers, clipped to the owning artboard.
        state.artboards.forEach { board ->
            val boardTopLeft = worldToScreen(Offset(board.x, board.y), state.viewport)
            val boardWidthDp = with(density) { (board.width * renderScale).toDp() }
            val boardHeightDp = with(density) { (board.height * renderScale).toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(boardTopLeft.x.roundToInt(), boardTopLeft.y.roundToInt()) }
                    .size(boardWidthDp, boardHeightDp)
                    .clipToBounds()
            ) {
                state.nodes.forEachIndexed { idx, node ->
                    if (!node.visible) return@forEachIndexed
                    if (node.type != NodeType.COMPONENT && node.type != NodeType.IMAGE) return@forEachIndexed
                    val owner = node.artboardId.ifBlank { state.activeArtboardId }
                    if (owner != board.id) return@forEachIndexed
                    val eval = MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx)
                    val screenTopLeft = worldToScreen(Offset(eval.x, eval.y), state.viewport)
                    val relative = screenTopLeft - boardTopLeft
                    val widthDp = with(density) { (node.width * renderScale * eval.scaleX).toDp() }
                    val heightDp = with(density) { (node.height * renderScale * eval.scaleY).toDp() }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(relative.x.roundToInt(), relative.y.roundToInt()) }
                            .size(widthDp, heightDp)
                            .graphicsLayer { rotationZ = eval.rotation }
                            .clip(RoundedCornerShape((node.cornerRadius * state.viewport.zoom).dp))
                    ) {
                        if (node.type == NodeType.COMPONENT && node.blockStyle != null) {
                            val catItem = state.catalogueItems.find { it.id == node.blockItemId }
                            // Lay the block out at its design size, then scale the whole
                            // layer with the canvas. Sizing the box alone clips every
                            // family whose content is taller than the zoomed frame.
                            EditableBlockRenderer(
                                item = catItem,
                                style = node.blockStyle,
                                interactive = false,
                                modifier = Modifier
                                    .requiredSize(node.width.dp, node.height.dp)
                                    .graphicsLayer {
                                        scaleX = state.viewport.zoom * eval.scaleX
                                        scaleY = state.viewport.zoom * eval.scaleY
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
                }
            }
        }

        // Selection chrome sits above the image/component overlays so image handles stay visible.
        Canvas(modifier = Modifier.fillMaxSize()) {
            with(CanvasRenderer) {
                withTransform({
                    translate(left = state.viewport.panX, top = state.viewport.panY)
                    scale(scaleX = renderScale, scaleY = renderScale, pivot = Offset.Zero)
                    rotate(degrees = state.viewport.rotation, pivot = Offset(state.artboard.width / 2f, state.artboard.height / 2f))
                }) {
                    state.nodes.forEachIndexed { idx, node ->
                        if (node.id in state.selectedIds) {
                            val eval = MotionEngine.evaluateNodeAtTime(node, state.motion.currentTimeMs, idx)
                            drawSelectionAndHandles(node, eval, state.activeTool, renderScale)
                        }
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
                    OutlinedButton(onClick = onCancelPenDraft, modifier = Modifier.height(48.dp)) { Text("Cancel", fontSize = 11.sp) }
                    if (state.penDraftAnchors.size >= 2) {
                        OutlinedButton(onClick = { onCommitPenDraft(false) }, modifier = Modifier.height(48.dp)) { Text("Open", fontSize = 11.sp) }
                    }
                    if (state.penDraftAnchors.size >= 3) {
                        Button(onClick = { onCommitPenDraft(true) }, modifier = Modifier.height(48.dp)) { Text("Close Path", fontSize = 11.sp) }
                    }
                }
            }
        }

        // IME-safe inline Text editor overlay
        val editingNode = state.nodes.find { it.id == state.editingTextNodeId }
        if (editingNode != null) {
            BackHandler { onStartTextEdit(null) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .imePadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    BasicTextField(
                        value = editingNode.text.orEmpty(),
                        onValueChange = { onCommitTextEdit(editingNode.id, it) },
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .testTag("inline_text_editor")
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

private fun createShapeNode(state: StudioUiState, x: Float, y: Float, w: Float, h: Float): SceneNode? {
    val fill = FillValue(state.activeColorHex)
    return when (state.activeTool) {
        ToolId.RECT -> SceneNode(VectorMath.uid("rect"), "Rectangle", NodeType.RECT, x, y, w, h, fill = fill, cornerRadius = state.tokens.radius)
        ToolId.ELLIPSE -> SceneNode(VectorMath.uid("ell"), "Ellipse", NodeType.ELLIPSE, x, y, w, h, fill = fill)
        ToolId.LINE -> SceneNode(VectorMath.uid("line"), "Line", NodeType.LINE, x, y, w, 12f, fill = FillValue("transparent"), strokeHex = state.activeColorHex, strokeWidth = 3f)
        ToolId.POLYGON -> SceneNode(VectorMath.uid("poly"), "Polygon", NodeType.POLYGON, x, y, w, h, fill = fill, sides = state.polygonSides)
        ToolId.STAR -> SceneNode(VectorMath.uid("star"), "Star", NodeType.STAR, x, y, w, h, fill = fill, pointsCount = 5, innerRadius = 0.45f)
        ToolId.BLOB -> SceneNode(VectorMath.uid("blob"), "Blob", NodeType.BLOB, x, y, w, h, fill = fill, anchors = VectorMath.generateBlobAnchors(w, h, 7), closed = true)
        ToolId.CARD -> SceneNode(
            VectorMath.uid("card"), "Token Card", NodeType.CARD, x, y, max(180f, w), max(120f, h),
            fill = FillValue(state.tokens.surfaceHex), cornerRadius = state.tokens.radius, tokenBound = true, kitId = "kit-card",
            cardEyebrow = "INK STUDIO", cardTitle = "New Surface", cardSubtitle = "Token-bound card ready to customize", cardAction = "Inspect ->"
        )
        ToolId.TEXT -> SceneNode(VectorMath.uid("txt"), "Text", NodeType.TEXT, x, y, max(140f, w), 38f, fill = FillValue(state.tokens.surfaceHex), text = "Tap twice to edit", fontSize = 22f)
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
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text("IMG", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
