package com.example.inkstudio

import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Job 89: unknown fields of each object survive project and board round trips. */
class ProjectObjectFieldsTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)

    private fun snapshot() = ProjectSnapshot(
        nodes = listOf(
            SceneNode(id = "n1", name = "One", type = NodeType.RECT, x = 0f, y = 0f, width = 20f, height = 20f),
            SceneNode(id = "n2", name = "Two", type = NodeType.ELLIPSE, x = 30f, y = 0f, width = 20f, height = 20f)
        ),
        artboards = listOf(Artboard(id = "ab-1", name = "Board")),
        activeArtboardId = "ab-1",
        tokens = tokens
    )

    @Test
    fun unknownObjectFieldsSurviveProjectDecodeAndEncode() {
        val raw = ProjectStore.encode(snapshot())
        val root = json.parseToJsonElement(raw).jsonObject
        val nodes = root["nodes"]!!.jsonArray
        val injectedNode = buildJsonObject {
            for ((k, v) in nodes[0].jsonObject) put(k, v)
            put("futureNodeField", buildJsonObject {
                put("schema", "object-future")
                put("version", 4)
            })
        }
        val injectedNodes = listOf(injectedNode, nodes[1])
        val injected = buildJsonObject {
            for ((k, v) in root) {
                if (k == "nodes") put(k, kotlinx.serialization.json.JsonArray(injectedNodes)) else put(k, v)
            }
        }

        val decoded = ProjectStore.decode(injected.toString())
        assertNotNull(decoded)
        assertEquals("object-future", decoded!!.nodes[0].extraFields["futureNodeField"]?.jsonObject?.get("schema")?.jsonPrimitive?.content)
        // The second object has no extra field and is not affected.
        assertEquals(emptyMap<String, String>(), decoded.nodes[1].extraFields)

        val encoded = json.parseToJsonElement(ProjectStore.encode(decoded)).jsonObject
        val encodedFirst = encoded["nodes"]!!.jsonArray[0].jsonObject
        assertEquals("object-future", encodedFirst["futureNodeField"]!!.jsonObject["schema"]!!.jsonPrimitive.content)
        assertEquals(4, encodedFirst["futureNodeField"]!!.jsonObject["version"]!!.jsonPrimitive.content.toInt())
        // Known fields are still written by the class.
        assertEquals("One", encodedFirst["name"]!!.jsonPrimitive.content)
    }

    @Test
    fun malformedNodeEntryDoesNotThrowAndReturnsNull() {
        val raw = "{\"id\":\"b\",\"name\":\"B\",\"savedAt\":1,\"project\":{\"nodes\":[42],\"artboards\":[],\"activeArtboardId\":\"\"}}"
        assertNull(BoardStore.decodeBoard(raw))
    }

    @Test
    fun boardRoundTripKeepsUnknownObjectFields() {
        val board = BoardFile(id = "b1", name = "Board", savedAt = 1L, project = snapshot())
        val raw = BoardStore.encodeBoard(board)
        val root = json.parseToJsonElement(raw).jsonObject
        val project = root["project"]!!.jsonObject
        val nodes = project["nodes"]!!.jsonArray
        val injectedNode = buildJsonObject {
            for ((k, v) in nodes[1].jsonObject) put(k, v)
            put("fromNewerApp", "keep")
        }
        val injectedProject = buildJsonObject {
            for ((k, v) in project) {
                if (k == "nodes") put(k, kotlinx.serialization.json.JsonArray(listOf(nodes[0], injectedNode))) else put(k, v)
            }
        }
        val injectedBoard = buildJsonObject {
            for ((k, v) in root) {
                if (k == "project") put(k, injectedProject) else put(k, v)
            }
        }

        val decoded = BoardStore.decodeBoard(injectedBoard.toString())
        assertNotNull(decoded)
        assertEquals("keep", decoded!!.project.nodes[1].extraFields["fromNewerApp"]?.jsonPrimitive?.content)
        val reencoded = json.parseToJsonElement(BoardStore.encodeBoard(decoded)).jsonObject
        val reNode = reencoded["project"]!!.jsonObject["nodes"]!!.jsonArray[1].jsonObject
        assertEquals("keep", reNode["fromNewerApp"]!!.jsonPrimitive.content)
    }
}
