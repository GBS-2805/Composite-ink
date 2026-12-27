package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.PathAnchor
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.hypot

/** One continuous outline: anchors with absolute in/out handles (working-grid pixels). */
@Serializable
data class TracedPath(
    val anchors: List<PathAnchor>,
    val closed: Boolean = true
)

/**
 * One traced layer. A filled shape has [fillHex] and no stroke; a line-art stroke has
 * [fillHex] = null and a [strokeWidth] in working-grid pixels (ink is black).
 */
@Serializable
data class TracedLayer(
    val fillHex: String? = null,
    val strokeWidth: Float = 0f,
    val paths: List<TracedPath> = emptyList()
)

/** Result of one trace run: shapes in paint order (first = bottom), in working-grid pixels. */
@Serializable
data class TraceDoc(
    val width: Int,
    val height: Int,
    val layers: List<TracedLayer>,
    val engine: String = ""
) {
    val pointCount: Int get() = layers.sumOf { l -> l.paths.sumOf { it.anchors.size } }

    /**
     * Distinct fill colours, top paint layer first (the palette shown as tokens). Line art has
     * no fills: its ink is black, so it reports the single token #000000.
     */
    val palette: List<String>
        get() {
            val fills = layers.asReversed().mapNotNull { it.fillHex }.distinct()
            return if (fills.isEmpty() && layers.any { it.paths.isNotEmpty() }) listOf("#000000") else fills
        }

    val colourCount: Int get() = palette.size
}

/** Parser for the line protocol written by `rust/vtracer_jni`. */
object TraceProtocol {
    class Parsed(val width: Int, val height: Int, val layers: List<TracedLayer>, val error: String?)

    /**
     * Parses:
     *   OK <width> <height> <shapeCount>
     *   S <fill|none> <strokeWidth>
     *   P M x,y L x,y C x1,y1 x2,y2 x,y Z
     * An ERR line returns [Parsed.error]. Never throws on bad numbers; a broken path is skipped.
     */
    fun parse(text: String): Parsed {
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return Parsed(0, 0, emptyList(), "empty reply")
        if (lines[0].startsWith("ERR ")) return Parsed(0, 0, emptyList(), lines[0].removePrefix("ERR ").trim())
        val head = lines[0].split(" ")
        if (head.size < 4 || head[0] != "OK") return Parsed(0, 0, emptyList(), "bad reply")
        val w = head[1].toIntOrNull() ?: 0
        val h = head[2].toIntOrNull() ?: 0
        val layers = ArrayList<TracedLayer>()
        var fill: String? = null
        var stroke = 0f
        val paths = ArrayList<TracedPath>()
        fun flush() {
            if (paths.isNotEmpty()) {
                layers.add(TracedLayer(fill, stroke, paths.toList()))
                paths.clear()
            }
        }
        for (i in 1 until lines.size) {
            val line = lines[i]
            when {
                line.startsWith("S ") -> {
                    flush()
                    val p = line.split(" ")
                    fill = if (p.getOrNull(1) == "none") null else p.getOrNull(1)
                    stroke = p.getOrNull(2)?.toFloatOrNull() ?: 0f
                }
                line.startsWith("P ") || line == "P" -> {
                    parsePath(line.removePrefix("P").trim())?.let { paths.add(it) }
                }
            }
        }
        flush()
        return Parsed(w, h, layers, null)
    }

    /** Parses `M/L/C/Z` absolute commands into anchors. */
    fun parsePath(d: String): TracedPath? {
        if (d.isBlank()) return null
        val tokens = ArrayList<String>()
        // Commands and numbers may be separated by spaces; point pairs use "x,y".
        val sb = StringBuilder()
        for (c in d) {
            if (c == ' ') {
                if (sb.isNotEmpty()) { tokens.add(sb.toString()); sb.setLength(0) }
            } else sb.append(c)
        }
        if (sb.isNotEmpty()) tokens.add(sb.toString())
        data class Node(var x: Float, var y: Float, var inX: Float, var inY: Float, var outX: Float, var outY: Float, var hasOut: Boolean = false, var hasIn: Boolean = false)
        val nodes = ArrayList<Node>()
        var closed = false
        var i = 0
        fun num(tok: String): Float? = tok.toFloatOrNull()
        fun pt(tok: String): Pair<Float, Float>? {
            val parts = tok.split(",")
            if (parts.size != 2) return null
            val x = parts[0].toFloatOrNull() ?: return null
            val y = parts[1].toFloatOrNull() ?: return null
            return x to y
        }
        while (i < tokens.size) {
            when (tokens[i]) {
                "M", "L" -> {
                    val p = tokens.getOrNull(i + 1)?.let(::pt) ?: break
                    nodes.add(Node(p.first, p.second, p.first, p.second, p.first, p.second))
                    i += 2
                }
                "C" -> {
                    val c1 = tokens.getOrNull(i + 1)?.let(::pt) ?: break
                    val c2 = tokens.getOrNull(i + 2)?.let(::pt) ?: break
                    val p = tokens.getOrNull(i + 3)?.let(::pt) ?: break
                    val prev = nodes.lastOrNull()
                    if (prev != null) {
                        prev.outX = c1.first; prev.outY = c1.second; prev.hasOut = true
                    }
                    nodes.add(Node(p.first, p.second, c2.first, c2.second, p.first, p.second).also { it.hasIn = true })
                    i += 4
                }
                "Z", "z" -> { closed = true; i += 1 }
                else -> i += 1
            }
        }
        // A closed subpath that repeats the first point at the end: fold the last point into the first.
        if (closed && nodes.size > 1) {
            val first = nodes.first()
            val last = nodes.last()
            if (hypot(last.x - first.x, last.y - first.y) < 0.01f) {
                if (last.hasIn) { first.inX = last.inX; first.inY = last.inY }
                nodes.removeAt(nodes.size - 1)
            }
        }
        if (nodes.size < 2) return null
        val anchors = nodes.map { n ->
            PathAnchor(
                id = VectorMath.uid("tr"),
                x = n.x, y = n.y,
                inX = n.inX, inY = n.inY,
                outX = n.outX, outY = n.outY,
                mode = if (n.hasIn || n.hasOut) AnchorMode.CORNER else AnchorMode.CORNER
            )
        }
        return TracedPath(anchors, closed)
    }
}
