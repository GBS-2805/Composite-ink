package com.example.inkstudio

import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.engine.TypographyMath
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass5FeaturesTest {

    @Test
    fun `applyTransform handles none uppercase lowercase and title case`() {
        assertEquals("hello world", TypographyMath.applyTransform("hello world", "none"))
        assertEquals("HELLO WORLD", TypographyMath.applyTransform("hello world", "uppercase"))
        assertEquals("hello world", TypographyMath.applyTransform("HeLLo WoRLD", "lowercase"))
        assertEquals("Hello World", TypographyMath.applyTransform("hello world", "title"))
    }

    @Test
    fun `effectiveLetterSpacingPx keeps auto tracking when zero and respects override`() {
        // Small text auto-tracking: +0.08em
        assertEquals(12f * 0.08f, TypographyMath.effectiveLetterSpacingPx(12f, 0f), 0.01f)
        // Display text auto-tracking: -0.025em
        assertEquals(32f * -0.025f, TypographyMath.effectiveLetterSpacingPx(32f, 0f), 0.01f)
        // Explicit override
        assertEquals(20f * 0.15f, TypographyMath.effectiveLetterSpacingPx(20f, 0.15f), 0.01f)
    }

    @Test
    fun `effectiveLineHeightPx clamps extreme multipliers`() {
        assertEquals(20f * 0.85f, TypographyMath.effectiveLineHeightPx(20f, 0.2f), 0.01f)
        assertEquals(20f * 2.6f, TypographyMath.effectiveLineHeightPx(20f, 5.0f), 0.01f)
        assertEquals(20f * 1.4f, TypographyMath.effectiveLineHeightPx(20f, 1.4f), 0.01f)
    }

    @Test
    fun `svgTextAnchor maps left center and right properly`() {
        assertEquals("start", TypographyMath.svgTextAnchor("left"))
        assertEquals("middle", TypographyMath.svgTextAnchor("center"))
        assertEquals("end", TypographyMath.svgTextAnchor("right"))
    }

    @Test
    fun `LayerTree filterNodes matches search query and type filters`() {
        val nodes = listOf(
            SceneNode(id = "t1", name = "Hero Title", type = NodeType.TEXT, x = 0f, y = 0f, width = 100f, height = 40f, text = "Composite Ink"),
            SceneNode(id = "s1", name = "Accent Pill", type = NodeType.RECT, x = 0f, y = 0f, width = 100f, height = 40f),
            SceneNode(id = "b1", name = "Pricing Block", type = NodeType.COMPONENT, x = 0f, y = 0f, width = 100f, height = 40f, htmlBlockId = "blk-1"),
            SceneNode(id = "m1", name = "Cover Photo", type = NodeType.IMAGE, x = 0f, y = 0f, width = 100f, height = 40f)
        )

        assertEquals(4, LayerTree.filterNodes(nodes, "", LayerTree.LayerFilter.ALL).size)
        assertEquals(listOf("t1"), LayerTree.filterNodes(nodes, "", LayerTree.LayerFilter.TEXT).map { it.id })
        assertEquals(listOf("s1"), LayerTree.filterNodes(nodes, "", LayerTree.LayerFilter.SHAPE).map { it.id })
        assertEquals(listOf("b1"), LayerTree.filterNodes(nodes, "", LayerTree.LayerFilter.BLOCK).map { it.id })
        assertEquals(listOf("m1"), LayerTree.filterNodes(nodes, "", LayerTree.LayerFilter.MEDIA).map { it.id })

        // Matches text body inside TEXT node
        assertEquals(listOf("t1"), LayerTree.filterNodes(nodes, "composite", LayerTree.LayerFilter.ALL).map { it.id })
        assertEquals(emptyList<String>(), LayerTree.filterNodes(nodes, "composite", LayerTree.LayerFilter.SHAPE).map { it.id })
    }

    @Test
    fun `LayerTree moveBy reorders visible layers accurately`() {
        val a = SceneNode(id = "a", name = "A", type = NodeType.RECT, x = 0f, y = 0f, width = 100f, height = 40f)
        val b = SceneNode(id = "b", name = "B", type = NodeType.RECT, x = 0f, y = 0f, width = 100f, height = 40f)
        val c = SceneNode(id = "c", name = "C", type = NodeType.RECT, x = 0f, y = 0f, width = 100f, height = 40f)
        // Bottom-to-top storage: [a, b, c], top-first panel: [c, b, a]
        val movedDown = LayerTree.moveBy(listOf(a, b, c), listOf("c", "b", "a"), draggedId = "c", delta = 1)
        assertEquals(listOf("a", "c", "b"), movedDown.map { it.id })

        val movedUp = LayerTree.moveBy(movedDown, listOf("b", "c", "a"), draggedId = "a", delta = -2)
        assertEquals(listOf("c", "b", "a"), movedUp.map { it.id })
    }

    @Test
    fun `SceneNode typography fields round-trip and stay backwards compatible`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val styled = SceneNode(
            id = "tx1",
            name = "Title",
            type = NodeType.TEXT,
            x = 0f,
            y = 0f,
            width = 160f,
            height = 48f,
            text = "Hello",
            fontSize = 32f,
            fontWeight = 700,
            lineHeightMultiplier = 1.1f,
            letterSpacingEm = 0.06f,
            textAlign = "center",
            textTransform = "uppercase",
            textItalic = true
        )
        val decoded = json.decodeFromString(SceneNode.serializer(), json.encodeToString(SceneNode.serializer(), styled))
        assertEquals(1.1f, decoded.lineHeightMultiplier, 0.001f)
        assertEquals(0.06f, decoded.letterSpacingEm, 0.001f)
        assertEquals("center", decoded.textAlign)
        assertEquals("uppercase", decoded.textTransform)
        assertTrue(decoded.textItalic)

        val legacy = json.decodeFromString(
            SceneNode.serializer(),
            """{"id":"old","name":"Old","type":"TEXT","x":0,"y":0,"width":100,"height":40,"text":"Legacy"}"""
        )
        assertEquals(1.25f, legacy.lineHeightMultiplier, 0.001f)
        assertEquals(0f, legacy.letterSpacingEm, 0.001f)
        assertEquals("left", legacy.textAlign)
        assertEquals("none", legacy.textTransform)
        assertFalse(legacy.textItalic)
    }
}
