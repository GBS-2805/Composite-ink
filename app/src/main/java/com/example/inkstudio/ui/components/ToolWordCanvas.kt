package com.example.inkstudio.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.R
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Shared Bencho tool-word field (S15 / D10): a matte grey word that reveals
 * the Neon LUT only inside the finger's reveal disc. The math mirrors
 * `src/ink/components/ToolWordCanvas.tsx`, with rest greys chosen per theme
 * for at least 4.5:1 contrast on the button surfaces.
 */
internal object ToolWordLut {
    private const val LUT_FLOOR = 34

    private val STOPS = arrayOf(
        floatArrayOf(0.0f, 255f, 150f, 225f),
        floatArrayOf(0.1f, 255f, 90f, 190f),
        floatArrayOf(0.2f, 255f, 50f, 60f),
        floatArrayOf(0.32f, 255f, 150f, 40f),
        floatArrayOf(0.42f, 255f, 228f, 100f),
        floatArrayOf(0.54f, 120f, 215f, 255f),
        floatArrayOf(0.68f, 40f, 120f, 245f),
        floatArrayOf(0.84f, 12f, 44f, 150f),
        floatArrayOf(1.0f, 6f, 18f, 80f)
    )

    private val lutR = IntArray(256)
    private val lutG = IntArray(256)
    private val lutB = IntArray(256)
    private val lutA = IntArray(256)

    private val greyAlpha = IntArray(256) { i ->
        (255f * ((i - 70f) / 45f).coerceIn(0f, 1f)).roundToInt()
    }

    init {
        for (i in 0 until 256) {
            if (i < LUT_FLOOR) continue
            val u = (i - LUT_FLOOR) / 221f
            var k = 0
            while (k < STOPS.size - 2 && u > STOPS[k + 1][0]) k += 1
            val s0 = STOPS[k]
            val s1 = STOPS[k + 1]
            val f = ((u - s0[0]) / (s1[0] - s0[0])).coerceIn(0f, 1f)
            lutR[i] = (s0[1] + (s1[1] - s0[1]) * f).roundToInt().coerceIn(0, 255)
            lutG[i] = (s0[2] + (s1[2] - s0[2]) * f).roundToInt().coerceIn(0, 255)
            lutB[i] = (s0[3] + (s1[3] - s0[3]) * f).roundToInt().coerceIn(0, 255)
            lutA[i] = (255f * ((i - LUT_FLOOR) / 26f).coerceIn(0f, 1f)).roundToInt()
        }
    }

    fun restRgb(themeDark: Boolean): IntArray =
        if (themeDark) intArrayOf(164, 164, 168) else intArrayOf(107, 107, 107)

    fun restPixels(base: ByteArray, themeDark: Boolean): IntArray {
        val rgb = restRgb(themeDark)
        val rgbBits = (rgb[0] shl 16) or (rgb[1] shl 8) or rgb[2]
        return IntArray(base.size) { i ->
            val v = base[i].toInt() and 0xFF
            (greyAlpha[v] shl 24) or rgbBits
        }
    }

