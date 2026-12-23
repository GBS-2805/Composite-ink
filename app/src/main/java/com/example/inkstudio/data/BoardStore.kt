package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.Artboard
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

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
    val project: ProjectSnapshot
)

data class LoadedBoard(val index: BoardIndex, val file: BoardFile)

/**
 * Local board store for the named board list. It keeps one self-contained
 * JSON file per board under files/boards and a small index beside it. The old
 * project.json is migrated once and kept as a backup by the view model.
 */
object BoardStore {
    const val FORMAT = "motion-lab-board"
    const val VERSION = 1
    private const val DIR = "boards"
    private const val INDEX = "index.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeIndex(index: BoardIndex): String =
        json.encodeToString(BoardIndex.serializer(), index)

    fun decodeIndex(raw: String): BoardIndex? =
        runCatching { json.decodeFromString(BoardIndex.serializer(), raw) }.getOrNull()

    fun encodeBoard(file: BoardFile): String =
        json.encodeToString(BoardFile.serializer(), file)

    fun decodeBoard(raw: String): BoardFile? =
        runCatching { json.decodeFromString(BoardFile.serializer(), raw) }.getOrNull()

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
            val available = existing.boards.filter { file(context, it.id).exists() }
            val ordered = available.ifEmpty { existing.boards }
            val active = ordered.firstOrNull { it.id == existing.activeId } ?: ordered.firstOrNull()
            val file = active?.let { readBoard(context, it.id) }
            if (file != null) {
                val cleanIndex = existing.copy(
                    boards = ordered,
                    activeId = file.id
                )
                if (cleanIndex != existing) writeIndex(context, cleanIndex)
                return LoadedBoard(cleanIndex, file)
            }
        }
        return migrate(context, fallback)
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
        if (ok) BoardCloud.onLocalBoardSaved(context, file)
        return ok
    }

    fun saveBoardFromCloud(context: Context, file: BoardFile): Boolean =
        writeBoardFile(context, file)

    private fun writeBoardFile(context: Context, file: BoardFile): Boolean {
        if (!safeId(file.id)) return false
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val target = File(dir, "${file.id}.json")
        val tmp = File(dir, "${file.id}.json.tmp")
        return runCatching {
            tmp.writeText(encodeBoard(file))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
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

    fun writeIndex(context: Context, index: BoardIndex): Boolean {
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        val target = File(dir, INDEX)
        val tmp = File(dir, "$INDEX.tmp")
        return runCatching {
            tmp.writeText(encodeIndex(index))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }

    private fun readBoard(context: Context, id: String): BoardFile? {
        if (!safeId(id)) return null
        val target = file(context, id)
        if (!target.exists()) return null
        return runCatching { decodeBoard(target.readText()) }.getOrNull()
    }

    private fun file(context: Context, id: String): File =
        File(File(context.filesDir, DIR), "$id.json")

    private fun safeId(id: String): Boolean =
        id.isNotBlank() && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
}
