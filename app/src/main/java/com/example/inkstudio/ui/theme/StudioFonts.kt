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
    val Montserrat = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
    val SpaceGrotesk = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
    val Outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))
    val PlayfairDisplay = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
    val Lora = FontFamily(Font(R.font.lora, FontWeight.Normal))
    val Pacifico = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
    val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
    val RobotoMono = FontFamily(Font(R.font.roboto_mono, FontWeight.Normal))

    fun resolve(name: String): FontFamily = when (name.trim().lowercase(Locale.US)) {
        "plus jakarta sans", "jakarta", "jakarta sans" -> PlusJakartaSans
        "inter" -> Inter
        "montserrat" -> Montserrat
        "space grotesk" -> SpaceGrotesk
        "outfit" -> Outfit
        "playfair display", "playfair" -> PlayfairDisplay
        "lora" -> Lora
        "pacifico" -> Pacifico
        "jetbrains mono", "mono", "monospace" -> JetBrainsMono
        "roboto mono" -> RobotoMono
        "serif" -> FontFamily.Serif
        "cursive" -> FontFamily.Cursive
        else -> PlusJakartaSans
    }
}
