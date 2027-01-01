package com.example.inkstudio.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.util.Base64

/**
 * A typed object stream for board files. The file starts with a magic line,
 * the board name, the file version and the frame count. Every object record
 * carries a class tag (`@board`, `@project`, `@node`). Old JSON board files are
 * still read by [BoardStore.decodeBoard].
 */
object TypedSceneStream {
    const val MAGIC = "MOTIONLAB-TYPED-STREAM"
    const val STREAM_VERSION = 1
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(file: BoardFile): String {
        // Compact root: no giant string then re-parse; the old path copied the
        // whole board through JSON text twice on every save.
        val root = BoardStore.encodeBoardCompact(file)
        val project = root["project"]?.jsonObject ?: return ""
        val meta = buildJsonObject {
            root.forEach { (key, value) -> if (key != "project") put(key, value) }
        }
        val projectBase = buildJsonObject {
            project.forEach { (key, value) -> if (key != "nodes") put(key, value) }
        }
        val nodes = project["nodes"]?.jsonArray ?: JsonArray(emptyList())
        val name = Base64.getEncoder().encodeToString(file.name.toByteArray(Charsets.UTF_8))
        return buildString {
            append(MAGIC).append(' ').append(STREAM_VERSION).append('\n')
            append("name\t").append(name).append('\n')
            append("version\t").append(file.version).append('\n')
            append("frames\t").append(nodes.size).append('\n')
            append("@board\t").append(meta.toString()).append('\n')
            append("@project\t").append(projectBase.toString()).append('\n')
            for (node in nodes) {
                append("@node\t").append(node.toString()).append('\n')
            }
        }
    }

    fun decode(raw: String): BoardFile? {
        if (!raw.startsWith("$MAGIC ")) return null
        // Parse line by line and keep parsed objects only. The old path collected
        // every line, built one merged JSON tree and stringified it again: three
        // copies of a 7 MB board caused an OutOfMemoryError at startup.
        val lines = raw.lineSequence().filter { it.isNotEmpty() }.iterator()
        if (!lines.hasNext()) return null
        val header = lines.next().split(' ')
        if (header.size != 2 || header[0] != MAGIC || header[1].toIntOrNull() != STREAM_VERSION) return null
        var name = ""
        var version = -1
        var frames = -1
        var boardObj: JsonObject? = null
        var projectObj: JsonObject? = null
        val nodeList = ArrayList<JsonObject>()
        var nodeCount = 0
        while (lines.hasNext()) {
            val line = lines.next()
            val tab = line.indexOf('\t')
            if (tab <= 0) return null
            val key = line.substring(0, tab)
            val value = line.substring(tab + 1)
            when (key) {
                "name" -> name = runCatching {
                    String(Base64.getDecoder().decode(value), Charsets.UTF_8)
                }.getOrNull() ?: return null
                "version" -> version = value.toIntOrNull() ?: return null
                "frames" -> frames = value.toIntOrNull() ?: return null
                "@board" -> {
                    if (boardObj != null) return null
                    boardObj = runCatching { json.parseToJsonElement(value).jsonObject }.getOrNull() ?: return null
                }
                "@project" -> {
                    if (projectObj != null) return null
                    projectObj = runCatching { json.parseToJsonElement(value).jsonObject }.getOrNull() ?: return null
                }
                "@node" -> {
                    val node = runCatching { json.parseToJsonElement(value).jsonObject }.getOrNull() ?: return null
                    nodeCount++
                    if (frames in 0 until nodeCount) return null
                    nodeList.add(node)
                }
                else -> {
                    if (!key.startsWith("@")) return null
                }
            }
        }
        if (version < 0 || frames < 0 || name.isEmpty()) return null
        val board = boardObj ?: return null
        val project = projectObj ?: return null
        if (nodeList.size != frames) return null
        return BoardStore.decodeBoardParts(board, project, JsonArray(nodeList))
    }
}
