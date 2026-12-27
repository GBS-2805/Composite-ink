package com.example.inkstudio.engine

import androidx.compose.ui.geometry.Offset
import com.example.inkstudio.model.PathAnchor
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import java.util.Random

/**
 * Phase F item 11: image trace. Pure math: no Android or Bitmap calls.
 *
 * Pipeline: optional 3x3 blur -> k-means quantize over RGB with a fixed seed -> optional
 * background removal from the border colour -> one majority-filter pass -> per colour
 * layer contour trace on pixel edges (marching-squares style cracks) -> Douglas-Peucker
 * simplify at 1 px -> refit with [VectorMath.fitCatmullRomAnchors]. A colour layer is one
 * compound path: its largest outer loop is [ColorLayer.anchors], other outer loops and
 * holes are [ColorLayer.extraContours] (even-odd fill cuts the holes).
 *
 * Input pixels are non-premultiplied ARGB ints (`0xAARRGGBB`). Pixels with alpha < 128 are
 * transparent and never take part in a trace.
 */
object ImageTrace {
    const val MAX_POINTS_PER_COLOR = 4000
    const val WORK_LONG_SIDE = 1200
    const val WORK_LONG_SIDE_DETAIL = 1600
    const val WORK_LONG_SIDE_QUICK = 600
    const val DEFAULT_SEED = 20241224
    val COLOR_MODES = listOf(1, 2, 3, 4, 8)
    const val FAIL_MESSAGE = "Could not trace this image, try fewer colours"
    const val CAP_MESSAGE = "Too many points: stopped at 4000 points on one colour"

    data class Settings(
        val colors: Int = 4,
        val removeBackground: Boolean = false,
        val highDetail: Boolean = false,
        val smooth: Boolean = true
    )

    data class Point(val x: Float, val y: Float)

    /**
     * One colour layer. [anchors] and [extraContours] are node-local anchors in working-grid
     * pixels (closed loops fitted with the Catmull-Rom fitter); even-odd fill applies.
     */
    data class ColorLayer(
        val colorHex: String,
        val rgb: Int,
        val pixelCount: Int,
        val anchors: List<PathAnchor>,
        val extraContours: List<List<PathAnchor>>
    )

    data class Result(
        val ok: Boolean,
        val message: String,
        val gridWidth: Int,
        val gridHeight: Int,
        val layers: List<ColorLayer>
    )

    /** [centroids] are 0xRRGGBB colours; [index] is the label per pixel (-1 = transparent or removed background). */
    data class Quantized(val centroids: IntArray, val index: IntArray)

    /** How far the k-means training goes; enough for a stable palette, cheap on a working grid. */
    private const val TRAIN_SAMPLES = 16_000
    private const val MAX_ITERATIONS = 20

    fun hexOf(rgb: Int): String = String.format("#%06X", rgb and 0xFFFFFF)

    /** Working grid that keeps the source aspect ratio: long side is 1200 px, or 1600 px with High detail. */
    fun workingGrid(srcW: Int, srcH: Int, highDetail: Boolean): Pair<Int, Int> {
        if (srcW <= 0 || srcH <= 0) return 1 to 1
        val long = if (highDetail) WORK_LONG_SIDE_DETAIL else WORK_LONG_SIDE
        return if (srcW >= srcH) {
            long to max(1, (srcH.toDouble() * long / srcW.toDouble()).roundToInt())
        } else {
            max(1, (srcW.toDouble() * long / srcH.toDouble()).roundToInt()) to long
        }
    }

    /** Working grid for the quick first pass: 600 px long side. */
    fun quickWorkingGrid(srcW: Int, srcH: Int): Pair<Int, Int> {
        if (srcW <= 0 || srcH <= 0) return 1 to 1
        val long = WORK_LONG_SIDE_QUICK
        return if (srcW >= srcH) {
            long to max(1, (srcH.toDouble() * long / srcW.toDouble()).roundToInt())
        } else {
            max(1, (srcW.toDouble() * long / srcH.toDouble()).roundToInt()) to long
        }
    }

