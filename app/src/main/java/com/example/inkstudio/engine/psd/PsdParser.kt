package com.example.inkstudio.engine.psd

import com.example.inkstudio.model.BlendModeType
import java.io.BufferedInputStream
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.util.zip.Inflater
import kotlin.math.abs

class PsdParseException(message: String) : IllegalArgumentException(message)

data class PsdGroupInfo(
    val id: String,
    val name: String,
    val parentId: String?,
    val visible: Boolean,
    val opacity: Float,
    val blendKey: String
)

data class PsdLayerInfo(
    val id: String,
    val name: String,
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
    val argb: IntArray,
    val opacity: Float,
    val blendMode: BlendModeType,
    val visible: Boolean,
    val groupId: String?,
    val sourceIndex: Int,
    val textRasterised: Boolean,
    val smartObjectRasterised: Boolean
)

data class PsdSkippedLayer(val name: String, val reason: String)

data class PsdDocument(
    val width: Int,
    val height: Int,
    val colorMode: Int,
    val depth: Int,
    val layers: List<PsdLayerInfo>,
    val groups: List<PsdGroupInfo>,
    val skipped: List<PsdSkippedLayer>,
    val warnings: List<String>
)

/**
 * Reads the layered part of a Photoshop PSD without a desktop library.
 *
 * The parser follows the public Adobe PSD file format: header, layer records,
 * section dividers, Unicode names, per-channel RLE/raw/ZIP data, opacity,
 * visibility and the common blend modes. Unsupported features skip only the
 * affected layer and add a named reason to [PsdDocument.skipped].
 *
 * Supported pixels: 8-bit RGB or grayscale PSD/PSB version 1. Layer masks,
 * clipping masks, adjustment/fill layers and 16/32-bit files are reported, not
 * guessed.
 */
object PsdParser {

    private const val MAX_PIXELS = 40_000_000L
    private const val MAX_CHANNEL_BYTES = 96 * 1024 * 1024

