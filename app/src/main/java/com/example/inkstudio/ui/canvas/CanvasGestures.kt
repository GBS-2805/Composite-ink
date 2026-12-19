package com.example.inkstudio.ui.canvas

import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SmartGuide
import com.example.inkstudio.model.ToolId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** A point in screen dp or world dp. World units are the artboard units. */
data class CanvasPoint(val x: Float, val y: Float)

/** A rectangle in world units. */
data class CanvasRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    companion object {
        fun fromPoints(a: CanvasPoint, b: CanvasPoint) = CanvasRect(
            left = min(a.x, b.x),
            top = min(a.y, b.y),
            right = max(a.x, b.x),
            bottom = max(a.y, b.y)
        )
    }
}

/**
 * Viewport helpers ported from src/ink/App.tsx (handleZoomToFit and
 * handleZoomToSelection) and src/ink/components/VectorCanvas.tsx.
 *
 * The viewport is centre based, like the web editor:
 * screen = canvas centre + pan + (world - artboard centre) * zoom.
 * All viewport values are in screen dp, so they do not depend on device density.
 */
object CanvasViewportMath {
    const val MIN_ZOOM = 0.25f
    const val MAX_ZOOM = 4f

    fun clampZoom(zoom: Float): Float = VectorMath.clamp(zoom, MIN_ZOOM, MAX_ZOOM)

    fun fitBoard(canvasWidth: Float, canvasHeight: Float, artboard: Artboard): CanvasViewport {
        val vw = max(1f, canvasWidth)
        val vh = canvasHeight - 120f
        // Fit the whole device (bezel, buttons, laptop deck), not just the screen.
        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)
        val m = frame?.let { DeviceFrames.margins(it) }
        val frameW = artboard.width + (m?.left ?: 0f) + (m?.right ?: 0f)
        val frameH = artboard.height + (m?.top ?: 0f) + (m?.bottom ?: 0f)
        // Low floor so wide laptop mockups still fit whole on a phone-width canvas.
        val fitZoom = VectorMath.clamp(
            min(
                (vw - 24f) / max(1f, frameW),
                (vh - 40f) / max(1f, frameH)
            ),
            0.15f,
            2.2f
        )
        return CanvasViewport(
            panX = if (m != null) -((m.right - m.left) / 2f) * fitZoom else 0f,
            panY = if (m != null) -((m.bottom - m.top) / 2f) * fitZoom else 0f,
            zoom = fitZoom,
            rotation = 0f
        )
    }

    fun zoomToSelection(
        canvasWidth: Float,
        canvasHeight: Float,
        artboard: Artboard,
        nodes: List<SceneNode>,
        selectedIds: List<String>
    ): CanvasViewport {
        val selected = nodes.filter { it.id in selectedIds }
        if (selected.isEmpty()) return fitBoard(canvasWidth, canvasHeight, artboard)

        val minX = selected.minOf { it.x }
        val minY = selected.minOf { it.y }
        val maxX = selected.maxOf { it.x + it.width }
        val maxY = selected.maxOf { it.y + it.height }
        val bw = max(40f, maxX - minX)
        val bh = max(40f, maxY - minY)
        val cx = (minX + maxX) / 2f - (artboard.x + artboard.width / 2f)
        val cy = (minY + maxY) / 2f - (artboard.y + artboard.height / 2f)
        val targetZoom = VectorMath.clamp(
            min((canvasWidth * 0.65f) / bw, (canvasHeight * 0.55f) / bh),
            0.5f,
            3f
        )
        return CanvasViewport(
            panX = -cx * targetZoom,
            panY = -cy * targetZoom,
            zoom = targetZoom,
            rotation = 0f
        )
    }
}

/** Exact screen-to-world rule from VectorCanvas.tsx. */
fun canvasScreenToWorld(
    screen: CanvasPoint,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float
): CanvasPoint {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val cx = canvasWidth / 2f
    val cy = canvasHeight / 2f
    return CanvasPoint(
        x = (screen.x - cx - viewport.panX) / zoom + artboard.x + artboard.width / 2f,
        y = (screen.y - cy - viewport.panY) / zoom + artboard.y + artboard.height / 2f
    )
}

/** Inverse of [canvasScreenToWorld]. */
fun canvasWorldToScreen(
    world: CanvasPoint,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float
): CanvasPoint {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    return CanvasPoint(
        x = canvasWidth / 2f + viewport.panX + (world.x - (artboard.x + artboard.width / 2f)) * zoom,
        y = canvasHeight / 2f + viewport.panY + (world.y - (artboard.y + artboard.height / 2f)) * zoom
    )
}

/**
 * Screen placement (dp) of the ATOMS pill for a selected live block.
 * Web LKLayer puts the pill 30 dp right of the block's left edge and 30 dp
 * above its top. Native keeps the pill in unclipped screen space and clamps
 * it inside the canvas: below the artboard tag row (CANVAS chip + add chip,
 * which end at `tagTop + 24`), and clear of the canvas edges. For a rotated
 * block the anchor is the top-left of its rotated screen bounding box, so the
 * pill stays off the rotated block body. When the tag guard would push the
 * pill onto a block that sits at the top of the artboard, the pill moves to
 * the right end of the artboard tag row instead (the row sits above the
 * artboard, so no block text is covered). Both the pill overlay and its
 * gesture hit box use this placement. The size is the drawn pill ("ATOMS"
 * text + 9 dp side padding + 1 dp border, 24 dp minimum height).
 */
data class AtomsPillPlacement(val left: Float, val top: Float, val width: Float, val height: Float)

const val ATOMS_PILL_WIDTH_DP = 52f
const val ATOMS_PILL_HEIGHT_DP = 24f

