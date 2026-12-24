package com.example.inkstudio.engine

import com.example.inkstudio.model.LayoutGrid
import com.example.inkstudio.model.LayoutGridType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure math for parametric layout grids (columns, modular, baseline).
 * All positions are artboard-local coordinates (0..boardW, 0..boardH).
 */
object LayoutGridMath {

    data class Band(val start: Float, val end: Float)

    data class Geometry(
        /** Horizontal extents of each column band (or the content box for BASELINE). */
        val columns: List<Band>,
        /** Vertical extents of each row band (or the content box for COLUMNS/BASELINE). */
        val rows: List<Band>,
        /** Artboard-local x positions of vertical grid lines. */
        val verticalLines: List<Float>,
        /** Artboard-local y positions of horizontal grid lines. */
        val horizontalLines: List<Float>
    ) {
        val isEmpty: Boolean get() = verticalLines.isEmpty() && horizontalLines.isEmpty()
    }

    data class GuideLine(val isVertical: Boolean, val position: Float)

    data class GapCheck(val even: Boolean, val message: String)

    /** A named grid template from the layout grid library. */
    data class Preset(val name: String, val slug: String, val grid: LayoutGrid)

    /** Built-in grid library: web column counts, a modular grid and two baseline grids. */
    val PRESETS: List<Preset> = listOf(
        Preset(
            "12-col", "12col",
            LayoutGrid(
                type = LayoutGridType.COLUMNS, columns = 12, gutter = 24f,
                marginTop = 24f, marginRight = 24f, marginBottom = 24f, marginLeft = 24f
            )
        ),
        Preset(
            "8-col", "8col",
            LayoutGrid(
                type = LayoutGridType.COLUMNS, columns = 8, gutter = 16f,
                marginTop = 24f, marginRight = 24f, marginBottom = 24f, marginLeft = 24f
            )
        ),
        Preset(
            "4-col", "4col",
            LayoutGrid(
                type = LayoutGridType.COLUMNS, columns = 4, gutter = 24f,
                marginTop = 32f, marginRight = 32f, marginBottom = 32f, marginLeft = 32f
            )
        ),
        Preset(
            "Mobile 4", "mobile4",
            LayoutGrid(
                type = LayoutGridType.COLUMNS, columns = 4, gutter = 16f,
                marginTop = 16f, marginRight = 16f, marginBottom = 16f, marginLeft = 16f
            )
        ),
        Preset(
            "Modular 3×4", "modular3x4",
            LayoutGrid(
                type = LayoutGridType.MODULAR, columns = 3, gutter = 20f, rows = 4, rowGutter = 20f,
                marginTop = 24f, marginRight = 24f, marginBottom = 24f, marginLeft = 24f
            )
        ),
        Preset(
            "Baseline 24", "baseline24",
            LayoutGrid(
                type = LayoutGridType.BASELINE, baselineSpacing = 24f, baselineOffset = 0f,
                marginTop = 24f, marginRight = 24f, marginBottom = 24f, marginLeft = 24f
            )
        ),
        Preset(
            "Baseline 8", "baseline8",
            LayoutGrid(
                type = LayoutGridType.BASELINE, baselineSpacing = 8f, baselineOffset = 0f,
                marginTop = 24f, marginRight = 24f, marginBottom = 24f, marginLeft = 24f
            )
        )
    )

    /** Applies a preset's values to [current] (keeps id, visibility, color and opacity), or builds a new grid. */
    fun applyPreset(current: LayoutGrid?, preset: Preset): LayoutGrid {
        val base = preset.grid
        return if (current == null) {
            base.copy(id = "lg-preset", visible = true)
        } else {
            base.copy(id = current.id, visible = current.visible, colorHex = current.colorHex, opacity = current.opacity)
        }
    }

    fun matchesPreset(grid: LayoutGrid, preset: Preset): Boolean {
        val p = preset.grid
        return !grid.usePercent && grid.type == p.type && grid.columns == p.columns && grid.gutter == p.gutter &&
            grid.rows == p.rows && grid.rowGutter == p.rowGutter &&
            grid.baselineSpacing == p.baselineSpacing && grid.baselineOffset == p.baselineOffset &&
            grid.marginTop == p.marginTop && grid.marginRight == p.marginRight &&
            grid.marginBottom == p.marginBottom && grid.marginLeft == p.marginLeft
    }

