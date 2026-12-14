package com.example.inkstudio

import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ProjectStoreTest {

    @Test
    fun projectRoundTripKeepsImageNode() {
        val board = Artboard(id = "board-1", name = "Phone", width = 390f, height = 700f)
        val image = SceneNode(
            id = "img-1",
            name = "Photo Layer",
            type = NodeType.IMAGE,
            x = 10f,
            y = 20f,
            width = 220f,
            height = 170f,
            imageUri = "file:///data/user/0/app/files/images/image-1.png",
            imageFit = "fit",
            artboardId = board.id
        )
        val snapshot = ProjectSnapshot(
            nodes = listOf(image),
            artboards = listOf(board),
            activeArtboardId = board.id,
            tokens = DesignTokens(
                name = "Ink",
                primaryHex = "#EB631B",
                accentHex = "#2563EB",
                surfaceHex = "#F4EFE6",
                inkHex = "#18181B",
                mutedHex = "#71717A",
                radius = 12f,
                spacing = 8f
            ),
            groups = listOf(LayerGroup(id = "g1", name = "Group 1"))
        )

        val decoded = ProjectStore.decode(ProjectStore.encode(snapshot))

        assertNotNull(decoded)
        assertEquals(1, decoded!!.nodes.size)
        assertEquals(NodeType.IMAGE, decoded.nodes[0].type)
        assertEquals("file:///data/user/0/app/files/images/image-1.png", decoded.nodes[0].imageUri)
        assertEquals("fit", decoded.nodes[0].imageFit)
        assertEquals("Group 1", decoded.groups[0].name)
        assertEquals("board-1", decoded.activeArtboardId)
    }
}
