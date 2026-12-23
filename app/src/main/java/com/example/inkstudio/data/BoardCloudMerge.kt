package com.example.inkstudio.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Remote board document mirrored under `users/{uid}/boards/{boardId}`.
 */
data class RemoteBoardDoc(
    val id: String,
    val json: String,
    val name: String,
    val savedAt: Long
)

/**
 * Outcome of merging local boards and remote board documents.
 */
data class BoardMergeResult(
    val toSaveLocally: List<BoardFile>,
    val toUpload: List<BoardFile>,
    val updatedIndex: BoardIndex
)

/**
 * Account snapshot kept independent from local board files.
 */
@Serializable
data class CloudAccountSnapshot(
    val uid: String? = null,
    val displayName: String? = null,
    val email: String? = null
) {
    val isSignedIn: Boolean get() = !uid.isNullOrBlank()
    val displayLabel: String
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() }
            ?: email?.trim()?.takeIf { it.isNotEmpty() }
            ?: ""
}

/**
 * Pure merge and tombstone rules for local-first cloud board sync.
 * Has no Android or Firebase dependencies so it can be unit-tested on the JVM.
 */
object BoardCloudMerge {
    const val MAX_JSON_BYTES = 1_000_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun isSafeId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }

    fun addTombstone(tombstones: Set<String>, id: String): Set<String> =
        if (id.isBlank()) tombstones else tombstones + id

    fun removeTombstone(tombstones: Set<String>, id: String): Set<String> =
        if (id in tombstones) tombstones - id else tombstones

    fun encodeTombstones(tombstones: Set<String>): String =
        json.encodeToString(SetSerializer(String.serializer()), tombstones.filter { isSafeId(it) }.toSet())

    fun decodeTombstones(raw: String): Set<String> =
        runCatching {
            json.decodeFromString(SetSerializer(String.serializer()), raw)
                .filter { isSafeId(it) }
                .toSet()
        }.getOrDefault(emptySet())

    fun shouldUploadLocal(localSavedAt: Long, remoteSavedAt: Long?): Boolean =
        remoteSavedAt == null || localSavedAt > remoteSavedAt

    fun isWithinFirestoreLimit(encodedJson: String): Boolean =
        encodedJson.toByteArray(Charsets.UTF_8).size in 1..MAX_JSON_BYTES

    /**
     * Merges local boards with remote documents using last-write-wins by `savedAt`:
     * - Remote docs whose id is in [tombstones] are skipped.
     * - Remote-only -> saved locally and added to the index (keeping all existing entries and `activeId`).
     * - Both present, remote newer -> remote saved locally and index meta updated.
     * - Both present, local newer -> local queued for upload.
     * - Local-only (not tombstoned) -> local kept and queued for upload.
     * - Missing remote doc never deletes a local board.
     */
    fun mergeBoards(
        localIndex: BoardIndex?,
        localBoards: Map<String, BoardFile>,
        remoteDocs: List<RemoteBoardDoc>,
        tombstones: Set<String>,
        decodeBoard: (String) -> BoardFile? = BoardStore::decodeBoard,
        metaOf: (BoardFile) -> BoardMeta = BoardStore::metaOf
    ): BoardMergeResult {
        val toSaveLocally = mutableListOf<BoardFile>()
        val toUpload = mutableListOf<BoardFile>()

        val remoteById = remoteDocs
            .filter { isSafeId(it.id) && it.id !in tombstones }
            .associateBy { it.id }

        val existingMetas = localIndex?.boards?.associateBy { it.id }?.toMutableMap() ?: mutableMapOf()
        val orderedIds = localIndex?.boards?.map { it.id }?.toMutableList() ?: mutableListOf()

        // Ensure every local board present on disk also appears in orderedIds even if index lagged behind.
        localBoards.keys.forEach { localId ->
            if (localId !in existingMetas) {
                localBoards[localId]?.let { existingMetas[localId] = metaOf(it) }
            }
            if (localId !in orderedIds) orderedIds.add(localId)
        }

        // 1. Inspect remote docs (remote-only or both).
        remoteById.forEach { (id, remote) ->
            val local = localBoards[id]
            if (local == null) {
                val decoded = decodeBoard(remote.json) ?: return@forEach
                val resolved = decoded.copy(
                    id = id,
                    name = remote.name.trim().ifBlank { decoded.name }.take(60),
                    savedAt = remote.savedAt
                )
                toSaveLocally.add(resolved)
                val newMeta = metaOf(resolved)
                existingMetas[id] = newMeta
                if (id !in orderedIds) orderedIds.add(id)
            } else if (remote.savedAt > local.savedAt) {
                val decoded = decodeBoard(remote.json) ?: return@forEach
                val resolved = decoded.copy(
                    id = id,
                    name = remote.name.trim().ifBlank { decoded.name }.take(60),
                    savedAt = remote.savedAt
                )
                toSaveLocally.add(resolved)
                val previousCreatedAt = existingMetas[id]?.createdAt ?: local.savedAt
                existingMetas[id] = metaOf(resolved).copy(createdAt = previousCreatedAt)
            } else if (local.savedAt > remote.savedAt) {
                toUpload.add(local)
            }
        }

        // 2. Inspect local-only boards (never delete locally; upload unless tombstoned).
        localBoards.forEach { (id, local) ->
            if (id !in remoteById && id !in tombstones && isSafeId(id)) {
                toUpload.add(local)
            }
        }

        val updatedIndex = BoardIndex(
            boards = orderedIds.mapNotNull { existingMetas[it] },
            activeId = localIndex?.activeId.orEmpty()
        )

        return BoardMergeResult(
            toSaveLocally = toSaveLocally,
            toUpload = toUpload,
            updatedIndex = updatedIndex
        )
    }

    /**
     * Signing out clears only the active account state; local boards are preserved untouched.
     */
    fun clearAccountForSignOut(): CloudAccountSnapshot = CloudAccountSnapshot()
}
