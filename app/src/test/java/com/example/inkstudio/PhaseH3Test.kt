package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.engine.SvgExporter
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BooleanOp
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.LayerTarget
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration
import kotlin.math.abs

/** Phase H3 engine tests: group rows (count, empty group, move into), Trim/Divide, SVG corner radii. */
class PhaseH3EngineTest {

    private fun rect(
        id: String, x: Float, y: Float, w: Float, h: Float,
        groupId: String? = null,
        cornerRadius: Float = 0f,
        cornerRadii: List<Float>? = null,
        cornerMode: String = "round"
    ) = SceneNode(
        id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h,
        fill = FillValue("#FF5A1F"), groupId = groupId,
        cornerRadius = cornerRadius, cornerRadii = cornerRadii, cornerMode = cornerMode
    )

    private fun inLoop(pt: Pair<Float, Float>, loop: List<PathAnchor>, node: SceneNode): Boolean {
        val poly = loop.map { (it.x + node.x) to (it.y + node.y) }
        if (poly.size < 3) return false
        var hit = false
        var j = poly.lastIndex
        for (i in poly.indices) {
            val (xi, yi) = poly[i]
            val (xj, yj) = poly[j]
            if (((yi > pt.second) != (yj > pt.second)) &&
                (pt.first < (xj - xi) * (pt.second - yi) / (yj - yi) + xi)
            ) hit = !hit
            j = i
        }
        return hit
    }

    /** World-space point test: outline plus holes, even-odd (same rule the canvas fills with). */
    private fun inside(pt: Pair<Float, Float>, node: SceneNode): Boolean {
        var hit = inLoop(pt, node.anchors.orEmpty(), node)
        node.extraContours.orEmpty().forEach { c -> if (inLoop(pt, c, node)) hit = !hit }
        return hit
    }

    private fun svg(node: SceneNode): String {
        val board = Artboard(id = "ab", name = "Board", width = 400f, height = 400f)
        return SvgExporter.build(board, listOf(node), SvgExporter.Options(artboards = listOf(board)))
    }

    // ---------- item 18: layer group rows ----------

    @Test
    fun groupRowCountIsTheRealChildCountAndFollowsMovesInAndOut() {
        val groups = listOf(LayerGroup(id = "g", name = "Group 1"))
        val nodes = listOf(
            rect("a", 0f, 0f, 10f, 10f, groupId = "g"),
            rect("b", 0f, 0f, 10f, 10f, groupId = "g"),
            rect("c", 0f, 0f, 10f, 10f)
        )
        val rows = LayerTree.build(nodes, groups)
        // Top layer first: loose c sits above the group row; the group row sits above its children.
        assertEquals(listOf("n:c", "g:g", "n:b", "n:a"), rows.map { it.key })
        assertEquals(2, rows.first { it.key == "g:g" }.descendantCount)
        assertEquals(listOf("n:b", "n:a"), rows.filter { it.depth == 1 }.map { it.key })

        // Move b out to the top level: the count drops to 1, a stays inside.
        val out = LayerTree.moveIntoGroup(nodes, "b", null)
        val rowsOut = LayerTree.build(out, groups)
        assertEquals(1, rowsOut.first { it.key == "g:g" }.descendantCount)
        assertEquals(listOf("n:a"), rowsOut.filter { it.depth == 1 }.map { it.key })
        assertNull(out.first { it.id == "b" }.groupId)

        // Move c in: the count goes up to 2.
        val inside = LayerTree.moveIntoGroup(out, "c", "g")
        val rowsIn = LayerTree.build(inside, groups)
        assertEquals(2, rowsIn.first { it.key == "g:g" }.descendantCount)
        assertEquals(listOf("n:c", "n:a"), rowsIn.filter { it.depth == 1 }.map { it.key })
    }

    @Test
    fun emptyGroupKeepsItsRowWithZeroCount() {
        val groups = listOf(LayerGroup(id = "g", name = "Group 1"))
        val nodes = listOf(rect("a", 0f, 0f, 10f, 10f))
        val rows = LayerTree.build(nodes, groups)
        assertEquals(listOf("n:a", "g:g"), rows.map { it.key })
        assertEquals(0, rows.first { it.key == "g:g" }.descendantCount)
        // After a layer is dropped in, the row count updates and the child sits under the group.
        val moved = LayerTree.moveIntoGroup(nodes, "a", "g")
        val rowsMoved = LayerTree.build(moved, groups)
        assertEquals(1, rowsMoved.first { it.key == "g:g" }.descendantCount)
        assertEquals(listOf("g:g", "n:a"), rowsMoved.map { it.key })
    }

