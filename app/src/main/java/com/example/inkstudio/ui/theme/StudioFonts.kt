package com.example.inkstudio.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.inkstudio.R
import java.util.Locale

/**
 * Local bundled Google Fonts resolved from res/font/ (no network downloads at runtime).
 * Single-weight families let Compose synthesize bold weights cleanly on canvas and previews.
 */
object StudioFonts {
    val PlusJakartaSans = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
    val Inter = FontFamily(Font(R.font.inter, FontWeight.Normal))
    val Roboto = FontFamily(Font(R.font.roboto, FontWeight.Normal))
    val OpenSans = FontFamily(Font(R.font.open_sans, FontWeight.Normal))
    val DmSans = FontFamily(Font(R.font.dm_sans, FontWeight.Normal))
    val Poppins = FontFamily(Font(R.font.poppins, FontWeight.Normal))
    val Manrope = FontFamily(Font(R.font.manrope, FontWeight.Normal))
    val Montserrat = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
    val SpaceGrotesk = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
    val Outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))
    val BebasNeue = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
    val Syne = FontFamily(Font(R.font.syne, FontWeight.Normal))
    val Righteous = FontFamily(Font(R.font.righteous, FontWeight.Normal))
    val PlayfairDisplay = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
    val Lora = FontFamily(Font(R.font.lora, FontWeight.Normal))
    val Merriweather = FontFamily(Font(R.font.merriweather, FontWeight.Normal))
    val Fraunces = FontFamily(Font(R.font.fraunces, FontWeight.Normal))
    val CormorantGaramond = FontFamily(Font(R.font.cormorant_garamond, FontWeight.Normal))
    val Pacifico = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
    val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
    val RobotoMono = FontFamily(Font(R.font.roboto_mono, FontWeight.Normal))
    val IbmPlexMono = FontFamily(Font(R.font.ibm_plex_mono, FontWeight.Normal))

    /** Phase G7: true when the app bundles a font for this family name. */
    fun isKnown(name: String): Boolean = when (name.trim().lowercase(Locale.US)) {
        "", "sans", "system", "default",
        "plus jakarta sans", "jakarta", "jakarta sans", "inter", "roboto", "open sans", "dm sans",
        "poppins", "manrope", "montserrat", "space grotesk", "outfit", "bebas neue", "syne",
        "righteous", "playfair display", "playfair", "lora", "merriweather", "fraunces",
        "cormorant garamond", "cormorant", "pacifico", "jetbrains mono", "mono", "monospace",
        "roboto mono", "ibm plex mono", "serif", "cursive" -> true
        else -> false
    }

    fun resolve(name: String): FontFamily = when (name.trim().lowercase(Locale.US)) {
        "plus jakarta sans", "jakarta", "jakarta sans" -> PlusJakartaSans
        "inter" -> Inter
        "roboto" -> Roboto
        "open sans" -> OpenSans
        "dm sans" -> DmSans
        "poppins" -> Poppins
        "manrope" -> Manrope
        "montserrat" -> Montserrat
        "space grotesk" -> SpaceGrotesk
        "outfit" -> Outfit
        "bebas neue" -> BebasNeue
        "syne" -> Syne
        "righteous" -> Righteous
        "playfair display", "playfair" -> PlayfairDisplay
        "lora" -> Lora
        "merriweather" -> Merriweather
        "fraunces" -> Fraunces
        "cormorant garamond", "cormorant" -> CormorantGaramond
        "pacifico" -> Pacifico
        "jetbrains mono", "mono", "monospace" -> JetBrainsMono
        "roboto mono" -> RobotoMono
        "ibm plex mono" -> IbmPlexMono
        "serif" -> FontFamily.Serif
        "cursive" -> FontFamily.Cursive
        else -> PlusJakartaSans
    }
}
