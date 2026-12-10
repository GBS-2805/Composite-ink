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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object StudioColors {
    val StudioDarkBg = Color(0xFF0D0D0F)
    val StudioDarkSurface = Color(0xFF161619)
    val StudioDarkSurface2 = Color(0xFF1E1E22)
    val StudioDarkInk = Color(0xFFF4EFE6)
    val StudioDarkMuted = Color(0xFFA1A1AA)

    val StudioLightBg = Color(0xFFECEEF2)
    val StudioLightSurface = Color(0xFFFFFFFF)
    val StudioLightSurface2 = Color(0xFFF4F4F5)
    val StudioLightInk = Color(0xFF13151A)
    val StudioLightMuted = Color(0xFF64748B)

    val PrimaryOrange = Color(0xFFEB631B)
    val ThermalCyan = Color(0xFF59B8EB)
    val ThermalCobalt = Color(0xFF296BE6)
    val ThermalGold = Color(0xFFFAD147)
    val ThermalRedHot = Color(0xFFFF4D1A)
    val ThermalPinkRim = Color(0xFFF53D6E)
    val DangerRose = Color(0xFFF43F5E)
    val SmartGuidePink = Color(0xFFEC4899)
}

private val DarkPalette = darkColorScheme(
    primary = StudioColors.PrimaryOrange,
    onPrimary = StudioColors.StudioLightInk,
    secondary = StudioColors.ThermalCyan,
    onSecondary = StudioColors.StudioDarkBg,
    tertiary = StudioColors.ThermalGold,
    background = StudioColors.StudioDarkBg,
    onBackground = StudioColors.StudioDarkInk,
    surface = StudioColors.StudioDarkSurface,
    onSurface = StudioColors.StudioDarkInk,
    surfaceVariant = StudioColors.StudioDarkSurface2,
    onSurfaceVariant = StudioColors.StudioDarkMuted,
    outline = Color(0x33FFFFFF),
    error = StudioColors.DangerRose
)

private val LightPalette = lightColorScheme(
    primary = StudioColors.PrimaryOrange,
    onPrimary = Color.White,
    secondary = StudioColors.ThermalCobalt,
    onSecondary = Color.White,
    tertiary = StudioColors.ThermalGold,
    background = StudioColors.StudioLightBg,
    onBackground = StudioColors.StudioLightInk,
    surface = StudioColors.StudioLightSurface,
    onSurface = StudioColors.StudioLightInk,
    surfaceVariant = StudioColors.StudioLightSurface2,
    onSurfaceVariant = StudioColors.StudioLightMuted,
    outline = Color(0xFFD4D4D8),
    error = StudioColors.DangerRose
)

val InkTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp
    )
)

val InkShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp)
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

fun parseHexColor(hex: String?, fallback: Color = Color(0xFFEB631B)): Color {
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
