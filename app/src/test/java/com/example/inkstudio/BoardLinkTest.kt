package com.example.inkstudio

import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Base64

@Serializable
private data class WebBoardPayload(
    val nodes: List<SceneNode>,
    val artboard: Artboard,
    val artboards: List<Artboard>,
    val tokens: DesignTokens,
    val motion: MotionSnapshot
)

class BoardLinkTest {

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

    private fun board(name: String = "Link board") = Artboard(
        id = "ab-link",
        name = name,
        width = 390f,
        height = 700f
    )

    private fun snapshot(): ProjectSnapshot {
        val ab = board()
        val node = SceneNode(
            id = "n1",
            name = "Moving card",
            type = NodeType.RECT,
            x = 10f,
            y = 20f,
            width = 100f,
            height = 80f,
            artboardId = ab.id,
            keyframes = mapOf(
                KeyframeProperty.X to listOf(
                    Keyframe("k0", 0L, 10f),
                    Keyframe("k1", 1200L, 240f)
                )
            )
        )
        return ProjectSnapshot(
            nodes = listOf(node),
            artboards = listOf(ab),
            activeArtboardId = ab.id,
            tokens = tokens,
            motion = MotionSnapshot(
                durationMs = 4200L,
                currentTimeMs = 1200L,
                bpm = 90,
                beatSnap = true,
                cutOnMotion = false,
                loop = false
            )
        )
    }

    @Test
    fun nativeLinkRoundTripsTheBoardInWebPayloadShape() {
        val source = snapshot()
        val link = BoardLink.encode(source)
        val decoded = BoardLink.decode(link)

        assertNotNull(decoded)
        assertEquals("Link board", decoded!!.artboards[0].name)
        assertEquals("n1", decoded.nodes[0].id)
        assertEquals(2, decoded.nodes[0].keyframes[KeyframeProperty.X]!!.size)
        assertEquals(240f, decoded.nodes[0].keyframes[KeyframeProperty.X]!![1].value, 0.001f)
        // The link carries the board only, like web's SharedLink: { artboards, artboard, nodes, tokens }.
        // Motion is not in the payload, so it opens with the defaults.
        assertEquals(2400L, decoded.motion.durationMs)
        assertEquals(0L, decoded.motion.currentTimeMs)
        assertEquals(120, decoded.motion.bpm)
        assertFalse(decoded.motion.beatSnap)
        assertTrue(decoded.motion.loop)
        val encoded = link.substringAfter("board=")
        val padded = encoded + "=".repeat((4 - encoded.length % 4) % 4)
        val text = String(Base64.getUrlDecoder().decode(padded), StandardCharsets.UTF_8)
        assertEquals(listOf("artboards", "artboard", "nodes", "tokens"), Json.parseToJsonElement(text).jsonObject.keys.toList())
    }

    @Test
    fun webShapedHashStillOpens() {
        val json = Json { encodeDefaults = true }
        val payload = WebBoardPayload(
            nodes = emptyList(),
            artboard = board("From web"),
            artboards = listOf(board("From web")),
            tokens = tokens,
            motion = MotionSnapshot(durationMs = 3000L, loop = true)
        )
        val text = json.encodeToString(WebBoardPayload.serializer(), payload)
        val hash = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(StandardCharsets.UTF_8))
        val decoded = BoardLink.decode("https://example.test/studio/#board=$hash")

        assertNotNull(decoded)
        assertEquals("From web", decoded!!.artboards[0].name)
        assertEquals(3000L, decoded.motion.durationMs)
        assertTrue(decoded.motion.loop)
    }

    @Test
    fun invalidLinkReturnsNull() {
        assertNull(BoardLink.decode(null))
        assertNull(BoardLink.decode("https://example.test/studio/"))
        assertNull(BoardLink.decode("https://example.test/studio/#board=not-base64"))
        assertNull(BoardLink.decode("https://example.test/studio/#board=e30")) // {}
    }

    @Test
    fun boardFileRoundTripsWithWebEnvelope() {
        val source = snapshot()
        val text = BoardLink.encodeBoardFile(source, "My board", savedAt = 1234L)
        val root = Json.parseToJsonElement(text).jsonObject
        assertEquals("motion-lab-board", root["format"]?.jsonPrimitive?.content)
        assertEquals("1", root["version"]?.jsonPrimitive?.content)
        assertEquals("My board", root["name"]?.jsonPrimitive?.content)
        assertNotNull(root["board"]?.jsonObject)
        val parsed = BoardLink.decodeBoardFile(text)
        assertNotNull(parsed)
        assertEquals("My board", parsed!!.first)
        assertEquals("n1", parsed.second.nodes[0].id)
        assertEquals(4200L, parsed.second.motion.durationMs)
        assertEquals(1200L, parsed.second.motion.currentTimeMs)
        assertEquals("ab-link", parsed.second.activeArtboardId)
    }

    @Test
    fun boardFileRejectsOtherJson() {
        assertNull(BoardLink.decodeBoardFile(""))
        assertNull(BoardLink.decodeBoardFile("{}"))
        assertNull(BoardLink.decodeBoardFile("""{"format":"something-else","version":1,"board":{}}"""))
        assertNull(BoardLink.decodeBoardFile("""{"format":"motion-lab-board","version":99,"board":{"nodes":[]}}"""))
    }

    @Test
    fun boardFileNameIsSafe() {
        assertEquals("My-board.motionlab.json", BoardLink.boardFileName("My board"))
        assertEquals("board.motionlab.json", BoardLink.boardFileName("  "))
    }
}
