package com.example.inkstudio.ui.canvas

import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.engine.touch.GestureRouter
import com.example.inkstudio.engine.touch.RouterAction
import com.example.inkstudio.engine.touch.RouterNode
import com.example.inkstudio.engine.touch.RouterTool
import com.example.inkstudio.engine.touch.SpacingAxis
import com.example.inkstudio.engine.touch.SpacingBox
import com.example.inkstudio.engine.touch.SpacingMath
import com.example.inkstudio.engine.touch.TouchBounds
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockAtom
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.PinnedGuide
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

/** Long-press delay before the one-finger quick menu opens. */
const val LONG_PRESS_MS = 450L

/** Finger movement in dp that cancels the long-press timer. */
const val LONG_PRESS_SLOP_DP = 8f

/** Touch target diameter in dp around each selection corner and the rotate knob. */
const val SELECTION_HANDLE_HIT_DP = 48f

/**
 * Top chrome, in dp below the safe-area top inset. The canvas reserves the full
 * height, so the board bar never covers canvas content.
 */
const val SITE_CHROME_ROW_HEIGHT_DP = 46f
const val SITE_CHROME_HEIGHT_DP = SITE_CHROME_ROW_HEIGHT_DP + 1f
const val BOARD_HEADER_HEIGHT_DP = 48f
const val STUDIO_TOP_CHROME_DP = SITE_CHROME_HEIGHT_DP + BOARD_HEADER_HEIGHT_DP

/**
 * Bottom chrome slots, in dp above the navigation-bar inset. One owner per slot:
 * the page pill shares the Add / Tools row, and the selection bars sit above it.
 */
const val ADD_TOOLS_BOTTOM_DP = 74f
const val ADD_TOOLS_ROW_HEIGHT_DP = 48f
const val SELECTION_BAR_BOTTOM_DP = 128f
const val MULTI_SELECT_BAR_BOTTOM_DP = 188f
/** Visual heights of the two selection bars, without their bottom offset. */
const val SELECTION_BAR_HEIGHT_DP = 56f
const val MULTI_SELECT_BAR_HEIGHT_DP = 52f
/** Gap kept above the bar in the same slot. */
const val BOTTOM_BAR_GAP_DP = 8f
const val TESTER_TAB_BOTTOM_DP = ADD_TOOLS_BOTTOM_DP + ADD_TOOLS_ROW_HEIGHT_DP + BOTTOM_BAR_GAP_DP
const val TESTER_TAB_SELECTED_BOTTOM_DP = SELECTION_BAR_BOTTOM_DP + SELECTION_BAR_HEIGHT_DP + BOTTOM_BAR_GAP_DP
const val TESTER_TAB_MULTI_BOTTOM_DP = MULTI_SELECT_BAR_BOTTOM_DP + MULTI_SELECT_BAR_HEIGHT_DP + BOTTOM_BAR_GAP_DP

/** Real layout values of ArtboardSwitcherStrip in canvas-local dp (single source of truth). */
const val ARTBOARD_SWITCHER_TOP_PADDING_DP = 8f
const val ARTBOARD_SWITCHER_VERTICAL_PADDING_DP = 2f
const val ARTBOARD_SWITCHER_CHIP_HEIGHT_DP = 48f
const val ARTBOARD_SWITCHER_BOTTOM_GAP_DP = 4f
const val CANVAS_TOP_GUARD_DP =
    ARTBOARD_SWITCHER_TOP_PADDING_DP +
        ARTBOARD_SWITCHER_VERTICAL_PADDING_DP * 2f +
        ARTBOARD_SWITCHER_CHIP_HEIGHT_DP +
        ARTBOARD_SWITCHER_BOTTOM_GAP_DP

/** Move grip pill geometry (dp in screen space). */
const val MOVE_GRIP_WIDTH_DP = 72f
const val MOVE_GRIP_HEIGHT_DP = 26f
const val MOVE_GRIP_TOP_OFFSET_DP = 74f
const val MOVE_GRIP_BOTTOM_GAP_DP = 14f

/** Rotate knob geometry (dp in screen space). */
const val ROTATE_KNOB_OFFSET_DP = 24f
const val ROTATE_KNOB_VISUAL_RADIUS_DP = 6.5f

