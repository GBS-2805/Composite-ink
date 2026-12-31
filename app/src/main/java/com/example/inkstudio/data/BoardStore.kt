package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.engine.CommitResult
import com.example.inkstudio.engine.KeyframeChannels
import com.example.inkstudio.engine.LottieTrackCache
import com.example.inkstudio.model.Artboard
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.descriptors.elementNames
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** One row in the on-device board list. */
@Serializable
data class BoardMeta(
    val id: String,
    val name: String,
    val createdAt: Long = 0L,
    val savedAt: Long = 0L,
    val width: Float = 390f,
    val height: Float = 700f,
    val artboardCount: Int = 1
)

@Serializable
data class BoardIndex(
    val boards: List<BoardMeta> = emptyList(),
    val activeId: String = ""
)

/** A named board file. The name and the whole project are both on disk. */
@Serializable
data class BoardFile(
    val format: String = BoardStore.FORMAT,
    val version: Int = BoardStore.VERSION,
    val id: String,
    val name: String,
    val savedAt: Long = 0L,
    val project: ProjectSnapshot,
    /** Unknown top-level fields kept from a newer file; written back on save. */
    @Transient val extraFields: Map<String, JsonElement> = emptyMap()
)

data class LoadedBoard(val index: BoardIndex, val file: BoardFile)

/**
 * Local board store for the named board list. It keeps one self-contained
 * JSON file per board under files/boards and a small index beside it. The old
 * project.json is migrated once and kept as a backup by the view model.
 */
object BoardStore {
    const val FORMAT = "motion-lab-board"
    /**
     * Version 2 adds the guides layer on artboards. Version 3 adds the logo grid
     * settings. Older files still open with the defaults.
     */
    const val VERSION = 3
    private const val DIR = "boards"
    private const val INDEX = "index.json"

    private data class SaveEntry(
        val session: SceneSaveSession,
        var nonNodeKey: Any? = null
    )

