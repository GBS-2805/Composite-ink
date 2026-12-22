package com.example.inkstudio.engine.psd

import java.io.ByteArrayOutputStream

/**
 * Writes a layered PSD (8BPS version 1, 8-bit RGB, raw channels) that
 * [PsdParser] reads back: a merged composite image plus one record per raster
 * layer. [layers] run bottom-to-top, matching the native scene list; PSD layer
 * records are stored top-most first.
 *
 * Limits (stated in UI copy): raster layers only, 8-bit RGB, no smart objects
 * and no editable type.
 */
object PsdWriter {

    data class Layer(
        val name: String,
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val argb: IntArray
    )

    private const val MAX_DIMENSION = 30_000

    fun write(layers: List<Layer>, width: Int, height: Int): ByteArray {
        require(width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION) { "PSD canvas must be 1..30000 px" }
        layers.forEach { layer ->
            require(layer.width >= 0 && layer.height >= 0) { "Layer bounds must not be negative" }
            require(layer.argb.size >= layer.width * layer.height) { "Layer pixels do not match its bounds" }
        }

        val out = ByteArrayOutputStream()
        // Header: 8BPS, version 1, 6 reserved bytes, RGB (3 channels), height, width, 8-bit, RGB mode.
        out.ascii("8BPS")
        out.u16(1)
        out.zeros(6)
        out.u16(3)
        out.u32(height)
        out.u32(width)
        out.u16(8)
        out.u16(3)
        // Colour mode data and image resources: both empty.
        out.u32(0)
        out.u32(0)

        val records = layers.reversed() // top-most first
        val info = ByteArrayOutputStream()
        info.u16(records.size)
        records.forEach { layer ->
            info.u32(layer.top)
            info.u32(layer.left)
            info.u32(layer.top + layer.height)
            info.u32(layer.left + layer.width)
            val planeSize = layer.width * layer.height
            info.u16(4) // channels: alpha, R, G, B
            listOf(-1, 0, 1, 2).forEach { id ->
                info.u16(if (id < 0) 0xFFFF else id)
                info.u32(2 + planeSize)
            }
            info.ascii("8BIM")
            info.ascii("norm")
            info.u8(255) // opacity
            info.u8(0) // clipping
            info.u8(0) // flags (visible)
            info.u8(0) // filler
            val extra = ByteArrayOutputStream()
            extra.u32(0) // layer mask data
            extra.u32(0) // blending ranges
            val nameBytes = layer.name.toByteArray(Charsets.ISO_8859_1).let { if (it.size > 255) it.copyOf(255) else it }
            extra.u8(nameBytes.size)
            extra.bytes(nameBytes)
            extra.zeros((4 - ((nameBytes.size + 1) % 4)) % 4)
            // Unicode layer name block (luni), padded to 4 bytes.
            val chars = layer.name.take(255).toByteArray(Charsets.UTF_16BE)
            var uniLength = 4 + chars.size
            val uniPad = (4 - (uniLength % 4)) % 4
            uniLength += uniPad
            extra.ascii("8BIM")
            extra.ascii("luni")
            extra.u32(uniLength)
            extra.u32(chars.size / 2)
            extra.bytes(chars)
            extra.zeros(uniPad)
            val extraBytes = extra.toByteArray()
            info.u32(extraBytes.size)
            info.bytes(extraBytes)
        }
        // Channel image data, in the same record order.
        records.forEach { layer ->
            writePlane(info, layer) { px -> (px ushr 24) and 0xFF }
            writePlane(info, layer) { px -> (px ushr 16) and 0xFF }
            writePlane(info, layer) { px -> (px ushr 8) and 0xFF }
            writePlane(info, layer) { px -> px and 0xFF }
        }
        if (info.size() % 2 != 0) info.u8(0)
        val infoBytes = info.toByteArray()

        // Layer and mask information section: layer info, then an empty global mask block.
        out.u32(4 + infoBytes.size + 4)
        out.u32(infoBytes.size)
        out.bytes(infoBytes)
        out.u32(0)

        // Composite image: raw RGB planes of every layer composited bottom-to-top.
        val composite = composite(layers, width, height)
        out.u16(0)
        out.bytes(composite.r)
        out.bytes(composite.g)
        out.bytes(composite.b)
        return out.toByteArray()
    }

    private fun writePlane(target: ByteArrayOutputStream, layer: Layer, channel: (Int) -> Int) {
        target.u16(0) // raw
        val plane = ByteArray(layer.width * layer.height)
        for (i in plane.indices) {
            plane[i] = channel(layer.argb[i]).toByte()
        }
        target.bytes(plane)
    }

    private data class Planes(val r: ByteArray, val g: ByteArray, val b: ByteArray)

    private fun composite(layers: List<Layer>, width: Int, height: Int): Planes {
        val size = width * height
        val r = ByteArray(size)
        val g = ByteArray(size)
        val b = ByteArray(size)
        layers.forEach { layer ->
            for (ly in 0 until layer.height) {
                val y = layer.top + ly
                if (y < 0 || y >= height) continue
                for (lx in 0 until layer.width) {
                    val x = layer.left + lx
                    if (x < 0 || x >= width) continue
                    val src = layer.argb[ly * layer.width + lx]
                    val a = ((src ushr 24) and 0xFF) / 255f
                    if (a <= 0f) continue
                    val dst = y * width + x
                    val dr = (r[dst].toInt() and 0xFF)
                    val dg = (g[dst].toInt() and 0xFF)
                    val db = (b[dst].toInt() and 0xFF)
                    val sr = (src ushr 16) and 0xFF
                    val sg = (src ushr 8) and 0xFF
                    val sb = src and 0xFF
                    r[dst] = (sr * a + dr * (1f - a)).toInt().toByte()
                    g[dst] = (sg * a + dg * (1f - a)).toInt().toByte()
                    b[dst] = (sb * a + db * (1f - a)).toInt().toByte()
                }
            }
        }
        return Planes(r, g, b)
    }

    private fun ByteArrayOutputStream.u8(value: Int) = write(value and 0xFF)

    private fun ByteArrayOutputStream.u16(value: Int) {
        write((value ushr 8) and 0xFF)
        write(value and 0xFF)
    }

    private fun ByteArrayOutputStream.u32(value: Int) {
        write((value ushr 24) and 0xFF)
        write((value ushr 16) and 0xFF)
        write((value ushr 8) and 0xFF)
        write(value and 0xFF)
    }

    private fun ByteArrayOutputStream.ascii(value: String) = write(value.toByteArray(Charsets.US_ASCII))

    private fun ByteArrayOutputStream.bytes(value: ByteArray) = write(value)

    private fun ByteArrayOutputStream.zeros(count: Int) {
        repeat(count) { write(0) }
    }
}
