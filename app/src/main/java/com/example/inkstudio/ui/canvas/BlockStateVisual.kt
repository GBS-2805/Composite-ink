package com.example.inkstudio.ui.canvas

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.ceil
import kotlin.math.floor

/**
 * I5 (one-finger carry-over, mockups/one-finger pick I5): which block state visuals a node gets.
 *
 * - linked: the node has a prototype link to another artboard (lavender badge).
 * - wrapped: a shape that text flows around, wrapMode != "none" (cream badge).
 * - preflight: a text frame whose text does not fit (red dashed outline + red badge).
 *
 * Pure (no Android types) so the rules are unit-testable and the canvas only draws the result.
 */
object BlockStateVisual {
    data class State(
        val linked: Boolean = false,
        val wrapped: Boolean = false,
        val preflight: Boolean = false
    ) {
        val any: Boolean get() = linked || wrapped || preflight
    }

    /** True when the node links to another artboard ("__back__" counts as a link too). */
    fun isLinked(node: SceneNode): Boolean = !node.linkTargetArtboardId.isNullOrBlank()

    /** True when a shape wraps the text that flows around it. Text and image nodes never wrap. */
    fun isWrapped(node: SceneNode): Boolean =
        node.type != NodeType.TEXT && node.type != NodeType.IMAGE && node.wrapMode != "none"

    /**
     * Conservative plain-text overflow estimate for a TEXT node without a story flow.
     * It only flags clear overflow (more than 15% too tall), so normal short labels
     * never get a preflight badge from an estimate error.
     */
    fun plainTextOverflows(node: SceneNode): Boolean {
        if (node.type != NodeType.TEXT) return false
        if (!node.storyId.isNullOrBlank()) return false
        val text = node.text ?: return false
        if (text.isBlank()) return false
        val frameW = node.width
        val frameH = node.height
        if (frameW <= 1f || frameH <= 1f) return false
        val fontSize = node.fontSize.coerceAtLeast(1f)
        val lineH = fontSize * node.lineHeightMultiplier.coerceAtLeast(0.8f)
        val charW = fontSize * 0.56f
        val perLine = floor(frameW / charW).toInt().coerceAtLeast(1)
        val lines = text.split('\n').sumOf { line ->
            if (line.isEmpty()) 1 else ceil(line.length / perLine.toFloat()).toInt().coerceAtLeast(1)
        }
        val needed = lines * lineH
        return needed > frameH * 1.15f + fontSize * 0.5f
    }

    /**
     * @param overset true when a story flow reports this frame as the overset frame.
     */
    fun of(node: SceneNode, overset: Boolean = false): State {
        val pre = node.type == NodeType.TEXT && (overset || plainTextOverflows(node))
        return State(linked = isLinked(node), wrapped = isWrapped(node), preflight = pre)
    }
}
