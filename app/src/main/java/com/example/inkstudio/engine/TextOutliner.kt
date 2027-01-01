package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.tom_roush.fontbox.ttf.GlyphDescription
import com.tom_roush.fontbox.ttf.TrueTypeFont
import kotlin.math.abs

/**
 * Turns text into editable vector contours using the TrueType outlines of the
 * bundled font files through FontBox. No Android classes are needed, so the
 * same code runs on device, in PDF export and in JVM tests.
 *
 * Output anchors are in the text layer's local box (0..width, 0..height, y down).
 */
object TextOutliner {

    private const val ON_CURVE = 0x01

    fun contours(node: SceneNode, font: TrueTypeFont): List<List<PathAnchor>>? {
        val raw = node.text ?: node.name
        val base = contours(
            text = raw,
            font = font,
            fontSize = node.fontSize,
            letterSpacingEm = node.letterSpacingEm,
            lineHeightMultiplier = node.lineHeightMultiplier,
            italic = node.textItalic,
            align = node.textAlign,
            maxWidth = node.width,
            transform = node.textTransform
        ) ?: return null
        if (!FontFiles.usesSynthBold(node.fontFamily, node.fontWeight)) return base
        // The canvas fakes bold with a stroke. Bake that stroke into the contours so the
        // outlined layer has the same thickness as the text on the canvas.
        val size = node.fontSize.coerceIn(10f, 96f)
        val asked = (abs(node.scaleX) + abs(node.scaleY)) / 2f
        val factor = if (asked < 0.01f) 1f else asked
        val localWidth = FontFiles.fakeBoldStrokeWidth(size * factor) / factor
        return ContourGeometry.expandNonzeroFill(base, localWidth) ?: base
    }

    fun contours(
        text: String,
        font: TrueTypeFont,
        fontSize: Float,
        letterSpacingEm: Float = 0f,
        lineHeightMultiplier: Float = 1.25f,
        italic: Boolean = false,
        align: String = "left",
        maxWidth: Float = 0f,
        transform: String = "none"
    ): List<List<PathAnchor>>? = runCatching {
        val unitsPerEm = font.unitsPerEm.coerceAtLeast(1)
        val scale = fontSize.coerceIn(1f, 2000f) / unitsPerEm
        val cmap = font.unicodeCmap
        val metrics = font.horizontalMetrics
        val glyphTable = font.glyph
        val tracking = fontSize * letterSpacingEm.coerceIn(-0.2f, 1f)
        val lineHeight = fontSize * lineHeightMultiplier.coerceIn(0.6f, 4f)
        val clean = TypographyMath.applyTransform(text.replace("\r\n", "\n").replace("\r", "\n"), transform)
        val lines = wrapLines(clean, cmap, metrics, scale, tracking, maxWidth)
        if (lines.isEmpty()) return null

        val fontCache = HashMap<Int, GlyphDescription?>()
        val contours = mutableListOf<List<PathAnchor>>()
        val baselineStart = fontSize * 0.95f

        lines.forEachIndexed { lineIndex, line ->
            val width = lineWidth(line, cmap, metrics, scale, tracking)
            val dx = when (align.lowercase()) {
                "center" -> (maxWidth - width).coerceAtLeast(0f) / 2f
                "right", "end" -> (maxWidth - width).coerceAtLeast(0f)
                else -> 0f
            }
            val baselineY = baselineStart + lineIndex * lineHeight
            var penX = dx
            var i = 0
            while (i < line.length) {
                val cp = line.codePointAt(i)
                val charCount = Character.charCount(cp)
                val gid = cmap.getGlyphId(cp)
                val desc = fontCache.getOrPut(gid) {
                    runCatching {
                        val glyph = glyphTable.getGlyph(gid)
                        glyph?.description.also { it?.resolve() }
                    }.getOrNull()
                }
                if (desc != null && desc.contourCount > 0) {
                    val advance = runCatching { metrics.getAdvanceWidth(gid) }.getOrDefault(0)
                    val glyphContours = glyphToContours(
                        desc = desc,
                        penX = penX,
                        baselineY = baselineY,
                        scale = scale,
                        italic = italic
                    )
                    contours += glyphContours
                }
                penX += runCatching { metrics.getAdvanceWidth(gid) }.getOrDefault(0) * scale + tracking
                i += charCount
            }
        }
        contours.filter { it.size >= 2 }.ifEmpty { null }
    }.getOrNull()

    private fun lineWidth(
        line: String,
        cmap: com.tom_roush.fontbox.ttf.CmapSubtable,
        metrics: com.tom_roush.fontbox.ttf.HorizontalMetricsTable,
        scale: Float,
        tracking: Float
    ): Float {
        var width = 0f
        var count = 0
        var i = 0
        while (i < line.length) {
            val cp = line.codePointAt(i)
            val gid = cmap.getGlyphId(cp)
            width += runCatching { metrics.getAdvanceWidth(gid) }.getOrDefault(0) * scale + tracking
            count++
            i += Character.charCount(cp)
        }
        return if (count > 0) width - tracking else 0f
    }

