package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** The part of the editor that must survive a cold start. */
@Serializable
data class ProjectSnapshot(
    val nodes: List<SceneNode>,
    val artboards: List<Artboard>,
    val activeArtboardId: String,
    val tokens: DesignTokens,
    val groups: List<LayerGroup> = emptyList()
)

object ProjectStore {
    private const val FILE_NAME = "project.json"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(snapshot: ProjectSnapshot): String =
        json.encodeToString(ProjectSnapshot.serializer(), snapshot)

    fun decode(raw: String): ProjectSnapshot? =
        runCatching { json.decodeFromString(ProjectSnapshot.serializer(), raw) }.getOrNull()

    fun save(context: Context, snapshot: ProjectSnapshot) {
        val file = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        runCatching {
            tmp.writeText(encode(snapshot))
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }
    }

    fun load(context: Context): ProjectSnapshot? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching { decode(file.readText()) }.getOrNull()
    }
}
