package com.example.inkstudio.engine

import android.content.Context
import com.example.inkstudio.R
import com.tom_roush.fontbox.ttf.TTFParser
import com.tom_roush.fontbox.ttf.TrueTypeFont
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Loads the bundled Google font TrueType files for [TextOutliner] and for
 * PDF vector export. Fonts are cached; a missing or broken font gives null and
 * the caller falls back to a built-in PDF font.
 *
 * Plus Jakarta Sans and JetBrains Mono are variable fonts. FontBox cannot apply
 * the `wght` axis, so the export uses static instances of those fonts, one file
 * per designed weight (the nearest weight is used for other values).
 */
object FontFiles {

    private val jakartaWeights = mapOf(
        200 to R.font.plus_jakarta_sans_w200,
        300 to R.font.plus_jakarta_sans_w300,
        400 to R.font.plus_jakarta_sans_w400,
        500 to R.font.plus_jakarta_sans_w500,
        600 to R.font.plus_jakarta_sans_w600,
        700 to R.font.plus_jakarta_sans_w700,
        800 to R.font.plus_jakarta_sans_w800
    )

    private val monoWeights = mapOf(
        100 to R.font.jetbrains_mono_w100,
        200 to R.font.jetbrains_mono_w200,
        300 to R.font.jetbrains_mono_w300,
        400 to R.font.jetbrains_mono_w400,
        500 to R.font.jetbrains_mono_w500,
        600 to R.font.jetbrains_mono_w600,
        700 to R.font.jetbrains_mono_w700,
        800 to R.font.jetbrains_mono_w800
    )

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

    /**
     * True when the family ships several real weights (the two brand fonts).
     * Other families have one 400 file, so the screen fakes bold for weight 600 and up.
     * [usesSynthBold] and [fakeBoldStrokeWidth] hold that rule for canvas, PDF and outlines.
     */
    fun hasRealWeights(family: String): Boolean = when (fontResId(family)) {
        R.font.plus_jakarta_sans, R.font.jetbrains_mono -> true
        else -> false
    }

    /** Canvas rule: a family with only a 400 file gets fake bold from weight 600 up. */
    fun usesSynthBold(family: String, weight: Int): Boolean = !hasRealWeights(family) && weight >= 600

    /**
     * Skia fake bold stroke width for a device text size: text/24 at 9 px and below,
     * text/32 at 36 px and above, interpolated between (SkTextFormatParams.h).
     */
    fun fakeBoldStrokeWidth(size: Float): Float {
        val t = ((size - 9f) / 27f).coerceIn(0f, 1f)
        return size * (1f / 24f + t * (1f / 32f - 1f / 24f))
    }

    /** Resource id of the file that carries [weight] for the family (nearest static weight for brand fonts). */
    private fun weightResId(family: String, weight: Int): Int {
        val baseId = fontResId(family)
        return when (baseId) {
            R.font.plus_jakarta_sans -> nearest(jakartaWeights, weight)
            R.font.jetbrains_mono -> nearest(monoWeights, weight)
            else -> baseId
        }
    }

    private fun nearest(weights: Map<Int, Int>, weight: Int): Int {
        val wanted = weight.coerceIn(100, 900)
        val best = weights.keys.minByOrNull { abs(it - wanted) } ?: 400
        return weights.getValue(best)
    }

    fun trueTypeFont(context: Context, family: String, weight: Int = 400): TrueTypeFont? {
        val id = weightResId(family, weight)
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
