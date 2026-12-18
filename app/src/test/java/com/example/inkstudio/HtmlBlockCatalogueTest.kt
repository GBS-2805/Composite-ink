package com.example.inkstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.CatalogueRepository
import com.example.inkstudio.data.HtmlBlockCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Catalogue drops and Bench drops now always go to the live HTML block path.
 * Every one of the 584 catalogue items must therefore resolve to a real HTML
 * record: 217 have their own page and 367 use the shared React preview page.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HtmlBlockCatalogueTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun everyCatalogueItemResolvesToALiveHtmlRecord() {
        val items = CatalogueRepository.loadItems(context)
        val records = HtmlBlockCatalogue.load(context)
        val byId = records.associateBy { it.id }
        assertEquals(584, items.size)
        assertEquals(587, records.size)
        val missing = items.filter { byId[it.id] == null }.map { it.id }
        assertTrue("catalogue items without a live HTML record: $missing", missing.isEmpty())
    }

    @Test
    fun sharedPreviewItemsUseTheSharedPreviewPage() {
        val items = CatalogueRepository.loadItems(context)
        val records = HtmlBlockCatalogue.load(context).associateBy { it.id }
        val matched = items.mapNotNull { item -> records[item.id]?.let { item to it } }
        val shared = matched.filter { it.second.assetPath != null }
        val standalone = matched.filter { it.second.assetPath == null }
        assertEquals(367, shared.size)
        assertEquals(217, standalone.size)
        shared.forEach { (item, record) ->
            assertEquals("web/block-preview.html?id=${item.id}&w=420", record.assetPath)
            assertEquals(
                "https://appassets.androidplatform.net/assets/blocks/web/block-preview.html?id=${item.id}&w=420",
                HtmlBlockCatalogue.assetUrl(record)
            )
            assertNotNull(record.previewAsset)
        }
        val one = standalone.first().second
        assertTrue(HtmlBlockCatalogue.assetUrl(one).endsWith("/${one.brand}/${one.slug}.html"))
    }
}
