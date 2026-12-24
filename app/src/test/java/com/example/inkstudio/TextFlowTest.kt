package com.example.inkstudio

import com.example.inkstudio.data.FlowFrame
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.data.TextFlowCache
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase G2: text story flow through linked frames, overset detection and the flow cache. */
class TextFlowTest {

    private val story = TextStory(
        "s1",
        "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau upsilon phi chi psi omega"
    )

    // 200 wide, 25 line height, 50 tall: two lines fit. 20 px font, 1.25 line height.
    private fun frame(id: String, x: Float = 0f, y: Float = 0f, w: Float = 200f, h: Float = 50f, next: String? = null) =
        FlowFrame(id = id, x = x, y = y, width = w, height = h, nextFrameId = next, fontSize = 20f, lineHeightMultiplier = 1.25f)

    private fun node(id: String, x: Float, y: Float, w: Float, h: Float, story: String?, next: String? = null, page: String = "ab1", fontSize: Float = 20f) =
        SceneNode(
            id = id, name = "Text frame", type = NodeType.TEXT, x = x, y = y, width = w, height = h,
            text = null, fontSize = fontSize, storyId = story, nextFrameId = next, artboardId = page
        )

    @Test
    fun overflowFlowsIntoTheNextLinkedFrame() {
        val f = TextFlow.flow(story, listOf(frame("A", next = "B"), frame("B", x = 216f)))
        assertEquals(listOf("A", "B"), f.order)
        assertEquals(listOf("alpha beta gamma", "delta epsilon zeta"), f.slices.getValue("A").lines)
        assertEquals(listOf("eta theta iota kappa", "lambda mu nu xi"), f.slices.getValue("B").lines)
        assertEquals(listOf("omicron pi rho sigma", "tau upsilon phi chi", "psi omega"), f.oversetLines)
        assertTrue(f.isOverset)
        assertEquals("the red plus sits on the last frame that holds text", "B", f.oversetFrameId)
        assertEquals(setOf("A", "B"), f.fullFrameIds)
        assertEquals(4, f.placedLines)
    }

    @Test
    fun aStoryThatFitsIsNotOversetAndAFullFrameWithoutRestIsNot() {
        val short = TextStory("s1", "alpha beta")
        val fits = TextFlow.flow(short, listOf(frame("A", next = "B"), frame("B", x = 216f)))
        assertEquals(listOf("alpha beta"), fits.slices.getValue("A").lines)
        assertTrue("the linked frame stays empty", fits.slices.getValue("B").lines.isEmpty())
        assertFalse(fits.isOverset)
        assertNull(fits.oversetFrameId)
        assertTrue(fits.oversetLines.isEmpty())
        // Exactly filling a frame with no rest text: full, not overset.
        val exact = TextFlow.flow(TextStory("s1", "alpha beta gamma delta epsilon zeta"), listOf(frame("A")))
        assertEquals(2, exact.slices.getValue("A").lines.size)
        assertTrue("A" in exact.fullFrameIds)
        assertFalse(exact.isOverset)
        assertNull(exact.oversetFrameId)
    }

    @Test
    fun oversetIsDetectedOnASingleFrame() {
        val f = TextFlow.flow(story, listOf(frame("A")))
        assertEquals(2, f.slices.getValue("A").lines.size)
        assertTrue(f.isOverset)
        assertEquals("A", f.oversetFrameId)
        assertEquals(5, f.oversetLines.size)
        assertEquals("eta theta iota kappa", f.oversetLines.first())
        assertEquals("psi omega", f.oversetLines.last())
        // No frames at all: the whole story is overset and no frame takes the plus.
        val none = TextFlow.flow(story, emptyList())
        assertFalse(none.isOverset)
        assertNull(none.oversetFrameId)
    }

    @Test
    fun emptyStoryHasNoLinesAndNoOverset() {
        val f = TextFlow.flow(TextStory("s1", ""), listOf(frame("A", next = "B"), frame("B", x = 216f)))
        assertTrue(f.slices.getValue("A").lines.isEmpty())
        assertTrue(f.slices.getValue("B").lines.isEmpty())
        assertFalse(f.isOverset)
        assertTrue(f.fullFrameIds.isEmpty())
    }