    private val saveSessions = ConcurrentHashMap<String, SaveEntry>()
    private val saveLock = Any()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    /** Compact encoding for the typed stream: default values are not written. */
    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
    }
    private val boardKnownKeys: Set<String> by lazy {
        BoardFile.serializer().descriptor.elementNames.toSet()
    }
    private val projectKnownKeys: Set<String> by lazy {
        com.example.inkstudio.data.ProjectSnapshot.serializer().descriptor.elementNames.toSet()
    }
    private val nodeKnownKeys: Set<String> by lazy {
        com.example.inkstudio.model.SceneNode.serializer().descriptor.elementNames.toSet()
    }

    fun encodeIndex(index: BoardIndex): String =
        json.encodeToString(BoardIndex.serializer(), index)

    fun decodeIndex(raw: String): BoardIndex? =
        runCatching { json.decodeFromString(BoardIndex.serializer(), raw) }.getOrNull()

    fun encodeBoard(file: BoardFile): String = encodeBoardObject(file, json).toString()

    /** Board JSON with defaults omitted, for the typed stream. */
    internal fun encodeBoardCompact(file: BoardFile): JsonObject = encodeBoardObject(file, compactJson)

    private fun encodeBoardObject(file: BoardFile, encoder: Json): JsonObject {
        // Channels that sit at the node defaults are not written to the file.
        val pruned = file.copy(
            project = file.project.copy(nodes = file.project.nodes.map { KeyframeChannels.pruneNode(it) })
        )
        val root = encoder.encodeToJsonElement(BoardFile.serializer(), pruned).jsonObject
        val project = root["project"]?.jsonObject
        return buildJsonObject {
            for ((key, value) in root) {
                if (key == "project" && project != null) {
                    val projectWithNodes = projectWithNodeExtras(project, pruned.project.nodes)
                    val mergedProject = buildJsonObject {
                        for ((pk, pv) in projectWithNodes) put(pk, pv)
                        for ((pk, pv) in pruned.project.extraFields) {
                            if (pk !in projectKnownKeys && pk !in projectWithNodes) put(pk, pv)
                        }
                    }
                    put(key, mergedProject)
                } else {
                    put(key, value)
                }
            }
            for ((key, value) in pruned.extraFields) {
                if (key !in boardKnownKeys && key !in root) put(key, value)
            }
        }
    }

    private fun projectWithNodeExtras(
        project: JsonObject,
        nodes: List<com.example.inkstudio.model.SceneNode>
    ): JsonObject {
        if (nodes.none { it.extraFields.isNotEmpty() }) return project
        val array = project["nodes"] as? JsonArray ?: return project
        val merged = JsonArray(array.mapIndexed { index, element ->
            val extra = nodes.getOrNull(index)?.extraFields.orEmpty()
            if (extra.isEmpty()) return@mapIndexed element
            val obj = element.jsonObject
            JsonObject(obj + extra.filterKeys { it !in obj && it !in nodeKnownKeys })
        })
        return JsonObject(project + ("nodes" to merged))
    }

    fun decodeBoard(raw: String): BoardFile? {
        if (raw.startsWith("${TypedSceneStream.MAGIC} ")) return TypedSceneStream.decode(raw)
        return decodeBoardJson(raw)
    }

    internal fun decodeBoardJson(raw: String): BoardFile? {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        val projectObj = root["project"] as? JsonObject ?: return null
        val nodes = projectObj["nodes"] as? JsonArray ?: return null
        return decodeBoardParts(root, projectObj, nodes)
    }

    /**
     * Builds a board from already parsed JSON objects. No full-size JSON string is
     * made here: the old path copied the whole project three times and ran out of
     * memory on large boards (1,628 nodes) at startup.
     */
    internal fun decodeBoardParts(
        boardObj: JsonObject,
        projectObj: JsonObject,
        nodes: JsonArray
    ): BoardFile? {
        val boardExtras = UnknownJson.extrasOf(boardObj, boardKnownKeys)
        val projectExtras = projectObj.filterKeys { it !in projectKnownKeys && it != "nodes" }
        val nodeExtras = nodes.map { element ->
            (element as? JsonObject)?.let { UnknownJson.extrasOf(it, nodeKnownKeys) }.orEmpty()
        }
        val root = JsonObject(
            boardObj + ("project" to JsonObject(projectObj + ("nodes" to nodes)))
        )
        val decoded = runCatching { json.decodeFromJsonElement(BoardFile.serializer(), root) }.getOrNull()
            ?: return null
        val nodesWithExtras = if (nodeExtras.any { it.isNotEmpty() }) {
            decoded.project.nodes.mapIndexed { index, node ->
                val extra = nodeExtras.getOrNull(index).orEmpty()
                if (extra.isEmpty()) node else node.copy(extraFields = extra)
            }
        } else decoded.project.nodes
        val file = decoded.copy(
            extraFields = boardExtras,
            project = decoded.project.copy(
                nodes = nodesWithExtras,
                extraFields = projectExtras
            )
        )
        return migrate(file).also { migrated ->
            // Precompute keyframe interpolation data and flat arrays once, when parsed.
            migrated.project.nodes.forEach { LottieTrackCache.prepareNode(it) }
        }
    }

    /** Brings older board files up to the current document version. */
    fun migrate(file: BoardFile): BoardFile {
        if (file.version >= VERSION) return file
        val guidesMigrated = file.project.copy(
            artboards = file.project.artboards.map { ab ->
                ab.copy(guides = com.example.inkstudio.engine.touch.GuideRules.migrates(file.version, ab.guides))
            }
        )
        return file.copy(version = VERSION, project = guidesMigrated)
    }

    fun metaOf(file: BoardFile): BoardMeta {
        val active = file.project.artboards.firstOrNull { it.id == file.project.activeArtboardId }
            ?: file.project.artboards.firstOrNull()
        return BoardMeta(
            id = file.id,
            name = file.name,
            createdAt = file.savedAt,
            savedAt = file.savedAt,
            width = active?.width ?: 390f,
            height = active?.height ?: 700f,
            artboardCount = file.project.artboards.size
        )
    }

    fun loadOrCreate(context: Context, fallback: ProjectSnapshot): LoadedBoard {
        val existing = readIndex(context)
        if (existing != null) {
            val available = existing.boards.filter { file(context, it.id).let { f -> f.exists() && f.length() > 0L } }
            val ordered = available.ifEmpty { existing.boards }
            // Prefer the active board, then any other board whose file reads cleanly.
            // A 0 byte or half-written file is skipped, never opened as an empty board.
            // Each file is decoded at most once: the old path read the active board twice.
            val decoded = HashMap<String, BoardFile?>()
            fun readOnce(id: String): BoardFile? = decoded.getOrPut(id) { readBoard(context, id) }
            val preferred = ordered.firstOrNull { it.id == existing.activeId }
            val readOrder = listOfNotNull(preferred) + ordered.filter { it.id != preferred?.id }
            var file: BoardFile? = null
            for (meta in readOrder) {
                file = readOnce(meta.id)
                if (file != null) break
            }
            if (file != null) {
                val cleanBoards = existing.boards.filter { meta ->
                    meta.id == file.id || (meta in available && readOnce(meta.id) != null)
                }
                val cleanIndex = existing.copy(
                    boards = cleanBoards,
                    activeId = file.id
                )
                if (cleanIndex != existing) writeIndex(context, cleanIndex)
                return LoadedBoard(cleanIndex, file)
            }
        }
        // Debug builds only: with no saved data at all, a clean install starts on the
        // app's own UI pages. A saved legacy project.json still migrates as before.
        if (isDebuggable(context) && ProjectStore.load(context) == null) {
            DefaultUiPages.load(context)?.let { return seed(context, it) }
        }
        return migrate(context, fallback)
    }

    private fun isDebuggable(context: Context): Boolean =
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** Saves the default debug file as the first board and returns it as the loaded board. */
    private fun seed(context: Context, template: BoardFile): LoadedBoard {
        val id = "b" + UUID.randomUUID().toString().replace("-", "").take(16)
        val file = template.copy(id = id, savedAt = System.currentTimeMillis())
        writeBoardFile(context, file)
        val index = BoardIndex(boards = listOf(metaOf(file)), activeId = id)
        writeIndex(context, index)
        return LoadedBoard(index, file)
    }

    private fun migrate(context: Context, fallback: ProjectSnapshot): LoadedBoard {
        val seed = ProjectStore.load(context) ?: fallback
        val name = seed.artboards.firstOrNull()?.name?.trim()?.take(60)
            ?.ifBlank { null } ?: "My first board"
        val id = "b" + UUID.randomUUID().toString().replace("-", "").take(16)
        val now = System.currentTimeMillis()
        val file = BoardFile(id = id, name = name, savedAt = now, project = seed)
        saveBoard(context, file)
        val index = BoardIndex(boards = listOf(metaOf(file)), activeId = id)
        writeIndex(context, index)
        return LoadedBoard(index, file)
    }

    fun loadBoard(context: Context, id: String): BoardFile? = readBoard(context, id)

    fun saveBoard(context: Context, file: BoardFile): Boolean {
        val ok = writeBoardFile(context, file)
        if (ok) {
            stageBoardSave(file)
            BoardCloud.onLocalBoardSaved(context, file)
        }
        return ok
    }

    fun saveBoardFromCloud(context: Context, file: BoardFile): Boolean {
        val ok = writeBoardFile(context, file)
        if (ok) stageBoardSave(file, wholeDocument = true)
        return ok
    }

    /**
     * Records the saved node changes as editor deltas and stages them as hot
     * ops. The first save and any change outside the node list use the
     * whole-document fallback. The board file itself is still written whole.
     */
    fun stageBoardSave(file: BoardFile, wholeDocument: Boolean = false): CommitResult = synchronized(saveLock) {
        val entry = saveSessions.getOrPut(file.id) { SaveEntry(SceneSaveSession()) }
        val key = listOf(
            file.name,
            file.project.artboards,
            file.project.activeArtboardId,
            file.project.tokens,
            file.project.groups,
            file.project.motion,
            file.project.pages,
            file.project.stories,
            file.project.paragraphStyles,
            file.project.characterStyles,
            file.project.outputs
        )
        val forceWhole = wholeDocument || entry.nonNodeKey == null || entry.nonNodeKey != key
        entry.nonNodeKey = key
        return entry.session.stage(file.project.nodes, forceWhole)
    }

    /** Closes pending hot ops into one interaction at an undo-step boundary. */
    fun endBoardInteraction(boardId: String): Int = synchronized(saveLock) {
        saveSessions[boardId]?.session?.endInteraction() ?: 0
    }

    /** Save journal for tests and diagnostics. */
    fun boardSaveSession(boardId: String): SceneSaveSession? = synchronized(saveLock) {
        saveSessions[boardId]?.session
    }

    private fun writeBoardFile(context: Context, file: BoardFile): Boolean {
        if (!safeId(file.id)) return false
        val dir = File(context.filesDir, DIR)
        val target = File(dir, "${file.id}.json")
        val stream = TypedSceneStream.encode(file)
        if (stream.isEmpty()) return false
        // Keep the previous complete file as a backup before the typed stream replaces it.
        // A rename is free; copying a multi-megabyte file on every save was not.
        val backup = File(dir, "${file.id}.json.bak")
        if (target.exists()) {
            runCatching {
                if (backup.exists()) backup.delete()
                if (!target.renameTo(backup)) target.copyTo(backup, overwrite = true)
            }
        }
        val ok = writeAtomically(target, stream)
        if (!ok && backup.exists() && !target.exists()) {
            runCatching { backup.renameTo(target) }
        }
        return ok
    }

    /**
     * Atomic file write: write every byte to a temp file, flush it to disk, then
     * rename it over the target in one step. A kill during a save leaves the old
     * file intact (or no target at all), never a 0 byte or half-written board.
     */
    fun writeAtomically(target: File, text: String): Boolean {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".tmp")
        val written = runCatching {
            java.io.FileOutputStream(tmp).use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                out.fd.sync()
            }
            true
        }.getOrDefault(false)
        if (!written) {
            runCatching { tmp.delete() }
            return false
        }
        // On Linux rename(2) replaces an existing target atomically. Only if that
        // fails do we remove the target first as a fallback.
        if (tmp.renameTo(target)) return true
        if (target.exists() && target.delete() && tmp.renameTo(target)) return true
        runCatching { tmp.delete() }
        return false
    }

    fun renameBoard(context: Context, id: String, name: String): BoardFile? {
        val file = readBoard(context, id) ?: return null
        val trimmed = name.trim().take(60)
        if (trimmed.isBlank()) return null
        val artboards = file.project.artboards.mapIndexed { index, board ->
            if (index == 0) board.copy(name = trimmed) else board
        }
        val next = file.copy(
            name = trimmed,
            project = file.project.copy(artboards = artboards)
        )
        return if (saveBoard(context, next)) next else null
    }

    fun deleteBoard(context: Context, id: String): Boolean {
        if (!safeId(id)) return false
        val ok = runCatching { file(context, id).delete() }.getOrDefault(false)
        if (ok) BoardCloud.onLocalBoardDeleted(context, id)
        return ok
    }

    fun readIndex(context: Context): BoardIndex? {
        val target = File(File(context.filesDir, DIR), INDEX)
        if (!target.exists()) return null
        return runCatching { decodeIndex(target.readText()) }.getOrNull()
    }

    fun writeIndex(context: Context, index: BoardIndex): Boolean =
        writeAtomically(File(File(context.filesDir, DIR), INDEX), encodeIndex(index))

    private fun readBoard(context: Context, id: String): BoardFile? {
        if (!safeId(id)) return null
        val target = file(context, id)
        if (!target.exists()) return null
        return decodeBoardText(runCatching { target.readText() }.getOrNull())
    }

    /** A 0 byte or half-written board file is ignored, never opened as an empty board. */
    fun decodeBoardText(raw: String?): BoardFile? {
        if (raw.isNullOrBlank()) return null
        return decodeBoard(raw)
    }

    private fun file(context: Context, id: String): File =
        File(File(context.filesDir, DIR), "$id.json")

    private fun safeId(id: String): Boolean =
        id.isNotBlank() && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
}
