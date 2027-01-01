package com.example.inkstudio.model

import kotlinx.serialization.Serializable

/*
 * Adapted from OpenToonz, toonz/sources/toonzlib/sceneproperties.cpp
 * (saveData writes output blocks named main and preview with the same fields)
 * and include/toonz/toutputproperties.h (TOutputProperties).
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

/**
 * Render output settings shared by the final output and the preview.
 * Range is in frames; 0 for [rangeEnd] means the scene end.
 */
@Serializable
data class OutputSettings(
    val rangeStart: Int = 0,
    val rangeEnd: Int = 0,
    val step: Int = 1,
    val shrink: Int = 1,
    val fps: Double = 24.0,
    val path: String = "",
    val bits: Int = 32,
    val colorSpace: String = "sRGB",
    val threads: Int = 1,
    val tileSize: Int = 1024,
    val stereo: Boolean = false
) {
    /** Clamp values so a saved scene stays usable and the saved range has at least one frame. */
    fun sanitized(): OutputSettings {
        val start = rangeStart.coerceAtLeast(0)
        val rawEnd = rangeEnd.coerceAtLeast(0)
        val end = if (rawEnd != 0 && rawEnd <= start) start + 1 else rawEnd
        return copy(
            rangeStart = start,
            rangeEnd = end,
            fps = if (fps.isFinite() && fps > 0.0) fps.coerceIn(1.0, 240.0) else 24.0,
            shrink = shrink.coerceIn(1, 16)
        )
    }
}

/** The two output blocks stored in a scene: [main] for export, [preview] for the viewer. */
@Serializable
data class SceneOutputs(
    val main: OutputSettings = OutputSettings(),
    val preview: OutputSettings = OutputSettings(shrink = 2)
) {
    fun sanitized(): SceneOutputs = SceneOutputs(main.sanitized(), preview.sanitized())
}
