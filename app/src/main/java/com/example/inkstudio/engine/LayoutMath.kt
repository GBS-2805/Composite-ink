package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.CopiedLayerStyle
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-JVM layout measurements, WCAG color contrast calculations, and poster aspect presets.
 */
object LayoutMath {

    /**
     * A live distance measurement line drawn in world space while dragging a layer.
     * For horizontal lines, [startX]..[endX] runs at [crossPos] (Y).
     * For vertical lines, [startY]..[endY] runs at [crossPos] (X).
     */
    data class SpacingMeasurement(
        val id: String,
        val isHorizontal: Boolean,
        val start: Float,
        val end: Float,
        val crossPos: Float,
        val distance: Float,
        val toArtboard: Boolean
    ) {
        val label: String get() = "${distance.roundToInt()}px"
    }

    /** Preset dimensions for poster export. */
    enum class PosterAspect(val id: String, val label: String, val width: Int, val height: Int) {
        PORTRAIT_4_5("4:5", "4:5", 1080, 1350),
        SQUARE_1_1("1:1", "1:1", 1080, 1080),
        STORY_9_16("9:16", "9:16", 1080, 1920),
        WIDE_16_9("16:9", "16:9", 1920, 1080);

        companion object {
            fun fromId(id: String): PosterAspect = entries.firstOrNull { it.id == id } ?: PORTRAIT_4_5
        }
    }

    /**
     * Computes horizontal and vertical distances from [moving] to either the nearest overlapping
     * visible sibling in [others] or the enclosing [artboard] edge.
     */
    fun computeSpacingMeasurements(
        moving: SceneNode,
        artboard: Artboard,
        others: List<SceneNode>
    ): List<SpacingMeasurement> {
        val mLeft = moving.x
        val mRight = moving.x + moving.width
        val mTop = moving.y
        val mBottom = moving.y + moving.height
        val mCx = moving.x + moving.width / 2f
        val mCy = moving.y + moving.height / 2f

        val visibleOthers = others.filter { it.visible && it.id != moving.id }
        val result = mutableListOf<SpacingMeasurement>()

        fun overlapsY(aTop: Float, aBot: Float, bTop: Float, bBot: Float): Boolean =
            min(aBot, bBot) > max(aTop, bTop)

        fun overlapsX(aLeft: Float, aRight: Float, bLeft: Float, bRight: Float): Boolean =
            min(aRight, bRight) > max(aLeft, bLeft)

        // Left distance: nearest sibling to the left that overlaps vertically, else artboard left.
        var bestLeftDist = mLeft - artboard.x
        var bestLeftEdge = artboard.x
        var leftIsBoard = true
        for (o in visibleOthers) {
            val oRight = o.x + o.width
            if (oRight <= mLeft && overlapsY(mTop, mBottom, o.y, o.y + o.height)) {
                val d = mLeft - oRight
                if (d < bestLeftDist) {
                    bestLeftDist = d
                    bestLeftEdge = oRight
                    leftIsBoard = false
                }
            }
        }
        if (bestLeftDist >= 1f) {
            result += SpacingMeasurement(
                id = "sp-left",
                isHorizontal = true,
                start = bestLeftEdge,
                end = mLeft,
                crossPos = mCy,
                distance = bestLeftDist,
                toArtboard = leftIsBoard
            )
        }

        // Right distance
        val abRight = artboard.x + artboard.width
        var bestRightDist = abRight - mRight
        var bestRightEdge = abRight
        var rightIsBoard = true
        for (o in visibleOthers) {
            if (o.x >= mRight && overlapsY(mTop, mBottom, o.y, o.y + o.height)) {
                val d = o.x - mRight
                if (d < bestRightDist) {
                    bestRightDist = d
                    bestRightEdge = o.x
                    rightIsBoard = false
                }
            }
        }
        if (bestRightDist >= 1f) {
            result += SpacingMeasurement(
                id = "sp-right",
                isHorizontal = true,
                start = mRight,
                end = bestRightEdge,
                crossPos = mCy,
                distance = bestRightDist,
                toArtboard = rightIsBoard
            )
        }

        // Top distance
        var bestTopDist = mTop - artboard.y
        var bestTopEdge = artboard.y
        var topIsBoard = true
        for (o in visibleOthers) {
            val oBot = o.y + o.height
            if (oBot <= mTop && overlapsX(mLeft, mRight, o.x, o.x + o.width)) {
                val d = mTop - oBot
                if (d < bestTopDist) {
                    bestTopDist = d
                    bestTopEdge = oBot
                    topIsBoard = false
                }
            }
        }
        if (bestTopDist >= 1f) {
            result += SpacingMeasurement(
                id = "sp-top",
                isHorizontal = false,
                start = bestTopEdge,
                end = mTop,
                crossPos = mCx,
                distance = bestTopDist,
                toArtboard = topIsBoard
            )
        }

        // Bottom distance
        val abBottom = artboard.y + artboard.height
        var bestBottomDist = abBottom - mBottom
        var bestBottomEdge = abBottom
        var bottomIsBoard = true
        for (o in visibleOthers) {
            if (o.y >= mBottom && overlapsX(mLeft, mRight, o.x, o.x + o.width)) {
                val d = o.y - mBottom
                if (d < bestBottomDist) {
                    bestBottomDist = d
                    bestBottomEdge = o.y
                    bottomIsBoard = false
                }
            }
        }
        if (bestBottomDist >= 1f) {
            result += SpacingMeasurement(
                id = "sp-bottom",
                isHorizontal = false,
                start = mBottom,
                end = bestBottomEdge,
                crossPos = mCx,
                distance = bestBottomDist,
                toArtboard = bottomIsBoard
            )
        }

        return result
    }

