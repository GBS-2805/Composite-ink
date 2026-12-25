package com.example.inkstudio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.ImageCrop
import com.example.inkstudio.model.PhotoAdjust
import com.example.inkstudio.model.SceneNode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Phase H2 item 16 + 17: pure math and bitmap pipeline for image crop, straighten, photo adjustments and
 * the raster side of blur, grain and texture. No Android UI types here, so the math is unit-testable.
 */
object PhotoFx {
    const val ADJUST_MIN = -100f
    const val ADJUST_MAX = 100f
    const val ANGLE_MAX = 45f
    const val MIN_CROP_SPAN = 0.05f

    /** A crop always keeps at least [MIN_CROP_SPAN] of the source in each direction and stays inside 0..1. */
    fun clampCrop(c: ImageCrop): ImageCrop {
        var l = c.left.coerceIn(0f, 1f)
        var t = c.top.coerceIn(0f, 1f)
        var r = c.right.coerceIn(0f, 1f)
        var b = c.bottom.coerceIn(0f, 1f)
        if (r - l < MIN_CROP_SPAN) {
            val mid = (l + r) / 2f
            l = (mid - MIN_CROP_SPAN / 2f).coerceAtLeast(0f)
            r = (l + MIN_CROP_SPAN).coerceAtMost(1f)
            l = (r - MIN_CROP_SPAN).coerceAtLeast(0f)
        }
        if (b - t < MIN_CROP_SPAN) {
            val mid = (t + b) / 2f
            t = (mid - MIN_CROP_SPAN / 2f).coerceAtLeast(0f)
            b = (t + MIN_CROP_SPAN).coerceAtMost(1f)
            t = (b - MIN_CROP_SPAN).coerceAtLeast(0f)
        }
        return c.copy(left = l, top = t, right = r, bottom = b, angle = c.angle.coerceIn(-ANGLE_MAX, ANGLE_MAX))
    }

    /** Source pixel rect [x, y, w, h] of the crop inside a [w] x [h] source image. */
    fun sourceRect(crop: ImageCrop?, srcW: Int, srcH: Int): IntArray {
        val c = clampCrop(crop ?: ImageCrop())
        val x = (c.left * srcW).roundToInt().coerceIn(0, max(0, srcW - 1))
        val y = (c.top * srcH).roundToInt().coerceIn(0, max(0, srcH - 1))
        val w = ((c.right - c.left) * srcW).roundToInt().coerceIn(1, srcW - x)
        val h = ((c.bottom - c.top) * srcH).roundToInt().coerceIn(1, srcH - y)
        return intArrayOf(x, y, w, h)
    }

    // ---- Photo adjustments: 4x5 row-major colour matrix, applied to straight (non-premultiplied) RGB 0..1 ----

    /**
     * Build the colour matrix for [adjust]:
     * exposure = gain 2^(e/100) (EV -1..+1), brightness = offset b/100*0.45, contrast = gain (1+c/100) pivoted at 0.5,
     * temperature = red gain up / blue gain down (t/100*0.25), saturation = mix towards luma (1+s/100).
     */
    fun colorMatrix(adjust: PhotoAdjust?): FloatArray {
        val a = adjust ?: PhotoAdjust()
        val expGain = 2f.pow(a.exposure / 100f)
        val k = 1f + a.contrast / 100f
        val bias = 0.5f * (1f - k) + (a.brightness / 100f) * 0.45f
        val gain = expGain * k
        val t = (a.temperature / 100f) * 0.25f
        val rg = gain * (1f + t)
        val bg2 = gain * (1f - t)
        val gg = gain
        val s = 1f + a.saturation / 100f
        val lr = 0.2126f
        val lg = 0.7152f
        val lb = 0.0722f
        // Saturation matrix rows: row_i = (luma_i + (1 - s) * (axis_i - luma_i)) mixed with s.
        fun satRow(axis: Int): FloatArray {
            val row = floatArrayOf((1f - s) * lr, (1f - s) * lg, (1f - s) * lb)
            row[axis] += s
            return row
        }
        val sr = satRow(0)
        val sg = satRow(1)
        val sb = satRow(2)
        // Colour scaling first, then saturation. Row R = rg * sr.
        return floatArrayOf(
            rg * sr[0], rg * sr[1], rg * sr[2], 0f, bias + (s * 0f),
            gg * sg[0], gg * sg[1], gg * sg[2], 0f, bias,
            bg2 * sb[0], bg2 * sb[1], bg2 * sb[2], 0f, bias,
            0f, 0f, 0f, 1f, 0f
        )
    }

    /** Apply a 4x5 colour matrix to an ARGB int. Alpha is kept. */
    fun applyColorMatrix(argb: Int, m: FloatArray): Int {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val a = ((argb ushr 24) and 0xFF) / 255f
        val nr = (m[0] * r + m[1] * g + m[2] * b + m[3] * a + m[4]).coerceIn(0f, 1f)
        val ng = (m[5] * r + m[6] * g + m[7] * b + m[8] * a + m[9]).coerceIn(0f, 1f)
        val nb = (m[10] * r + m[11] * g + m[12] * b + m[13] * a + m[14]).coerceIn(0f, 1f)
        return (argb and 0xFF000000.toInt()) or
            ((nr * 255f).roundToInt() shl 16) or
            ((ng * 255f).roundToInt() shl 8) or
            (nb * 255f).roundToInt()
    }

