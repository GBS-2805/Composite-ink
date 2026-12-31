package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.MotionAtomType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

object MotionEngine {

    enum class KineticPresetId(val label: String) {
        SPLIT_RISE("Split Rise"),
        THERMAL_PULSE("Thermal Pulse"),
        ELASTIC_POP("Elastic Pop"),
        WAVE_STAGGER("Wave Stagger")
    }

    enum class SimplePresetId(val label: String) {
        FADE_IN("Fade In"),
        SLIDE_UP("Slide Up"),
        FLOAT("Float"),
        SPIN("Spin")
    }

    data class EvaluatedTransform(
        val x: Float,
        val y: Float,
        val scaleX: Float,
        val scaleY: Float,
        val rotation: Float,
        val opacity: Float,
        val anchors: List<PathAnchor>?
    )

    /** Result of one frame-guarded node evaluation. */
    data class FrameEvaluation(
        val transform: EvaluatedTransform,
        val modified: Boolean
    )

    private val evalProperties = FramePropertyGroup()

    fun evalEasing(type: EasingType, rawT: Float): Float {
        val t = VectorMath.clamp(rawT, 0f, 1f)
        if (t == 0f) return 0f
        if (t == 1f) return 1f
        return when (type) {
            EasingType.EXPO_OUT -> (1.0 - 2.0.pow(-10.0 * t)).toFloat()
            EasingType.QUINT_OUT -> (1.0 - (1.0 - t).pow(5.0)).toFloat()
            EasingType.OVERSHOOT -> {
                val c1 = 1.70158
                val c3 = c1 + 1.0
                (1.0 + c3 * (t - 1.0).pow(3.0) + c1 * (t - 1.0).pow(2.0)).toFloat()
            }
            EasingType.SPRING -> {
                val decay = kotlin.math.exp(-7.5 * t)
                val osc = cos(14.5 * t)
                (1.0 - decay * osc).toFloat()
            }
            EasingType.ELASTIC -> {
                val c4 = (2.0 * PI) / 3.0
                (2.0.pow(-10.0 * t) * sin((t * 10.0 - 0.75) * c4) + 1.0).toFloat()
            }
        }
    }

    private fun interpolateAnchors(a: List<PathAnchor>, b: List<PathAnchor>, t: Float): List<PathAnchor> {
        val len = minOf(a.size, b.size)
        if (len == 0) return a
        return (0 until len).map { i ->
            PathAnchor(
                id = a[i].id,
                x = VectorMath.lerp(a[i].x, b[i].x, t),
                y = VectorMath.lerp(a[i].y, b[i].y, t),
                inX = VectorMath.lerp(a[i].inX, b[i].inX, t),
                inY = VectorMath.lerp(a[i].inY, b[i].inY, t),
                outX = VectorMath.lerp(a[i].outX, b[i].outX, t),
                outY = VectorMath.lerp(a[i].outY, b[i].outY, t),
                mode = a[i].mode
            )
        }
    }

    private fun sampleTrack(track: List<Keyframe>?, timeMs: Long, fallback: Float, frameId: Int? = null): Float {
        if (track.isNullOrEmpty()) return fallback
        // Flat-array binary search with clamp at both ends; the track's easing
        // objects are built once and cached by list identity.
        val property = LottieTrackCache.scalar(track)
        return if (frameId == null) property.sample(timeMs) else property.sample(timeMs, frameId)
    }

    private fun sameTransform(a: EvaluatedTransform, b: EvaluatedTransform): Boolean {
        val eps = FramePropertyGroup.DEFAULT_EPSILON
        if (abs(a.x - b.x) > eps || abs(a.y - b.y) > eps ||
            abs(a.scaleX - b.scaleX) > eps || abs(a.scaleY - b.scaleY) > eps ||
            abs(a.rotation - b.rotation) > eps || abs(a.opacity - b.opacity) > eps
        ) return false
        val aa = a.anchors
        val bb = b.anchors
        if (aa == null || bb == null) return aa == null && bb == null
        if (aa.size != bb.size) return false
        for (i in aa.indices) {
            val p = aa[i]
            val q = bb[i]
            if (p.id != q.id || p.mode != q.mode) return false
            if (abs(p.x - q.x) > eps || abs(p.y - q.y) > eps ||
                abs(p.inX - q.inX) > eps || abs(p.inY - q.inY) > eps ||
                abs(p.outX - q.outX) > eps || abs(p.outY - q.outY) > eps
            ) return false
        }
        return true
    }

