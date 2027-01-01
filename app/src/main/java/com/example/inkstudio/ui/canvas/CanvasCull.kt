package com.example.inkstudio.ui.canvas

import com.example.inkstudio.data.MasterPages
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * An axis-aligned rectangle in world (artboard) units.
 */
data class WorldRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun intersects(other: WorldRect): Boolean =
        left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top

    fun expand(by: Float): WorldRect = WorldRect(left - by, top - by, right + by, bottom + by)
}

/**
 * Viewport culling for the live canvas.
 *
 * A board with many pages and layers draws only what the viewport can touch.
 * Every test here is a superset of what paints: when in doubt a page, node or
 * state is kept, so culling never removes anything that is visible on screen.
 */
object CanvasCull {
    /** Screen-space slack for selection chrome, shadows and antialiasing (dp). */
    const val SCREEN_MARGIN_DP = 96f

    /** Extra world-space slack around the visible rectangle (blur, motion paths). */
    const val WORLD_MARGIN = 96f

    /** Slack for a page background (device bezel, page shadow, page tag). */
    const val BOARD_MARGIN = 160f

    /** The world rectangle that the canvas viewport shows, with conservative slack. */
    fun visibleWorldRect(
        viewport: CanvasViewport,
        activeBoard: Artboard,
        canvasWidthDp: Float,
        canvasHeightDp: Float,
        screenMarginDp: Float = SCREEN_MARGIN_DP
    ): WorldRect {
        val zoom = viewport.zoom.coerceAtLeast(0.001f)
        val boardCenterX = activeBoard.x + activeBoard.width / 2f
        val boardCenterY = activeBoard.y + activeBoard.height / 2f
        val w = maxOf(1f, canvasWidthDp)
        val h = maxOf(1f, canvasHeightDp)
        val halfW = w / 2f
        val halfH = h / 2f
        // The canvas rotates around the active board centre; invert the camera
        // to world space, then take the bounding box of the four screen corners.
        val rad = Math.toRadians(viewport.rotation.toDouble())
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        fun toWorld(sx: Float, sy: Float): Pair<Float, Float> {
            val dx = (sx - halfW - viewport.panX) / zoom
            val dy = (sy - halfH - viewport.panY) / zoom
            // Inverse rotation: R(-rotation).
            val rx = dx * c + dy * s
            val ry = -dx * s + dy * c
            return (boardCenterX + rx) to (boardCenterY + ry)
        }
        val m = screenMarginDp.coerceAtLeast(0f)
        val corners = listOf(
            toWorld(-m, -m),
            toWorld(w + m, -m),
            toWorld(w + m, h + m),
            toWorld(-m, h + m)
        )
        val minX = corners.minOf { it.first } - WORLD_MARGIN
        val maxX = corners.maxOf { it.first } + WORLD_MARGIN
        val minY = corners.minOf { it.second } - WORLD_MARGIN
        val maxY = corners.maxOf { it.second } + WORLD_MARGIN
        return WorldRect(minX, minY, maxX, maxY)
    }

    fun boardRect(board: Artboard): WorldRect =
        WorldRect(board.x, board.y, board.x + board.width, board.y + board.height)

    fun isBoardVisible(board: Artboard, visibleWorld: WorldRect): Boolean =
        boardRect(board).expand(BOARD_MARGIN).intersects(visibleWorld)

    /** World AABB of a node after rotation and scale, including stroke and shadow slack. */
    fun nodeWorldBounds(node: SceneNode, dx: Float = 0f, dy: Float = 0f): WorldRect {
        val cx = node.x + node.width / 2f + dx
        val cy = node.y + node.height / 2f + dy
        val hw = abs(node.width * node.scaleX) / 2f
        val hh = abs(node.height * node.scaleY) / 2f
        val pad = maxOf(0f, node.strokeWidth) + maxOf(0f, node.shadowBlur) * 2f + 2f
        if (node.rotation == 0f) {
            return WorldRect(cx - hw - pad, cy - hh - pad, cx + hw + pad, cy + hh + pad)
        }
        val rad = Math.toRadians(node.rotation.toDouble())
        val c = abs(cos(rad).toFloat())
        val s = abs(sin(rad).toFloat())
        val ex = hw * c + hh * s
        val ey = hw * s + hh * c
        return WorldRect(cx - ex - pad, cy - ey - pad, cx + ex + pad, cy + ey + pad)
    }