    fun parse(file: File): PsdDocument {
        Reader(file).use { reader ->
            val signature = reader.ascii(4)
            if (signature != "8BPS") {
                throw PsdParseException("This is not a Photoshop PSD file: the 8BPS signature is missing.")
            }
            val version = reader.u16()
            if (version != 1) {
                throw PsdParseException("PSB files are not supported yet. Save the file as PSD (version 1).")
            }
            reader.skipExact(6)
            reader.u16()
            val height = reader.u32Int()
            val width = reader.u32Int()
            val depth = reader.u16()
            val colorMode = reader.u16()
            if (width <= 0 || height <= 0) throw PsdParseException("This PSD has an empty canvas.")
            if (width.toLong() * height > MAX_PIXELS) {
                throw PsdParseException("This PSD is too large to open on the phone (${width} x $height).")
            }
            if (depth != 8) {
                throw PsdParseException("This PSD is ${depth}-bit. Only 8-bit PSD files are read on the phone.")
            }
            if (colorMode != COLOR_RGB && colorMode != COLOR_GRAYSCALE) {
                throw PsdParseException(
                    "This PSD uses ${colorModeName(colorMode)} colour. Only RGB and grayscale PSD files are read."
                )
            }

            val colorModeLength = reader.u32Int()
            reader.skipExact(colorModeLength.toLong())
            val imageResourcesLength = reader.u32Int()
            reader.skipExact(imageResourcesLength.toLong())

            val layerMaskLength = reader.u32Int()
            if (layerMaskLength <= 0) {
                throw PsdParseException("This PSD has no layer section. Save it with layers, not as a flattened copy.")
            }
            val layerMaskEnd = reader.position + layerMaskLength
            val layerInfoLength = reader.u32Int()
            if (layerInfoLength <= 0) {
                throw PsdParseException("This PSD has no layer records.")
            }
            val layerInfoEnd = reader.position + layerInfoLength
            val signedCount = reader.i16()
            val recordCount = abs(signedCount)
            if (recordCount <= 0) {
                throw PsdParseException("This PSD has no layer records.")
            }

            val records = ArrayList<RawRecord>(recordCount)
            repeat(recordCount) { records += readRecord(reader) }

            val groups = LinkedHashMap<String, MutableGroup>()
            val stack = ArrayDeque<String>()
            var currentGroupId: String? = null
            records.forEachIndexed { index, raw ->
                when (raw.sectionType) {
                    3 -> {
                        val id = "psd-group-${groups.size + 1}"
                        groups[id] = MutableGroup(
                            id = id,
                            name = "",
                            parentId = currentGroupId,
                            visible = raw.visible,
                            opacity = raw.opacity,
                            blendKey = raw.blendKey
                        )
                        stack.addLast(id)
                        currentGroupId = id
                    }

                    1, 2 -> {
                        if (stack.isNotEmpty()) {
                            val id = stack.removeLast()
                            val group = groups[id]
                            if (group != null) {
                                group.name = raw.name
                                group.visible = raw.visible
                                group.opacity = raw.opacity
                                group.blendKey = raw.blendKey
                            }
                            currentGroupId = stack.lastOrNull()
                        } else {
                            // A few writers put the named folder record before its children.
                            val id = "psd-group-${groups.size + 1}"
                            groups[id] = MutableGroup(
                                id = id,
                                name = raw.name,
                                parentId = currentGroupId,
                                visible = raw.visible,
                                opacity = raw.opacity,
                                blendKey = raw.blendKey
                            )
                            stack.addLast(id)
                            currentGroupId = id
                        }
                    }

                    else -> {
                        raw.groupId = currentGroupId
                        raw.sourceIndex = index
                    }
                }
            }
            while (stack.isNotEmpty()) {
                stack.removeLast()
            }

            val warnings = mutableListOf<String>()
            val skipped = mutableListOf<PsdSkippedLayer>()
            val layers = ArrayList<PsdLayerInfo>()

            records.forEach { raw ->
                if (raw.sectionType in 1..3) return@forEach
                val payloads = raw.channels.map { channel ->
                    if (channel.length < 2) {
                        ChannelPayload(0, ByteArray(0))
                    } else {
                        val compression = reader.u16()
                        val payloadLength = channel.length - 2
                        if (payloadLength > MAX_CHANNEL_BYTES) {
                            reader.skipExact(payloadLength.toLong())
                            ChannelPayload(compression, null)
                        } else {
                            ChannelPayload(compression, reader.bytes(payloadLength))
                        }
                    }
                }

                if (raw.skipReason != null) {
                    skipped += PsdSkippedLayer(raw.name, raw.skipReason)
                    return@forEach
                }
                if (raw.width <= 0 || raw.height <= 0) {
                    skipped += PsdSkippedLayer(raw.name, "empty layer bounds")
                    return@forEach
                }
                if (raw.channels.isEmpty()) {
                    val reason = when {
                        raw.text -> "live text has no raster pixels; rasterise the text in Photoshop to import it"
                        raw.smartObject -> "smart object has no embedded raster pixels"
                        else -> "no pixel data (adjustment or fill layer)"
                    }
                    skipped += PsdSkippedLayer(raw.name, reason)
                    return@forEach
                }

                val planes = HashMap<Int, ByteArray>()
                var decodeFailure: String? = null
                raw.channels.forEachIndexed { index, channel ->
                    val payload = payloads[index]
                    if (channel.id !in SUPPORTED_CHANNELS) return@forEachIndexed
                    if (payload.bytes == null) {
                        decodeFailure = "channel data is too large"
                        return@forEachIndexed
                    }
                    val decoded = decodeChannel(
                        payload.compression,
                        payload.bytes,
                        raw.width,
                        raw.height
                    )
                    if (decoded == null) {
                        decodeFailure = "unsupported ${compressionName(payload.compression)} channel data"
                    } else {
                        planes[channel.id] = decoded
                    }
                }

                if (decodeFailure != null) {
                    skipped += PsdSkippedLayer(raw.name, decodeFailure!!)
                    return@forEach
                }
                if (colorMode == COLOR_RGB && (planes[0] == null || planes[1] == null || planes[2] == null)) {
                    skipped += PsdSkippedLayer(raw.name, "missing RGB channel")
                    return@forEach
                }
                if (colorMode == COLOR_GRAYSCALE && planes[0] == null) {
                    skipped += PsdSkippedLayer(raw.name, "missing grayscale channel")
                    return@forEach
                }

                val group = raw.groupId?.let { groups[it] }
                var visible = raw.visible
                var opacity = raw.opacity
                var ancestor = group
                while (ancestor != null) {
                    if (!ancestor.visible) visible = false
                    opacity *= ancestor.opacity
                    ancestor = ancestor.parentId?.let { groups[it] }
                }

                val argb = buildArgb(
                    planes = planes,
                    width = raw.width,
                    height = raw.height,
                    colorMode = colorMode
                )
                layers += PsdLayerInfo(
                    id = "psd-layer-${layers.size + 1}",
                    name = raw.name.ifBlank { "Layer ${layers.size + 1}" },
                    left = raw.left,
                    top = raw.top,
                    width = raw.width,
                    height = raw.height,
                    argb = argb,
                    opacity = opacity.coerceIn(0f, 1f),
                    blendMode = blendModeOf(raw.blendKey),
                    visible = visible,
                    groupId = raw.groupId,
                    sourceIndex = raw.sourceIndex,
                    textRasterised = raw.text,
                    smartObjectRasterised = raw.smartObject
                )
                if (raw.text) {
                    warnings += "Text layer \"${raw.name}\" came in as a raster image."
                }
                if (raw.smartObject) {
                    warnings += "Smart object \"${raw.name}\" came in as a raster image."
                }
            }

            if (layers.isEmpty()) {
                val reasons = skipped.take(4).joinToString("; ") { "\"${it.name}\": ${it.reason}" }
                throw PsdParseException(
                    "No readable layers in this PSD." + if (reasons.isBlank()) "" else " $reasons"
                )
            }

            // PSD records run top-to-bottom. The native scene list runs bottom-to-top.
            val ordered = layers.sortedByDescending { it.sourceIndex }
            val outputGroups = groups.values.map {
                PsdGroupInfo(
                    id = it.id,
                    name = it.name.ifBlank { "Group" },
                    parentId = it.parentId,
                    visible = it.visible,
                    opacity = it.opacity,
                    blendKey = it.blendKey
                )
            }
            groups.values.forEach { group ->
                if (group.blendKey.isNotBlank() && group.blendKey != "pass" && group.blendKey != "norm") {
                    warnings += "Group \"${group.name.ifBlank { "Group" }}\" blend mode ${group.blendKey.trim()} is shown as Normal."
                }
                if (group.opacity < 0.999f) {
                    warnings += "Group \"${group.name.ifBlank { "Group" }}\" opacity is shown at 100%."
                }
            }

            // Move past any layer-info padding and the global mask block.
            if (reader.position < layerInfoEnd) reader.skipExact(layerInfoEnd - reader.position)
            if (reader.position < layerMaskEnd) reader.skipExact(layerMaskEnd - reader.position)

            return PsdDocument(
                width = width,
                height = height,
                colorMode = colorMode,
                depth = depth,
                layers = ordered,
                groups = outputGroups,
                skipped = skipped,
                warnings = warnings.distinct()
            )
        }
    }