    private fun wrapLines(
        text: String,
        cmap: com.tom_roush.fontbox.ttf.CmapSubtable,
        metrics: com.tom_roush.fontbox.ttf.HorizontalMetricsTable,
        scale: Float,
        tracking: Float,
        maxWidth: Float
    ): List<String> {
        val out = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (maxWidth <= 1f || paragraph.isEmpty()) {
                out += paragraph
                return@forEach
            }
            val words = paragraph.split(' ')
            var current = ""
            words.forEach { word ->
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (current.isNotEmpty() && lineWidth(candidate, cmap, metrics, scale, tracking) > maxWidth) {
                    out += current
                    current = word
                } else {
                    current = candidate
                }
            }
            out += current
        }
        return out
    }

    /** Converts one TrueType glyph into cubic-anchor contours in layer-local space. */
    private fun glyphToContours(
        desc: GlyphDescription,
        penX: Float,
        baselineY: Float,
        scale: Float,
        italic: Boolean
    ): List<List<PathAnchor>> {
        val result = mutableListOf<List<PathAnchor>>()
        var startPoint = 0
        for (c in 0 until desc.contourCount) {
            val endPoint = desc.getEndPtOfContours(c)
            if (endPoint < startPoint) continue
            val count = endPoint - startPoint + 1
            val xs = FloatArray(count)
            val ys = FloatArray(count)
            val on = BooleanArray(count)
            for (k in 0 until count) {
                val idx = startPoint + k
                val fx = desc.getXCoordinate(idx).toFloat()
                val fy = desc.getYCoordinate(idx).toFloat()
                val sx = if (italic) fx + fy * 0.2f else fx
                xs[k] = penX + sx * scale
                ys[k] = baselineY - fy * scale
                on[k] = (desc.getFlags(idx).toInt() and ON_CURVE) != 0
            }
            startPoint = endPoint + 1
            if (count < 2) continue
            val contour = contourAnchors(xs, ys, on)
            if (contour.size >= 2) result += contour
        }
        return result
    }

    /**
     * TrueType quadratic contour with implied on-curve midpoints, converted to
     * cubic Bezier anchors. The closing anchor is merged into the first one.
     */
    private fun contourAnchors(xs: FloatArray, ys: FloatArray, on: BooleanArray): List<PathAnchor> {
        val n = xs.size
        // Expand off-curve runs with implied on-curve midpoints.
        data class P(val x: Float, val y: Float, val on: Boolean)
        val pts = ArrayList<P>(n + 4)
        for (i in 0 until n) {
            pts += P(xs[i], ys[i], on[i])
            val next = (i + 1) % n
            if (!on[i] && !on[next]) {
                pts += P((xs[i] + xs[next]) / 2f, (ys[i] + ys[next]) / 2f, true)
            }
        }
        // Rotate so the list starts at an on-curve point.
        var firstOn = pts.indexOfFirst { it.on }
        if (firstOn < 0) return emptyList()
        val ordered = ArrayList<P>(pts.size)
        for (i in pts.indices) ordered += pts[(firstOn + i) % pts.size]
        // Close the contour back to its first point. If it ends on a control point,
        // the closing end is the start point. If it ends on an on-curve point (the usual
        // case), the closing line back to the start is a real segment and its point
        // must stay an anchor, so append the start in both cases.
        if (ordered.size > 1) ordered += ordered.first()

        data class Seg(val c1x: Float, val c1y: Float, val c2x: Float, val c2y: Float, val ex: Float, val ey: Float)
        val segs = mutableListOf<Seg>()
        var curX = ordered.first().x
        var curY = ordered.first().y
        var i = 1
        while (i < ordered.size) {
            val p = ordered[i]
            if (p.on) {
                segs += Seg(curX, curY, p.x, p.y, p.x, p.y)
                curX = p.x
                curY = p.y
                i++
            } else {
                val end = if (i + 1 < ordered.size) ordered[i + 1] else ordered.first()
                val c1x = curX + 2f / 3f * (p.x - curX)
                val c1y = curY + 2f / 3f * (p.y - curY)
                val c2x = end.x + 2f / 3f * (p.x - end.x)
                val c2y = end.y + 2f / 3f * (p.y - end.y)
                segs += Seg(c1x, c1y, c2x, c2y, end.x, end.y)
                curX = end.x
                curY = end.y
                i += 2
            }
        }
        if (segs.isEmpty()) return emptyList()

        val anchors = mutableListOf<PathAnchor>()
        val start = ordered.first()
        val lastSeg = segs.last()
        anchors += PathAnchor(
            id = VectorMath.uid("t"),
            x = start.x,
            y = start.y,
            inX = lastSeg.c2x,
            inY = lastSeg.c2y,
            outX = segs.first().c1x,
            outY = segs.first().c1y,
            mode = AnchorMode.SMOOTH
        )
        for (s in 0 until segs.size - 1) {
            val nextSeg = segs[s + 1]
            anchors += PathAnchor(
                id = VectorMath.uid("t"),
                x = segs[s].ex,
                y = segs[s].ey,
                inX = segs[s].c2x,
                inY = segs[s].c2y,
                outX = nextSeg.c1x,
                outY = nextSeg.c1y,
                mode = AnchorMode.SMOOTH
            )
        }
        return anchors
    }
}
