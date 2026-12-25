package com.example.inkstudio.data

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode

/**
 * Phase G5: master pages and page numbers.
 *
 * A master object is a scene node with [SceneNode.master] set: it repeats on every page.
 * [SceneNode.masterOffPages] lists the page ids where that object is turned off.
 * The text token [TOKEN] ("{page}") resolves to the 1-based number of the page being drawn
 * or exported.
 */
object MasterPages {
    const val TOKEN = "{page}"

    /** Replaces every [TOKEN] in [text] with [pageNumber]. */
    fun resolveText(text: String, pageNumber: Int): String =
        if (TOKEN in text) text.replace(TOKEN, pageNumber.toString()) else text

    /** 1-based number of the page being drawn. Page order first, artboard order as fallback. */
    fun pageNumber(pages: List<Page>, artboards: List<Artboard>, pageId: String): Int {
        val fromPages = pages.indexOfFirst { it.id == pageId }
        if (fromPages >= 0) return fromPages + 1
        val fromBoards = artboards.indexOfFirst { it.id == pageId }
        return if (fromBoards >= 0) fromBoards + 1 else 1
    }

    /** A node placed on one page: the world shift [dx], [dy] for a master copy, and where it comes from. */
    data class Placed(
        val node: SceneNode,
        val dx: Float = 0f,
        val dy: Float = 0f,
        val master: Boolean = false
    )

    /** True when [node] is a master object that shows on [pageId] (its own page or another one). */
    fun showsOn(node: SceneNode, pageId: String): Boolean =
        node.master && pageId !in node.masterOffPages

    /**
     * The nodes drawn on page [pageId], in draw order: the page's own nodes (unchanged) and the
     * master objects of other pages that are on for this page, shifted to this page's position.
     */
    fun placedOn(nodes: List<SceneNode>, artboards: List<Artboard>, pageId: String): List<Placed> {
        val board = artboards.firstOrNull { it.id == pageId } ?: return emptyList()
        val byId = artboards.associateBy { it.id }
        val firstId = artboards.firstOrNull()?.id.orEmpty()
        val out = ArrayList<Placed>(nodes.size)
        for (node in nodes) {
            val owner = node.artboardId.ifBlank { firstId }
            if (owner == pageId) {
                out += Placed(node)
            } else if (showsOn(node, pageId)) {
                val authored = byId[owner] ?: continue
                out += Placed(node, board.x - authored.x, board.y - authored.y, master = true)
            }
        }
        return out
    }
}
