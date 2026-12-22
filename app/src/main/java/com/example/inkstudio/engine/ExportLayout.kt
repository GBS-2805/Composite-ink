package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import kotlin.math.roundToInt

/**
 * One-file, all-boards layout rule (Stage 9c).
 *
 * Boards sit left to right in one row, start board first (the same order as
 * [MultiPagePdfExporter.orderedArtboards]). When the next board would push the
 * row past [maxRowWidth] the row wraps to a new line. Offsets are the top-left
 * corner of each board inside the single canvas, in pixels at [scale].
 */
object ExportLayout {
    const val DEFAULT_GAP = 48f
    const val MAX_ROW_WIDTH = 2400f
    const val MAX_SCALE = 4

    data class Placement(
        val artboardId: String,
        val name: String,
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int,
        val scale: Int
    )

    data class AllBoardsLayout(
        val width: Int,
        val height: Int,
        val scale: Int,
        val placements: List<Placement>
    )

    fun layout(
        artboards: List<Artboard>,
        activeArtboardId: String = artboards.firstOrNull()?.id.orEmpty(),
        scale: Int = 1,
        gap: Float = DEFAULT_GAP,
        maxRowWidth: Float = MAX_ROW_WIDTH,
        startFirst: Boolean = true
    ): AllBoardsLayout {
        require(artboards.isNotEmpty()) { "No artboards to export" }
        val safeScale = scale.coerceIn(1, MAX_SCALE)
        val safeGap = gap.coerceAtLeast(0f)
        val safeMax = maxRowWidth.coerceAtLeast(1f)
        val ordered = MultiPagePdfExporter.orderedArtboards(artboards, activeArtboardId, startFirst)

        val rows = ArrayList<List<Artboard>>()
        var row = ArrayList<Artboard>()
        var rowWidth = 0f
        ordered.forEach { board ->
            val w = board.width.coerceAtLeast(1f)
            val next = if (row.isEmpty()) w else rowWidth + safeGap + w
            if (row.isNotEmpty() && next > safeMax) {
                rows += row
                row = ArrayList()
                rowWidth = w
            } else {
                rowWidth = next
            }
            row += board
        }
        if (row.isNotEmpty()) rows += row

        val placements = ArrayList<Placement>()
        var cursorY = 0f
        var canvasWidth = 0f
        rows.forEach { items ->
            var cursorX = 0f
            var rowHeight = 0f
            items.forEach { board ->
                val w = board.width.coerceAtLeast(1f)
                val h = board.height.coerceAtLeast(1f)
                placements += Placement(
                    artboardId = board.id,
                    name = board.name,
                    x = (cursorX * safeScale).roundToInt(),
                    y = (cursorY * safeScale).roundToInt(),
                    width = (w * safeScale).roundToInt().coerceAtLeast(1),
                    height = (h * safeScale).roundToInt().coerceAtLeast(1),
                    scale = safeScale
                )
                cursorX += w + safeGap
                rowHeight = maxOf(rowHeight, h)
            }
            canvasWidth = maxOf(canvasWidth, cursorX - safeGap)
            cursorY += rowHeight + safeGap
        }
        val canvasHeight = cursorY - safeGap
        return AllBoardsLayout(
            width = (canvasWidth * safeScale).roundToInt().coerceAtLeast(1),
            height = (canvasHeight * safeScale).roundToInt().coerceAtLeast(1),
            scale = safeScale,
            placements = placements
        )
    }
}

/** Shared export file names: `{slug}` for one board, `{start-slug}-all-boards` for all boards. */
object ExportNames {
    fun slug(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "board" }

    fun baseName(
        artboards: List<Artboard>,
        activeArtboardId: String = artboards.firstOrNull()?.id.orEmpty(),
        allBoards: Boolean
    ): String {
        val ordered = MultiPagePdfExporter.orderedArtboards(artboards, activeArtboardId, startFirst = true)
        val first = ordered.firstOrNull() ?: return "board"
        val slug = slug(first.name)
        return if (allBoards && artboards.size > 1) "$slug-all-boards" else slug
    }

    fun fileName(
        artboards: List<Artboard>,
        activeArtboardId: String = artboards.firstOrNull()?.id.orEmpty(),
        allBoards: Boolean,
        extension: String,
        suffix: String = ""
    ): String = "${baseName(artboards, activeArtboardId, allBoards)}$suffix.$extension"
}