    private fun resolve(value: Float, extent: Float, percent: Boolean): Float =
        if (percent) extent * value / 100f else value

    fun geometry(boardW: Float, boardH: Float, grid: LayoutGrid): Geometry {
        val w = max(1f, boardW)
        val h = max(1f, boardH)
        val ml = resolve(grid.marginLeft, w, grid.usePercent).coerceIn(0f, w)
        val mr = resolve(grid.marginRight, w, grid.usePercent).coerceIn(0f, max(0f, w - ml))
        val mt = resolve(grid.marginTop, h, grid.usePercent).coerceIn(0f, h)
        val mb = resolve(grid.marginBottom, h, grid.usePercent).coerceIn(0f, max(0f, h - mt))
        val left = ml
        val right = w - mr
        val top = mt
        val bottom = h - mb
        val contentW = (right - left).coerceAtLeast(0f)
        val contentH = (bottom - top).coerceAtLeast(0f)

        return when (grid.type) {
            LayoutGridType.BASELINE -> {
                val spacing = resolve(grid.baselineSpacing, h, grid.usePercent)
                val offset = resolve(grid.baselineOffset, h, grid.usePercent)
                if (spacing <= 0.5f || contentH <= 0f) {
                    return Geometry(emptyList(), emptyList(), emptyList(), emptyList())
                }
                val ys = mutableListOf<Float>()
                var y = top + offset.coerceAtLeast(0f)
                var guard = 0
                while (y <= bottom + 0.01f && guard < 2000) {
                    ys.add(y)
                    y += spacing
                    guard++
                }
                Geometry(
                    columns = listOf(Band(left, right)),
                    rows = listOf(Band(top, bottom)),
                    verticalLines = emptyList(),
                    horizontalLines = ys
                )
            }

            LayoutGridType.COLUMNS, LayoutGridType.MODULAR -> {
                val cols = grid.columns.coerceIn(1, 24)
                val gutter = resolve(grid.gutter, w, grid.usePercent).coerceAtLeast(0f)
                val fitGutter = if (cols > 1) gutter.coerceAtMost(contentW / (cols - 1) / 2f) else 0f
                val colW = ((contentW - fitGutter * (cols - 1)) / cols).coerceAtLeast(0f)
                val colBands = mutableListOf<Band>()
                var x = left
                for (i in 0 until cols) {
                    colBands.add(Band(x, x + colW))
                    x += colW + fitGutter
                }
                val rowBands = if (grid.type == LayoutGridType.MODULAR) {
                    val rows = grid.rows.coerceIn(1, 24)
                    val rg = resolve(grid.rowGutter, h, grid.usePercent).coerceAtLeast(0f)
                    val fitRg = if (rows > 1) rg.coerceAtMost(contentH / (rows - 1) / 2f) else 0f
                    val rowH = ((contentH - fitRg * (rows - 1)) / rows).coerceAtLeast(0f)
                    val list = mutableListOf<Band>()
                    var y = top
                    for (i in 0 until rows) {
                        list.add(Band(y, y + rowH))
                        y += rowH + fitRg
                    }
                    list
                } else {
                    listOf(Band(top, bottom))
                }
                val vLines = colBands.flatMap { listOf(it.start, it.end) }.distinctSorted()
                val hLines = if (grid.type == LayoutGridType.MODULAR) {
                    rowBands.flatMap { listOf(it.start, it.end) }.distinctSorted()
                } else {
                    emptyList()
                }
                Geometry(colBands, rowBands, vLines, hLines)
            }
        }
    }

    /** All guide lines of the visible grids on a board, artboard-local and de-duplicated. */
    fun guideLines(boardW: Float, boardH: Float, grids: List<LayoutGrid>): List<GuideLine> {
        val vertical = mutableListOf<Float>()
        val horizontal = mutableListOf<Float>()
        for (grid in grids) {
            if (!grid.visible) continue
            val geo = geometry(boardW, boardH, grid)
            geo.verticalLines.forEach { if (it >= -0.01f && it <= boardW + 0.01f) vertical.add(it) }
            geo.horizontalLines.forEach { if (it >= -0.01f && it <= boardH + 0.01f) horizontal.add(it) }
        }
        return vertical.distinctSorted().map { GuideLine(true, it) } +
            horizontal.distinctSorted().map { GuideLine(false, it) }
    }

