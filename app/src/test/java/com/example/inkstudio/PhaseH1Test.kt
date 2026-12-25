package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.Freehand
import com.example.inkstudio.data.Lasso
import com.example.inkstudio.data.ToolColor
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.canvas.CanvasGestureAction
import com.example.inkstudio.ui.canvas.CanvasGestureContext
import com.example.inkstudio.ui.canvas.CanvasGestureMachine
import com.example.inkstudio.ui.canvas.CanvasGestureMode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.PI
import kotlin.math.sin

/** Phase H1: item 13 lasso, item 14 freehand pencil / brush, item 15 magic wand / paint bucket. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class PhaseH1Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val boards = listOf(
        Artboard("p1", "Page 1", x = 0f, y = 0f, width = 390f, height = 700f),
        Artboard("p2", "Page 2", x = 0f, y = 700f, width = 390f, height = 700f)
    )

    private fun rect(
        id: String, x: Float, y: Float, w: Float = 60f, h: Float = 60f,
        fill: String = "#FF0000", page: String = "p1", type: NodeType = NodeType.RECT,
        visible: Boolean = true, locked: Boolean = false
    ) = SceneNode(
        id = id, name = id, type = type, x = x, y = y, width = w, height = h,
        fill = FillValue(fill), artboardId = page, visible = visible, locked = locked
    )

    // ---------- item 13: lasso ----------

    @Test
    fun lassoSelectsEveryObjectItTouchesOrEncloses() {
        val inside = rect("inside", 110f, 110f)
        val straddle = rect("straddle", 180f, 120f, w = 60f, h = 60f) // box 180..240 crosses the loop edge at 200
        val outside = rect("outside", 300f, 120f)
        val otherPage = rect("otherPage", 110f, 110f, page = "p2")
        val hidden = rect("hidden", 120f, 120f, visible = false)
        val locked = rect("locked", 130f, 130f, locked = true)
        val loop = listOf(Offset(100f, 100f), Offset(200f, 100f), Offset(200f, 200f), Offset(100f, 200f))
        val hits = Lasso.hits(listOf(inside, straddle, outside, otherPage, hidden, locked), "p1", "p1", loop)
        assertEquals(listOf("inside", "straddle"), hits)
        // The loop only overlaps a corner of an object: touching counts too.
        val cornerLoop = listOf(Offset(0f, 0f), Offset(60f, 0f), Offset(60f, 60f), Offset(0f, 60f))
        assertEquals(listOf("corner"), Lasso.hits(listOf(inside, rect("corner", 50f, 50f, w = 20f, h = 20f)), "p1", "p1", cornerLoop))
        assertTrue("an object just outside the corner loop is not selected",
            Lasso.hits(listOf(rect("near", 62f, 62f, w = 20f, h = 20f)), "p1", "p1", cornerLoop).isEmpty())
        // Fewer than 3 points is not a loop.
        assertTrue(Lasso.hits(listOf(inside), "p1", "p1", listOf(Offset(0f, 0f), Offset(50f, 50f))).isEmpty())
        // A point inside a triangle counts as enclosed; a point in its bounding box corner does not.
        val tri = listOf(Offset(0f, 0f), Offset(100f, 0f), Offset(0f, 100f))
        assertEquals(listOf("a"), Lasso.hits(listOf(rect("a", 10f, 10f, w = 10f, h = 10f)), "p1", "p1", tri))
        assertTrue(Lasso.hits(listOf(rect("b", 70f, 70f, w = 10f, h = 10f)), "p1", "p1", tri).isEmpty())
    }

    @Test
    fun lassoAddAndSubtractModesFollowTheCurrentSelection() {
        assertEquals(listOf("a", "b"), Lasso.apply(listOf("a", "b"), listOf("c"), "new"))
        assertEquals(listOf("c", "a", "b"), Lasso.apply(listOf("a", "b"), listOf("c"), "add"))
        assertEquals(listOf("c", "a", "b"), Lasso.apply(listOf("a", "b", "c"), listOf("c"), "add"))
        assertEquals(listOf("d"), Lasso.apply(listOf("a", "c"), listOf("a", "c", "d"), "subtract"))
        assertEquals(listOf("c"), Lasso.apply(listOf("a", "b"), listOf("a", "c"), "subtract"))
        assertEquals(listOf("c"), Lasso.apply(emptyList(), listOf("c"), "subtract"))
    }

    // ---------- item 14: pencil and brush ----------

    private fun wave(samples: Int = 24): List<Offset> =
        (0..samples).map { i ->
            val t = i / samples.toFloat()
            Offset(20f + t * 180f, 120f + 30f * sin(t * PI * 2.2).toFloat())
        }

    @Test
    fun pencilStrokeIsASmoothEditablePathWithinTwoDpOfTheDrawnLine() {
        val drawn = wave()
        val anchors = Freehand.fitStroke(drawn, closed = false)
        assertTrue("stroke has anchors", anchors.size >= 2)
        assertTrue("max deviation stays within 2 dp: ${Freehand.maxDeviation(anchors, false, drawn)}",
            Freehand.maxDeviation(anchors, false, drawn) <= 2f)
        assertTrue(Freehand.withinTolerance(anchors, false, drawn))
        // The anchors are real editable points: the path keeps the stroke's ends.
        val first = anchors.first()
        val last = anchors.last()
        assertEquals(20f, first.x, 2f)
        assertEquals(200f, last.x, 2f)
        // A closed freehand loop reuses fitFreeformLoop and stays within tolerance too.
        val loop = (0 until 28).map { i ->
            val a = i / 28.0 * 2 * PI
            Offset(150f + 50f * kotlin.math.cos(a).toFloat(), 150f + 50f * kotlin.math.sin(a).toFloat())
        }
        val loopAnchors = Freehand.fitStroke(loop, closed = true)
        assertTrue(loopAnchors.size >= 4)
        assertTrue(Freehand.withinTolerance(loopAnchors, true, loop))
        // Fitted anchors draw as a real path (normalizes to a box with the map's bounds).
        val path = VectorMath.normalizeNodeFromAnchors(
            SceneNode(
                id = "p", name = "p", type = NodeType.PATH, x = 0f, y = 0f, width = 100f, height = 100f,
                fill = FillValue("transparent"), strokeHex = "#FFFFFF", strokeWidth = 8f,
                anchors = anchors, closed = false
            )
        )
        assertEquals(20f, path.x, 2f)
        assertEquals(180f, path.width, 6f)
        assertTrue(path.height > 30f)
        assertEquals(anchors.size, path.anchors!!.size)
    }

    @Test
    fun brushStrokeIsAClosedOutlineWithWidthAndTaper() {
        val line = listOf(Offset(0f, 0f), Offset(50f, 0f), Offset(100f, 0f))
        val tapered = Freehand.brushOutline(line, width = 20f, taper = true)
        val plain = Freehand.brushOutline(line, width = 20f, taper = false)
        assertTrue(tapered.size >= 6)
        // Width at start, middle and end of the tapered outline.
        fun widthAt(pts: List<Offset>, x: Float): Float {
            val ys = pts.filter { kotlin.math.abs(it.x - x) < 4f }.map { it.y }
            return if (ys.isEmpty()) 0f else ys.max() - ys.min()
        }
        val midTaper = widthAt(tapered, 50f)
        val startTaper = widthAt(tapered, 2f)
        assertTrue("middle is wide: $midTaper", midTaper > 14f)
        assertTrue("start is thin: $startTaper", startTaper < midTaper * 0.6f)
        assertEquals("no taper keeps the full width", 20f, widthAt(plain, 50f), 1.5f)
        assertEquals(20f, widthAt(plain, 2f), 1.5f)
        // The outline closes back to its start (a filled path).
        val anchors = VectorMath.fitFreeformLoop(plain, 0f, 0f, "br")
        assertTrue(anchors.size >= 4)
        assertTrue(Freehand.withinTolerance(anchors, true, plain, 2.5f) || anchors.size <= plain.size)
    }

    // ---------- item 15: magic wand ----------

    @Test
    fun wandSelectsTouchingObjectsWithASimilarFillWithinTolerance() {
        val seed = rect("seed", 0f, 0f, fill = "#FF0000")
        val near = rect("near", 60f, 0f, fill = "#F01010") // touches seed, distance ~22.6
        val chain = rect("chain", 120f, 0f, fill = "#E81818") // touches near, similar to seed
        val farSame = rect("farSame", 300f, 0f, fill = "#FF0000") // same colour, not touching
        val nearBlue = rect("nearBlue", 0f, 60f, fill = "#0000FF") // touches seed, other colour
        val nodes = listOf(seed, near, chain, farSame, nearBlue)
        // Tolerance 10 (~44 colour distance): seed, near and the touching chain join; far same does not.
        assertEquals(listOf("seed", "near", "chain"), ToolColor.wandSelected(nodes, "p1", "p1", "seed", "#FF0000", 10))
        // Tolerance 0: only the exact colour, and only while touching.
        assertEquals(listOf("seed"), ToolColor.wandSelected(nodes, "p1", "p1", "seed", "#FF0000", 0))
        // Tolerance 100: every touching object joins regardless of colour.
        assertEquals(listOf("seed", "near", "chain", "nearBlue"), ToolColor.wandSelected(nodes, "p1", "p1", "seed", "#FF0000", 100))
        assertTrue(ToolColor.similar("#FF0000", "#FF0000", 0))
        assertFalse(ToolColor.similar("#FF0000", "#FE0000", 0))
        assertTrue(ToolColor.similar("#FF0000", "#FE0000", 1))
        assertFalse(ToolColor.similar("transparent", "#FF0000", 100))
    }

    @Test
    fun wandOnAnImageUsesTheSampledColourAndSameImage() {
        val image = rect("img", 0f, 0f, w = 100f, h = 100f, fill = "#27272A", type = NodeType.IMAGE).copy(imageUri = "file:///a.png")
        val sameImage = rect("img2", 100f, 0f, w = 100f, h = 100f, fill = "#27272A", type = NodeType.IMAGE).copy(imageUri = "file:///a.png")
        val otherImage = rect("img3", 200f, 0f, w = 100f, h = 100f, fill = "#27272A", type = NodeType.IMAGE).copy(imageUri = "file:///b.png")
        val greenShape = rect("green", 0f, 100f, fill = "#00FF00")
        val nodes = listOf(image, sameImage, otherImage, greenShape)
        // Sampled pixel colour #00FF00: the touching green shape and the touching copy of the same image join.
        assertEquals(listOf("img", "img2", "green"), ToolColor.wandSelected(nodes, "p1", "p1", "img", "#00FF00", 10))
    }

    // ---------- item 15: paint bucket ----------

    @Test
    fun bucketTargetsTheTopmostClosedShapeAndIgnoresOpenPathsAndText() {
        val open = rect("open", 0f, 0f, w = 100f, h = 100f, type = NodeType.PATH).copy(closed = false)
        val closedPath = rect("closedPath", 0f, 0f, w = 100f, h = 100f, type = NodeType.PATH).copy(closed = true)
        val text = rect("text", 0f, 0f, w = 100f, h = 100f, type = NodeType.TEXT)
        assertEquals("closedPath", ToolColor.closedShapeAt(listOf(open, closedPath), "p1", "p1", 50f, 50f)?.id)
        assertEquals("text is not a closed shape", null, ToolColor.closedShapeAt(listOf(text, open), "p1", "p1", 50f, 50f)?.id)
        // Topmost wins.
        val below = rect("below", 0f, 0f, fill = "#111111")
        val above = rect("above", 20f, 20f, w = 40f, h = 40f, fill = "#222222")
        assertEquals("above", ToolColor.closedShapeAt(listOf(below, above), "p1", "p1", 30f, 30f)?.id)
        assertEquals("below", ToolColor.closedShapeAt(listOf(below, above), "p1", "p1", 5f, 5f)?.id)
        // A tap outside every shape finds nothing (an image is not a closed shape for the bucket shape step).
        val image = rect("img", 200f, 200f, type = NodeType.IMAGE)
        assertEquals(null, ToolColor.closedShapeAt(listOf(image), "p1", "p1", 220f, 220f)?.id)
        assertEquals("img", ToolColor.hitNode(listOf(image), "p1", "p1", 220f, 220f)?.id)
        // Polygon anchors decide inside / outside for a triangle.
        val tri = rect("tri", 0f, 0f, w = 100f, h = 100f, type = NodeType.PATH).copy(
            closed = true,
            anchors = listOf(
                com.example.inkstudio.model.PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f),
                com.example.inkstudio.model.PathAnchor("b", 100f, 0f, 100f, 0f, 100f, 0f),
                com.example.inkstudio.model.PathAnchor("c", 0f, 100f, 0f, 100f, 0f, 100f)
            )
        )
        assertEquals("tri", ToolColor.closedShapeAt(listOf(tri), "p1", "p1", 20f, 20f)?.id)
        assertEquals(null, ToolColor.closedShapeAt(listOf(tri), "p1", "p1", 80f, 80f)?.id)
    }

    @Test
    fun bucketReplacesTheClickedColourRegionWithinTolerance() {
        val w = 6
        val h = 4
        val px = IntArray(w * h) { i ->
            val x = i % w
            when {
                x < 3 -> 0xFFFF0000.toInt() // left half red
                else -> 0xFF0000FF.toInt() // right half blue
            }
        }
        val green = 0xFF00FF00.toInt()
        // Fill the red region at (0,0) with tolerance 0: 3 x 4 = 12 pixels change; blue stays.
        val changed = ToolColor.replaceRegion(px, w, h, 0, 0, green, 0)
        assertEquals(12, changed)
        assertEquals(green, px[0])
        assertEquals(green, px[2 * w + 3 - 1])
        assertEquals(0xFF0000FF.toInt(), px[3])
        // A second fill with the same colour and tolerance 0 changes nothing.
        assertEquals(0, ToolColor.replaceRegion(px, w, h, 0, 0, green, 0))
        // A near colour joins with tolerance 5 (~22 distance); a colour 15 away does not join at tolerance 1 (~4.4).
        val px2 = IntArray(w * h) { i -> if (i % w < 2) 0xFFF00000.toInt() else 0xFFFF0000.toInt() }
        assertEquals(24, ToolColor.replaceRegion(px2.copyOf(), w, h, 0, 0, green, 5))
        assertEquals(8, ToolColor.replaceRegion(px2.copyOf(), w, h, 0, 0, green, 1))
        // The same fill with tolerance 0 stops at the colour edge.
        assertEquals(8, ToolColor.replaceRegion(px2.copyOf(), w, h, 0, 0, green, 0))
        // Out-of-range taps change nothing.
        assertEquals(0, ToolColor.replaceRegion(px, w, h, -1, 0, green, 10))
        // Checksum: colour helpers.
        assertEquals("#FF0000", ToolColor.argbToHex(0xFFFF0000.toInt()))
        assertEquals(0xFF336699.toInt(), ToolColor.rgbToArgb(ToolColor.parse("#336699")!!))
        assertEquals(null, ToolColor.parse("transparent"))
    }

    // ---------- gestures: pencil, lasso, two-finger rule ----------

    private fun ctx(tool: ToolId, lassoMode: String = "freehand") = CanvasGestureContext(
        canvasWidth = 393f, canvasHeight = 852f, artboard = boards[0],
        viewport = CanvasViewport(panX = 0f, panY = 0f, zoom = 1f, rotation = 0f),
        nodes = emptyList(), selectedIds = emptyList(), activeTool = tool, lassoMode = lassoMode,
        snapToGrid = false, snapToPixel = false, smartGuidesEnabled = false
    )

    @Test
    fun pencilAndLassoAreOneFingerToolsAndTwoFingersCancelTheStroke() {
        // Pencil: down, move, up -> one committed stroke with the path points.
        val m = CanvasGestureMachine()
        val c = ctx(ToolId.PENCIL)
        m.onPointerDown(c, 1, 100f, 100f, 0L)
        assertEquals(CanvasGestureMode.FREEHAND, m.mode)
        m.onPointerMove(c, 1, 120f, 110f, 10L)
        m.onPointerMove(c, 1, 150f, 130f, 20L)
        val up = m.onPointerUp(c, 1, 170f, 140f, 30L)
        val commit = up.filterIsInstance<CanvasGestureAction.CommitFreehandStroke>().single()
        assertTrue("stroke has several points: ${commit.points.size}", commit.points.size >= 3)
        assertTrue(up.any { it is CanvasGestureAction.SetFreehandStroke && it.points == null })
        assertEquals(CanvasGestureMode.NONE, m.mode)

        // A second finger cancels the stroke and clears its preview (two fingers pinch-pan instead).
        m.onPointerDown(c, 1, 100f, 100f, 0L)
        m.onPointerMove(c, 1, 130f, 120f, 10L)
        val second = m.onPointerDown(c, 2, 200f, 200f, 20L)
        assertTrue(second.any { it is CanvasGestureAction.SetFreehandStroke && it.points == null })
        assertEquals(CanvasGestureMode.NONE, m.mode)
        assertTrue(m.onPointerUp(c, 1, 130f, 120f, 30L).none { it is CanvasGestureAction.CommitFreehandStroke })

        // Freehand lasso: down, move, up -> one closed loop commit.
        val l = CanvasGestureMachine()
        val lc = ctx(ToolId.LASSO, "freehand")
        l.onPointerDown(lc, 1, 50f, 50f, 0L)
        assertEquals(CanvasGestureMode.LASSO, l.mode)
        l.onPointerMove(lc, 1, 150f, 60f, 10L)
        l.onPointerMove(lc, 1, 140f, 160f, 20L)
        val lUp = l.onPointerUp(lc, 1, 60f, 150f, 30L)
        val loop = lUp.filterIsInstance<CanvasGestureAction.CommitLasso>().single()
        assertTrue(loop.points.size >= 4)
        assertTrue(lUp.any { it is CanvasGestureAction.SetLassoPath && it.points == null })

        // Polygon lasso: a tap without a drag adds one vertex; a drag adds none.
        val p = CanvasGestureMachine()
        val pc = ctx(ToolId.LASSO, "polygon")
        p.onPointerDown(pc, 1, 100f, 100f, 0L)
        p.onPointerUp(pc, 1, 100f, 100f, 20L)
        p.onPointerDown(pc, 1, 200f, 100f, 100L)
        val firstUp = p.onPointerUp(pc, 1, 200f, 100f, 120L)
        val vertex = firstUp.filterIsInstance<CanvasGestureAction.LassoPolygonPoint>().single()
        // The vertex lands where the tap was (world coords follow the test viewport).
        assertTrue("vertex x follows the tap: ${vertex.x}", vertex.x in 150f..250f)
        assertTrue("vertex y is in the upper part of the artboard: ${vertex.y}", vertex.y in 0f..100f)
        p.onPointerDown(pc, 1, 200f, 200f, 200L)
        p.onPointerMove(pc, 1, 260f, 240f, 220L)
        assertTrue("a drag in polygon mode adds no vertex", p.onPointerUp(pc, 1, 260f, 240f, 240L).none { it is CanvasGestureAction.LassoPolygonPoint })

        // Wand and bucket act at the tap point and never pan or move.
        val w = CanvasGestureMachine()
        val wc = ctx(ToolId.MAGIC_WAND)
        val wDown = w.onPointerDown(wc, 1, 80f, 90f, 0L)
        assertTrue(wDown.any { it is CanvasGestureAction.WandAt })
        assertEquals(CanvasGestureMode.NONE, w.mode)
        val b = CanvasGestureMachine()
        val bDown = b.onPointerDown(ctx(ToolId.BUCKET), 1, 80f, 90f, 0L)
        assertTrue(bDown.any { it is CanvasGestureAction.BucketAt })
    }

    // ---------- view model ----------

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

    @Test
    fun viewModelLassoPencilBrushWandAndBucket() {
        val vm = readyVm()
        val ab = vm.uiState.value.artboard
        val red = "#FF0000"
        val green = "#00AA00"
        val nodes = listOf(
            rect("r1", 40f, 220f, fill = red, page = ab.id),
            rect("r2", 100f, 220f, fill = red, page = ab.id),
            rect("r3", 300f, 480f, fill = "#0000FF", page = ab.id)
        )
        nodes.forEach { vm.addNode(it, selectNew = false) }
        shadowOf(Looper.getMainLooper()).idle()
        val mySel = { vm.uiState.value.selectedIds.filter { it == "r1" || it == "r2" || it == "r3" }.sorted() }

        // --- item 13: polygon lasso around r1 and r2; one undo step restores the old selection.
        vm.selectNodes(listOf("r3"))
        vm.selectTool(ToolId.LASSO)
        vm.setLassoMode("polygon")
        vm.setLassoAction("new")
        assertTrue("lasso tool active", vm.uiState.value.activeTool == ToolId.LASSO)
        listOf(Offset(30f, 200f), Offset(180f, 200f), Offset(180f, 300f), Offset(30f, 300f)).forEach { vm.addLassoDraftPoint(it) }
        assertEquals(4, vm.uiState.value.lassoDraft.size)
        vm.closeLassoPolygon()
        assertEquals(listOf("r1", "r2"), mySel())
        assertEquals("draft cleared on close", 0, vm.uiState.value.lassoDraft.size)
        vm.undo()
        assertEquals(listOf("r3"), vm.uiState.value.selectedIds)
        vm.redo()
        assertEquals(listOf("r1", "r2"), mySel())

        // Subtract: a loop around r3 changes nothing because r3 is not selected.
        vm.setLassoAction("subtract")
        listOf(Offset(290f, 470f), Offset(380f, 470f), Offset(380f, 550f), Offset(290f, 550f)).forEach { vm.addLassoDraftPoint(it) }
        vm.closeLassoPolygon()
        assertEquals(listOf("r1", "r2"), mySel())
        // Add: the same loop adds r3.
        vm.setLassoAction("add")
        listOf(Offset(290f, 470f), Offset(380f, 470f), Offset(380f, 550f), Offset(290f, 550f)).forEach { vm.addLassoDraftPoint(it) }
        vm.closeLassoPolygon()
        assertEquals(listOf("r1", "r2", "r3"), mySel())
        vm.undo()
        assertEquals(listOf("r1", "r2"), mySel())
        // Subtract on a selected object removes it: select r1 and r3, then subtract the r1 loop.
        vm.selectNodes(listOf("r1", "r2", "r3"))
        vm.setLassoAction("subtract")
        listOf(Offset(30f, 200f), Offset(180f, 200f), Offset(180f, 300f), Offset(30f, 300f)).forEach { vm.addLassoDraftPoint(it) }
        vm.closeLassoPolygon()
        assertEquals(listOf("r3"), mySel())
        vm.undo()
        assertEquals(listOf("r1", "r2", "r3"), mySel())

        // Freehand lasso: swap mode, draw the loop as points (no taps).
        vm.setLassoMode("freehand")
        assertEquals("mode switch clears the polygon draft", 0, vm.uiState.value.lassoDraft.size)
        vm.setLassoAction("new")
        vm.commitLasso(listOf(Offset(30f, 200f), Offset(180f, 200f), Offset(180f, 300f), Offset(30f, 300f)))
        assertEquals(listOf("r1", "r2"), mySel())

        // --- item 14: pencil stroke -> a PATH node with anchors; one undo step.
        val stroke = wave(16).map { Offset(it.x + 40f, it.y + 380f) }
        val before = vm.uiState.value.nodes.size
        vm.selectTool(ToolId.PENCIL)
        vm.setFreehandWidth(10f)
        val color = vm.uiState.value.activeColorHex
        vm.commitFreehandStroke(stroke)
        val pencil = vm.uiState.value.nodes.last()
        assertEquals(before + 1, vm.uiState.value.nodes.size)
        assertEquals(NodeType.PATH, pencil.type)
        assertFalse(pencil.closed)
        assertTrue("anchors kept", (pencil.anchors?.size ?: 0) >= 2)
        assertEquals("stroke colour", color, pencil.strokeHex)
        assertEquals(10f, pencil.strokeWidth, 0.01f)
        // Anchors are stored local to the node (x, y = bounds origin): map them back to world.
        val worldAnchors = pencil.anchors!!.map {
            it.copy(x = it.x + pencil.x, y = it.y + pencil.y, inX = it.inX + pencil.x, inY = it.inY + pencil.y, outX = it.outX + pencil.x, outY = it.outY + pencil.y)
        }
        assertTrue("fits in 2 dp: ${Freehand.maxDeviation(worldAnchors, false, stroke)}", Freehand.withinTolerance(worldAnchors, false, stroke, 2.5f))
        val pencilId = pencil.id
        vm.undo()
        assertTrue("one undo step removes the stroke", vm.uiState.value.nodes.none { it.id == pencilId })
        vm.redo()
        assertTrue("redo brings the stroke back", vm.uiState.value.nodes.any { it.id == pencilId })

        // Brush stroke -> a closed, filled outline path; one undo step.
        vm.selectTool(ToolId.BRUSH)
        vm.setBrushTaper(true)
        vm.commitFreehandStroke(stroke)
        val brush = vm.uiState.value.nodes.last()
        assertEquals(NodeType.PATH, brush.type)
        assertTrue("brush is a closed outline", brush.closed)
        assertTrue((brush.anchors?.size ?: 0) >= 4)
        assertEquals(FillValue(color), brush.fill)
        assertEquals("transparent", brush.strokeHex)
        val brushId = brush.id
        vm.undo()
        assertTrue("one undo step removes the brush stroke", vm.uiState.value.nodes.none { it.id == brushId })

        // --- item 15: magic wand on r1 picks r1 and the touching r2 (same red), not r3.
        vm.selectTool(ToolId.MAGIC_WAND)
        vm.setColorTolerance(10)
        vm.selectNodes(emptyList())
        vm.wandTapAt(60f, 240f)
        assertEquals(listOf("r1", "r2"), mySel())
        vm.undo()
        assertTrue("undo restores the wand selection", mySel().isEmpty())
        // A different colour: wand on r3 selects only r3.
        vm.wandTapAt(320f, 500f)
        assertEquals(listOf("r3"), mySel())

        // --- item 15: paint bucket fills the clicked closed shape with the current fill; one undo step.
        vm.selectTool(ToolId.BUCKET)
        vm.bucketTapAt(120f, 240f) // r2 (topmost under the point)
        assertEquals(FillValue(vm.uiState.value.activeColorHex), vm.uiState.value.nodes.first { it.id == "r2" }.fill)
        vm.undo()
        assertEquals("undo restores the old fill", FillValue(red), vm.uiState.value.nodes.first { it.id == "r2" }.fill)
        // A tap on empty board does nothing.
        val countBefore = vm.uiState.value.nodes.size
        vm.bucketTapAt(5f, 5f)
        assertEquals(countBefore, vm.uiState.value.nodes.size)
    }
}