    /**
     * Nodes that are never culled by their box: selection chrome, shadows, blur,
     * masks, blend modes, live blocks, images and animated layers can touch pixels
     * outside the node box, or are always drawn.
     */
    fun mustKeep(node: SceneNode, selectedIds: Set<String>, motionActive: Boolean): Boolean {
        if (node.id in selectedIds) return true
        if (node.shadowBlur > 0f) return true
        if (node.fx?.isActive == true) return true
        if (node.effects.isNotEmpty()) return true
        if (node.clip != null || node.pieceClip != null) return true
        if (node.blendMode != BlendModeType.NORMAL) return true
        if (node.type == NodeType.IMAGE || node.type == NodeType.COMPONENT) return true
        if (!node.htmlBlockId.isNullOrBlank()) return true
        if (node.master) return true
        if (motionActive && node.keyframes.isNotEmpty()) return true
        return false
    }

    /** True when a placed node (own page or master copy) can touch the visible world. */
    fun isPlacedVisible(
        placed: MasterPages.Placed,
        visibleWorld: WorldRect,
        selectedIds: Set<String>,
        motionActive: Boolean
    ): Boolean {
        val node = placed.node
        if (!node.visible) return false
        if (mustKeep(node, selectedIds, motionActive)) return true
        return nodeWorldBounds(node, placed.dx, placed.dy).intersects(visibleWorld)
    }

    /** Low-detail page layers are plain boxes at the node origin (no rotation applied). */
    fun isLowDetailVisible(node: SceneNode, visibleWorld: WorldRect): Boolean {
        if (!node.visible) return false
        if (mustKeep(node, emptySet(), false)) return true
        val pad = maxOf(0f, node.strokeWidth) + 2f
        val bounds = WorldRect(
            node.x - pad,
            node.y - pad,
            node.x + maxOf(0f, node.width) + pad,
            node.y + maxOf(0f, node.height) + pad
        )
        return bounds.intersects(visibleWorld)
    }

    /**
     * Groups nodes by their owning artboard id, in draw order, once per scene
     * change. A blank owner belongs to the first artboard, as in [MasterPages].
     */
    fun nodesByBoard(nodes: List<SceneNode>, artboards: List<Artboard>): Map<String, List<SceneNode>> {
        val firstId = artboards.firstOrNull()?.id.orEmpty()
        val out = HashMap<String, MutableList<SceneNode>>(artboards.size)
        for (board in artboards) out[board.id] = ArrayList()
        for (node in nodes) {
            val owner = node.artboardId.ifBlank { firstId }
            out[owner]?.add(node)
        }
        return out
    }

    /**
     * Neighbour pages draw low detail only for nodes with an explicit owner
     * equal to the page (blank-owner nodes are never drawn on a neighbour page).
     */
    fun lowDetailNodesByBoard(
        nodes: List<SceneNode>,
        artboards: List<Artboard>
    ): Map<String, List<SceneNode>> {
        val out = HashMap<String, MutableList<SceneNode>>(artboards.size)
        for (board in artboards) out[board.id] = ArrayList()
        for (node in nodes) {
            if (node.artboardId.isEmpty()) continue
            out[node.artboardId]?.add(node)
        }
        return out
    }

    /**
     * Nodes that can show an I5 block-state badge (linked, wrapped, preflight).
     * Computed once per scene change instead of estimating text overflow for
     * every text layer on every frame.
     */
    fun blockStateNodes(
        nodes: List<SceneNode>,
        activeArtboardId: String
    ): List<SceneNode> = nodes.filter { node ->
        if (!node.visible) return@filter false
        if (node.artboardId.ifBlank { activeArtboardId } != activeArtboardId) return@filter false
        if (BlockStateVisual.isLinked(node)) return@filter true
        if (BlockStateVisual.isWrapped(node)) return@filter true
        if (node.type == NodeType.TEXT) {
            // Story frames can be overset (reported at draw time); plain text is
            // estimated here once.
            if (!node.storyId.isNullOrBlank()) return@filter true
            return@filter BlockStateVisual.plainTextOverflows(node)
        }
        false
    }
}
