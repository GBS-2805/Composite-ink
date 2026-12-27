package com.example.inkstudio.engine

import kotlin.math.max

enum class TraceMode(val label: String) {
    COLOURS("Colours"),
    LINE_ART("Line art"),
    BW("B&W")
}

/** Trace sheet settings. Defaults match the Colours mockup. */
data class TraceSettings(
    val mode: TraceMode = TraceMode.COLOURS,
    /** Colours mode: any count 1..=256. */
    val colors: Int = 8,
    /** Remove specks: side length in px; area below side^2 is dropped. 0 = off. */
    val speckle: Int = 2,
    /** Simplify tolerance in 1/100 px (0.8 px = 80). 0 = off. */
    val simplifyX100: Int = 80,
    val keepCorners: Boolean = true,
    /** 1600 px working grid when true, 1200 px when false. */
    val highDetail: Boolean = true,
    /** Light natural blur before tracing. */
    val smooth: Boolean = true,
    /** B&W and line art threshold; ink when luminance is below this. */
    val threshold: Int = 128,
    /** When true, the threshold is chosen from the image (Otsu) instead of [threshold]. */
    val autoThreshold: Boolean = true,
    /** B&W ink and paper swap (white lines out of black). */
    val invert: Boolean = false,
    /** Corner angle in degrees for the DrPTrace refit. */
    val cornerDeg: Int = 60
) {
    companion object {
        const val MAX_COLORS = 256
        const val MAX_SPECKLE = 32
        const val MAX_SIMPLIFY_X100 = 400
    }
}

/**
 * The trace engine: vtracer 1.1.0 through [VtracerNative] when the library is loaded, with the
 * DrPTrace refit (keep sharp corners) and the DrPTrace fallback tracer otherwise. No point cap,
 * no silent colour clamp above 1..=256.
 */
object TraceEngine {
    const val WORK_LONG_SIDE = 1200
    const val WORK_LONG_SIDE_DETAIL = 1600
    const val FAIL_MESSAGE = "Could not trace this image, try another setting"
    const val EMPTY_MESSAGE = "Nothing to trace at this threshold"
    const val QUICK_LONG_SIDE = 600

    /** Paths with fewer anchors keep the vtracer spline; the refit only pays off on bigger paths. */
    const val REFIT_MIN_ANCHORS = 8

    /** Wall-clock budget of the DrPTrace corner refit (ms, all cores together). */
    const val REFIT_BUDGET_MS = 2500

    data class Outcome(
        val ok: Boolean,
        val doc: TraceDoc? = null,
        val message: String = "",
        val engine: String = "",
        val elapsedMs: Long = 0L,
        val gridW: Int = 0,
        val gridH: Int = 0,
        /** Time inside vtracer (native) only; refit and fallback time is the rest of elapsedMs. */
        val nativeMs: Long = 0L,
        /** Time to parse the native line protocol. */
        val parseMs: Long = 0L,
        /** Time of the DrPTrace corner refit (all cores), and how many paths it refined. */
        val fitMs: Long = 0L,
        val refinedPaths: Int = 0,
        val totalPaths: Int = 0,
        /** Effective B&W / line-art threshold used for this run (0 for Colours). */
        val threshold: Int = 0
    )

    fun workingGrid(srcW: Int, srcH: Int, highDetail: Boolean = false, quick: Boolean = false): Pair<Int, Int> =
        if (quick) quickWorkingGrid(srcW, srcH) else ImageTrace.workingGrid(srcW, srcH, highDetail)

    fun quickWorkingGrid(srcW: Int, srcH: Int): Pair<Int, Int> =
        ImageTrace.quickWorkingGrid(srcW, srcH)

    /** Otsu threshold on luminance for B&W / line art (transparent pixels count as paper). */
    fun autoThreshold(grid: IntArray, w: Int, h: Int): Int = otsuThreshold(grid, w, h)

