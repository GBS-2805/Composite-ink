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

/**
 * The surface and accent values come from the native mockups
 * (`public/mockups/native`): an ink-black canvas, a #18181B card surface and
 * one amber accent. The mockup's own orange is replaced by the app accent the
 * product uses for actions.
 */
object StudioColors {
    val StudioDarkBg = Color(0xFF0A0A0C)
    val StudioDarkSurface = Color(0xFF18181B)
    val StudioDarkSurface2 = Color(0xFF202024)
    val StudioDarkInk = Color(0xFFF2EEE6)
    val StudioDarkMuted = Color(0xFF8E8A93)

    val StudioLightBg = Color(0xFFEFECE4)
    val StudioLightSurface = Color(0xFFFFFFFF)
    val StudioLightSurface2 = Color(0xFFF6F3EC)
    val StudioLightInk = Color(0xFF121211)
    val StudioLightMuted = Color(0xFF726E67)

    val PhotoLightPaper = Color(0xFFF3EFE6)
    val PhotoBenchPaper = Color(0xFFF7F5EF)

    val Amber = Color(0xFFF59E0B)
    val AmberInk = Color(0xFF1A1206)
    val AmberTextLight = Color(0xFFB45309)

    val MockupLav = Color(0xFFE2B6F6)
    val MockupCobalt = Color(0xFF638BFF)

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

val PhotoBenchPaper = StudioColors.PhotoBenchPaper
val PhotoLightPaper = StudioColors.PhotoLightPaper

val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val Mono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

private val DarkPalette = darkColorScheme(
    primary = StudioColors.Amber,
    onPrimary = StudioColors.AmberInk,
    secondary = StudioColors.MockupCobalt,
    onSecondary = Color(0xFF08102A),
    tertiary = StudioColors.MockupLav,
    onTertiary = Color(0xFF24152E),
    background = StudioColors.StudioDarkBg,
    onBackground = StudioColors.StudioDarkInk,
    surface = StudioColors.StudioDarkSurface,
    onSurface = StudioColors.StudioDarkInk,
    surfaceVariant = StudioColors.StudioDarkSurface2,
    onSurfaceVariant = StudioColors.StudioDarkMuted,
    secondaryContainer = Color(0x2EF59E0B),
    onSecondaryContainer = StudioColors.StudioDarkInk,
    primaryContainer = Color(0x24F59E0B),
    onPrimaryContainer = StudioColors.Amber,
    outline = Color(0x21F2EEE6),
    error = StudioColors.DangerRose
)

private val LightPalette = lightColorScheme(
    primary = StudioColors.Amber,
    onPrimary = StudioColors.AmberInk,
    secondary = StudioColors.MockupCobalt,
    onSecondary = Color.White,
    tertiary = Color(0xFFB583CE),
    onTertiary = Color(0xFF2A1735),
    background = StudioColors.StudioLightBg,
    onBackground = StudioColors.StudioLightInk,
    surface = StudioColors.StudioLightSurface,
    onSurface = StudioColors.StudioLightInk,
    surfaceVariant = StudioColors.StudioLightSurface2,
    onSurfaceVariant = StudioColors.StudioLightMuted,
    secondaryContainer = Color(0x2EF59E0B),
    onSecondaryContainer = StudioColors.StudioLightInk,
    primaryContainer = Color(0x33F59E0B),
    onPrimaryContainer = StudioColors.AmberTextLight,
    outline = Color(0x24121211),
    error = StudioColors.DangerRose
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
    bodyMedium = TextStyle(
        fontFamily = Jakarta,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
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
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkPalette else LightPalette,
        typography = InkTypography,
        shapes = InkShapes,
        content = content
    )
}

fun parseHexColor(hex: String?, fallback: Color = StudioColors.Amber): Color {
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