    @Test
    fun linkFlowsAcrossPages() {
        // Page 2 sits at x = 406 on the board; the link carries the story there.
        val nodes = listOf(
            node("A", x = 32f, y = 80f, w = 200f, h = 50f, story = "s1", next = "B", page = "ab1"),
            node("B", x = 438f, y = 80f, w = 200f, h = 50f, story = "s1", page = "ab2")
        )
        val flows = TextFlow.flowsOf(listOf(story), nodes)
        val f = flows.getValue("s1")
        assertEquals(listOf("A", "B"), f.order)
        assertEquals(2, f.slices.getValue("A").lines.size)
        assertEquals(listOf("eta theta iota kappa", "lambda mu nu xi"), f.slices.getValue("B").lines)
        assertEquals("B", f.oversetFrameId)
        // The chain is by link, not by page: page order A then B here, but the link alone decides.
        val reversed = TextFlow.flow(story, listOf(frame("B", x = 438f, next = "A"), frame("A", x = 32f)))
        assertEquals(listOf("B", "A"), reversed.order)
        assertEquals(listOf("alpha beta gamma", "delta epsilon zeta"), reversed.slices.getValue("B").lines)
    }

    @Test
    fun removingALinkStopsTheFlowAndMakesTheRestOverset() {
        val nodes = listOf(
            node("A", x = 32f, y = 80f, w = 200f, h = 50f, story = "s1", next = "B"),
            node("B", x = 438f, y = 80f, w = 200f, h = 50f, story = "s1", page = "ab2")
        )
        val linked = TextFlow.flowsOf(listOf(story), nodes).getValue("s1")
        assertEquals(4, linked.placedLines)
        val unlinked = TextFlow.flowsOf(listOf(story), nodes.map { if (it.id == "A") it.copy(nextFrameId = null) else it }).getValue("s1")
        assertEquals(listOf("A"), unlinked.order)
        assertTrue("the second frame no longer takes text", unlinked.slices.getValue("B").lines.isEmpty())
        assertEquals(2, unlinked.slices.getValue("A").lines.size)
        assertTrue(unlinked.isOverset)
        assertEquals("the rest is overset on the frame that still holds it", "A", unlinked.oversetFrameId)
        assertEquals(listOf("eta theta iota kappa", "lambda mu nu xi", "omicron pi rho sigma", "tau upsilon phi chi", "psi omega"), unlinked.oversetLines)
    }

    @Test
    fun aDanglingLinkIsIgnoredAndACycleDoesNotLoop() {
        val dangling = TextFlow.flow(story, listOf(frame("A", next = "missing")))
        assertEquals(listOf("A"), dangling.order)
        assertTrue(dangling.isOverset)
        assertEquals("A", dangling.oversetFrameId)
        val cycle = TextFlow.flow(TextStory("s1", "alpha"), listOf(frame("A", next = "B"), frame("B", x = 216f, next = "A")))
        assertEquals(listOf("A", "B"), cycle.order)
        assertEquals(listOf("alpha"), cycle.slices.getValue("A").lines)
    }

    @Test
    fun aLongWordBreaksToTheFrameWidth() {
        val f = TextFlow.flow(TextStory("s1", "abcdefgh"), listOf(frame("A", w = 60f, h = 50f)))
        assertEquals(listOf("abcde", "fgh"), f.slices.getValue("A").lines)
        assertFalse(f.isOverset)
    }

    @Test
    fun aTallFrameTakesMoreLinesAndAThirdFrameTakesTheRest() {
        val many = TextStory("s1", "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen")
        val f = TextFlow.flow(many, listOf(frame("A", h = 25f, next = "B"), frame("B", x = 216f, h = 50f, next = "C"), frame("C", x = 432f, h = 50f)))
        assertEquals(listOf("one two three four"), f.slices.getValue("A").lines)
        assertEquals(listOf("five six seven eight", "nine ten eleven"), f.slices.getValue("B").lines)
        assertEquals(listOf("twelve thirteen", "fourteen fifteen"), f.slices.getValue("C").lines)
        assertFalse(f.isOverset)
        assertEquals(setOf("A", "B", "C"), f.order.toSet())
        // A longer story runs out of frames: the overset plus sits on the third frame.
        val longer = TextFlow.flow(TextStory("s1", many.text + " sixteen seventeen"), listOf(frame("A", h = 25f, next = "B"), frame("B", x = 216f, h = 50f, next = "C"), frame("C", x = 432f, h = 50f)))
        assertTrue(longer.isOverset)
        assertEquals("C", longer.oversetFrameId)
        assertEquals(listOf("sixteen seventeen"), longer.oversetLines)
    }

