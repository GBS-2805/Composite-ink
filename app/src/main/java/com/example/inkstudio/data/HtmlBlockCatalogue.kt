package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.HtmlBlockRecord
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Loads the bundled catalogue records that name the 139 beUI and 81 blocks.so pages. */
object HtmlBlockCatalogue {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: List<HtmlBlockRecord>? = null
    @Volatile private var cacheContext: Context? = null

    fun load(context: Context): List<HtmlBlockRecord> {
        val app = context.applicationContext
        cache?.takeIf { cacheContext === app }?.let { return it }
        val records = try {
            val raw = app.assets.open("block_catalogue.json").bufferedReader().use { it.readText() }
            json.decodeFromString(ListSerializer(HtmlBlockRecord.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
        cache = records
        cacheContext = app
        return records
    }

    fun find(context: Context, id: String?): HtmlBlockRecord? =
        if (id.isNullOrBlank()) null else load(context).firstOrNull { it.id == id }

    fun byBrand(context: Context, brand: String): List<HtmlBlockRecord> =
        load(context).filter { it.brand == brand }

    fun assetUrl(record: HtmlBlockRecord): String =
        "https://appassets.androidplatform.net/assets/blocks/${record.brand}/${record.slug}.html"

    /** The block's own bundled HTML page, read-only. */
    fun sourceHtml(context: Context, record: HtmlBlockRecord): String = try {
        context.applicationContext.assets.open("blocks/${record.brand}/${record.slug}.html")
            .bufferedReader().use { it.readText() }
    } catch (e: Throwable) {
        "Could not load ${record.brand}/${record.slug}.html: ${e.message}"
    }

    /** Preview cache file on disk, so previews survive a cold start. */
    fun previewFile(context: Context, id: String): java.io.File =
        java.io.File(context.applicationContext.filesDir, "block_previews/$id.png")
}
