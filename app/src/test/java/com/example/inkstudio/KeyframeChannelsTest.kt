package com.example.inkstudio

import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.engine.KeyframeChannels
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyframeChannelsTest {

    private val tokens = DesignTokens(
        name = "Ink",
        primaryHex = "#EB631B",
        accentHex = "#2563EB",
        surfaceHex = "#F4EFE6",
        inkHex = "#18181B",
        mutedHex = "#71717A",
        radius = 12f,
        spacing = 8f
    )

    private fun nodeWithTracks() = SceneNode(
        id = "n1",
        name = "n1",
        type = NodeType.RECT,
        x = 0f,
        y = 0f,
        width = 100f,
        height = 100f,
        keyframes = mapOf(
            KeyframeProperty.X to listOf(
                Keyframe("kx1", 0L, 0f),
                Keyframe("kx2", 1000L, 0f)
            ),
            KeyframeProperty.Y to listOf(
                Keyframe("ky1", 500L, 80f),
                Keyframe("ky2", 0L, 20f)
            )
        )
    )

    @Test
    fun defaultChannelsAreDroppedAndLiveChannelsStay() {
        val channels = KeyframeChannels.fromNode(nodeWithTracks())
        assertEquals(setOf(KeyframeProperty.Y), channels.nonDefaultChannels().keys)
        assertEquals(setOf(KeyframeProperty.X, KeyframeProperty.Y), channels.keyframes.keys)
    }

    @Test
    fun keyframeViewIsLazyAndBuiltOnce() {
        val channels = KeyframeChannels.fromNode(nodeWithTracks())
        assertSame(channels.keyframes, channels.keyframes)
    }

    @Test
    fun channelCurveOwnsItsKeysSortedByTime() {
        val channels = KeyframeChannels.fromNode(nodeWithTracks())
        val curve = channels.channel(KeyframeProperty.Y)
        assertNotNull(curve)
        assertEquals(listOf(0L, 500L), curve!!.keys.map { it.timeMs })
        assertEquals(0f, curve.defaultValue, 0.0001f)
    }

    @Test
    fun boardStoreWritesOnlyNonDefaultChannels() {
        val artboard = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)
        val project = ProjectSnapshot(
            nodes = listOf(nodeWithTracks()),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens
        )
        val file = BoardFile(id = "board_1", name = "Board", project = project)
        val decoded = BoardStore.decodeBoard(BoardStore.encodeBoard(file))
        assertNotNull(decoded)
        val savedNode = decoded!!.project.nodes.single()
        assertEquals(setOf(KeyframeProperty.Y), savedNode.keyframes.keys)
        assertEquals(listOf(0L, 500L), savedNode.keyframes[KeyframeProperty.Y]!!.map { it.timeMs })
    }

    @Test
    fun nodeWithOnlyDefaultKeysHasNoSavedChannels() {
        val artboard = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)
        val node = nodeWithTracks().copy(
            keyframes = mapOf(
                KeyframeProperty.X to listOf(Keyframe("kx1", 0L, 0f)),
                KeyframeProperty.OPACITY to listOf(Keyframe("ko1", 0L, 1f))
            )
        )
        val project = ProjectSnapshot(
            nodes = listOf(node),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens
        )
        val decoded = BoardStore.decodeBoard(BoardStore.encodeBoard(BoardFile(id = "board_1", name = "Board", project = project)))
        assertTrue(decoded!!.project.nodes.single().keyframes.isEmpty())
    }
}
