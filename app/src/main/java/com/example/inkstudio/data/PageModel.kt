package com.example.inkstudio.data

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.Page

/**
 * Phase G1: pure page rules. A document is a list of pages; each page owns one artboard
 * (same id) that holds its frame geometry and its layers. [normalize] keeps the two lists in
 * step, and old files (artboards without pages) open as one page per artboard.
 */
object PageModel {
    /** Space between two pages on the board, in world units. */
    const val GAP = 16f
    const val DEFAULT_MARGIN = 24f
    const val DEFAULT_BLEED = 0f
    /** Phase G2 follow-up: allowed page size in world units. */
    const val MIN_SIZE = 64f
    const val MAX_SIZE = 4096f

    /** One page size preset offered in the page sheet. */
    data class SizePreset(val name: String, val width: Float, val height: Float)

    val SIZE_PRESETS = listOf(
        SizePreset("Phone", 390f, 700f),
        SizePreset("Tall phone", 393f, 852f),
        SizePreset("Wide phone", 430f, 932f),
        SizePreset("Square", 1080f, 1080f),
        SizePreset("Story", 1080f, 1920f)
    )

    fun defaultsFor(ab: Artboard): Page = Page(
        id = ab.id,
        name = ab.name.ifBlank { "Page" },
        width = ab.width,
        height = ab.height
    )

    fun newPage(id: String, name: String, width: Float, height: Float): Page =
        Page(id = id, name = name, width = width, height = height)

    /**
     * One page per artboard, in artboard order. A page that already exists keeps its
     * margins and bleed; a new artboard gets a default page. Removed artboards drop their page.
     */
    fun normalize(artboards: List<Artboard>, pages: List<Page>): List<Page> {
        val byId = pages.associateBy { it.id }
        return artboards.map { ab ->
            val old = byId[ab.id]
            if (old == null) defaultsFor(ab)
            else old.copy(name = ab.name.ifBlank { old.name }, width = ab.width, height = ab.height)
        }
    }

    /** Places page artboards left to right in page order with [gap] between them. */
    fun layOut(artboards: List<Artboard>, gap: Float = GAP): List<Artboard> {
        if (artboards.isEmpty()) return artboards
        val top = artboards.first().y
        var x = 0f
        return artboards.map { ab ->
            val placed = ab.copy(x = x, y = top)
            x += ab.width + gap
            placed
        }
    }

    /** Moves the page with [id] to [toIndex]. Returns the same list when nothing moves. */
    fun reorder(pages: List<Page>, id: String, toIndex: Int): List<Page> {
        val from = pages.indexOfFirst { it.id == id }
        if (from < 0) return pages
        val to = toIndex.coerceIn(0, pages.lastIndex)
        if (to == from) return pages
        val next = pages.toMutableList()
        val page = next.removeAt(from)
        next.add(to, page)
        return next
    }

    /** Same move for the artboards that back the pages. */
    fun reorderArtboards(artboards: List<Artboard>, id: String, toIndex: Int): List<Artboard> {
        val from = artboards.indexOfFirst { it.id == id }
        if (from < 0) return artboards
        val to = toIndex.coerceIn(0, artboards.lastIndex)
        if (to == from) return artboards
        val next = artboards.toMutableList()
        val ab = next.removeAt(from)
        next.add(to, ab)
        return next
    }

    /** A name that is not used by any page: "Page 4", "Page 4 2", ... */
    fun uniqueName(base: String, pages: List<Page>): String {
        val used = pages.map { it.name }.toSet()
        if (base !in used) return base
        var suffix = 2
        while ("$base $suffix" in used) suffix++
        return "$base $suffix"
    }

    fun indexOf(pages: List<Page>, id: String): Int = pages.indexOfFirst { it.id == id }

    /** The page shown next to the active one on the left (index - 1) or the right (index + 1). */
    fun neighbour(pages: List<Page>, activeId: String, delta: Int): Page? {
        val idx = indexOf(pages, activeId)
        if (idx < 0) return null
        return pages.getOrNull(idx + delta)
    }
}