    private fun evaluateNodeRaw(
        node: SceneNode,
        timeMs: Long,
        indexInScene: Int,
        frameId: Int?
    ): EvaluatedTransform {
        val staggeredTime = max(0L, timeMs - node.staggerMs * indexInScene)
        val tracks = node.keyframes
        val x = sampleTrack(tracks[KeyframeProperty.X], staggeredTime, node.x, frameId)
        val y = sampleTrack(tracks[KeyframeProperty.Y], staggeredTime, node.y, frameId)
        val scaleFactor = sampleTrack(tracks[KeyframeProperty.SCALE], staggeredTime, 1f, frameId)
        val rotation = sampleTrack(tracks[KeyframeProperty.ROTATION], staggeredTime, node.rotation, frameId)
        val opacity = VectorMath.clamp(sampleTrack(tracks[KeyframeProperty.OPACITY], staggeredTime, node.opacity, frameId), 0f, 1f)

        var anchors = node.anchors
        val morphTrack = tracks[KeyframeProperty.MORPH]
        if (!morphTrack.isNullOrEmpty() && morphTrack.size >= 2) {
            val prepared = LottieTrackCache.prepared(morphTrack)
            val keys = prepared.keys
            val baseAnchors = keys.first().morphAnchors ?: VectorMath.nodeToAnchors(node).first
            anchors = when {
                staggeredTime <= keys.first().timeMs -> baseAnchors
                staggeredTime >= keys.last().timeMs -> keys.last().morphAnchors ?: baseAnchors
                else -> {
                    val index = prepared.indexAt(staggeredTime.toFloat())
                    val k0 = keys[index]
                    val k1 = keys[index + 1]
                    val rawT = (staggeredTime - k0.timeMs) / max(1L, k1.timeMs - k0.timeMs).toFloat()
                    val eased = k1.interpolator.map(rawT)
                    interpolateAnchors(
                        k0.morphAnchors ?: baseAnchors,
                        k1.morphAnchors ?: baseAnchors,
                        eased
                    )
                }
            }
        }

        return EvaluatedTransform(
            x = x,
            y = y,
            scaleX = node.scaleX * scaleFactor,
            scaleY = node.scaleY * scaleFactor,
            rotation = rotation,
            opacity = opacity,
            anchors = anchors
        )
    }

    fun evaluateNodeAtTime(node: SceneNode, timeMs: Long, indexInScene: Int = 0): EvaluatedTransform =
        evaluateNodeRaw(node, timeMs, indexInScene, null)

    /**
     * Evaluates one node once per [frameId]. A second consumer in the same frame
     * reuses the result, and [FrameEvaluation.modified] is set only when the
     * transform or its anchors moved.
     */
    fun evaluateNodeFrame(
        node: SceneNode,
        timeMs: Long,
        indexInScene: Int = 0,
        frameId: Int
    ): FrameEvaluation {
        val property = evalProperties.property<EvaluatedTransform>("eval:${node.id}:$indexInScene") { a, b ->
            sameTransform(a, b)
        }
        val alreadyEvaluated = property.hasValue && property.frameId == frameId
        val transform = property.evaluate(frameId) { evaluateNodeRaw(node, timeMs, indexInScene, frameId) }
        return FrameEvaluation(transform, if (alreadyEvaluated) false else property.modified)
    }

    fun evaluateNodeAtTime(node: SceneNode, timeMs: Long, indexInScene: Int, frameId: Int): EvaluatedTransform =
        evaluateNodeFrame(node, timeMs, indexInScene, frameId).transform

    fun clearFrameEvaluationCache() {
        evalProperties.reset()
    }

