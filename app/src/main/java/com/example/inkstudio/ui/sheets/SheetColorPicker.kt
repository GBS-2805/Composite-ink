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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
    "#17181A", "#FFFFFF", "#EB631B", "#C9A6E8", "#638BFF", "#F59E0B",
    "#F43F5E", "#10B981", "#06B6D4", "#8B5CF6", "#EC4899", "#94A3B8"
)

/** Full-brightness HSV wheel pixels: hue = angle, saturation = radius. */
private fun makeWheelBitmap(size: Int): ImageBitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    val r = size / 2f
    for (y in 0 until size) {
        for (x in 0 until size) {
            val dx = x + 0.5f - r
            val dy = y + 0.5f - r
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
            pixels[y * size + x] = if (dist > r + 0.5f) {
                0
            } else {
                var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                if (deg < 0f) deg += 360f
                pickerHsvToArgb(deg, (dist / r).coerceIn(0f, 1f), 1f)
            }
        }
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp.asImageBitmap()
}

/**
 * Sheet colour picker: a live HSV wheel (hue around the ring, saturation from
 * the centre), a brightness slider and HEX / RGB / CMYK fields that all edit
 * the same colour. Replaces the old hex-plus-16-swatches dialog.
 */
@Composable
internal fun SheetColorPickerDialog(
    target: ColorPickTarget,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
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
    val wheelBmp = remember { makeWheelBitmap(256) }
    val hexRegex = remember { Regex("^#[0-9a-fA-F]{6}$") }

    var model by remember { mutableStateOf(0) } // 0 HEX, 1 RGB, 2 CMYK

    // Text fields follow the wheel; typed values set the wheel.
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA6000000))
                .padding(horizontal = 14.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 780.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(PC.surface)
                    .border(1.dp, PC.lineStrong, RoundedCornerShape(22.dp))
                    .testTag("color_picker_dialog")
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Choose ${target.label} color",
                            fontFamily = Jakarta,
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PC.textInk,
                            maxLines = 1
                        )
                        Text(
                            text = hex.uppercase(Locale.US),
                            fontFamily = Mono,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            letterSpacing = 0.5.sp,
                            color = PC.textMuted,
                            modifier = Modifier.testTag("color_picker_live_hex")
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

                // Scrollable content
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    // Live preview
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(color)
                                .border(1.dp, PC.lineStrong, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = hex.removePrefix("#").uppercase(Locale.US),
                                fontFamily = Mono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pickerContrastInk(color)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Color wheel",
                                fontFamily = Jakarta,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PC.textInk
                            )
                            Text(
                                "Drag to pick hue and saturation",
                                fontFamily = Jakarta,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = PC.textMuted
                            )
                        }
                    }

                    // HSV wheel: hue = angle, saturation = radius. Value is applied as a black veil.
                    Box(modifier = Modifier.align(Alignment.CenterHorizontally).size(188.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pad = 7.dp.toPx()
                            val r = min(size.width, size.height) / 2f - pad
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawImage(
                                image = wheelBmp,
                                dstOffset = IntOffset((c.x - r).roundToInt(), (c.y - r).roundToInt()),
                                dstSize = IntSize((2f * r).roundToInt(), (2f * r).roundToInt())
                            )
                            if (value < 0.999f) {
                                drawCircle(color = Color.Black.copy(alpha = 1f - value), radius = r, center = c)
                            }
                            drawCircle(color = PC.lineStrong, radius = r, center = c, style = Stroke(1.5.dp.toPx()))
                            val ang = Math.toRadians(hue.toDouble())
                            val pos = Offset(
                                c.x + (cos(ang) * sat * r).toFloat(),
                                c.y + (sin(ang) * sat * r).toFloat()
                            )
                            drawCircle(Color(0x66000000), radius = 12.dp.toPx(), center = pos)
                            drawCircle(Color.White, radius = 10.dp.toPx(), center = pos)
                            drawCircle(Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f, 1f), radius = 8.dp.toPx(), center = pos)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("color_picker_wheel")
                                .semantics { contentDescription = "Hue and saturation wheel" }
                                .pointerInput(Unit) {
                                    fun update(p: Offset) {
                                        val pad = 7.dp.toPx()
                                        val r = (min(size.width, size.height) / 2f - pad).coerceAtLeast(1f)
                                        val dx = p.x - size.width / 2f
                                        val dy = p.y - size.height / 2f
                                        sat = (hypot(dx.toDouble(), dy.toDouble()).toFloat() / r).coerceIn(0f, 1f)
                                        var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                        if (deg < 0f) deg += 360f
                                        hue = deg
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
                        )
                    }
                    Spacer(Modifier.height(8.dp))

                    // Brightness slider
                    Text(
                        text = "BRIGHTNESS  ·  ${(value * 100f).roundToInt()}%",
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        letterSpacing = 0.6.sp,
                        color = PC.textMuted
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .testTag("color_picker_value")
                            .semantics { contentDescription = "Brightness" }
                            .pointerInput(Unit) {
                                fun update(x: Float) {
                                    value = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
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
                            val left = 10.dp.toPx()
                            val right = size.width - 10.dp.toPx()
                            val full = Color.hsv(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), 1f, 1f)
                            val radius = CornerRadius(trackH / 2f)
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Black, full),
                                    startX = left,
                                    endX = right
                                ),
                                topLeft = Offset(left, cy - trackH / 2f),
                                size = Size(right - left, trackH),
                                cornerRadius = radius
                            )
                            drawRoundRect(
                                color = PC.lineStrong,
                                topLeft = Offset(left, cy - trackH / 2f),
                                size = Size(right - left, trackH),
                                cornerRadius = radius,
                                style = Stroke(1.dp.toPx())
                            )
                            val cx = left + (right - left) * value.coerceIn(0f, 1f)
                            drawCircle(Color(0x55000000), radius = 12.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(Color.White, radius = 10.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(color, radius = 8.dp.toPx(), center = Offset(cx, cy))
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    // Model switch: HEX | RGB | CMYK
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
                                tag = "color_picker_hex",
                                numeric = false
                            )
                        }
                        1 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PickerField("R", rText, { raw ->
                                rText = raw.filter { it.isDigit() }.take(3)
                                rText.toIntOrNull()?.let { r ->
                                    val v = r.coerceIn(0, 255)
                                    setColor(pickerColor(PickerRgb(v, rgb.g, rgb.b)))
                                }
                            }, Modifier.weight(1f), "color_picker_r")
                            PickerField("G", gText, { raw ->
                                gText = raw.filter { it.isDigit() }.take(3)
                                gText.toIntOrNull()?.let { g ->
                                    val v = g.coerceIn(0, 255)
                                    setColor(pickerColor(PickerRgb(rgb.r, v, rgb.b)))
                                }
                            }, Modifier.weight(1f), "color_picker_g")
                            PickerField("B", bText, { raw ->
                                bText = raw.filter { it.isDigit() }.take(3)
                                bText.toIntOrNull()?.let { b ->
                                    val v = b.coerceIn(0, 255)
                                    setColor(pickerColor(PickerRgb(rgb.r, rgb.g, v)))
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
                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "PRESETS",
                        fontFamily = Mono,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        letterSpacing = 0.8.sp,
                        color = PC.textMuted
                    )
                    Spacer(Modifier.height(5.dp))
                    SHEET_COLOR_PRESETS.chunked(6).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            row.forEach { preset ->
                                val selected = hex.equals(preset, ignoreCase = true)
                                val swatch = colorFromHex(preset, Color.Black)
                                // A near-black swatch (the #17181A preset) vanishes on the dark
                                // card, so it gets a brighter outline there.
                                val darkOnDark = PC.dark &&
                                    (0.299f * swatch.red + 0.587f * swatch.green + 0.114f * swatch.blue) < 0.25f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(swatch)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = when {
                                                selected -> PC.accent
                                                darkOnDark -> Color(0x80FFFFFF)
                                                else -> PC.lineStrong
                                            },
                                            shape = RoundedCornerShape(11.dp)
                                        )
                                        .clickable { setColor(colorFromHex(preset, Color.Black)) }
                                        .testTag("color_pick_${preset.removePrefix("#")}")
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }

                // Pinned footer: Cancel | Apply
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, PC.lineStrong, RoundedCornerShape(12.dp))
                            .clickable(onClick = onDismiss)
                            .testTag("color_picker_cancel"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Cancel", fontFamily = Jakarta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PC.textInk)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (valid) PC.ink else PC.card)
                            .clickable(enabled = valid) { commit() }
                            .testTag("color_picker_apply"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Apply",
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
