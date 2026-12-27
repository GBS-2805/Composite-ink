package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.engine.TracedLayer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * A traced asset saved from the Trace sheet. It keeps its source credit and licence, its vector
 * layers (working-grid pixels), and the palette tokens. Saved assets live only in the Saved chip
 * and survive a restart through [SavedAssetStore].
 */
@Serializable
data class SavedAsset(
    val id: String,
    val name: String,
    val sourceId: String = "",
    val sourceTitle: String = "",
    val sourceDate: String = "",
    val collection: String = "",
    val credit: String = "",
    val recordUrl: String = "",
    val imageUrl: String = "",
    val license: String = "CC0",
    val licenseProof: String = "",
    /** "COLOURS", "LINE ART" or "B&W". */
    val mode: String = "COLOURS",
    val pointCount: Int = 0,
    val palette: List<String> = emptyList(),
    val width: Int = 0,
    val height: Int = 0,
    val layers: List<TracedLayer> = emptyList(),
    val engine: String = "",
    val createdAt: Long = 0L
) {
    val shortCollection: String
        get() = when {
            collection.contains("Cooper Hewitt", ignoreCase = true) -> "COOPER HEWITT"
            collection.contains("Metropolitan", ignoreCase = true) -> "THE MET"
            collection.contains("Smithsonian", ignoreCase = true) -> "SMITHSONIAN"
            collection.isBlank() -> "CC0"
            else -> collection.uppercase()
        }

    val colourLabel: String
        get() = if (palette.size == 1) "1 COL" else "${palette.size} COL"

    /** Trace mode as shown on the credit line: COLOURS, LINE ART or B&W. */
    val modeLabel: String
        get() = when (mode.uppercase()) {
            "BW", "B&W" -> "B&W"
            "LINE ART" -> "LINE ART"
            else -> "COLOURS"
        }

    val collectionLine: String
        get() = if (credit.isNotBlank()) "$collection · $credit" else collection
}

/** File-backed store: one gzip JSON array in `files/saved_assets.json.gz`. */
class SavedAssetStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "saved_assets.json.gz")
    private val legacy = File(context.applicationContext.filesDir, "saved_assets.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): List<SavedAsset> {
        val src = when {
            file.exists() -> file
            legacy.exists() -> legacy
            else -> return emptyList()
        }
        return runCatching {
            val text = if (src == file) {
                GZIPInputStream(src.inputStream().buffered()).bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else src.readText()
            json.decodeFromString<List<SavedAsset>>(text)
        }.getOrDefault(emptyList())
    }

    fun save(items: List<SavedAsset>) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            val text = json.encodeToString(items)
            GZIPOutputStream(tmp.outputStream().buffered()).bufferedWriter(Charsets.UTF_8).use { it.write(text) }
            if (!tmp.renameTo(file)) {
                file.delete()
                if (!tmp.renameTo(file)) {
                    GZIPOutputStream(file.outputStream().buffered()).bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                    tmp.delete()
                }
            }
            legacy.delete()
        }
    }
}

/** Pure list rules for saved assets, used by the view model and the unit tests. */
object SavedAssetRules {
    fun add(list: List<SavedAsset>, asset: SavedAsset): List<SavedAsset> = listOf(asset) + list.filter { it.id != asset.id }

    fun remove(list: List<SavedAsset>, id: String): List<SavedAsset> = list.filter { it.id != id }

    fun rename(list: List<SavedAsset>, id: String, name: String): List<SavedAsset> {
        val clean = name.trim()
        if (clean.isEmpty()) return list
        return list.map { if (it.id == id) it.copy(name = clean) else it }
    }

    fun find(list: List<SavedAsset>, id: String?): SavedAsset? = list.firstOrNull { it.id == id }

    /** True when a saved asset id exists in the list (it must never show under All). */
    fun appearsInAllLibrary(savedIds: Collection<String>, sourceIds: Collection<String>): Boolean =
        savedIds.any { it in sourceIds }
}