    /** Blends two evaluated transforms by progress, including matching anchor lists. */
    fun blendTransform(
        from: EvaluatedTransform,
        to: EvaluatedTransform,
        progress: Float
    ): EvaluatedTransform {
        val t = progress.coerceIn(0f, 1f)
        fun mix(a: Float, b: Float): Float = a + (b - a) * t
        val anchors = when {
            from.anchors == null || to.anchors == null -> if (t < 0.5f) from.anchors else to.anchors
            from.anchors.size != to.anchors.size -> if (t < 0.5f) from.anchors else to.anchors
            else -> from.anchors.mapIndexed { i, a ->
                val b = to.anchors[i]
                if (a.id != b.id) a else a.copy(
                    x = mix(a.x, b.x),
                    y = mix(a.y, b.y),
                    inX = mix(a.inX, b.inX),
                    inY = mix(a.inY, b.inY),
                    outX = mix(a.outX, b.outX),
                    outY = mix(a.outY, b.outY),
                    mode = if (t < 0.5f) a.mode else b.mode
                )
            }
        }
        return EvaluatedTransform(
            x = mix(from.x, to.x),
            y = mix(from.y, to.y),
            scaleX = mix(from.scaleX, to.scaleX),
            scaleY = mix(from.scaleY, to.scaleY),
            rotation = mix(from.rotation, to.rotation),
            opacity = mix(from.opacity, to.opacity),
            anchors = anchors
        )
    }

    fun getUniqueKeyframeTimes(node: SceneNode): List<Long> {
        val times = mutableListOf<Long>()
        node.keyframes.values.forEach { track ->
            track.forEach { kf ->
                if (times.none { abs(it - kf.timeMs) <= 20L }) {
                    times.add(kf.timeMs)
                }
            }
        }
        return times.sorted()
    }

    fun applySpringBreathingPreset(node: SceneNode, easing: EasingType = EasingType.SPRING): SceneNode {
        val nextTracks = node.keyframes.toMutableMap()
        nextTracks[KeyframeProperty.SCALE] = listOf(
            Keyframe(VectorMath.uid("kf"), 0L, 1f, easing),
            Keyframe(VectorMath.uid("kf"), 900L, 1.12f, easing),
            Keyframe(VectorMath.uid("kf"), 1800L, 1f, easing)
        )
        nextTracks[KeyframeProperty.OPACITY] = listOf(
            Keyframe(VectorMath.uid("kf"), 0L, node.opacity, easing),
            Keyframe(VectorMath.uid("kf"), 900L, max(0.75f, node.opacity), easing),
            Keyframe(VectorMath.uid("kf"), 1800L, node.opacity, easing)
        )
        return node.copy(keyframes = nextTracks)
    }

