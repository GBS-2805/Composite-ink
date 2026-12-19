package com.example.inkstudio.data

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.SceneNode

/** Bounds of the whole board set, in world units. */
data class BoardBounds(val x: Float, val y: Float, val width: Float, val height: Float) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
}

/**
 * Pure artboard rules. The ViewModel and the unit tests both use these, so add, delete,
 * ownership and fit bounds stay the same on the canvas and in the checks.
 */
object ArtboardScene {
    const val GAP = 80f

    fun canDelete(artboards: List<Artboard>): Boolean = artboards.size > 1

    /** A device artboard keeps its frame's real screen size; plain boards keep theirs. */
    fun sized(ab: Artboard): Artboard {
        val frame = DeviceFrames.find(ab.device) ?: return ab
        if (ab.width == frame.screenWidth && ab.height == frame.screenHeight) return ab
        return ab.copy(width = frame.screenWidth, height = frame.screenHeight)
    }

    fun sizedAll(artboards: List<Artboard>): List<Artboard> = artboards.map(::sized)

    /** Adds a preset to the right of the last board, with a unique name. */
    fun add(artboards: List<Artboard>, preset: Artboard, id: String, gap: Float = GAP): List<Artboard> {
        // Include the device frame's right edge so a laptop deck or side
        // buttons never touch the next board.
        val right = artboards.maxOfOrNull { board ->
            val frame = DeviceFrames.forArtboard(board.device, board.deviceFinish)
            board.x + board.width + (frame?.let { DeviceFrames.margins(it).right } ?: 0f)
        } ?: 0f
        val used = artboards.map { it.name }.toSet()
        var name = preset.name
        var suffix = 2
        while (name in used) {
            name = "${preset.name} $suffix"
            suffix++
        }
        return artboards + sized(preset).copy(id = id, name = name, x = right + gap, y = 0f)
    }

    /** Removes one board. The last board cannot be removed. */
    fun delete(artboards: List<Artboard>, id: String): List<Artboard> {
        if (!canDelete(artboards)) return artboards
        return artboards.filterNot { it.id == id }
    }

    /** Gives every node an owner; nodes that already have one keep it. */
    fun assign(nodes: List<SceneNode>, artboardId: String): List<SceneNode> =
        nodes.map { if (it.artboardId.isBlank()) it.copy(artboardId = artboardId) else it }

    fun owned(nodes: List<SceneNode>, artboardId: String): List<SceneNode> =
        nodes.filter { it.artboardId == artboardId }

    fun bounds(artboards: List<Artboard>): BoardBounds? {
        if (artboards.isEmpty()) return null
        val left = artboards.minOf { it.x }
        val top = artboards.minOf { it.y }
        return BoardBounds(
            x = left,
            y = top,
            width = artboards.maxOf { it.x + it.width } - left,
            height = artboards.maxOf { it.y + it.height } - top
        )
    }

    /** True when any part of the node is inside the frame. */
    fun intersects(node: SceneNode, board: Artboard): Boolean =
        node.x < board.x + board.width && node.x + node.width > board.x &&
            node.y < board.y + board.height && node.y + node.height > board.y
}
