package com.example.inkstudio.engine.touch

import kotlin.math.hypot

enum class RouterTool { SELECT, HAND, DRAW }

data class RouterNode(
    val id: String,
    val bounds: TouchBounds,
    val isText: Boolean = false,
    val groupId: String? = null
)

sealed class RouterAction {
    data class Select(val ids: List<String>) : RouterAction()
    object ClearSelection : RouterAction()
    data class PanBy(val dxDp: Float, val dyDp: Float) : RouterAction()
    data class MoveSelection(val dxDp: Float, val dyDp: Float) : RouterAction()
    data class Marquee(val rect: TouchBounds?) : RouterAction()
    object MarqueeArmed : RouterAction()
    data class StartTextEdit(val nodeId: String) : RouterAction()
    data class ZoomToSelection(val nodeId: String?) : RouterAction()
    data class LongPress(val x: Float, val y: Float, val onSelected: Boolean) : RouterAction()
    data class Draw(val startX: Float, val startY: Float, val x: Float, val y: Float) : RouterAction()
}

/**
 * Pure gesture router for the settled one-finger touch model.
 *
 * - One finger in Select: touch on empty pans, touch on an item drags it.
 * - 8 dp slop separates tap (select) from drag. A gesture is one or the other.
 * - Dragging an item in a multi-selection moves the whole selection; dragging
 *   an unselected item selects it first, then moves it.
 * - A single tap on empty clears the selection.
 * - A double tap on the same empty point never clears the selection. Holding
 *   the second tap and drawing selects the nodes inside the box; a quick
 *   double tap arms the marquee for the next drag.
 * - Double tap on text starts text edit; on another item it zooms to it.
 * - Hand tool and two fingers always pan. Drawing tools draw, never pan.
 *
 * The router only emits [RouterAction] values. The ViewModel applies them and
 * owns undo snapshots.
 */
class GestureRouter {

    private enum class Mode { NONE, PENDING, PAN, DRAG, MARQUEE, PINCH, DRAW }
    private enum class Pending { NONE, ITEM, EMPTY_PAN, EMPTY_MARQUEE_HOLD, EMPTY_MARQUEE_ARMED, HAND }

    private data class TapRecord(
        var timeMs: Long = -10_000L,
        var x: Float = 0f,
        var y: Float = 0f,
        var nodeId: String? = null,
        var valid: Boolean = false
    )

    private val pointers = LinkedHashMap<Int, Pair<Float, Float>>()

    private var mode = Mode.NONE
    private var pending = Pending.NONE
    private var tool = RouterTool.SELECT

    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var lastX = 0f
    private var lastY = 0f
    private var activePointer = -1

    private var hitNodeId: String? = null
    private var pendingWasSelected = false
    private var pendingSelection: List<String> = emptyList()
    private var pendingWant: List<String> = emptyList()
    /** Set when a gesture starts on a group whose one child is already selected alone. */
    private var pendingLoneChild: String? = null
    private var nodesAtDown: List<RouterNode> = emptyList()

    private var marqueeStartX = 0f
    private var marqueeStartY = 0f
    private var marqueeRect: TouchBounds? = null

    private var pinchLastMidX = 0f
    private var pinchLastMidY = 0f

    private var drawStartX = 0f
    private var drawStartY = 0f
    private val drawPoints = mutableListOf<Pair<Float, Float>>()

    private var longPressFired = false
    private var lastTap = TapRecord()
    private var lastEmptyTap = TapRecord()

    /** True when a quick double tap on empty space armed marquee mode for the next drag. */
    var marqueeArmed: Boolean = false
        private set

    /** "NONE", "PENDING", "PAN", "DRAG", "MARQUEE", "PINCH" or "DRAW". */
    val routing: String
        get() = if (mode == Mode.PENDING) "PENDING" else mode.name

    /** True while a one-finger drag is moving the selection. */
    val draggingSelection: Boolean get() = mode == Mode.DRAG

    fun reset() {
        pointers.clear()
        mode = Mode.NONE
        pending = Pending.NONE
        pendingSelection = emptyList()
        pendingWant = emptyList()
        pendingLoneChild = null
        hitNodeId = null
        longPressFired = false
        marqueeRect = null
        marqueeArmed = false
        drawPoints.clear()
        lastTap = TapRecord()
        lastEmptyTap = TapRecord()
        activePointer = -1
    }

