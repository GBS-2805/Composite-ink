package com.example.inkstudio.engine.psd

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.Arrays

/**
 * Writes a layered PSD (8BPS version 1, 8-bit RGB, raw channels) that
 * [PsdParser] reads back: a merged composite image plus one record per raster
 * layer. [layers] run bottom-to-top, matching the native scene list; PSD layer
 * records are stored top-most first.
 *
 * [writeTo] streams to the sink. It holds one layer plane, one channel plane of
 * the layout canvas and the caller's layer pixels at a time, never the whole
 * file, so a multi-board export at 2× fits the Android heap.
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
        val out = ByteArrayOutputStream()
        writeTo(out, layers, width, height)
        return out.toByteArray()
    }

    /** Streams the PSD to [out]; nothing larger than one channel plane is allocated. */
    fun writeTo(out: OutputStream, layers: List<Layer>, width: Int, height: Int) {
        require(width in 1..MAX_DIMENSION && height in 1..MAX_DIMENSION) { "PSD canvas must be 1..30000 px" }
        layers.forEach { layer ->
            require(layer.width >= 0 && layer.height >= 0) { "Layer bounds must not be negative" }
            require(
                layer.width.toLong() * layer.height.toLong() <= Int.MAX_VALUE &&
                    layer.argb.size.toLong() >= layer.width.toLong() * layer.height
            ) { "Layer pixels do not match its bounds" }
        }

        val records = layers.reversed() // top-most first
        val extras = records.map { extraBlock(it.name) }
        var recordsSize = 0L
        var channelSize = 0L
        records.forEachIndexed { i, layer ->
            val plane = layer.width.toLong() * layer.height.toLong()
            // rect 16, channel count 2, 4 × (id 2 + length 4), "8BIM" + "norm" 8, flags 4, extra length 4, extra.
            recordsSize += 16 + 2 + 4 * 6 + 4 * 2 + 4 + 4 + extras[i].size
            channelSize += 4 * (2 + plane)
        }
        val infoRaw = 2 + recordsSize + channelSize
        val infoPadded = infoRaw + (infoRaw % 2)
        val sectionLength = 4 + infoPadded + 4
        require(infoPadded <= Int.MAX_VALUE && sectionLength <= Int.MAX_VALUE) { "PSD is too large" }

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

        // Layer and mask information: length, layer info length, records, channel data, pad, empty global mask.
        out.u32(sectionLength.toInt())
        out.u32(infoPadded.toInt())
        out.u16(records.size)
        records.forEachIndexed { i, layer -> writeRecord(out, layer, extras[i]) }

        val plane = ByteArray(records.maxOfOrNull { it.width * it.height } ?: 0)
        records.forEach { layer -> writeChannels(out, layer, plane) }
        if (infoRaw % 2 != 0L) out.u8(0)
        out.u32(0)

        // Composite image: raw RGB planes, one plane at a time, blended bottom-to-top.
        out.u16(0)
        writeComposite(out, layers, width, height)
    }

    /** Layer extra data: mask, blending ranges, Pascal name, Unicode name block (luni). */
    private fun extraBlock(layerName: String): ByteArray {
        val extra = ByteArrayOutputStream()
        extra.u32(0) // layer mask data
        extra.u32(0) // blending ranges
        val nameBytes = layerName.toByteArray(Charsets.ISO_8859_1).let { if (it.size > 255) it.copyOf(255) else it }
        extra.u8(nameBytes.size)
        extra.bytes(nameBytes)
        extra.zeros((4 - ((nameBytes.size + 1) % 4)) % 4)
        val chars = layerName.take(255).toByteArray(Charsets.UTF_16BE)
        var uniLength = 4 + chars.size
        val uniPad = (4 - (uniLength % 4)) % 4
        uniLength += uniPad
        extra.ascii("8BIM")
        extra.ascii("luni")
        extra.u32(uniLength)
        extra.u32(chars.size / 2)
        extra.bytes(chars)
        extra.zeros(uniPad)
        return extra.toByteArray()
    }

    private fun writeRecord(out: OutputStream, layer: Layer, extra: ByteArray) {
        out.u32(layer.top)
        out.u32(layer.left)
        out.u32(layer.top + layer.height)
        out.u32(layer.left + layer.width)
        val planeSize = layer.width.toLong() * layer.height.toLong()
        out.u16(4) // channels: alpha, R, G, B
        listOf(-1, 0, 1, 2).forEach { id ->
            out.u16(if (id < 0) 0xFFFF else id)
            out.u32((2 + planeSize).toInt())
        }
        out.ascii("8BIM")
        out.ascii("norm")
        out.u8(255) // opacity
        out.u8(0) // clipping
        out.u8(0) // flags (visible)
        out.u8(0) // filler
        out.u32(extra.size)
        out.bytes(extra)
    }

    private fun writeChannels(out: OutputStream, layer: Layer, plane: ByteArray) {
        val size = layer.width * layer.height
        writePlane(out, layer, plane, size) { px -> (px ushr 24) and 0xFF }
        writePlane(out, layer, plane, size) { px -> (px ushr 16) and 0xFF }
        writePlane(out, layer, plane, size) { px -> (px ushr 8) and 0xFF }
        writePlane(out, layer, plane, size) { px -> px and 0xFF }
    }

    private inline fun writePlane(out: OutputStream, layer: Layer, plane: ByteArray, size: Int, channel: (Int) -> Int) {
        out.u16(0) // raw
        val argb = layer.argb
        for (i in 0 until size) {
            plane[i] = channel(argb[i]).toByte()
        }
        out.write(plane, 0, size)
    }

    /** Writes R, G then B planes of the merged image; one canvas-sized byte array is reused. */
    private fun writeComposite(out: OutputStream, layers: List<Layer>, width: Int, height: Int) {
        val size = width.toLong() * height.toLong()
        require(size <= Int.MAX_VALUE) { "PSD canvas is too large" }
        val canvas = ByteArray(size.toInt())
        for (shift in intArrayOf(16, 8, 0)) {
            Arrays.fill(canvas, 0)
            layers.forEach { layer -> blendChannel(canvas, layer, width, height, shift) }
            out.write(canvas)
        }
    }

    private fun blendChannel(canvas: ByteArray, layer: Layer, width: Int, height: Int, shift: Int) {
        val argb = layer.argb
        for (ly in 0 until layer.height) {
            val y = layer.top + ly
            if (y < 0 || y >= height) continue
            for (lx in 0 until layer.width) {
                val x = layer.left + lx
                if (x < 0 || x >= width) continue
                val src = argb[ly * layer.width + lx]
                val alpha = (src ushr 24) and 0xFF
                if (alpha == 0) continue
                val dst = y * width + x
                val s = (src ushr shift) and 0xFF
                if (alpha == 255) {
                    canvas[dst] = s.toByte()
                } else {
                    val a = alpha / 255f
                    val d = canvas[dst].toInt() and 0xFF
                    canvas[dst] = (s * a + d * (1f - a)).toInt().toByte()
                }
            }
        }
    }

    private fun OutputStream.u8(value: Int) = write(value and 0xFF)

    private fun OutputStream.u16(value: Int) {
        write((value ushr 8) and 0xFF)
        write(value and 0xFF)
    }

    private fun OutputStream.u32(value: Int) {
        write((value ushr 24) and 0xFF)
        write((value ushr 16) and 0xFF)
        write((value ushr 8) and 0xFF)
        write(value and 0xFF)
    }

    private fun OutputStream.ascii(value: String) = write(value.toByteArray(Charsets.US_ASCII))

    private fun OutputStream.bytes(value: ByteArray) = write(value)

    private fun OutputStream.zeros(count: Int) {
        repeat(count) { write(0) }
    }
}
