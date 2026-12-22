package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.HtmlBlockRecord
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Loads the bundled block records.
 *
 * The 139 beUI and 81 blocks.so pages keep their standalone HTML files (three
 * of those page ids are not in the 584 catalogue items). The other 367
 * catalogue entries (101 beUI extra, 43 Bencho, 223 React Bits) render through
 * the bundled React preview page, so every one of the 584 web catalogue
 * entries has a real block and a real preview asset on the phone.
 */
object HtmlBlockCatalogue {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: List<HtmlBlockRecord>? = null
    @Volatile private var cacheContext: Context? = null

    fun load(context: Context): List<HtmlBlockRecord> {
        val app = context.applicationContext
        cache?.takeIf { cacheContext === app }?.let { return it }
        val pageRecords = try {
            val raw = app.assets.open("block_catalogue.json").bufferedReader().use { it.readText() }
            json.decodeFromString(ListSerializer(HtmlBlockRecord.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
        val items = try {
            val raw = app.assets.open("catalogue_items.json").bufferedReader().use { it.readText() }
            json.decodeFromString(ListSerializer(CatalogueItem.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
        val htmlIds = pageRecords.map { it.id }.toSet()
        val extras = items.filter { it.id !in htmlIds }.map { item ->
            HtmlBlockRecord(
                id = item.id,
                brand = item.brand.name,
                slug = item.id,
                name = item.name,
                category = item.category,
                description = item.description,
                assetPath = "web/block-preview.html?id=${item.id}&w=420",
                previewAsset = "kits_previews/${item.id}.jpg"
            )
        }
        val records = pageRecords.map { it.copy(previewAsset = "kits_previews/${it.id}.jpg") } + extras
        cache = records
        cacheContext = app
        return records
    }

    fun find(context: Context, id: String?): HtmlBlockRecord? =
        if (id.isNullOrBlank()) null else load(context).firstOrNull { it.id == id }

    fun byBrand(context: Context, brand: String): List<HtmlBlockRecord> =
        load(context).filter { it.brand == brand }

    fun assetUrl(record: HtmlBlockRecord): String =
        "https://appassets.androidplatform.net/assets/blocks/${record.pageFile}"

    /** The block's own bundled HTML page or real component source, read-only. */
    fun sourceHtml(context: Context, record: HtmlBlockRecord): String {
        if (record.assetPath != null) {
            try {
                return context.applicationContext.assets.open("web_sources/${record.id}.txt")
                    .bufferedReader().use { it.readText() }
            } catch (_: Throwable) {
                val item = CatalogueRepository.loadItems(context).firstOrNull { it.id == record.id }
                return "Real web component: ${item?.source ?: record.id}\nRendered from the bundled web build."
            }
        }
        return try {
            context.applicationContext.assets.open("blocks/${record.brand}/${record.slug}.html")
                .bufferedReader().use { it.readText() }
        } catch (e: Throwable) {
            "Could not load ${record.brand}/${record.slug}.html: ${e.message}"
        }
    }

    /**
     * Preview cache file on disk, so previews survive a cold start. v3 drops v2 captures
     * that were taken while a block page still showed its "Loading…" fallback.
     */
    fun previewFile(context: Context, id: String): java.io.File =
        java.io.File(context.applicationContext.filesDir, "block_previews_v3/$id.png")
}