    /** Normalizes #RGB / #RRGGBB / #AARRGGBB strings to uppercase #RRGGBB, or null if invalid. */
    fun normalizeHex6(raw: String?): String? {
        if (raw == null) return null
        val cleaned = raw.trim().removePrefix("#")
        return when (cleaned.length) {
            3 -> {
                if (!cleaned.all { it.isHexDigit() }) return null
                val r = cleaned[0]
                val g = cleaned[1]
                val b = cleaned[2]
                "#$r$r$g$g$b$b".uppercase()
            }
            6 -> {
                if (!cleaned.all { it.isHexDigit() }) return null
                "#$cleaned".uppercase()
            }
            8 -> {
                val rgb = cleaned.substring(2)
                if (!rgb.all { it.isHexDigit() }) return null
                "#$rgb".uppercase()
            }
            else -> null
        }
    }

    private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private fun hexToRgb(hex: String): Triple<Float, Float, Float>? {
        val norm = normalizeHex6(hex) ?: return null
        val r = norm.substring(1, 3).toInt(16) / 255f
        val g = norm.substring(3, 5).toInt(16) / 255f
        val b = norm.substring(5, 7).toInt(16) / 255f
        return Triple(r, g, b)
    }

    private fun relativeLuminance(channel: Float): Double =
        if (channel <= 0.03928f) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    /** Computes WCAG 2.1 contrast ratio between two hex colors (1.0 .. 21.0). */
    fun colorContrastRatio(fgHex: String, bgHex: String): Float {
        val fg = hexToRgb(fgHex) ?: return 1f
        val bg = hexToRgb(bgHex) ?: return 1f
        val l1 = 0.2126 * relativeLuminance(fg.first) +
            0.7152 * relativeLuminance(fg.second) +
            0.0722 * relativeLuminance(fg.third)
        val l2 = 0.2126 * relativeLuminance(bg.first) +
            0.7152 * relativeLuminance(bg.second) +
            0.0722 * relativeLuminance(bg.third)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        val ratio = (lighter + 0.05) / (darker + 0.05)
        return ((ratio * 100.0).roundToInt() / 100.0).toFloat()
    }

    /** Human-readable WCAG 2.1 grade for a contrast ratio. */
    fun wcagGrade(ratio: Float): String = when {
        ratio >= 7.0f -> "AAA"
        ratio >= 4.5f -> "AA"
        ratio >= 3.0f -> "AA Lg"
        else -> "Fail"
    }