    private fun readRecord(reader: Reader): RawRecord {
        val top = reader.i32()
        val left = reader.i32()
        val bottom = reader.i32()
        val right = reader.i32()
        val channelCount = reader.u16()
        val channels = ArrayList<ChannelInfo>(channelCount)
        repeat(channelCount) {
            channels += ChannelInfo(id = reader.i16(), length = reader.u32Int())
        }
        val blendSignature = reader.ascii(4)
        if (blendSignature != "8BIM" && blendSignature != "8B64") {
            throw PsdParseException("A layer record has a bad blend signature.")
        }
        val blendKey = reader.ascii(4)
        val opacityByte = reader.u8()
        val clipping = reader.u8()
        val flags = reader.u8()
        reader.u8() // filler

        val extraLength = reader.u32Int()
        val extraEnd = reader.position + extraLength
        val maskLength = reader.u32Int()
        val hasMask = maskLength > 0
        reader.skipExact(maskLength.toLong())
        val blendRangesLength = reader.u32Int()
        reader.skipExact(blendRangesLength.toLong())
        val nameLength = reader.u8()
        val pascalName = reader.bytes(nameLength).toString(Charsets.ISO_8859_1)
        val namePad = (4 - ((nameLength + 1) % 4)) % 4
        reader.skipExact(namePad.toLong())

        var unicodeName: String? = null
        var sectionType = 0
        var text = false
        var smartObject = false
        var vectorMask = false
        while (reader.position + 12 <= extraEnd) {
            val sig = reader.ascii(4)
            if (sig != "8BIM" && sig != "8B64") {
                // Unknown trailing padding. Stop rather than invent blocks.
                break
            }
            val key = reader.ascii(4)
            val length = reader.u32Int()
            if (length < 0 || reader.position + length > extraEnd) break
            val data = if (length <= 1_000_000) reader.bytes(length) else {
                reader.skipExact(length.toLong())
                null
            }
            when (key) {
                "luni" -> {
                    if (data != null && data.size >= 4) {
                        val characterCount = readIntBe(data, 0).coerceIn(0, (data.size - 4) / 2)
                        val byteCount = characterCount * 2
                        val chars = ByteArray(byteCount)
                        System.arraycopy(data, 4, chars, 0, chars.size)
                        unicodeName = String(chars, Charsets.UTF_16BE).trimEnd('\u0000')
                    }
                }

                "lsct", "lsdk" -> {
                    if (data != null && data.size >= 4) {
                        sectionType = readIntBe(data, 0)
                        if (sectionType !in 1..3) sectionType = 0
                    }
                }

                "TySh" -> text = true
                "SoLd", "SoLE", "PlLd" -> smartObject = true
                "vmsk", "vsms", "vstk", "vscg" -> vectorMask = true
            }
            if (length % 2 != 0 && reader.position < extraEnd) reader.skipExact(1)
        }
        if (reader.position < extraEnd) reader.skipExact(extraEnd - reader.position)

        val width = right - left
        val height = bottom - top
        val visible = (flags and 0x02) == 0
        val opacity = (opacityByte / 255f).coerceIn(0f, 1f)
        val skipReason = when {
            clipping != 0 -> "clipping mask is not supported"
            hasMask -> "layer mask is not supported"
            vectorMask -> "vector mask is not supported"
            blendModeOrNull(blendKey) == null -> "blend mode ${blendKey.trim()} is not supported"
            else -> null
        }
        return RawRecord(
            name = unicodeName?.takeIf { it.isNotBlank() } ?: pascalName,
            left = left,
            top = top,
            width = width,
            height = height,
            channels = channels,
            blendKey = blendKey,
            opacity = opacity,
            visible = visible,
            sectionType = sectionType,
            text = text,
            smartObject = smartObject,
            skipReason = skipReason
        )
    }

