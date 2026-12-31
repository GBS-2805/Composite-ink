package com.example.inkstudio.engine

/*
 * Adapted from OpenToonz, toonz/sources/include/ext/plasticdeformerstorage.h
 * (PlasticDeformerStorage, PlasticDeformerDataGroup) and
 * toonz/sources/tnzext/plasticdeformerstorage.cpp (deformerData, process,
 * processMesh: initialize, compile and deform stages with on-the-fly checks
 * for skeleton affine and output frame changes).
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
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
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
 * Cache of compiled deformers keyed by mesh and deformation. Each entry keeps
 * three chained stages: the initial mesh, the compiled lines and systems
 * compiled against the skeleton handles, and the output for one frame.
 *
 * Like OpenToonz's storage, a changed output frame clears only the deformed
 * result, so the compiled deformer is reused across frames. A changed skeleton
 * affine clears the compiled and deformed stages. A new mesh key makes a new
 * entry.
 */
class DeformerCache<K, M, C, D> {
    private class Entry<M, C, D>(
        var mesh: M? = null,
        var compiled: C? = null,
        var deformed: D? = null,
        var affine: Any? = UNSET,
        var frame: Int = 0,
        var hasFrame: Boolean = false
    )

    private val entries = LinkedHashMap<K, Entry<M, C, D>>()

    var meshBuilds: Int = 0
        private set
    var compiles: Int = 0
        private set
    var deforms: Int = 0
        private set

    fun size(): Int = entries.size

    /**
     * Returns the deformed result for [key] at [outputFrame]. Runs [initialize]
     * once per mesh key, [compile] once per compiled deformer, and [deform]
     * once per output frame or affine change.
     */
    fun process(
        key: K,
        outputFrame: Int,
        skeletonAffine: Any?,
        initialize: () -> M,
        compile: (M) -> C,
        deform: (C) -> D
    ): D {
        val entry = entries[key] ?: Entry<M, C, D>().also { entries[key] = it }

        if (entry.affine != UNSET && entry.affine != skeletonAffine) {
            entry.compiled = null
            entry.deformed = null
        }
        if (entry.hasFrame && entry.frame != outputFrame) {
            entry.deformed = null
        }
        entry.affine = skeletonAffine
        entry.frame = outputFrame
        entry.hasFrame = true

        val mesh = entry.mesh ?: initialize().also {
            entry.mesh = it
            meshBuilds++
        }
        val compiled = entry.compiled ?: compile(mesh).also {
            entry.compiled = it
            compiles++
        }
        return entry.deformed ?: deform(compiled).also {
            entry.deformed = it
            deforms++
        }
    }

    /** Drops one entry. */
    fun release(key: K) {
        entries.remove(key)
    }

    /** Drops every cached deformer. */
    fun clear() {
        entries.clear()
    }

    companion object {
        private val UNSET = Any()
    }
}