    /**
     * Area-average (box) resample to the working grid. This only feeds the trace; the
     * original image node is never touched.
     */
    fun scaleToGrid(argb: IntArray, srcW: Int, srcH: Int, dstW: Int, dstH: Int): IntArray {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0 || argb.size < srcW * srcH) return IntArray(0)
        val out = IntArray(dstW * dstH)
        val sx = srcW.toFloat() / dstW.toFloat()
        val sy = srcH.toFloat() / dstH.toFloat()
        for (dy in 0 until dstH) {
            val y0 = dy * sy
            val y1 = y0 + sy
            val iy0 = floor(y0).toInt().coerceIn(0, srcH - 1)
            val iy1 = ceil(y1).toInt().coerceIn(0, srcH)
            for (dx in 0 until dstW) {
                val x0 = dx * sx
                val x1 = x0 + sx
                val ix0 = floor(x0).toInt().coerceIn(0, srcW - 1)
                val ix1 = ceil(x1).toInt().coerceIn(0, srcW)
                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                var aSum = 0f
                var wSum = 0f
                for (py in iy0 until iy1) {
                    val wy = min(y1, py + 1f) - max(y0, py.toFloat())
                    if (wy <= 0f) continue
                    for (px in ix0 until ix1) {
                        val wx = min(x1, px + 1f) - max(x0, px.toFloat())
                        if (wx <= 0f) continue
                        val w = wx * wy
                        val c = argb[py * srcW + px]
                        val a = ((c ushr 24) and 0xFF) / 255f
                        rSum += ((c shr 16) and 0xFF) * a * w
                        gSum += ((c shr 8) and 0xFF) * a * w
                        bSum += (c and 0xFF) * a * w
                        aSum += a * w
                        wSum += w
                    }
                }
                out[dy * dstW + dx] = if (wSum <= 0f || aSum <= 0f) {
                    0
                } else {
                    val af = (aSum / wSum).coerceIn(0f, 1f)
                    val a = (af * 255f).roundToInt().coerceIn(0, 255)
                    val r = (rSum / aSum).roundToInt().coerceIn(0, 255)
                    val g = (gSum / aSum).roundToInt().coerceIn(0, 255)
                    val b = (bSum / aSum).roundToInt().coerceIn(0, 255)
                    (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return out
    }

    /** Light 3x3 blur on RGB; alpha is preserved and transparent pixels carry no weight. */
    fun boxBlur3x3(argb: IntArray, w: Int, h: Int): IntArray {
        if (w <= 0 || h <= 0 || argb.size < w * h) return argb.copyOf()
        val out = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val c = argb[y * w + x]
                var rSum = 0f
                var gSum = 0f
                var bSum = 0f
                var wSum = 0f
                for (oy in -1..1) {
                    val yy = y + oy
                    if (yy < 0 || yy >= h) continue
                    for (ox in -1..1) {
                        val xx = x + ox
                        if (xx < 0 || xx >= w) continue
                        val n = argb[yy * w + xx]
                        val a = ((n ushr 24) and 0xFF) / 255f
                        if (a <= 0f) continue
                        rSum += ((n shr 16) and 0xFF) * a
                        gSum += ((n shr 8) and 0xFF) * a
                        bSum += (n and 0xFF) * a
                        wSum += a
                    }
                }
                out[y * w + x] = if (wSum <= 0f) {
                    c
                } else {
                    val a = c ushr 24 and 0xFF
                    val r = (rSum / wSum).roundToInt().coerceIn(0, 255)
                    val g = (gSum / wSum).roundToInt().coerceIn(0, 255)
                    val b = (bSum / wSum).roundToInt().coerceIn(0, 255)
                    (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
        return out
    }

    /**
     * k-means over RGB with a fixed seed (k-means++ start on a deterministic subsample).
     * k is 1..8; transparent pixels get label -1. When k is larger than the number of
     * distinct colours, extra centroids collapse onto existing colours.
     */
    fun quantize(argb: IntArray, w: Int, h: Int, k: Int, seed: Int = DEFAULT_SEED): Quantized {
        val n = min(argb.size, w * h)
        val kk = k.coerceIn(1, COLOR_MODES.max())
        val index = IntArray(n) { -1 }
        if (n <= 0) return Quantized(IntArray(0), index)

        // Deterministic subsample of opaque pixels for training.
        var opaque = 0
        for (i in 0 until n) if ((argb[i] ushr 24) >= 128) opaque++
        if (opaque == 0) return Quantized(IntArray(0), index)
        val stride = max(1, opaque / TRAIN_SAMPLES)
        val train = IntArray((opaque + stride - 1) / stride)
        var t = 0
        var seen = 0
        for (i in 0 until n) {
            if ((argb[i] ushr 24) < 128) continue
            if (seen % stride == 0 && t < train.size) train[t++] = argb[i] and 0xFFFFFF
            seen++
        }
        val m = t
        if (m == 0) return Quantized(IntArray(0), index)

        // k-means++ initialisation from the seed.
        val rnd = Random(seed.toLong())
        val cr = IntArray(kk)
        val cg = IntArray(kk)
        val cb = IntArray(kk)
        var first = train[rnd.nextInt(m)]
        cr[0] = (first shr 16) and 0xFF; cg[0] = (first shr 8) and 0xFF; cb[0] = first and 0xFF
        var used = 1
        val dist = DoubleArray(m) { Double.MAX_VALUE }
        while (used < kk) {
            var total = 0.0
            for (i in 0 until m) {
                val c = train[i]
                val dr = ((c shr 16) and 0xFF) - cr[used - 1]
                val dg = ((c shr 8) and 0xFF) - cg[used - 1]
                val db = (c and 0xFF) - cb[used - 1]
                val d = (dr * dr + dg * dg + db * db).toDouble()
                if (d < dist[i]) dist[i] = d
                total += dist[i]
            }
            val pick: Int
            if (total <= 0.0) {
                pick = rnd.nextInt(m)
            } else {
                val target = rnd.nextDouble() * total
                var acc = 0.0
                var p = m - 1
                for (i in 0 until m) {
                    acc += dist[i]
                    if (acc >= target) { p = i; break }
                }
                pick = p
            }
            val c = train[pick]
            cr[used] = (c shr 16) and 0xFF; cg[used] = (c shr 8) and 0xFF; cb[used] = c and 0xFF
            used++
        }

        // Lloyd iterations on the subsample.
        val assign = IntArray(m)
        for (iter in 0 until MAX_ITERATIONS) {
            var changed = false
            for (i in 0 until m) {
                val c = train[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                var best = 0
                var bestD = Int.MAX_VALUE
                for (j in 0 until kk) {
                    val dr = r - cr[j]
                    val dg = g - cg[j]
                    val db = b - cb[j]
                    val d = dr * dr + dg * dg + db * db
                    if (d < bestD) { bestD = d; best = j }
                }
                if (assign[i] != best) { assign[i] = best; changed = true }
            }
            val sr = LongArray(kk); val sg = LongArray(kk); val sb = LongArray(kk); val sc = IntArray(kk)
            for (i in 0 until m) {
                val c = train[i]
                val j = assign[i]
                sr[j] += ((c shr 16) and 0xFF).toLong()
                sg[j] += ((c shr 8) and 0xFF).toLong()
                sb[j] += (c and 0xFF).toLong()
                sc[j]++
            }
            for (j in 0 until kk) {
                if (sc[j] > 0) {
                    cr[j] = (sr[j] / sc[j]).toInt()
                    cg[j] = (sg[j] / sc[j]).toInt()
                    cb[j] = (sb[j] / sc[j]).toInt()
                } else {
                    // Empty cluster: move it onto the subsample pixel farthest from its own centroid.
                    var far = 0
                    var farD = -1
                    for (i in 0 until m) {
                        val c = train[i]
                        val jj = assign[i]
                        val dr = ((c shr 16) and 0xFF) - cr[jj]
                        val dg = ((c shr 8) and 0xFF) - cg[jj]
                        val db = (c and 0xFF) - cb[jj]
                        val d = dr * dr + dg * dg + db * db
                        if (d > farD) { farD = d; far = i }
                    }
                    val c = train[far]
                    cr[j] = (c shr 16) and 0xFF; cg[j] = (c shr 8) and 0xFF; cb[j] = c and 0xFF
                    changed = true
                }
            }
            if (!changed && iter > 0) break
        }

        // Final centroids from ALL opaque pixels, then assign every pixel.
        val sr = LongArray(kk); val sg = LongArray(kk); val sb = LongArray(kk); val sc = IntArray(kk)
        for (i in 0 until n) {
            val c = argb[i]
            if ((c ushr 24) < 128) { index[i] = -1; continue }
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            var best = 0
            var bestD = Int.MAX_VALUE
            for (j in 0 until kk) {
                val dr = r - cr[j]
                val dg = g - cg[j]
                val db = b - cb[j]
                val d = dr * dr + dg * dg + db * db
                if (d < bestD) { bestD = d; best = j }
            }
            index[i] = best
            sr[best] += r.toLong(); sg[best] += g.toLong(); sb[best] += b.toLong(); sc[best]++
        }
        val centroids = IntArray(kk)
        for (j in 0 until kk) {
            centroids[j] = if (sc[j] > 0) {
                (((sr[j] / sc[j]).toInt() and 0xFF) shl 16) or
                    (((sg[j] / sc[j]).toInt() and 0xFF) shl 8) or
                    ((sb[j] / sc[j]).toInt() and 0xFF)
            } else {
                (cr[j] shl 16) or (cg[j] shl 8) or cb[j]
            }
        }
        return Quantized(centroids, index)
    }

    /**
     * Remove the background: the label that dominates along the image border is set to -1
     * (ignored by every later step). No-op when the border has no opaque pixel.
     */
    fun removeBackground(argb: IntArray, index: IntArray, w: Int, h: Int, centroids: IntArray): IntArray {
        val out = index.copyOf()
        if (w <= 0 || h <= 0 || index.size < w * h) return out
        val counts = IntArray(centroids.size)
        fun vote(x: Int, y: Int) {
            val i = y * w + x
            if (i >= index.size) return
            if ((argb[i] ushr 24) < 128) return
            val l = index[i]
            if (l >= 0 && l < counts.size) counts[l]++
        }
        for (x in 0 until w) { vote(x, 0); if (h > 1) vote(x, h - 1) }
        for (y in 0 until h) { vote(0, y); if (w > 1) vote(w - 1, y) }
        var best = -1
        var bestCount = 0
        for (l in counts.indices) {
            if (counts[l] > bestCount) { bestCount = counts[l]; best = l }
        }
        if (best < 0) return out
        for (i in 0 until min(out.size, w * h)) if (out[i] == best) out[i] = -1
        return out
    }

    /**
     * One majority-filter pass: every opaque pixel takes the most common label among its 8
     * neighbours and itself. Ties keep the pixel's own label. Pixels with label -1 stay -1
     * and carry no votes, so a removed background never bleeds into a shape.
     */
    fun majorityFilter(index: IntArray, w: Int, h: Int): IntArray {
        val out = index.copyOf()
        if (w <= 0 || h <= 0 || index.size < w * h) return out
        val counts = HashMap<Int, Int>(16)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val own = index[i]
                if (own < 0) continue
                counts.clear()
                var bestLabel = own
                var bestCount = 0
                for (oy in -1..1) {
                    val yy = y + oy
                    if (yy < 0 || yy >= h) continue
                    for (ox in -1..1) {
                        val xx = x + ox
                        if (xx < 0 || xx >= w) continue
                        val l = index[yy * w + xx]
                        if (l < 0) continue
                        val c = (counts[l] ?: 0) + 1
                        counts[l] = c
                        if (c > bestCount || (c == bestCount && l == own)) {
                            bestCount = c
                            bestLabel = l
                        }
                    }
                }
                out[i] = bestLabel
            }
        }
        return out
    }

    /**
     * Marching-squares style trace on pixel edges (crack following). Each boundary edge
     * runs with the mask pixel on its right, so outer loops have a positive [signedArea]
     * and holes a negative one. Vertices sit on integer pixel corners. At an ambiguous
     * corner (two mask pixels meeting diagonally) the walk takes the tightest turn, so
     * 4-connected mask pixels stay separate loops.
     */
    fun contours(mask: BooleanArray, w: Int, h: Int): List<List<Point>> {
        if (w <= 0 || h <= 0 || mask.size < w * h) return emptyList()
        fun inside(x: Int, y: Int): Boolean = x in 0 until w && y in 0 until h && mask[y * w + x]
        val vw = w + 1
        // Directed boundary edges as vertex pairs (vertex id = y * (w + 1) + x).
        val ex1 = ArrayList<Int>(256)
        val ey1 = ArrayList<Int>(256)
        val ex2 = ArrayList<Int>(256)
        val ey2 = ArrayList<Int>(256)
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!inside(x, y)) continue
                if (!inside(x, y - 1)) { ex1.add(x); ey1.add(y); ex2.add(x + 1); ey2.add(y) }
                if (!inside(x + 1, y)) { ex1.add(x + 1); ey1.add(y); ex2.add(x + 1); ey2.add(y + 1) }
                if (!inside(x, y + 1)) { ex1.add(x + 1); ey1.add(y + 1); ex2.add(x); ey2.add(y + 1) }
                if (!inside(x - 1, y)) { ex1.add(x); ey1.add(y + 1); ex2.add(x); ey2.add(y) }
            }
        }
        val edgeCount = ex1.size
        if (edgeCount == 0) return emptyList()
        val outgoing = HashMap<Int, MutableList<Int>>()
        for (e in 0 until edgeCount) {
            val key = ey1[e] * vw + ex1[e]
            outgoing.getOrPut(key) { ArrayList(2) }.add(e)
        }
        val used = BooleanArray(edgeCount)
        val loops = ArrayList<List<Point>>()
        for (startEdge in 0 until edgeCount) {
            if (used[startEdge]) continue
            val pts = ArrayList<Point>()
            var e = startEdge
            var guard = 0
            while (!used[e] && guard <= edgeCount) {
                guard++
                used[e] = true
                pts.add(Point(ex1[e].toFloat(), ey1[e].toFloat()))
                val cx = ex2[e]
                val cy = ey2[e]
                val key = cy * vw + cx
                val cands = outgoing[key] ?: break
                var next = -1
                if (cands.size == 1) {
                    if (!used[cands[0]]) next = cands[0]
                } else {
                    // Incoming direction.
                    val dx = ex2[e] - ex1[e]
                    val dy = ey2[e] - ey1[e]
                    var bestRank = Int.MAX_VALUE
                    for (c in cands) {
                        if (used[c]) continue
                        val ox = ex2[c] - ex1[c]
                        val oy = ey2[c] - ey1[c]
                        // Cross product: positive = right turn in y-down screen coords.
                        val cross = dx * oy - dy * ox
                        val dot = dx * ox + dy * oy
                        val rank = when {
                            cross > 0 -> 0 // right turn: hug the same mask pixel
                            dot > 0 -> 1 // straight
                            else -> 2 // left turn
                        }
                        if (rank < bestRank) { bestRank = rank; next = c }
                    }
                }
                if (next < 0) break
                e = next
                if (ex1[e] == ex1[startEdge] && ey1[e] == ey1[startEdge]) break
            }
            if (pts.size >= 4) loops.add(pts)
        }
        return loops
    }

    /** Shoelace area / 2. Positive for outer boundaries, negative for holes (y-down screen coords). */
    fun signedArea(points: List<Point>): Float {
        val n = points.size
        if (n < 3) return 0f
        var sum = 0.0
        for (i in 0 until n) {
            val a = points[i]
            val b = points[(i + 1) % n]
            sum += a.x.toDouble() * b.y.toDouble() - b.x.toDouble() * a.y.toDouble()
        }
        return (sum / 2.0).toFloat()
    }

    /** Douglas-Peucker on a closed loop. Corners stay, collinear points go; at least 3 points come back. */
    fun simplifyClosed(points: List<Point>, epsilon: Float = 1.0f): List<Point> {
        val src = if (points.size > 1 && points.first() == points.last()) points.dropLast(1) else points
        val n = src.size
        if (n <= 3) return src
        if (epsilon <= 0f) return src
        // Split the loop at an extreme point and its farthest point.
        var start = 0
        for (i in 1 until n) {
            if (src[i].x + src[i].y < src[start].x + src[start].y) start = i
        }
        var end = start
        var far = -1f
        for (i in 0 until n) {
            val d = (src[i].x - src[start].x) * (src[i].x - src[start].x) +
                (src[i].y - src[start].y) * (src[i].y - src[start].y)
            if (d > far) { far = d; end = i }
        }
        if (end == start) return src
        val keep = BooleanArray(n)
        keep[start] = true
        keep[end] = true
        fun dist(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
            val dx = bx - ax
            val dy = by - ay
            val len = hypot(dx, dy)
            if (len < 1e-6f) return hypot(px - ax, py - ay)
            return abs(dy * px - dx * py + bx * ay - by * ax) / len
        }
        fun segment(i0: Int, i1: Int) {
            // Walk from i0 to i1 (inclusive, modulo n) and keep the farthest point from the chord.
            val steps = ((i1 - i0) % n + n) % n
            if (steps <= 1) return
            val a = src[i0]
            val b = src[i1]
            var bestIdx = -1
            var bestD = 0f
            for (s in 1 until steps) {
                val idx = (i0 + s) % n
                val d = dist(src[idx].x, src[idx].y, a.x, a.y, b.x, b.y)
                if (d > bestD) { bestD = d; bestIdx = idx }
            }
            if (bestIdx >= 0 && bestD > epsilon) {
                keep[bestIdx] = true
                segment(i0, bestIdx)
                segment(bestIdx, i1)
            }
        }
        segment(start, end)
        segment(end, start)
        val out = ArrayList<Point>(n)
        for (i in 0 until n) if (keep[i]) out.add(src[i])
        return if (out.size >= 3) out else src
    }

    /**
     * Full trace pipeline. Layers come back sorted by pixel count, biggest first (bottom of
     * the stack). Returns [Result.ok] = false with [CAP_MESSAGE] when one colour would need
     * more than [MAX_POINTS_PER_COLOR] points, or with [FAIL_MESSAGE] on any other failure.
     */
    fun trace(argb: IntArray, w: Int, h: Int, settings: Settings): Result {
        if (w <= 0 || h <= 0 || argb.size < w * h) return Result(false, FAIL_MESSAGE, max(0, w), max(0, h), emptyList())
        return try {
            val k = settings.colors.coerceIn(1, COLOR_MODES.max())
            val img = if (settings.smooth) boxBlur3x3(argb, w, h) else argb
            val q = quantize(img, w, h, k)
            if (q.centroids.isEmpty()) return Result(false, FAIL_MESSAGE, w, h, emptyList())
            var idx = q.index
            if (settings.removeBackground) idx = removeBackground(img, idx, w, h, q.centroids)
            idx = majorityFilter(idx, w, h)

            val counts = IntArray(q.centroids.size)
            for (i in 0 until w * h) {
                val l = idx[i]
                if (l >= 0 && l < counts.size) counts[l]++
            }
            val order = q.centroids.indices.filter { counts[it] > 0 }.sortedWith(
                compareByDescending<Int> { counts[it] }.thenBy { it }
            )
            val layers = ArrayList<ColorLayer>(order.size)
            val mask = BooleanArray(w * h)
            for (label in order) {
                for (i in 0 until w * h) mask[i] = idx[i] == label
                val loops = contours(mask, w, h)
                val simplified = ArrayList<List<Point>>(loops.size)
                var totalPoints = 0
                for (loop in loops) {
                    val s = simplifyClosed(loop, 1.0f)
                    if (s.size < 3) continue
                    totalPoints += s.size
                    if (totalPoints > MAX_POINTS_PER_COLOR) {
                        return Result(false, CAP_MESSAGE, w, h, emptyList())
                    }
                    simplified.add(s)
                }
                if (simplified.isEmpty()) continue
                // Primary loop: the largest outer boundary. Everything else (holes, other outers) is extra.
                var primaryIdx = 0
                var primaryArea = Float.NEGATIVE_INFINITY
                val areas = FloatArray(simplified.size) { signedArea(simplified[it]) }
                for (i in areas.indices) {
                    if (areas[i] > 0f && areas[i] > primaryArea) { primaryArea = areas[i]; primaryIdx = i }
                }
                if (primaryArea == Float.NEGATIVE_INFINITY) {
                    // No positive loop (should not happen for a mask): use the largest absolute area.
                    for (i in areas.indices) {
                        if (abs(areas[i]) > primaryArea) { primaryArea = abs(areas[i]); primaryIdx = i }
                    }
                }
                fun fit(loop: List<Point>): List<PathAnchor> =
                    VectorMath.fitCatmullRomAnchors(loop.map { Offset(it.x, it.y) }, closed = true)
                val anchors = fit(simplified[primaryIdx])
                val extra = ArrayList<List<PathAnchor>>(simplified.size - 1)
                for (i in simplified.indices) if (i != primaryIdx) extra.add(fit(simplified[i]))
                layers.add(
                    ColorLayer(
                        colorHex = hexOf(q.centroids[label]),
                        rgb = q.centroids[label],
                        pixelCount = counts[label],
                        anchors = anchors,
                        extraContours = extra
                    )
                )
            }
            if (layers.isEmpty()) return Result(false, FAIL_MESSAGE, w, h, emptyList())
            Result(true, "", w, h, layers)
        } catch (t: Throwable) {
            Result(false, FAIL_MESSAGE, max(0, w), max(0, h), emptyList())
        }
    }
}
