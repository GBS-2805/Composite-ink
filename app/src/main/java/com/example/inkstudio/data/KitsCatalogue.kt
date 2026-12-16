package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.HtmlBlockRecord
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

@Serializable
data class CuratedBlock(
    val id: String,
    val name: String,
    val cat: String,
    val desc: String,
    val source: String,
    val screens: List<String> = emptyList(),
    val cats: List<String> = emptyList(),
    @SerialName("catalogue_id") val catalogueId: String = ""
)

data class KitsCard(
    val id: String,
    val source: String,
    val name: String,
    val category: String,
    val description: String,
    val brandLabel: String,
    val previewAsset: String,
    val record: HtmlBlockRecord,
    val purpose: String = "ambient",
    val screens: List<String> = emptyList(),
    val kind: String = "",
    val brandKey: String = "",
    // Sharp 480 x 258 PNG frames captured from web's live Motion Lab bench
    // (cropped 1 px inside the bench border) for the first visible cards.
    val benchFrame: String? = null
)

/**
 * The Kits tab data, in the web's own order:
 * - Motion Lab: all 584 entries from catalogue_items.json (the web ITEMS list)
 * - Bencho: the 260 non-Reactbits BENCHO_BLOCKS entries, grouped by purpose shelf
 * - Reactbits: the 16 curated BENCHO_BLOCKS reactbits entries
 * - Blocks.so: the 81 curated blocks.so entries
 * - beUI: the 136 curated beUI entries in web order
 */
object KitsCatalogue {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var curatedCache: List<CuratedBlock>? = null
    @Volatile private var purposeCache: Map<String, String>? = null
    @Volatile private var contextRef: Context? = null

    private fun curated(context: Context): List<CuratedBlock> {
        val app = context.applicationContext
        if (contextRef === app) curatedCache?.let { return it }
        val list = try {
            val raw = app.assets.open("kits_curated.json").bufferedReader().use { it.readText() }
            json.decodeFromString(ListSerializer(CuratedBlock.serializer()), raw)
        } catch (_: Throwable) {
            emptyList()
        }
        curatedCache = list
        contextRef = app
        return list
    }

    private fun purposes(context: Context): Map<String, String> {
        val app = context.applicationContext
        purposeCache?.let { return it }
        val map = try {
            val raw = app.assets.open("kits_purpose.json").bufferedReader().use { it.readText() }
            json.decodeFromString(MapSerializer(String.serializer(), String.serializer()), raw)
        } catch (_: Throwable) {
            emptyMap()
        }
        purposeCache = map
        return map
    }

    private fun hasAsset(context: Context, path: String): Boolean =
        runCatching { context.applicationContext.assets.open(path).use { true } }.getOrDefault(false)

    private fun highResPreview(context: Context, brand: String, catalogueId: String): String? {
        if (brand != "beui" && brand != "blocksso") return null
        val slug = when {
            catalogueId.startsWith("beui-") -> catalogueId.removePrefix("beui-")
            catalogueId.startsWith("blocksso-") -> catalogueId.removePrefix("blocksso-")
            else -> return null
        }
        val path = "blocks/$brand/t/$slug.jpg"
        return if (hasAsset(context, path)) path else null
    }

    fun motionLab(context: Context): List<KitsCard> =
        CatalogueRepository.loadItems(context).map { item ->
            val preview = highResPreview(context, item.brand.name, item.id) ?: "kits_previews/${item.id}.jpg"
            val frameAsset = "kits_frames/${item.id}.png"
            val benchFrame = if (hasAsset(context, frameAsset)) frameAsset else null
            val record = HtmlBlockCatalogue.find(context, item.id)
                ?: HtmlBlockRecord(
                    id = item.id,
                    brand = item.brand.name,
                    slug = item.id,
                    name = item.name,
                    category = item.category,
                    description = item.description,
                    assetPath = "web/block-preview.html?id=${item.id}&w=420",
                    previewAsset = "kits_previews/${item.id}.jpg"
                )
            KitsCard(
                id = item.id,
                source = "motionlab",
                name = item.name,
                category = item.category,
                description = item.description,
                brandLabel = item.brand.displayName(),
                previewAsset = preview,
                record = record,
                kind = item.kind,
                brandKey = item.brand.displayName(),
                benchFrame = benchFrame
            )
        }

    fun curatedSource(context: Context, source: String): List<KitsCard> {
        val pm = purposes(context)
        return curated(context).filter { it.source == source }.map { c ->
            val record = recordFor(context, c)
            val cardId = c.catalogueId.ifBlank { record.id }
            KitsCard(
                id = cardId,
                source = source,
                name = c.name,
                category = c.cat,
                description = c.desc,
                brandLabel = sourceLabel(source),
                previewAsset = highResPreview(context, source, cardId) ?: "kits_previews/$cardId.jpg",
                record = record,
                purpose = pm[c.id] ?: "ambient",
                screens = c.screens
            )
        }
    }

    /** Web bencho shelf: BENCHO_BLOCKS with source !== 'reactbits' (260 entries). */
    fun benchoShelf(context: Context): List<KitsCard> {
        val pm = purposes(context)
        return curated(context).filter { it.source != "reactbits" }.map { c ->
            val record = recordFor(context, c)
            val cardId = c.catalogueId.ifBlank { record.id }
            KitsCard(
                id = cardId,
                source = c.source,
                name = c.name,
                category = c.cat,
                description = c.desc,
                brandLabel = sourceLabel(c.source),
                previewAsset = highResPreview(context, c.source, cardId) ?: "kits_previews/$cardId.jpg",
                record = record,
                purpose = pm[c.id] ?: "ambient",
                screens = c.screens
            )
        }
    }

    private fun recordFor(context: Context, c: CuratedBlock): HtmlBlockRecord {
        val id = c.catalogueId.ifBlank {
            when (c.source) {
                "beui" -> "beui-" + c.id.removePrefix("be-")
                "blocksso" -> "blocksso-" + c.id.removePrefix("bs-")
                "reactbits" -> "reactbits-" + c.id.removePrefix("rb-")
                else -> "bencho-" + c.id
            }
        }
        return HtmlBlockCatalogue.find(context, id)
            ?: HtmlBlockRecord(
                id = id,
                brand = c.source,
                slug = id,
                name = c.name,
                category = c.cat,
                description = c.desc,
                assetPath = "web/block-preview.html?id=$id&w=420",
                previewAsset = "kits_previews/$id.jpg"
            )
    }

    private fun sourceLabel(source: String): String = when (source) {
        "beui" -> "beUI"
        "blocksso" -> "blocks.so"
        "reactbits" -> "React Bits"
        "bencho" -> "Bencho"
        else -> source
    }
}
