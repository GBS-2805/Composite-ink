package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.FlowFrame
import com.example.inkstudio.data.TextFlow
import com.example.inkstudio.data.TextFlowCache
import com.example.inkstudio.data.TextWrap
import com.example.inkstudio.data.WrapObstacle
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/** Phase G4: text wrap around shapes: box, shape outline, offset, cache invalidation, undo. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class WrapG4Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val prose = "alpha beta gamma delta epsilon zeta eta theta iota kappa lambda mu nu xi omicron pi rho sigma tau upsilon phi chi psi omega"

    private fun readyVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60))
            val s = vm.uiState.value
            if (s.canvasWidthDp > 0f && s.catalogueItems.isNotEmpty() && s.activeBoardId.isNotBlank()) return vm
            Thread.sleep(30)
        }
        throw AssertionError("ViewModel did not load in time")
    }

    private fun idle(vm: StudioViewModel, ms: Long = 300) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    private fun frame(id: String, x: Float, y: Float, story: String, page: String, w: Float = 300f, h: Float = 120f) =
        SceneNode(
            id = id, name = "Text frame", type = NodeType.TEXT, x = x, y = y, width = w, height = h,
            text = null, fontSize = 20f, storyId = story, artboardId = page
        )

    private fun shape(
        id: String, type: NodeType, x: Float, y: Float, w: Float, h: Float,
        wrap: String = "none", offset: Float = 0f, page: String
    ) = SceneNode(
        id = id, name = "Shape", type = type, x = x, y = y, width = w, height = h,
        artboardId = page, wrapMode = wrap, wrapOffset = offset
    )

    @Test
    fun boxWrapMovesLinesOutOfTheShapeAndTheOffsetWidensTheGap() {
        val story = TextStory("s1", prose)
        val f = FlowFrame("f1", 0f, 0f, 300f, 120f, fontSize = 20f, lineHeightMultiplier = 1.25f)
        val plain = TextFlow.flow(story, listOf(f)).slices.getValue("f1")
        assertTrue("no obstacles, no per-line offsets", plain.lineLefts.isEmpty())
        assertTrue(plain.lineWidths.isEmpty())

        val box = WrapObstacle("rect1", "box", 0f, 0f, 150f, 40f)
        val wrapped = TextFlow.flow(story, listOf(f.copy(obstacles = listOf(box)))).slices.getValue("f1")
        // Bands 0..25 and 25..50 are beside the 40 px box: the gap is on the right.
        assertEquals(150f, wrapped.lineLefts[0], 0.01f)
        assertEquals(150f, wrapped.lineWidths[0], 0.01f)
        assertEquals(150f, wrapped.lineLefts[1], 0.01f)
        // Band 50..75 is below the box: the full width is back.
        assertEquals(0f, wrapped.lineLefts[2], 0.01f)
        assertEquals(300f, wrapped.lineWidths[2], 0.01f)
        // The narrower line holds fewer characters than the plain line.
        assertTrue(wrapped.lines[0].length < plain.lines[0].length)

        // Offset 16 px: the gap starts 16 px further right and is 16 px narrower; band 50..75 is now beside the shape too (40 + 16 = 56 > 50).
        val off = WrapObstacle("rect1", "box", 0f, 0f, 150f, 40f, offset = 16f)
        val wide = TextFlow.flow(story, listOf(f.copy(obstacles = listOf(off)))).slices.getValue("f1")
        assertEquals(166f, wide.lineLefts[0], 0.01f)
        assertEquals(134f, wide.lineWidths[0], 0.01f)
        assertEquals(166f, wide.lineLefts[2], 0.01f)

        // A gap too narrow for a line is skipped; the text moves on to the next free band.
        val big = WrapObstacle("rect2", "box", 0f, 0f, 292f, 40f)
        val skipped = TextFlow.flow(story, listOf(f.copy(obstacles = listOf(big)))).slices.getValue("f1")
        assertEquals(2, skipped.lines.size)
        assertEquals(0f, skipped.lineLefts[0], 0.01f)
        assertEquals(300f, skipped.lineWidths[0], 0.01f)
        // A negative offset is treated as zero.
        assertEquals(box.blockedX(0f, 25f), box.copy(offset = -10f).blockedX(0f, 25f))
    }

    @Test
    fun shapeWrapFollowsTheStarAndEllipseOutline() {
        // Star 60x60 at (120,10), tip at the top (y = 10).
        val star = WrapObstacle("star1", "shape", 120f, 10f, 60f, 60f, kind = "star", pointsCount = 5, innerRadius = 0.44f)
        val tip = star.blockedX(10f, 15f)!!
        val mid = star.blockedX(29f, 34f)!!
        assertTrue("the tip blocks a narrow span", (tip.endInclusive - tip.start) < 20f)
        assertTrue("around the widest part the span is close to the box", (mid.endInclusive - mid.start) > 55f)

        // Around box blocks the whole 60 px box even at the tip, so Around shape leaves a wider gap there.
        val box = WrapObstacle("star1", "box", 120f, 10f, 60f, 60f, kind = "star", pointsCount = 5)
        val boxTip = box.blockedX(10f, 15f)!!
        assertEquals(60f, boxTip.endInclusive - boxTip.start, 0.01f)
        val freeShape = TextWrap.freeInterval(0f, 300f, listOf(star), 10f, 15f)!!
        val freeBox = TextWrap.freeInterval(0f, 300f, listOf(box), 10f, 15f)!!
        val gapShape = freeShape.second - freeShape.first
        val gapBox = freeBox.second - freeBox.first
        assertTrue("text hugs the star tip closer than the box", gapShape > gapBox)

        // The offset is the tolerance: 6 px widens the blocked span 6 px on each side.
        val tipOff = star.copy(offset = 6f).blockedX(10f, 15f)!!
        assertEquals(tip.start - 6f, tipOff.start, 0.01f)
        assertEquals(tip.endInclusive + 6f, tipOff.endInclusive, 0.01f)

        // Ellipse: widest at its centre, narrow at the top, nothing outside its box.
        val ell = WrapObstacle("e1", "shape", 100f, 0f, 100f, 60f, kind = "ellipse")
        val ellMid = ell.blockedX(28f, 32f)!!
        assertEquals(100f, ellMid.endInclusive - ellMid.start, 0.5f)
        val ellTop = ell.blockedX(0f, 4f)!!
        assertTrue((ellTop.endInclusive - ellTop.start) < 50f)
        assertNull(ell.blockedX(70f, 75f))
    }

    @Test
    fun textWrapsAroundAStarInARealFrame() {
        val story = TextStory("s1", prose)
        val f = FlowFrame("f1", 0f, 0f, 300f, 150f, fontSize = 20f, lineHeightMultiplier = 1.25f)
        val star = WrapObstacle("s", "shape", 120f, 10f, 60f, 60f, kind = "star", pointsCount = 5, innerRadius = 0.44f)
        val box = star.copy(mode = "box")
        val byShape = TextFlow.flow(story, listOf(f.copy(obstacles = listOf(star)))).slices.getValue("f1")
        val byBox = TextFlow.flow(story, listOf(f.copy(obstacles = listOf(box)))).slices.getValue("f1")
        val plain = TextFlow.flow(story, listOf(f)).slices.getValue("f1")
        // Band 25..50: around the star the gap is wider than around the box.
        assertTrue(byShape.lineWidths[1] > byBox.lineWidths[1])
        // Band 0..25: the line sits beside the star tip, not across it.
        assertTrue(byShape.lineWidths[0] < 300f)
        assertTrue(byShape.lineLefts[1] > 0f || byShape.lineWidths[1] < 300f)
        // Wrapped text needs more lines than the plain frame or fills fewer characters per line.
        assertTrue(byBox.lines.size < plain.lines.size || byBox.lineWidths[1] < 300f)
    }

    @Test
    fun onlyShapesAboveTheFrameOnTheSamePageWrapText() {
        val pageA = "ab-a"
        val pageB = "ab-b"
        val nodes = listOf(
            frame("tf1", 0f, 0f, "st1", pageA),
            shape("star1", NodeType.STAR, 100f, 0f, 60f, 60f, "box", 0f, pageA),
            frame("tf2", 0f, 0f, "st2", pageB),
            shape("star2", NodeType.STAR, 100f, 0f, 60f, 60f, "box", 0f, pageB)
        )
        assertEquals(listOf("star1"), TextFlow.framesOf(nodes).first { it.id == "tf1" }.obstacles.map { it.id })
        assertEquals(listOf("star2"), TextFlow.framesOf(nodes).first { it.id == "tf2" }.obstacles.map { it.id })
        // A shape below the frame (earlier in the list) is behind the text and wraps nothing.
        val below = listOf(
            shape("star1", NodeType.STAR, 100f, 0f, 60f, 60f, "box", 0f, pageA),
            frame("tf1", 0f, 0f, "st1", pageA)
        )
        assertTrue(TextFlow.framesOf(below).first { it.id == "tf1" }.obstacles.isEmpty())
        // Wrap None wraps nothing; a text layer never wraps; a zero-size shape is ignored.
        assertNull(TextWrap.obstacleOf(shape("r", NodeType.RECT, 0f, 0f, 10f, 10f, "none", 0f, pageA)))
        assertNull(TextWrap.obstacleOf(frame("tf9", 0f, 0f, "st9", pageA).copy(wrapMode = "box")))
        assertNull(TextWrap.obstacleOf(shape("z", NodeType.RECT, 0f, 0f, 0f, 0f, "box", 0f, pageA)))
        // An unknown outline family wraps as a box.
        val other = WrapObstacle("p", "shape", 10f, 10f, 40f, 40f, kind = "unknown")
        assertEquals(40f, other.blockedX(20f, 25f)!!.let { it.endInclusive - it.start }, 0.01f)
    }

    @Test
    fun flowCacheRecomputesOnlyTheStoriesThatTheWrapAffects() {
        val pageA = "ab-a"
        val pageB = "ab-b"
        val stories = listOf(TextStory("st1", prose), TextStory("st2", "one two three four five six seven eight nine ten eleven twelve"))
        val base = listOf(
            frame("tf1", 0f, 0f, "st1", pageA),
            shape("star1", NodeType.STAR, 100f, 0f, 60f, 60f, "none", 0f, pageA),
            frame("tf2", 0f, 0f, "st2", pageB)
        )
        val cache = TextFlowCache()
        cache.flows(stories, base)
        assertEquals("two stories laid out once", 2, cache.recomputations)

        // Wrap box on the star: only story 1 (same page, frame behind the star) is laid out again.
        val boxed = base.map { if (it.id == "star1") it.copy(wrapMode = "box") else it }
        cache.flows(stories, boxed)
        assertEquals(3, cache.recomputations)
        // Same nodes again: nothing recomputed.
        cache.flows(stories, boxed)
        assertEquals(3, cache.recomputations)
        // Offset change on the star: only story 1 again.
        val offset = boxed.map { if (it.id == "star1") it.copy(wrapOffset = 12f) else it }
        cache.flows(stories, offset)
        assertEquals(4, cache.recomputations)
        // Around shape changes the outline geometry: story 1 is laid out again.
        val shaped = offset.map { if (it.id == "star1") it.copy(wrapMode = "shape") else it }
        cache.flows(stories, shaped)
        assertEquals(5, cache.recomputations)
        // Moving a story 2 frame changes only story 2.
        val moved = shaped.map { if (it.id == "tf2") it.copy(x = 40f) else it }
        cache.flows(stories, moved)
        assertEquals(6, cache.recomputations)
        // Back to Wrap None: story 1 laid out again, and its lines are plain.
        val cleared = moved.map { if (it.id == "star1") it.copy(wrapMode = "none", wrapOffset = 0f) else it }
        val hits = cache.flows(stories, cleared)
        assertEquals(7, cache.recomputations)
        assertTrue(hits.getValue("st1").slices.getValue("tf1").lineLefts.isEmpty())
        // Story 2 was never laid out again because of the star.
        cache.flows(stories, cleared)
        assertEquals(7, cache.recomputations)
        assertTrue(hits.getValue("st2").slices.getValue("tf2").lineWidths.isEmpty())
    }

    @Test
    fun wrapModeIsOneUndoStepAndTheOffsetDragIsLiveAndOneUndoStep() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        vm.addNode(frame("tf1", ab.x + 10f, ab.y + 40f, "st1", ab.id, w = 300f, h = 150f))
        vm.commitTextEdit("tf1", prose)
        // Star drawn after the frame: it sits above the text and wraps it.
        vm.addNode(
            SceneNode(
                id = "star1", name = "Star", type = NodeType.STAR, x = ab.x + 120f, y = ab.y + 40f,
                width = 60f, height = 60f, artboardId = ab.id
            )
        )
        idle(vm)
        assertTrue("no wrap at first", vm.textFlowsNow().getValue("st1").slices.getValue("tf1").lineLefts.isEmpty())
        vm.selectNodes(listOf("star1"))

        // Wrap Around box: one undo step.
        vm.setWrapMode("star1", "box")
        assertEquals("box", vm.uiState.value.nodes.first { it.id == "star1" }.wrapMode)
        assertTrue("text wraps once the star has a wrap mode", vm.textFlowsNow().getValue("st1").slices.getValue("tf1").lineLefts.isNotEmpty())
        vm.undo()
        assertEquals("none", vm.uiState.value.nodes.first { it.id == "star1" }.wrapMode)
        assertTrue("flow is plain again", vm.textFlowsNow().getValue("st1").slices.getValue("tf1").lineLefts.isEmpty())
        vm.redo()
        assertEquals("box", vm.uiState.value.nodes.first { it.id == "star1" }.wrapMode)

        // Wrap Around shape: a second undo step.
        vm.setWrapMode("star1", "shape")
        assertEquals("shape", vm.uiState.value.nodes.first { it.id == "star1" }.wrapMode)

        // Offset drag: the flow follows live while dragging, and the whole drag is one undo step.
        vm.setWrapOffsetLive("star1", 4f)
        vm.setWrapOffsetLive("star1", 10f)
        val at10 = vm.textFlowsNow().getValue("st1").slices.getValue("tf1").lineWidths[0]
        assertEquals(10f, vm.uiState.value.nodes.first { it.id == "star1" }.wrapOffset, 0.01f)
        vm.setWrapOffsetLive("star1", 18f)
        val at18 = vm.textFlowsNow().getValue("st1").slices.getValue("tf1").lineWidths[0]
        assertTrue("flow follows the offset live", at18 < at10)
        vm.endWrapOffsetDrag()
        assertEquals(18f, vm.uiState.value.nodes.first { it.id == "star1" }.wrapOffset, 0.01f)
        // One undo returns the offset and the flow to the value before the drag (0 px).
        vm.undo()
        var s = vm.uiState.value
        assertEquals(0f, s.nodes.first { it.id == "star1" }.wrapOffset, 0.01f)
        assertEquals("shape", s.nodes.first { it.id == "star1" }.wrapMode)
        vm.redo()
        s = vm.uiState.value
        assertEquals(18f, s.nodes.first { it.id == "star1" }.wrapOffset, 0.01f)

        // A drag that does not move the offset pushes no undo step.
        val undosBefore = s.canUndo
        vm.setWrapOffsetLive("star1", 18f)
        vm.endWrapOffsetDrag()
        assertEquals(undosBefore, vm.uiState.value.canUndo)
        vm.setWrapOffsetLive("star1", 999f)
        vm.endWrapOffsetDrag()
        assertEquals("offset is capped at 200 px", 200f, vm.uiState.value.nodes.first { it.id == "star1" }.wrapOffset, 0.01f)

        // Wrapping a text layer or an unknown id does nothing.
        vm.selectNodes(listOf("tf1"))
        vm.setWrapMode("tf1", "box")
        vm.setWrapMode("missing", "box")
        assertEquals("none", vm.uiState.value.nodes.first { it.id == "tf1" }.wrapMode)
    }
}
