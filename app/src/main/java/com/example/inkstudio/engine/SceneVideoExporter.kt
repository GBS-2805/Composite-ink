package com.example.inkstudio.engine

import android.graphics.Bitmap
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.compose.ui.text.TextMeasurer
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SceneOutputs
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Encodes the active artboard timeline to an H.264 MP4 file using Android's
 * built-in MediaCodec + MediaMuxer with zero extra dependencies.
 */
object SceneVideoExporter {

    private const val MIME_TYPE = MediaFormat.MIMETYPE_VIDEO_AVC
    private const val I_FRAME_INTERVAL_SEC = 1
    private const val TIMEOUT_US = 10_000L

    enum class ExportResolution(val label: String, val maxDim: Int) {
        HD_720("720p", 720),
        FHD_1080("1080p", 1080)
    }

    data class VideoSpec(val width: Int, val height: Int, val fps: Int, val totalFrames: Int)

    data class VideoRenderPlan(
        val spec: VideoSpec,
        val startMs: Long,
        val spanMs: Long,
        val step: Int = 1,
        val legacyDefaults: Boolean = true
    )

    fun computeSpec(
        artboard: Artboard,
        durationMs: Long,
        resolution: ExportResolution = ExportResolution.HD_720,
        fps: Int = 24,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP
    ): VideoSpec {
        val rawW = artboard.width.coerceAtLeast(1f)
        val rawH = artboard.height.coerceAtLeast(1f)
        val maxDim = resolution.maxDim.toFloat()
        val scale = min(1f, maxDim / max(rawW, rawH))
        val w = evenFloor((rawW * scale).roundToInt().coerceAtLeast(128))
        val h = evenFloor((rawH * scale).roundToInt().coerceAtLeast(128))
        val safeFps = fps.coerceIn(12, 30)
        val clampedDuration = durationMs.coerceIn(500L, 12_000L)
        val baseFrames = ((clampedDuration / 1000f) * safeFps).roundToInt().coerceAtLeast(safeFps / 2)
        val totalFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 2) {
            baseFrames * 2 - 2
        } else {
            baseFrames
        }
        return VideoSpec(w, h, safeFps, totalFrames)
    }

    /** Resolves the saved `main` output block into frame count and start offset. */
    fun plan(
        artboard: Artboard,
        outputs: SceneOutputs,
        sceneDurationMs: Long,
        resolution: ExportResolution = ExportResolution.HD_720,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        legacyDefaultFps: Int = 24
    ): VideoRenderPlan {
        val outputPlan = OutputPlan.forExport(outputs, sceneDurationMs, legacyDefaultFps)
        val rawW = artboard.width.coerceAtLeast(1f)
        val rawH = artboard.height.coerceAtLeast(1f)
        val maxDim = resolution.maxDim.toFloat()
        val shrinkScale = if (outputPlan.legacyDefaults) 1f else 1f / outputPlan.shrink.coerceAtLeast(1)
        val scale = min(1f, maxDim / max(rawW, rawH)) * shrinkScale
        val w = evenFloor((rawW * scale).roundToInt().coerceAtLeast(128))
        val h = evenFloor((rawH * scale).roundToInt().coerceAtLeast(128))
        val safeFps = outputPlan.fps.coerceIn(12, 30)
        val clampedDuration = outputPlan.spanMs.coerceIn(500L, 12_000L)
        val baseFrames = if (outputPlan.legacyDefaults) {
            ((clampedDuration / 1000f) * safeFps).roundToInt().coerceAtLeast(safeFps / 2)
        } else {
            outputPlan.frameCount.coerceAtLeast(1)
        }
        val totalFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 2) {
            baseFrames * 2 - 2
        } else {
            baseFrames
        }
        return VideoRenderPlan(
            VideoSpec(w, h, safeFps, totalFrames),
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
        resolution: ExportResolution = ExportResolution.HD_720,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        legacyDefaultFps: Int = 24
    ): VideoSpec = plan(artboard, outputs, sceneDurationMs, resolution, loopMode, legacyDefaultFps).spec

    fun fileName(artboard: Artboard, resolution: ExportResolution = ExportResolution.HD_720): String {
        val slug = artboard.name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "motion" }
        return "$slug-motion-${resolution.label}.mp4"
    }

    fun renderMp4(
        outputFile: File,
        artboard: Artboard,
        nodes: List<SceneNode>,
        sceneDurationMs: Long,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        htmlPreviews: Map<String, Bitmap> = emptyMap(),
        outputs: SceneOutputs = SceneOutputs(),
        resolution: ExportResolution = ExportResolution.HD_720,
        loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = runCatching {
        if (outputFile.exists()) outputFile.delete()
        outputFile.parentFile?.mkdirs()

        val renderPlan = plan(artboard, outputs, sceneDurationMs, resolution, loopMode)
        val spec = renderPlan.spec
        val clampedDuration = renderPlan.spanMs
        val startMs = renderPlan.startMs
        val bitRate = (spec.width * spec.height * (if (resolution == ExportResolution.FHD_1080) 5 else 4))
            .coerceIn(1_200_000, 8_000_000)

        val format = MediaFormat.createVideoFormat(MIME_TYPE, spec.width, spec.height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, spec.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL_SEC)
        }

        val codec = MediaCodec.createEncoderByType(MIME_TYPE)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()
        val argb = IntArray(spec.width * spec.height)
        val yuv = ByteArray(spec.width * spec.height * 3 / 2)
        var isSemiPlanar = true

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val chosenColor = runCatching {
                codec.inputFormat.getInteger(MediaFormat.KEY_COLOR_FORMAT)
            }.getOrDefault(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar)
            isSemiPlanar = chosenColor != MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            codec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val frameDurationUs = 1_000_000L / spec.fps

            fun drain(endOfStream: Boolean) {
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Encoder output format changed twice")
                            trackIndex = muxer!!.addTrack(codec.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer!!.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val baseFrames = if (loopMode == PlaybackLoopMode.BOOMERANG && spec.totalFrames > 2) {
                (spec.totalFrames + 2) / 2
            } else {
                spec.totalFrames
            }

            for (frameIdx in 0 until spec.totalFrames) {
                val sampleIndex = if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 1) {
                    val period = max(1, baseFrames - 1)
                    val cycle = period * 2
                    val idxInCycle = frameIdx % cycle
                    if (idxInCycle <= period) idxInCycle else cycle - idxInCycle
                } else {
                    frameIdx
                }
                val baseTimeMs = if (renderPlan.legacyDefaults) {
                    if (loopMode == PlaybackLoopMode.BOOMERANG && baseFrames > 1) {
                        val period = max(1, baseFrames - 1)
                        ((sampleIndex.toFloat() / period.toFloat()) * clampedDuration).roundToInt().toLong()
                    } else if (spec.totalFrames <= 1) {
                        0L
                    } else {
                        ((frameIdx.toFloat() / (spec.totalFrames - 1).toFloat()) * clampedDuration).roundToInt().toLong()
                    }
                } else {
                    (sampleIndex.toLong() * renderPlan.step * 1000.0 / spec.fps).roundToInt().toLong()
                }
                val timeMs = startMs + baseTimeMs
                val bmp = ScenePngExporter.renderFrameBitmap(
                    artboard = artboard,
                    nodes = nodes,
                    outWidth = spec.width,
                    outHeight = spec.height,
                    timeMs = timeMs,
                    textMeasurer = textMeasurer,
                    images = images,
                    htmlPreviews = htmlPreviews
                )
                bmp.getPixels(argb, 0, spec.width, 0, 0, spec.width, spec.height)
                bmp.recycle()
                argbToYuv420(argb, spec.width, spec.height, yuv, semiPlanar = isSemiPlanar)

                val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inIdx >= 0) {
                    val ptsUs = frameIdx * frameDurationUs
                    // A flexible YUV buffer keeps the codec's own plane layout (planar or
                    // semi-planar, with row padding). Fill the Image planes so the chroma
                    // lands where the encoder reads it; packed bytes lose the color.
                    val inputImage = runCatching { codec.getInputImage(inIdx) }.getOrNull()
                    if (inputImage != null) {
                        argbToYuvImage(argb, spec.width, spec.height, inputImage)
                        codec.queueInputBuffer(inIdx, 0, spec.width * spec.height * 3 / 2, ptsUs, 0)
                    } else {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            val copyLen = min(inBuf.remaining(), yuv.size)
                            inBuf.put(yuv, 0, copyLen)
                            codec.queueInputBuffer(inIdx, 0, copyLen, ptsUs, 0)
                        }
                    }
                }
                drain(endOfStream = false)
                onProgress((frameIdx + 1).toFloat() / spec.totalFrames.toFloat())
            }

            val eosIdx = codec.dequeueInputBuffer(TIMEOUT_US)
            if (eosIdx >= 0) {
                codec.queueInputBuffer(
                    eosIdx,
                    0,
                    0,
                    spec.totalFrames * frameDurationUs,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }
            drain(endOfStream = true)
            outputFile
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }.onFailure {
        if (outputFile.exists()) runCatching { outputFile.delete() }
    }

    private fun evenFloor(v: Int): Int = if (v % 2 == 0) v else v - 1

    private fun argbToYuvImage(pixels: IntArray, width: Int, height: Int, image: Image) {
        val planes = image.planes
        if (planes.size < 3) return
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]
        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        var i = 0
        for (y in 0 until height) {
            var yPos = y * yPlane.rowStride
            val chromaRow = (y and 1) == 0
            val cy = y / 2
            val uRow = cy * uPlane.rowStride
            val vRow = cy * vPlane.rowStride
            for (x in 0 until width) {
                val pixel = pixels[i++]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val luma = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(0, 255)
                yBuf.put(yPos, luma.toByte())
                yPos += yPlane.pixelStride

                if (chromaRow && (x and 1) == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(0, 255)
                    val cx = x / 2
                    uBuf.put(uRow + cx * uPlane.pixelStride, u.toByte())
                    vBuf.put(vRow + cx * vPlane.pixelStride, v.toByte())
                }
            }
        }
    }

    private fun argbToYuv420(
        argb: IntArray,
        width: Int,
        height: Int,
        out: ByteArray,
        semiPlanar: Boolean
    ) {
        val frameSize = width * height
        var yIndex = 0
        var uvIndex = frameSize
        val qSize = frameSize / 4
        var vIndex = frameSize + qSize

        var i = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = argb[i++]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val luma = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                out[yIndex++] = luma.coerceIn(0, 255).toByte()

                if ((y and 1) == 0 && (x and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val ub = u.coerceIn(0, 255).toByte()
                    val vb = v.coerceIn(0, 255).toByte()
                    if (semiPlanar) {
                        out[uvIndex++] = ub
                        out[uvIndex++] = vb
                    } else {
                        out[uvIndex++] = ub
                        out[vIndex++] = vb
                    }
                }
            }
        }
    }
}