    @Test
    fun moveIntoGroupIsANoOpWhenAlreadyInsideOrMissing() {
        val nodes = listOf(rect("a", 0f, 0f, 10f, 10f, groupId = "g"))
        assertTrue(LayerTree.moveIntoGroup(nodes, "a", "g") === nodes)
        assertTrue(LayerTree.moveIntoGroup(nodes, "nope", "g") === nodes)
    }

    // ---------- item 19: Trim and Divide ----------

    @Test
    fun trimRemovesTheOverlapAndKeepsTwoEditablePaths() {
        val a = rect("a", 0f, 0f, 100f, 100f)
        val b = rect("b", 50f, 50f, 100f, 100f)
        val out = VectorMath.performBooleanOpAll(listOf(a, b), BooleanOp.TRIM)
        assertEquals(2, out.size)
        out.forEach { n ->
            assertEquals(NodeType.PATH, n.type)
            assertTrue(n.closed)
            assertTrue("anchors must stay editable", n.anchorsModified && (n.anchors?.size ?: 0) >= 4)
            assertNull(n.extraContours)
            assertEquals("Trim Path", n.name)
            assertFalse("the overlap 75,75 must be cut out", inside(75f to 75f, n))
        }
        // a minus b keeps all of a's bounds (an L shape); b minus a keeps all of b's bounds.
        assertEquals(listOf(0f, 50f), out.map { it.x }.sorted())
        assertEquals(listOf(0f, 50f), out.map { it.y }.sorted())
        assertTrue(out.any { it.x == 0f && it.width == 100f && it.height == 100f })
        assertTrue(out.any { it.x == 50f && it.width == 100f && it.height == 100f })
        assertTrue("a-only part stays", out.count { inside(10f to 10f, it) } == 1)
        assertTrue("b-only part stays", out.count { inside(140f to 140f, it) } == 1)
    }

    @Test
    fun divideMakesThreeSeparatePiecesWithEditableAnchors() {
        val a = rect("a", 0f, 0f, 100f, 100f)
        val b = rect("b", 50f, 50f, 100f, 100f)
        val out = VectorMath.performBooleanOpAll(listOf(a, b), BooleanOp.DIVIDE)
        assertEquals(3, out.size)
        out.forEach { n ->
            assertEquals(NodeType.PATH, n.type)
            assertTrue(n.closed)
            assertTrue(n.anchorsModified && (n.anchors?.size ?: 0) >= 4)
            assertEquals("Divide Path", n.name)
        }
        // Every point of the union is inside exactly one piece.
        assertEquals(1, out.count { inside(10f to 10f, it) })
        assertEquals(1, out.count { inside(75f to 75f, it) })
        assertEquals(1, out.count { inside(140f to 140f, it) })
        assertEquals(0, out.count { inside(200f to 200f, it) })
        // The overlap piece has the overlap bounds.
        assertTrue(out.any { abs(it.x - 50f) < 0.6f && abs(it.y - 50f) < 0.6f && abs(it.width - 50f) < 0.6f && abs(it.height - 50f) < 0.6f })
    }

    @Test
    fun trimAndDivideOfDisjointShapesKeepBothShapes() {
        val a = rect("a", 0f, 0f, 40f, 40f)
        val b = rect("b", 300f, 300f, 40f, 40f)
        val trim = VectorMath.performBooleanOpAll(listOf(a, b), BooleanOp.TRIM)
        assertEquals(2, trim.size)
        assertEquals(listOf(0f, 300f), trim.map { it.x }.sorted())
        val divide = VectorMath.performBooleanOpAll(listOf(a, b), BooleanOp.DIVIDE)
        assertEquals(2, divide.size)
        assertEquals(listOf(0f, 300f), divide.map { it.x }.sorted())
    }

    @Test
    fun trimOfAShapeInsideAnotherLeavesOnlyTheOuterPartWithAHole() {
        val frame = rect("frame", 0f, 0f, 200f, 200f)
        val hole = rect("hole", 60f, 60f, 80f, 80f)
        val out = VectorMath.performBooleanOpAll(listOf(frame, hole), BooleanOp.TRIM)
        assertEquals("the inner shape is fully trimmed away, the frame keeps its hole", 1, out.size)
        val n = out.single()
        assertEquals(200f, n.width, 1f)
        assertEquals("hole must survive as an extra contour", 1, n.extraContours?.size ?: 0)
        assertTrue(n.evenOddFill)
        assertFalse(inside(100f to 100f, n))
    }