    fun down(
        tool: RouterTool,
        x: Float,
        y: Float,
        pointerId: Int,
        timeMs: Long,
        nodes: List<RouterNode>,
        selectedIds: List<String>
    ): List<RouterAction> {
        val actions = mutableListOf<RouterAction>()
        this.tool = tool
        pointers[pointerId] = x to y

        if (pointers.size >= 2) {
            // Two fingers anywhere: cancel the one-finger gesture and pinch-pan.
            if (mode == Mode.MARQUEE && marqueeRect != null) {
                marqueeRect = null
                actions += RouterAction.Marquee(null)
            }
            pending = Pending.NONE
            longPressFired = false
            mode = Mode.PINCH
            val pts = pointers.values.toList()
            pinchLastMidX = (pts[0].first + pts[1].first) / 2f
            pinchLastMidY = (pts[0].second + pts[1].second) / 2f
            return actions
        }
        if (pointers.size > 2) {
            mode = Mode.PINCH
            return actions
        }

        activePointer = pointerId
        downX = x
        downY = y
        downTime = timeMs
        lastX = x
        lastY = y
        longPressFired = false
        pendingSelection = selectedIds
        pendingLoneChild = null
        nodesAtDown = nodes

        when (tool) {
            RouterTool.DRAW -> {
                mode = Mode.DRAW
                pending = Pending.NONE
                drawStartX = x
                drawStartY = y
                drawPoints.clear()
                drawPoints += x to y
                return actions
            }
            RouterTool.HAND -> {
                mode = Mode.PENDING
                pending = Pending.HAND
                return actions
            }
            RouterTool.SELECT -> Unit
        }

        val hit = FingerHitTest.hit(
            x = x,
            y = y,
            nodes = nodes.map { HitNode(it.id, it.bounds, isText = it.isText, groupId = it.groupId) },
            selectedIds = selectedIds
        )

        if (hit.kind == HitKind.NODE && hit.nodeId != null) {
            val node = nodes.firstOrNull { it.id == hit.nodeId } ?: return actions
            // A child that the Layers sheet picked alone keeps the drag to itself: pulling on
            // any part of its group moves that child only. Every other grab takes the group.
            val alone = selectedIds.singleOrNull()?.let { sel -> nodes.firstOrNull { it.id == sel } }
                ?.takeIf { it.groupId != null && it.groupId == node.groupId }?.id
            pendingLoneChild = alone
            val want = if (node.groupId != null) {
                nodes.filter { it.groupId == node.groupId }.map { it.id }
            } else {
                listOf(node.id)
            }
            val isDoubleTap = lastTap.valid && lastTap.nodeId == node.id &&
                timeMs - lastTap.timeMs in 0..DOUBLE_TAP_WINDOW_MS &&
                hypot(x - lastTap.x, y - lastTap.y) <= DOUBLE_TAP_SLOP_DP
            if (isDoubleTap) {
                lastTap = TapRecord()
                pending = Pending.NONE
                mode = Mode.NONE
                if (node.isText) {
                    actions += RouterAction.Select(listOf(node.id))
                    actions += RouterAction.StartTextEdit(node.id)
                } else {
                    if (node.id !in selectedIds) actions += RouterAction.Select(want)
                    actions += RouterAction.ZoomToSelection(node.id)
                }
                return actions
            }
            hitNodeId = node.id
            pendingWasSelected = alone != null || node.id in selectedIds
            pendingWant = want
            pending = Pending.ITEM
            mode = Mode.PENDING
            return actions
        }

        // Empty canvas.
        hitNodeId = null
        val isDoubleEmpty = lastEmptyTap.valid &&
            timeMs - lastEmptyTap.timeMs in 0..DOUBLE_TAP_WINDOW_MS &&
            hypot(x - lastEmptyTap.x, y - lastEmptyTap.y) <= DOUBLE_TAP_SLOP_DP
        if (isDoubleEmpty) {
            // Second tap holds and draws the box; a quick lift arms marquee mode.
            marqueeStartX = lastEmptyTap.x
            marqueeStartY = lastEmptyTap.y
            lastEmptyTap = TapRecord()
            lastTap = TapRecord()
            pending = Pending.EMPTY_MARQUEE_HOLD
            mode = Mode.PENDING
            return actions
        }
        if (marqueeArmed) {
            marqueeStartX = x
            marqueeStartY = y
            pending = Pending.EMPTY_MARQUEE_ARMED
            mode = Mode.PENDING
            return actions
        }
        pending = Pending.EMPTY_PAN
        mode = Mode.PENDING
        return actions
    }

