package com.example.inkstudio

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.BlockStateVisual
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockStateVisualTest {
    private fun node(
        id: String = "n1",
        type: NodeType = NodeType.RECT,
        w: Float = 120f,
        h: Float = 60f,
        text: String? = null,
        wrapMode: String = "none",
        link: String? = null,
        fontSize: Float = 16f
    ) = SceneNode(
        id = id,
        name = id,
        type = type,
        x = 0f,
        y = 0f,
        width = w,
        height = h,
        text = text,
        wrapMode = wrapMode,
        linkTargetArtboardId = link,
        fontSize = fontSize
    )

    @Test
    fun plainRectangleHasNoState()
    {
        val s = BlockStateVisual.of(node())
        assertFalse(s.any)
    }

    @Test
    fun linkTargetGivesLinkedBadge()
    {
        val s = BlockStateVisual.of(node(link = "ab-2"))
        assertTrue(s.linked)
        assertFalse(s.wrapped)
        assertFalse(s.preflight)
        assertTrue(BlockStateVisual.of(node(link = "__back__")).linked)
    }

    @Test
    fun wrapModeOnShapeGivesWrappedBadge()
    {
        assertTrue(BlockStateVisual.of(node(wrapMode = "box")).wrapped)
        assertTrue(BlockStateVisual.of(node(wrapMode = "shape")).wrapped)
        // Text and image nodes never wrap.
        assertFalse(BlockStateVisual.of(node(type = NodeType.TEXT, wrapMode = "box")).wrapped)
        assertFalse(BlockStateVisual.of(node(type = NodeType.IMAGE, wrapMode = "box")).wrapped)
    }

    @Test
    fun oversetStoryFrameGivesPreflightError()
    {
        val s = BlockStateVisual.of(node(type = NodeType.TEXT, text = "Hello", h = 40f), overset = true)
        assertTrue(s.preflight)
        // A rect never gets a preflight error, even with the flag.
        assertFalse(BlockStateVisual.of(node(type = NodeType.RECT), overset = true).preflight)
    }

    @Test
    fun shortPlainTextFitsAndLongPlainTextOverflows()
    {
        val fits = node(type = NodeType.TEXT, w = 200f, h = 80f, text = "Short label", fontSize = 16f)
        assertFalse(BlockStateVisual.plainTextOverflows(fits))
        val over = node(type = NodeType.TEXT, w = 80f, h = 20f, text = "A long paragraph that clearly cannot fit in one small line", fontSize = 20f)
        assertTrue(BlockStateVisual.plainTextOverflows(over))
    }

    @Test
    fun storyFrameUsesFlowNotEstimate()
    {
        val story = node(type = NodeType.TEXT, w = 40f, h = 10f, text = "long text that would overflow the box").copy(storyId = "st1")
        assertFalse(BlockStateVisual.plainTextOverflows(story))
    }
}
