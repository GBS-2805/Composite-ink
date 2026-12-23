package com.example.inkstudio.ui.canvas

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioUiState
import kotlin.math.max

/* ---------------------------------------------------- pen mode bar (Stage 2) */

/**
 * Pure state for the always-on PEN bar: Open needs 2 points, Close Path needs 3.
 * No Compose types so it runs on the JVM.
 */
data class PenBarState(val anchorCount: Int) {
    val hasDraft: Boolean get() = anchorCount > 0
    val canOpen: Boolean get() = anchorCount >= 2
    val canClose: Boolean get() = anchorCount >= 3

    /** Done commits an open path when there are enough points, else drops the draft. */
    val doneCommits: Boolean get() = canOpen

    /** At narrow widths the count drops the " pts" suffix so the bar fits. */
    fun countLabel(compact: Boolean): String = if (compact) "$anchorCount" else "$anchorCount pts"
}

/* ---------------------------------------------- text editing top bar (Stage 12) */

/**
 * Title of the top TEXT bar while a layer is edited, e.g. "Editing title".
 * Cards edit their title; text layers use their name; atoms edit block text.
 */
fun textBarLabel(node: SceneNode?): String = when {
    node == null -> "Editing text"
    node.type == NodeType.CARD -> "Editing title"
    else -> "Editing " + node.name.ifBlank { "text" }
}

const val ATOM_TEXT_BAR_LABEL: String = "Editing block text"

/**
 * While text is being edited (layer or block atom), the keyboard replaces the
 * bottom chrome: pills, dock, selection bar and quick bar hide.
 */
fun showsBottomChrome(state: StudioUiState): Boolean {
    if (state.editingTextNodeId != null) return false
    if (state.atomInlineEdit != null && state.activeSheet == null) return false
    return true
}

/* ------------------------------------------- first-run coach (Stage 11) */

/** A plain rectangle in dp-free pixels, so the placement helper stays pure. */
data class CoachRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
}

/**
 * Where the anchored coach card sits, relative to the screen top-left.
 * [arrowX] is the arrow tip inside the card (clamped so it never leaves the card).
 */
data class CoachPlacement(val left: Float, val top: Float, val arrowX: Float, val above: Boolean)

/**
 * Tools pill rectangle: the Add / Tools row spans the screen minus 14 dp side
 * padding and sits 74 dp above the navigation bar; the Tools pill is the right
 * pill (48 dp tall). [pillWidth] is the measured/estimated width of that pill.
 */
fun coachPillRect(screenW: Float, screenH: Float, navBottom: Float, pillWidth: Float, gap: Float = 14f, bottom: Float = 74f, pillHeight: Float = 48f): CoachRect {
    val right = screenW - gap
    val bottomEdge = screenH - navBottom - bottom
    return CoachRect(left = right - pillWidth, top = bottomEdge - pillHeight, right = right, bottom = bottomEdge)
}

/**
 * Card position above the ringed pill, clamped inside the screen. The arrow
 * points at the pill centre and stays within the card's rounded corners.
 */
fun coachCardPlacement(pill: CoachRect, screenW: Float, screenH: Float, cardW: Float, cardH: Float, margin: Float = 12f, gap: Float = 14f): CoachPlacement {
    val left = (pill.centerX - cardW / 2f).coerceIn(margin, max(margin, screenW - margin - cardW))
    val aboveTop = pill.top - gap - cardH
    val above = aboveTop >= margin
    val top = if (above) aboveTop else (pill.bottom + gap).coerceAtMost(max(margin, screenH - margin - cardH))
    val arrowX = (pill.centerX - left).coerceIn(22f, max(22f, cardW - 22f))
    return CoachPlacement(left = left, top = top, arrowX = arrowX, above = above)
}

/** "Step 2 of 3" label for the anchored coach. */
fun coachStepLabel(page: Int, total: Int = 3): String = "Step ${(page + 1).coerceIn(1, total)} of $total"

/** Next button text: Next until the last step, then Done. */
fun coachNextLabel(page: Int, total: Int = 3): String = if (page >= total - 1) "Done" else "Next"

/* ------------------------------------------- nudge pad auto-dodge (Round 3) */

/** Screen corner where the floating nudge pad can dock to avoid live HTML WebViews. */
enum class NudgePadCorner {
    BOTTOM_END,
    BOTTOM_START,
    TOP_END,
    TOP_START;

