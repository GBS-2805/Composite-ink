package com.example.inkstudio.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.R
import com.example.inkstudio.data.WheelPalette

/**
 * Surface and accent values come from the native mockups
 * (`public/mockups/native`). The shared accent token switches with the wheel
 * style: purple wheels use the mockup lavender exactly, thermal wheels use the
 * app amber/orange family on both dark and light surfaces.
 */
object StudioColors {
    val StudioDarkBg = Color(0xFF0A0A0C)
    val StudioDarkSurface = Color(0xFF18181B)
    val StudioDarkSurface2 = Color(0xFF202024)
    val StudioDarkInk = Color(0xFFF2EEE6)
    val StudioDarkMuted = Color(0xFFA09CA6)

    val StudioLightBg = Color(0xFFEFECE4)
    val StudioLightSurface = Color(0xFFFFFFFF)
    val StudioLightSurface2 = Color(0xFFF6F3EC)
    val StudioLightInk = Color(0xFF121211)
    val StudioLightMuted = Color(0xFF5A5650)

    val PhotoLightPaper = Color(0xFFF3EFE6)
    val PhotoBenchPaper = Color(0xFFF7F5EF)

    val Amber = Color(0xFFF59E0B)
    val AmberInk = Color(0xFF1A1206)
    val AmberTextLight = Color(0xFFB45309)

    /** Exact accents read from public/mockups/native/_sheet.css and editor.html. */
    val MockupLav = Color(0xFFE2B6F6)
    val MockupLavLight = Color(0xFFB583CE)
    val MockupLavInk = Color(0xFF24152E)
    val MockupLavInkLight = Color(0xFF2A1735)
    val MockupOrange = Color(0xFFFF6A2B)
    val MockupOrangeLight = Color(0xFFE75911)
    val MockupOrangeInk = Color(0xFF190D06)
    val MockupOrangeInkLight = Color(0xFF1B0D05)
    val MockupCobalt = Color(0xFF638BFF)
    val MockupCobaltLight = Color(0xFF2457D6)
    val MockupCobaltInk = Color(0xFF08102A)

    /** Legacy names kept so existing screens and swatches still compile. */
    val PrimaryOrange = Amber
    val ThermalCyan = Color(0xFF59B8EB)
    val ThermalCobalt = MockupCobalt
    val ThermalGold = Color(0xFFFAD147)
    val ThermalRedHot = Color(0xFFFF4D1A)
    val ThermalPinkRim = Color(0xFFF53D6E)
    val DangerRose = Color(0xFFF43F5E)
    val SmartGuidePink = Color(0xFFEC4899)
}

/**
 * Canvas chrome colours that follow the active wheel palette, read from the web
 * VectorCanvas.tsx (selAccent, polygon handle, bezier handles, anchor squares).
 */
object WheelChrome {
    val GooSelection = Color(0xFFC98FE0)
    val ThermalSelection = Color(0xFFFB4F8F)
    val PolygonHandle = Color(0xFFFF4D1A)
    val AnchorStroke = Color(0xFF2563EB)
    val SwapIconStroke = Color(0xFFA78BFA)
    val StaticBadge = Color(0xFFFBBF24)

    fun selectionAccent(palette: WheelPalette): Color =
        if (palette == WheelPalette.THERMAL) ThermalSelection else GooSelection

    fun accent(palette: WheelPalette, dark: Boolean): Color = when (palette) {
        WheelPalette.GOO -> if (dark) StudioColors.MockupLav else StudioColors.MockupLavLight
        WheelPalette.THERMAL -> if (dark) StudioColors.Amber else StudioColors.AmberTextLight
    }
}

val PhotoBenchPaper = StudioColors.PhotoBenchPaper
val PhotoLightPaper = StudioColors.PhotoLightPaper

// Same single-face fonts the web app bundles (/fonts/*.ttf, weight 400). Web
// declares one 400 face and lets the browser thicken bold runs, so listing the
// file under the bold weights here would stop Compose from synthesising them.
// With one Normal face, FontSynthesis.Weight fakes bold at 600+ with the 400
// advances, matching the web's faux-bold widths and stroke.
val Jakarta = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))

val Mono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

private val BaseDarkPalette = darkColorScheme(
    secondary = StudioColors.MockupOrange,
    onSecondary = StudioColors.MockupOrangeInk,
    tertiary = StudioColors.MockupCobalt,
    onTertiary = StudioColors.MockupCobaltInk,
    background = StudioColors.StudioDarkBg,
    onBackground = StudioColors.StudioDarkInk,
    surface = StudioColors.StudioDarkSurface,
    onSurface = StudioColors.StudioDarkInk,
    surfaceVariant = StudioColors.StudioDarkSurface2,
    onSurfaceVariant = StudioColors.StudioDarkMuted,
    secondaryContainer = Color(0x2EFF6A2B),
    onSecondaryContainer = StudioColors.StudioDarkInk,
    tertiaryContainer = Color(0x2E638BFF),
    onTertiaryContainer = StudioColors.MockupCobalt,
    outline = Color(0x21F2EEE6),
    error = StudioColors.DangerRose
)