    /** Formats a contrast ratio cleanly, e.g. "12.4:1". */
    fun formatContrastRatio(ratio: Float): String {
        val rounded = (ratio * 10f).roundToInt() / 10f
        return if (abs(rounded - rounded.roundToInt()) < 0.05f) {
            "${rounded.roundToInt()}:1"
        } else {
            "$rounded:1"
        }
    }

    /** Generates (rows * cols - 1) grid duplicates to the right and below [source]. */
    fun generateRepeatGrid(
        source: SceneNode,
        rows: Int,
        cols: Int,
        gapX: Float,
        gapY: Float,
        idFactory: (String) -> String = { VectorMath.uid(it) }
    ): List<SceneNode> {
        val rCount = rows.coerceIn(1, 6)
        val cCount = cols.coerceIn(1, 6)
        if (rCount == 1 && cCount == 1) return emptyList()
        val result = ArrayList<SceneNode>(rCount * cCount - 1)
        for (r in 0 until rCount) {
            for (c in 0 until cCount) {
                if (r == 0 && c == 0) continue
                result += source.copy(
                    id = idFactory("grid"),
                    name = "${source.name} ${r + 1}x${c + 1}",
                    x = source.x + c * (source.width + gapX),
                    y = source.y + r * (source.height + gapY),
                    groupId = null
                )
            }
        }
        return result
    }

    /** Generates [count] radial duplicates arranged around [source]'s center at [radius]. */
    fun generateRadialDuplicates(
        source: SceneNode,
        count: Int,
        radius: Float,
        rotateEach: Boolean = true,
        idFactory: (String) -> String = { VectorMath.uid(it) }
    ): List<SceneNode> {
        val n = count.coerceIn(2, 16)
        val safeR = radius.coerceAtLeast(16f)
        val cx = source.x + source.width / 2f
        val cy = source.y + source.height / 2f
        return (0 until n).map { i ->
            val angleDeg = (360f / n.toFloat()) * i.toFloat()
            val rad = (angleDeg - 90f) * (PI / 180.0)
            val tx = cx + (cos(rad) * safeR).toFloat() - source.width / 2f
            val ty = cy + (sin(rad) * safeR).toFloat() - source.height / 2f
            source.copy(
                id = idFactory("rad"),
                name = "${source.name} ${i + 1}",
                x = tx,
                y = ty,
                rotation = if (rotateEach) (source.rotation + angleDeg) % 360f else source.rotation,
                groupId = null
            )
        }
    }

    /** Captures reusable visual styling from [node]. */
    fun copyStyleFrom(node: SceneNode): CopiedLayerStyle = CopiedLayerStyle(
        fill = node.fill,
        strokeHex = node.strokeHex,
        strokeWidth = node.strokeWidth,
        opacity = node.opacity,
        cornerRadius = node.cornerRadius,
        shadowBlur = node.shadowBlur,
        shadowColorHex = node.shadowColorHex,
        blendMode = node.blendMode,
        fontSize = if (node.type == NodeType.TEXT) node.fontSize else null,
        fontWeight = if (node.type == NodeType.TEXT) node.fontWeight else null,
        fontFamily = if (node.type == NodeType.TEXT) node.fontFamily else null,
        textColorHex = if (node.type == NodeType.TEXT) node.textColorHex else null,
        strokeCap = node.strokeCap,
        strokeJoin = node.strokeJoin,
        dashOn = node.dashOn,
        dashOff = node.dashOff,
        strokeAlign = node.strokeAlign
    )

    /** Applies [style] onto [target], preserving geometry, text content, and links. */
    fun applyStyleTo(target: SceneNode, style: CopiedLayerStyle): SceneNode {
        val base = target.copy(
            fill = style.fill,
            strokeHex = style.strokeHex,
            strokeWidth = style.strokeWidth,
            opacity = style.opacity,
            cornerRadius = style.cornerRadius,
            shadowBlur = style.shadowBlur,
            shadowColorHex = style.shadowColorHex,
            blendMode = style.blendMode,
            strokeCap = style.strokeCap,
            strokeJoin = style.strokeJoin,
            dashOn = style.dashOn,
            dashOff = style.dashOff,
            strokeAlign = style.strokeAlign
        )
        return if (target.type == NodeType.TEXT) {
            base.copy(
                fontSize = style.fontSize ?: base.fontSize,
                fontWeight = style.fontWeight ?: base.fontWeight,
                fontFamily = style.fontFamily ?: base.fontFamily,
                textColorHex = style.textColorHex ?: base.textColorHex
            )
        } else {
            base
        }
    }