    fun move(x: Float, y: Float, pointerId: Int, timeMs: Long): List<RouterAction> {
        val actions = mutableListOf<RouterAction>()
        if (!pointers.containsKey(pointerId)) return actions
        pointers[pointerId] = x to y

        if (mode == Mode.PINCH) {
            val pts = pointers.values.toList()
            if (pts.size >= 2) {
                val mx = (pts[0].first + pts[1].first) / 2f
                val my = (pts[0].second + pts[1].second) / 2f
                val dx = mx - pinchLastMidX
                val dy = my - pinchLastMidY
                pinchLastMidX = mx
                pinchLastMidY = my
                if (dx != 0f || dy != 0f) actions += RouterAction.PanBy(dx, dy)
            } else if (pts.size == 1) {
                val dx = x - pinchLastMidX
                val dy = y - pinchLastMidY
                pinchLastMidX = x
                pinchLastMidY = y
                if (dx != 0f || dy != 0f) actions += RouterAction.PanBy(dx, dy)
            }
            return actions
        }
        if (pointerId != activePointer || pointers.size != 1) return actions

        when (mode) {
            Mode.DRAW -> {
                lastX = x
                lastY = y
                drawPoints += x to y
                if (hypot(x - drawStartX, y - drawStartY) > SLOP_DP) {
                    actions += RouterAction.Draw(drawStartX, drawStartY, x, y)
                }
                return actions
            }
            Mode.PENDING -> {
                if (hypot(x - downX, y - downY) <= SLOP_DP) return actions
                longPressFired = false
                when (pending) {
                    Pending.ITEM -> {
                        mode = Mode.DRAG
                        if (!pendingWasSelected) {
                            actions += RouterAction.Select(pendingWant)
                        }
                        val dx = x - downX
                        val dy = y - downY
                        lastX = x
                        lastY = y
                        actions += RouterAction.MoveSelection(dx, dy)
                    }
                    Pending.HAND -> {
                        mode = Mode.PAN
                        actions += RouterAction.PanBy(x - downX, y - downY)
                        lastX = x
                        lastY = y
                    }
                    Pending.EMPTY_PAN -> {
                        mode = Mode.PAN
                        actions += RouterAction.PanBy(x - downX, y - downY)
                        lastX = x
                        lastY = y
                    }
                    Pending.EMPTY_MARQUEE_HOLD, Pending.EMPTY_MARQUEE_ARMED -> {
                        mode = Mode.MARQUEE
                        val rect = TouchBounds.fromPoints(marqueeStartX, marqueeStartY, x, y)
                        marqueeRect = rect
                        lastX = x
                        lastY = y
                        actions += RouterAction.Marquee(rect)
                    }
                    Pending.NONE -> {
                        mode = Mode.NONE
                    }
                }
                return actions
            }
            Mode.PAN -> {
                val dx = x - lastX
                val dy = y - lastY
                lastX = x
                lastY = y
                if (dx != 0f || dy != 0f) actions += RouterAction.PanBy(dx, dy)
                return actions
            }
            Mode.DRAG -> {
                val dx = x - lastX
                val dy = y - lastY
                lastX = x
                lastY = y
                if (dx != 0f || dy != 0f) actions += RouterAction.MoveSelection(dx, dy)
                return actions
            }
            Mode.MARQUEE -> {
                lastX = x
                lastY = y
                val rect = TouchBounds.fromPoints(marqueeStartX, marqueeStartY, x, y)
                marqueeRect = rect
                actions += RouterAction.Marquee(rect)
                return actions
            }
            Mode.NONE -> return actions
            Mode.PINCH -> return actions
        }
    }