    @Test
    fun flowCacheRecomputesOnlyWhenStoryBoxOrWrapChanges() {
        val cache = TextFlowCache()
        val nodes = listOf(
            node("A", x = 32f, y = 80f, w = 200f, h = 50f, story = "s1", next = "B"),
            node("B", x = 438f, y = 80f, w = 200f, h = 50f, story = "s1", page = "ab2"),
            SceneNode(id = "blob", name = "Blob", type = NodeType.BLOB, x = 0f, y = 0f, width = 40f, height = 40f, artboardId = "ab1")
        )
        val stories = listOf(story)
        val first = cache.flows(stories, nodes)
        assertEquals(1, cache.recomputations)
        assertSame("the same input gives the cached flow", first.getValue("s1"), cache.flows(stories, nodes).getValue("s1"))
        assertEquals("nothing changed, no recompute", 1, cache.recomputations)
        // An unrelated node changes: no recompute.
        cache.flows(stories, nodes.map { if (it.id == "blob") it.copy(x = 90f) else it })
        assertEquals(1, cache.recomputations)
        // Story text changes.
        cache.flows(listOf(story.copy(text = story.text + " omicron")), nodes)
        assertEquals(2, cache.recomputations)
        // A frame box changes.
        cache.flows(listOf(story.copy(text = story.text + " omicron")), nodes.map { if (it.id == "B") it.copy(width = 120f) else it })
        assertEquals(3, cache.recomputations)
        // A wrap setting changes.
        cache.flows(listOf(story.copy(text = story.text + " omicron")), nodes.map { n -> if (n.id == "B") n.copy(width = 120f, fontSize = 16f) else n })
        assertEquals(4, cache.recomputations)
        // The link changes.
        cache.flows(listOf(story.copy(text = story.text + " omicron")), nodes.map { n ->
            when { n.id == "A" -> n.copy(nextFrameId = null); n.id == "B" -> n.copy(width = 120f, fontSize = 16f); else -> n }
        })
        assertEquals(5, cache.recomputations)
        // Same again: cached.
        val same = nodes.map { n ->
            when { n.id == "A" -> n.copy(nextFrameId = null); n.id == "B" -> n.copy(width = 120f, fontSize = 16f); else -> n }
        }
        cache.flows(listOf(story.copy(text = story.text + " omicron")), same)
        assertEquals(5, cache.recomputations)
    }

    private fun assertSame(message: String, expected: Any?, actual: Any?) {
        assertTrue(message, expected === actual)
    }

    @Test
    fun linkCandidateIsTheFullFrameNextToTheNewFrame() {
        val long = listOf(story)
        val fullNodes = listOf(node("A", x = 32f, y = 80f, w = 200f, h = 50f, story = "s1"))
        val newFrame = node("N", x = 248f, y = 80f, w = 200f, h = 50f, story = "s2")
        assertEquals("A", TextFlow.linkCandidate(TextFlow.frameOf(newFrame)!!, fullNodes + newFrame, long + TextStory("s2", "")))
        val far = newFrame.copy(x = 700f)
        assertNull("too far away", TextFlow.linkCandidate(TextFlow.frameOf(far)!!, fullNodes + far, long + TextStory("s2", "")))
        // A frame with little text is not full.
        val short = listOf(TextStory("s1", "alpha beta"))
        assertNull(TextFlow.linkCandidate(TextFlow.frameOf(newFrame)!!, fullNodes + newFrame, short + TextStory("s2", "")))
        // A full frame that already links to another frame is not offered.
        val linked = listOf(node("A", x = 32f, y = 80f, w = 200f, h = 50f, story = "s1", next = "B"), node("B", x = 32f, y = 200f, w = 200f, h = 50f, story = "s1"))
        assertNull(TextFlow.linkCandidate(TextFlow.frameOf(newFrame)!!, linked + newFrame, long + TextStory("s2", "")))
        // A full frame on the next page, right next to the page edge, is offered too.
        val pageNode = newFrame.copy(x = 406f, y = 80f, artboardId = "ab2")
        assertNull("frames on other pages only count when close", TextFlow.linkCandidate(TextFlow.frameOf(pageNode)!!, fullNodes + pageNode, long + TextStory("s2", "")))
        val pageNodeClose = newFrame.copy(x = 240f, y = 80f, artboardId = "ab2")
        assertEquals("A", TextFlow.linkCandidate(TextFlow.frameOf(pageNodeClose)!!, fullNodes + pageNodeClose, long + TextStory("s2", "")))
    }
}
