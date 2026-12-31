package com.example.inkstudio.engine

import android.graphics.Bitmap
import androidx.compose.ui.text.TextMeasurer
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SceneOutputs
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin dependency-free GIF89a encoder with NETSCAPE2.0 looping,
 * adaptive RGB palette quantization, and variable-code-size LZW compression.
 */
object AnimatedGifExporter {

    private const val DEFAULT_MAX_DIM = 480
    private const val DEFAULT_FPS = 12
    private const val MIN_DELAY_CS = 2 // 20ms minimum per GIF viewer conventions

    data class GifSpec(val width: Int, val height: Int, val fps: Int, val totalFrames: Int, val delayCs: Int)

    data class GifRenderPlan(
        val spec: GifSpec,
        val startMs: Long,
        val spanMs: Long,
        val step: Int = 1,
        val legacyDefaults: Boolean = true
    )

    data class ArgbFrame(val width: Int, val height: Int, val pixels: IntArray)

    fun computeSpec(
        artboard: Artboard,
        durationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        fps: Int = DEFAULT_FPS,
        maxDim: Int = DEFAULT_MAX_DIM
    ): GifSpec {
        val rawW = artboard.width.coerceAtLeast(1f)
        val rawH = artboard.height.coerceAtLeast(1f)
        val scale = min(1f, maxDim.toFloat() / max(rawW, rawH))
        val w = (rawW * scale).roundToInt().coerceAtLeast(64)
        val h = (rawH * scale).roundToInt().coerceAtLeast(64)
        val safeFps = fps.coerceIn(6, 24)
        val clampedDuration = durationMs.coerceIn(400L, 10_000L)
        val baseFrames = ((clampedDuration / 1000f) * safeFps).roundToInt().coerceAtLeast(4)
        val totalFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 2) {
            baseFrames * 2 - 2
        } else {
            baseFrames
        }
        val delayCs = (100f / safeFps).roundToInt().coerceAtLeast(MIN_DELAY_CS)
        return GifSpec(width = w, height = h, fps = safeFps, totalFrames = totalFrames, delayCs = delayCs)
    }

    /** Resolves the saved `main` output block into GIF frame count and start offset. */
    fun plan(
        artboard: Artboard,
        outputs: SceneOutputs,
        sceneDurationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        maxDim: Int = DEFAULT_MAX_DIM,
        legacyDefaultFps: Int = DEFAULT_FPS
    ): GifRenderPlan {
        val outputPlan = OutputPlan.forExport(outputs, sceneDurationMs, legacyDefaultFps)
        val rawW = artboard.width.coerceAtLeast(1f)
        val rawH = artboard.height.coerceAtLeast(1f)
        val shrinkScale = if (outputPlan.legacyDefaults) 1f else 1f / outputPlan.shrink.coerceAtLeast(1)
        val scale = min(1f, maxDim.toFloat() / max(rawW, rawH)) * shrinkScale
        val w = (rawW * scale).roundToInt().coerceAtLeast(64)
        val h = (rawH * scale).roundToInt().coerceAtLeast(64)
        val safeFps = outputPlan.fps.coerceIn(6, 24)
        val clampedDuration = outputPlan.spanMs.coerceIn(400L, 10_000L)
        val baseFrames = if (outputPlan.legacyDefaults) {
            ((clampedDuration / 1000f) * safeFps).roundToInt().coerceAtLeast(4)
        } else {
            outputPlan.frameCount.coerceAtLeast(1)
        }
        val totalFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 2) {
            baseFrames * 2 - 2
        } else {
            baseFrames
        }
        val delayCs = (100f / safeFps).roundToInt().coerceAtLeast(MIN_DELAY_CS)
        return GifRenderPlan(
            GifSpec(w, h, safeFps, totalFrames, delayCs),
            outputPlan.startMs,
            clampedDuration,
            outputPlan.step,
            outputPlan.legacyDefaults
        )
    }

    fun computeSpec(
        artboard: Artboard,
        outputs: SceneOutputs,
        sceneDurationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        maxDim: Int = DEFAULT_MAX_DIM,
        legacyDefaultFps: Int = DEFAULT_FPS
    ): GifSpec = plan(artboard, outputs, sceneDurationMs, loopMode, maxDim, legacyDefaultFps).spec

    fun fileName(artboard: Artboard): String {
        val slug = artboard.name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "motion" }
        return "$slug-motion.gif"
    }

    fun renderGif(
        outputFile: File,
        artboard: Artboard,
        nodes: List<SceneNode>,
        sceneDurationMs: Long,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        htmlPreviews: Map<String, Bitmap> = emptyMap(),
        outputs: SceneOutputs = SceneOutputs(),
        maxDim: Int = DEFAULT_MAX_DIM,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = runCatching {
        if (outputFile.exists()) outputFile.delete()
        outputFile.parentFile?.mkdirs()

        val renderPlan = plan(artboard, outputs, sceneDurationMs, loopMode, maxDim)
        val spec = renderPlan.spec
        val clampedDuration = renderPlan.spanMs
        val startMs = renderPlan.startMs
        val frames = ArrayList<ArgbFrame>(spec.totalFrames)
        val baseFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && spec.totalFrames > 2) {
            (spec.totalFrames + 2) / 2
        } else {
            spec.totalFrames
        }

        for (i in 0 until spec.totalFrames) {
            val sampleIndex = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 1) {
                val period = max(1, baseFrames - 1)
                val cycle = period * 2
                val idxInCycle = i % cycle
                if (idxInCycle <= period) idxInCycle else cycle - idxInCycle
            } else {
                i
            }
            val baseTimeMs = if (renderPlan.legacyDefaults) {
                if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 1) {
                    val period = max(1, baseFrames - 1)
                    ((sampleIndex.toFloat() / period.toFloat()) * clampedDuration).roundToInt().toLong()
                } else if (spec.totalFrames <= 1) {
                    0L
                } else {
                    ((i.toFloat() / (spec.totalFrames - 1).toFloat()) * clampedDuration).roundToInt().toLong()
                }
            } else {
                (sampleIndex.toLong() * renderPlan.step * 1000.0 / spec.fps).roundToInt().toLong()
            }
            val rawFrameMs = startMs + baseTimeMs

            val bmp = ScenePngExporter.renderFrameBitmap(
                artboard = artboard,
                nodes = nodes,
                outWidth = spec.width,
                outHeight = spec.height,
                timeMs = rawFrameMs,
                textMeasurer = textMeasurer,
                images = images,
                htmlPreviews = htmlPreviews
            )
            val pixels = IntArray(spec.width * spec.height)
            bmp.getPixels(pixels, 0, spec.width, 0, 0, spec.width, spec.height)
            bmp.recycle()
            frames.add(ArgbFrame(spec.width, spec.height, pixels))
            onProgress(((i + 1).toFloat() / spec.totalFrames.toFloat()) * 0.72f)
        }

        val bytes = encodeGif(
            frames = frames,
            delayCs = spec.delayCs,
            loopForever = loopMode != PlaybackLoopMode.ONCE
        )
        onProgress(0.95f)
        outputFile.writeBytes(bytes)
        onProgress(1f)
        outputFile
    }.onFailure {
        if (outputFile.exists()) runCatching { outputFile.delete() }
    }

    /**
     * Encodes a sequence of equal-sized ARGB frames into a valid GIF89a byte array.
     * Pure JVM with no Android framework dependencies.
     */
    fun encodeGif(
        frames: List<ArgbFrame>,
        delayCs: Int = 8,
        loopForever: Boolean = true
    ): ByteArray {
        require(frames.isNotEmpty()) { "At least one frame is required to encode GIF" }
        val width = frames.first().width
        val height = frames.first().height
        val safeDelay = delayCs.coerceAtLeast(MIN_DELAY_CS)
        val palette = buildAdaptivePalette(frames)
        val out = ByteArrayOutputStream(width * height * frames.size / 2 + 1024)

        // Header: GIF89a
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // Logical Screen Descriptor
        writeShortLE(out, width)
        writeShortLE(out, height)
        // Global Color Table Flag (1), Color Res (7 = 8-bit), Sort (0), Size (7 = 256 entries)
        out.write(0xF7)
        out.write(0x00) // Background color index
        out.write(0x00) // Pixel aspect ratio

        // Global Color Table (256 RGB triplets = 768 bytes)
        for (i in 0 until 256) {
            val c = if (i < palette.size) palette[i] else 0xFF000000.toInt()
            out.write((c shr 16) and 0xFF)
            out.write((c shr 8) and 0xFF)
            out.write(c and 0xFF)
        }

        // NETSCAPE2.0 looping application extension
        if (loopForever) {
            out.write(0x21)
            out.write(0xFF)
            out.write(0x0B)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(0x03)
            out.write(0x01)
            writeShortLE(out, 0) // 0 = infinite loop
            out.write(0x00)
        }

        val lookupCache = HashMap<Int, Int>(4096)
        for (frame in frames) {
            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(0x04)
            out.write(0x04) // Dispose: do not dispose (overwrite full frame)
            writeShortLE(out, safeDelay)
            out.write(0x00) // Transparent color index (unused)
            out.write(0x00)

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0) // left
            writeShortLE(out, 0) // top
            writeShortLE(out, width)
            writeShortLE(out, height)
            out.write(0x00) // No local color table, not interlaced

            // Quantize frame pixels to palette indices
            val indices = ByteArray(width * height)
            val px = frame.pixels
            for (i in px.indices) {
                val rgb = px[i] and 0x00FFFFFF
                val quantized = rgb and 0x00F8F8F8 // 5-5-5 cache key for high hit rate
                val idx = lookupCache.getOrPut(quantized) { nearestPaletteIndex(rgb, palette) }
                indices[i] = idx.toByte()
            }

            // LZW compress and write sub-blocks
            writeLzwData(out, indices, minCodeSize = 8)
        }

        // GIF Trailer
        out.write(0x3B)
        return out.toByteArray()
    }

    /** Builds a 256-color palette combining a 6x6x6 RGB cube, grayscale ramp, and top sampled colors. */
    private fun buildAdaptivePalette(frames: List<ArgbFrame>): IntArray {
        val counts = HashMap<Int, Int>(4096)
        val totalPixels = frames.first().pixels.size
        val step = max(1, totalPixels / 2048)
        for (frame in frames) {
            val px = frame.pixels
            var i = 0
            while (i < px.size) {
                val c = px[i] and 0x00FFFFFF
                // Bucket to 5-5-5 so near-identical tones merge into exact representative colors.
                val key = ((c shr 19) shl 10) or (((c shr 11) and 0x1F) shl 5) or ((c shr 3) and 0x1F)
                counts[key] = (counts[key] ?: 0) + 1
                i += step
            }
        }

        val palette = IntArray(256)
        var pos = 0

        // First reserve top 40 most frequent scene colors for crisp UI/brand reproduction.
        val topBuckets = counts.entries
            .sortedByDescending { it.value }
            .take(40)
        for ((bucket, _) in topBuckets) {
            if (pos >= 40) break
            val r = ((bucket shr 10) and 0x1F) * 255 / 31
            val g = ((bucket shr 5) and 0x1F) * 255 / 31
            val b = (bucket and 0x1F) * 255 / 31
            val packed = (r shl 16) or (g shl 8) or b
            if ((0 until pos).none { palette[it] == packed }) {
                palette[pos++] = packed
            }
        }

        // Fill remaining 216 slots with uniform 6x6x6 web-safe cube for faithful gradients & photos.
        val levels = intArrayOf(0, 51, 102, 153, 204, 255)
        for (r in levels) {
            for (g in levels) {
                for (b in levels) {
                    if (pos >= 256) return palette
                    palette[pos++] = (r shl 16) or (g shl 8) or b
                }
            }
        }

        // Fill any leftover slots with pure grayscale ramp.
        var gIdx = 0
        while (pos < 256) {
            val v = (gIdx * 255 / max(1, 255 - pos + gIdx)).coerceIn(0, 255)
            palette[pos++] = (v shl 16) or (v shl 8) or v
            gIdx++
        }
        return palette
    }

    private fun nearestPaletteIndex(rgb: Int, palette: IntArray): Int {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        var bestIdx = 0
        var bestDist = Int.MAX_VALUE
        for (i in palette.indices) {
            val p = palette[i]
            val dr = r - ((p shr 16) and 0xFF)
            val dg = g - ((p shr 8) and 0xFF)
            val db = b - (p and 0xFF)
            val dist = dr * dr * 3 + dg * dg * 4 + db * db * 2 // Weighted perceptual distance
            if (dist < bestDist) {
                bestDist = dist
                bestIdx = i
                if (dist == 0) break
            }
        }
        return bestIdx
    }

    private fun writeLzwData(out: ByteArrayOutputStream, indices: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        val maxTableSize = 4096

        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val dict = HashMap<Int, Int>(4096)

        val subBlock = ByteArray(255)
        var blockLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (blockLen > 0) {
                out.write(blockLen)
                out.write(subBlock, 0, blockLen)
                blockLen = 0
            }
        }

        fun emitCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                subBlock[blockLen++] = (bitBuf and 0xFF).toByte()
                if (blockLen == 255) flushSubBlock()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        emitCode(clearCode)
        var prefix = indices[0].toInt() and 0xFF

        for (i in 1 until indices.size) {
            val k = indices[i].toInt() and 0xFF
            val key = (prefix shl 12) or k
            val existing = dict[key]
            if (existing != null) {
                prefix = existing
            } else {
                emitCode(prefix)
                if (nextCode < maxTableSize) {
                    dict[key] = nextCode
                    if (nextCode == (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                    nextCode++
                } else {
                    emitCode(clearCode)
                    dict.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eoiCode + 1
                }
                prefix = k
            }
        }

        emitCode(prefix)
        emitCode(eoiCode)

        if (bitCount > 0) {
            subBlock[blockLen++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        out.write(0x00) // Block terminator
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }
}
