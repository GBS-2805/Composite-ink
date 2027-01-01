package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode
import java.util.zip.GZIPInputStream

/**
 * Debug default file: the app's main pages as editable boards.
 *
 * The pages are generated from the dotted mockups by `mockups/dotted/gen_pages.py`
 * into the debug-only gzipped asset `default_board.gzip`. Every layer is a normal scene
 * node (rectangle, ellipse, text or dotted path), so it can be edited like any board.
 * The old starter scene is added as the last board so it is not lost.
 */
object DefaultUiPages {
    const val ASSET = "default_board.gzip"
    const val STARTER_BOARD_ID = "ui-14-starter"
    const val STARTER_BOARD_NAME = "14 · Starter · Weekly report"

    /** The default file, or null when the asset is missing or does not decode. */
    fun load(context: Context): BoardFile? {
        val raw = runCatching {
            context.applicationContext.assets.open(ASSET).use { input ->
                GZIPInputStream(input).bufferedReader().use { it.readText() }
            }
        }.getOrNull() ?: return null
        val file = BoardStore.decodeBoard(raw) ?: return null
        if (file.project.artboards.isEmpty()) return null
        return withStarter(file)
    }

    private fun withStarter(file: BoardFile): BoardFile {
        val project = file.project
        if (project.artboards.any { it.id == STARTER_BOARD_ID }) return file
        val preset = KitsRepository.ARTBOARD_PRESETS.first()
        val right = project.artboards.maxOf { it.x + it.width }
        val x = right + ArtboardScene.GAP
        val board = Artboard(
            id = STARTER_BOARD_ID,
            name = STARTER_BOARD_NAME,
            x = x,
            y = 0f,
            width = preset.width,
            height = preset.height,
            backgroundHex = preset.backgroundHex,
            group = preset.group,
            tags = preset.tags,
            device = preset.device,
            deviceFinish = preset.deviceFinish
        )
        val nodes: List<SceneNode> = KitsRepository.createInitialScene(KitsRepository.STARTER_TOKENS)
            .map { it.copy(artboardId = STARTER_BOARD_ID, x = it.x + x, y = it.y) }
        return file.copy(
            project = project.copy(
                nodes = project.nodes + nodes,
                artboards = project.artboards + board,
                pages = project.pages + Page(
                    id = STARTER_BOARD_ID,
                    name = STARTER_BOARD_NAME,
                    width = board.width,
                    height = board.height
                )
            )
        )
    }
}