    fun adjustArgb(argb: Int, adjust: PhotoAdjust?): Int =
        if (adjust == null || adjust.isNeutral) argb else applyColorMatrix(argb, colorMatrix(adjust))

    // ---- Crop frame geometry in world coordinates ----

    /**
     * The whole source image placed in world space for the node's current frame.
     * [originX]/[originY] is the top-left of the full image, [scale] is world units per source pixel,
     * and the node box is the cover ("fill") view of [crop] centred in it.
     */
    data class CropBase(
        val originX: Float,
        val originY: Float,
        val scale: Float,
        val srcW: Int,
        val srcH: Int,
        val crop: ImageCrop
    )

    data class CropUpdate(val x: Float, val y: Float, val w: Float, val h: Float, val crop: ImageCrop)

    fun cropBase(crop: ImageCrop?, boxX: Float, boxY: Float, boxW: Float, boxH: Float, srcW: Int, srcH: Int): CropBase {
        val c = clampCrop(crop ?: ImageCrop())
        val cw = max(1, ((c.right - c.left) * srcW).roundToInt()).toFloat()
        val ch = max(1, ((c.bottom - c.top) * srcH).roundToInt()).toFloat()
        val w = max(2f, boxW)
        val h = max(2f, boxH)
        val scale = max(w / cw, h / ch)
        val contentW = cw * scale
        val contentH = ch * scale
        // Top-left of the cropped content inside the box (cover fit centres the overflow).
        val cropLeftWorld = boxX + (w - contentW) / 2f
        val cropTopWorld = boxY + (h - contentH) / 2f
        val originX = cropLeftWorld - c.left * srcW * scale
        val originY = cropTopWorld - c.top * srcH * scale
        return CropBase(originX, originY, scale, srcW, srcH, c)
    }

    /** World position of the normalised source point ([u], [v]) (0..1). */
    fun cornerWorld(base: CropBase, u: Float, v: Float): Pair<Float, Float> =
        (base.originX + u * base.srcW * base.scale) to (base.originY + v * base.srcH * base.scale)

    /**
     * Drag crop frame corner [corner] (0 = top-left, 1 = top-right, 2 = bottom-right, 3 = bottom-left)
     * to the world point ([wx], [wy]). The image stays where it is; the frame and the node box move.
     */
    fun dragCropCorner(base: CropBase, corner: Int, wx: Float, wy: Float): CropUpdate {
        val c = base.crop
        val u = ((wx - base.originX) / (base.srcW * base.scale)).coerceIn(0f, 1f)
        val v = ((wy - base.originY) / (base.srcH * base.scale)).coerceIn(0f, 1f)
        var l = c.left
        var t = c.top
        var r = c.right
        var b = c.bottom
        when (corner) {
            0 -> { l = min(u, r - MIN_CROP_SPAN).coerceAtLeast(0f); t = min(v, b - MIN_CROP_SPAN).coerceAtLeast(0f) }
            1 -> { r = max(u, l + MIN_CROP_SPAN).coerceAtMost(1f); t = min(v, b - MIN_CROP_SPAN).coerceAtLeast(0f) }
            2 -> { r = max(u, l + MIN_CROP_SPAN).coerceAtMost(1f); b = max(v, t + MIN_CROP_SPAN).coerceAtMost(1f) }
            3 -> { l = min(u, r - MIN_CROP_SPAN).coerceAtLeast(0f); b = max(v, t + MIN_CROP_SPAN).coerceAtMost(1f) }
        }
        val next = clampCrop(c.copy(left = l, top = t, right = r, bottom = b))
        val x = base.originX + next.left * base.srcW * base.scale
        val y = base.originY + next.top * base.srcH * base.scale
        val w = (next.right - next.left) * base.srcW * base.scale
        val h = (next.bottom - next.top) * base.srcH * base.scale
        return CropUpdate(x, y, max(2f, w), max(2f, h), next)
    }

    /** World box that shows the whole source image (used by Reset crop). */
    fun fullImageBox(crop: ImageCrop?, boxX: Float, boxY: Float, boxW: Float, boxH: Float, srcW: Int, srcH: Int): CropUpdate {
        val base = cropBase(crop, boxX, boxY, boxW, boxH, srcW, srcH)
        return CropUpdate(
            base.originX, base.originY,
            max(2f, base.srcW * base.scale), max(2f, base.srcH * base.scale),
            ImageCrop()
        )
    }

    // ---- Raster pipeline ----

    /** Separable box blur done three times (close to a Gaussian) on an ARGB pixel array, in place. */
    fun blurPixels(px: IntArray, w: Int, h: Int, radius: Float) {
        val r = radius.roundToInt()
        if (r < 1 || w <= 0 || h <= 0) return
        val rad = min(r, max(w, h))
        val tmp = IntArray(px.size)
        repeat(3) {
            boxPass(px, tmp, w, h, rad, horizontal = true)
            boxPass(tmp, px, w, h, rad, horizontal = false)
        }
    }

