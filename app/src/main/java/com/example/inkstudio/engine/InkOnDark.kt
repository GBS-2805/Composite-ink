package com.example.inkstudio.engine

import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.roundToInt

/**
 * Port of the web `inkOnDark.ts` rules (and the `bringsPaper` gate in
 * `figmaBridge.ts`).
 *
 * Imported art is usually authored for white paper, so its dark inks sit on
 * the dark board. On the dark theme every ink below [DARK_LUM] flips to its
 * channel inverse; the light theme keeps the source colours. Image nodes keep
 * their pixels and are never flipped.
 */
object InkOnDark {

    const val DARK_LUM = 0.22f

    fun luminance(r: Int, g: Int, b: Int): Float =
        (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f

    /** Returns the flipped lowercase hex, or the input when it is null, unreadable or light enough. */
    fun flipDarkInk(color: String?, dark: Boolean): String? {
        if (color == null || !dark) return color
        val rgb = parseColor(color) ?: return color
        if (luminance(rgb[0], rgb[1], rgb[2]) >= DARK_LUM) return color
        return "#" + rgb.joinToString("") { channel ->
            (255 - channel.coerceIn(0, 255)).toString(16).padStart(2, '0')
        }
    }

    /** Flips fill, stroke and text colour of a non-image node. Image nodes are returned as-is. */
    fun flipNodeInk(node: SceneNode, dark: Boolean): SceneNode {
        if (!dark || node.type == NodeType.IMAGE) return node
        var out = node
        val fill = out.fill
        if (fill.gradient == null && fill.solidHex != "transparent") {
            val flipped = flipDarkInk(fill.solidHex, true)
            if (flipped != null && flipped != fill.solidHex) out = out.copy(fill = FillValue(flipped))
        }
        if (out.strokeHex != "transparent") {
            val flipped = flipDarkInk(out.strokeHex, true)
            if (flipped != null && flipped != out.strokeHex) out = out.copy(strokeHex = flipped)
        }
        out.textColorHex?.let { current ->
            val flipped = flipDarkInk(current, true)
            if (flipped != null && flipped != current) out = out.copy(textColorHex = flipped)
        }
        return out
    }

    /**
     * Flips imported vector nodes for the dark theme unless the art brings its
     * own near-full-area opaque background ("paper"), matching the web
     * `bringsPaper` check against the SVG viewBox.
     */
    fun flipImportedNodes(nodes: List<SceneNode>, dark: Boolean): List<SceneNode> {
        if (!dark || nodes.isEmpty()) return nodes
        if (bringsPaper(nodes)) return nodes
        return nodes.map { flipNodeInk(it, true) }
    }

    /** True when a visible node covers at least 98% of the set's bounds with an opaque fill or image pixels. */
    fun bringsPaper(nodes: List<SceneNode>): Boolean {
        val visible = nodes.filter { it.visible && it.opacity >= 0.9f }
        if (visible.isEmpty()) return false
        val minX = visible.minOf { it.x }
        val minY = visible.minOf { it.y }
        val maxX = visible.maxOf { it.x + it.width }
        val maxY = visible.maxOf { it.y + it.height }
        val width = maxX - minX
        val height = maxY - minY
        if (width <= 0f || height <= 0f) return false
        return visible.any { node ->
            val covers = node.x <= minX + width * 0.02f &&
                node.y <= minY + height * 0.02f &&
                node.x + node.width >= maxX - width * 0.02f &&
                node.y + node.height >= maxY - height * 0.02f
            if (!covers) return@any false
            node.type == NodeType.IMAGE ||
                (node.fill.gradient == null && node.fill.solidHex != "transparent")
        }
    }

    private fun parseColor(raw: String): IntArray? {
        val c = raw.trim()
        if (c.startsWith("#")) {
            var hex = c.substring(1)
            if (hex.length == 3) hex = hex.map { "$it$it" }.joinToString("")
            if (hex.length == 6 && hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
                return intArrayOf(
                    hex.substring(0, 2).toInt(16),
                    hex.substring(2, 4).toInt(16),
                    hex.substring(4, 6).toInt(16)
                )
            }
        }
        val match = RGBA.matchEntire(c) ?: return null
        val parts = match.groupValues[1].split(Regex("[,\\s/]+")).filter { it.isNotBlank() }
        if (parts.size < 3) return null
        val r = parts[0].toFloatOrNull() ?: return null
        val g = parts[1].toFloatOrNull() ?: return null
        val b = parts[2].toFloatOrNull() ?: return null
        return intArrayOf(r.roundToInt(), g.roundToInt(), b.roundToInt())
    }

    private val RGBA = Regex("^rgba?\\(([^)]+)\\)$", RegexOption.IGNORE_CASE)
}
