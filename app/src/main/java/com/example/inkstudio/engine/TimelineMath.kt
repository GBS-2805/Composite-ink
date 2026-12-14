package com.example.inkstudio.engine

import com.example.inkstudio.model.SceneNode
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/** Pure timeline maths shared by the ruler, the track lanes and their tests. */
object TimelineMath {

    fun fractionFor(timeMs: Long, durationMs: Long): Float {
        val duration = max(1L, durationMs)
        return (timeMs.toFloat() / duration).coerceIn(0f, 1f)
    }

    fun timeForFraction(
        fraction: Float,
        durationMs: Long,
        beatSnap: Boolean = false,
        bpm: Int = 120
    ): Long {
        val duration = max(100L, durationMs)
        var next = (fraction.coerceIn(0f, 1f) * duration).roundToLong()
        if (beatSnap && bpm > 0) {
            val beatMs = max(1L, (60_000.0 / bpm).roundToLong())
            next = (next.toDouble() / beatMs).roundToLong() * beatMs
        }
        return next.coerceIn(0L, duration)
    }

    /** One row is shown for each node that has at least one keyframe. */
    fun animatedNodes(nodes: List<SceneNode>): List<SceneNode> =
        nodes.filter { node -> node.keyframes.values.any { it.isNotEmpty() } }

    fun formatSeconds(timeMs: Long): String =
        String.format(Locale.US, "%.1fs", max(0L, timeMs) / 1000f)
}