    @Test
    fun onlyClosedShapesCanGoThroughBooleans() {
        assertTrue(VectorMath.supportsBoolean(rect("a", 0f, 0f, 10f, 10f)))
        val ellipse = SceneNode(id = "e", name = "e", type = NodeType.ELLIPSE, x = 0f, y = 0f, width = 20f, height = 20f)
        assertTrue(VectorMath.supportsBoolean(ellipse))
        val line = SceneNode(id = "l", name = "l", type = NodeType.LINE, x = 0f, y = 0f, width = 20f, height = 20f)
        assertFalse(VectorMath.supportsBoolean(line))
        val text = SceneNode(id = "t", name = "t", type = NodeType.TEXT, x = 0f, y = 0f, width = 20f, height = 20f)
        assertFalse(VectorMath.supportsBoolean(text))
        assertTrue(VectorMath.performBooleanOpAll(listOf(rect("a", 0f, 0f, 10f, 10f), line), BooleanOp.TRIM).isEmpty())
    }

    // ---------- item 19: corner radius in SVG ----------

    @Test
    fun svgKeepsRectRxWhenOneRadiusIsUsedForAllCorners() {
        val out = svg(rect("r", 10f, 10f, 100f, 60f, cornerRadius = 12f, cornerRadii = listOf(12f, 12f, 12f, 12f)))
        assertTrue(out.contains("<rect "))
        assertTrue("rx=\"12\"", out.contains("rx=\"12\""))
    }

    @Test
    fun svgExportsPerCornerRadiiAsRealCornerCurves() {
        val out = svg(rect("r", 10f, 10f, 100f, 60f, cornerRadius = 30f, cornerRadii = listOf(4f, 30f, 4f, 30f)))
        assertTrue("per-corner corners need the path form: $out", out.contains("<path d=\"M") && !out.contains("rx=\"30\"") && !out.contains("rx=\"4\""))
        assertTrue("corner curves must be present", out.contains(" C"))
        // The uniform export of the same rect is a plain <rect rx="30">, so the two differ.
        val uniform = svg(rect("r", 10f, 10f, 100f, 60f, cornerRadius = 30f, cornerRadii = listOf(30f, 30f, 30f, 30f)))
        assertTrue(uniform.contains("rx=\"30\""))
        // Swapping the radii must change the curve data: the values are not flattened into one radius.
        val swapped = svg(rect("r", 10f, 10f, 100f, 60f, cornerRadius = 30f, cornerRadii = listOf(30f, 4f, 30f, 4f)))
        assertFalse(out == swapped)
    }

    @Test
    fun svgExportsSmoothModeAsCurvesForARect() {
        val out = svg(rect("r", 0f, 0f, 100f, 60f, cornerRadius = 14f, cornerRadii = listOf(14f, 14f, 14f, 14f), cornerMode = CornerMath.MODE_SMOOTH))
        assertTrue(out.contains("<path d=\"") && out.contains(" C"))
    }

    @Test
    fun svgRoundsClosedPathsWithPerCornerRadii() {
        fun sq(cornerRadius: Float, cornerRadii: List<Float>?) = SceneNode(
            id = "p", name = "p", type = NodeType.PATH, x = 0f, y = 0f, width = 100f, height = 100f,
            closed = true, cornerRadius = cornerRadius, cornerRadii = cornerRadii,
            anchors = listOf(
                PathAnchor("a", 0f, 0f, 0f, 0f, 0f, 0f, AnchorMode.CORNER),
                PathAnchor("b", 100f, 0f, 100f, 0f, 100f, 0f, AnchorMode.CORNER),
                PathAnchor("c", 100f, 100f, 100f, 100f, 100f, 100f, AnchorMode.CORNER),
                PathAnchor("d", 0f, 100f, 0f, 100f, 0f, 100f, AnchorMode.CORNER)
            )
        )
        val sharp = svg(sq(0f, null))
        assertFalse("a sharp square has no curve: $sharp", sharp.contains(" C"))
        val rounded = svg(sq(40f, listOf(10f, 20f, 30f, 40f)))
        assertTrue("per-corner path radii must show as curves: $rounded", rounded.contains(" C"))
        // A single radius on a path still uses the plain Q-corner form; per-corner radii bake real curves.
        val uniform = svg(sq(25f, null))
        assertTrue("one radius uses the Q corner form: $uniform", uniform.contains(" Q "))
        assertFalse("the per-corner path differs from the one-radius path", rounded == uniform)
    }
}

