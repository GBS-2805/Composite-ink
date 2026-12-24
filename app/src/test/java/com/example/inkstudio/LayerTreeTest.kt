package com.example.inkstudio

import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LayerTreeTest {

    private fun node(id: String, name: String = id, groupId: String? = null) = SceneNode(
        id = id,
        name = name,
        type = NodeType.RECT,
        x = 0f,
        y = 0f,
        width = 20f,
        height = 20f,
        artboardId = "a",
        groupId = groupId
    )

    private fun group(id: String, name: String = id, parent: String? = null, collapsed: Boolean = false) =
        LayerGroup(id = id, name = name, parentGroupId = parent, collapsed = collapsed)

    @Test
    fun buildPutsTheTopLayerFirst() {
        val rows = LayerTree.build(listOf(node("a"), node("b"), node("c")), emptyList())
        assertEquals(listOf("n:c", "n:b", "n:a"), rows.map { it.key })
        assertTrue(rows.all { it.depth == 0 })
    }

    @Test
    fun buildPutsGroupChildrenUnderTheGroup() {
        val nodes = listOf(node("low", groupId = "g"), node("free"), node("top", groupId = "g"))
        val rows = LayerTree.build(nodes, listOf(group("g")))
        assertEquals(listOf("g:g", "n:top", "n:low", "n:free"), rows.map { it.key })
        assertEquals(0, rows[0].depth)
        assertEquals(1, rows[1].depth)
        assertEquals(2, rows[0].descendantCount)
    }

    @Test
    fun collapsedGroupHidesItsChildren() {
        val nodes = listOf(node("a", groupId = "g"), node("b", groupId = "g"))
        val rows = LayerTree.build(nodes, listOf(group("g", collapsed = true)))
        assertEquals(listOf("g:g"), rows.map { it.key })
        assertTrue(rows.single().collapsed)
    }

    @Test
    fun nestedGroupsGetIndentation() {
        val nodes = listOf(node("a", groupId = "inner"), node("b", groupId = "outer"))
        val groups = listOf(group("outer"), group("inner", parent = "outer"))
        val rows = LayerTree.build(nodes, groups)
        assertEquals(0, rows.first { it.key == "g:outer" }.depth)
        assertEquals(1, rows.first { it.key == "g:inner" }.depth)
        assertEquals(2, rows.first { it.key == "n:a" }.depth)
        assertEquals(1, rows.first { it.key == "n:b" }.depth)
    }

    @Test
    fun searchKeepsTheGroupAndItsMatchingChild() {
        val nodes = listOf(node("star", name = "Star", groupId = "g"), node("rect", name = "Rectangle", groupId = "g"))
        val rows = LayerTree.build(nodes, listOf(group("g", collapsed = true)), "star")
        assertEquals(listOf("g:g", "n:star"), rows.map { it.key })
        assertFalse(rows.first().collapsed)
    }

    @Test
    fun reorderMovesADraggedLayerBelowItsTarget() {
        val nodes = listOf(node("a"), node("b"), node("c"))
        val moved = LayerTree.reorder(nodes, "c", "b", placeAfter = false)
        assertEquals(listOf("a", "c", "b"), moved.map { it.id })
    }

    @Test
    fun moveByUsesTheTopFirstVisibleOrder() {
        val nodes = listOf(node("a"), node("b"), node("c"))
        val moved = LayerTree.moveBy(nodes, listOf("c", "b", "a"), "c", 1)
        assertEquals(listOf("a", "c", "b"), moved.map { it.id })
    }

    @Test
    fun groupingAWholeGroupNestsItUnderTheNewGroup() {
        val nodes = listOf(node("a", groupId = "g1"), node("b", groupId = "g1"), node("c"))
        val result = LayerTree.group(
            nodes = nodes,
            groups = listOf(group("g1")),
            selectedIds = listOf("a", "b", "c"),
            activeArtboardId = "a",
            newGroupId = "g2",
            newGroupName = "Group 2"
        )!!
        assertEquals("g2", result.groups.first { it.id == "g1" }.parentGroupId)
        assertEquals("g2", result.nodes.first { it.id == "c" }.groupId)
        assertEquals(setOf("a", "b", "c"), result.selectedNodeIds.toSet())
        assertTrue(result.groups.any { it.id == "g2" && it.name == "Group 2" })
    }

    @Test
    fun ungroupingTheOuterGroupLiftsTheNestedGroup() {
        val nodes = listOf(node("a", groupId = "inner"), node("b", groupId = "inner"))
        val groups = listOf(group("outer"), group("inner", parent = "outer"))
        val result = LayerTree.ungroup(nodes, groups, listOf("a", "b"), "a")!!
        assertNull(result.groups.first { it.id == "inner" }.parentGroupId)
        assertTrue(result.groups.none { it.id == "outer" })
        assertEquals("inner", result.nodes.first { it.id == "a" }.groupId)
    }

    @Test
    fun partlySelectedGroupReleasesOnlyTheSelectedNode() {
        val nodes = listOf(node("a", groupId = "g"), node("b", groupId = "g"))
        val result = LayerTree.ungroup(nodes, listOf(group("g")), listOf("a"), "a")!!
        assertNull(result.nodes.first { it.id == "a" }.groupId)
        assertEquals("g", result.nodes.first { it.id == "b" }.groupId)
        assertTrue(result.groups.any { it.id == "g" })
    }

    @Test
    fun typeTagNamesTheLayerKind() {
        assertEquals("RECT", LayerTree.typeTag(node("a")))
        assertEquals("TEXT", LayerTree.typeTag(node("t").copy(type = NodeType.TEXT)))
        assertEquals("CARD", LayerTree.typeTag(node("c").copy(type = NodeType.CARD)))
        assertEquals("CTA", LayerTree.typeTag(node("b").copy(type = NodeType.COMPONENT)))
        assertEquals("IMAGE", LayerTree.typeTag(node("i").copy(type = NodeType.IMAGE)))
        assertEquals("STAR", LayerTree.typeTag(node("s").copy(type = NodeType.STAR)))
    }

    @Test
    fun duplicatingAWholeGroupCopiesTheGroup() {
        val nodes = listOf(node("a", groupId = "g"), node("b", groupId = "g"))
        val groups = listOf(group("g", name = "logo.svg"))
        var n = 0
        val result = LayerTree.duplicateSelection(
            nodes = nodes,
            groups = groups,
            selectedIds = listOf("a", "b"),
            newNodeId = { "dup${n++}" },
            newGroupId = { "g2" }
        )
        assertEquals(4, result.nodes.size)
        assertEquals(2, result.groups.size)
        val copy = result.groups.first { it.id == "g2" }
        assertEquals("logo.svg Copy", copy.name)
        assertNull(copy.parentGroupId)
        val copies = result.nodes.filter { it.id in result.selectedNodeIds }
        assertEquals(listOf("dup0", "dup1"), result.selectedNodeIds)
        assertTrue(copies.all { it.groupId == "g2" })
        assertTrue(copies.all { it.name.endsWith(" Copy") })
        assertEquals(18f, copies.first().x, 0.01f)
        val original = result.nodes.filter { it.id in listOf("a", "b") }
        assertTrue(original.all { it.groupId == "g" })
    }

    @Test
    fun duplicatingAGroupCopiesNestedGroupsInsideIt() {
        val nodes = listOf(
            node("a", groupId = "inner"),
            node("b", groupId = "outer")
        )
        val groups = listOf(group("outer", name = "Import"), group("inner", name = "Row", parent = "outer"))
        val nodeIds = ArrayDeque(listOf("dupA", "dupB"))
        val groupIds = ArrayDeque(listOf("outerCopy", "innerCopy"))
        val result = LayerTree.duplicateSelection(
            nodes = nodes,
            groups = groups,
            selectedIds = listOf("a", "b"),
            newNodeId = { nodeIds.removeFirst() },
            newGroupId = { groupIds.removeFirst() }
        )
        val outerCopy = result.groups.first { it.id == "outerCopy" }
        assertEquals("Import Copy", outerCopy.name)
        assertNull(outerCopy.parentGroupId)
        // The inner group is copied too and sits inside the copied outer group.
        assertEquals(4, result.groups.size)
        val innerCopy = result.groups.first { it.id == "innerCopy" }
        assertEquals("Row Copy", innerCopy.name)
        assertEquals("outerCopy", innerCopy.parentGroupId)
        val copiedInnerNode = result.nodes.first { it.id == "dupA" }
        assertEquals("innerCopy", copiedInnerNode.groupId)
        val copiedOuterNode = result.nodes.first { it.id == "dupB" }
        assertEquals("outerCopy", copiedOuterNode.groupId)
    }

    @Test
    fun duplicatingLooseLayersDoesNotMakeAGroup() {
        val nodes = listOf(node("a"), node("b"))
        var n = 0
        val result = LayerTree.duplicateSelection(
            nodes = nodes,
            groups = emptyList(),
            selectedIds = listOf("a", "b"),
            newNodeId = { "dup${n++}" },
            newGroupId = { "g" }
        )
        assertTrue(result.groups.isEmpty())
        assertTrue(result.nodes.all { it.groupId == null })
        assertEquals(2, result.selectedNodeIds.size)
    }

    @Test
    fun duplicatingOneLayerOfAGroupLeavesTheCopyLoose() {
        val nodes = listOf(node("a", groupId = "g"), node("b", groupId = "g"))
        var n = 0
        val result = LayerTree.duplicateSelection(
            nodes = nodes,
            groups = listOf(group("g")),
            selectedIds = listOf("a"),
            newNodeId = { "dup${n++}" },
            newGroupId = { "g2" }
        )
        assertEquals(1, result.groups.size)
        assertNull(result.nodes.first { it.id == "dup0" }.groupId)
        assertEquals("g", result.nodes.first { it.id == "b" }.groupId)
    }

    @Test
    fun duplicateGroupNamesStayUnique() {
        val nodes = listOf(node("a", groupId = "g"), node("b", groupId = "g"))
        val groups = listOf(group("g", name = "logo.svg"), group("other", name = "logo.svg Copy"))
        val result = LayerTree.duplicateSelection(
            nodes = nodes,
            groups = groups,
            selectedIds = listOf("a", "b"),
            newNodeId = { "dup" },
            newGroupId = { "g2" }
        )
        assertEquals("logo.svg Copy 2", result.groups.first { it.id == "g2" }.name)
    }

    @Test
    fun pruneGroupsDropsEmptyGroups() {
        val nodes = listOf(node("a"))
        val pruned = LayerTree.pruneGroups(listOf(group("empty"), group("g")), nodes)
        assertTrue(pruned.none { it.id == "empty" })
    }
}
