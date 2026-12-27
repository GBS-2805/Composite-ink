package com.example.inkstudio.engine

import com.example.inkstudio.data.SavedAsset
import kotlin.math.abs
import kotlin.math.hypot
import java.util.Locale

/** SVG export of a traced document or a saved asset. Keeps paths, fills, strokes and holes. */
object TraceSvg {

    fun ofAsset(asset: SavedAsset): String = ofDoc(
        TraceDoc(
            width = asset.width.coerceAtLeast(1),
            height = asset.height.coerceAtLeast(1),
            layers = asset.layers,
            engine = asset.engine
        )
    )

    fun ofDoc(doc: TraceDoc): String {
        val w = doc.width.coerceAtLeast(1)
        val h = doc.height.coerceAtLeast(1)
        val sb = StringBuilder(64 * 1024)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$w\" height=\"$h\" viewBox=\"0 0 $w $h\">\n")
        for (layer in doc.layers) {
            val d = layer.paths.joinToString(" ") { pathData(it) }
            if (d.isBlank()) continue
            val fill = layer.fillHex
            if (fill == null) {
                sb.append(
                    "<path d=\"$d\" fill=\"none\" stroke=\"#000000\" stroke-width=\"${num(layer.strokeWidth)}\" " +
                        "stroke-linecap=\"round\" stroke-linejoin=\"round\"/>\n"
                )
            } else {
                val open = layer.paths.any { !it.closed }
                val rule = if (open) "nonzero" else "evenodd"
                sb.append("<path d=\"$d\" fill=\"$fill\" fill-rule=\"$rule\"/>\n")
            }
        }
        sb.append("</svg>\n")
        return sb.toString()
    }

    /** Path data in working-grid pixels: M, C/L commands, Z for closed paths. */
    fun pathData(path: TracedPath): String {
        val a = path.anchors
        if (a.size < 2) return ""
        val sb = StringBuilder()
        sb.append("M ").append(num(a[0].x)).append(' ').append(num(a[0].y))
        val n = a.size
        val segs = if (path.closed) n else n - 1
        for (i in 0 until segs) {
            val p = a[i]
            val q = a[(i + 1) % n]
            if (isStraight(p.outX, p.outY, q.inX, q.inY, p.x, p.y, q.x, q.y)) {
                sb.append(" L ").append(num(q.x)).append(' ').append(num(q.y))
            } else {
                sb.append(" C ")
                    .append(num(p.outX)).append(' ').append(num(p.outY)).append(' ')
                    .append(num(q.inX)).append(' ').append(num(q.inY)).append(' ')
                    .append(num(q.x)).append(' ').append(num(q.y))
            }
        }
        if (path.closed) sb.append(" Z")
        return sb.toString()
    }

    private fun isStraight(ox: Float, oy: Float, ix: Float, iy: Float, x1: Float, y1: Float, x2: Float, y2: Float): Boolean =
        hypot(ox - x1, oy - y1) < 0.01f && hypot(ix - x2, iy - y2) < 0.01f

    private fun num(v: Float): String {
        if (abs(v - v.toInt()) < 0.005f) return v.toInt().toString()
        return String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
    }
}