    fun applyKineticPreset(node: SceneNode, preset: KineticPresetId): SceneNode {
        val nextTracks = node.keyframes.toMutableMap()
        return when (preset) {
            KineticPresetId.SPLIT_RISE -> {
                nextTracks[KeyframeProperty.Y] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.y + 36f, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), 650L, node.y, EasingType.EXPO_OUT)
                )
                nextTracks[KeyframeProperty.OPACITY] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0f, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), 480L, 1f, EasingType.QUINT_OUT)
                )
                node.copy(staggerMs = 45L, keyframes = nextTracks)
            }
            KineticPresetId.THERMAL_PULSE -> {
                nextTracks[KeyframeProperty.SCALE] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0.94f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 800L, 1.08f, EasingType.SPRING),
                    Keyframe(VectorMath.uid("kf"), 1600L, 0.94f, EasingType.SPRING)
                )
                val fx = if (MotionAtomType.THERMAL_HEAT in node.effects) node.effects else node.effects + MotionAtomType.THERMAL_HEAT
                node.copy(effects = fx, keyframes = nextTracks)
            }
            KineticPresetId.ELASTIC_POP -> {
                nextTracks[KeyframeProperty.SCALE] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0.4f, EasingType.OVERSHOOT),
                    Keyframe(VectorMath.uid("kf"), 750L, 1f, EasingType.OVERSHOOT)
                )
                nextTracks[KeyframeProperty.ROTATION] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.rotation - 12f, EasingType.ELASTIC),
                    Keyframe(VectorMath.uid("kf"), 850L, node.rotation, EasingType.ELASTIC)
                )
                node.copy(keyframes = nextTracks)
            }
            KineticPresetId.WAVE_STAGGER -> {
                nextTracks[KeyframeProperty.Y] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.y, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), 500L, node.y - 18f, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), 1100L, node.y, EasingType.SPRING)
                )
                node.copy(staggerMs = 60L, keyframes = nextTracks)
            }
        }
    }

    /** Maps an unbounded elapsed playback time into [0, durationMs] according to [loopMode]. */
    fun sampleMotionTime(rawMs: Long, durationMs: Long, loopMode: PlaybackLoopMode): Long {
        val dur = max(1L, durationMs)
        val clampedRaw = max(0L, rawMs)
        return when (loopMode) {
            PlaybackLoopMode.ONCE -> clampedRaw.coerceAtMost(dur)
            PlaybackLoopMode.LOOP -> clampedRaw % dur
            PlaybackLoopMode.BOOMERANG -> {
                val period = dur * 2L
                val m = clampedRaw % period
                if (m <= dur) m else period - m
            }
        }
    }

    /** Samples the center (x, y) trajectory of [node] across [durationMs] for motion path overlays. */
    fun sampleMotionPath(
        node: SceneNode,
        durationMs: Long,
        steps: Int = 24,
        indexInScene: Int = 0
    ): List<Pair<Float, Float>> {
        val hasPosTrack = !node.keyframes[KeyframeProperty.X].isNullOrEmpty() ||
            !node.keyframes[KeyframeProperty.Y].isNullOrEmpty()
        if (!hasPosTrack) return emptyList()
        val safeSteps = steps.coerceIn(2, 64)
        val dur = max(1L, durationMs)
        val halfW = node.width / 2f
        val halfH = node.height / 2f
        return (0..safeSteps).map { i ->
            val t = ((i.toFloat() / safeSteps.toFloat()) * dur).roundToInt().toLong()
            val ev = evaluateNodeAtTime(node, t, indexInScene)
            Pair(ev.x + halfW, ev.y + halfH)
        }
    }

    fun applySimplePreset(node: SceneNode, preset: SimplePresetId, durationMs: Long = 1800L): SceneNode {
        val dur = max(400L, durationMs)
        val mid = dur / 2L
        val nextTracks = node.keyframes.toMutableMap()
        return when (preset) {
            SimplePresetId.FADE_IN -> {
                nextTracks[KeyframeProperty.OPACITY] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0f, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), minOf(700L, dur), node.opacity.coerceAtLeast(0.1f), EasingType.EXPO_OUT)
                )
                node.copy(keyframes = nextTracks)
            }
            SimplePresetId.SLIDE_UP -> {
                nextTracks[KeyframeProperty.Y] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.y + 44f, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), minOf(750L, dur), node.y, EasingType.EXPO_OUT)
                )
                nextTracks[KeyframeProperty.OPACITY] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, 0f, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), minOf(520L, dur), node.opacity.coerceAtLeast(0.1f), EasingType.QUINT_OUT)
                )
                node.copy(keyframes = nextTracks)
            }
            SimplePresetId.FLOAT -> {
                nextTracks[KeyframeProperty.Y] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.y, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), mid, node.y - 16f, EasingType.QUINT_OUT),
                    Keyframe(VectorMath.uid("kf"), dur, node.y, EasingType.QUINT_OUT)
                )
                node.copy(keyframes = nextTracks)
            }
            SimplePresetId.SPIN -> {
                nextTracks[KeyframeProperty.ROTATION] = listOf(
                    Keyframe(VectorMath.uid("kf"), 0L, node.rotation, EasingType.EXPO_OUT),
                    Keyframe(VectorMath.uid("kf"), dur, node.rotation + 360f, EasingType.EXPO_OUT)
                )
                node.copy(keyframes = nextTracks)
            }
        }
    }

    fun clearKeyframes(node: SceneNode): SceneNode =
        node.copy(keyframes = emptyMap(), staggerMs = 0L)

    private fun easingToGsap(easing: EasingType): String = when (easing) {
        EasingType.EXPO_OUT -> "expo.out"
        EasingType.QUINT_OUT -> "power4.out"
        EasingType.OVERSHOOT -> "back.out(1.7)"
        EasingType.ELASTIC -> "elastic.out(1, 0.45)"
        EasingType.SPRING -> "elastic.out(1, 0.65)"
    }

    fun exportGsapCode(nodes: List<SceneNode>, durationMs: Long): String {
        val animated = nodes.filter { n ->
            n.keyframes.values.any { it.isNotEmpty() } || n.effects.isNotEmpty()
        }
        val targets = animated.ifEmpty { nodes }
        val lines = mutableListOf(
            """import gsap from "gsap";""",
            "",
            "// Generated by Ink Studio Motion Engine (${"%.2f".format(durationMs / 1000f)}s timeline)",
            "export function createMotionTimeline() {",
            """  const tl = gsap.timeline({ repeat: -1, defaults: { overwrite: "auto" } });""",
            ""
        )

        targets.forEachIndexed { idx, node ->
            val selector = "#${node.id}"
            val staggerSec = (node.staggerMs * idx) / 1000f
            if (node.keyframes.isEmpty()) {
                lines.add("  // ${node.name} (${node.type.name.lowercase()})")
                lines.add(
                    """  tl.to("$selector", { scale: 1.05, duration: 0.8, ease: "elastic.out(1, 0.65)", yoyo: true, repeat: 1 }, ${"%.2f".format(staggerSec)});"""
                )
                return@forEachIndexed
            }

            lines.add("  // ${node.name}")
            val sortedTimes = node.keyframes.values.flatten().map { it.timeMs }.distinct().sorted()
            for (i in 1 until sortedTimes.size) {
                val prevT = sortedTimes[i - 1]
                val currT = sortedTimes[i]
                val dur = max(0.05f, (currT - prevT) / 1000f)
                val startAt = prevT / 1000f + staggerSec
                val parts = mutableListOf<String>("duration: ${"%.3f".format(dur)}")
                var chosenEase = EasingType.EXPO_OUT

                node.keyframes.forEach { (prop, list) ->
                    val kf = list.find { it.timeMs == currT } ?: return@forEach
                    chosenEase = kf.easing
                    when (prop) {
                        KeyframeProperty.X -> parts.add("x: ${"%.2f".format(kf.value - node.x)}")
                        KeyframeProperty.Y -> parts.add("y: ${"%.2f".format(kf.value - node.y)}")
                        KeyframeProperty.SCALE -> parts.add("scale: ${"%.3f".format(kf.value)}")
                        KeyframeProperty.ROTATION -> parts.add("rotation: ${"%.2f".format(kf.value)}")
                        KeyframeProperty.OPACITY -> parts.add("opacity: ${"%.2f".format(kf.value)}")
                        KeyframeProperty.MORPH -> {}
                    }
                }
                parts.add("""ease: "${easingToGsap(chosenEase)}"""")
                lines.add("""  tl.to("$selector", { ${parts.joinToString(", ")} }, ${"%.3f".format(startAt)});""")
            }
            lines.add("")
        }
        lines.add("  return tl;")
        lines.add("}")
        return lines.joinToString("\n")
    }

    fun exportLottieJson(nodes: List<SceneNode>, artboard: Artboard, durationMs: Long): String {
        val fps = 60
        val totalFrames = max(30, ((durationMs / 1000f) * fps).roundToInt())
        fun toFrame(ms: Long) = ((ms / 1000f) * fps).roundToInt()

        val layersJson = nodes.reversed().mapIndexed { idx, node ->
            val hex = node.fill.gradient?.stops?.firstOrNull()?.colorHex ?: node.fill.solidHex
            val rgb = hexToRgb01(hex)
            val shapeType = if (node.type.name == "ELLIPSE") {
                """{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[${node.width},${node.height}]},"nm":"Ellipse"}"""
            } else {
                """{"ty":"rc","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[${node.width},${node.height}]},"r":{"a":0,"k":${node.cornerRadius}},"nm":"Rect"}"""
            }
            val tracks = node.keyframes
            val opJson = tracks[KeyframeProperty.OPACITY]?.let { list ->
                val kfs = list.joinToString(",") { """{"t":${toFrame(it.timeMs)},"s":[${(it.value * 100).roundToInt()}],"o":{"x":[0.16],"y":[1]},"i":{"x":[0.3],"y":[1]}}""" }
                """{"a":1,"k":[$kfs]}"""
            } ?: """{"a":0,"k":${(node.opacity * 100).roundToInt()}}"""

            val rotJson = tracks[KeyframeProperty.ROTATION]?.let { list ->
                val kfs = list.joinToString(",") { """{"t":${toFrame(it.timeMs)},"s":[${it.value}],"o":{"x":[0.16],"y":[1]},"i":{"x":[0.3],"y":[1]}}""" }
                """{"a":1,"k":[$kfs]}"""
            } ?: """{"a":0,"k":${node.rotation}}"""

            val posJson = tracks[KeyframeProperty.X]?.let { list ->
                val kfs = list.joinToString(",") { kx ->
                    val yVal = tracks[KeyframeProperty.Y]?.find { it.timeMs == kx.timeMs }?.value ?: node.y
                    """{"t":${toFrame(kx.timeMs)},"s":[${kx.value + node.width / 2f},${yVal + node.height / 2f},0],"o":{"x":[0.16],"y":[1]},"i":{"x":[0.3],"y":[1]}}"""
                }
                """{"a":1,"k":[$kfs]}"""
            } ?: """{"a":0,"k":[${node.x + node.width / 2f},${node.y + node.height / 2f},0]}"""

            val scaleJson = tracks[KeyframeProperty.SCALE]?.let { list ->
                val kfs = list.joinToString(",") { """{"t":${toFrame(it.timeMs)},"s":[${it.value * 100},${it.value * 100},100],"o":{"x":[0.16],"y":[1]},"i":{"x":[0.3],"y":[1]}}""" }
                """{"a":1,"k":[$kfs]}"""
            } ?: """{"a":0,"k":[${node.scaleX * 100},${node.scaleY * 100},100]}"""

            """{"ddd":0,"ind":${idx + 1},"ty":4,"nm":"${node.name.replace("\"", "'")}","sr":1,"ks":{"o":$opJson,"r":$rotJson,"p":$posJson,"a":{"a":0,"k":[0,0,0]},"s":$scaleJson},"ao":0,"shapes":[{"ty":"gr","nm":"${node.name.replace("\"", "'")}","it":[$shapeType,{"ty":"fl","c":{"a":0,"k":[${rgb[0]},${rgb[1]},${rgb[2]},1]},"o":{"a":0,"k":100},"nm":"Fill"},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}],"ip":0,"op":$totalFrames,"st":${((node.staggerMs * idx * fps) / 1000f).roundToInt()},"bm":0}"""
        }.joinToString(",\n    ")

        return """
        {
          "v": "5.7.14",
          "fr": $fps,
          "ip": 0,
          "op": $totalFrames,
          "w": ${artboard.width.roundToInt()},
          "h": ${artboard.height.roundToInt()},
          "nm": "${artboard.name.replace("\"", "'")}",
          "ddd": 0,
          "assets": [],
          "layers": [
            $layersJson
          ]
        }
        """.trimIndent()
    }

    private fun hexToRgb01(hex: String): List<Float> {
        val clean = hex.removePrefix("#")
        if (clean.length != 6) return listOf(0.1f, 0.1f, 0.12f)
        return try {
            listOf(
                clean.substring(0, 2).toInt(16) / 255f,
                clean.substring(2, 4).toInt(16) / 255f,
                clean.substring(4, 6).toInt(16) / 255f
            )
        } catch (_: Throwable) {
            listOf(0.1f, 0.1f, 0.12f)
        }
    }
}
