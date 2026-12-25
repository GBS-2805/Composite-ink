package com.example.inkstudio.ui.sheets

import kotlin.math.abs

/**
 * Sheet height rules copied from the web StudioSheet.tsx:
 * default 50, live clamp 24..92, release snaps to the nearest of 30, 50 and 92.
 */
object SheetMetrics {
    const val DEFAULT_PERCENT = 50f
    const val MIN_PERCENT = 24f
    const val MAX_PERCENT = 92f
    val SNAP_PERCENTS = listOf(30f, 50f, 92f)

    /**
     * Closing pass: a sheet opens at Peek or Half (never Full), so the board and the
     * live preview stay in view. Full is one drag away when the big view is wanted.
     */
    const val OPEN_MAX_PERCENT = 50f

    /** Height a sheet opens at, from the last height the user chose for that tab. */
    fun openPercent(remembered: Float?): Float =
        (remembered ?: DEFAULT_PERCENT).coerceIn(MIN_PERCENT, OPEN_MAX_PERCENT)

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

    /**
     * Velocity-aware snap on release: a brisk upward fling jumps to the next taller
     * detent, a brisk downward fling jumps to the next shorter detent, otherwise
     * snaps to the nearest detent.
     */
    fun snapWithVelocity(percent: Float, velocityPxPerSec: Float): Float {
        val current = snapPercent(percent)
        val idx = SNAP_PERCENTS.indexOf(current).coerceAtLeast(0)
        return when {
            velocityPxPerSec < -650f && idx < SNAP_PERCENTS.lastIndex -> SNAP_PERCENTS[idx + 1]
            velocityPxPerSec > 650f && idx > 0 -> SNAP_PERCENTS[idx - 1]
            else -> current
        }
    }

    /** Tap-to-cycle order: Peek (30%) -> Half (50%) -> Full (92%) -> Half (50%). */
    fun nextDetent(percent: Float): Float {
        val current = snapPercent(percent)
        return when (current) {
            SNAP_PERCENTS[0] -> SNAP_PERCENTS[1]
            SNAP_PERCENTS[1] -> SNAP_PERCENTS[2]
            else -> SNAP_PERCENTS[1]
        }
    }

    fun detentLabel(percent: Float): String = when (snapPercent(percent)) {
        SNAP_PERCENTS[0] -> "Peek"
        SNAP_PERCENTS[1] -> "Half"
        else -> "Full"
    }
}
