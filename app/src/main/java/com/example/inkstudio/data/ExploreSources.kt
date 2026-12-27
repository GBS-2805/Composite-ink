package com.example.inkstudio.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One CC0 object in the Explore library. Built once by `scripts/explore_sources/build_and_verify.mjs`
 * into `assets/explore_cc0.json`; every image is fetched by [imageUrl] when the user picks it.
 */
@Serializable
data class ExploreSource(
    val id: String,
    val title: String,
    val date: String = "",
    val type: String,
    val collection: String,
    val credit: String = "",
    val recordUrl: String,
    val imageUrl: String,
    val imageHost: String = "",
    val license: String = "CC0",
    val licenseProof: String = ""
) {
    /** Short collection label for the card meta line: "CC0 · COOPER HEWITT". */
    val shortCollection: String
        get() = when {
            collection.contains("Cooper Hewitt", ignoreCase = true) -> "COOPER HEWITT"
            collection.contains("Metropolitan", ignoreCase = true) -> "THE MET"
            collection.contains("Smithsonian", ignoreCase = true) -> "SMITHSONIAN"
            collection.contains("National Gallery", ignoreCase = true) -> "NGA"
            collection.isBlank() -> "CC0"
            else -> collection.uppercase()
        }

    /** Display title with the date when the title does not already carry it. */
    val displayTitle: String
        get() = if (date.isNotBlank() && !title.contains(date)) "$title, $date" else title

    val isMet: Boolean get() = collection.contains("Metropolitan", ignoreCase = true)
}

/** The static CC0 library and its type chips. */
object ExploreSources {
    val TYPES = listOf("Wallpaper", "Textile", "Print", "Drawing", "Silhouette", "Poster", "Ornament")

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile private var cache: List<ExploreSource>? = null

    fun load(context: Context): List<ExploreSource> {
        cache?.let { return it }
        val loaded = runCatching {
            val raw = context.applicationContext.assets.open("explore_cc0.json")
                .bufferedReader().use { it.readText() }
            json.decodeFromString<List<ExploreSource>>(raw)
        }.getOrDefault(emptyList())
        cache = loaded
        return loaded
    }

    /** Saved assets are never part of this library. */
    fun filter(all: List<ExploreSource>, type: String?, query: String): List<ExploreSource> {
        val q = query.trim().lowercase()
        return all.filter { s ->
            val typeOk = type == null || s.type == type
            val queryOk = q.isEmpty() || s.title.lowercase().contains(q) ||
                s.type.lowercase().contains(q) || s.collection.lowercase().contains(q) ||
                s.date.lowercase().contains(q)
            typeOk && queryOk
        }
    }
}