    fun up(x: Float, y: Float, pointerId: Int, timeMs: Long): List<RouterAction> {
        val actions = mutableListOf<RouterAction>()
        if (!pointers.containsKey(pointerId)) return actions
        pointers.remove(pointerId)

        if (mode == Mode.PINCH) {
            val pts = pointers.values.toList()
            if (pts.isEmpty()) {
                mode = Mode.NONE
                activePointer = -1
            } else if (pts.size == 1) {
                // Keep pinch mode until every finger lifts; the last finger pans.
                pinchLastMidX = pts[0].first
                pinchLastMidY = pts[0].second
            } else {
                pinchLastMidX = (pts[0].first + pts[1].first) / 2f
                pinchLastMidY = (pts[0].second + pts[1].second) / 2f
            }
            return actions
        }
        if (pointers.isNotEmpty()) return actions
        activePointer = -1

        val finished = mode
        val finishedPending = pending
        mode = Mode.NONE
        pending = Pending.NONE
        lastX = x
        lastY = y

        when (finished) {
            Mode.DRAW -> {
                drawPoints += x to y
                actions += RouterAction.Draw(drawStartX, drawStartY, x, y)
                drawPoints.clear()
            }
            Mode.PENDING -> {
                when (finishedPending) {
                    Pending.ITEM -> {
                        val id = hitNodeId
                        if (id != null) {
                            actions += RouterAction.Select(pendingLoneChild?.let { listOf(it) } ?: pendingWant)
                            lastTap = TapRecord(timeMs, downX, downY, id, valid = true)
                            lastEmptyTap = TapRecord()
                        }
                    }
                    Pending.EMPTY_PAN -> {
                        // A single tap on empty clears the selection; arm double-tap memory.
                        actions += RouterAction.ClearSelection
                        lastTap = TapRecord()
                        lastEmptyTap = TapRecord(timeMs, downX, downY, null, valid = true)
                    }
                    Pending.EMPTY_MARQUEE_HOLD -> {
                        // Quick double tap: arm marquee mode for the next drag. Never clear selection.
                        marqueeArmed = true
                        lastTap = TapRecord()
                        lastEmptyTap = TapRecord()
                        actions += RouterAction.MarqueeArmed
                    }
                    Pending.EMPTY_MARQUEE_ARMED -> {
                        // Plain tap while armed clears the selection and disarms.
                        marqueeArmed = false
                        lastTap = TapRecord()
                        lastEmptyTap = TapRecord()
                        actions += RouterAction.ClearSelection
                    }
                    Pending.HAND, Pending.NONE -> Unit
                }
            }
            Mode.MARQUEE -> {
                val rect = marqueeRect
                marqueeRect = null
                actions += RouterAction.Marquee(null)
                if (rect != null) {
                    val hits = nodesAtDown
                        .filter { it.bounds.intersects(rect) }
                        .map { it.id }
                    actions += RouterAction.Select(hits)
                }
                marqueeArmed = false
                lastTap = TapRecord()
                lastEmptyTap = TapRecord()
            }
            Mode.DRAG, Mode.PAN, Mode.NONE, Mode.PINCH -> Unit
        }
        return actions
    }

    /** Call on a timer while one finger is down. Emits [RouterAction.LongPress] once after 450 ms. */
    fun tick(x: Float, y: Float, timeMs: Long): List<RouterAction> {
        if (mode != Mode.PENDING || pending != Pending.ITEM || tool != RouterTool.SELECT) return emptyList()
        if (longPressFired) return emptyList()
        if (pointers.size != 1) return emptyList()
        if (timeMs - downTime < LONG_PRESS_MS) return emptyList()
        if (hypot(x - downX, y - downY) > SLOP_DP) return emptyList()
        longPressFired = true
        mode = Mode.NONE
        pending = Pending.NONE
        lastTap = TapRecord()
        lastEmptyTap = TapRecord()
        return listOf(RouterAction.LongPress(downX, downY, pendingWasSelected))
    }

    fun cancel(): List<RouterAction> {
        val actions = mutableListOf<RouterAction>()
        if (mode == Mode.MARQUEE && marqueeRect != null) actions += RouterAction.Marquee(null)
        pointers.clear()
        mode = Mode.NONE
        pending = Pending.NONE
        pendingSelection = emptyList()
        pendingWant = emptyList()
        pendingLoneChild = null
        hitNodeId = null
        longPressFired = false
        marqueeRect = null
        marqueeArmed = false
        drawPoints.clear()
        lastTap = TapRecord()
        lastEmptyTap = TapRecord()
        activePointer = -1
        return actions
    }

    companion object {
        const val SLOP_DP = 8f
        const val DOUBLE_TAP_WINDOW_MS = 320L
        const val DOUBLE_TAP_SLOP_DP = 30f
        const val LONG_PRESS_MS = 450L
    }
}
