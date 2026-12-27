package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.PathAnchor
import net.plantabyte.drptrace.IntervalTracer
import net.plantabyte.drptrace.geometry.BezierCurve
import net.plantabyte.drptrace.geometry.Vec2
import net.plantabyte.drptrace.intmaps.ZOrderIntMap
import net.plantabyte.drptrace.math.HillClimbSolver
import net.plantabyte.drptrace.math.Util
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * DrPTrace 2.0.0 (MIT, net.plantabyte.drptrace, pure Java) on top of the traced outlines:
 *
 *  - [refit] keeps sharp corners ("Keep sharp corners", "DrPTrace Bezier fit"): a vtracer
 *    outline is flattened, split at its corners and every smooth run is fitted with one
 *    DrPTrace cubic. Corners stay exact vertices; surplus nodes go.
 *  - [traceMask] (called by the fallback engine) turns a boolean mask into filled Bezier shapes
 *    with DrPTrace's own patch tracer and parameter solver.
 */
object DrPTraceFit {

    private data class P(val x: Float, val y: Float)

    /** Flattens a path to a dense polyline (about 1.5 px steps). Closed paths drop the repeat end. */
    private fun flatten(path: TracedPath, step: Float = 1.5f): List<P> {
        val a = path.anchors
        if (a.isEmpty()) return emptyList()
        val out = ArrayList<P>()
        val n = a.size
        val segCount = if (path.closed) n else n - 1
        for (i in 0 until segCount) {
            val p = a[i]
            val q = a[(i + 1) % n]
            val straight = hypot(p.outX - p.x, p.outY - p.y) < 0.01f && hypot(q.inX - q.x, q.inY - q.y) < 0.01f
            val len = if (straight) {
                hypot(q.x - p.x, q.y - p.y)
            } else {
                (hypot(p.outX - p.x, p.outY - p.y) + hypot(q.x - p.x, q.y - p.y) +
                    hypot(q.inX - p.x, q.inY - p.y) + hypot(q.inX - q.x, q.inY - q.y)) / 2.2f
            }
            val steps = max(1, (len / step).roundToInt())
            for (s in 0 until steps) {
                val t = s.toFloat() / steps
                if (straight) {
                    out.add(P(p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t))
                } else {
                    val u = 1f - t
                    val x = u * u * u * p.x + 3f * u * u * t * p.outX + 3f * u * t * t * q.inX + t * t * t * q.x
                    val y = u * u * u * p.y + 3f * u * u * t * p.outY + 3f * u * t * t * q.inY + t * t * t * q.y
                    out.add(P(x, y))
                }
            }
        }
        if (!path.closed) out.add(P(a.last().x, a.last().y))
        return out
    }

