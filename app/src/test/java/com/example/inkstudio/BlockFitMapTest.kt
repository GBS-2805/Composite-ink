package com.example.inkstudio

import com.example.inkstudio.data.BlockFitClass
import com.example.inkstudio.data.BlockFitClasses
import com.example.inkstudio.model.BlockContentBox
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockFitMapTest {

    private fun node(id: String, blockId: String?) = SceneNode(
        id = id,
        name = id,
        type = NodeType.RECT,
        x = 0f,
        y = 0f,
        width = 10f,
        height = 10f,
        htmlBlockId = blockId
    )

    private fun block(id: String, slug: String = "card-$id") = HtmlBlockRecord(
        id = id,
        brand = "beui",
        slug = slug,
        name = "Block $id",
        category = "component",
        description = ""
    )

    @Test
    fun fitMapIsEmptyWhenThereAreNoBlocks() {
        assertTrue(BlockFitClasses.fitMapFor(emptyList(), listOf(node("n1", "b1")), emptyMap()).isEmpty())
    }

    @Test
    fun fitMapMatchesTheOldPerBlockScan() {
        val blocks = listOf(block("a"), block("b"), block("c"), block("d", slug = "button-d"))
        val nodes = listOf(
            node("n1", null),
            node("n2", "a"),
            node("n3", "b"),
            node("n4", ""),
            node("n5", "unused")
        )
        val boxes = mapOf(
            "n2" to BlockContentBox(0f, 0f, 600f, 300f),
            "n3" to BlockContentBox(0f, 0f, 120f, 40f),
            "n5" to BlockContentBox(0f, 0f, 100f, 100f)
        )
        val expected = blocks.associate { rec ->
            rec.id to BlockFitClasses.classFor(rec, boxes[nodes.firstOrNull { it.htmlBlockId == rec.id }?.id])
        }
        val actual = BlockFitClasses.fitMapFor(blocks, nodes, boxes)
        assertEquals(expected, actual)
        // Block "c" has no node; classFor runs with no box, same as the old scan.
        assertEquals(BlockFitClasses.classFor(blocks[2], null), actual["c"])
        // Block "d" has no node and its slug is a compact widget.
        assertEquals(BlockFitClass.COMPACT, actual["d"])
    }

    @Test
    fun fitMapUsesTheFirstNodeForABlock() {
        val blocks = listOf(block("a"))
        // A layout card measured small acts compact; a large box keeps it layout.
        // The first node (small box) must win, like the old firstOrNull scan.
        val nodes = listOf(node("small", "a"), node("big", "a"))
        val boxes = mapOf(
            "small" to BlockContentBox(0f, 0f, 100f, 40f),
            "big" to BlockContentBox(0f, 0f, 600f, 300f)
        )
        assertEquals(BlockFitClass.COMPACT, BlockFitClasses.fitMapFor(blocks, nodes, boxes)["a"])

        val reversed = listOf(node("big", "a"), node("small", "a"))
        assertEquals(BlockFitClass.LAYOUT, BlockFitClasses.fitMapFor(blocks, reversed, boxes)["a"])
    }
}
