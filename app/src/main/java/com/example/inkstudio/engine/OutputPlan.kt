package com.example.inkstudio.engine

import com.example.inkstudio.model.OutputSettings
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneOutputs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/*
 * Adapted from OpenToonz, toonz/sources/toonzlib/sceneproperties.cpp
 * (output blocks main and preview resolved to frame ranges and frame rates).
 *
 * OpenToonz
 * All contributions by DWANGO:
 * Copyright (c) 2016 - 2026, DWANGO Co., Ltd.
 * All other contributions:
 * Copyright (c) 2016 - 2026, the respective contributors.
 *
 * BSD 3-Clause "New" or "Revised" License
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright
 *    notice, this list of conditions and the following disclaimer in the
 *    documentation and/or other materials provided with the distribution.
 * 3. Neither the name of the copyright holder nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */

/** Resolved frame range and frame rate for one export. */
data class OutputPlan(
    val fps: Int,
    val startFrame: Int,
    val endFrame: Int,
    val step: Int,
    val shrink: Int,
    val startMs: Long,
    val spanMs: Long,
    /** True when the settings were left at their defaults, so the format keeps its old result. */
    val legacyDefaults: Boolean
) {
    /** Number of frames this plan samples, before a loop mode expands them. */
    val frameCount: Int
        get() {
            val count = endFrame - startFrame
            if (count <= 0) return 0
            return (count + step - 1) / step
        }

    companion object {
        /** Export timing from the `main` block. */
        fun forExport(outputs: SceneOutputs, sceneDurationMs: Long, legacyDefaultFps: Int = 24): OutputPlan =
            resolve(outputs.main, sceneDurationMs, legacyDefaultFps, OutputSettings())

        /** Preview timing from the `preview` block; its default shrink is 2. */
        fun forPreview(outputs: SceneOutputs, sceneDurationMs: Long, legacyDefaultFps: Int = 24): OutputPlan =
            resolve(outputs.preview, sceneDurationMs, legacyDefaultFps, SceneOutputs().preview)

        /**
         * Time of the single frame a still exporter draws, resolved from `main`.
         * Defaults keep the caller's playhead time, so old scenes export as before.
         */
        fun stillExportTimeMs(
            outputs: SceneOutputs,
            sceneDurationMs: Long,
            legacyTimeMs: Long,
            legacyDefaultFps: Int = 24
        ): Long {
            val plan = forExport(outputs, sceneDurationMs, legacyDefaultFps)
            return if (plan.legacyDefaults) legacyTimeMs else plan.startMs
        }

        /**
         * Raster scale after the `main` shrink; defaults keep the old scale.
         * Raster formats apply it; SVG/PDF/AI are resolution independent and use only time.
         */
        fun stillExportShrink(outputs: SceneOutputs, sceneDurationMs: Long): Int {
            val plan = forExport(outputs, sceneDurationMs)
            return if (plan.legacyDefaults) 1 else plan.shrink
        }

        /** Live preview playback window and frame rate, resolved from `preview`. */
        fun previewPlayback(outputs: SceneOutputs, sceneDurationMs: Long): PreviewPlayback {
            val plan = forPreview(outputs, sceneDurationMs)
            if (plan.legacyDefaults) {
                return PreviewPlayback(
                    startMs = 0L,
                    spanMs = max(1L, sceneDurationMs),
                    fps = plan.fps,
                    step = 1,
                    frameDelayMs = 0L,
                    legacyDefaults = true
                )
            }
            return PreviewPlayback(
                startMs = plan.startMs,
                spanMs = max(1L, plan.spanMs),
                fps = plan.fps,
                step = plan.step,
                frameDelayMs = max(16L, (1000.0 / plan.fps).roundToLong()),
                legacyDefaults = false
            )
        }

        fun resolve(
            settings: OutputSettings,
            sceneDurationMs: Long,
            legacyDefaultFps: Int = 24,
            defaults: OutputSettings = OutputSettings()
        ): OutputPlan {
            // A real change to shrink alone is not legacy; only the block defaults are.
            val legacy = settings == defaults
            val safeDuration = max(1L, sceneDurationMs)
            if (legacy) {
                val fps = legacyDefaultFps.coerceAtLeast(1)
                val total = max(1, ((safeDuration / 1000.0) * fps).roundToInt())
                return OutputPlan(
                    fps = fps,
                    startFrame = 0,
                    endFrame = total,
                    step = 1,
                    shrink = settings.shrink.coerceAtLeast(1),
                    startMs = 0L,
                    spanMs = safeDuration,
                    legacyDefaults = true
                )
            }
            val fps = if (settings.fps > 0.0) settings.fps.roundToInt().coerceAtLeast(1) else legacyDefaultFps.coerceAtLeast(1)
            val total = max(1, ((safeDuration / 1000.0) * fps).roundToInt())
            val startFrame = settings.rangeStart.coerceIn(0, max(0, total - 1))
            val endFrame = if (settings.rangeEnd <= 0) total else settings.rangeEnd.coerceIn(startFrame + 1, total)
            val step = settings.step.coerceAtLeast(1)
            val startMs = (startFrame * 1000.0 / fps).roundToInt().toLong()
            val endMs = (endFrame * 1000.0 / fps).roundToInt().toLong()
            val sampled = ((endFrame - startFrame) + step - 1) / step
            val sampledEndMs = if (step == 1) {
                endMs
            } else {
                val lastIndex = startFrame + max(0, sampled - 1) * step
                (lastIndex * 1000.0 / fps).roundToInt().toLong()
            }
            return OutputPlan(
                fps = fps,
                startFrame = startFrame,
                endFrame = endFrame,
                step = step,
                shrink = settings.shrink.coerceAtLeast(1),
                startMs = startMs,
                spanMs = max(1L, sampledEndMs - startMs),
                legacyDefaults = false
            )
        }
    }
}

/** Preview window for the live canvas playback. */
data class PreviewPlayback(
    val startMs: Long,
    val spanMs: Long,
    val fps: Int,
    val step: Int,
    val frameDelayMs: Long,
    val legacyDefaults: Boolean
) {
    /** Maps elapsed playback time into the preview window, quantized to preview frames. */
    fun timeAt(elapsedMs: Long, loopMode: PlaybackLoopMode): PreviewTime {
        val span = max(1L, spanMs)
        val frameMs = 1000.0 / fps.coerceAtLeast(1)
        val frame = ((elapsedMs / frameMs).toInt() / step.coerceAtLeast(1)) * step.coerceAtLeast(1)
        val quantizedElapsed = (frame * frameMs).roundToLong()
        val mapped = MotionEngine.sampleMotionTime(quantizedElapsed, span, loopMode)
        val stop = loopMode == PlaybackLoopMode.ONCE && elapsedMs >= span
        return PreviewTime(startMs + mapped, stop)
    }
}

/** One live preview time sample. */
data class PreviewTime(val timeMs: Long, val stop: Boolean)