    private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val outer = if (horizontal) h else w
        val inner = if (horizontal) w else h
        val win = 2 * r + 1
        val a = IntArray(inner)
        val rr = IntArray(inner)
        val gg = IntArray(inner)
        val bb = IntArray(inner)
        for (o in 0 until outer) {
            for (i in 0 until inner) {
                val p = if (horizontal) src[o * w + i] else src[i * w + o]
                a[i] = (p ushr 24) and 0xFF
                rr[i] = (p shr 16) and 0xFF
                gg[i] = (p shr 8) and 0xFF
                bb[i] = p and 0xFF
            }
            var sa = 0; var sr = 0; var sg = 0; var sb = 0
            for (k in -r..r) {
                val idx = k.coerceIn(0, inner - 1)
                sa += a[idx]; sr += rr[idx]; sg += gg[idx]; sb += bb[idx]
            }
            for (i in 0 until inner) {
                val out = (sa / win shl 24) or ((sr / win) shl 16) or ((sg / win) shl 8) or (sb / win)
                if (horizontal) dst[o * w + i] = out else dst[i * w + o] = out
                val add = (i + r + 1).coerceAtMost(inner - 1)
                val sub = (i - r).coerceAtLeast(0)
                sa += a[add] - a[sub]; sr += rr[add] - rr[sub]; sg += gg[add] - gg[sub]; sb += bb[add] - bb[sub]
            }
        }
    }

    /**
     * Apply crop, straighten, photo adjustments and the raster effects of [node] to [src].
     * Returns [src] itself when the node is neutral. The node box ([SceneNode.width]/[height]) maps to the
     * cropped bitmap with the usual cover fit, so blur radius and grain size convert through that scale.
     */
    fun apply(src: Bitmap, node: SceneNode): Bitmap {
        val crop = node.crop?.let { clampCrop(it) }
        val adj = node.adjust
        val fx = node.fx
        val hasGrain = fx != null && fx.grain > 0f
        val hasTex = fx?.texture != null && fx.textureAmount > 0f
        val blurR = fx?.blur ?: 0f
        val nothing = (crop == null || crop.isIdentity) && (adj == null || adj.isNeutral) && !hasGrain && !hasTex && blurR <= 0.5f
        if (nothing) return src
        val c = crop ?: ImageCrop()
        val sr = sourceRect(c, src.width, src.height)
        val cropped = if (sr[0] == 0 && sr[1] == 0 && sr[2] == src.width && sr[3] == src.height) src
        else Bitmap.createBitmap(src, sr[0], sr[1], sr[2], sr[3])
        var out = cropped.copy(Bitmap.Config.ARGB_8888, true)
        if (abs(c.angle) > 0.01f) {
            val w = out.width
            val h = out.height
            val rotated = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(rotated)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val m = Matrix()
            m.postRotate(c.angle, w / 2f, h / 2f)
            canvas.drawBitmap(out, m, paint)
            out = rotated
        }
        val w = out.width.coerceAtLeast(1)
        val h = out.height.coerceAtLeast(1)
        val boxW = node.width.coerceAtLeast(1f)
        val boxH = node.height.coerceAtLeast(1f)
        val worldPerPx = max(boxW / w, boxH / h)
        val px = IntArray(w * h)
        out.getPixels(px, 0, w, 0, 0, w, h)
        if (w > 0 && h > 0) {
            if (adj != null && !adj.isNeutral) {
                val m = colorMatrix(adj)
                for (i in px.indices) px[i] = applyColorMatrix(px[i], m)
            }
            if (hasGrain && fx != null) {
                LayerFx.applyGrain(px, w, h, fx.grain, (fx.grainSize / worldPerPx).roundToInt().coerceIn(1, 16))
            }
            if (hasTex && fx != null) {
                LayerFx.applyTexture(px, w, h, fx.texture!!, fx.textureBlend, fx.textureAmount)
            }
            if (blurR > 0.5f) blurPixels(px, w, h, blurR / worldPerPx)
            out.setPixels(px, 0, w, 0, 0, w, h)
        }
        return out
    }

    /** Blend mode chips used by the texture overlay: a small ordered set of the existing node blend modes. */
    val TEXTURE_BLENDS: List<BlendModeType> = listOf(
        BlendModeType.OVERLAY,
        BlendModeType.MULTIPLY,
        BlendModeType.SCREEN,
        BlendModeType.LIGHTEN
    )

    fun blendLabel(mode: BlendModeType): String = when (mode) {
        BlendModeType.OVERLAY -> "Overlay"
        BlendModeType.MULTIPLY -> "Multiply"
        BlendModeType.SCREEN -> "Screen"
        BlendModeType.LIGHTEN -> "Lighten"
        else -> mode.name.lowercase().replaceFirstChar { it.uppercase() }
    }
}
