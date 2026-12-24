package com.example.inkstudio.data

import com.example.inkstudio.model.BlockContentBox
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.model.SceneNode

/**
 * Fit behaviour for live blocks.
 *
 * LAYOUT blocks fill the artboard width. COMPACT blocks are single widgets:
 * Fit shows them at natural scale (1 CSS px = 1 dp) and Fill width scales the
 * visible content box to the artboard width.
 */
enum class BlockFitClass { LAYOUT, COMPACT }

object BlockFitClasses {
    private val compactSlugs = setOf(
        "button", "toggle", "slider", "switch", "checkbox", "radio", "like", "badge", "chip",
        "loader", "spinner", "cursor", "split-text", "blur-text", "shiny-text", "text-effect", "text-effects"
    )
    private val compactExcept = setOf("card", "list", "menu", "panel", "section", "hero")
    private val effectSlugs = setOf(
        "shader-background", "shared-layout-bg", "wave-reveal", "particle", "grid-noise",
        "aurora", "starfield", "metaball", "background", "bg"
    )

    /** Explicit curated override first, then the brand/category/slug rule. */
    fun classFor(record: HtmlBlockRecord, contentBox: BlockContentBox? = null): BlockFitClass {
        when (record.fit?.lowercase()) {
            "layout" -> return BlockFitClass.LAYOUT
            "compact" -> return BlockFitClass.COMPACT
        }
        val slug = record.slug.lowercase()
        val name = record.name.lowercase()
        val fallback = when {
            record.brand == "beui" && record.category == "micro" ->
                if (compactExcept.any { slug.contains(it) }) BlockFitClass.LAYOUT else BlockFitClass.COMPACT
            compactSlugs.any { slug.contains(it) } || name.contains("text effect") -> BlockFitClass.COMPACT
            effectSlugs.any { slug.contains(it) } -> BlockFitClass.LAYOUT
            else -> BlockFitClass.LAYOUT
        }
        return runtimeAdjust(fallback, contentBox)
    }

    /**
     * Builds the block-id -> fit-class map for the current board state.
     * One pass over nodes and blocks, instead of scanning all nodes for each block.
     */
    fun fitMapFor(
        blocks: List<HtmlBlockRecord>,
        nodes: List<SceneNode>,
        contentBox: Map<String, BlockContentBox>
    ): Map<String, BlockFitClass> {
        if (blocks.isEmpty()) return emptyMap()
        val nodeIdByBlock = HashMap<String, String>(nodes.size.coerceAtLeast(1))
        for (n in nodes) {
            val blockId = n.htmlBlockId
            if (!blockId.isNullOrBlank() && !nodeIdByBlock.containsKey(blockId)) nodeIdByBlock[blockId] = n.id
        }
        val out = HashMap<String, BlockFitClass>(blocks.size.coerceAtLeast(1))
        for (rec in blocks) out[rec.id] = classFor(rec, contentBox[nodeIdByBlock[rec.id]])
        return out
    }

    /** Safety net after measurement: very small content acts compact, full-width compact acts layout. */
    fun runtimeAdjust(declared: BlockFitClass, box: BlockContentBox?): BlockFitClass {
        if (box == null || box.w <= 1f || box.h <= 1f) return declared
        return when (declared) {
            BlockFitClass.LAYOUT ->
                if (box.w < 520f * 0.6f && box.h < 160f) BlockFitClass.COMPACT else declared
            BlockFitClass.COMPACT ->
                if (box.w >= 520f * 0.98f) BlockFitClass.LAYOUT else declared
        }
    }
}
