package com.example.inkstudio

import com.example.inkstudio.engine.PaintUpdateFlag
import com.example.inkstudio.engine.StyleDrawList
import com.example.inkstudio.engine.StyleKey
import com.example.inkstudio.engine.StyleKind
import com.example.inkstudio.engine.StyleShapeSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StyleDrawListTest {

    private class FakePath(val parts: MutableList<String> = mutableListOf())

    private fun newList() = StyleDrawList<FakePath>(
        createPath = { FakePath() },
        clearPath = { it.parts.clear() },
        appendPath = { into, shape -> into.parts.addAll(shape.parts) }
    )

    private val fill = StyleKey(StyleKind.FILL, "orange")
    private val stroke = StyleKey(StyleKind.STROKE, "ink")

    private fun spec(id: String, style: StyleKey, geometry: Any? = "g-$id", transform: Any? = "t-$id") =
        StyleShapeSpec(id, style, geometry, transform)

    private fun StyleDrawList<FakePath>.renderIds(): List<String> =
        render { spec -> FakePath(mutableListOf(spec.id)) }.flatMap { group -> group.path.parts }

    @Test
    fun shapesAreGroupedByFillOrStrokeStyle() {
        val list = newList()
        list.setFrame(listOf(spec("a", fill), spec("b", stroke), spec("c", fill)))
        assertEquals(listOf("a", "c", "b"), list.renderIds())
        assertEquals(listOf("a", "c"), list.group(fill)!!.shapeIds)
        assertEquals(listOf("b"), list.group(stroke)!!.shapeIds)
        assertEquals(2, list.stats().groups)
    }

    @Test
    fun stylePathIsWrittenOnceThenOnlyWhenItsFlagIsSet() {
        val list = newList()
        val specs = listOf(spec("a", fill), spec("b", stroke), spec("c", fill))
        list.setFrame(specs, mapOf(fill to "orange", stroke to "ink"))
        list.renderIds()
        assertEquals(1, list.styleWrites(fill))
        assertEquals(1, list.styleWrites(stroke))
        assertEquals(1, list.shapePathBuilds(fill, "a"))
        assertFalse(list.group(fill)!!.isFlagged)

        // Unchanged next frame: no path writes and no shape path rebuilds.
        list.setFrame(specs, mapOf(fill to "orange", stroke to "ink"))
        list.renderIds()
        assertEquals(1, list.styleWrites(fill))
        assertEquals(1, list.styleWrites(stroke))
        assertEquals(1, list.shapePathBuilds(fill, "a"))
        assertEquals(3, list.stats().shapePathBuilds)

        // A paint change flags only that style; shape paths stay cached.
        list.setFrame(specs, mapOf(fill to "blue", stroke to "ink"))
        list.renderIds()
        assertEquals(2, list.styleWrites(fill))
        assertEquals(1, list.styleWrites(stroke))
        assertEquals(1, list.shapePathBuilds(fill, "a"))
        assertEquals(1, list.shapePathBuilds(fill, "c"))
        assertEquals(listOf("a", "c"), list.group(fill)!!.path.parts)
    }

    @Test
    fun shapePathRebuildsOnlyWhenTheShapeOrItsStyleTransformChanges() {
        val list = newList()
        val specs = listOf(spec("a", fill), spec("b", stroke), spec("c", fill))
        list.setFrame(specs)
        list.renderIds()
        assertEquals(3, list.stats().shapePathBuilds)

        // Geometry change on one shape: only that shape rebuilds, only its style writes.
        list.setFrame(listOf(spec("a", fill, geometry = "g-a-2"), spec("b", stroke), spec("c", fill)))
        list.renderIds()
        assertEquals(2, list.shapePathBuilds(fill, "a"))
        assertEquals(1, list.shapePathBuilds(fill, "c"))
        assertEquals(1, list.shapePathBuilds(stroke, "b"))
        assertEquals(2, list.styleWrites(fill))
        assertEquals(1, list.styleWrites(stroke))

        // Style transform change on another shape: only that shape rebuilds.
        list.setFrame(
            listOf(spec("a", fill, geometry = "g-a-2"), spec("b", stroke), spec("c", fill, transform = "t-c-2"))
        )
        list.renderIds()
        assertEquals(2, list.shapePathBuilds(fill, "a"))
        assertEquals(2, list.shapePathBuilds(fill, "c"))
        assertEquals(1, list.shapePathBuilds(stroke, "b"))
        assertEquals(3, list.styleWrites(fill))
        assertEquals(1, list.styleWrites(stroke))
    }

    @Test
    fun markStyleFlagsOnlyTheNamedStyle() {
        val list = newList()
        list.setFrame(listOf(spec("a", fill), spec("b", stroke)))
        list.renderIds()
        list.markStyle(stroke, PaintUpdateFlag.STROKE)
        assertTrue(list.group(stroke)!!.isFlagged)
        assertFalse(list.group(fill)!!.isFlagged)
        list.renderIds()
        assertEquals(1, list.styleWrites(fill))
        assertEquals(2, list.styleWrites(stroke))
        assertEquals(1, list.shapePathBuilds(fill, "a"))
        assertEquals(1, list.shapePathBuilds(stroke, "b"))
        assertFalse(list.group(stroke)!!.isFlagged)
    }

    @Test
    fun removedShapesRewriteTheStyleAndDroppedStylesLeaveTheFrame() {
        val list = newList()
        list.setFrame(listOf(spec("a", fill), spec("b", fill), spec("c", stroke)))
        list.renderIds()
        assertNotNull(list.group(stroke))
        assertNull(list.shapePath(stroke, "missing"))

        list.setFrame(listOf(spec("a", fill)))
        list.renderIds()
        assertNull(list.group(stroke))
        assertEquals(2, list.styleWrites(fill))
        assertEquals(1, list.stats().groups)
        assertEquals(listOf("a"), list.group(fill)!!.path.parts)
    }
}
