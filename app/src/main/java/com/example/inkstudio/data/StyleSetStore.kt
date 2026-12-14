package com.example.inkstudio.data

import android.content.Context
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.DesignTokens
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * A named style set. The tokens are the web style-set payload; [blockStyle]
 * is the native addition that lets a set re-style one selected block.
 */
@Serializable
data class SavedStyleSet(
    val id: String,
    val name: String,
    val savedAt: Long,
    val tokens: DesignTokens,
    val blockStyle: BlockStyle? = null
)

/** Local store for named style sets. Bad files never crash the editor. */
object StyleSetStore {
    const val FILE_NAME = "style-sets.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(sets: List<SavedStyleSet>): String =
        json.encodeToString(kotlinx.serialization.builtins.ListSerializer(SavedStyleSet.serializer()), sets)

    fun decode(raw: String): List<SavedStyleSet>? =
        runCatching {
            json.decodeFromString(
                kotlinx.serialization.builtins.ListSerializer(SavedStyleSet.serializer()),
                raw
            )
        }.getOrNull()

    fun load(context: Context): List<SavedStyleSet> {
        val target = File(context.filesDir, FILE_NAME)
        if (!target.exists()) return emptyList()
        return runCatching { decode(target.readText()) }.getOrNull().orEmpty()
    }

    fun save(context: Context, sets: List<SavedStyleSet>): Boolean {
        val target = File(context.filesDir, FILE_NAME)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        return runCatching {
            tmp.writeText(encode(sets))
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }.getOrDefault(false)
    }
}