    /**
     * Checks whether the grid lines land on equal whole-pixel columns and gutters.
     * Fractional column widths can make some columns or gutters round 1px off.
     */
    fun gapCheck(boardW: Float, boardH: Float, grid: LayoutGrid): GapCheck {
        val geo = geometry(boardW, boardH, grid)
        return when (grid.type) {
            LayoutGridType.BASELINE -> {
                val ys = geo.horizontalLines.map { it.roundToInt() }
                if (ys.size < 2) return GapCheck(true, "Even gaps")
                val gaps = ys.zipWithNext { a, b -> b - a }
                val spread = gaps.max() - gaps.min()
                if (spread <= 0) GapCheck(true, "Even gaps")
                else GapCheck(false, "Uneven baseline: gaps differ by ${spread}px")
            }

            LayoutGridType.COLUMNS, LayoutGridType.MODULAR -> {
                if (geo.columns.isEmpty() || geo.columns.all { it.end - it.start <= 0.01f }) {
                    return GapCheck(false, "No room: reduce margins or gutters")
                }
                val colsR = geo.columns.map { it.start.roundToInt() to it.end.roundToInt() }
                val widths = colsR.map { it.second - it.first }
                val gaps = colsR.zipWithNext { a, b -> b.first - a.second }
                var spread = (widths.max() - widths.min()).coerceAtLeast(0)
                var kind = "columns"
                if (gaps.isNotEmpty()) {
                    val gs = (gaps.max() - gaps.min()).coerceAtLeast(0)
                    if (gs > spread) {
                        spread = gs
                        kind = "gutters"
                    }
                }
                if (grid.type == LayoutGridType.MODULAR && geo.rows.size > 1) {
                    val rowsR = geo.rows.map { it.start.roundToInt() to it.end.roundToInt() }
                    val rowWidths = rowsR.map { it.second - it.first }
                    val rowGaps = rowsR.zipWithNext { a, b -> b.first - a.second }
                    var rs = (rowWidths.max() - rowWidths.min()).coerceAtLeast(0)
                    if (rowGaps.isNotEmpty()) {
                        val rgs = (rowGaps.max() - rowGaps.min()).coerceAtLeast(0)
                        if (rgs > rs) rs = rgs
                    }
                    if (rs > spread) {
                        spread = rs
                        kind = "rows"
                    }
                }
                if (spread <= 0) GapCheck(true, "Even gaps")
                else GapCheck(false, "Uneven $kind: differ by ${spread}px after rounding")
            }
        }
    }

    /** Converts the numeric fields of a grid between pixels and percent of the artboard. */
    fun convertUnits(grid: LayoutGrid, boardW: Float, boardH: Float, toPercent: Boolean): LayoutGrid {
        if (grid.usePercent == toPercent) return grid
        val w = max(1f, boardW)
        val h = max(1f, boardH)
        fun c(v: Float, extent: Float): Float {
            val out = if (toPercent) v / extent * 100f else v / 100f * extent
            return (out * 10f).roundToInt() / 10f
        }
        return grid.copy(
            usePercent = toPercent,
            gutter = c(grid.gutter, w),
            rowGutter = c(grid.rowGutter, h),
            marginTop = c(grid.marginTop, h),
            marginRight = c(grid.marginRight, w),
            marginBottom = c(grid.marginBottom, h),
            marginLeft = c(grid.marginLeft, w),
            baselineSpacing = c(grid.baselineSpacing, h),
            baselineOffset = c(grid.baselineOffset, h)
        )
    }

    private fun List<Float>.distinctSorted(): List<Float> {
        val out = mutableListOf<Float>()
        for (v in sorted()) {
            if (out.isEmpty() || abs(out.last() - v) > 0.01f) out.add(v)
        }
        return out
    }
}