/** Pinned ruler guide handle Box size (dp in screen space). */
const val PINNED_GUIDE_HANDLE_SIZE_DP = 48f
const val PINNED_GUIDE_HANDLE_HALF_DP = PINNED_GUIDE_HANDLE_SIZE_DP / 2f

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

    /** Canvas-local top of the device frame band: clears the switcher pill row. */
    const val DEVICE_BAND_TOP = 78f
    /** Screen space kept under the frame: the hint chip, the Add/Tools row and the bottom bar. */
    const val DEVICE_BOTTOM_ROOM = 250f

    /**
     * Fits the active page in the measured canvas box. The top and bottom chrome
     * sit inside the canvas, so one band is reserved for them: below the switcher
     * pill row ([DEVICE_BAND_TOP]) and above the hint chip, Add/Tools row and
     * bottom bar ([DEVICE_BOTTOM_ROOM]). All numbers are canvas-local dp.
     */
    fun fitBoard(canvasWidth: Float, canvasHeight: Float, artboard: Artboard): CanvasViewport {
        val vw = max(1f, canvasWidth)
        val band = max(1f, canvasHeight - DEVICE_BOTTOM_ROOM - DEVICE_BAND_TOP)
        // Fit the whole device (bezel, buttons, laptop deck), not just the screen.
        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)
        val m = frame?.let { DeviceFrames.margins(it) }
        val frameW = artboard.width + (m?.left ?: 0f) + (m?.right ?: 0f)
        val frameH = artboard.height + (m?.top ?: 0f) + (m?.bottom ?: 0f)
        // Low floor so wide laptop mockups still fit whole on a phone-width canvas.
        val zoom = VectorMath.clamp(
            min(
                (vw - 24f) / max(1f, frameW),
                band / max(1f, frameH)
            ),
            0.15f,
            2.2f
        )
        // Centre the artboard (and its frame, if any) inside the band.
        val panY = if (m != null) {
            val outerTop = DEVICE_BAND_TOP + (band - zoom * frameH) / 2f
            outerTop - canvasHeight / 2f + zoom * (artboard.height / 2f + m.top)
        } else {
            DEVICE_BAND_TOP + band / 2f - canvasHeight / 2f
        }
        return CanvasViewport(
            panX = if (m != null) -((m.right - m.left) / 2f) * zoom else 0f,
            panY = panY,
            zoom = zoom,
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
data class AtomsPillPlacement(val left: Float, val top: Float, val width: Float, val height: Float) {
    fun toRect(): CanvasRect = CanvasRect(left, top, left + width, top + height)
}

data class MoveGripPlacement(
    val left: Float,
    val top: Float,
    val width: Float = MOVE_GRIP_WIDTH_DP,
    val height: Float = MOVE_GRIP_HEIGHT_DP,
    val flippedBelow: Boolean = false
) {
    fun toRect(): CanvasRect = CanvasRect(left, top, left + width, top + height)
}

const val ATOMS_PILL_WIDTH_DP = 52f
const val ATOMS_PILL_HEIGHT_DP = 24f

private fun rectsOverlap(a: CanvasRect, b: CanvasRect, gap: Float = 0f): Boolean =
    a.left - gap < b.right && a.right + gap > b.left &&
        a.top - gap < b.bottom && a.bottom + gap > b.top

private fun nodeLocalToWorldPoint(node: SceneNode, localX: Float, localY: Float): CanvasPoint {
    val cx = node.x + node.width / 2f
    val cy = node.y + node.height / 2f
    val dx = localX - node.width / 2f
    val dy = localY - node.height / 2f
    val rad = VectorMath.degToRad(node.rotation)
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return CanvasPoint(cx + dx * c - dy * s, cy + dx * s + dy * c)
}

private fun nodeScreenBounds(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float
): CanvasRect {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for ((lx, ly) in listOf(
        0f to 0f,
        node.width to 0f,
        node.width to node.height,
        0f to node.height
    )) {
        val p = canvasWorldToScreen(
            nodeLocalToWorldPoint(node, lx, ly),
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
    return CanvasRect(minX, minY, maxX, maxY)
}

/**
 * Effective node-local Y of the rotate knob, in world units. When the block sits
 * close enough to the top guard (ArtboardSwitcherStrip) that the knob's usual
 * spot (-ROTATE_KNOB_OFFSET_DP / zoom) would fall behind it, the knob is pushed
 * down to the guard so it stays visible and draggable.
 */
fun effectiveRotateKnobLocalY(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): Float {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val blockTopScreenY = canvasWorldToScreen(
        CanvasPoint(node.x, node.y), viewport, artboard, canvasWidth, canvasHeight
    ).y
    val threshold = (topGuardDp - blockTopScreenY) / zoom
    val clampedThreshold = min(0f, threshold)
    return max(clampedThreshold, -ROTATE_KNOB_OFFSET_DP / zoom)
}

/** Effective rotate-knob offset in screen dp (0..ROTATE_KNOB_OFFSET_DP). */
fun effectiveRotateKnobOffsetDp(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): Float {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val localY = effectiveRotateKnobLocalY(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp)
    return (-localY * zoom).coerceIn(0f, ROTATE_KNOB_OFFSET_DP)
}

/** Screen-dp bounding box of the rotate knob circle plus optional padding. */
fun rotateKnobScreenRect(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    extraPaddingDp: Float = 4f,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): CanvasRect {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val localY = effectiveRotateKnobLocalY(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp)
    val centerWorld = nodeLocalToWorldPoint(node, node.width / 2f, localY)
    val centerScreen = canvasWorldToScreen(centerWorld, viewport, artboard, canvasWidth, canvasHeight)
    val r = ROTATE_KNOB_VISUAL_RADIUS_DP + extraPaddingDp
    return CanvasRect(centerScreen.x - r, centerScreen.y - r, centerScreen.x + r, centerScreen.y + r)
}

/**
 * Placement for the 72 x 26 dp live-block move grip pill.
 * Keeps the pill above the rotate knob (-74..-48 dp) when below [topGuardDp],
 * otherwise flips it cleanly below the selected block so ArtboardSwitcherStrip
 * never covers it at Fit zoom.
 */
fun moveGripPlacement(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): MoveGripPlacement {
    val topCenter = canvasWorldToScreen(
        nodeLocalToWorldPoint(node, node.width / 2f, 0f),
        viewport,
        artboard,
        canvasWidth,
        canvasHeight
    )
    val naturalLeft = topCenter.x - MOVE_GRIP_WIDTH_DP / 2f
    val naturalTop = topCenter.y - MOVE_GRIP_TOP_OFFSET_DP
    if (naturalTop >= topGuardDp) {
        return MoveGripPlacement(
            left = naturalLeft,
            top = naturalTop,
            width = MOVE_GRIP_WIDTH_DP,
            height = MOVE_GRIP_HEIGHT_DP,
            flippedBelow = false
        )
    }
    val bottomCenter = canvasWorldToScreen(
        nodeLocalToWorldPoint(node, node.width / 2f, node.height),
        viewport,
        artboard,
        canvasWidth,
        canvasHeight
    )
    val maxLeft = maxOf(8f, canvasWidth - MOVE_GRIP_WIDTH_DP - 8f)
    val minTop = topGuardDp
    val maxTop = maxOf(minTop, canvasHeight - MOVE_GRIP_HEIGHT_DP - 8f)
    val flippedLeft = (bottomCenter.x - MOVE_GRIP_WIDTH_DP / 2f).coerceIn(8f, maxLeft)
    val flippedTop = (bottomCenter.y + MOVE_GRIP_BOTTOM_GAP_DP).coerceIn(minTop, maxTop)
    return MoveGripPlacement(
        left = flippedLeft,
        top = flippedTop,
        width = MOVE_GRIP_WIDTH_DP,
        height = MOVE_GRIP_HEIGHT_DP,
        flippedBelow = true
    )
}

/**
 * Computes the screen-dp center of a 48 x 48 dp pinned ruler guide handle.
 * Clamps inside the canvas and strictly below [topGuardDp], then nudges past
 * any colliding [avoidRects] (rotate knob, move grip, ATOMS pill, or earlier handles).
 */
fun pinnedGuideHandleCenter(
    guide: PinnedGuide,
    artboard: Artboard,
    viewport: CanvasViewport,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP,
    avoidRects: List<CanvasRect> = emptyList()
): CanvasPoint {
    val handleWorld = if (guide.isVertical) {
        CanvasPoint(artboard.x + guide.position, artboard.y)
    } else {
        CanvasPoint(artboard.x, artboard.y + guide.position)
    }
    val raw = canvasWorldToScreen(handleWorld, viewport, artboard, canvasWidth, canvasHeight)
    val minX = PINNED_GUIDE_HANDLE_HALF_DP + 4f
    val maxX = maxOf(minX, canvasWidth - PINNED_GUIDE_HANDLE_HALF_DP - 4f)
    val minY = topGuardDp + PINNED_GUIDE_HANDLE_HALF_DP
    val maxY = maxOf(minY, canvasHeight - PINNED_GUIDE_HANDLE_HALF_DP - 8f)

    var cx = raw.x.coerceIn(minX, maxX)
    var cy = raw.y.coerceIn(minY, maxY)
    if (avoidRects.isEmpty()) return CanvasPoint(cx, cy)

    fun boxAt(x: Float, y: Float): CanvasRect = CanvasRect(
        x - PINNED_GUIDE_HANDLE_HALF_DP,
        y - PINNED_GUIDE_HANDLE_HALF_DP,
        x + PINNED_GUIDE_HANDLE_HALF_DP,
        y + PINNED_GUIDE_HANDLE_HALF_DP
    )

    // Keep vertical handles on their guide line and push down past obstacles;
    // keep horizontal handles on their guide line and push right past obstacles.
    repeat(avoidRects.size + 1) {
        val box = boxAt(cx, cy)
        val hit = avoidRects.firstOrNull { rectsOverlap(box, it, gap = 2f) } ?: return CanvasPoint(cx, cy)
        if (guide.isVertical) {
            val downY = hit.bottom + PINNED_GUIDE_HANDLE_HALF_DP + 4f
            if (downY <= maxY) {
                cy = downY
            } else {
                val rightX = hit.right + PINNED_GUIDE_HANDLE_HALF_DP + 4f
                val leftX = hit.left - PINNED_GUIDE_HANDLE_HALF_DP - 4f
                cx = when {
                    rightX <= maxX -> rightX
                    leftX >= minX -> leftX
                    else -> cx
                }
                return CanvasPoint(cx, cy)
            }
        } else {
            val rightX = hit.right + PINNED_GUIDE_HANDLE_HALF_DP + 4f
            if (rightX <= maxX) {
                cx = rightX
            } else {
                val downY = hit.bottom + PINNED_GUIDE_HANDLE_HALF_DP + 4f
                if (downY <= maxY) cy = downY else return CanvasPoint(cx, cy)
            }
        }
    }
    return CanvasPoint(cx, cy)
}

fun atomsPillPlacement(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): AtomsPillPlacement {
    val blockRect = nodeScreenBounds(node, viewport, artboard, canvasWidth, canvasHeight)
    val knobRect = rotateKnobScreenRect(node, viewport, artboard, canvasWidth, canvasHeight, extraPaddingDp = 6f, topGuardDp = topGuardDp)
    val gripRect = moveGripPlacement(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp).toRect()
    val obstacles = listOf(knobRect, gripRect)

    val boardTop = canvasWorldToScreen(
        CanvasPoint(artboard.x, artboard.y),
        viewport,
        artboard,
        canvasWidth,
        canvasHeight
    )
    // Stay below both the artboard tag row and ArtboardSwitcherStrip top guard.
    val tagTop = maxOf(boardTop.y - 26f, topGuardDp)
    val minTop = maxOf(tagTop + 24f + 10f, topGuardDp)
    val maxLeft = maxOf(8f, canvasWidth - ATOMS_PILL_WIDTH_DP - 8f)
    val maxTop = maxOf(minTop, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f)

    fun rectFor(left: Float, top: Float): CanvasRect =
        CanvasRect(left, top, left + ATOMS_PILL_WIDTH_DP, top + ATOMS_PILL_HEIGHT_DP)

    fun isClearOfControls(rect: CanvasRect, gap: Float = 4f): Boolean =
        rect.top >= topGuardDp - 0.01f && obstacles.none { rectsOverlap(rect, it, gap) }

    val naturalLeft = (blockRect.left + 30f).coerceIn(8f, maxLeft)
    val naturalTop = blockRect.top - 30f
    val clampedNaturalTop = naturalTop.coerceIn(minTop, maxTop)
    val naturalRect = rectFor(naturalLeft, clampedNaturalTop)
    val naturalOverlapsBlock = rectsOverlap(naturalRect, blockRect)

    if (naturalTop >= minTop && !naturalOverlapsBlock && isClearOfControls(naturalRect)) {
        return AtomsPillPlacement(naturalLeft, clampedNaturalTop, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
    }

    val tagLabel = (artboard.name.split(' ').firstOrNull() ?: "AB").uppercase()
    val chipW = maxOf(16f + tagLabel.length * 6.2f, 48f)
    val afterChips = (boardTop.x + chipW + 6f + 24f + 8f).coerceIn(8f, maxLeft)
    val aboveTop = (blockRect.top - ATOMS_PILL_HEIGHT_DP - 8f).coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f))
    val belowTop = (blockRect.bottom + 8f).coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f))
    val belowGripTop = (gripRect.bottom + 8f).coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f))

    val candidates = listOf(
        // Preferred left/right spots above the block (never covering the centered knob)
        (blockRect.left).coerceIn(8f, maxLeft) to aboveTop,
        (blockRect.right - ATOMS_PILL_WIDTH_DP).coerceIn(8f, maxLeft) to aboveTop,
        // Beside the top edge of the block
        (blockRect.right + 8f).coerceIn(8f, maxLeft) to blockRect.top.coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f)),
        (blockRect.left - ATOMS_PILL_WIDTH_DP - 8f).coerceIn(8f, maxLeft) to blockRect.top.coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f)),
        // After left tag chips (below topGuardDp)
        afterChips to tagTop.coerceIn(topGuardDp, maxOf(topGuardDp, canvasHeight - ATOMS_PILL_HEIGHT_DP - 8f)),
        // Below the block on corners (clear of flipped grip pill)
        (blockRect.left).coerceIn(8f, maxLeft) to belowTop,
        (blockRect.right - ATOMS_PILL_WIDTH_DP).coerceIn(8f, maxLeft) to belowTop,
        // Below the flipped grip pill
        (blockRect.left).coerceIn(8f, maxLeft) to belowGripTop,
        (blockRect.right - ATOMS_PILL_WIDTH_DP).coerceIn(8f, maxLeft) to belowGripTop,
        ((blockRect.left + blockRect.right - ATOMS_PILL_WIDTH_DP) / 2f).coerceIn(8f, maxLeft) to belowGripTop,
        // Far edges below top guard as last resort
        8f to aboveTop,
        maxLeft to aboveTop
    )

    // First pass: completely clear of block, knob, grip, and top guard.
    for ((lx, ty) in candidates) {
        val r = rectFor(lx, ty)
        if (!rectsOverlap(r, blockRect) && isClearOfControls(r, gap = 4f)) {
            return AtomsPillPlacement(lx, ty, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
        }
    }
    // Second pass: clear of knob, grip, and top guard (allow sitting over the block edge).
    for ((lx, ty) in candidates) {
        val r = rectFor(lx, ty)
        if (isClearOfControls(r, gap = 2f)) {
            return AtomsPillPlacement(lx, ty, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
        }
    }
    // Third pass: guaranteed clear of knob and top guard.
    for ((lx, ty) in candidates) {
        val r = rectFor(lx, ty)
        if (r.top >= topGuardDp - 0.01f && !rectsOverlap(r, knobRect, gap = 2f)) {
            return AtomsPillPlacement(lx, ty, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
        }
    }
    return AtomsPillPlacement(naturalLeft, clampedNaturalTop, ATOMS_PILL_WIDTH_DP, ATOMS_PILL_HEIGHT_DP)
}

/** True when a canvas touch at ([x], [y]) dp lands on the ATOMS pill. */
fun atomsPillContains(
    node: SceneNode,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    x: Float,
    y: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP
): Boolean {
    val place = atomsPillPlacement(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp)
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
    val snapThreshold: Float = 6f,
    val layoutGrids: List<com.example.inkstudio.model.LayoutGrid> = emptyList(),
    val blockContentBox: Map<String, com.example.inkstudio.model.BlockContentBox> = emptyMap(),
    val blockFit: Map<String, com.example.inkstudio.data.BlockFitClass> = emptyMap(),
    val isEditingText: Boolean = false,
    val isPlaying: Boolean = false,
    /** The on-canvas nudge pad hides the live block move grip; see [liveBlockChromeHit]. */
    val nudgePadVisible: Boolean = false,
    val penDraftAnchors: List<PathAnchor> = emptyList(),
    /** Phase H1: lasso mode, "freehand" or "polygon". */
    val lassoMode: String = "freehand",
    val atomModeNodeId: String? = null,
    val blockAtoms: Map<String, List<BlockAtom>> = emptyMap(),
    val blockAtomNatH: Map<String, Float> = emptyMap(),
    /** Job 363: metadata of the frame on screen; hit bounds come from it when present. */
    val renderMeta: com.example.inkstudio.engine.RenderMetadata? = null
)

sealed class CanvasGestureAction {
    data class SetViewport(val viewport: CanvasViewport) : CanvasGestureAction()
    data class Select(val ids: List<String>) : CanvasGestureAction()
    /** Phase F: long-press adds the hit item to the selection or removes it from it. */
    data class ToggleSelection(val ids: List<String>, val add: Boolean) : CanvasGestureAction()
    data class SelectAnchor(val index: Int) : CanvasGestureAction()
    data class SetNodes(val nodes: List<SceneNode>, val recordHistory: Boolean) : CanvasGestureAction()
    data class SetGuides(val guides: List<SmartGuide>) : CanvasGestureAction()
    data class SetMarquee(val rect: CanvasRect?) : CanvasGestureAction()
    /** Phase H1: live lasso loop in world coords; null clears it. */
    data class SetLassoPath(val points: List<CanvasPoint>?) : CanvasGestureAction()
    /** Phase H1: one polygon lasso vertex (a tap in polygon mode). */
    data class LassoPolygonPoint(val x: Float, val y: Float) : CanvasGestureAction()
    /** Phase H1: the lasso loop is closed; apply the selection. */
    data class CommitLasso(val points: List<CanvasPoint>) : CanvasGestureAction()
    /** Phase H1: live pencil or brush stroke in world coords; null clears it. */
    data class SetFreehandStroke(val points: List<CanvasPoint>?) : CanvasGestureAction()
    /** Phase H1: a pencil or brush stroke is finished. */
    data class CommitFreehandStroke(val points: List<CanvasPoint>) : CanvasGestureAction()
    /** Phase H1: magic wand tap at a world point. */
    data class WandAt(val x: Float, val y: Float) : CanvasGestureAction()
    /** Phase H1: paint bucket tap at a world point. */
    data class BucketAt(val x: Float, val y: Float) : CanvasGestureAction()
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
    data class ShowQuickMenu(val kind: CanvasQuickMenuKind, val x: Float, val y: Float) : CanvasGestureAction()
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
    /** Phase H1: pencil / brush stroke in progress. */
    FREEHAND,
    /** Phase H1: freehand lasso loop in progress. */
    LASSO,
    /** Phase H1: polygon lasso, waiting for taps. */
    LASSO_POLYGON,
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

    private data class LongPressHold(
        val pointerId: Int,
        val timeMs: Long,
        val x: Float,
        val y: Float,
        var fired: Boolean = false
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
    /** Phase H1: world points of the pencil, brush or lasso loop in progress. */
    private val strokePoints = mutableListOf<CanvasPoint>()
    private var draftCurrent: CanvasPoint? = null
    private var lastTap = TapRecord()
    private var lastAnchorTap = AnchorTapRecord()
    private var longPressHold: LongPressHold? = null

    // Phase 0 settled touch model: the Select tool's one-finger routing goes
    // through the pure GestureRouter. Handles, Direct Select, pen and live-block
    // chrome stay in this machine.
    private val touchRouter = GestureRouter()
    private var routerActive = false
    private var routerPanBase: CanvasViewport? = null
    // Screen dp point where the pan actually starts (just past the touch slop).
    private var routerPanAnchorScreen: CanvasPoint? = null
    private var routerPanX = 0f
    private var routerPanY = 0f
    private var routerDragBase: List<SceneNode>? = null
    private var routerDragIds: List<String> = emptyList()
    private var routerDx = 0f
    private var routerDy = 0f
    private var routerHistoryRecorded = false
    private var routerPendingSelect: List<String>? = null

    val mode: CanvasGestureMode get() = interaction.mode
    val pointerCount: Int get() = pointers.size

    /**
     * A6: when true, a long-press on a block selects it (if needed) and calls [onBlockContextMenu]
     * with the node id and the screen-px touch point, so the host can open the contextual chip
     * row ([BlockContextMenu]) above the block. Off by default, so existing gesture tests and
     * callers keep the old rule; a multi-selection (2+ selected) still keeps the long-press
     * add/remove toggle.
     */
    var blockContextMenuEnabled: Boolean = false
    var onBlockContextMenu: ((nodeId: String, x: Float, y: Float) -> Unit)? = null

    /** Clears transient pointer and interaction state. */
    fun reset() {
        pointers.clear()
        multiTouchStart = null
        interaction = Interaction()
        marquee = null
        strokePoints.clear()
        draftCurrent = null
        lastTap = TapRecord()
        lastAnchorTap = AnchorTapRecord()
        longPressHold = null
        touchRouter.reset()
        routerActive = false
        beginRouterGesture()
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
            if (routerActive) {
                // Two fingers anywhere always pan: roll back a routed drag and
                // switch the router to pinch/pan mode.
                routerDragBase?.let { base ->
                    val ids = routerDragIds.toSet()
                    if (ids.isNotEmpty()) actions += CanvasGestureAction.SetNodes(base, recordHistory = false)
                }
                // The router works in screen dp so a pan delta never depends on the
                // (one frame behind) viewport state.
                touchRouter.down(
                    RouterTool.SELECT, p.x, p.y, pointerId, timeMs, routerNodes(ctx), ctx.selectedIds
                )
                beginRouterGesture()
            }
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
            strokePoints.clear()
            draftCurrent = null
            longPressHold = null
            actions += CanvasGestureAction.SetMarquee(null)
            actions += CanvasGestureAction.SetLassoPath(null)
            actions += CanvasGestureAction.SetFreehandStroke(null)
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
            // The page is drawn through its measured content box: the box
            // (box.x, box.y, box.w) maps to the node rectangle. Atoms are in
            // page CSS pixels, so undo that mapping before the hit test.
            val box = ctx.blockContentBox[node.id]
            val boxX = box?.x ?: 0f
            val boxY = box?.y ?: 0f
            val boxW = (box?.w ?: 520f).coerceAtLeast(1f)
            val fx = local.x / max(1f, node.width)
            val fy = local.y / max(1f, node.width)
            val ux = boxX + fx * boxW
            val uy = boxY + fy * boxW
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
        val liveChrome = if (singleSel != null && !singleSel.htmlBlockId.isNullOrBlank() &&
            ctx.activeTool == ToolId.SELECT && !ctx.isPlaying
        ) {
            liveBlockChromeHit(
                singleSel, p.x, p.y, ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight,
                gripEnabled = !ctx.nudgePadVisible
            )
        } else {
            LiveBlockChrome.NONE
        }
        // Rotate knob always wins over the ATOMS pill so touching the visible knob rotates.
        if (singleSel != null && !singleSel.htmlBlockId.isNullOrBlank() && liveChrome != LiveBlockChrome.ROTATE) {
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

        if (singleSel != null && !singleSel.htmlBlockId.isNullOrBlank() &&
            ctx.activeTool == ToolId.SELECT && !ctx.isPlaying
        ) {
            if (liveChrome == LiveBlockChrome.MOVE_GRIP || liveChrome == LiveBlockChrome.MOVE_BAND) {
                interaction = Interaction(
                    mode = CanvasGestureMode.MOVE,
                    startScreen = p,
                    startWorld = wp,
                    startViewport = ctx.viewport,
                    initialNodes = ctx.nodes,
                    selection = listOf(singleSel.id)
                )
                return actions
            }
        }

        if (ctx.activeTool == ToolId.EYEDROPPER) {
            hitTestNode(ctx, wp)?.let { actions += CanvasGestureAction.SampleNode(it.id) }
            actions += CanvasGestureAction.ReturnToSelect
            interaction = Interaction()
            return actions
        }

        // Phase H1: magic wand and paint bucket act on the tapped point. They never pan or select.
        if (ctx.activeTool == ToolId.MAGIC_WAND) {
            actions += CanvasGestureAction.WandAt(wp.x, wp.y)
            interaction = Interaction()
            return actions
        }
        if (ctx.activeTool == ToolId.BUCKET) {
            actions += CanvasGestureAction.BucketAt(wp.x, wp.y)
            interaction = Interaction()
            return actions
        }

        // Phase H1: lasso and freehand tools draw one finger; two fingers still pinch-pan.
        if (ctx.activeTool == ToolId.LASSO) {
            strokePoints.clear()
            strokePoints += wp
            val polygon = ctx.lassoMode == "polygon"
            interaction = Interaction(
                mode = if (polygon) CanvasGestureMode.LASSO_POLYGON else CanvasGestureMode.LASSO,
                startScreen = p,
                startWorld = wp,
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            if (!polygon) actions += CanvasGestureAction.SetLassoPath(listOf(wp))
            return actions
        }
        if (ctx.activeTool == ToolId.PENCIL || ctx.activeTool == ToolId.BRUSH) {
            strokePoints.clear()
            strokePoints += wp
            actions += CanvasGestureAction.SetFreehandStroke(listOf(wp))
            interaction = Interaction(
                mode = CanvasGestureMode.FREEHAND,
                startScreen = p,
                startWorld = wp,
                startViewport = ctx.viewport,
                initialNodes = ctx.nodes,
                selection = ctx.selectedIds
            )
            return actions
        }

        longPressHold = if (pointers.size == 1 && ctx.activeTool == ToolId.SELECT && !ctx.isPlaying) {
            LongPressHold(pointerId, timeMs, x, y)
        } else null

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

        // Phase H2: the Crop tool drags its frame handles in VectorCanvasView; the machine draws nothing.
        if (ctx.activeTool == ToolId.CROP) {
            interaction = Interaction()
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
                val hitRadius = (SELECTION_HANDLE_HIT_DP / 2f) / zoom
                val knobLocalY = effectiveRotateKnobLocalY(
                    singleSelected, ctx.viewport, ctx.artboard,
                    ctx.canvasWidth, ctx.canvasHeight
                )
                val rotHandle = CanvasPoint(singleSelected.width / 2f, knobLocalY)
                val corners = listOf(
                    "nw" to CanvasPoint(0f, 0f),
                    "ne" to CanvasPoint(singleSelected.width, 0f),
                    "se" to CanvasPoint(singleSelected.width, singleSelected.height),
                    "sw" to CanvasPoint(0f, singleSelected.height)
                )
                var bestMode: CanvasGestureMode? = null
                var bestCorner: String? = null
                var bestDist = Float.MAX_VALUE
                val rotDist = hypot(lp.x - rotHandle.x, lp.y - rotHandle.y)
                if (rotDist <= hitRadius) {
                    bestMode = CanvasGestureMode.ROTATE
                    bestDist = rotDist
                }
                for ((name, point) in corners) {
                    val d = hypot(lp.x - point.x, lp.y - point.y)
                    if (d <= hitRadius && d < bestDist) {
                        bestMode = CanvasGestureMode.RESIZE
                        bestCorner = name
                        bestDist = d
                    }
                }
                if (bestMode == CanvasGestureMode.ROTATE) {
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
                if (bestMode == CanvasGestureMode.RESIZE && bestCorner != null) {
                    interaction = Interaction(
                        mode = CanvasGestureMode.RESIZE,
                        startScreen = p,
                        startWorld = wp,
                        startViewport = ctx.viewport,
                        initialNodes = ctx.nodes,
                        selection = ctx.selectedIds,
                        resizeCorner = bestCorner,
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
                    actions += CanvasGestureAction.SelectAnchor(anchorIdx)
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

        if (ctx.activeTool == ToolId.SELECT) {
            beginRouterGesture()
            routerActive = true
            lastTap = TapRecord(time = 0L, x = 0f, y = 0f, nodeId = null)
            val raw = touchRouter.down(
                RouterTool.SELECT, p.x, p.y, pointerId, timeMs, routerNodes(ctx), ctx.selectedIds
            )
            return mapRouterActions(ctx, raw, p)
        }

        val hit = hitTestNode(ctx, wp)
        val now = timeMs
        val withinDoubleTap = isWithinDoubleTapWindow(now, p, lastTap, 380L)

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

        if (isWithinDoubleTapWindow(now, p, lastTap, 320L) && lastTap.nodeId == null &&
            ctx.activeTool == ToolId.SELECT
        ) {
            // Double-tap empty canvas fits the board through the existing zoom-fit path.
            lastTap = TapRecord(time = 0L, x = p.x, y = p.y, nodeId = null)
            interaction = Interaction()
            actions += CanvasGestureAction.ZoomToSelection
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

        longPressHold?.let { hold ->
            if (hold.pointerId == pointerId &&
                hypot(p.x - hold.x, p.y - hold.y) > LONG_PRESS_SLOP_DP
            ) {
                longPressHold = null
            }
        }

        if (pointers.size == 2 && multiTouchStart != null) {
            val pts = pointers.values.toList()
            val dist = hypot(pts[1].x - pts[0].x, pts[1].y - pts[0].y)
            val midX = (pts[0].x + pts[1].x) / 2f
            val midY = (pts[0].y + pts[1].y) / 2f
            if (routerActive) {
                touchRouter.move(p.x, p.y, pointerId, timeMs)
            }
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

        if (routerActive) {
            // Router coordinates are screen dp. Pan deltas come from the finger on
            // screen, never from the viewport state, so they cannot feed back.
            val raw = touchRouter.move(p.x, p.y, pointerId, timeMs)
            val routing = touchRouter.routing
            val panning = routing == "PAN" || (routing == "PINCH" && pointers.size == 1)
            val actions = mapRouterActions(
                ctx,
                if (panning) raw.filterNot { it is RouterAction.PanBy } else raw,
                p
            ).toMutableList()
            if (panning) {
                val base = routerPanBase
                val anchor = routerPanAnchorScreen
                if (base == null || anchor == null) {
                    // The slop just broke: start the pan here with no jump.
                    routerPanBase = ctx.viewport
                    routerPanAnchorScreen = p
                } else {
                    actions += CanvasGestureAction.SetViewport(
                        base.copy(
                            panX = base.panX + (p.x - anchor.x),
                            panY = base.panY + (p.y - anchor.y)
                        )
                    )
                }
            }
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

            // Phase H1: freehand pencil / brush: record every point past 1.5 world px.
            CanvasGestureMode.FREEHAND -> {
                val last = strokePoints.lastOrNull()
                if (last == null || hypot(wp.x - last.x, wp.y - last.y) >= 1.5f) {
                    strokePoints += wp
                    actions += CanvasGestureAction.SetFreehandStroke(strokePoints.toList())
                }
            }

            // Phase H1: freehand lasso: record the loop while the finger moves.
            CanvasGestureMode.LASSO -> {
                val last = strokePoints.lastOrNull()
                if (last == null || hypot(wp.x - last.x, wp.y - last.y) >= 1.5f) {
                    strokePoints += wp
                    actions += CanvasGestureAction.SetLassoPath(strokePoints.toList())
                }
            }

            // Phase H1: polygon lasso ignores drags; a drag marks the tap as moved so no vertex lands.
            CanvasGestureMode.LASSO_POLYGON -> Unit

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
                            gridSpacing = ctx.gridSpacing,
                            snapThreshold = ctx.snapThreshold,
                            layoutGrids = ctx.layoutGrids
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
                            if (!init.htmlBlockId.isNullOrBlank()) {
                                val board = ctx.artboard
                                val box = ctx.blockContentBox[init.id]
                                val fit = ctx.blockFit[init.id]
                                    ?: com.example.inkstudio.data.BlockFitClass.LAYOUT
                                val cands = mutableListOf<Float>()
                                if (fit == com.example.inkstudio.data.BlockFitClass.LAYOUT) {
                                    cands += board.width
                                    cands += board.width * 0.75f
                                    cands += board.width * 0.5f
                                } else {
                                    box?.w?.let { cands += it }
                                    cands += board.width
                                }
                                val snap = cands.filter { abs(it - width) <= 8f }.minByOrNull { abs(it - width) }
                                if (snap != null) {
                                    width = snap.coerceAtLeast(12f)
                                    height = maxOf(8f, init.height * (width / max(1f, init.width)))
                                }
                            }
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

                        // Phase C: resize snapping — the moving edges snap to the same
                        // candidates (objects, board, grid, guides) within 8 dp.
                        if (ctx.smartGuidesEnabled || ctx.snapToGrid) {
                            val movingBox = SpacingBox(init.id, x, y, width, height)
                            val others = activeOtherBoxes(ctx, setOf(init.id))
                            val cands = smartCandidatesFor(ctx, movingBox, others)
                            val rs = com.example.inkstudio.engine.touch.SmartGuides.snapResize(
                                movingBox, c, cands,
                                com.example.inkstudio.engine.touch.SmartGuides.FINGER_SNAP_DP
                            )
                            if (rs.dx != 0f) {
                                if ('e' in c) width = max(12f, width + rs.dx)
                                else if ('w' in c) {
                                    x += rs.dx
                                    width = max(12f, width - rs.dx)
                                }
                            }
                            if (rs.dy != 0f) {
                                if ('s' in c) height = max(12f, height + rs.dy)
                                else if ('n' in c) {
                                    y += rs.dy
                                    height = max(12f, height - rs.dy)
                                }
                            }
                            actions += CanvasGestureAction.SetGuides(rs.guides)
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
                                fun scaleAnchors(list: List<PathAnchor>?) = list?.map { a ->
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
                                    anchors = scaleAnchors(n.anchors),
                                    extraContours = n.extraContours?.map { contour -> scaleAnchors(contour) ?: contour },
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
        val longPressFired = longPressHold?.fired == true
        longPressHold = null

        if (routerActive) {
            val raw = touchRouter.up(x, y, pointerId, timeMs)
            val routed = mapRouterActions(ctx, raw, CanvasPoint(x, y)).toMutableList()
            routed += CanvasGestureAction.SetGuides(emptyList())
            if (pointers.isEmpty()) {
                routerActive = false
                beginRouterGesture()
            }
            if (interaction.mode == CanvasGestureMode.NONE) return routed
            actions += routed
        }

        val st = interaction
        val mode = st.mode
        interaction = Interaction()
        actions += CanvasGestureAction.SetGuides(emptyList())
        val wpEnd = canvasScreenToWorld(
            CanvasPoint(x, y), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
        )

        when (mode) {
            // Phase H1: pencil / brush stroke finished.
            CanvasGestureMode.FREEHAND -> {
                strokePoints += wpEnd
                val pts = strokePoints.toList()
                strokePoints.clear()
                actions += CanvasGestureAction.SetFreehandStroke(null)
                actions += CanvasGestureAction.CommitFreehandStroke(pts)
            }
            // Phase H1: freehand lasso closed on release.
            CanvasGestureMode.LASSO -> {
                strokePoints += wpEnd
                val pts = strokePoints.toList()
                strokePoints.clear()
                actions += CanvasGestureAction.SetLassoPath(null)
                actions += CanvasGestureAction.CommitLasso(pts)
            }
            // Phase H1: polygon lasso: a tap without a drag places one vertex.
            CanvasGestureMode.LASSO_POLYGON -> {
                strokePoints.clear()
                if (!st.moved) actions += CanvasGestureAction.LassoPolygonPoint(wpEnd.x, wpEnd.y)
            }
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
                if (!st.moved && st.fromEmptySelect && !longPressFired) {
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
                // A tap on a live block no longer enters atoms mode: the body is
                // the live page and atoms mode opens only from the ATOMS pill.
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

    /**
     * Timer entry point for the one-finger long press. Returns a quick-menu action
     * once after [LONG_PRESS_MS] while one Select-tool finger stays within the slop.
     */
    fun onTick(
        ctx: CanvasGestureContext,
        x: Float,
        y: Float,
        timeMs: Long
    ): List<CanvasGestureAction> {
        val hold = longPressHold ?: return emptyList()
        if (hold.fired) return emptyList()
        if (pointers.size != 1) {
            longPressHold = null
            return emptyList()
        }
        if (ctx.activeTool != ToolId.SELECT || ctx.isEditingText || ctx.isPlaying ||
            ctx.atomModeNodeId != null
        ) return emptyList()
        if (timeMs - hold.timeMs < LONG_PRESS_MS) return emptyList()
        if (hypot(x - hold.x, y - hold.y) > LONG_PRESS_SLOP_DP) {
            longPressHold = null
            return emptyList()
        }
        val wp = canvasScreenToWorld(
            CanvasPoint(hold.x, hold.y),
            ctx.viewport,
            ctx.artboard,
            ctx.canvasWidth,
            ctx.canvasHeight
        )
        val hit = hitTestNode(ctx, wp)
        hold.fired = true
        interaction = Interaction()
        marquee = null
        lastTap = TapRecord()
        touchRouter.reset()
        routerActive = false
        beginRouterGesture()
        if (hit != null) {
            // Phase F multi-select: long-press on an item adds it to, or removes it from,
            // the selection. A grouped item toggles with its group, like a tap does.
            val gid = hit.groupId
            val members = if (gid != null && ctx.activeTool != ToolId.DIRECT_SELECT) {
                activeNodes(ctx).filter { it.groupId == gid }.map { it.id }
            } else emptyList()
            val want = if (members.size > 1) members else listOf(hit.id)
            val allSelected = want.all { it in ctx.selectedIds }
            if (blockContextMenuEnabled && ctx.selectedIds.size <= 1) {
                val acts = mutableListOf<CanvasGestureAction>()
                if (want != ctx.selectedIds) acts += CanvasGestureAction.Select(want)
                onBlockContextMenu?.invoke(hit.id, hold.x, hold.y)
                return acts
            }
            return listOf(CanvasGestureAction.ToggleSelection(want, add = !allSelected))
        }
        // Empty canvas: unchanged, the empty quick menu still opens.
        return listOf(
            CanvasGestureAction.ShowQuickMenu(
                kind = CanvasQuickMenuKind.EMPTY,
                x = hold.x,
                y = hold.y
            )
        )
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

    // ---- Phase 0: GestureRouter adapter (settled touch model) ----

    private fun beginRouterGesture() {
        routerPanBase = null
        routerPanAnchorScreen = null
        routerPanX = 0f
        routerPanY = 0f
        routerDragBase = null
        routerDragIds = emptyList()
        routerDx = 0f
        routerDy = 0f
        routerHistoryRecorded = false
        routerPendingSelect = null
    }

    /** Axis-aligned box of a node, including its rotation. */
    private fun rotatedAabb(n: SceneNode): TouchBounds {
        if (n.rotation == 0f) return TouchBounds(n.x, n.y, n.x + n.width, n.y + n.height)
        val rad = Math.toRadians(n.rotation.toDouble())
        val cx = n.x + n.width / 2f
        val cy = n.y + n.height / 2f
        val cosR = cos(rad).toFloat()
        val sinR = sin(rad).toFloat()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        val corners = listOf(
            CanvasPoint(n.x, n.y),
            CanvasPoint(n.x + n.width, n.y),
            CanvasPoint(n.x + n.width, n.y + n.height),
            CanvasPoint(n.x, n.y + n.height)
        )
        for (c in corners) {
            val rx = cx + (c.x - cx) * cosR - (c.y - cy) * sinR
            val ry = cy + (c.x - cx) * sinR + (c.y - cy) * cosR
            if (rx < minX) minX = rx
            if (rx > maxX) maxX = rx
            if (ry < minY) minY = ry
            if (ry > maxY) maxY = ry
        }
        return TouchBounds(minX, minY, maxX, maxY)
    }

    /** Nodes the router may hit, in paint order (last = topmost). */
    private fun routerNodes(ctx: CanvasGestureContext): List<RouterNode> =
        // Live step-and-repeat preview copies never take a touch: a drag on the
        // board always grabs the original and sets the offset.
        activeNodes(ctx).filter { it.visible && !it.locked && !it.id.startsWith("prev-") }.map { n ->
            // Job 363: when the render metadata of the visible frame has this
            // layer on the active page, hit test against the bounds it was drawn
            // with; otherwise fall back to the node bounds.
            val meta = ctx.renderMeta?.takeIf { it.matches(n.id, ctx.artboard.id) }?.layerFor(n.id)
            val bb = if (meta != null) {
                TouchBounds(meta.clickTarget.left, meta.clickTarget.top, meta.clickTarget.right, meta.clickTarget.bottom)
            } else {
                rotatedAabb(n)
            }
            // Node bounds convert to screen dp, the space the router works in.
            val tl = canvasWorldToScreen(
                CanvasPoint(bb.left, bb.top), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
            )
            val br = canvasWorldToScreen(
                CanvasPoint(bb.right, bb.bottom), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
            )
            RouterNode(
                id = n.id,
                bounds = TouchBounds(tl.x, tl.y, br.x, br.y),
                isText = n.type == NodeType.TEXT,
                groupId = n.groupId
            )
        }

    private fun mapRouterActions(
        ctx: CanvasGestureContext,
        raw: List<RouterAction>,
        p: CanvasPoint
    ): List<CanvasGestureAction> {
        val actions = mutableListOf<CanvasGestureAction>()
        if (raw.isEmpty()) return actions
        val zoom = safeZoom(ctx.viewport.zoom)
        for (action in raw) {
            when (action) {
                is RouterAction.Select -> {
                    routerPendingSelect = action.ids
                    actions += CanvasGestureAction.Select(action.ids)
                }
                RouterAction.ClearSelection -> {
                    routerPendingSelect = null
                    actions += CanvasGestureAction.Select(emptyList())
                }
                is RouterAction.PanBy -> {
                    // Router coordinates are screen dp: one pan delta, applied once.
                    val base = routerPanBase ?: ctx.viewport.also { routerPanBase = it }
                    routerPanX += action.dxDp
                    routerPanY += action.dyDp
                    actions += CanvasGestureAction.SetViewport(
                        base.copy(panX = base.panX + routerPanX, panY = base.panY + routerPanY)
                    )
                }
                is RouterAction.MoveSelection -> {
                    val base = routerDragBase ?: ctx.nodes.also {
                        routerDragBase = it
                        routerDragIds = (routerPendingSelect ?: ctx.selectedIds).toList()
                        routerDx = 0f
                        routerDy = 0f
                        routerHistoryRecorded = false
                    }
                    // Router deltas are screen dp; node positions are world units.
                    routerDx += action.dxDp / zoom
                    routerDy += action.dyDp / zoom
                    val ids = routerDragIds.toSet()
                    val primary = base.firstOrNull { it.id in ids } ?: ctx.nodes.firstOrNull { it.id in ids }
                    var finalDx = routerDx
                    var finalDy = routerDy
                    // Phase C: full smart guides on drag. Candidates: other objects'
                    // edges and centres, board edges and centre, grid lines and guides;
                    // 8 dp finger tolerance; equal spacing shares SpacingMath.nearestGaps.
                    val board = ctx.artboard
                    val logo = board.logoGrid
                    val movingNodes = base.filter { it.id in ids }
                    if (movingNodes.isNotEmpty()) {
                        val box0 = unionBox("drag", movingNodes)
                        val others = activeOtherBoxes(ctx, ids)
                        val moved = box0.copy(x = box0.x + routerDx, y = box0.y + routerDy)
                        val candidates = smartCandidatesFor(ctx, box0, others)
                        val guidesForPull = if (!logo.hidden && ctx.smartGuidesEnabled) board.guides else emptyList()
                        val out = com.example.inkstudio.engine.touch.SmartGuides.snapMove(
                            moving = moved,
                            candidates = candidates,
                            others = others,
                            guides = guidesForPull,
                            boardX = board.x,
                            boardY = board.y,
                            threshold = com.example.inkstudio.engine.touch.SmartGuides.FINGER_SNAP_DP,
                            equalGap = ctx.smartGuidesEnabled
                        )
                        finalDx += out.dx
                        finalDy += out.dy
                        actions += CanvasGestureAction.SetGuides(out.guides)
                    } else {
                        actions += CanvasGestureAction.SetGuides(emptyList())
                    }
                    val next = base.map { n ->
                        if (n.id in ids) n.copy(x = n.x + finalDx, y = n.y + finalDy) else n
                    }
                    val record = !routerHistoryRecorded
                    routerHistoryRecorded = true
                    actions += CanvasGestureAction.SetNodes(next, recordHistory = record)
                }
                is RouterAction.Marquee -> {
                    val rect = action.rect
                    if (rect == null) {
                        actions += CanvasGestureAction.SetMarquee(null)
                    } else {
                        // The router works in screen dp; the marquee draws in world units.
                        val tl = canvasScreenToWorld(
                            CanvasPoint(rect.left, rect.top), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
                        )
                        val br = canvasScreenToWorld(
                            CanvasPoint(rect.right, rect.bottom), ctx.viewport, ctx.artboard, ctx.canvasWidth, ctx.canvasHeight
                        )
                        actions += CanvasGestureAction.SetMarquee(CanvasRect(tl.x, tl.y, br.x, br.y))
                    }
                }
                RouterAction.MarqueeArmed -> Unit
                is RouterAction.StartTextEdit -> {
                    actions += CanvasGestureAction.Select(listOf(action.nodeId))
                    actions += CanvasGestureAction.StartTextEdit(action.nodeId)
                }
                is RouterAction.ZoomToSelection -> {
                    val node = ctx.nodes.firstOrNull { it.id == action.nodeId }
                    if (node?.type == NodeType.CARD) actions += CanvasGestureAction.OpenEditSheet
                    else actions += CanvasGestureAction.ZoomToSelection
                }
                is RouterAction.LongPress -> Unit
                is RouterAction.Draw -> Unit
            }
        }
        return actions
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

    // ---- Phase C helpers ----

    /** World rectangle of the visible canvas (pan and zoom only; no rotation), for the near-finger filter. */
    private fun smartView(ctx: CanvasGestureContext): com.example.inkstudio.engine.touch.SmartGuides.SnapView {
        val board = ctx.artboard
        val bcx = board.x + board.width / 2f
        val bcy = board.y + board.height / 2f
        val z = safeZoom(ctx.viewport.zoom)
        val w = ctx.canvasWidth
        val h = ctx.canvasHeight
        val left = bcx + (0f - w / 2f - ctx.viewport.panX) / z
        val right = bcx + (w - w / 2f - ctx.viewport.panX) / z
        val top = bcy + (0f - h / 2f - ctx.viewport.panY) / z
        val bottom = bcy + (h - h / 2f - ctx.viewport.panY) / z
        return com.example.inkstudio.engine.touch.SmartGuides.SnapView(left, top, right, bottom)
    }

    /** Other visible, unlocked objects on this board as boxes; hidden and locked objects never snap. */
    private fun activeOtherBoxes(ctx: CanvasGestureContext, exclude: Set<String>): List<SpacingBox> =
        activeNodes(ctx)
            .filter { it.visible && !it.locked && it.id !in exclude }
            .map { n ->
                val bb = rotatedAabb(n)
                SpacingBox(n.id, bb.left, bb.top, bb.width, bb.height)
            }

    /** Union box of the moving nodes (same id for all so it never matches itself). */
    private fun unionBox(id: String, nodes: List<SceneNode>): SpacingBox {
        val left = nodes.minOf { it.x }
        val top = nodes.minOf { it.y }
        val right = nodes.maxOf { it.x + it.width }
        val bottom = nodes.maxOf { it.y + it.height }
        return SpacingBox(id, left, top, right - left, bottom - top)
    }

    private fun smartCandidatesFor(
        ctx: CanvasGestureContext,
        moving: SpacingBox,
        others: List<SpacingBox>
    ): List<com.example.inkstudio.engine.touch.SmartGuides.SnapCandidate> {
        val board = ctx.artboard
        val logo = board.logoGrid
        val guides = if (logo.hidden) emptyList() else board.guides
        return com.example.inkstudio.engine.touch.SmartGuides.collectCandidates(
            boardX = board.x,
            boardY = board.y,
            boardW = board.width,
            boardH = board.height,
            moving = moving,
            others = others,
            guides = guides,
            logo = logo,
            includeGrid = ctx.snapToGrid,
            includeSmart = ctx.smartGuidesEnabled,
            view = smartView(ctx)
        )
    }

    private fun snapPoint(ctx: CanvasGestureContext, wp: CanvasPoint): VectorMath.SnapResult {
        // Phase C: drawing snaps the start and end points to the same candidates
        // (objects, board, grid, guides) within 8 dp, and shows the catch line.
        val board = ctx.artboard
        val logo = board.logoGrid
        if (ctx.smartGuidesEnabled || ctx.snapToGrid) {
            val probe = SpacingBox("draw", wp.x, wp.y, 0f, 0f)
            val others = activeOtherBoxes(ctx, emptySet())
            val candidates = smartCandidatesFor(ctx, probe, others)
            val out = com.example.inkstudio.engine.touch.SmartGuides.snapPoint(
                wp.x, wp.y, candidates,
                com.example.inkstudio.engine.touch.SmartGuides.FINGER_SNAP_DP
            )
            if (out.guides.isNotEmpty()) {
                return VectorMath.SnapResult(out.x, out.y, out.guides, out.label)
            }
        }
        // Nothing caught: pixel snap only when it is on. Both toggles off = no snap.
        val px = if (ctx.snapToPixel) wp.x.roundToInt().toFloat() else wp.x
        val py = if (ctx.snapToPixel) wp.y.roundToInt().toFloat() else wp.y
        return VectorMath.SnapResult(px, py, emptyList(), null)
    }

        private fun isWithinDoubleTapWindow(
            timeMs: Long,
            p: CanvasPoint,
            last: TapRecord,
            windowMs: Long
        ): Boolean =
        timeMs - last.time < windowMs && hypot(p.x - last.x, p.y - last.y) < 32f
}

/** Rotates the selected nodes around the centre of their combined bounds by [deltaDeg]. */
fun rotateNodesAroundCenter(
    nodes: List<SceneNode>,
    ids: Collection<String>,
    deltaDeg: Float
): List<SceneNode> {
    if (ids.isEmpty() || deltaDeg == 0f) return nodes
    val idSet = ids.toSet()
    val selected = nodes.filter { it.id in idSet }
    if (selected.isEmpty()) return nodes
    val minX = selected.minOf { it.x }
    val minY = selected.minOf { it.y }
    val maxX = selected.maxOf { it.x + it.width }
    val maxY = selected.maxOf { it.y + it.height }
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f
    val rad = VectorMath.degToRad(deltaDeg)
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return nodes.map { n ->
        if (n.id !in idSet) n
        else {
            val ncx = n.x + n.width / 2f
            val ncy = n.y + n.height / 2f
            val dx = ncx - cx
            val dy = ncy - cy
            val nx = cx + dx * c - dy * s
            val ny = cy + dx * s + dy * c
            val nextRot = ((n.rotation + deltaDeg + 180f) % 360f + 360f) % 360f - 180f
            n.copy(
                x = nx - n.width / 2f,
                y = ny - n.height / 2f,
                rotation = nextRot
            )
        }
    }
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
 * Returns the touch point as a 0..1 fraction of [node] when it lies anywhere
 * inside a selected live block's body. The whole block rectangle belongs to the
 * live page; the editor owns the controls outside the block (see
 * [liveBlockChromeHit]).
 */
fun liveBlockTouchFraction(
    node: SceneNode,
    screenX: Float,
    screenY: Float,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    borderDp: Float = 0f,
    handleRadiusDp: Float = SELECTION_HANDLE_HIT_DP / 2f
): Pair<Float, Float>? {
    val wp = canvasScreenToWorld(CanvasPoint(screenX, screenY), viewport, artboard, canvasWidth, canvasHeight)
    val local = nodeLocalUnrotated(node, wp)
    if (local.x < 0f || local.x > node.width || local.y < 0f || local.y > node.height) return null
    return (local.x / max(1f, node.width)) to (local.y / max(1f, node.height))
}

/** Editor-owned controls around a selected live block, all outside its body. */
enum class LiveBlockChrome { NONE, RESIZE, ROTATE, MOVE_GRIP, MOVE_BAND }

fun liveBlockChromeHit(
    node: SceneNode,
    screenX: Float,
    screenY: Float,
    viewport: CanvasViewport,
    artboard: Artboard,
    canvasWidth: Float,
    canvasHeight: Float,
    topGuardDp: Float = CANVAS_TOP_GUARD_DP,
    /** False while the nudge pad covers the grip pill: the grip is hidden, so it must not take touches. */
    gripEnabled: Boolean = true
): LiveBlockChrome {
    val zoom = if (abs(viewport.zoom) < 1e-4f) 1f else viewport.zoom
    val wp = canvasScreenToWorld(CanvasPoint(screenX, screenY), viewport, artboard, canvasWidth, canvasHeight)
    val lp = nodeLocalUnrotated(node, wp)
    val hitR = (SELECTION_HANDLE_HIT_DP / 2f) / zoom
    val w = node.width
    val h = node.height
    val corners = listOf(
        CanvasPoint(0f, 0f),
        CanvasPoint(w, 0f),
        CanvasPoint(w, h),
        CanvasPoint(0f, h)
    )
    if (corners.any { hypot(lp.x - it.x, lp.y - it.y) <= hitR }) return LiveBlockChrome.RESIZE
    // Rotate knob position is guard-aware so it stays visible at Fit zoom.
    val knobLocalY = effectiveRotateKnobLocalY(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp)
    if (hypot(lp.x - w / 2f, lp.y - knobLocalY) <= hitR) return LiveBlockChrome.ROTATE
    // Move grip mirrors moveGripPlacement: above the knob when clear of the top guard,
    // or flipped below the block at Fit zoom so it stays visible and draggable.
    if (gripEnabled) {
        val grip = moveGripPlacement(node, viewport, artboard, canvasWidth, canvasHeight, topGuardDp)
        if (grip.flippedBelow) {
            if (screenX >= grip.left && screenX <= grip.left + grip.width &&
                screenY >= grip.top - 2f && screenY <= grip.top + grip.height + 2f
            ) return LiveBlockChrome.MOVE_GRIP
        } else {
            if (lp.x >= w / 2f - (MOVE_GRIP_WIDTH_DP / 2f) / zoom &&
                lp.x <= w / 2f + (MOVE_GRIP_WIDTH_DP / 2f) / zoom &&
                lp.y >= -76f / zoom && lp.y <= -48f / zoom
            ) return LiveBlockChrome.MOVE_GRIP
        }
    }
    val band = 20f / zoom
    val inBody = lp.x >= 0f && lp.x <= w && lp.y >= 0f && lp.y <= h
    if (!inBody && lp.x >= -band && lp.x <= w + band && lp.y >= -band && lp.y <= h + band) {
        return LiveBlockChrome.MOVE_BAND
    }
    return LiveBlockChrome.NONE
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