    fun renderPixels(
        base: ByteArray,
        width: Int,
        height: Int,
        touchX: Float?,
        touchY: Float?,
        radiusPx: Float,
        heat: Float = 62f,
        soft: Float = 50f,
        area: Float = 50f,
        themeDark: Boolean = true
    ): IntArray {
        val rest = restPixels(base, themeDark)
        if (touchX == null || touchY == null || width <= 0 || height <= 0 || base.size < width * height) {
            return rest
        }
        val cx = touchX.coerceIn(0f, (width - 1).toFloat())
        val cy = touchY.coerceIn(0f, (height - 1).toFloat())
        val spread = 0.5f + area.coerceIn(0f, 100f) / 100f
        val radius = radiusPx * spread
        if (radius <= 0f) return rest

        val out = rest.copyOf()
        val r2 = radius * radius
        val rad = radius * 0.8f
        val rad2 = rad * rad
        val amt = 0.35f + (heat.coerceIn(0f, 100f) / 100f) * 0.55f
        val grey = restRgb(themeDark)
        val x0 = max(0, floor(cx - radius).toInt())
        val x1 = min(width, ceil(cx + radius).toInt() + 1)
        val y0 = max(0, floor(cy - radius).toInt())
        val y1 = min(height, ceil(cy + radius).toInt() + 1)

        for (y in y0 until y1) {
            val dy = y - cy
            val dy2 = dy * dy
            for (x in x0 until x1) {
                val dx = x - cx
                val d2 = dx * dx + dy2
                if (d2 >= r2) continue
                val t = 1f - d2 / r2
                val m = t * t * (3f - 2f * t)
                val idx = y * width + x
                var f = base[idx].toInt() and 0xFF
                if (d2 < rad2) {
                    val q = sqrt(d2) / rad
                    val kk = if (q <= 0.45f) 1f - (0.4f * q) / 0.45f
                    else 0.6f + (0.4f * (q - 0.45f)) / 0.55f
                    val scale = (255f * (1f - amt * kk)).roundToInt().coerceIn(0, 255)
                    f = ((f * scale) / 255f).roundToInt().coerceIn(0, 255)
                }
                val inv = 1f - m
                val r = (grey[0] * inv + lutR[f] * m).roundToInt().coerceIn(0, 255)
                val g = (grey[1] * inv + lutG[f] * m).roundToInt().coerceIn(0, 255)
                val b = (grey[2] * inv + lutB[f] * m).roundToInt().coerceIn(0, 255)
                val a = (greyAlpha[f] * inv + lutA[f] * m).roundToInt().coerceIn(0, 255)
                out[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    fun isColoredPixel(pixel: Int): Boolean {
        val a = (pixel ushr 24) and 0xFF
        if (a < 20) return false
        val r = (pixel ushr 16) and 0xFF
        val g = (pixel ushr 8) and 0xFF
        val b = pixel and 0xFF
        return maxOf(r, g, b) - minOf(r, g, b) > 28
    }

    fun coloredCount(pixels: IntArray): Int = pixels.count { isColoredPixel(it) }

    fun contrastRatio(rgb1: IntArray, rgb2: IntArray): Double {
        fun lum(rgb: IntArray): Double {
            fun channel(v: Int): Double {
                val s = v / 255.0
                return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(rgb[0]) + 0.7152 * channel(rgb[1]) + 0.0722 * channel(rgb[2])
        }
        val a = lum(rgb1)
        val b = lum(rgb2)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }
}

private object ToolWordField {
    /**
     * Builds the blurred word brightness field: white text blurred on black,
     * read back as one byte per pixel. Mirrors the shadow-only draw in the web
     * ToolWordCanvas.
     */
    fun buildBase(
        word: String,
        widthPx: Int,
        heightPx: Int,
        fontSizePx: Float,
        typeface: Typeface,
        fontWeight: Int,
        soft: Float
    ): ByteArray {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(AndroidColor.BLACK)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            isFakeBoldText = fontWeight >= 600
            textAlign = Paint.Align.CENTER
            color = AndroidColor.WHITE
            textSize = fontSizePx
        }
        val measured = paint.measureText(word)
        if (measured > 0f && measured > widthPx * 0.88f) {
            paint.textSize = fontSizePx * ((widthPx * 0.88f) / measured)
        }
        val size = paint.textSize
        val blur = (0.06f + (soft.coerceIn(0f, 100f) / 100f) * 0.08f) * size
        paint.maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        val fm = paint.fontMetrics
        val baseline = heightPx / 2f - (fm.ascent + fm.descent) / 2f + size * 0.03f
        // The web canvas draws the white glyph twice with a white shadow; two
        // blurred draws give the same build-up on the black field.
        canvas.drawText(word, widthPx / 2f, baseline, paint)
        canvas.drawText(word, widthPx / 2f, baseline, paint)
        val pixels = IntArray(widthPx * heightPx)
        bitmap.getPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
        bitmap.recycle()
        return ByteArray(pixels.size) { i -> (pixels[i] and 0xFF).toByte() }
    }
}

private class ToolWordRenderState(
    word: String,
    val widthPx: Int,
    val heightPx: Int,
    fontSizePx: Float,
    typeface: Typeface,
    fontWeight: Int,
    private val radiusPx: Float,
    private val heat: Float,
    private val soft: Float,
    private val area: Float,
    private val themeDark: Boolean
) {
    private val base = ToolWordField.buildBase(
        word, widthPx, heightPx, fontSizePx, typeface, fontWeight, soft
    )
    private val rest = ToolWordLut.restPixels(base, themeDark)
    val bitmap: Bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).also {
        it.setPixels(rest, 0, widthPx, 0, 0, widthPx, heightPx)
    }
    private var painted = false
    private var hasTouch = false
    private var lastX = 0f
    private var lastY = 0f

    fun paint(touch: Offset?) {
        if (painted) {
            val same = if (touch == null) !hasTouch
            else hasTouch && touch.x == lastX && touch.y == lastY
            if (same) return
        }
        painted = true
        hasTouch = touch != null
        if (touch != null) {
            lastX = touch.x
            lastY = touch.y
        }
        val pixels = if (touch == null) rest else ToolWordLut.renderPixels(
            base, widthPx, heightPx, touch.x, touch.y, radiusPx, heat, soft, area, themeDark
        )
        bitmap.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
    }

    fun recycle() {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

/**
 * Compose tool-word canvas. Touch down or drag over the word reveals the Neon
 * LUT under the finger. Lift, cancel or leave returns the word to grey at once
 * (no melt or breathing loop, so reduced-motion needs no separate path).
 */
@Composable
internal fun ToolWordCanvas(
    word: String,
    themeDark: Boolean,
    width: Dp = 44.dp,
    height: Dp = 22.dp,
    fontSize: TextUnit = 13.sp,
    fontWeight: Int = 700,
    radius: Dp = 22.dp,
    modifier: Modifier = Modifier,
    heat: Float = 62f,
    soft: Float = 50f,
    area: Float = 50f,
    testTagValue: String? = null
) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val widthPx = with(density) { width.roundToPx() }.coerceAtLeast(1)
    val heightPx = with(density) { height.roundToPx() }.coerceAtLeast(1)
    val fontSizePx = with(density) { fontSize.toPx() }
    val radiusPx = with(density) { radius.toPx() }
    val typeface = remember(context) { context.resources.getFont(R.font.plus_jakarta_sans) }
    val state = remember(
        word, themeDark, widthPx, heightPx, fontSizePx, fontWeight, radiusPx, heat, soft, area, typeface
    ) {
        ToolWordRenderState(
            word, widthPx, heightPx, fontSizePx, typeface, fontWeight,
            radiusPx, heat, soft, area, themeDark
        )
    }
    DisposableEffect(state) {
        onDispose { state.recycle() }
    }
    var touch by remember(state) { mutableStateOf<Offset?>(null) }
    val sized = if (testTagValue != null) {
        modifier.size(width, height).testTag(testTagValue)
    } else {
        modifier.size(width, height)
    }
    Canvas(
        modifier = sized.pointerInput(state, widthPx, heightPx) {
            awaitPointerEventScope {
                var pressedId: PointerId? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change == null) {
                        if (event.type == PointerEventType.Exit) {
                            pressedId = null
                            touch = null
                        }
                        continue
                    }
                    val pos = change.position
                    val inside = pos.x >= 0f && pos.x <= widthPx && pos.y >= 0f && pos.y <= heightPx
                    if (change.pressed) {
                        pressedId = change.id
                        touch = if (inside) pos else null
                    } else if (pressedId == change.id) {
                        pressedId = null
                        touch = null
                    } else if (pressedId == null && change.type == PointerType.Mouse &&
                        event.type != PointerEventType.Exit
                    ) {
                        touch = if (inside) pos else null
                    }
                    if (event.type == PointerEventType.Exit) {
                        pressedId = null
                        touch = null
                    }
                }
            }
        }
    ) {
        val current = touch
        drawIntoCanvas { canvas ->
            state.paint(current)
            canvas.nativeCanvas.drawBitmap(state.bitmap, 0f, 0f, null)
        }
    }
}
