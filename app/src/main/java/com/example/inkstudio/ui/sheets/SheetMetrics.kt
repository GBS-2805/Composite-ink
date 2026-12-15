package com.example.inkstudio.ui.sheets

import kotlin.math.abs

/**
 * Sheet height rules copied from the web StudioSheet.tsx:
 * default 38, live clamp 24..92, release snaps to the nearest of 30, 60 and 92.
 */
object SheetMetrics {
    const val DEFAULT_PERCENT = 38f
    const val MIN_PERCENT = 24f
    const val MAX_PERCENT = 92f
    val SNAP_PERCENTS = listOf(30f, 60f, 92f)

    fun snapPercent(percent: Float): Float {
        val clamped = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        return SNAP_PERCENTS.reduce { best, candidate ->
            if (abs(candidate - clamped) < abs(best - clamped)) candidate else best
        }
    }

    /** Sheet follows the finger upwards: moving up lowers y and raises the percent. */
    fun livePercent(
        startPercent: Float,
        startY: Float,
        currentY: Float,
        containerHeightPx: Float
    ): Float {
        if (containerHeightPx <= 0f) return startPercent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        val delta = (startY - currentY) / containerHeightPx * 100f
        return (startPercent + delta).coerceIn(MIN_PERCENT, MAX_PERCENT)
    }
}
