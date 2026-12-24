package com.example.inkstudio.engine

import android.content.Context
import com.example.inkstudio.R
import com.tom_roush.fontbox.ttf.TTFParser
import com.tom_roush.fontbox.ttf.TrueTypeFont
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads the bundled Google font TrueType files for [TextOutliner] and for
 * PDF vector export. Fonts are cached; a missing or broken font gives null and
 * the caller falls back to a built-in PDF font.
 */
object FontFiles {

    private val cache = ConcurrentHashMap<String, TrueTypeFont>()
    private val failed = ConcurrentHashMap.newKeySet<String>()

    fun fontResId(family: String): Int = when (family.trim().lowercase(Locale.US)) {
        "plus jakarta sans", "jakarta", "jakarta sans" -> R.font.plus_jakarta_sans
        "inter" -> R.font.inter
        "roboto" -> R.font.roboto
        "open sans" -> R.font.open_sans
        "dm sans" -> R.font.dm_sans
        "poppins" -> R.font.poppins
        "manrope" -> R.font.manrope
        "montserrat" -> R.font.montserrat
        "space grotesk" -> R.font.space_grotesk
        "outfit" -> R.font.outfit
        "bebas neue" -> R.font.bebas_neue
        "syne" -> R.font.syne
        "righteous" -> R.font.righteous
        "pacifico" -> R.font.pacifico
        "playfair display", "playfair" -> R.font.playfair_display
        "lora" -> R.font.lora
        "merriweather" -> R.font.merriweather
        "fraunces" -> R.font.fraunces
        "cormorant garamond", "cormorant" -> R.font.cormorant_garamond
        "jetbrains mono", "mono", "monospace" -> R.font.jetbrains_mono
        "roboto mono" -> R.font.roboto_mono
        "ibm plex mono" -> R.font.ibm_plex_mono
        "serif" -> R.font.lora
        "cursive" -> R.font.pacifico
        else -> R.font.plus_jakarta_sans
    }

    fun trueTypeFont(context: Context, family: String): TrueTypeFont? {
        val id = fontResId(family)
        val key = id.toString()
        cache[key]?.let { return it }
        if (key in failed) return null
        return runCatching {
            context.applicationContext.resources.openRawResource(id).use { stream ->
                TTFParser().parse(stream)
            }
        }.onSuccess { font ->
            cache[key] = font
        }.onFailure {
            failed.add(key)
        }.getOrNull()
    }
}
