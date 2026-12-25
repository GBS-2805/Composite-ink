package com.example.inkstudio.engine

import com.example.inkstudio.model.BlendModeType
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.Base64
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.DeflaterOutputStream

/**
 * Closing pass: grain and texture on non-image nodes for the vector exporters (SVG, PDF, AI).
 *
 * The canvas draws the fx as a repeated 64 px tile over the node body, clipped to the rounded box,
 * with a blend mode and an alpha equal to the amount. The exporters use the same model: SVG gets a
 * `<pattern>` of the tile filled into a clipped rect with `mix-blend-mode`, PDF gets an opaque
 * bitmap of the repeated tile drawn with a blend mode and an alpha constant. Pure JVM, so both
 * exporters stay testable without a device.
 */
object FxExport {

    /** True when the node has grain or texture that the vector exporters must add. Image nodes bake fx into their picture. */
    fun hasOverlay(node: com.example.inkstudio.model.SceneNode): Boolean {
        val fx = node.fx ?: return false
        if (node.type == com.example.inkstudio.model.NodeType.IMAGE) return false
        return fx.grain > 0f || (fx.texture != null && fx.textureAmount > 0f)
    }

    /** CSS mix-blend-mode name for a node blend mode. */
    fun cssBlend(mode: BlendModeType): String = mode.name.lowercase(Locale.US)

    /** The grain tile for a node's grain size (cell size clamped to 1..8 px, like the canvas renderer). */
    fun grainTile(block: Float): IntArray = LayerFx.noisePixels(block.toInt().coerceIn(1, 8))

    /** `data:image/png;base64,...` of one 64 x 64 tile. */
    fun tileDataUri(tile: IntArray): String =
        "data:image/png;base64," + Base64.getEncoder().encodeToString(patternPng(tile, LayerFx.TILE, LayerFx.TILE))

    /** Opaque RGB PNG of [tile] repeated over a [w] x [h] pixel area (pattern starts at the top-left corner). */
    fun patternPng(tile: IntArray, w: Int, h: Int): ByteArray {
        val tw = LayerFx.TILE
        val stride = w * 3 + 1
        val raw = ByteArray(stride * h)
        var o = 0
        for (y in 0 until h) {
            raw[o++] = 0
            val row = (y % tw) * tw
            for (x in 0 until w) {
                val p = tile[row + (x % tw)]
                raw[o++] = ((p shr 16) and 0xFF).toByte()
                raw[o++] = ((p shr 8) and 0xFF).toByte()
                raw[o++] = (p and 0xFF).toByte()
            }
        }
        return png(w, h, raw)
    }

    private fun png(w: Int, h: Int, raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A))
        val ihdr = ByteArrayOutputStream()
        DataOutputStream(ihdr).use { d ->
            d.writeInt(w)
            d.writeInt(h)
            d.write(byteArrayOf(8, 2, 0, 0, 0)) // 8-bit, truecolour RGB, no interlace
        }
        chunk(out, "IHDR", ihdr.toByteArray())
        val idat = ByteArrayOutputStream()
        DeflaterOutputStream(idat).use { it.write(raw) }
        chunk(out, "IDAT", idat.toByteArray())
        chunk(out, "IEND", ByteArray(0))
        return out.toByteArray()
    }

    private fun chunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val d = DataOutputStream(out)
        d.writeInt(data.size)
        val t = type.toByteArray(Charsets.US_ASCII)
        d.write(t)
        d.write(data)
        val crc = CRC32()
        crc.update(t)
        crc.update(data)
        d.writeInt(crc.value.toInt())
        d.flush()
    }
}