    /**
     * Refits [path] with DrPTrace cubics. A vertex is a corner when the direction change between
     * the points about [cornerDeg] degrees apart (or about 2 px of arc) is larger than
     * [cornerDeg]. Each run between corners is fitted with one cubic; a closed loop with no
     * corner is cut at its two farthest points. Returns the input unchanged when it is tiny.
     */
    fun refit(path: TracedPath, cornerDeg: Float): TracedPath {
        val pts = flatten(path)
        val n = pts.size
        if (n < 4) return path
        val closed = path.closed

        // Arc-length table for chord sampling.
        val arc = FloatArray(n + 1)
        for (i in 0 until n) {
            val b = pts[(i + 1) % n]
            val d = if (!closed && i == n - 1) 0f else hypot(b.x - pts[i].x, b.y - pts[i].y)
            arc[i + 1] = arc[i] + d
        }
        val perimeter = arc[n]
        if (perimeter < 8f) return path
        // Short chord: long chords smear a corner over the neighbours next to it, which
        // would add a second corner vertex right beside every real one.
        val chord = min(2f, perimeter / 32f)

        fun at(dist: Float, from: Int, dir: Int): P {
            // Walk along the polyline from index `from` by `dir` (+1 forward, -1 backward) to `dist`.
            var remaining = dist
            var i = from
            var guard = 0
            while (remaining > 0f && guard < n) {
                guard++
                val j = if (dir > 0) (i + 1) % n else (i - 1 + n) % n
                if (!closed) {
                    if (dir > 0 && i >= n - 1) break
                    if (dir < 0 && i <= 0) break
                }
                val segLen = arc[i + 1] - arc[i]
                if (segLen <= 0f) { i = j; continue }
                if (remaining >= segLen) {
                    remaining -= segLen
                    i = j
                } else {
                    val t = remaining / segLen
                    return P(pts[i].x + (pts[j].x - pts[i].x) * t, pts[i].y + (pts[j].y - pts[i].y) * t)
                }
            }
            return pts[i]
        }

        val cornerSet = sortedSetOf<Int>()
        if (closed) {
            for (i in 0 until n) {
                val back = at(chord, i, -1)
                val fwd = at(chord, i, 1)
                val ax = pts[i].x - back.x; val ay = pts[i].y - back.y
                val bx = fwd.x - pts[i].x; val by = fwd.y - pts[i].y
                val la = hypot(ax, ay); val lb = hypot(bx, by)
                if (la < 0.01f || lb < 0.01f) continue
                val cosv = ((ax * bx + ay * by) / (la * lb)).coerceIn(-1f, 1f)
                val turn = Math.toDegrees(kotlin.math.acos(cosv).toDouble()).toFloat()
                if (turn > cornerDeg) cornerSet.add(i)
            }
        } else {
            cornerSet.add(0)
            cornerSet.add(n - 1)
            for (i in 1 until n - 1) {
                val back = at(chord, i, -1)
                val fwd = at(chord, i, 1)
                val ax = pts[i].x - back.x; val ay = pts[i].y - back.y
                val bx = fwd.x - pts[i].x; val by = fwd.y - pts[i].y
                val la = hypot(ax, ay); val lb = hypot(bx, by)
                if (la < 0.01f || lb < 0.01f) continue
                val cosv = ((ax * bx + ay * by) / (la * lb)).coerceIn(-1f, 1f)
                val turn = Math.toDegrees(kotlin.math.acos(cosv).toDouble()).toFloat()
                if (turn > cornerDeg) cornerSet.add(i)
            }
        }
        // A closed loop with no corner, or too few corners: cut at the two farthest points.
        val cuts: List<Int>
        if (closed) {
            if (cornerSet.size < 2) {
                var far = 0
                var best = -1f
                for (i in 0 until n) {
                    val d = (pts[i].x - pts[0].x) * (pts[i].x - pts[0].x) + (pts[i].y - pts[0].y) * (pts[i].y - pts[0].y)
                    if (d > best) { best = d; far = i }
                }
                cuts = if (far == 0) listOf(0, n / 2) else listOf(0, far).sorted()
            } else cuts = cornerSet.toList()
        } else cuts = cornerSet.toList()

        // Runs: closed -> consecutive pairs around the loop (last wraps to the first via n).
        data class Run(val from: Int, val to: Int) // indices into an unrolled walk, `to` can be n + first
        val runs = ArrayList<Run>()
        if (closed) {
            for (k in cuts.indices) {
                val a = cuts[k]
                val b = if (k + 1 < cuts.size) cuts[k + 1] else cuts[0] + n
                if (b - a >= 2) runs.add(Run(a, b))
                else if (cuts.size == 1) runs.add(Run(a, a + n))
            }
            if (runs.isEmpty()) return path
        } else {
            for (k in 0 until cuts.size - 1) {
                val a = cuts[k]; val b = cuts[k + 1]
                if (b > a) runs.add(Run(a, b))
            }
            if (runs.isEmpty()) return path
        }
        fun ptAt(i: Int): P = pts[i % n]

        class Node(val x: Float, val y: Float, var outX: Float, var outY: Float, var inX: Float, var inY: Float, var hasOut: Boolean = false, var hasIn: Boolean = false)

        val nodes = LinkedHashMap<Int, Node>()
        fun node(key: Int): Node {
            val p = ptAt(key)
            return nodes.getOrPut(key) { Node(p.x, p.y, p.x, p.y, p.x, p.y) }
        }

        for (run in runs) {
            val startKey = if (run.from >= n) run.from - n else run.from
            val endKey = if (run.to >= n) run.to - n else run.to
            val ns = node(startKey)
            val ne = node(endKey)
            // Sample the run for the fitter: enough points to shape one cubic, capped at 14 so
            // the DrPTrace RMSE stays cheap on runs with hundreds of nodes.
            val samples = ArrayList<P>()
            samples.add(ptAt(run.from))
            val steps = max(2, min(8, (run.to - run.from) / 2))
            for (s in 1 until steps) {
                val idx = run.from + ((run.to - run.from) * s) / steps
                samples.add(ptAt(idx))
            }
            if (run.to - run.from < 2) samples.add(ptAt(run.from + 1))
            samples.add(ptAt(run.to))
            val fitted = fitCubic(samples)
            if (fitted == null) {
                ns.outX = ns.x; ns.outY = ns.y
                ne.inX = ne.x; ne.inY = ne.y
            } else {
                val (c1, c2) = fitted
                ns.outX = c1.x; ns.outY = c1.y; ns.hasOut = true
                ne.inX = c2.x; ne.inY = c2.y; ne.hasIn = true
            }
        }
        val ordered = if (closed) {
            val start = cuts[0]
            // Order nodes by their position on the loop starting at cuts[0].
            nodes.keys.sortedBy { idx -> ((idx - start) % n + n) % n }.map { nodes.getValue(it) }
        } else {
            nodes.keys.sorted().map { nodes.getValue(it) }
        }
        val anchors = ordered.map { nd ->
            PathAnchor(
                id = VectorMath.uid("tr"),
                x = nd.x, y = nd.y,
                inX = nd.inX, inY = nd.inY,
                outX = nd.outX, outY = nd.outY,
                mode = AnchorMode.CORNER
            )
        }
        return if (anchors.size >= 2) TracedPath(anchors, closed) else path
    }

