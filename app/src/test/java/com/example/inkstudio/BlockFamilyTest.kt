package com.example.inkstudio

import com.example.inkstudio.data.BlockFamily
import com.example.inkstudio.data.blockFamilyFor
import com.example.inkstudio.model.CatalogueItem
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BlockFamilyTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun catalogueFile(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            File("src/main/assets/catalogue_items.json"),
            File("app/src/main/assets/catalogue_items.json"),
            File(cwd, "src/main/assets/catalogue_items.json"),
            File(cwd, "app/src/main/assets/catalogue_items.json"),
            File(cwd.parentFile, "app/src/main/assets/catalogue_items.json")
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("catalogue_items.json not found. Tried: ${candidates.joinToString()}")
    }

    private fun loadItems(): List<CatalogueItem> =
        json.decodeFromString<List<CatalogueItem>>(catalogueFile().readText())

    @Test
    fun everyCatalogueItemHasARealFamily() {
        val items = loadItems()

        assertEquals(584, items.size)
        items.forEach { item ->
            val family = blockFamilyFor(item)
            assertTrue("${item.id} has no real renderer family", family != BlockFamily.UNKNOWN)
        }
    }

    @Test
    fun familyCountsMatchTheCatalogue() {
        val items = loadItems()
        val actual = items.groupingBy { blockFamilyFor(it) }.eachCount()
        val expected = mapOf(
            BlockFamily.TEXT to 120,
            BlockFamily.CONTROL to 77,
            BlockFamily.NAVIGATION to 40,
            BlockFamily.DATA to 39,
            BlockFamily.FORM to 48,
            BlockFamily.OVERLAY to 20,
            BlockFamily.SECTION to 80,
            BlockFamily.MEDIA to 124,
            BlockFamily.AGENT to 30,
            BlockFamily.TIMELINE to 1,
            BlockFamily.NOT_FOUND to 5
        )

        assertEquals(584, actual.values.sum())
        assertEquals(expected, actual)
    }

    @Test
    fun landmarkBlocksMapToTheExpectedFamilies() {
        val byId = loadItems().associateBy { it.id }
        val expected = mapOf(
            "beui-button-base" to BlockFamily.CONTROL,
            "beui-tabs" to BlockFamily.NAVIGATION,
            "beui-timeline" to BlockFamily.TIMELINE,
            "beui-command-palette" to BlockFamily.NAVIGATION,
            "reactbits-split-text" to BlockFamily.TEXT,
            "reactbits-dock" to BlockFamily.NAVIGATION,
            "blocksso-table-01" to BlockFamily.DATA,
            "blocksso-login-01" to BlockFamily.FORM,
            "blocksso-dialog-01" to BlockFamily.OVERLAY,
            "blocksso-stats-01" to BlockFamily.DATA,
            "blocksso-file-upload-01" to BlockFamily.FORM,
            "bencho-like" to BlockFamily.CONTROL,
            "beui-not-found-glitch" to BlockFamily.NOT_FOUND
        )

        expected.forEach { (id, family) ->
            assertEquals(id, family, blockFamilyFor(byId.getValue(id)))
        }
    }
}
