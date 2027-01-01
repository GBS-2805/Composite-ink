package com.example.inkstudio

import com.example.inkstudio.data.BoardCloudDelta
import com.example.inkstudio.data.BoardCloudMerge
import com.example.inkstudio.data.BoardFile
import com.example.inkstudio.data.BoardIndex
import com.example.inkstudio.data.BoardStore
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.RemoteBoardDoc
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardCloudTest {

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

    private fun board(id: String, name: String, savedAt: Long): BoardFile {
        val artboard = Artboard(id = "ab-$id", name = name, width = 390f, height = 700f)
        val project = ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens
        )
        return BoardFile(id = id, name = name, savedAt = savedAt, project = project)
    }

    private fun remote(file: BoardFile): RemoteBoardDoc = RemoteBoardDoc(
        id = file.id,
        json = BoardStore.encodeBoard(file),
        name = file.name,
        savedAt = file.savedAt
    )

    @Test
    fun newerRemoteWinsAndUpdatesLocalIndex() {
        val local = board("b1", "Local old", savedAt = 100L)
        val newerRemote = board("b1", "Remote new", savedAt = 250L)
        val index = BoardIndex(boards = listOf(BoardStore.metaOf(local)), activeId = "b1")

        val result = BoardCloudMerge.mergeBoards(
            localIndex = index,
            localBoards = mapOf("b1" to local),
            remoteDocs = listOf(remote(newerRemote)),
            tombstones = emptySet()
        )

        assertEquals(1, result.toSaveLocally.size)
        assertEquals("Remote new", result.toSaveLocally[0].name)
        assertEquals(250L, result.toSaveLocally[0].savedAt)
        assertTrue(result.toUpload.isEmpty())
        assertEquals("b1", result.updatedIndex.activeId)
        assertEquals("Remote new", result.updatedIndex.boards.single().name)
        assertEquals(250L, result.updatedIndex.boards.single().savedAt)
    }

    @Test
    fun newerLocalWinsAndQueuesUpload() {
        val local = board("b1", "Local new", savedAt = 500L)
        val olderRemote = board("b1", "Remote old", savedAt = 200L)
        val index = BoardIndex(boards = listOf(BoardStore.metaOf(local)), activeId = "b1")

        val result = BoardCloudMerge.mergeBoards(
            localIndex = index,
            localBoards = mapOf("b1" to local),
            remoteDocs = listOf(remote(olderRemote)),
            tombstones = emptySet()
        )

        assertTrue(result.toSaveLocally.isEmpty())
        assertEquals(1, result.toUpload.size)
        assertEquals("Local new", result.toUpload[0].name)
        assertEquals("b1", result.updatedIndex.activeId)
        assertEquals("Local new", result.updatedIndex.boards.single().name)
    }

    @Test
    fun equalTimestampsSkipRedundantSaveAndUpload() {
        val local = board("b1", "Same", savedAt = 300L)
        val remoteSame = board("b1", "Same", savedAt = 300L)
        val index = BoardIndex(boards = listOf(BoardStore.metaOf(local)), activeId = "b1")

        val result = BoardCloudMerge.mergeBoards(
            localIndex = index,
            localBoards = mapOf("b1" to local),
            remoteDocs = listOf(remote(remoteSame)),
            tombstones = emptySet()
        )

        assertTrue(result.toSaveLocally.isEmpty())
        assertTrue(result.toUpload.isEmpty())
        assertEquals(1, result.updatedIndex.boards.size)
    }

    @Test
    fun remoteOnlyBoardIsAddedWhilePreservingExistingIndexAndActiveId() {
        val local = board("b1", "Local first", savedAt = 100L)
        val remoteOnly = board("b2", "From other phone", savedAt = 400L)
        val index = BoardIndex(boards = listOf(BoardStore.metaOf(local)), activeId = "b1")

        val result = BoardCloudMerge.mergeBoards(
            localIndex = index,
            localBoards = mapOf("b1" to local),
            remoteDocs = listOf(remote(remoteOnly)),
            tombstones = emptySet()
        )

        assertEquals(listOf("b2"), result.toSaveLocally.map { it.id })
        assertEquals(listOf("b1"), result.toUpload.map { it.id })
        assertEquals("b1", result.updatedIndex.activeId)
        assertEquals(listOf("b1", "b2"), result.updatedIndex.boards.map { it.id })
    }

    @Test
    fun localOnlyBoardIsKeptAndQueuedForUploadWhenMissingRemotely() {
        val localOnly = board("local_1", "Offline draft", savedAt = 123L)
        val index = BoardIndex(boards = listOf(BoardStore.metaOf(localOnly)), activeId = "local_1")

        val result = BoardCloudMerge.mergeBoards(
            localIndex = index,
            localBoards = mapOf("local_1" to localOnly),
            remoteDocs = emptyList(),
            tombstones = emptySet()
        )

        assertTrue(result.toSaveLocally.isEmpty())
        assertEquals(listOf("local_1"), result.toUpload.map { it.id })
        assertEquals(listOf("local_1"), result.updatedIndex.boards.map { it.id })
        assertEquals("local_1", result.updatedIndex.activeId)
    }

    @Test
    fun tombstoneHidesRemoteBoardAndReSavingRemovesTombstone() {
        val remoteDeleted = board("gone_1", "Deleted board", savedAt = 999L)
        val tombstones = BoardCloudMerge.addTombstone(emptySet(), "gone_1")

        val hidden = BoardCloudMerge.mergeBoards(
            localIndex = BoardIndex(boards = emptyList(), activeId = ""),
            localBoards = emptyMap(),
            remoteDocs = listOf(remote(remoteDeleted)),
            tombstones = tombstones
        )
        assertTrue(hidden.toSaveLocally.isEmpty())
        assertTrue(hidden.updatedIndex.boards.isEmpty())

        val restoredTombstones = BoardCloudMerge.removeTombstone(tombstones, "gone_1")
        val decoded = BoardCloudMerge.decodeTombstones(BoardCloudMerge.encodeTombstones(tombstones))
        assertEquals(tombstones, decoded)
        assertFalse("gone_1" in restoredTombstones)

        val restored = BoardCloudMerge.mergeBoards(
            localIndex = BoardIndex(boards = emptyList(), activeId = ""),
            localBoards = emptyMap(),
            remoteDocs = listOf(remote(remoteDeleted)),
            tombstones = restoredTombstones
        )
        assertEquals(listOf("gone_1"), restored.toSaveLocally.map { it.id })
    }

    @Test
    fun signOutClearsAccountStateWithoutRemovingLocalBoards() {
        val local = board("b1", "Saved locally", savedAt = 50L)
        val localIndex = BoardIndex(boards = listOf(BoardStore.metaOf(local)), activeId = "b1")

        val signedOut = BoardCloudMerge.clearAccountForSignOut()

        assertFalse(signedOut.isSignedIn)
        assertEquals("", signedOut.displayLabel)
        assertEquals(listOf("b1"), localIndex.boards.map { it.id })
    }

    @Test
    fun deltaSendsOnlyChangedBoardsAndForcesFullResyncEvery20Seconds() {
        val files = listOf("a" to 10L, "b" to 20L, "c" to 30L)
        val lastSent = mutableMapOf("a" to 10L, "b" to 15L)

        val changes = BoardCloudDelta.plan(files, lastSent, nowMs = 5_000L, lastFullResyncMs = 4_000L)
        assertFalse(changes.fullResync)
        assertEquals(setOf("b", "c"), changes.ids)

        BoardCloudDelta.recordSent(lastSent, "b", 20L)
        BoardCloudDelta.recordSent(lastSent, "c", 30L)
        val nothing = BoardCloudDelta.plan(files, lastSent, nowMs = 10_000L, lastFullResyncMs = 4_000L)
        assertFalse(nothing.fullResync)
        assertTrue(nothing.ids.isEmpty())

        val due = BoardCloudDelta.plan(files, lastSent, nowMs = 24_000L, lastFullResyncMs = 4_000L)
        assertTrue(due.fullResync)
        assertEquals(setOf("a", "b", "c"), due.ids)

        val forced = BoardCloudDelta.plan(files, lastSent, nowMs = 5_000L, lastFullResyncMs = 4_000L, forceFull = true)
        assertTrue(forced.fullResync)
        assertEquals(setOf("a", "b", "c"), forced.ids)
    }

    @Test
    fun oversizedJsonRejectedByFirestoreLimitCheck() {
        assertTrue(BoardCloudMerge.isWithinFirestoreLimit("{\"id\":\"ok\"}"))
        assertFalse(BoardCloudMerge.isWithinFirestoreLimit(""))
        assertFalse(BoardCloudMerge.isWithinFirestoreLimit("x".repeat(BoardCloudMerge.MAX_JSON_BYTES + 1)))
    }
}