    private fun decodeChannel(compression: Int, payload: ByteArray, width: Int, height: Int): ByteArray? {
        val expected = width * height
        if (expected <= 0) return null
        return when (compression) {
            0 -> if (payload.size >= expected) payload.copyOf(expected) else null
            1 -> decodeRle(payload, width, height)
            2 -> decodeZip(payload, width, height, prediction = false)
            3 -> decodeZip(payload, width, height, prediction = true)
            else -> null
        }
    }

    private fun decodeRle(payload: ByteArray, width: Int, height: Int): ByteArray? {
        if (payload.size < height * 2) return null
        val rowCounts = IntArray(height)
        var cursor = 0
        repeat(height) {
            val hi = payload[cursor++].toInt() and 0xFF
            val lo = payload[cursor++].toInt() and 0xFF
            rowCounts[it] = (hi shl 8) or lo
        }
        val output = ByteArray(width * height)
        var outPos = 0
        repeat(height) { row ->
            val end = minOf(payload.size, cursor + rowCounts[row])
            var i = cursor
            var written = 0
            while (i < end && written < width) {
                val n = payload[i++].toInt()
                when {
                    n >= 0 -> {
                        val count = n + 1
                        repeat(count) {
                            if (i < end && written < width) output[outPos + written++] = payload[i++]
                        }
                    }
                    n != -128 -> {
                        if (i < end) {
                            val value = payload[i++]
                            val count = 1 - n
                            repeat(count) {
                                if (written < width) output[outPos + written++] = value
                            }
                        }
                    }
                }
            }
            if (written < width) return null
            cursor += rowCounts[row]
            outPos += width
        }
        return output
    }

    private fun decodeZip(payload: ByteArray, width: Int, height: Int, prediction: Boolean): ByteArray? {
        val expected = width * height
        val output = ByteArray(expected)
        val inflater = Inflater()
        try {
            inflater.setInput(payload)
            var offset = 0
            while (offset < expected && !inflater.finished()) {
                val read = inflater.inflate(output, offset, expected - offset)
                if (read == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    offset += read
                }
            }
            if (offset != expected) return null
        } finally {
            inflater.end()
        }
        if (prediction) {
            for (row in 0 until height) {
                val start = row * width
                for (x in 1 until width) {
                    output[start + x] = (output[start + x] + output[start + x - 1]).toByte()
                }
            }
        }
        return output
    }