    fun otsuThreshold(grid: IntArray, w: Int, h: Int): Int {
        if (w <= 0 || h <= 0 || grid.size < w * h) return 128
        val hist = IntArray(256)
        var total = 0
        for (i in 0 until w * h) {
            val c = grid[i]
            val a = (c ushr 24) and 0xFF
            val lum = if (a < 128) 255 else {
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                (r + g + b) / 3
            }
            hist[lum]++
            total++
        }
        if (total == 0) return 128
        var sum = 0L
        for (i in 0..255) sum += i.toLong() * hist[i]
        var sumB = 0L
        var wB = 0
        var maxVar = 0.0
        var threshold = 128
        for (i in 0..254) {
            wB += hist[i]
            if (wB == 0) continue
            val wF = total - wB
            if (wF == 0) break
            sumB += i.toLong() * hist[i]
            val mB = sumB.toDouble() / wB
            val mF = (sum - sumB).toDouble() / wF
            val between = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)
            if (between > maxVar) {
                maxVar = between
                threshold = i
            }
        }
        if (maxVar <= 0.0) return 128
        return threshold.coerceIn(1, 254)
    }

    /** Builds the native config from [TraceSettings]; absolute tolerance values are px * 100. */
    fun configArray(s: TraceSettings): IntArray {
        val cfg = IntArray(16)
        cfg[VtracerNative.CFG_MODE] = when (s.mode) {
            TraceMode.COLOURS -> 0
            TraceMode.LINE_ART -> 1
            TraceMode.BW -> 2
        }
        cfg[VtracerNative.CFG_MAX_COLORS] = s.colors.coerceIn(1, TraceSettings.MAX_COLORS)
        cfg[VtracerNative.CFG_SPECKLE] = s.speckle.coerceIn(0, TraceSettings.MAX_SPECKLE)
        cfg[VtracerNative.CFG_SIMPLIFY_X100] = s.simplifyX100.coerceIn(0, TraceSettings.MAX_SIMPLIFY_X100)
        cfg[VtracerNative.CFG_CORNER_DEG] = s.cornerDeg
        cfg[VtracerNative.CFG_LENGTH_X100] = 400
        cfg[VtracerNative.CFG_SPLICE_DEG] = 45
        cfg[VtracerNative.CFG_MAX_ITERATIONS] = 10
        cfg[VtracerNative.CFG_OPTIMIZE] = 1
        cfg[VtracerNative.CFG_PATH_PRECISION] = 2
        cfg[VtracerNative.CFG_BINARY_THRESHOLD] = s.threshold.coerceIn(1, 254)
        cfg[VtracerNative.CFG_COLOR_PRECISION] = 8
        cfg[VtracerNative.CFG_LAYER_DIFFERENCE] = 16
        cfg[VtracerNative.CFG_INVERT] = if (s.mode == TraceMode.BW && s.invert) 1 else 0
        return cfg
    }

    /**
     * Traces [grid] (ARGB, non-premultiplied, [w] x [h] working px). Never throws: a failure
     * comes back as [Outcome.ok] = false with a message. [blurredGrid] is the already blurred
     * input; it is passed in so the caller can blur once off the main thread.
     */
    fun trace(
        grid: IntArray,
        w: Int,
        h: Int,
        settings: TraceSettings,
        onProgress: ((String, Float) -> Unit)? = null
    ): Outcome {
        if (w <= 0 || h <= 0 || grid.size < w * h) return Outcome(false, message = FAIL_MESSAGE)
        val started = System.nanoTime()
        // Auto threshold for B&W / line art is chosen from the image when requested.
        val effSettings = if (settings.autoThreshold && settings.mode != TraceMode.COLOURS) {
            settings.copy(threshold = autoThreshold(grid, w, h))
        } else settings
        val nativeOk = VtracerNative.available
        if (nativeOk) {
            val cfg = configArray(effSettings)
            // Progress: vtracer 0..0.80, parse 0.80, DrPTrace fit 0.82..0.98.
            onProgress?.invoke("Tracing shapes", 0.02f)
            val nativeStart = System.nanoTime()
            val raw = VtracerNative.trace(grid, w, h, cfg)
            val nativeMs = (System.nanoTime() - nativeStart) / 1_000_000L
            onProgress?.invoke("Reading shapes", 0.80f)
            val parseStart = System.nanoTime()
            val parsed = TraceProtocol.parse(raw)
            val parseMs = (System.nanoTime() - parseStart) / 1_000_000L
            if (parsed.error == null) {
                var doc = TraceDoc(w, h, parsed.layers, "vtracer 1.1.0")
                val totalPaths = doc.layers.sumOf { it.paths.size }
                var refined = 0
                var fitMs = 0L
                if (settings.keepCorners) {
                    onProgress?.invoke("Refining corners", 0.82f)
                    val fitStart = System.nanoTime()
                    val layers = refitAll(doc.layers, settings.cornerDeg) { done, total ->
                        refined = done
                        onProgress?.invoke("Refining corners", 0.82f + 0.16f * done / max(1, total))
                    }
                    fitMs = (System.nanoTime() - fitStart) / 1_000_000L
                    doc = doc.copy(layers = layers, engine = "vtracer 1.1.0 + DrPTrace")
                }
                return finish(doc, started, w, h, effSettings).copy(
                    nativeMs = nativeMs, parseMs = parseMs, fitMs = fitMs, refinedPaths = refined, totalPaths = totalPaths,
                    threshold = effSettings.threshold
                )
            }
        }
        // Fallback: DrPTrace only. Colours cap at 8 because the bundled k-means quantiser does.
        onProgress?.invoke("DrPTrace fallback", 0.2f)
        val emptyMsg = if (settings.mode == TraceMode.COLOURS) FAIL_MESSAGE else EMPTY_MESSAGE
        val doc = fallback(grid, w, h, effSettings) ?: return Outcome(false, message = emptyMsg)
        val fixed = if (settings.keepCorners) doc.copy(layers = refitAll(doc.layers, settings.cornerDeg), engine = "DrPTrace fallback (corner fit)") else doc
        return finish(fixed, started, w, h, effSettings).copy(threshold = effSettings.threshold)
    }

    /**
     * DrPTrace corner refit over all cores. Only paths with at least [REFIT_MIN_ANCHORS] anchors
     * are refitted (small shapes are already simple and fitting them dominates cost), the largest
     * paths come first, and the whole pass has a wall-clock budget of [REFIT_BUDGET_MS] so a
     * very detailed photo stays interactive: paths not reached in time keep the vtracer spline.
     */
    private fun refitAll(
        layers: List<TracedLayer>,
        cornerDeg: Int,
        onRefined: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<TracedLayer> {
        val total = layers.sumOf { l -> l.paths.count { it.anchors.size >= REFIT_MIN_ANCHORS } }
        if (total == 0) return layers
        val start = System.nanoTime()
        val budgetNs = REFIT_BUDGET_MS.toLong() * 1_000_000L
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        val result = layers.parallelStream().map { l ->
            val out = l.paths.toMutableList()
            // Big paths first: they carry the visible corners and get the budget first.
            val order = l.paths.indices.sortedByDescending { l.paths[it].anchors.size }
            for (i in order) {
                val p = l.paths[i]
                if (p.anchors.size < REFIT_MIN_ANCHORS) continue
                if (System.nanoTime() - start > budgetNs) break
                out[i] = DrPTraceFit.refit(p, cornerDeg.toFloat())
                val d = done.incrementAndGet()
                if (d % 25 == 0) onRefined(d, total)
            }
            l.copy(paths = out)
        }.collect(java.util.stream.Collectors.toList())
        onRefined(done.get(), total)
        return result
    }

    private fun finish(doc: TraceDoc, started: Long, w: Int, h: Int, settings: TraceSettings): Outcome {
        val elapsed = (System.nanoTime() - started) / 1_000_000L
        if (doc.layers.isEmpty()) {
            val msg = if (settings.mode == TraceMode.COLOURS) FAIL_MESSAGE else EMPTY_MESSAGE
            return Outcome(false, doc, msg, doc.engine, elapsed, w, h)
        }
        val coloured = when (settings.mode) {
            TraceMode.COLOURS -> doc
            else -> doc.copy(
                layers = doc.layers.map { l -> if (l.fillHex != null) l.copy(fillHex = "#000000") else l }
            )
        }
        return Outcome(true, coloured, "", coloured.engine, elapsed, w, h)
    }

    /** DrPTrace-only fallback. Colours use the existing k-means (up to 8 labels). */
    fun fallback(grid: IntArray, w: Int, h: Int, settings: TraceSettings): TraceDoc? {
        return try {
            when (settings.mode) {
                TraceMode.COLOURS -> {
                    val k = settings.colors.coerceIn(1, 8)
                    val q = ImageTrace.quantize(grid, w, h, k)
                    if (q.centroids.isEmpty()) return null
                    val counts = IntArray(q.centroids.size)
                    for (i in 0 until w * h) {
                        val l = q.index[i]
                        if (l >= 0) counts[l]++
                    }
                    val order = q.centroids.indices.filter { counts[it] > 0 }.sortedWith(
                        compareByDescending<Int> { counts[it] }.thenBy { it }
                    )
                    val mask = BooleanArray(w * h)
                    val layers = ArrayList<TracedLayer>()
                    for (label in order) {
                        if (settings.speckle > 0) {
                            // Drop specks smaller than side^2 with a simple majority pass.
                            val filtered = ImageTrace.majorityFilter(q.index, w, h)
                            for (i in 0 until w * h) mask[i] = filtered[i] == label
                        } else {
                            for (i in 0 until w * h) mask[i] = q.index[i] == label
                        }
                        val hex = ImageTrace.hexOf(q.centroids[label]).lowercase()
                        layers.addAll(DrPTraceFit.traceMask(mask, w, h, hex))
                    }
                    TraceDoc(w, h, layers, "DrPTrace fallback")
                }
                else -> {
                    val mask = BooleanArray(w * h)
                    var any = false
                    for (i in 0 until w * h) {
                        val c = grid[i]
                        val a = (c ushr 24) and 0xFF
                        val r = (c shr 16) and 0xFF
                        val g = (c shr 8) and 0xFF
                        val b = c and 0xFF
                        var lum = (r + g + b) / 3
                        if (a < 128) lum = 255
                        if (settings.invert) lum = 255 - lum
                        val ink = lum < settings.threshold
                        mask[i] = ink
                        if (ink) any = true
                    }
                    if (!any) return null
                    val layers = DrPTraceFit.traceMask(mask, w, h, "#000000")
                    TraceDoc(w, h, layers, "DrPTrace fallback")
                }
            }
        } catch (t: Throwable) {
            null
        }
    }
}