fun atomsPillPlacement(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float
): AtomsPillPlacement {
    // Anchor: top-left of the block's rotated screen bounding box.
    val cx = node.x + node.width / 2f
    val cy = node.y + node.height / 2f
    val rad = VectorMath.degToRad(node.rotation)
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    val hw = node.width / 2f
    val hh = node.height / 2f
    for ((dx, dy) in listOf(-hw to -hh, hw to -hh, hw to hh, -hw to hh)) {
        val p = canvasWorldToScreen(
            CanvasPoint(cx + dx * c - dy * s, cy + dx * s + dy * c),
            viewport,
            artboard,
            canvasWidth,
            canvasHeight
        )
        if (p.x < minX) minX = p.x
        if (p.y < minY) minY = p.y
        if (p.x > maxX) maxX = p.x
        if (p.y > maxY) maxY = p.y
    }
    val boardTop = canvasWorldToScreen(
        CanvasPoint(artboard.x, artboard.y),
        viewport,
        artboard,
        canvasWidth,
        canvasHeight
    )
    // Same tag guard ArtboardTagRow and CanvasTextEditHud use: tags hang 26 dp
    // above the artboard and are pushed below the 74 dp header guard. Stay
    // 10 dp under the tag row so the chip never covers the pill.
    val tagTop = maxOf(boardTop.y - 26f, 74f)
    val minTop = tagTop + 24f + 10f
    val maxLeft = maxOf(8f, canvasWidth - ATOMS_PILL_WIDTH_DP - 8f)
    val maxTop = maxOf(minTop, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f)
    val naturalLeft = minX + 30f
    val naturalTop = minY - 30f
    val left = naturalLeft.coerceIn(8f, maxLeft)
    val top = naturalTop.coerceIn(minTop, maxTop)
    val overlapsBlock = left < maxX && left + ATOMS_PILL_WIDTH_DP > minX &&
        top < maxY && top + ATOMS_PILL_HEIGHT_DP > minY
    // Tag guard pushed the pill onto a top-of-artboard block: put it on the
    // tag row line at the right canvas edge, clear of the block and the chips.
    if (naturalTop < minTop && overlapsBlock) {
        val rowTop = tagTop.coerceIn(0f, maxOf(0f, canvasHeight - ATOMS_PILL_HEIGHT_DP))
        return AtomsPillPlacement(maxLeft, rowTop, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
    }
    return AtomsPillPlacement(left, top, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
}

/** True when a canvas touch at ([x], [y]) dp lands on the ATOMS pill. */
fun atomsPillContains(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    x: Float,
    y: Float
): Boolean {
    val place = atomsPillPlacement(node, viewport, artboard, canvasWidth, canvasHeight)
    return x >= place.left && x <= place.left + place.width &&
        y >= place.top && y <= place.top + place.height
}

data class CanvasGestureContext(
    val canvasWidth: Float,
    val canvasHeight: Float,
    val artboard: Artboard,
    val viewport: CanvasViewport,
    val nodes: List<SceneNode>,
    val selectedIds: List<String>,
    val activeTool: ToolId = ToolId.SELECT,
    val snapToGrid: Boolean = true,
    val snapToPixel: Boolean = false,
    val smartGuidesEnabled: Boolean = true,
    val gridSpacing: Float = 8f,
    val isEditingText: Boolean = false,
    val isPlaying: Boolean = false,
    val penDraftAnchors: List<PathAnchor> = emptyList(),
    val atomModeNodeId: String? = null,
    val blockAtoms: Map<String, List<BlockAtom>> = emptyMap(),
    val blockAtomNatH: Map<String, Float> = emptyMap()
)

sealed class CanvasGestureAction {
    data class SetViewport(val viewport: CanvasViewport) : CanvasGestureAction()
    data class Select(val ids: List<String>) : CanvasGestureAction()
    data class SetNodes(val nodes: List<SceneNode>, val recordHistory: Boolean) : CanvasGestureAction()
    data class SetGuides(val guides: List<SmartGuide>) : CanvasGestureAction()
    data class SetMarquee(val rect: CanvasRect?) : CanvasGestureAction()
    data class SetDraftShape(val rect: CanvasRect?) : CanvasGestureAction()
    data class StartTextEdit(val nodeId: String) : CanvasGestureAction()
    object OpenEditSheet : CanvasGestureAction()
    object ZoomToSelection : CanvasGestureAction()
    data class SampleNode(val nodeId: String) : CanvasGestureAction()
    data class EnterAtomMode(val nodeId: String) : CanvasGestureAction()
    object ExitAtomMode : CanvasGestureAction()
    data class PickAtom(val nodeId: String, val atomId: String) : CanvasGestureAction()
    data class ClearAtomPick(val nodeId: String) : CanvasGestureAction()
    data class AppendPenPoint(val x: Float, val y: Float) : CanvasGestureAction()
    data class UpdatePenPull(val x: Float, val y: Float) : CanvasGestureAction()
    object CommitClosedPenDraft : CanvasGestureAction()
    data class CommitDrawnShape(
        val tool: ToolId,
        val start: CanvasPoint,
        val current: CanvasPoint
    ) : CanvasGestureAction()
    object ReturnToSelect : CanvasGestureAction()
}

enum class CanvasGestureMode {
    NONE,
    PAN,
    MOVE,
    RESIZE,
    ROTATE,
    MARQUEE,
    DRAW,
    PEN,
    ANCHOR,
    HANDLE_IN,
    HANDLE_OUT,
    POLYGON_SIDES
}

/**
 * Plain-Kotlin port of VectorCanvas.tsx pointer handling.
 * No Compose drawing or Android APIs live in this class.
 * Screen input is in screen dp; outputs are [CanvasGestureAction] values.
 */
class CanvasGestureMachine {

    private data class TapRecord(
        var time: Long = -10_000L,
        var x: Float = 0f,
        var y: Float = 0f,
        var nodeId: String? = null
    )

    private data class AnchorTapRecord(
        var idx: Int = -1,
        var time: Long = -10_000L
    )

    private data class MultiTouchStart(
        val dist: Float,
        val midX: Float,
        val midY: Float,
        val viewport: CanvasViewport
    )

    private class Interaction(
        val mode: CanvasGestureMode = CanvasGestureMode.NONE,
        val startScreen: CanvasPoint = CanvasPoint(0f, 0f),
        val startWorld: CanvasPoint = CanvasPoint(0f, 0f),
        val startViewport: CanvasViewport = CanvasViewport(),
        val initialNodes: List<SceneNode> = emptyList(),
        val selection: List<String> = emptyList(),
        val resizeCorner: String? = null,
        val anchorNodeId: String? = null,
        val anchorIdx: Int = -1,
        val polygonBaseSides: Int? = null,
        var moved: Boolean = false,
        var historyRecorded: Boolean = false,
        val fromEmptySelect: Boolean = false,
        val wasSelected: Boolean = false
    )

    private val pointers = LinkedHashMap<Int, CanvasPoint>()
    private var multiTouchStart: MultiTouchStart? = null
    private var interaction = Interaction()
    private var marquee: CanvasRect? = null
    private var draftCurrent: CanvasPoint? = null
    private var lastTap = TapRecord()
    private var lastAnchorTap = AnchorTapRecord()

    val mode: CanvasGestureMode get() = interaction.mode
    val pointerCount: Int get() = pointers.size

    /** Clears transient pointer and interaction state. */
    fun reset() {
        pointers.clear()
        multiTouchStart = null
        interaction = Interaction()
        marquee = null
        draftCurrent = null
        lastTap = TapRecord()
        lastAnchorTap = AnchorTapRecord()
    }

    fun onPointerDown(
        ctx: CanvasGestureContext,
        pointerId: Int,
        x: Float,
        y: Float,
        timeMs: Long,
        shiftKey: Boolean = false,
        middleButton: Boolean = false
    ): List<CanvasGestureAction> {
        val actions = mutableListOf<CanvasGestureAction>()
        if (ctx.isEditingText) return actions

        val p = CanvasPoint(x, y)
        pointers[pointerId] = p

        if (pointers.size == 2) {
            val pts = pointers.values.toList()
            val dist = hypot(pts[1].x - pts[0].x, pts[1].y - pts[0].y)
            val midX = (pts[0].x + pts[1].x) / 2f
            val midY = (pts[0].y + pts[1].y) / 2f
            if (interaction.mode == CanvasGestureMode.MOVE ||
                interaction.mode == CanvasGestureMode.RESIZE ||
                interaction.mode == CanvasGestureMode.ROTATE
            ) {
                actions += CanvasGestureAction.SetNodes(interaction.initialNodes, recordHistory = false)
            }
            multiTouchStart = MultiTouchStart(
                dist = dist,
                midX = midX,
                midY = midY,
                viewport = ctx.viewport.copy(rotation = 0f)
            )
            interaction = Interaction()
            marquee = null
            draftCurrent = null
            actions += CanvasGestureAction.SetMarquee(null)
            actions += CanvasGestureAction.SetDraftShape(null)
            actions += CanvasGestureAction.SetGuides(emptyList())
            return actions
        }
        if (pointers.size > 2) return actions

        val wp = canvasScreenToWorld(p, ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight)

        // Web LKLayer atom mode: hit-test the block's atoms in natural coordinates.
        val atomModeId = ctx.atomModeNodeId
        if (atomModeId != null) {
            val node = ctx.nodes.firstOrNull { it.id == atomModeId }
            if (node == null) {
                actions += CanvasGestureAction.ExitAtomMode
                interaction = Interaction()
                return actions
            }
            val local = worldToLocalUnrotated(node, wp)
            val inside = local.x >= 0f && local.x <= node.width && local.y >= 0f && local.y <= node.height
            interaction = Interaction()
            if (!inside) {
                actions += CanvasGestureAction.ExitAtomMode
                lastTap = TapRecord(time = 0L, x = 0f, y = 0f, nodeId = null)
                return actions
            }
            val ux = local.x / max(1f, node.width) * 520f
            val uy = local.y / max(1f, node.width) * 520f
            val rects = (ctx.blockAtoms[node.id] ?: emptyList()).filter { it.id != "bg" }
            val hits = rects.filter { a ->
                ux >= a.x - 6f && ux <= a.x + a.w + 6f && uy >= a.y - 6f && uy <= a.y + a.h + 6f
            }
            // Painted panel backgrounds (popover/menu panels) are collected
            // after the labels drawn over them. Prefer any non-box atom under
            // the finger so a tap on a label opens text edit, while a tap on
            // empty panel space still picks the box.
            val hitAtom = hits.lastOrNull { it.kind != "box" } ?: hits.lastOrNull()
            if (hitAtom != null) {
                lastTap = TapRecord(time = 0L, x = 0f, y = 0f, nodeId = null)
                actions += CanvasGestureAction.PickAtom(node.id, hitAtom.id)
            } else {
                actions += CanvasGestureAction.ClearAtomPick(node.id)
                val lt = lastTap
                if (lt.nodeId == node.id && timeMs - lt.time < 380L &&
                    hypot(p.x - lt.x, p.y - lt.y) < 32f
                ) {
                    actions += CanvasGestureAction.ExitAtomMode
                    lastTap = TapRecord(time = 0L, x = 0f, y = 0f, nodeId = null)
                } else {
                    lastTap = TapRecord(time = timeMs, x = p.x, y = p.y, nodeId = node.id)
                }
            }
            return actions
        }

        // Web LKLayer ATOMS pill above the selected live block: the Compose pill
        // is hoisted above the canvas chrome and clamped inside the canvas, so
        // the hit box uses the same clamped screen-space placement.
        val singleSel = if (ctx.selectedIds.size == 1) {
            ctx.nodes.firstOrNull { it.id == ctx.selectedIds[0] }
        } else null
        if (singleSel != null && !singleSel.htmlBlockId.isNullOrBlank()) {
            if (atomsPillContains(
                    singleSel,
                    ctx.viewport,
                    ctx.artboard,
                    ctx.canvasWidth,
                    ctx.canvasHeight,
                    p.x,
                    p.y
                )
            ) {
                actions += CanvasGestureAction.Select(listOf(singleSel.id))
                actions += CanvasGestureAction.EnterAtomMode(singleSel.id)
                lastTap = TapRecord(time = 0L, x = 0f, y = 0f, nodeId = null)
                interaction = Interaction()
                return actions
            }
        }

        if (ctx.activeTool == ToolId.EYEDROPPER) {
            hitTestNode(ctx, wp)?.let { actions += CanvasGestureAction.SampleNode(it.id) }
            actions += CanvasGestureAction.ReturnToSelect
            interaction = Interaction()
            return actions
        }

        if (ctx.activeTool == ToolId.HAND || middleButton) {
            interaction = Interaction(
                mode = CanvasGestureMode.PAN,
                startScreen = p,
                startWorld = wp,
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            return actions
        }

        if (ctx.activeTool == ToolId.PEN || ctx.activeTool == ToolId.CURVATURE_PEN) {
            val snap = snapPoint(ctx, wp)
            val sx = snap.x
            val sy = snap.y
            actions += CanvasGestureAction.SetGuides(snap.guides)
            val first = ctx.penDraftAnchors.firstOrNull()
            if (ctx.penDraftAnchors.size >= 3 && first != null &&
                hypot(sx - first.x, sy - first.y) < 14f / safeZoom(ctx.viewport.zoom)
            ) {
                actions += CanvasGestureAction.CommitClosedPenDraft
                actions += CanvasGestureAction.ReturnToSelect
                interaction = Interaction()
                return actions
            }
            actions += CanvasGestureAction.AppendPenPoint(sx, sy)
            interaction = Interaction(
                mode = CanvasGestureMode.PEN,
                startScreen = p,
                startWorld = CanvasPoint(sx, sy),
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            return actions
        }

        if (ctx.activeTool != ToolId.SELECT && ctx.activeTool != ToolId.DIRECT_SELECT) {
            val snap = snapPoint(ctx, wp)
            actions += CanvasGestureAction.SetGuides(snap.guides)
            val snapped = CanvasPoint(snap.x, snap.y)
            draftCurrent = snapped
            actions += CanvasGestureAction.SetDraftShape(CanvasRect.fromPoints(snapped, snapped))
            interaction = Interaction(
                mode = CanvasGestureMode.DRAW,
                startScreen = p,
                startWorld = snapped,
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            return actions
        }

        // Selection handles are rendered above the canvas and win the touch first.
        val singleSelected = if (ctx.selectedIds.size == 1) {
            ctx.nodes.firstOrNull { it.id == ctx.selectedIds[0] }
        } else null
        if (!ctx.isPlaying && singleSelected != null) {
            val zoom = safeZoom(ctx.viewport.zoom)
            val lp = worldToLocalUnrotated(singleSelected, wp)

            if (ctx.activeTool == ToolId.SELECT) {
                val rotHandle = CanvasPoint(singleSelected.width / 2f, -24f / zoom)
                if (hypot(lp.x - rotHandle.x, lp.y - rotHandle.y) < 22f / zoom) {
                    interaction = Interaction(
                        mode = CanvasGestureMode.ROTATE,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = ctx.nodes,
                        selection = ctx.selectedIds,
                        anchorNodeId = singleSelected.id
                    )
                    return actions
                }

                val corners = listOf(
                    "nw" to CanvasPoint(0f, 0f),
                    "ne" to CanvasPoint(singleSelected.width, 0f),
                    "se" to CanvasPoint(singleSelected.width, singleSelected.height),
                    "sw" to CanvasPoint(0f, singleSelected.height)
                )
                val corner = corners.firstOrNull {
                    hypot(lp.x - it.second.x, lp.y - it.second.y) < 22f / zoom
                }
                if (corner != null) {
                    interaction = Interaction(
                        mode = CanvasGestureMode.RESIZE,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = ctx.nodes,
                        selection = ctx.selectedIds,
                        resizeCorner = corner.first,
                        anchorNodeId = singleSelected.id
                    )
                    return actions
                }

                if (singleSelected.type == NodeType.POLYGON && !singleSelected.anchorsModified) {
                    val hp = polygonHandleLocal(singleSelected)
                    if (hypot(lp.x - hp.x, lp.y - hp.y) < 22f / zoom) {
                        interaction = Interaction(
                            mode = CanvasGestureMode.POLYGON_SIDES,
                            startScreen = p,
                            startWorld = wp,
                            startViewport = ctx.viewport,
                            initialNodes = ctx.nodes,
                            selection = ctx.selectedIds,
                            anchorNodeId = singleSelected.id,
                            polygonBaseSides = singleSelected.sides.takeIf { it > 0 } ?: 6
                        )
                        return actions
                    }
                }
            } else if (ctx.activeTool == ToolId.DIRECT_SELECT && isPathEditable(singleSelected.type)) {
                val anchors = singleSelected.anchors?.takeIf { it.isNotEmpty() }
                    ?: VectorMath.nodeToAnchors(singleSelected).first
                val initialAnchorsNodes = ctx.nodes.map { n ->
                    if (n.id == singleSelected.id && n.anchors.isNullOrEmpty()) {
                        n.copy(anchors = anchors)
                    } else n
                }
                val anchorIdx = anchors.indexOfFirst {
                    hypot(lp.x - it.x, lp.y - it.y) < 20f / zoom
                }
                if (anchorIdx >= 0) {
                    if (lastAnchorTap.idx == anchorIdx && timeMs - lastAnchorTap.time < 340L) {
                        lastAnchorTap = AnchorTapRecord()
                        val toggled = VectorMath.toggleAnchorCornerSmooth(
                            anchors,
                            anchorIdx,
                            singleSelected.closed
                        )
                        val nextNodes = ctx.nodes.map { n ->
                            if (n.id == singleSelected.id) {
                                n.copy(anchors = toggled, anchorsModified = true)
                            } else n
                        }
                        actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = true)
                        interaction = Interaction()
                        return actions
                    }
                    lastAnchorTap = AnchorTapRecord(idx = anchorIdx, time = timeMs)
                    interaction = Interaction(
                        mode = CanvasGestureMode.ANCHOR,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = initialAnchorsNodes,
                        selection = ctx.selectedIds,
                        anchorNodeId = singleSelected.id,
                        anchorIdx = anchorIdx
                    )
                    return actions
                }
                val outIdx = anchors.indexOfFirst {
                    hypot(lp.x - it.outX, lp.y - it.outY) < 18f / zoom
                }
                if (outIdx >= 0) {
                    lastAnchorTap = AnchorTapRecord(idx = outIdx, time = timeMs)
                    interaction = Interaction(
                        mode = CanvasGestureMode.HANDLE_OUT,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = initialAnchorsNodes,
                        selection = ctx.selectedIds,
                        anchorNodeId = singleSelected.id,
                        anchorIdx = outIdx
                    )
                    return actions
                }
                val inIdx = anchors.indexOfFirst {
                    hypot(lp.x - it.inX, lp.y - it.inY) < 18f / zoom
                }
                if (inIdx >= 0) {
                    lastAnchorTap = AnchorTapRecord(idx = inIdx, time = timeMs)
                    interaction = Interaction(
                        mode = CanvasGestureMode.HANDLE_IN,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = initialAnchorsNodes,
                        selection = ctx.selectedIds,
                        anchorNodeId = singleSelected.id,
                        anchorIdx = inIdx
                    )
                    return actions
                }
                if (singleSelected.type == NodeType.POLYGON && !singleSelected.anchorsModified) {
                    val hp = polygonHandleLocal(singleSelected)
                    if (hypot(lp.x - hp.x, lp.y - hp.y) < 22f / zoom) {
                        interaction = Interaction(
                            mode = CanvasGestureMode.POLYGON_SIDES,
                            startScreen = p,
                            startWorld = wp,
                            startViewport = ctx.viewport,
                            initialNodes = initialAnchorsNodes,
                            selection = ctx.selectedIds,
                            anchorNodeId = singleSelected.id,
                            polygonBaseSides = singleSelected.sides.takeIf { it > 0 } ?: 6
                        )
                        return actions
                    }
                }
            }
        }

        val hit = hitTestNode(ctx, wp)
        val now = timeMs
        val withinDoubleTap = isWithinDoubleTapWindow(now, p, lastTap)

        if (hit != null) {
            val isHitDoubleTap = withinDoubleTap && lastTap.nodeId == hit.id
            lastTap = TapRecord(time = now, x = p.x, y = p.y, nodeId = hit.id)

            if (isHitDoubleTap) {
                when (hit.type) {
                    NodeType.TEXT -> {
                        actions += CanvasGestureAction.Select(listOf(hit.id))
                        actions += CanvasGestureAction.StartTextEdit(hit.id)
                        interaction = Interaction()
                        return actions
                    }
                    NodeType.CARD -> {
                        actions += CanvasGestureAction.Select(listOf(hit.id))
                        actions += CanvasGestureAction.OpenEditSheet
                        interaction = Interaction()
                        return actions
                    }
                    else -> {
                        if (!hit.htmlBlockId.isNullOrBlank()) {
                            actions += CanvasGestureAction.Select(listOf(hit.id))
                            actions += CanvasGestureAction.EnterAtomMode(hit.id)
                            interaction = Interaction()
                            return actions
                        }
                        if (hit.id !in ctx.selectedIds) {
                            actions += CanvasGestureAction.Select(listOf(hit.id))
                        }
                        actions += CanvasGestureAction.ZoomToSelection
                        interaction = Interaction()
                        return actions
                    }
                }
            }

            val nextSelected: List<String>
            if (shiftKey) {
                nextSelected = if (hit.id in ctx.selectedIds) {
                    ctx.selectedIds.filter { it != hit.id }
                } else {
                    ctx.selectedIds + hit.id
                }
                actions += CanvasGestureAction.Select(nextSelected)
            } else {
                val active = activeNodes(ctx)
                val gid = hit.groupId
                val members = if (gid != null && ctx.activeTool != ToolId.DIRECT_SELECT) {
                    active.filter { it.groupId == gid }.map { it.id }
                } else emptyList()
                val want = if (members.size > 1) members else listOf(hit.id)
                val already = ctx.selectedIds.size == want.size && want.all { it in ctx.selectedIds }
                if (!already) {
                    nextSelected = want
                    actions += CanvasGestureAction.Select(nextSelected)
                } else {
                    nextSelected = ctx.selectedIds
                }
            }

            var initialNodes = ctx.nodes
            if (ctx.activeTool == ToolId.DIRECT_SELECT &&
                isPathEditable(hit.type) &&
                hit.anchors.isNullOrEmpty()
            ) {
                val (anchors, closed) = VectorMath.nodeToAnchors(hit)
                initialNodes = ctx.nodes.map { n ->
                    if (n.id == hit.id) n.copy(anchors = anchors, closed = closed) else n
                }
                actions += CanvasGestureAction.SetNodes(initialNodes, recordHistory = true)
            }

            interaction = Interaction(
                mode = CanvasGestureMode.MOVE,
                startScreen = p,
                startWorld = wp,
                startViewport = ctx.viewport,
                initialNodes = initialNodes,
                selection = nextSelected,
                wasSelected = hit.id in ctx.selectedIds
            )
            return actions
        }

        if (withinDoubleTap && lastTap.nodeId == null) {
            // One tap followed by a tap/drag in the same spot starts a selection box.
            lastTap = TapRecord(time = 0L, x = p.x, y = p.y, nodeId = null)
            val rect = CanvasRect.fromPoints(wp, wp)
            marquee = rect
            actions += CanvasGestureAction.SetMarquee(rect)
            interaction = Interaction(
                mode = CanvasGestureMode.MARQUEE,
                startScreen = p,
                startWorld = wp,
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            return actions
        }

        // Single-finger drag on empty space pans; a tap without movement clears later.
        lastTap = TapRecord(time = 0L, x = p.x, y = p.y, nodeId = null)
        interaction = Interaction(
            mode = CanvasGestureMode.PAN,
            startScreen = p,
            startWorld = wp,
            startViewport = ctx.viewport,
            initialNodes = ctx.nodes,
            selection = ctx.selectedIds,
            fromEmptySelect = !shiftKey
        )
        return actions
    }

    fun onPointerMove(
        ctx: CanvasGestureContext,
        pointerId: Int,
        x: Float,
        y: Float,
        timeMs: Long,
        shiftKey: Boolean = false
    ): List<CanvasGestureAction> {
        val actions = mutableListOf<CanvasGestureAction>()
        val p = CanvasPoint(x, y)
        if (!pointers.containsKey(pointerId)) return actions
        pointers[pointerId] = p

        if (pointers.size == 2 && multiTouchStart != null) {
            val pts = pointers.values.toList()
            val dist = hypot(pts[1].x - pts[0].x, pts[1].y - pts[0].y)
            val midX = (pts[0].x + pts[1].x) / 2f
            val midY = (pts[0].y + pts[1].y) / 2f
            val start = multiTouchStart!!
            val startZoom = safeZoom(start.viewport.zoom)
            val scaleFactor = dist / max(10f, start.dist)
            val nextZoom = CanvasViewportMath.clampZoom(start.viewport.zoom * scaleFactor)
            val ratio = nextZoom / startZoom
            val cx = ctx.canvasWidth / 2f
            val cy = ctx.canvasHeight / 2f
            val offsetX = start.midX - cx - start.viewport.panX
            val offsetY = start.midY - cy - start.viewport.panY
            actions += CanvasGestureAction.SetViewport(
                CanvasViewport(
                    panX = midX - cx - offsetX * ratio,
                    panY = midY - cy - offsetY * ratio,
                    zoom = nextZoom,
                    rotation = 0f
                )
            )
            return actions
        }

        val st = interaction
        if (st.mode == CanvasGestureMode.NONE) return actions

        val wp = canvasScreenToWorld(p, ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight)
        val distScreen = hypot(p.x - st.startScreen.x, p.y - st.startScreen.y)
        val threshold = if (st.mode == CanvasGestureMode.PAN || st.mode == CanvasGestureMode.MARQUEE) {
            7f
        } else 3f
        if (distScreen > threshold) st.moved = true

        when (st.mode) {
            CanvasGestureMode.PAN -> {
                if (st.moved) {
                    actions += CanvasGestureAction.SetViewport(
                        ctx.viewport.copy(
                            panX = st.startViewport.panX + (p.x - st.startScreen.x),
                            panY = st.startViewport.panY + (p.y - st.startScreen.y)
                        )
                    )
                }
            }

            CanvasGestureMode.PEN -> {
                actions += CanvasGestureAction.UpdatePenPull(wp.x, wp.y)
            }

            CanvasGestureMode.DRAW -> {
                val snap = snapPoint(ctx, wp)
                actions += CanvasGestureAction.SetGuides(snap.guides)
                val current = CanvasPoint(snap.x, snap.y)
                draftCurrent = current
                actions += CanvasGestureAction.SetDraftShape(
                    CanvasRect.fromPoints(st.startWorld, current)
                )
            }

            CanvasGestureMode.MARQUEE -> {
                val next = CanvasRect.fromPoints(st.startWorld, wp)
                marquee = next
                actions += CanvasGestureAction.SetMarquee(next)
            }

            CanvasGestureMode.MOVE -> {
                if (st.selection.isNotEmpty() && st.moved) {
                    val primaryInit = st.initialNodes.firstOrNull { it.id == st.selection.first() }
                    if (primaryInit != null) {
                        val dx = wp.x - st.startWorld.x
                        val dy = wp.y - st.startWorld.y
                        val others = st.initialNodes.filter { n ->
                            (n.artboardId.isBlank() || n.artboardId == ctx.artboard.id) &&
                                n.id !in st.selection
                        }
                        val snap = VectorMath.computeSnap(
                            targetX = primaryInit.x + dx,
                            targetY = primaryInit.y + dy,
                            targetW = primaryInit.width,
                            targetH = primaryInit.height,
                            otherNodes = others,
                            artboard = ctx.artboard,
                            tool = ctx.activeTool,
                            snapToGrid = ctx.snapToGrid,
                            snapToPixel = ctx.snapToPixel,
                            smartGuides = ctx.smartGuidesEnabled,
                            gridSpacing = ctx.gridSpacing
                        )
                        val finalDx = snap.x - primaryInit.x
                        val finalDy = snap.y - primaryInit.y
                        actions += CanvasGestureAction.SetGuides(snap.guides)
                        val nextNodes = st.initialNodes.map { n ->
                            if (n.id in st.selection) {
                                n.copy(x = n.x + finalDx, y = n.y + finalDy)
                            } else n
                        }
                        val record = !st.historyRecorded
                        st.historyRecorded = true
                        actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = record)
                    }
                }
            }

            CanvasGestureMode.RESIZE -> {
                if (st.selection.size == 1 && st.resizeCorner != null) {
                    val init = st.initialNodes.firstOrNull { it.id == st.selection[0] }
                    if (init != null) {
                        val dx = wp.x - st.startWorld.x
                        val dy = wp.y - st.startWorld.y
                        val c = st.resizeCorner
                        var x = init.x
                        var y = init.y
                        var width = init.width
                        var height = init.height

                        if (!shiftKey) {
                            val sx = (init.width + (if ('e' in c) dx else -dx)) / max(1f, init.width)
                            val sy = (init.height + (if ('s' in c) dy else -dy)) / max(1f, init.height)
                            var s = max(sx, sy)
                            s = max(s, 12f / max(1f, init.width))
                            s = max(s, 12f / max(1f, init.height))
                            s = max(s, 0.01f)
                            if (ctx.snapToGrid) {
                                val sw = max(8f, (init.width * s / 8f).roundToInt() * 8f)
                                s = sw / max(1f, init.width)
                            }
                            width = init.width * s
                            height = init.height * s
                            if ('w' in c) x = init.x + (init.width - width)
                            if ('n' in c) y = init.y + (init.height - height)
                        } else {
                            if ('e' in c) width = max(12f, init.width + dx)
                            if ('s' in c) height = max(12f, init.height + dy)
                            if ('w' in c) {
                                val nw = max(12f, init.width - dx)
                                x = init.x + (init.width - nw)
                                width = nw
                            }
                            if ('n' in c) {
                                val nh = max(12f, init.height - dy)
                                y = init.y + (init.height - nh)
                                height = nh
                            }
                            if (ctx.snapToGrid) {
                                width = max(8f, (width / 8f).roundToInt() * 8f)
                                height = max(8f, (height / 8f).roundToInt() * 8f)
                            }
                        }

                        val textFs = if (init.type == NodeType.TEXT) {
                            val baseFs = if (init.fontSize > 0f) init.fontSize else 24f
                            val ratio = if ('n' in c || 's' in c) {
                                height / max(1f, init.height)
                            } else {
                                width / max(1f, init.width)
                            }
                            min(512f, max(6f, (baseFs * ratio).roundToInt().toFloat()))
                        } else null

                        val scaleRatioX = width / max(1f, init.width)
                        val scaleRatioY = height / max(1f, init.height)
                        val nextNodes = st.initialNodes.map { n ->
                            if (n.id != init.id) n
                            else {
                                val scaledAnchors = n.anchors?.map { a ->
                                    a.copy(
                                        x = a.x * scaleRatioX,
                                        y = a.y * scaleRatioY,
                                        inX = a.inX * scaleRatioX,
                                        inY = a.inY * scaleRatioY,
                                        outX = a.outX * scaleRatioX,
                                        outY = a.outY * scaleRatioY
                                    )
                                }
                                n.copy(
                                    x = x,
                                    y = y,
                                    width = width,
                                    height = height,
                                    anchors = scaledAnchors,
                                    fontSize = textFs ?: n.fontSize
                                )
                            }
                        }
                        val record = !st.historyRecorded
                        st.historyRecorded = true
                        actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = record)
                    }
                }
            }

            CanvasGestureMode.ROTATE -> {
                if (st.selection.size == 1) {
                    val init = st.initialNodes.firstOrNull { it.id == st.selection[0] }
                    if (init != null) {
                        val cx = init.x + init.width / 2f
                        val cy = init.y + init.height / 2f
                        val rawAngle = Math.toDegrees(
                            atan2((wp.y - cy).toDouble(), (wp.x - cx).toDouble())
                        ).toFloat() + 90f
                        val snapped = VectorMath.snapAngle15(rawAngle)
                        val nextNodes = st.initialNodes.map { n ->
                            if (n.id == init.id) n.copy(rotation = snapped) else n
                        }
                        val record = !st.historyRecorded
                        st.historyRecorded = true
                        actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = record)
                    }
                }
            }

            CanvasGestureMode.POLYGON_SIDES -> {
                val init = st.initialNodes.firstOrNull { it.id == st.anchorNodeId }
                if (init != null) {
                    val baseSides = st.polygonBaseSides ?: init.sides.takeIf { it > 0 } ?: 6
                    val deltaDrag = (wp.x - st.startWorld.x) - (wp.y - st.startWorld.y)
                    val nextSides = VectorMath.clamp(
                        (baseSides + deltaDrag / 14f).roundToInt().toFloat(),
                        3f,
                        24f
                    ).roundToInt()
                    val nextAnchors = VectorMath.buildRegularPolygonAnchors(
                        init.width,
                        init.height,
                        nextSides
                    )
                    val nextNodes = st.initialNodes.map { n ->
                        if (n.id == init.id) {
                            n.copy(sides = nextSides, anchors = nextAnchors, anchorsModified = false)
                        } else n
                    }
                    val record = !st.historyRecorded
                    st.historyRecorded = true
                    actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = record)
                }
            }

            CanvasGestureMode.ANCHOR,
            CanvasGestureMode.HANDLE_IN,
            CanvasGestureMode.HANDLE_OUT -> {
                val init = st.initialNodes.firstOrNull { it.id == st.anchorNodeId }
                val anchors = init?.anchors
                if (init != null && !anchors.isNullOrEmpty() && st.anchorIdx in anchors.indices) {
                    val local = worldToLocalUnrotated(init, wp)
                    val nextAnchors = anchors.mapIndexed { idx, a ->
                        if (idx != st.anchorIdx) a
                        else when (st.mode) {
                            CanvasGestureMode.ANCHOR -> {
                                val dx = local.x - a.x
                                val dy = local.y - a.y
                                a.copy(
                                    x = local.x,
                                    y = local.y,
                                    inX = a.inX + dx,
                                    inY = a.inY + dy,
                                    outX = a.outX + dx,
                                    outY = a.outY + dy
                                )
                            }
                            CanvasGestureMode.HANDLE_IN -> {
                                val dx = local.x - a.x
                                val dy = local.y - a.y
                                a.copy(
                                    inX = local.x,
                                    inY = local.y,
                                    outX = if (a.mode == com.example.inkstudio.model.AnchorMode.SYMMETRIC) a.x - dx else a.outX,
                                    outY = if (a.mode == com.example.inkstudio.model.AnchorMode.SYMMETRIC) a.y - dy else a.outY
                                )
                            }
                            else -> {
                                val dx = local.x - a.x
                                val dy = local.y - a.y
                                a.copy(
                                    outX = local.x,
                                    outY = local.y,
                                    inX = if (a.mode == com.example.inkstudio.model.AnchorMode.SYMMETRIC) a.x - dx else a.inX,
                                    inY = if (a.mode == com.example.inkstudio.model.AnchorMode.SYMMETRIC) a.y - dy else a.inY
                                )
                            }
                        }
                    }
                    val nextNodes = st.initialNodes.map { n ->
                        if (n.id != init.id) n
                        else n.copy(
                            anchors = nextAnchors,
                            anchorsModified = true,
                            type = if (isPathEditable(n.type)) NodeType.PATH else n.type
                        )
                    }
                    val record = !st.historyRecorded
                    st.historyRecorded = true
                    actions += CanvasGestureAction.SetNodes(nextNodes, recordHistory = record)
                }
            }

            CanvasGestureMode.NONE -> Unit
        }
        return actions
    }

    fun onPointerUp(
        ctx: CanvasGestureContext,
        pointerId: Int,
        x: Float,
        y: Float,
        timeMs: Long
    ): List<CanvasGestureAction> {
        val actions = mutableListOf<CanvasGestureAction>()
        pointers.remove(pointerId)
        if (pointers.size < 2) multiTouchStart = null

        val st = interaction
        val mode = st.mode
        interaction = Interaction()
        actions += CanvasGestureAction.SetGuides(emptyList())

        when (mode) {
            CanvasGestureMode.DRAW -> {
                val current = draftCurrent ?: st.startWorld
                draftCurrent = null
                actions += CanvasGestureAction.SetDraftShape(null)
                actions += CanvasGestureAction.CommitDrawnShape(
                    tool = ctx.activeTool,
                    start = st.startWorld,
                    current = current
                )
                actions += CanvasGestureAction.ReturnToSelect
            }

            CanvasGestureMode.PAN -> {
                if (!st.moved && st.fromEmptySelect) {
                    actions += CanvasGestureAction.Select(emptyList())
                    lastTap = TapRecord(
                        time = timeMs,
                        x = st.startScreen.x,
                        y = st.startScreen.y,
                        nodeId = null
                    )
                }
            }

            CanvasGestureMode.MOVE -> {
                if (!st.moved && st.wasSelected && ctx.atomModeNodeId == null && ctx.activeTool == ToolId.SELECT) {
                    val id = st.selection.singleOrNull() ?: ctx.selectedIds.singleOrNull()
                    val n = id?.let { nid -> ctx.nodes.firstOrNull { it.id == nid } }
                    if (n != null && !n.htmlBlockId.isNullOrBlank()) {
                        actions += CanvasGestureAction.EnterAtomMode(n.id)
                    }
                }
            }

            CanvasGestureMode.MARQUEE -> {
                val m = marquee
                marquee = null
                actions += CanvasGestureAction.SetMarquee(null)
                if (m != null) {
                    if (!st.moved) {
                        actions += CanvasGestureAction.ZoomToSelection
                    } else {
                        val hits = activeNodes(ctx).filter { n ->
                            n.visible && !n.locked &&
                                n.x + n.width >= m.left && n.x <= m.right &&
                                n.y + n.height >= m.top && n.y <= m.bottom
                        }.map { it.id }
                        actions += CanvasGestureAction.Select(hits)
                    }
                }
            }

            else -> Unit
        }
        return actions
    }

    /** Desktop/trackpad wheel port from VectorCanvas.tsx handleWheel. */
    fun onWheel(
        ctx: CanvasGestureContext,
        deltaX: Float,
        deltaY: Float,
        ctrlKey: Boolean = false,
        metaKey: Boolean = false,
        shiftKey: Boolean = false
    ): List<CanvasGestureAction> {
        if (!(ctrlKey || metaKey || abs(deltaY) > 0f)) return emptyList()
        val vp = ctx.viewport
        val next = if (shiftKey) {
            vp.copy(panX = vp.panX - deltaY)
        } else if (ctrlKey || deltaX == 0f) {
            val factor = if (deltaY > 0f) 0.92f else 1.08f
            vp.copy(zoom = VectorMath.clamp(vp.zoom * factor, 0.2f, 5f))
        } else {
            vp.copy(panX = vp.panX - deltaX, panY = vp.panY - deltaY)
        }
        return listOf(CanvasGestureAction.SetViewport(next))
    }

    // ---- Ported hit testing and geometry helpers ----

    private fun safeZoom(z: Float): Float = if (abs(z) < 1e-4f) 1f else z

    private fun activeNodes(ctx: CanvasGestureContext): List<SceneNode> =
        ctx.nodes.filter { it.artboardId.isBlank() || it.artboardId == ctx.artboard.id }

    private fun isPathEditable(type: NodeType): Boolean = when (type) {
        NodeType.RECT,
        NodeType.ELLIPSE,
        NodeType.POLYGON,
        NodeType.STAR,
        NodeType.LINE,
        NodeType.BLOB,
        NodeType.PATH -> true
        else -> false
    }

    private fun hitTestNode(ctx: CanvasGestureContext, wp: CanvasPoint): SceneNode? {
        val pad = 6f / safeZoom(ctx.viewport.zoom)
        val active = activeNodes(ctx)
        for (i in active.indices.reversed()) {
            val n = active[i]
            if (!n.visible || n.locked) continue
            val local = worldToLocalUnrotated(n, wp)
            if (local.x >= -pad && local.x <= n.width + pad &&
                local.y >= -pad && local.y <= n.height + pad
            ) {
                return n
            }
        }
        return null
    }

    /** Web hitTestNode converts world to the node's unrotated box around its centre. */
    private fun worldToLocalUnrotated(n: SceneNode, wp: CanvasPoint): CanvasPoint = nodeLocalUnrotated(n, wp)

    private fun polygonHandleLocal(node: SceneNode): CanvasPoint {
        val rx = max(12f, node.width) / 2f
        val ry = max(12f, node.height) / 2f
        val angle = -PI / 4.0
        return CanvasPoint(
            x = (rx + cos(angle) * rx * 0.72).toFloat(),
            y = (ry + sin(angle) * ry * 0.72).toFloat()
        )
    }

    private fun snapPoint(ctx: CanvasGestureContext, wp: CanvasPoint): VectorMath.SnapResult =
        VectorMath.computeSnap(
            targetX = wp.x,
            targetY = wp.y,
            targetW = 0f,
            targetH = 0f,
            otherNodes = ctx.nodes,
            artboard = ctx.artboard,
            tool = ctx.activeTool,
            snapToGrid = ctx.snapToGrid,
            snapToPixel = ctx.snapToPixel,
            smartGuides = ctx.smartGuidesEnabled,
            gridSpacing = ctx.gridSpacing
        )

        private fun isWithinDoubleTapWindow(timeMs: Long, p: CanvasPoint, last: TapRecord): Boolean =
        timeMs - last.time < 380L && hypot(p.x - last.x, p.y - last.y) < 32f
}

private fun nodeLocalUnrotated(n: SceneNode, wp: CanvasPoint): CanvasPoint {
    val cx = n.x + n.width / 2f
    val cy = n.y + n.height / 2f
    val rad = -VectorMath.degToRad(n.rotation)
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    val dx = wp.x - cx
    val dy = wp.y - cy
    return CanvasPoint(
        x = dx * c - dy * s + n.width / 2f,
        y = dx * s + dy * c + n.height / 2f
    )
}

/**
 * Returns the touch point as a 0..1 fraction of [node] when it lies inside a
 * selected live block's live body, or null when the canvas should own it
 * (outside the block, on the border grab strip, or on a corner resize handle).
 * This mirrors web LKLayer: a selected iframe takes pointer events while the
 * grab strips and resize handles still belong to the editor.
 */
fun liveBlockTouchFraction(
    node: SceneNode,
    screenX: Float,
    screenY: Float,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    borderDp: Float = 4f,
    handleRadiusDp: Float = 22f
): Pair<Float, Float>? {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val wp = canvasScreenToWorld(CanvasPoint(screenX, screenY), viewport, artboard, canvasWidth, canvasHeight)
    val local = nodeLocalUnrotated(node, wp)
    val border = borderDp / zoom
    if (local.x < border || local.x > node.width - border ||
        local.y < border || local.y > node.height - border
    ) return null
    val r = handleRadiusDp / zoom
    val corners = listOf(
        CanvasPoint(0f, 0f),
        CanvasPoint(node.width, 0f),
        CanvasPoint(node.width, node.height),
        CanvasPoint(0f, node.height)
    )
    if (corners.any { hypot(local.x - it.x, local.y - it.y) < r }) return null
    return (local.x / max(1f, node.width)) to (local.y / max(1f, node.height))
}

/** Same local fraction as [liveBlockTouchFraction], without edge guards, for move and up events. */
fun liveBlockFractionAnywhere(
    node: SceneNode,
    screenX: Float,
    screenY: Float,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float
): Pair<Float, Float> {
    val wp = canvasScreenToWorld(CanvasPoint(screenX, screenY), viewport, artboard, canvasWidth, canvasHeight)
    val local = nodeLocalUnrotated(node, wp)
    return (local.x / max(1f, node.width)) to (local.y / max(1f, node.height))
}
