package com.example.inkstudio

import com.example.inkstudio.data.LayerTree
import com.example.inkstudio.engine.imports.ImportGrouping
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportGroupingTest {

    private fun node(id: String, groupId: String? = null) = SceneNode(
        id = id,
        name = id,
        type = NodeType.PATH,
        x = 0f,
        y = 0f,
        width = 20f,
        height = 20f,
        artboardId = "a",
        groupId = groupId
    )

    @Test
    fun importedLayersGoIntoOneGroupNamedAfterTheFile() {
        val nodes = listOf(node("a"), node("b"), node("c"))
        val result = ImportGrouping.wrap(
            nodes = nodes,
            groups = emptyList(),
            nodeIds = setOf("a", "b", "c"),
            groupId = "g",
            groupName = "logo.svg"
        )
        assertEquals("g", result.groupId)
        assertEquals(1, result.groups.size)
        assertEquals("logo.svg", result.groups.single().name)
        assertNull(result.groups.single().parentGroupId)
        assertTrue(result.nodes.all { it.groupId == "g" })

        val rows = LayerTree.build(result.nodes, result.groups)
        assertEquals(listOf("g:g", "n:c", "n:b", "n:a"), rows.map { it.key })
    }

    @Test
    fun psdGroupsStayInsideTheImportGroup() {
        val nodes = listOf(node("a", groupId = "inner"), node("b", groupId = "inner"), node("c"))
        val result = ImportGrouping.wrap(
            nodes = nodes,
            groups = listOf(LayerGroup("inner", "Overlay")),
            nodeIds = setOf("a", "b", "c"),
            groupId = "outer",
            groupName = "poster.psd"
        )
        assertEquals("outer", result.groups.first { it.id == "inner" }.parentGroupId)
        assertEquals("inner", result.nodes.first { it.id == "a" }.groupId)
        assertEquals("outer", result.nodes.first { it.id == "c" }.groupId)

        val rows = LayerTree.build(result.nodes, result.groups)
        assertEquals("g:outer", rows.first().key)
        assertEquals(0, rows.first().depth)
        assertEquals(1, rows.first { it.key == "g:inner" }.depth)
        assertEquals(2, rows.first { it.key == "n:a" }.depth)
    }

    @Test
    fun aSingleLayerIsNotGrouped() {
        val nodes = listOf(node("a"))
        val result = ImportGrouping.wrap(
            nodes = nodes,
            groups = emptyList(),
            nodeIds = setOf("a"),
            groupId = "g",
            groupName = "page.pdf"
        )
        assertNull(result.groupId)
        assertTrue(result.groups.isEmpty())
        assertEquals(nodes, result.nodes)
    }

    @Test
    fun nodesOutsideTheImportAreNotTouched() {
        val nodes = listOf(node("old"), node("new1"), node("new2"))
        val result = ImportGrouping.wrap(
            nodes = nodes,
            groups = emptyList(),
            nodeIds = setOf("new1", "new2"),
            groupId = "g",
            groupName = "figma.json"
        )
        assertNull(result.nodes.first { it.id == "old" }.groupId)
        assertEquals("g", result.nodes.first { it.id == "new1" }.groupId)
        assertEquals("g", result.nodes.first { it.id == "new2" }.groupId)
    }

    @Test
    fun ungroupReleasesTheImportedLayers() {
        val nodes = listOf(node("a"), node("b"))
        val wrapped = ImportGrouping.wrap(
            nodes = nodes,
            groups = emptyList(),
            nodeIds = setOf("a", "b"),
            groupId = "g",
            groupName = "art.svg"
        )
        val result = LayerTree.ungroup(wrapped.nodes, wrapped.groups, listOf("a", "b"), "a")
        assertNotNull(result)
        assertTrue(result!!.groups.isEmpty())
        assertTrue(result.nodes.all { it.groupId == null })
    }

    @Test
    fun ungroupLiftsThePsdGroupOutOfTheImportGroup() {
        val nodes = listOf(node("a", groupId = "inner"), node("b", groupId = "inner"), node("c"))
        val wrapped = ImportGrouping.wrap(
            nodes = nodes,
            groups = listOf(LayerGroup("inner", "Overlay")),
            nodeIds = setOf("a", "b", "c"),
            groupId = "outer",
            groupName = "poster.psd"
        )
        val result = LayerTree.ungroup(wrapped.nodes, wrapped.groups, listOf("a", "b", "c"), "a")!!
        assertTrue(result.groups.none { it.id == "outer" })
        assertNull(result.groups.first { it.id == "inner" }.parentGroupId)
        assertEquals("inner", result.nodes.first { it.id == "a" }.groupId)
        assertNull(result.nodes.first { it.id == "c" }.groupId)
    }
}