    fun flipHorizontal(): NudgePadCorner = when (this) {
        BOTTOM_END -> BOTTOM_START
        BOTTOM_START -> BOTTOM_END
        TOP_END -> TOP_START
        TOP_START -> TOP_END
    }

    val isEnd: Boolean get() = this == BOTTOM_END || this == TOP_END
    val isBottom: Boolean get() = this == BOTTOM_END || this == BOTTOM_START
}

/** Axis-aligned intersection area between two rects, or 0 when disjoint. */
fun rectOverlapArea(a: CoachRect, b: CoachRect): Float {
    val ox = (minOf(a.right, b.right) - maxOf(a.left, b.left)).coerceAtLeast(0f)
    val oy = (minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)).coerceAtLeast(0f)
    return ox * oy
}

/**
 * Computes candidate corner rect in container pixel coordinates for the nudge pad.
 */
fun nudgePadRectForCorner(
    corner: NudgePadCorner,
    containerW: Float,
    containerH: Float,
    padW: Float,
    padH: Float,
    sideMargin: Float,
    topSafe: Float,
    bottomSafe: Float
): CoachRect {
    val left = if (corner.isEnd) (containerW - sideMargin - padW).coerceAtLeast(sideMargin) else sideMargin
    val top = if (corner.isBottom) (containerH - bottomSafe - padH).coerceAtLeast(topSafe) else topSafe
    return CoachRect(left, top, left + padW, top + padH)
}

/**
 * Picks the clearest corner for the nudge pad so it stays off live HTML blocks
 * (AndroidView/WebView paints above Compose overlays). Prefers [preferred] on ties.
 */
fun chooseNudgePadCorner(
    containerW: Float,
    containerH: Float,
    padW: Float,
    padH: Float,
    sideMargin: Float,
    topSafe: Float,
    bottomSafe: Float,
    liveBlockRects: List<CoachRect>,
    preferred: NudgePadCorner = NudgePadCorner.BOTTOM_END
): NudgePadCorner {
    if (liveBlockRects.isEmpty() || containerW <= 0f || containerH <= 0f) return preferred
    val order = buildList {
        add(preferred)
        listOf(
            NudgePadCorner.BOTTOM_END,
            NudgePadCorner.BOTTOM_START,
            NudgePadCorner.TOP_END,
            NudgePadCorner.TOP_START
        ).forEach { if (it !in this) add(it) }
    }
    var bestCorner = preferred
    var bestOverlap = Float.MAX_VALUE
    for (corner in order) {
        val candidate = nudgePadRectForCorner(
            corner, containerW, containerH, padW, padH, sideMargin, topSafe, bottomSafe
        )
        var totalOverlap = 0f
        for (block in liveBlockRects) {
            totalOverlap += rectOverlapArea(candidate, block)
        }
        if (totalOverlap == 0f) return corner
        if (totalOverlap < bestOverlap - 1f) {
            bestOverlap = totalOverlap
            bestCorner = corner
        }
    }
    return bestCorner
}

/**
 * Maps visible live HTML block nodes onto container pixel rectangles using the exact
 * CanvasGestures world-to-screen transform.
 */
fun liveBlockScreenRects(
    nodes: List<SceneNode>,
    artboardId: String,
    boardX: Float,
    boardY: Float,
    boardW: Float,
    boardH: Float,
    panX: Float,
    panY: Float,
    zoom: Float,
    canvasW: Float,
    canvasH: Float,
    padMarginPx: Float = 8f
): List<CoachRect> {
    if (canvasW <= 0f || canvasH <= 0f) return emptyList()
    val z = if (kotlin.math.abs(zoom) < 1e-4f) 1f else zoom
    val boardCx = boardX + boardW / 2f
    val boardCy = boardY + boardH / 2f
    return nodes.mapNotNull { n ->
        val owner = n.artboardId.ifBlank { artboardId }
        if (owner != artboardId || !n.visible || n.htmlBlockId.isNullOrBlank()) return@mapNotNull null
        val left = canvasW / 2f + panX + (n.x - boardCx) * z - padMarginPx
        val top = canvasH / 2f + panY + (n.y - boardCy) * z - padMarginPx
        val right = left + max(2f, n.width) * z + padMarginPx * 2f
        val bottom = top + max(2f, n.height) * z + padMarginPx * 2f
        CoachRect(left, top, right, bottom)
    }
}
