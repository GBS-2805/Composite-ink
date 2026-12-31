package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.engine.CommitResult
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.MotionState
import com.example.inkstudio.model.Page
import com.example.inkstudio.model.SceneOutputs
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import com.example.inkstudio.model.ParagraphStyle
import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.LayerState
import com.example.inkstudio.model.GroupStyle
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File

/** The persistent half of the timeline. Playback is never restored as running. */
@Serializable
data class MotionSnapshot(
    val durationMs: Long = 2400L,
    val currentTimeMs: Long = 0L,
    val bpm: Int = 120,
    val beatSnap: Boolean = false,
    val cutOnMotion: Boolean = false,
    val loop: Boolean = true,
    val loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP
) {
    fun toState(): MotionState {
        val effectiveMode = if (!loop && loopMode == PlaybackLoopMode.LOOP) {
            PlaybackLoopMode.ONCE
        } else {
            loopMode
        }
        return MotionState(
            isPlaying = false,
            currentTimeMs = currentTimeMs.coerceIn(0L, durationMs.coerceAtLeast(1L)),
            durationMs = durationMs.coerceAtLeast(1L),
            bpm = bpm,
            beatSnap = beatSnap,
            cutOnMotion = cutOnMotion,
            loop = effectiveMode != PlaybackLoopMode.ONCE,
            loopMode = effectiveMode
        )
    }

    companion object {
        fun from(state: MotionState): MotionSnapshot = MotionSnapshot(
            durationMs = state.durationMs,
            // Do not write the moving playhead on every frame; a paused frame is saved.
            currentTimeMs = if (state.isPlaying) 0L else state.currentTimeMs,
            bpm = state.bpm,
            beatSnap = state.beatSnap,
            cutOnMotion = state.cutOnMotion,
            loop = state.loopMode != PlaybackLoopMode.ONCE,
            loopMode = state.loopMode
        )
    }
}

/** The part of the editor that must survive a cold start. */
@Serializable
data class ProjectSnapshot(
    val nodes: List<SceneNode>,
    val artboards: List<Artboard>,
    val activeArtboardId: String,
    val tokens: DesignTokens,
    val groups: List<LayerGroup> = emptyList(),
    val motion: MotionSnapshot = MotionSnapshot(),
    /** Phase G1: document pages. Old files decode with an empty list and open as one page per artboard. */
    val pages: List<Page> = emptyList(),
    /** Phase G2: text stories held by text frames. Old files decode with an empty list. */
    val stories: List<TextStory> = emptyList(),
    /** Phase G3: named paragraph and character styles. Old files decode with empty lists. */
    val paragraphStyles: List<ParagraphStyle> = emptyList(),
    val characterStyles: List<CharacterStyle> = emptyList(),
    /** Group styles (paragraph + character sets); old files decode with an empty list. */
    val groupStyles: List<GroupStyle> = emptyList(),
    /** Named layer states (visibility and effects); old files decode with an empty list. */
    val layerStates: List<LayerState> = emptyList(),
    /** Render output blocks: main export and preview, stored with the scene. */
    val outputs: SceneOutputs = SceneOutputs(),
    /** Unknown project fields kept from a newer file; written back on save. */
    @Transient val extraFields: Map<String, JsonElement> = emptyMap()
)

object ProjectStore {
    private const val FILE_NAME = "project.json"
    private val knownKeys: Set<String> by lazy {
        ProjectSnapshot.serializer().descriptor.elementNames.toSet()
    }
    private val nodeKnownKeys: Set<String> by lazy {
        SceneNode.serializer().descriptor.elementNames.toSet()
    }
    private val saveLock = Any()
    private var saveSession: SceneSaveSession? = null
    private var nonNodeKey: Any? = null

    fun encode(snapshot: ProjectSnapshot): String {
        val raw = UnknownJson.encode(ProjectSnapshot.serializer(), snapshot, snapshot.extraFields, knownKeys)
        return mergeNodeExtras(raw, snapshot.nodes)
    }

    fun decode(raw: String): ProjectSnapshot? {
        val nodeExtras = nodeExtrasFrom(raw)
        return UnknownJson.decode(ProjectSnapshot.serializer(), raw, knownKeys)?.let { (value, extras) ->
            val nodes = value.nodes.mapIndexed { index, node ->
                val extra = nodeExtras.getOrNull(index).orEmpty()
                if (extra.isEmpty()) node else node.copy(extraFields = extra)
            }
            value.copy(nodes = nodes, extraFields = extras)
        }
    }

    /** Writes unknown per-object fields back into each object in the nodes array. */
    private fun mergeNodeExtras(raw: String, nodes: List<SceneNode>): String {
        if (nodes.none { it.extraFields.isNotEmpty() }) return raw
        return runCatching {
            val root = Json.parseToJsonElement(raw).jsonObject
            val array = root["nodes"] as? JsonArray ?: return raw
            val merged = JsonArray(array.mapIndexed { index, element ->
                val extra = nodes.getOrNull(index)?.extraFields.orEmpty()
                if (extra.isEmpty()) return@mapIndexed element
                val obj = element.jsonObject
                JsonObject(obj + extra.filterKeys { it !in obj && it !in nodeKnownKeys })
            })
            JsonObject(root + ("nodes" to merged)).toString()
        }.getOrDefault(raw)
    }

    /** Unknown fields of each object in the nodes array, in node order. */
    private fun nodeExtrasFrom(raw: String): List<Map<String, JsonElement>> = runCatching {
        val root = Json.parseToJsonElement(raw).jsonObject
        val array = root["nodes"] as? JsonArray ?: return emptyList()
        array.map { element ->
            element.jsonObject.filterKeys { it !in nodeKnownKeys }
        }
    }.getOrDefault(emptyList())

    fun save(context: Context, snapshot: ProjectSnapshot) {
        val file = File(context.filesDir, FILE_NAME)
        if (BoardStore.writeAtomically(file, encode(snapshot))) stageProjectSave(snapshot)
    }

    /** Stages saved node changes as deltas; non-node changes use the whole-document fallback. */
    fun stageProjectSave(snapshot: ProjectSnapshot, wholeDocument: Boolean = false): CommitResult =
        synchronized(saveLock) {
            val session = saveSession ?: SceneSaveSession().also { saveSession = it }
            val key = listOf(
                snapshot.artboards,
                snapshot.activeArtboardId,
                snapshot.tokens,
                snapshot.groups,
                snapshot.motion,
                snapshot.pages,
                snapshot.stories,
                snapshot.paragraphStyles,
                snapshot.characterStyles,
                snapshot.groupStyles,
                snapshot.layerStates,
                snapshot.outputs
            )
            val forceWhole = wholeDocument || nonNodeKey == null || nonNodeKey != key
            nonNodeKey = key
            session.stage(snapshot.nodes, forceWhole)
        }

    fun endProjectInteraction(): Int = synchronized(saveLock) {
        saveSession?.endInteraction() ?: 0
    }

    fun projectSaveSession(): SceneSaveSession? = synchronized(saveLock) { saveSession }

    fun load(context: Context): ProjectSnapshot? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching { decode(file.readText()) }.getOrNull()
    }
}