    private fun isDarkSurface(hex: String): Boolean {
        val rgb = hexToRgb(hex) ?: return false
        val lum = 0.2126 * rgb.first + 0.7152 * rgb.second + 0.0722 * rgb.third
        return lum < 0.45
    }

    /**
     * Pushes [tokens] across all artboards to:
     * 1) token-bound vector/kit layers,
     * 2) native BlockStyle components, and
     * 3) live HTML/Bencho blocks via matching `blockColors` keys.
     */
    fun syncTokensToNodes(nodes: List<SceneNode>, tokens: DesignTokens): List<SceneNode> {
        val dark = isDarkSurface(tokens.surfaceHex)
        val border = if (dark) "#3F3F46" else "#D4D4D8"

        return nodes.map { node ->
            var next = node

            if (next.tokenBound) {
                next = when (next.kitId) {
                    "ind-cta-primary", "kit-button", "kit-toggle-track" ->
                        next.copy(fill = FillValue(tokens.primaryHex), cornerRadius = tokens.radius)
                    "ind-card-highlight" ->
                        next.copy(fill = FillValue(tokens.surfaceHex), strokeHex = tokens.primaryHex, cornerRadius = tokens.radius)
                    "ind-card-surface", "kit-card", "kit-input" ->
                        next.copy(
                            fill = FillValue(tokens.surfaceHex),
                            strokeHex = if (next.strokeHex != "transparent") border else "transparent",
                            cornerRadius = tokens.radius
                        )
                    "ind-cta-ghost", "ind-bar-muted" ->
                        next.copy(fill = FillValue(if (dark) "#27272A" else "#E4E4E7"), strokeHex = border, cornerRadius = tokens.radius)
                    "ind-panel-muted" ->
                        next.copy(fill = FillValue(if (dark) "#111214" else "#E4E4E7"), strokeHex = border, cornerRadius = tokens.radius)
                    else -> if (next.type == NodeType.STAR) next.copy(fill = FillValue(tokens.primaryHex)) else next
                }
            }

            next.blockStyle?.let { bs ->
                next = next.copy(
                    blockStyle = bs.copy(
                        surfaceHex = tokens.surfaceHex,
                        inkHex = tokens.inkHex,
                        accentHex = tokens.primaryHex,
                        radius = tokens.radius.roundToInt().coerceIn(0, 40)
                    )
                )
            }

            if (next.blockColors.isNotEmpty()) {
                val updatedColors = next.blockColors.mapValues { (key, current) ->
                    mapTokenColorForKey(key, tokens, border, current)
                }
                next = next.copy(blockColors = updatedColors)
            } else if (!next.htmlBlockId.isNullOrBlank() || !next.benchoBlock.isNullOrBlank()) {
                val mapped = buildMap {
                    put("primary", tokens.primaryHex)
                    put("accent", tokens.accentHex)
                    put("surface", tokens.surfaceHex)
                    put("ink", tokens.inkHex)
                    put("muted", tokens.mutedHex)
                }
                next = next.copy(blockColors = mapped)
            }

            next
        }
    }

    private fun mapTokenColorForKey(
        rawKey: String,
        tokens: DesignTokens,
        borderHex: String,
        fallback: String
    ): String {
        val k = rawKey.lowercase()
        return when {
            "accent" in k -> tokens.accentHex
            "primary" in k || "brand" in k || "fill" in k || "active" in k || "button" in k -> tokens.primaryHex
            "surface" in k || "card" in k || "bg" in k || "background" in k || "panel" in k -> tokens.surfaceHex
            "muted" in k || "sub" in k || "secondary" in k -> tokens.mutedHex
            "border" in k || "stroke" in k || "line" in k || "ring" in k -> borderHex
            "ink" in k || "text" in k || "foreground" in k || k == "fg" || "label" in k || "color" in k -> tokens.inkHex
            else -> fallback
        }
    }
}
