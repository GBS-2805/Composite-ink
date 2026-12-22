package com.example.inkstudio.ui.sheets

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/* ---------- colour model helpers: HEX, RGB and CMYK stay in sync ---------- */

internal data class PickerRgb(val r: Int, val g: Int, val b: Int)
internal data class PickerCmyk(val c: Int, val m: Int, val y: Int, val k: Int)

/** Pure conversions below so they can be unit tested without Android. */
internal fun pickerHexFromRgb(rgb: PickerRgb): String = String.format(
    Locale.US, "#%02X%02X%02X",
    rgb.r.coerceIn(0, 255), rgb.g.coerceIn(0, 255), rgb.b.coerceIn(0, 255)
)

/** Parses `#RRGGBB`, `RRGGBB` or `#RGB`. Returns null for anything else. */
internal fun pickerRgbFromHex(hex: String): PickerRgb? {
    val s = hex.trim().removePrefix("#")
    val full = when (s.length) {
        3 -> s.map { "$it$it" }.joinToString("")
        6 -> s
        else -> return null
    }
    if (!full.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return PickerRgb(
        full.substring(0, 2).toInt(16),
        full.substring(2, 4).toInt(16),
        full.substring(4, 6).toInt(16)
    )
}

internal fun pickerHex(color: Color): String = pickerHexFromRgb(pickerRgb(color))

internal fun pickerRgb(color: Color): PickerRgb = PickerRgb(
    (color.red * 255f).roundToInt().coerceIn(0, 255),
    (color.green * 255f).roundToInt().coerceIn(0, 255),
    (color.blue * 255f).roundToInt().coerceIn(0, 255)
)

internal fun pickerColor(rgb: PickerRgb): Color = Color(
    rgb.r.coerceIn(0, 255) / 255f,
    rgb.g.coerceIn(0, 255) / 255f,
    rgb.b.coerceIn(0, 255) / 255f,
    1f
)

internal fun pickerCmyk(rgb: PickerRgb): PickerCmyk {
    val r = rgb.r.coerceIn(0, 255) / 255f
    val g = rgb.g.coerceIn(0, 255) / 255f
    val b = rgb.b.coerceIn(0, 255) / 255f
    val k = 1f - max(r, max(g, b))
    if (k >= 0.9999f) return PickerCmyk(0, 0, 0, 100)
    val d = 1f - k
    return PickerCmyk(
        ((1f - r - k) / d * 100f).roundToInt().coerceIn(0, 100),
        ((1f - g - k) / d * 100f).roundToInt().coerceIn(0, 100),
        ((1f - b - k) / d * 100f).roundToInt().coerceIn(0, 100),
        (k * 100f).roundToInt().coerceIn(0, 100)
    )
}

internal fun pickerRgbFromCmyk(cmyk: PickerCmyk): PickerRgb {
    val c = cmyk.c.coerceIn(0, 100) / 100f
    val m = cmyk.m.coerceIn(0, 100) / 100f
    val y = cmyk.y.coerceIn(0, 100) / 100f
    val k = cmyk.k.coerceIn(0, 100) / 100f
    return PickerRgb(
        ((1f - c) * (1f - k) * 255f).roundToInt().coerceIn(0, 255),
        ((1f - m) * (1f - k) * 255f).roundToInt().coerceIn(0, 255),
        ((1f - y) * (1f - k) * 255f).roundToInt().coerceIn(0, 255)
    )
}

internal fun pickerColor(cmyk: PickerCmyk): Color = pickerColor(pickerRgbFromCmyk(cmyk))

/** HSV with hue in degrees [0, 360), saturation and value in [0, 1]. */
internal fun pickerHsv(rgb: PickerRgb): Triple<Float, Float, Float> {
    val r = rgb.r.coerceIn(0, 255) / 255f
    val g = rgb.g.coerceIn(0, 255) / 255f
    val b = rgb.b.coerceIn(0, 255) / 255f
    val mx = max(r, max(g, b))
    val mn = min(r, min(g, b))
    val d = mx - mn
    val h = when {
        d <= 0f -> 0f
        mx == r -> 60f * (((g - b) / d) % 6f)
        mx == g -> 60f * (((b - r) / d) + 2f)
        else -> 60f * (((r - g) / d) + 4f)
    }
    val hue = if (h < 0f) h + 360f else h
    val sat = if (mx <= 0f) 0f else d / mx
    return Triple(hue, sat, mx)
}

internal fun pickerHsv(color: Color): Triple<Float, Float, Float> = pickerHsv(pickerRgb(color))

internal fun pickerRgbFromHsv(hue: Float, sat: Float, value: Float): PickerRgb {
    val h = ((hue % 360f) + 360f) % 360f
    val s = sat.coerceIn(0f, 1f)
    val v = value.coerceIn(0f, 1f)
    val c = v * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return PickerRgb(
        ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
        ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
        ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    )
}

internal fun pickerHsvToArgb(hue: Float, sat: Float, value: Float): Int {
    val rgb = pickerRgbFromHsv(hue, sat, value)
    return (0xFF shl 24) or (rgb.r shl 16) or (rgb.g shl 8) or rgb.b
}

private fun pickerContrastInk(color: Color): Color {
    val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (lum > 0.55f) Color(0xFF101013) else Color(0xFFFFFFFF)
}

internal val SHEET_COLOR_PRESETS = listOf(
    // Mockup 25: ten Ink presets.
    "#171614", "#F3EFE6", "#E2B6F6", "#FF6A2B", "#F59E0B",
    "#638BFF", "#FF6B7A", "#34C759", "#7B3FA6", "#8E8A93"
)

/**
 * Sheet colour picker (mockup 25): a bottom sheet with the current swatch and HEX on
 * top, a shade pad (saturation x brightness), a hue bar, ten Ink presets and a pinned
 * Apply fill. RGB / CMYK stay reachable behind "More values". Close or Back cancels.
 */
@Composable
internal fun SheetColorPickerDialog(
    target: ColorPickTarget,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    /** Layer opacity 0..1 when the caller can change it; shows the OPACITY slider. */
    alpha: Float? = null,
    onAlphaChange: ((Float) -> Unit)? = null,
    /** Arm the canvas eyedropper; shows the Pick button when set. */
    onStartPick: (() -> Unit)? = null
) {
    val initial = colorFromHex(target.current, Color(0xFF7C6CFF))
    val startHsv = remember(target.current) { pickerHsv(initial) }
    var hue by remember(target.current) { mutableStateOf(startHsv.first) }
    var sat by remember(target.current) { mutableStateOf(startHsv.second) }
    var value by remember(target.current) { mutableStateOf(startHsv.third) }
    val color = if (sat <= 0.0001f) Color(value, value, value, 1f)
        else Color.hsv(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f), 1f)
    val hex = pickerHex(color)
    val rgb = pickerRgb(color)
    val cmyk = pickerCmyk(rgb)
    val hexRegex = remember { Regex("^#[0-9a-fA-F]{6}$") }
    val hueColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f, 1f)

    var model by remember { mutableStateOf(0) } // 0 HEX, 1 RGB, 2 CMYK
    var moreValues by remember { mutableStateOf(false) }
    // Local slider value while dragging; follows the caller's alpha when it changes.
    var alphaDraft by remember(alpha) { mutableStateOf(alpha ?: 1f) }
    val showOpacity = alpha != null && onAlphaChange != null

    // Text fields follow the picker; typed values set the picker.
    var hexText by remember { mutableStateOf(hex) }
    var rText by remember { mutableStateOf(rgb.r.toString()) }
    var gText by remember { mutableStateOf(rgb.g.toString()) }
    var bText by remember { mutableStateOf(rgb.b.toString()) }
    var cText by remember { mutableStateOf(cmyk.c.toString()) }
    var mText by remember { mutableStateOf(cmyk.m.toString()) }
    var yText by remember { mutableStateOf(cmyk.y.toString()) }
    var kText by remember { mutableStateOf(cmyk.k.toString()) }

    LaunchedEffect(hex) {
        val norm = normalizeHexInput(hexText).lowercase(Locale.US)
        if (norm != hex.lowercase(Locale.US)) hexText = hex.uppercase(Locale.US)
        if (rText != rgb.r.toString()) rText = rgb.r.toString()
        if (gText != rgb.g.toString()) gText = rgb.g.toString()
        if (bText != rgb.b.toString()) bText = rgb.b.toString()
        if (cText != cmyk.c.toString()) cText = cmyk.c.toString()
        if (mText != cmyk.m.toString()) mText = cmyk.m.toString()
        if (yText != cmyk.y.toString()) yText = cmyk.y.toString()
        if (kText != cmyk.k.toString()) kText = cmyk.k.toString()
    }
    fun setColor(next: Color) {
        val h = pickerHsv(next)
        hue = h.first
        sat = h.second
        value = h.third
    }
    val valid = hexRegex.matches(normalizeHexInput(hexText))
    val commit: () -> Unit = {
        if (valid) onPick(normalizeHexInput(hexText).lowercase(Locale.US))
    }
    val sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x8F000000)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.93f)
                    .clip(sheetShape)
                    .background(PC.surface)
                    .border(1.dp, PC.line, sheetShape)
                    .testTag("color_picker_dialog")
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(PC.lineStrong)
                    )
                }

                // Header: overline "Fill colour" + the picked target ("Card fill").
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                        Text(
                            text = "Fill colour".uppercase(Locale.US),
                            fontFamily = Mono,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Medium,
                            color = PC.textMuted,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = target.label,
                            fontFamily = Jakarta,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PC.textInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onDismiss)
                            .semantics { contentDescription = "Close color picker" }
                            .testTag("color_picker_close"),
                        contentAlignment = Alignment.Center
                    ) { WebGlyph("x", 18.dp, PC.textMuted) }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    // Current colour: swatch + live hex + kind.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(color)
                                .border(1.dp, PC.lineStrong, RoundedCornerShape(14.dp))
                                .testTag("color_picker_swatch")
                        )
                        Column(Modifier.weight(1f).widthIn(min = 0.dp)) {
                            Text(
                                text = hex.uppercase(Locale.US),
                                fontFamily = Mono,
                                fontSize = 15.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = PC.textInk,
                                modifier = Modifier.testTag("color_picker_live_hex")
                            )
                            Text(
                                text = "${target.label} · ${(value * 100f).roundToInt()}% bright",
                                fontFamily = Jakarta,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = PC.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (onStartPick != null) {
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PC.surface2)
                                    .border(1.dp, PC.lineStrong, RoundedCornerShape(12.dp))
                                    .clickable(onClick = onStartPick)
                                    .padding(horizontal = 12.dp)
                                    .semantics { contentDescription = "Pick colour from the canvas" }
                                    .testTag("color_picker_pick"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Pick",
                                    fontFamily = Jakarta,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PC.textInk
                                )
                            }
                        }
                    }

                    // HEX stays at the top of the sheet.
                    PickerField(
                        label = "HEX",
                        value = hexText,
                        onChange = { raw ->
                            hexText = raw.uppercase(Locale.US).take(9)
                            val norm = normalizeHexInput(hexText)
                            if (hexRegex.matches(norm)) setColor(colorFromHex(norm, Color.Black))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tag = "color_picker_hex",
                        numeric = false
                    )
                    Spacer(Modifier.height(12.dp))

                    // Shade pad: saturation on X, brightness on Y.
                    ColorSectionLabel("SHADE", "SATURATION · BRIGHTNESS")
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, PC.lineStrong, RoundedCornerShape(14.dp))
                            .testTag("color_picker_sv_pad")
                            .semantics { contentDescription = "Shade pad: saturation and brightness" }
                            .pointerInput(Unit) {
                                fun update(p: Offset) {
                                    sat = (p.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    value = (1f - p.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                }
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    update(down.position)
                                    down.consume()
                                    drag(down.id) { change ->
                                        update(change.position)
                                        change.consume()
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
                            drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                            val px = sat.coerceIn(0f, 1f) * size.width
                            val py = (1f - value.coerceIn(0f, 1f)) * size.height
                            drawCircle(Color(0x66000000), radius = 11.dp.toPx(), center = Offset(px, py))
                            drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(px, py))
                            drawCircle(color, radius = 7.dp.toPx(), center = Offset(px, py))
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    // Hue bar.
                    ColorSectionLabel("HUE", "${Math.round(hue).coerceIn(0, 360)}°")
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("color_picker_hue")
                            .semantics { contentDescription = "Hue bar" }
                            .pointerInput(Unit) {
                                fun update(x: Float) {
                                    hue = ((x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 360f)
                                        .coerceIn(0f, 359.99f)
                                }
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    update(down.position.x)
                                    down.consume()
                                    drag(down.id) { change ->
                                        update(change.position.x)
                                        change.consume()
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cy = size.height / 2f
                            val trackH = 14.dp.toPx()
                            val radius = CornerRadius(trackH / 2f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                                        Color.Blue, Color.Magenta, Color.Red
                                    ),
                                    startX = 0f,
                                    endX = size.width
                                ),
                                topLeft = Offset(0f, cy - trackH / 2f),
                                size = Size(size.width, trackH),
                                cornerRadius = radius
                            )
                            drawRoundRect(
                                color = PC.lineStrong,
                                topLeft = Offset(0f, cy - trackH / 2f),
                                size = Size(size.width, trackH),
                                cornerRadius = radius,
                                style = Stroke(1.dp.toPx())
                            )
                            val cx = (hue / 360f).coerceIn(0f, 1f) * size.width
                            drawCircle(Color(0x55000000), radius = 11.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(
                                Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f, 1f),
                                radius = 7.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }
                    }
                    if (showOpacity) {
                        Spacer(Modifier.height(14.dp))
                        ColorSectionLabel("OPACITY", "${(alphaDraft * 100f).roundToInt()}%")
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .testTag("color_picker_opacity")
                                .semantics { contentDescription = "Opacity slider" }
                                .pointerInput(Unit) {
                                    fun update(x: Float) {
                                        val next = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        alphaDraft = next
                                        onAlphaChange?.invoke(next)
                                    }
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        update(down.position.x)
                                        down.consume()
                                        drag(down.id) { change ->
                                            update(change.position.x)
                                            change.consume()
                                        }
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cy = size.height / 2f
                                val trackH = 14.dp.toPx()
                                val radius = CornerRadius(trackH / 2f)
                                // Checker field under the colour shows how transparent the result is.
                                drawRoundRect(
                                    color = Color(0xFF3A3A3F),
                                    topLeft = Offset(0f, cy - trackH / 2f),
                                    size = Size(size.width, trackH),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(color.copy(alpha = 0.08f), color),
                                        startX = 0f,
                                        endX = size.width
                                    ),
                                    topLeft = Offset(0f, cy - trackH / 2f),
                                    size = Size(size.width, trackH),
                                    cornerRadius = radius
                                )
                                drawRoundRect(
                                    color = PC.lineStrong,
                                    topLeft = Offset(0f, cy - trackH / 2f),
                                    size = Size(size.width, trackH),
                                    cornerRadius = radius,
                                    style = Stroke(1.dp.toPx())
                                )
                                val cx = alphaDraft.coerceIn(0f, 1f) * size.width
                                drawCircle(Color(0x55000000), radius = 11.dp.toPx(), center = Offset(cx, cy))
                                drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, cy))
                                drawCircle(color, radius = 7.dp.toPx(), center = Offset(cx, cy))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    // Ten Ink presets.
                    ColorSectionLabel("PRESETS", "INK SET")
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SHEET_COLOR_PRESETS.chunked(5).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                row.forEach { preset ->
                                    val selected = hex.equals(preset, ignoreCase = true)
                                    val swatch = colorFromHex(preset, Color.Black)
                                    val darkOnDark = PC.dark &&
                                        (0.299f * swatch.red + 0.587f * swatch.green + 0.114f * swatch.blue) < 0.25f
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(swatch)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = when {
                                                    selected -> PC.accent
                                                    darkOnDark -> Color(0x80FFFFFF)
                                                    else -> PC.lineStrong
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { setColor(colorFromHex(preset, Color.Black)) }
                                            .testTag("color_pick_${preset.removePrefix("#")}")
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    // RGB / CMYK / HEX fields stay reachable behind one row.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, PC.line, RoundedCornerShape(12.dp))
                            .clickable { moreValues = !moreValues }
                            .padding(horizontal = 12.dp)
                            .testTag("color_picker_more"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (moreValues) "Fewer values" else "More values  ·  RGB / CMYK",
                            fontFamily = Mono,
                            fontSize = 12.sp,
                            letterSpacing = 0.4.sp,
                            fontWeight = FontWeight.Medium,
                            color = PC.textInk,
                            maxLines = 1
                        )
                    }
                    if (moreValues) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PC.card)
                                .border(1.dp, PC.line, RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            listOf("HEX", "RGB", "CMYK").forEachIndexed { i, label ->
                                val on = model == i
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (on) PC.ink else Color.Transparent)
                                        .clickable { model = i }
                                        .testTag("color_picker_model_${label.lowercase(Locale.US)}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = Jakarta,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (on) PC.bg else PC.textMuted
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        when (model) {
                            0 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PickerField(
                                    label = "HEX",
                                    value = hexText,
                                    onChange = { raw ->
                                        hexText = raw.uppercase(Locale.US).take(9)
                                        val norm = normalizeHexInput(hexText)
                                        if (hexRegex.matches(norm)) setColor(colorFromHex(norm, Color.Black))
                                    },
                                    modifier = Modifier.weight(1f),
                                    tag = "color_picker_hex_field",
                                    numeric = false
                                )
                            }
                            1 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PickerField("R", rText, { raw ->
                                    rText = raw.filter { it.isDigit() }.take(3)
                                    rText.toIntOrNull()?.let { r ->
                                        setColor(pickerColor(PickerRgb(r.coerceIn(0, 255), rgb.g, rgb.b)))
                                    }
                                }, Modifier.weight(1f), "color_picker_r")
                                PickerField("G", gText, { raw ->
                                    gText = raw.filter { it.isDigit() }.take(3)
                                    gText.toIntOrNull()?.let { g ->
                                        setColor(pickerColor(PickerRgb(rgb.r, g.coerceIn(0, 255), rgb.b)))
                                    }
                                }, Modifier.weight(1f), "color_picker_g")
                                PickerField("B", bText, { raw ->
                                    bText = raw.filter { it.isDigit() }.take(3)
                                    bText.toIntOrNull()?.let { b ->
                                        setColor(pickerColor(PickerRgb(rgb.r, rgb.g, b.coerceIn(0, 255))))
                                    }
                                }, Modifier.weight(1f), "color_picker_b")
                            }
                            else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PickerField("C", cText, { raw ->
                                    cText = raw.filter { it.isDigit() }.take(3)
                                    cText.toIntOrNull()?.let { setColor(pickerColor(PickerCmyk(it.coerceIn(0, 100), cmyk.m, cmyk.y, cmyk.k))) }
                                }, Modifier.weight(1f), "color_picker_c")
                                PickerField("M", mText, { raw ->
                                    mText = raw.filter { it.isDigit() }.take(3)
                                    mText.toIntOrNull()?.let { setColor(pickerColor(PickerCmyk(cmyk.c, it.coerceIn(0, 100), cmyk.y, cmyk.k))) }
                                }, Modifier.weight(1f), "color_picker_m")
                                PickerField("Y", yText, { raw ->
                                    yText = raw.filter { it.isDigit() }.take(3)
                                    yText.toIntOrNull()?.let { setColor(pickerColor(PickerCmyk(cmyk.c, cmyk.m, it.coerceIn(0, 100), cmyk.k))) }
                                }, Modifier.weight(1f), "color_picker_y")
                                PickerField("K", kText, { raw ->
                                    kText = raw.filter { it.isDigit() }.take(3)
                                    kText.toIntOrNull()?.let { setColor(pickerColor(PickerCmyk(cmyk.c, cmyk.m, cmyk.y, it.coerceIn(0, 100)))) }
                                }, Modifier.weight(1f), "color_picker_k")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Pinned footer: ghost close + filled Apply fill.
                Box(Modifier.fillMaxWidth().height(1.dp).background(PC.line))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, PC.lineStrong, RoundedCornerShape(14.dp))
                            .clickable(onClick = onDismiss)
                            .semantics { contentDescription = "Close color picker" }
                            .testTag("color_picker_cancel"),
                        contentAlignment = Alignment.Center
                    ) { WebGlyph("x", 18.dp, PC.textInk) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (valid) PC.ink else PC.card)
                            .clickable(enabled = valid) { commit() }
                            .testTag("color_picker_apply"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WebGlyph("check", 16.dp, if (valid) PC.bg else PC.textMuted)
                            Text(
                                text = "Apply fill",
                                fontFamily = Jakarta,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (valid) PC.bg else PC.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSectionLabel(title: String, right: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title,
            fontFamily = Mono,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.Medium,
            color = PC.textInk.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = right,
            fontFamily = Mono,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.6.sp,
            color = PC.textMuted,
            maxLines = 1
        )
    }
}
@Composable
private fun PickerField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String,
    numeric: Boolean = true
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(PC.bg)
            .border(1.dp, PC.line, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            fontFamily = Mono,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.7.sp,
            color = PC.textMuted
        )
        Spacer(Modifier.height(2.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = Mono,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = PC.textInk,
                textAlign = TextAlign.Start
            ),
            cursorBrush = SolidColor(PC.accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Small square swatch control that shows a colour row; taps are handled by the row. */
@Composable
internal fun PickerSwatch(
    hex: String?,
    pal: WebSheetPalette,
    size: Dp = 30.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(if (hex != null) colorFromHex(hex, Color.Transparent) else Color.Transparent)
            .border(1.dp, mockLine2(pal), RoundedCornerShape(8.dp))
    )
}