private val BaseLightPalette = lightColorScheme(
    secondary = StudioColors.MockupOrangeLight,
    onSecondary = StudioColors.MockupOrangeInkLight,
    tertiary = StudioColors.MockupCobaltLight,
    onTertiary = StudioColors.MockupCobaltInk,
    background = StudioColors.StudioLightBg,
    onBackground = StudioColors.StudioLightInk,
    surface = StudioColors.StudioLightSurface,
    onSurface = StudioColors.StudioLightInk,
    surfaceVariant = StudioColors.StudioLightSurface2,
    onSurfaceVariant = StudioColors.StudioLightMuted,
    secondaryContainer = Color(0x2EE75911),
    onSecondaryContainer = StudioColors.StudioLightInk,
    tertiaryContainer = Color(0x2E2457D6),
    onTertiaryContainer = StudioColors.MockupCobaltLight,
    outline = Color(0x24121211),
    error = StudioColors.DangerRose
)

/** Purple-wheel accent: the exact lavender in public/mockups/native/_sheet.css. */
private val PurpleDarkPalette = BaseDarkPalette.copy(
    primary = StudioColors.MockupLav,
    onPrimary = StudioColors.MockupLavInk,
    primaryContainer = Color(0x24E2B6F6),
    onPrimaryContainer = StudioColors.MockupLav
)

private val PurpleLightPalette = BaseLightPalette.copy(
    primary = StudioColors.MockupLavLight,
    onPrimary = StudioColors.MockupLavInkLight,
    primaryContainer = Color(0x33B583CE),
    onPrimaryContainer = StudioColors.MockupLavLight
)

/** Thermal-wheel accent: the app's amber/orange family, readable on both surfaces. */
private val ThermalDarkPalette = BaseDarkPalette.copy(
    primary = StudioColors.Amber,
    onPrimary = StudioColors.AmberInk,
    primaryContainer = Color(0x33F59E0B),
    onPrimaryContainer = StudioColors.Amber
)

private val ThermalLightPalette = BaseLightPalette.copy(
    primary = StudioColors.AmberTextLight,
    onPrimary = Color.White,
    primaryContainer = Color(0x33B45309),
    onPrimaryContainer = StudioColors.AmberTextLight
)

private val HighContrastDarkPalette = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFFFFFFFF),
    outline = Color(0xFFFFFFFF),
    error = Color(0xFFFFFF00)
)

private val HighContrastLightPalette = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF000000),
    outline = Color(0xFF000000),
    error = Color(0xFF0000FF)
)

val InkTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.8).sp
    ),
    titleMedium = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.2).sp
    ),
    // Text() defaults to bodyLarge. Material's default 0.5 sp letter-spacing made
    // every panel label ~3–5 % wider than the web's letter-spacing: normal.
    // Leave lineHeight unspecified: Text() calls that override fontSize but not
    // lineHeight then use natural font leading instead of a 24 sp line box.
    bodyLarge = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Mono,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Mono,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        lineHeight = 11.sp,
        letterSpacing = 0.5.sp
    )
)

val InkShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(13.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun InkStudioTheme(
    darkTheme: Boolean,
    wheelPalette: WheelPalette = WheelPalette.GOO,
    highContrast: Boolean = false,
    colorBlindMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (highContrast) {
        if (darkTheme) HighContrastDarkPalette else HighContrastLightPalette
    } else when (wheelPalette) {
        WheelPalette.GOO -> if (darkTheme) PurpleDarkPalette else PurpleLightPalette
        WheelPalette.THERMAL -> if (darkTheme) ThermalDarkPalette else ThermalLightPalette
    }
    // Colour-blind safe: avoid red/green pairs for error indication.
    val finalScheme = if (colorBlindMode) colorScheme.copy(error = Color(0xFF2563EB)) else colorScheme
    MaterialTheme(
        colorScheme = finalScheme,
        typography = InkTypography,
        shapes = InkShapes,
        content = content
    )
}

fun parseHexColor(hex: String?, fallback: Color = StudioColors.MockupOrange): Color {
    if (hex.isNullOrBlank() || hex.equals("transparent", ignoreCase = true)) {
        return Color.Transparent
    }
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Throwable) {
        fallback
    }
}

fun Color.toHexString(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}
