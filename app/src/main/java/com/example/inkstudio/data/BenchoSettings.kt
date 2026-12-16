package com.example.inkstudio.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class BenchoProp(
    val name: String = "",
    val label: String = "",
    val kind: String = "",
    val options: List<String> = emptyList()
)

@Serializable
data class BenchoSwatch(
    val key: String,
    val label: String,
    val cssVar: String = "",
    val hex: String = "#000000"
)

@Serializable
data class BenchoSpec(
    val name: String = "",
    val desc: String = "",
    val cat: String = "",
    val props: List<BenchoProp> = emptyList(),
    val swatches: List<BenchoSwatch> = emptyList(),
    val colorDefaults: Map<String, JsonElement> = emptyMap(),
    val exportName: String = ""
)

/** Reads the bundled Bencho block settings (name, category, props, swatches). */
object BenchoSettings {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    @Volatile private var cache: Map<String, BenchoSpec>? = null

    private fun all(context: Context): Map<String, BenchoSpec> {
        cache?.let { return it }
        val loaded = try {
            val raw = context.applicationContext.assets.open("bencho_settings.json")
                .bufferedReader().use { it.readText() }
            json.decodeFromString<Map<String, BenchoSpec>>(raw)
        } catch (_: Throwable) {
            emptyMap()
        }
        cache = loaded
        return loaded
    }

    fun spec(context: Context, block: String?): BenchoSpec? {
        if (block.isNullOrBlank()) return null
        val key = block.removePrefix("bencho-")
        return all(context)[key] ?: all(context)[block]
    }

    fun colorProps(spec: BenchoSpec): List<BenchoProp> = spec.props.filter { it.kind == "color" }

    fun paletteProps(spec: BenchoSpec): List<BenchoProp> =
        spec.props.filter { it.name in setOf("colors", "palette", "confetti") }

    fun hasColorPanel(spec: BenchoSpec?): Boolean =
        spec != null && (spec.swatches.isNotEmpty() || spec.props.any {
            it.kind == "color" || it.name in setOf("colors", "palette", "confetti")
        })

    private fun swatchHex(spec: BenchoSpec, key: String, overrides: Map<String, String>): String? {
        val ov = overrides[key]
        if (ov != null && HEX6.matches(ov)) return ov
        return spec.swatches.firstOrNull { it.key == key }?.hex
    }

    fun defaultColor(spec: BenchoSpec, prop: BenchoProp, overrides: Map<String, String>): String? {
        val raw = spec.colorDefaults[prop.name] ?: return null
        return when (raw) {
            is JsonPrimitive -> raw.contentOrNull
            is JsonObject -> (raw["swatch"] as? JsonPrimitive)?.contentOrNull?.let { swatchHex(spec, it, overrides) }
            else -> null
        }
    }

    /** CSS custom properties from swatch overrides, matching web BenchoLayer.tsx. */
    fun cssVars(spec: BenchoSpec?, overrides: Map<String, String>): Map<String, String> {
        if (spec == null) return emptyMap()
        val out = LinkedHashMap<String, String>()
        spec.swatches.forEach { sw ->
            val c = overrides[sw.key]
            if (c != null && HEX6.matches(c)) {
                sw.cssVar.split(' ', '\t', '\n').filter { it.isNotBlank() }.forEach { out[it] = c }
            }
        }
        // Wake slider's Lit color prop drives the lit bar color in the component.
        overrides["litColor"]?.takeIf { HEX6.matches(it) }?.let { out["--wks-lit"] = it }
        return out
    }

    private val HEX6 = Regex("^#[0-9a-fA-F]{6}$")
}
