package com.example.inkstudio

import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.TypedSceneStream
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnknownFieldsTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)

    private fun snapshot() = ProjectSnapshot(
        nodes = listOf(SceneNode(id = "u1", name = "One", type = NodeType.RECT, x = 0f, y = 0f, width = 20f, height = 20f)),
        artboards = listOf(Artboard(id = "ab-1", name = "Board")),
        activeArtboardId = "ab-1",
        tokens = tokens
    )

    @Test
    fun boardAndProjectRoundTripKeepUnknownFieldsIncludingUnknownSchemaObject() {
        val rawBoard = BoardStore.encodeBoard(BoardFile(id = "uf1", name = "Future", savedAt = 1L, project = snapshot()))
        val rawObj = json.parseToJsonElement(rawBoard).jsonObject
        val projectObj = rawObj["project"]!!.jsonObject
        val futureProject = buildJsonObject {
            put("schema", "motion-lab-future")
            put("version", 9)
            put("payload", "keep me")
        }
        val futureBoard = buildJsonObject {
            put("schema", "motion-lab-board-future")
            put("version", 9)
        }
        val injectedProject = buildJsonObject {
            for ((k, v) in projectObj) put(k, v)
            put("futureProjectField", futureProject)
        }
        val injectedBoard = buildJsonObject {
            for ((k, v) in rawObj) {
                if (k == "project") put(k, injectedProject) else put(k, v)
            }
            put("futureBoardField", futureBoard)
        }

        val decoded = BoardStore.decodeBoard(injectedBoard.toString())
        assertNotNull(decoded)
        assertEquals("motion-lab-board-future", decoded!!.extraFields["futureBoardField"]?.jsonObject?.get("schema")?.jsonPrimitive?.content)
        assertEquals("motion-lab-future", decoded.project.extraFields["futureProjectField"]?.jsonObject?.get("schema")?.jsonPrimitive?.content)

        val encoded = json.parseToJsonElement(BoardStore.encodeBoard(decoded)).jsonObject
        assertEquals("keep me", encoded["project"]!!.jsonObject["futureProjectField"]!!.jsonObject["payload"]!!.jsonPrimitive.content)
        assertEquals(9, encoded["futureBoardField"]!!.jsonObject["version"]!!.jsonPrimitive.content.toInt())
        assertEquals("motion-lab-board-future", encoded["futureBoardField"]!!.jsonObject["schema"]!!.jsonPrimitive.content)

        // The typed board stream keeps the same unknown fields.
        val stream = TypedSceneStream.encode(decoded)
        val streamDecoded = BoardStore.decodeBoard(stream)
        assertNotNull(streamDecoded)
        assertEquals("keep me", streamDecoded!!.project.extraFields["futureProjectField"]!!.jsonObject["payload"]!!.jsonPrimitive.content)
    }

    @Test
    fun projectStoreRoundTripKeepsUnknownProjectField() {
        val raw = ProjectStore.encode(snapshot())
        val obj = json.parseToJsonElement(raw).jsonObject
        val injected = buildJsonObject {
            for ((k, v) in obj) put(k, v)
            put("futureProjectField", buildJsonObject {
                put("schema", "future")
                put("version", 3)
                put("flag", true)
            })
        }
        val decoded = ProjectStore.decode(injected.toString())
        assertNotNull(decoded)
        assertTrue(decoded!!.extraFields.containsKey("futureProjectField"))
        val encoded = json.parseToJsonElement(ProjectStore.encode(decoded)).jsonObject
        assertEquals("future", encoded["futureProjectField"]!!.jsonObject["schema"]!!.jsonPrimitive.content)
        assertEquals("true", encoded["futureProjectField"]!!.jsonObject["flag"]!!.jsonPrimitive.content)
    }
}
