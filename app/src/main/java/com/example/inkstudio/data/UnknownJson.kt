package com.example.inkstudio.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

/** Keeps unknown JSON keys in a dynamic map so newer files survive a round trip. */
object UnknownJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun <T> decode(
        serializer: KSerializer<T>,
        raw: String,
        knownKeys: Set<String>
    ): Pair<T, Map<String, JsonElement>>? {
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        val extras = LinkedHashMap<String, JsonElement>()
        for ((key, value) in obj) {
            if (key !in knownKeys) extras[key] = value
        }
        val value = runCatching { json.decodeFromJsonElement(serializer, obj) }.getOrNull() ?: return null
        return value to extras
    }

    fun <T> encode(
        serializer: KSerializer<T>,
        value: T,
        extras: Map<String, JsonElement>,
        knownKeys: Set<String>
    ): String {
        val obj = json.encodeToJsonElement(serializer, value).jsonObject
        val merged = buildJsonObject {
            for ((key, element) in obj) put(key, element)
            for ((key, element) in extras) {
                if (key !in knownKeys && key !in obj) put(key, element)
            }
        }
        return merged.toString()
    }

    /** Unknown fields of one already parsed object. */
    fun extrasOf(obj: JsonObject, knownKeys: Set<String>): Map<String, JsonElement> =
        obj.filterKeys { it !in knownKeys }

    /** Unknown fields of each object in [arrayKey], in array order. Malformed JSON returns an empty list. */
    fun extrasByIndex(
        raw: String,
        arrayKey: String,
        knownKeys: Set<String>
    ): List<Map<String, JsonElement>> = runCatching {
        val root = json.parseToJsonElement(raw).jsonObject
        val array = root[arrayKey] as? JsonArray ?: return emptyList()
        array.map { element -> element.jsonObject.filterKeys { it !in knownKeys } }
    }.getOrDefault(emptyList())

    /** Writes unknown fields back into each object in [arrayKey], keeping known keys as encoded. */
    fun mergeExtrasByIndex(
        raw: String,
        arrayKey: String,
        knownKeys: Set<String>,
        extrasByIndex: List<Map<String, JsonElement>>
    ): String {
        if (extrasByIndex.all { it.isEmpty() }) return raw
        return runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val array = root[arrayKey] as? JsonArray ?: return raw
            val merged = JsonArray(array.mapIndexed { index, element ->
                val extra = extrasByIndex.getOrNull(index).orEmpty()
                if (extra.isEmpty()) return@mapIndexed element
                val obj = element.jsonObject
                JsonObject(obj + extra.filterKeys { it !in obj && it !in knownKeys })
            })
            JsonObject(root + (arrayKey to merged)).toString()
        }.getOrDefault(raw)
    }
}