    /**
     * Iteration cap for the DrPTrace hill-climb solver. The library default (10,000) takes about a
     * second per run on a phone when a run does not settle; the step size shrinks 4x on every
     * failed jump, so a good fit settles well inside 80 iterations.
     */
    const val FIT_ITERATIONS = 80

    /** Fits one cubic through sampled points with DrPTrace; null when only a straight line fits. */
    private fun fitCubic(points: List<P>): Pair<P, P>? {
        if (points.size < 4) return null
        val first = points.first()
        val last = points.last()
        val chord = hypot(last.x - first.x, last.y - first.y)
        if (chord < 0.5f) return null
        // Straight run: keep the line.
        var maxDev = 0f
        for (p in points) {
            val dev = abs((last.x - first.x) * (first.y - p.y) - (first.x - p.x) * (last.y - first.y)) / chord
            if (dev > maxDev) maxDev = dev
        }
        if (maxDev < 0.35f) return null
        return try {
            val vecs = points.map { Vec2(it.x.toDouble(), it.y.toDouble()) }.toTypedArray()
            val o = Vec2(first.x.toDouble(), first.y.toDouble())
            val e = Vec2(last.x.toDouble(), last.y.toDouble())
            // DrPTrace's own solver and RMSE, as in BezierCurve.fitToPoints, with a bounded
            // iteration count (the curve starts as the straight chord).
            val score = java.util.function.Function<DoubleArray, Double> { params ->
                Util.RMSE(BezierCurve(o, Vec2(params[0], params[1]), Vec2(params[2], params[3]), e), vecs, 0, vecs.size)
            }
            val opt = HillClimbSolver(0.1, FIT_ITERATIONS).minimize(score, doubleArrayOf(o.x, o.y, e.x, e.y))
            val c1 = P(opt[0].toFloat(), opt[1].toFloat())
            val c2 = P(opt[2].toFloat(), opt[3].toFloat())
            // Reject wild handles (a bug in the solver on near-degenerate runs): use the line.
            var minX = min(first.x, last.x); var maxX = max(first.x, last.x)
            var minY = min(first.y, last.y); var maxY = max(first.y, last.y)
            val span = max(maxX - minX, maxY - minY)
            val limit = span * 3f + 8f
            if (c1.x < minX - limit || c1.x > maxX + limit || c1.y < minY - limit || c1.y > maxY + limit ||
                c2.x < minX - limit || c2.x > maxX + limit || c2.y < minY - limit || c2.y > maxY + limit
            ) null else c1 to c2
        } catch (t: Throwable) {
            null
        }
    }

    /**
     * DrPTrace patch trace of a boolean mask. Every returned layer is one closed Bezier patch
     * (the mask's ink) filled with [fillHex]. Returns an empty list for an empty mask.
     */
    fun traceMask(mask: BooleanArray, w: Int, h: Int, fillHex: String): List<TracedLayer> {
        if (w <= 0 || h <= 0 || mask.isEmpty()) return emptyList()
        val argb = parseHex(fillHex)
        val map = ZOrderIntMap(w, h)
        var any = false
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (mask[row + x]) {
                    map.set(x, y, argb)
                    any = true
                }
            }
        }
        if (!any) return emptyList()
        val shapes = IntervalTracer(2).traceAllShapes(map)
        val layers = ArrayList<TracedLayer>()
        for (shape in shapes) {
            if (shape.getColor() != argb) continue
            val anchors = ArrayList<PathAnchor>()
            val curves = shape
            if (curves.isEmpty()) continue
            for (i in curves.indices) {
                val c = curves[i]
                val p1 = c.p1
                val prevOut = if (i > 0) curves[i - 1].p2 else curves[curves.size - 1].p2
                anchors.add(
                    PathAnchor(
                        id = VectorMath.uid("tr"),
                        x = p1.x.toFloat(), y = p1.y.toFloat(),
                        inX = prevOut.x.toFloat(), inY = prevOut.y.toFloat(),
                        outX = c.p2.x.toFloat(), outY = c.p2.y.toFloat(),
                        mode = AnchorMode.CORNER
                    )
                )
            }
            if (anchors.size >= 2) {
                layers.add(TracedLayer(fillHex = fillHex, strokeWidth = 0f, paths = listOf(TracedPath(anchors, true))))
            }
        }
        return layers
    }

    private fun parseHex(hex: String): Int {
        val clean = hex.trim().removePrefix("#")
        val v = clean.toLongOrNull(16) ?: 0L
        return (0xFF000000L or (v and 0xFFFFFFL)).toInt()
    }
}
