package com.example.inkstudio

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Job 101 wiring: zip media entries follow the exported boards and keep unique flat names. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class ExportMediaZipTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun temp(name: String, bytes: ByteArray): File {
        val dir = File(app.cacheDir, "media-zip-test").apply { mkdirs() }
        return File(dir, name).apply {
            parentFile?.mkdirs()
            writeBytes(bytes)
        }
    }

    private fun image(id: String, file: File, boardId: String) = SceneNode(
        id = id, name = "Photo $id", type = NodeType.IMAGE,
        x = 0f, y = 0f, width = 40f, height = 40f,
        fill = FillValue("#27272A"),
        imageUri = Uri.fromFile(file).toString(),
        artboardId = boardId
    )

    @Test
    fun mediaEntriesIncludeOnlyExportedBoardsWithUniqueFlatNames() {
        val a1 = temp("a/photo.png", byteArrayOf(1))
        val a2 = temp("b/photo.png", byteArrayOf(2))
        val other = temp("away.png", byteArrayOf(3))
        val boards = listOf(Artboard("ab-a", "A"), Artboard("ab-b", "B"))
        val nodes = listOf(
            image("one", a1, "ab-a").copy(assetSourceId = Uri.fromFile(a1).toString()),
            image("two", a2, "ab-a").copy(assetSourceId = Uri.fromFile(a2).toString()),
            image("away", other, "ab-b").copy(assetSourceId = Uri.fromFile(other).toString())
        )

        val entries = ExportFiles.mediaZipEntries(app, listOf(boards[0]), nodes)
        assertEquals(listOf("media/photo.png", "media/photo-2.png"), entries.map { it.name })
        assertEquals(1.toByte(), entries[0].bytes.first())
        assertEquals(2.toByte(), entries[1].bytes.first())

        val all = ExportFiles.mediaZipEntries(app, boards, nodes)
        assertEquals(listOf("media/photo.png", "media/photo-2.png", "media/away.png"), all.map { it.name })
    }

    @Test
    fun masterImagesAreIncludedAndMissingFileIsSkipped() {
        val ok = temp("master.png", byteArrayOf(4))
        val gone = File(app.cacheDir, "media-zip-test/gone.png")
        val board = Artboard("ab-a", "A")
        val nodes = listOf(
            image("m", ok, "ab-a").copy(master = true),
            image("g", gone, "ab-a")
        )
        val entries = ExportFiles.mediaZipEntries(app, listOf(board), nodes)
        assertEquals(listOf("media/master.png"), entries.map { it.name })
    }
}