/** Colour helpers shared by the trace result and the saved asset detail. */
object TraceColours {
    fun rgb(hex: String): Int {
        val clean = hex.trim().removePrefix("#")
        val v = clean.toLongOrNull(16) ?: 0L
        return (0xFF000000L or (v and 0xFFFFFFL)).toInt()
    }

    /** "#RRGGBB" (upper case) from an ARGB int. */
    fun hex(argb: Int): String = String.format("#%06X", argb and 0xFFFFFF)

    /** Perceived luminance 0..1 of a hex colour, for choosing a readable label colour. */
    fun luminance(hex: String): Float {
        val c = rgb(hex)
        val r = ((c shr 16) and 0xFF) / 255f
        val g = ((c shr 8) and 0xFF) / 255f
        val b = (c and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    /** Most common colour in an image grid (for the "N COL" chip and palette checks). */
    fun dominant(argb: IntArray, count: Int): String {
        if (count <= 0) return "#000000"
        val counts = HashMap<Int, Int>()
        val step = max(1, count / 4096)
        var i = 0
        while (i < count) {
            val c = argb[i] and 0xFFFFFF
            counts[c] = (counts[c] ?: 0) + 1
            i += step
        }
        val best = counts.maxByOrNull { it.value }?.key ?: 0
        return hex(best)
    }
}
