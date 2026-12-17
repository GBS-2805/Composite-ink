package com.example.inkstudio

import com.example.inkstudio.engine.InkOnDark
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InkOnDarkTest {

    private fun node(
        name: String = "n",
        type: NodeType = NodeType.PATH,
        fill: String = "#FF0000",
        stroke: String = "transparent",
        textColor: String? = null,
        x: Float = 0f,
        y: Float = 0f,
        width: Float = 100f,
        height: Float = 100f,
        visible: Boolean = true,
        opacity: Float = 1f,
        gradient: LinearGradientFill? = null
    ) = SceneNode(
        id = name,
        name = name,
        type = type,
        x = x,
        y = y,
        width = width,
        height = height,
        fill = FillValue(fill, gradient),
        strokeHex = stroke,
        textColorHex = textColor,
        visible = visible,
        opacity = opacity
    )

    @Test
    fun flipsOnlyInksBelowTheWebLuminanceThreshold() {
        // web inkOnDark.ts: DARK_LUM = 0.22, channel inverse for darker inks.
        assertEquals(0.2126f, InkOnDark.luminance(255, 0, 0), 0.0001f)
        assertEquals("#00ffff", InkOnDark.flipDarkInk("#FF0000", true))
        assertEquals("#ffff00", InkOnDark.flipDarkInk("#0000FF", true))
        assertEquals("#ffffff", InkOnDark.flipDarkInk("#000000", true))
        assertEquals("#edcba9", InkOnDark.flipDarkInk("rgb(18, 52, 86)", true))
        assertEquals("#00FF00", InkOnDark.flipDarkInk("#00FF00", true))
        assertEquals("#2659F2", InkOnDark.flipDarkInk("#2659F2", true))
        assertEquals("#FF0000", InkOnDark.flipDarkInk("#FF0000", false))
        assertEquals("transparent", InkOnDark.flipDarkInk("transparent", true))
        assertEquals(null, InkOnDark.flipDarkInk(null, true))
        assertEquals("#0f0", InkOnDark.flipDarkInk("#0f0", true))
    }

    @Test
    fun flipsFillStrokeAndTextButNeverImageNodes() {
        val before = node(fill = "#FF0000", stroke = "#0000FF", textColor = "#000000")
        val after = InkOnDark.flipNodeInk(before, true)
        assertEquals("#00ffff", after.fill.solidHex)
        assertEquals("#ffff00", after.strokeHex)
        assertEquals("#ffffff", after.textColorHex)

        val image = node(type = NodeType.IMAGE, fill = "#FF0000", stroke = "#0000FF", textColor = "#000000")
        assertEquals(image, InkOnDark.flipNodeInk(image, true))
        assertEquals(before, InkOnDark.flipNodeInk(before, false))
    }

    @Test
    fun leavesGradientFillAloneButFlipsStroke() {
        val gradient = LinearGradientFill(stops = listOf(GradientStop(0f, "#000000"), GradientStop(1f, "#FFFFFF")))
        val before = node(fill = "#000000", stroke = "#000000", gradient = gradient)
        val after = InkOnDark.flipNodeInk(before, true)
        assertEquals(gradient, after.fill.gradient)
        assertEquals("#000000", after.fill.solidHex)
        assertEquals("#ffffff", after.strokeHex)
    }

    @Test
    fun fullAreaOpaqueBackgroundCountsAsPaperAndStopsTheFlip() {
        val background = node(name = "paper", type = NodeType.RECT, fill = "#FFFFFF", x = 0f, y = 0f, width = 200f, height = 100f)
        val red = node(name = "red", fill = "#FF0000", x = 20f, y = 20f, width = 50f, height = 50f)
        assertTrue(InkOnDark.bringsPaper(listOf(background, red)))
        val kept = InkOnDark.flipImportedNodes(listOf(background, red), true)
        assertEquals("#FF0000", kept[1].fill.solidHex)

        // Transparent background does not count as paper.
        val clear = node(name = "clear", type = NodeType.RECT, fill = "transparent", x = 0f, y = 0f, width = 200f, height = 100f)
        assertFalse(InkOnDark.bringsPaper(listOf(clear, red)))
        val flipped = InkOnDark.flipImportedNodes(listOf(clear, red), true)
        assertEquals("#00ffff", flipped[1].fill.solidHex)

        // A placed image covering the area counts as paper; the image itself keeps its pixels.
        val coverImage = node(name = "img", type = NodeType.IMAGE, fill = "transparent", x = 0f, y = 0f, width = 200f, height = 100f)
        val withImage = InkOnDark.flipImportedNodes(listOf(coverImage, red), true)
        assertEquals("#FF0000", withImage[1].fill.solidHex)
        assertEquals("transparent", withImage[0].fill.solidHex)
    }
}
