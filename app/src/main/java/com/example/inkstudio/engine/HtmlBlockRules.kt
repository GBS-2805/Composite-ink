package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.canvasScreenToWorld
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class HtmlBlockBounds(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

data class HtmlBlockDropZone(
    val centerX: Float,
    val centerY: Float,
    val keepVisible: HtmlBlockBounds
)

/**
 * Pure port of the web block-drop rules:
 * - App.tsx dropZone(): center of the visible board band (34px side margin,
 *   top = min(128, h * 0.2), bottom = max(h - 206, h * 0.6)).
 * - benchoKit.ts buildBeuiNodes()/buildBlockssoNodes(): 420 x 262 at
 *   round(center - W/2), round(center - H/2), corner radius 10.
 * - App.tsx placeClearOf(): try 64px offsets in the web order, skip spots
 *   that overlap existing nodes by more than 8px, then clamp into the band.
 */
object HtmlBlockRules {
    const val DEFAULT_WIDTH = 420f
    const val DEFAULT_HEIGHT = 640f
    const val DEFAULT_X = -15f
    const val DEFAULT_Y = 65f
    const val DROP_ZOOM = 0.83f
    const val CORNER_RADIUS = 10f
    const val VIEW_WIDTH = 520f
    const val VIEW_HEIGHT = 325f
    private const val MARGIN = 34f
    private const val STEP = 64f

    fun dropZone(
        artboard: Artboard,
        viewport: CanvasViewport,
        canvasWidthDp: Float,
        canvasHeightDp: Float
    ): HtmlBlockDropZone {
        val cw = max(1f, canvasWidthDp)
        val ch = max(1f, canvasHeightDp)
        val yTop = min(128f, ch * 0.2f)
        val yBottom = max(ch - 206f, ch * 0.6f)
        fun toBoard(sx: Float, sy: Float): CanvasPoint =
            canvasScreenToWorld(CanvasPoint(sx, sy), viewport, artboard, cw, ch)
        val center = toBoard(cw / 2f, (yTop + yBottom) / 2f)
        val tl = toBoard(MARGIN, yTop)
        val br = toBoard(cw - MARGIN, yBottom)
        return HtmlBlockDropZone(
            centerX = center.x,
            centerY = center.y,
            keepVisible = HtmlBlockBounds(tl.x, tl.y, br.x, br.y)
        )
    }

    private fun boxOf(nodes: List<SceneNode>): HtmlBlockBounds {
        val x1 = nodes.minOf { it.x }
        val y1 = nodes.minOf { it.y }
        val x2 = nodes.maxOf { it.x + it.width }
        val y2 = nodes.maxOf { it.y + it.height }
        return HtmlBlockBounds(x1, y1, x2, y2)
    }

    private fun hitsExisting(existing: List<SceneNode>, b: HtmlBlockBounds): Boolean =
        existing.any { n ->
            n.x < b.x2 - 8f && n.x + n.width > b.x1 + 8f &&
                n.y < b.y2 - 8f && n.y + n.height > b.y1 + 8f
        }

    fun placeClearOf(
        existing: List<SceneNode>,
        created: List<SceneNode>,
        keepVisible: HtmlBlockBounds?
    ): List<SceneNode> {
        if (created.isEmpty()) return created
        val step = STEP
        val offs = ArrayList<Pair<Float, Float>>()
        for (c in -12..12) {
            for (rw in -16..16) offs.add(c * step to rw * step)
        }
        offs.sortWith(
            compareBy<Pair<Float, Float>> { max(abs(it.first), abs(it.second)) }
                .thenBy { it.first * it.first + it.second * it.second }
                .thenBy { it.second }
                .thenBy { it.first }
        )
        var fallback: List<SceneNode>? = null
        for ((dx, dy) in offs) {
            val moved = created.map { it.copy(x = it.x + dx, y = it.y + dy) }
            val b = boxOf(moved)
            if (hitsExisting(existing, b)) continue
            val fits = keepVisible == null ||
                (b.x1 >= keepVisible.x1 + 2f && b.y1 >= keepVisible.y1 + 2f &&
                    b.x2 <= keepVisible.x2 - 2f && b.y2 <= keepVisible.y2 - 2f)
            if (fits) return moved
            if (fallback == null) fallback = moved
        }
        val chosen = fallback ?: created
        if (keepVisible == null) return chosen
        val b = boxOf(chosen)
        val bw = keepVisible.x2 - keepVisible.x1
        val bh = keepVisible.y2 - keepVisible.y1
        val sx = if (b.x2 - b.x1 > bw) {
            (keepVisible.x1 + keepVisible.x2) / 2f - (b.x1 + b.x2) / 2f
        } else if (b.x1 < keepVisible.x1) keepVisible.x1 - b.x1
        else if (b.x2 > keepVisible.x2) keepVisible.x2 - b.x2
        else 0f
        val sy = if (b.y2 - b.y1 > bh) {
            (keepVisible.y1 + keepVisible.y2) / 2f - (b.y1 + b.y2) / 2f
        } else if (b.y1 < keepVisible.y1) keepVisible.y1 - b.y1
        else if (b.y2 > keepVisible.y2) keepVisible.y2 - b.y2
        else 0f
        return if (sx != 0f || sy != 0f) chosen.map { it.copy(x = it.x + sx, y = it.y + sy) } else chosen
    }

    fun buildHtmlBlockNode(
        recordId: String,
        recordName: String,
        artboardId: String,
        zone: HtmlBlockDropZone,
        existing: List<SceneNode>,
        benchoBlock: String? = null,
        artboard: Artboard? = null,
        fitClass: com.example.inkstudio.data.BlockFitClass = com.example.inkstudio.data.BlockFitClass.LAYOUT
    ): SceneNode {
        var nx = DEFAULT_X
        var ny = DEFAULT_Y
        var nw = DEFAULT_WIDTH
        var nh = DEFAULT_HEIGHT
        if (artboard != null) {
            if (fitClass == com.example.inkstudio.data.BlockFitClass.LAYOUT) {
                nw = artboard.width.coerceAtLeast(12f)
                nx = artboard.x
                nh = min(DEFAULT_HEIGHT, max(8f, artboard.height))
            } else {
                nw = min(DEFAULT_WIDTH, artboard.width.coerceAtLeast(12f))
                nx = artboard.x + (artboard.width - nw) / 2f
                nh = min(DEFAULT_HEIGHT, max(8f, artboard.height))
            }
            ny = (zone.centerY - nh / 2f).coerceIn(artboard.y, max(artboard.y, artboard.y + artboard.height - nh))
        }
        val base = SceneNode(
            id = VectorMath.uid("html"),
            name = recordName,
            type = NodeType.COMPONENT,
            x = nx,
            y = ny,
            width = nw,
            height = nh,
            // True block drop: no wrapper card or browser chrome around the
            // block; only the block's own code paints the node.
            fill = FillValue("transparent"),
            strokeHex = "transparent",
            strokeWidth = 0f,
            cornerRadius = 0f,
            htmlBlockId = recordId,
            benchoBlock = benchoBlock,
            artboardId = artboardId
        )
        // Web drops every block at the same board position (top 65, X -15).
        return base
    }
}
