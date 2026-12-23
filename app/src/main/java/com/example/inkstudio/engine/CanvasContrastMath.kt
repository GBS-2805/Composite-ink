package com.example.inkstudio.engine

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure-JVM WCAG contrast helper used by the canvas renderer to keep light/cream text
 * readable when viewing a board on a light canvas background, without mutating the
 * saved layer color.
 */
object CanvasContrastMath {

    data class Rgb(val r: Int, val g: Int, val b: Int)

    fun parseRgb(hex: String?): Rgb? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#")
        return when (cleaned.length) {
            3 -> {
                val r = cleaned[0].digitToIntOrNull(16) ?: return null
                val g = cleaned[1].digitToIntOrNull(16) ?: return null
                val b = cleaned[2].digitToIntOrNull(16) ?: return null
                Rgb(r * 17, g * 17, b * 17)
            }
            6 -> {
                val v = cleaned.toIntOrNull(16) ?: return null
                Rgb((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
            }
            8 -> {
                val a = cleaned.substring(0, 2).toIntOrNull(16) ?: return null
                if (a < 24) return null
                val v = cleaned.substring(2).toIntOrNull(16) ?: return null
                Rgb((v shr 16) and 0xFF, (v shr 8) and 0xFF, v and 0xFF)
            }
            else -> null
        }
    }

    fun toHex(rgb: Rgb): String = String.format(
        Locale.US,
        "#%02X%02X%02X",
        rgb.r.coerceIn(0, 255),
        rgb.g.coerceIn(0, 255),
        rgb.b.coerceIn(0, 255)
    )

    private fun channelLinear(c: Int): Double {
        val s = (c.coerceIn(0, 255)) / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    fun relativeLuminance(rgb: Rgb): Double =
        0.2126 * channelLinear(rgb.r) +
            0.7152 * channelLinear(rgb.g) +
            0.0722 * channelLinear(rgb.b)

    fun contrastRatio(hexA: String, hexB: String): Double {
        val a = parseRgb(hexA) ?: return 21.0
        val b = parseRgb(hexB) ?: return 21.0
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    /**
     * Finds the topmost opaque non-text layer behind [target] (by list order) whose bounds
     * contain [target]'s center, returning its solid color hex if it looks opaque.
     */
    fun backdropHexBehind(target: SceneNode, allNodesOnBoard: List<SceneNode>): String? {
        val cx = target.x + max(2f, target.width) / 2f
        val cy = target.y + max(2f, target.height) / 2f
        val targetIndex = allNodesOnBoard.indexOfFirst { it.id == target.id }
        val limit = if (targetIndex >= 0) targetIndex else allNodesOnBoard.size
        for (i in limit - 1 downTo 0) {
            val n = allNodesOnBoard[i]
            if (!n.visible || n.type == NodeType.TEXT || n.type == NodeType.LINE) continue
            if (n.opacity < 0.65f) continue
            if (!n.htmlBlockId.isNullOrBlank()) continue
            val right = n.x + max(2f, n.width)
            val bottom = n.y + max(2f, n.height)
            if (cx in n.x..right && cy in n.y..bottom) {
                val fillHex = n.fill.solidHex
                if (fillHex.equals("transparent", ignoreCase = true)) continue
                val rgb = parseRgb(fillHex) ?: continue
                if (n.fill.gradient == null && rgb.r in 0..255) {
                    return fillHex
                }
            }
        }
        return null
    }

    /**
     * Returns the display hex to use for a text layer on canvas. When [themeDark] is false
     * and the effective backdrop behind the text is light (luminance >= 0.55), very low
     * contrast text (< 2.6:1, such as cream #F2EEE6 on #FFFFFF) is shifted to a readable
     * dark ink while preserving hue saturation for tinted colors. Dark themes and text placed
     * over dark shapes/cards are left completely untouched.
     */
    fun resolveDisplayTextHex(
        textHex: String,
        artboardBgHex: String,
        themeDark: Boolean,
        backdropHex: String? = null
    ): String {
        if (themeDark) return textHex
        val bgHex = backdropHex?.takeIf { it.startsWith("#") }
            ?: artboardBgHex.takeIf { it.startsWith("#") }
            ?: "#FFFFFF"
        val bgRgb = parseRgb(bgHex) ?: return textHex
        val fgRgb = parseRgb(textHex) ?: return textHex
        val bgLum = relativeLuminance(bgRgb)
        if (bgLum < 0.55) return textHex
        val fgLum = relativeLuminance(fgRgb)
        if (fgLum < bgLum && contrastRatio(textHex, bgHex) >= 2.6) return textHex
        val ratio = contrastRatio(textHex, bgHex)
        if (ratio >= 2.6) return textHex

        // Low contrast on a light backdrop: near-neutral colors map to crisp slate ink;
        // chromatic colors darken proportionally until they reach >= 4.5:1 contrast.
        val maxC = max(fgRgb.r, max(fgRgb.g, fgRgb.b))
        val minC = min(fgRgb.r, min(fgRgb.g, fgRgb.b))
        val saturation = if (maxC == 0) 0f else (maxC - minC).toFloat() / maxC.toFloat()
        if (saturation < 0.22f) return "#18181B"

        var factor = 0.72f
        var candidate = fgRgb
        repeat(8) {
            candidate = Rgb(
                (fgRgb.r * factor).toInt().coerceIn(0, 255),
                (fgRgb.g * factor).toInt().coerceIn(0, 255),
                (fgRgb.b * factor).toInt().coerceIn(0, 255)
            )
            val candHex = toHex(candidate)
            if (contrastRatio(candHex, bgHex) >= 4.5) return candHex
            factor *= 0.70f
        }
        return "#18181B"
    }
}
