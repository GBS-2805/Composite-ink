package com.example.inkstudio

import com.example.inkstudio.data.FlatMediaFolder
import com.example.inkstudio.data.FlatMediaFolder.MissingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Job 101: flat media folder with unique names, no overwrite, and explicit missing policies. */
class FlatMediaFolderTest {
    private fun src(id: String, name: String, bytes: ByteArray? = byteArrayOf(1, 2)) =
        FlatMediaFolder.Source(id, name, bytes)

    @Test
    fun duplicateBasenamesGetUniqueFlatNamesWithoutOverwrite() {
        val result = FlatMediaFolder.collect(
            listOf(
                src("1", "a/photo.png", byteArrayOf(1)),
                src("2", "b/photo.png", byteArrayOf(2)),
                src("3", "../other/photo.png", byteArrayOf(3)),
                src("4", "c/Photo.PNG", byteArrayOf(4)),
                src("5", "", byteArrayOf(5))
            )
        )
        assertEquals(listOf("photo.png", "photo-2.png", "photo-3.png", "Photo-4.PNG", "media"), result.entries.map { it.fileName })
        assertEquals(listOf(1, 2, 3, 4, 5).map { it.toByte() }.toList(), result.entries.map { it.bytes.first() })
        assertTrue(result.missingIds.isEmpty())
        assertFalse(result.error)
    }

    @Test
    fun reservedNamesAreNeverOverwritten() {
        val result = FlatMediaFolder.collect(
            listOf(src("1", "board.png", byteArrayOf(9)), src("2", "board.png", byteArrayOf(8))),
            reservedNames = setOf("board.png", "board-2.png")
        )
        assertEquals(listOf("board-3.png", "board-4.png"), result.entries.map { it.fileName })
    }

    @Test
    fun sameSourceIdIsCopiedOnce() {
        val result = FlatMediaFolder.collect(
            listOf(src("same", "one.png", byteArrayOf(1)), src("same", "two.png", byteArrayOf(2)))
        )
        assertEquals(1, result.entries.size)
        assertEquals("one.png", result.entries.single().fileName)
    }

    @Test
    fun missingPolicyErrorStopsTheBundle() {
        val result = FlatMediaFolder.collect(
            listOf(src("ok", "ok.png"), src("gone", "gone.png", null)),
            MissingPolicy.ERROR
        )
        assertTrue(result.error)
        assertTrue(result.entries.isEmpty())
        assertEquals(listOf("gone"), result.missingIds)
    }

    @Test
    fun missingPolicySkipCopiesReadableSourcesAndListsMissing() {
        val result = FlatMediaFolder.collect(
            listOf(src("ok", "ok.png"), src("gone", "gone.png", null), src("ok2", "ok2.png")),
            MissingPolicy.SKIP_MISSING
        )
        assertFalse(result.error)
        assertEquals(listOf("ok.png", "ok2.png"), result.entries.map { it.fileName })
        assertEquals(listOf("gone"), result.missingIds)
    }

    @Test
    fun missingPolicyMarkAllMarksEverySourceMissing() {
        val result = FlatMediaFolder.collect(
            listOf(src("ok", "ok.png"), src("gone", "gone.png", null)),
            MissingPolicy.MARK_ALL_MISSING
        )
        assertTrue(result.allMarkedMissing)
        assertTrue(result.entries.isEmpty())
        assertEquals(listOf("ok", "gone"), result.missingIds)
    }
}
