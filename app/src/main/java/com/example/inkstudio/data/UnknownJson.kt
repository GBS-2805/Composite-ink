package com.example.inkstudio.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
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
}
