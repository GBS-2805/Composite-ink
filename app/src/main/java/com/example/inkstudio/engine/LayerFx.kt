package com.example.inkstudio.engine

import com.example.inkstudio.model.BlendModeType
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Phase H2 item 17: pure generators for film grain and the built-in overlay textures.
 * Every pattern is a deterministic [TILE] x [TILE] ARGB tile; amounts are 0..100.
 */
object LayerFx {
    const val TILE = 64
    const val BLUR_MAX = 40f
    const val GRAIN_MAX = 100f
    const val GRAIN_SIZE_MIN = 1f
    const val GRAIN_SIZE_MAX = 8f
    const val TEXTURE_AMOUNT_MAX = 100f

    /** Built-in textures in display order: id to label. */
    val TEXTURES: List<Pair<String, String>> = listOf(
        "paper" to "Paper",
        "canvas" to "Canvas",
        "halftone" to "Halftone",
        "speckle" to "Speckle"
    )

    fun textureLabel(id: String?): String = TEXTURES.firstOrNull { it.first == id }?.second ?: "None"

    private fun hash(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1274126177
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f
    }

    private fun argb(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    /** Film grain tile: grey noise (mid grey is neutral for Overlay/Soft Light blends). Blocks of [block] px. */
    fun noisePixels(block: Int = 1, seed: Int = 7): IntArray {
        val b = block.coerceIn(1, 16)
        val out = IntArray(TILE * TILE)
        for (y in 0 until TILE) {
            for (x in 0 until TILE) {
                val v = 128 + ((hash(x / b, y / b, seed) - 0.5f) * 255f).roundToInt()
                out[y * TILE + x] = argb(v, v, v)
            }
        }
        return out
    }

    /** Built-in texture tile. Unknown ids fall back to paper. */
    fun texturePixels(name: String): IntArray {
        val out = IntArray(TILE * TILE)
        for (y in 0 until TILE) {
            for (x in 0 until TILE) {
                val n = hash(x, y, 11) - 0.5f
                val v: Int = when (name) {
                    "canvas" -> {
                        // Woven threads: 4 px cells alternate light and dark, with a slight thread noise.
                        val weave = ((x / 4) + (y / 4)) % 2
                        val warp = if ((x / 4) % 2 == 0) (y % 4) * 6 else 0
                        if (weave == 0) 150 + warp - 20 + (n * 24f).roundToInt()
                        else 108 - warp + 14 + (n * 24f).roundToInt()
                    }
                    "halftone" -> {
                        // Dot screen: dark dots on light ground, rotated 45 degrees by cell offset.
                        val cx = x % 8 - 3.5f
                        val cy = y % 8 - 3.5f
                        val d = kotlin.math.sqrt(cx * cx + cy * cy)
                        if (d < 2.6f) 48 else 196 + (n * 14f).roundToInt()
                    }
                    "speckle" -> {
                        // Sparse light and dark specks on mid grey.
                        val r = hash(x, y, 23)
                        when {
                            r > 0.955f -> 236
                            r < 0.045f -> 22
                            else -> 128 + (n * 18f).roundToInt()
                        }
                    }
                    else -> {
                        // Paper: soft fibres running across the sheet.
                        val fibre = hash(x / 10, y, 31) - 0.5f
                        (132 + fibre * 46f + n * 20f).roundToInt()
                    }
                }
                out[y * TILE + x] = argb(v, v, v)
            }
        }
        return out
    }

    /** Blend one channel value (0..255) with a source value (0..255) using the node blend modes. */
    fun blendChannel(dst: Int, src: Int, mode: BlendModeType): Int {
        val d = dst / 255f
        val s = src / 255f
        val r = when (mode) {
            BlendModeType.NORMAL -> s
            BlendModeType.MULTIPLY -> d * s
            BlendModeType.SCREEN -> d + s - d * s
            BlendModeType.OVERLAY -> if (d < 0.5f) 2f * d * s else 1f - 2f * (1f - d) * (1f - s)
            BlendModeType.DARKEN -> kotlin.math.min(d, s)
            BlendModeType.LIGHTEN -> kotlin.math.max(d, s)
            BlendModeType.DIFFERENCE -> abs(d - s)
            else -> s
        }
        return (r * 255f).roundToInt().coerceIn(0, 255)
    }

    /** Blend the ARGB pixel [argb] with a pattern pixel by [amount] (0..1) in [mode]; alpha is kept. */
    fun blendArgb(argb: Int, pattern: Int, mode: BlendModeType, amount: Float): Int {
        val a = amount.coerceIn(0f, 1f)
        val r = blendChannel((argb shr 16) and 0xFF, (pattern shr 16) and 0xFF, mode)
        val g = blendChannel((argb shr 8) and 0xFF, (pattern shr 8) and 0xFF, mode)
        val b = blendChannel(argb and 0xFF, pattern and 0xFF, mode)
        fun mix(dst: Int, bl: Int) = (dst + (bl - dst) * a).roundToInt().coerceIn(0, 255)
        return (argb and 0xFF000000.toInt()) or
            (mix((argb shr 16) and 0xFF, r) shl 16) or
            (mix((argb shr 8) and 0xFF, g) shl 8) or
            mix(argb and 0xFF, b)
    }

    /** Add film grain to an ARGB pixel array in place. [amount] is 0..100, [block] is the grain cell size in px. */
    fun applyGrain(px: IntArray, w: Int, h: Int, amount: Float, block: Int, seed: Int = 7) {
        val amt = (amount / 100f).coerceIn(0f, 1f)
        if (amt <= 0f || w <= 0 || h <= 0) return
        val b = block.coerceIn(1, 16)
        val tile = TILE
        for (y in 0 until h) {
            val ty = ((y / b) % tile) * tile
            for (x in 0 until w) {
                val n = (hash((x / b) % tile, (y / b) % tile, seed) - 0.5f) * 2f * amt * 110f
                val p = px[y * w + x]
                val r = ((p shr 16) and 0xFF) + n
                val g = ((p shr 8) and 0xFF) + n
                val bl = (p and 0xFF) + n
                px[y * w + x] = (p and 0xFF000000.toInt()) or
                    (r.roundToInt().coerceIn(0, 255) shl 16) or
                    (g.roundToInt().coerceIn(0, 255) shl 8) or
                    bl.roundToInt().coerceIn(0, 255)
                if (ty < 0) break
            }
        }
    }

    /** Blend a built-in texture tile over an ARGB pixel array in place. [amount] is 0..100. */
    fun applyTexture(px: IntArray, w: Int, h: Int, name: String, mode: BlendModeType, amount: Float) {
        val amt = (amount / 100f).coerceIn(0f, 1f)
        if (amt <= 0f || w <= 0 || h <= 0) return
        val tex = texturePixels(name)
        for (y in 0 until h) {
            val ty = (y % TILE) * TILE
            val row = y * w
            for (x in 0 until w) {
                val p = px[row + x]
                if ((p ushr 24) == 0) continue
                px[row + x] = blendArgb(p, tex[ty + (x % TILE)], mode, amt)
            }
        }
    }
}