    private fun buildArgb(
        planes: Map<Int, ByteArray>,
        width: Int,
        height: Int,
        colorMode: Int
    ): IntArray {
        val out = IntArray(width * height)
        val alpha = planes[-1]
        for (i in out.indices) {
            val a = (alpha?.get(i)?.toInt() ?: 255) and 0xFF
            val r: Int
            val g: Int
            val b: Int
            if (colorMode == COLOR_GRAYSCALE) {
                val gray = (planes[0]?.get(i)?.toInt() ?: 0) and 0xFF
                r = gray
                g = gray
                b = gray
            } else {
                r = (planes[0]?.get(i)?.toInt() ?: 0) and 0xFF
                g = (planes[1]?.get(i)?.toInt() ?: 0) and 0xFF
                b = (planes[2]?.get(i)?.toInt() ?: 0) and 0xFF
            }
            out[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        return out
    }

    private fun blendModeOf(key: String): BlendModeType =
        blendModeOrNull(key) ?: BlendModeType.NORMAL

    private fun blendModeOrNull(key: String): BlendModeType? = when (key) {
        "norm", "pass" -> BlendModeType.NORMAL
        "mul " -> BlendModeType.MULTIPLY
        "scrn" -> BlendModeType.SCREEN
        "over" -> BlendModeType.OVERLAY
        "dark" -> BlendModeType.DARKEN
        "lite" -> BlendModeType.LIGHTEN
        else -> null
    }

    private fun compressionName(value: Int): String = when (value) {
        0 -> "raw"
        1 -> "RLE"
        2 -> "ZIP"
        3 -> "ZIP prediction"
        else -> "compression $value"
    }

    private fun colorModeName(value: Int): String = when (value) {
        0 -> "Bitmap"
        1 -> "grayscale"
        2 -> "indexed"
        3 -> "RGB"
        4 -> "CMYK"
        7 -> "multichannel"
        8 -> "duotone"
        9 -> "Lab"
        else -> "mode $value"
    }

    private fun readIntBe(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) shl 24 or
            ((data[offset + 1].toInt() and 0xFF) shl 16) or
            ((data[offset + 2].toInt() and 0xFF) shl 8) or
            (data[offset + 3].toInt() and 0xFF)

    private data class ChannelInfo(val id: Int, val length: Int)

    private data class ChannelPayload(val compression: Int, val bytes: ByteArray?)

    private data class RawRecord(
        val name: String,
        val left: Int,
        val top: Int,
        val width: Int,
        val height: Int,
        val channels: List<ChannelInfo>,
        val blendKey: String,
        val opacity: Float,
        val visible: Boolean,
        val sectionType: Int,
        val text: Boolean,
        val smartObject: Boolean,
        val skipReason: String?
    ) {
        var groupId: String? = null
        var sourceIndex: Int = 0
    }

    private data class MutableGroup(
        val id: String,
        var name: String,
        val parentId: String?,
        var visible: Boolean,
        var opacity: Float,
        var blendKey: String
    )

    private class Reader(file: File) : Closeable {
        private val input = BufferedInputStream(FileInputStream(file), 1 shl 16)
        var position: Long = 0L
            private set

        fun u8(): Int {
            val value = input.read()
            if (value < 0) throw EOFException("Unexpected end of PSD file")
            position++
            return value
        }

        fun u16(): Int = (u8() shl 8) or u8()

        fun i16(): Int = u16().toShort().toInt()

        fun u32Int(): Int {
            val value = u32()
            if (value > Int.MAX_VALUE) throw PsdParseException("A PSD section is too large to read.")
            return value.toInt()
        }

        fun i32(): Int = u32().toInt()

        fun u32(): Long {
            var value = 0L
            repeat(4) { value = (value shl 8) or u8().toLong() }
            return value
        }

        fun bytes(count: Int): ByteArray {
            if (count < 0) throw PsdParseException("Bad PSD length.")
            val data = ByteArray(count)
            var offset = 0
            while (offset < count) {
                val read = input.read(data, offset, count - offset)
                if (read < 0) throw EOFException("Unexpected end of PSD file")
                offset += read
            }
            position += count
            return data
        }

        fun ascii(count: Int): String = bytes(count).toString(Charsets.US_ASCII)

        fun skipExact(count: Long) {
            if (count < 0) throw PsdParseException("Bad PSD length.")
            var left = count
            while (left > 0) {
                val skipped = input.skip(left)
                if (skipped <= 0) {
                    if (input.read() < 0) throw EOFException("Unexpected end of PSD file")
                    left--
                    position++
                } else {
                    left -= skipped
                    position += skipped
                }
            }
        }

        override fun close() = input.close()
    }

    private const val COLOR_GRAYSCALE = 1
    private const val COLOR_RGB = 3
    private val SUPPORTED_CHANNELS = setOf(-1, 0, 1, 2)
}
