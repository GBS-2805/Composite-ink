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