/** Phase H3 ViewModel wiring: group lock/eye/drop, Trim/Divide, one radius for all corners. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhaseH3Test {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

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

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun addShape(vm: StudioViewModel, id: String, x: Float, y: Float, w: Float, h: Float) {
        val page = vm.uiState.value.artboard.id
        vm.addNode(
            SceneNode(
                id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h,
                artboardId = page, fill = FillValue("#FF5A1F")
            ),
            selectNew = false
        )
    }

    private fun node(vm: StudioViewModel, id: String) = vm.uiState.value.nodes.first { it.id == id }

    private fun groupWithTwo(vm: StudioViewModel): LayerGroup {
        addShape(vm, "h3_a", 0f, 0f, 100f, 100f)
        addShape(vm, "h3_b", 50f, 50f, 100f, 100f)
        vm.selectNodes(listOf("h3_a", "h3_b"))
        vm.groupSelected()
        idle()
        return vm.uiState.value.groups.last()
    }

    @Test
    fun groupLockAndEyeApplyToEveryChildInOneUndoStep() {
        val vm = readyVm()
        val group = groupWithTwo(vm)
        assertEquals(2, LayerTree.descendantNodeIds(vm.uiState.value.nodes, vm.uiState.value.groups, group.id).size)
        val row = LayerTree.build(vm.uiState.value.nodes, vm.uiState.value.groups).first { it.key == "g:${group.id}" }
        assertEquals(2, row.descendantCount)

        // Lock the group: every child locks. One undo unlocks all of them.
        vm.toggleLayerLocked(LayerTarget(groupId = group.id))
        assertTrue(node(vm, "h3_a").locked && node(vm, "h3_b").locked)
        vm.undo()
        assertFalse(node(vm, "h3_a").locked || node(vm, "h3_b").locked)

        // Eye on the group row hides every child. One undo shows all of them.
        vm.toggleLayerVisibility(LayerTarget(groupId = group.id))
        assertFalse(node(vm, "h3_a").visible || node(vm, "h3_b").visible)
        vm.undo()
        assertTrue(node(vm, "h3_a").visible && node(vm, "h3_b").visible)
    }

    @Test
    fun dragIntoGroupMovesTheLayerUpdatesTheCountAndIsOneUndoStep() {
        val vm = readyVm()
        val group = groupWithTwo(vm)
        addShape(vm, "h3_c", 200f, 200f, 40f, 40f)
        assertNull(node(vm, "h3_c").groupId)

        vm.moveLayerToGroup("h3_c", group.id)
        assertEquals(group.id, node(vm, "h3_c").groupId)
        var gRow = LayerTree.build(vm.uiState.value.nodes, vm.uiState.value.groups).first { it.key == "g:${group.id}" }
        assertEquals(3, gRow.descendantCount)

        // Dropping it into the same group again is a no-op: the next undo still reverses the first move.
        vm.moveLayerToGroup("h3_c", group.id)
        vm.undo()
        assertNull(node(vm, "h3_c").groupId)
        gRow = LayerTree.build(vm.uiState.value.nodes, vm.uiState.value.groups).first { it.key == "g:${group.id}" }
        assertEquals(2, gRow.descendantCount)

        // A collapsed group opens when a layer is dropped into it.
        vm.toggleGroupCollapsed(group.id)
        assertTrue(vm.uiState.value.groups.first { it.id == group.id }.collapsed)
        vm.moveLayerToGroup("h3_c", group.id)
        assertFalse(vm.uiState.value.groups.first { it.id == group.id }.collapsed)
        assertEquals(group.id, node(vm, "h3_c").groupId)
    }

    @Test
    fun trimMakesTwoPathsAndUndoRestoresBothSourceShapes() {
        val vm = readyVm()
        addShape(vm, "h3_a", 0f, 0f, 100f, 100f)
        addShape(vm, "h3_b", 50f, 50f, 100f, 100f)
        vm.selectNodes(listOf("h3_a", "h3_b"))
        vm.applyBooleanOp(BooleanOp.TRIM)
        idle()
        val trimmed = vm.uiState.value.nodes.filter { it.name == "Trim Path" }
        assertEquals(2, trimmed.size)
        assertTrue(trimmed.all { it.type == NodeType.PATH && it.closed && it.anchorsModified })
        assertNull("source shapes are consumed", vm.uiState.value.nodes.firstOrNull { it.id == "h3_a" })
        assertNull(vm.uiState.value.nodes.firstOrNull { it.id == "h3_b" })
        assertEquals(trimmed.map { it.id }.toSet(), vm.uiState.value.selectedIds.toSet())

        vm.undo()
        idle()
        assertNotNull(vm.uiState.value.nodes.firstOrNull { it.id == "h3_a" })
        assertNotNull(vm.uiState.value.nodes.firstOrNull { it.id == "h3_b" })
        assertTrue(vm.uiState.value.nodes.none { it.name == "Trim Path" })
    }

    @Test
    fun divideMakesThreePathsAndUndoRestoresBothSourceShapes() {
        val vm = readyVm()
        addShape(vm, "h3_a", 0f, 0f, 100f, 100f)
        addShape(vm, "h3_b", 50f, 50f, 100f, 100f)
        vm.selectNodes(listOf("h3_a", "h3_b"))
        vm.applyBooleanOp(BooleanOp.DIVIDE)
        idle()
        val pieces = vm.uiState.value.nodes.filter { it.name == "Divide Path" }
        assertEquals(3, pieces.size)
        assertTrue(pieces.all { it.type == NodeType.PATH && it.closed && it.anchorsModified })
        assertEquals(3, vm.uiState.value.selectedIds.size)
        assertEquals(pieces.map { it.id }.toSet(), vm.uiState.value.selectedIds.toSet())
        vm.undo()
        idle()
        assertTrue(vm.uiState.value.nodes.none { it.name == "Divide Path" })
        assertNotNull(vm.uiState.value.nodes.firstOrNull { it.id == "h3_a" })
    }

    @Test
    fun unionStillMakesOnePathThatKeepsEditableAnchors() {
        val vm = readyVm()
        addShape(vm, "h3_a", 0f, 0f, 100f, 100f)
        addShape(vm, "h3_b", 50f, 50f, 100f, 100f)
        vm.selectNodes(listOf("h3_a", "h3_b"))
        vm.applyBooleanOp(BooleanOp.UNION)
        idle()
        val unions = vm.uiState.value.nodes.filter { it.name == "Union Path" }
        assertEquals(1, unions.size)
        val u = unions.single()
        assertEquals(NodeType.PATH, u.type)
        assertTrue((u.anchors?.size ?: 0) >= 6)
        assertTrue(u.closed && u.anchorsModified)
        assertEquals(listOf(u.id), vm.uiState.value.selectedIds)
    }

    @Test
    fun oneRadiusForAllCornersPlusPerCornerStoredOnTheNode() {
        val vm = readyVm()
        addShape(vm, "h3_r", 0f, 0f, 100f, 60f)
        vm.selectNodes(listOf("h3_r"))
        // Per-corner edit with the link off.
        vm.setCornerLink(false)
        vm.setCornerRadius(0, 8f, true)
        assertEquals(listOf(8f, 0f, 0f, 0f), node(vm, "h3_r").cornerRadii)

        // One radius for all four corners at once, in one undo step.
        vm.setCornerAllCorners(14f, true)
        var n = node(vm, "h3_r")
        assertEquals(listOf(14f, 14f, 14f, 14f), n.cornerRadii)
        assertEquals(14f, n.cornerRadius, 0.001f)
        vm.undo()
        n = node(vm, "h3_r")
        assertEquals(listOf(8f, 0f, 0f, 0f), n.cornerRadii)

        // The all-corners edit clamps to half the short edge; per-corner values still work after it.
        vm.setCornerAllCorners(999f, true)
        n = node(vm, "h3_r")
        val maxR = CornerMath.maxRadius(n.width, n.height)
        assertEquals(listOf(maxR, maxR, maxR, maxR), n.cornerRadii)
        vm.setCornerRadius(2, 5f, true)
        assertEquals(listOf(maxR, maxR, 5f, maxR), node(vm, "h3_r").cornerRadii)
        // cornerRadius follows the largest corner.
        assertEquals(maxR, node(vm, "h3_r").cornerRadius, 0.001f)
    }
}
