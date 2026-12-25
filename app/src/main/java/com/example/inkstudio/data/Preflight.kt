package com.example.inkstudio.data

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import kotlin.math.floor
import kotlin.math.min

/**
 * Phase G7: preflight before export.
 *
 * Five checks run over the whole document: overset text, missing links, missing fonts,
 * empty text frames and images that bleed past the page edge. Every item has a fix action;
 * an item can also be ignored. Export runs only when no item is left unresolved and not ignored.
 */
object Preflight {
    const val OVERSET = "overset"
    const val MISSING_LINK = "missing_link"
    const val MISSING_FONT = "missing_font"
    const val EMPTY_FRAME = "empty_frame"
    const val IMAGE_BLEED = "image_bleed"

    /** Font used when a missing font is fixed. */
    const val DEFAULT_FONT = "Sans"
    const val MIN_FONT_SIZE = 8f

    /** One preflight item. [id] is stable, so an ignored item stays ignored while the list refreshes. */
    data class Item(
        val id: String,
        val kind: String,
        val pageId: String,
        val pageNumber: Int,
        val nodeId: String?,
        val title: String,
        val detail: String,
        /** Label of the Fix action; null when the item can only be ignored. */
        val fixLabel: String?
    )

    /** Everything the checks read. Probes keep the checks pure and testable. */
    data class Source(
        val nodes: List<SceneNode>,
        val stories: List<TextStory>,
        val artboards: List<Artboard>,
        val pages: List<Page>,
        val flows: Map<String, StoryFlow>,
        val linkMissing: (SceneNode) -> Boolean,
        val fontKnown: (String) -> Boolean
    )

    fun run(source: Source): List<Item> {
        val out = ArrayList<Item>()
        val firstBoardId = source.artboards.firstOrNull()?.id.orEmpty()
        val storyById = source.stories.associateBy { it.id }
        source.artboards.forEachIndexed { index, board ->
            val pageNumber = index + 1
            val own = source.nodes.filter { it.artboardId.ifBlank { firstBoardId } == board.id }
            own.forEach { node ->
                val label = node.name.ifBlank { node.id }
                val pageTag = "Page $pageNumber"
                // Overset text: the frame that holds the last part of an overset story.
                if (node.type == NodeType.TEXT && !node.storyId.isNullOrBlank()) {
                    val flow = source.flows[node.storyId]
                    if (flow != null && flow.isOverset && flow.oversetFrameId == node.id) {
                        out += Item(
                            id = "$OVERSET|${board.id}|${node.id}",
                            kind = OVERSET,
                            pageId = board.id,
                            pageNumber = pageNumber,
                            nodeId = node.id,
                            title = "Overset text",
                            detail = "$pageTag · $label · ${flow.oversetLines.size} line${if (flow.oversetLines.size == 1) "" else "s"} do not fit",
                            fixLabel = "Fit text"
                        )
                    }
                    // Empty text frame: the story is missing or has no text.
                    val story = node.storyId?.let { storyById[it] }
                    if (story == null || story.text.isBlank()) {
                        out += Item(
                            id = "$EMPTY_FRAME|${board.id}|${node.id}",
                            kind = EMPTY_FRAME,
                            pageId = board.id,
                            pageNumber = pageNumber,
                            nodeId = node.id,
                            title = "Empty text frame",
                            detail = "$pageTag · $label",
                            fixLabel = "Remove frame"
                        )
                    }
                }
                // Missing font: the family name is not one the app bundles.
                if (node.type == NodeType.TEXT && !source.fontKnown(node.fontFamily)) {
                    out += Item(
                        id = "$MISSING_FONT|${board.id}|${node.id}",
                        kind = MISSING_FONT,
                        pageId = board.id,
                        pageNumber = pageNumber,
                        nodeId = node.id,
                        title = "Missing font",
                        detail = "$pageTag · ${node.fontFamily.ifBlank { "(none)" }} · $label",
                        fixLabel = "Use $DEFAULT_FONT"
                    )
                }
                // Missing link: a linked image whose source file cannot be read.
                if (AssetLinks.isLink(node) && source.linkMissing(node)) {
                    out += Item(
                        id = "$MISSING_LINK|${board.id}|${node.id}",
                        kind = MISSING_LINK,
                        pageId = board.id,
                        pageNumber = pageNumber,
                        nodeId = node.id,
                        title = "Missing link",
                        detail = "$pageTag · ${AssetLinks.fileName(node)}",
                        fixLabel = "Embed copy"
                    )
                }
                // Image past the page edge.
                if (node.type == NodeType.IMAGE && bleedsPastPage(node, board)) {
                    out += Item(
                        id = "$IMAGE_BLEED|${board.id}|${node.id}",
                        kind = IMAGE_BLEED,
                        pageId = board.id,
                        pageNumber = pageNumber,
                        nodeId = node.id,
                        title = "Image past page edge",
                        detail = "$pageTag · $label",
                        fixLabel = "Fit to page"
                    )
                }
            }
        }
        return out
    }

    /** True when the image box is not fully inside its page. */
    fun bleedsPastPage(node: SceneNode, board: Artboard): Boolean {
        val eps = 0.5f
        return node.x < board.x - eps ||
            node.y < board.y - eps ||
            node.x + node.width > board.x + board.width + eps ||
            node.y + node.height > board.y + board.height + eps
    }

    /** Items that still stop the export: every item that is not ignored. */
    fun blocking(items: List<Item>, ignored: Set<String>): List<Item> = items.filter { it.id !in ignored }

    /** Export may run when no item is left unresolved and not ignored. */
    fun canExport(items: List<Item>, ignored: Set<String>): Boolean = blocking(items, ignored).isEmpty()

    /**
     * Largest font size (whole px, from [current] down to [MIN_FONT_SIZE]) at which the story
     * fits its frames. Returns [MIN_FONT_SIZE] when even the smallest size does not fit.
     */
    fun fitFontSize(story: TextStory, frames: List<FlowFrame>, current: Float): Float {
        var size = floor(current)
        while (size >= MIN_FONT_SIZE) {
            val scaled = frames.map { it.copy(fontSize = size) }
            if (!TextFlow.flow(story, scaled).isOverset) return size
            size -= 1f
        }
        return MIN_FONT_SIZE
    }

    /** Scales the image down to the page when it is larger, then moves it inside the page. */
    fun fitInsidePage(node: SceneNode, board: Artboard): SceneNode {
        val maxW = board.width.coerceAtLeast(1f)
        val maxH = board.height.coerceAtLeast(1f)
        val s = min(1f, min(maxW / node.width.coerceAtLeast(1f), maxH / node.height.coerceAtLeast(1f)))
        val w = node.width * s
        val h = node.height * s
        val maxX = (board.x + maxW - w).coerceAtLeast(board.x)
        val maxY = (board.y + maxH - h).coerceAtLeast(board.y)
        return node.copy(
            x = node.x.coerceIn(board.x, maxX),
            y = node.y.coerceIn(board.y, maxY),
            width = w,
            height = h
        )
    }
}
