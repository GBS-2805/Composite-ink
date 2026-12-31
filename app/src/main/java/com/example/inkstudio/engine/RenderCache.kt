package com.example.inkstudio.engine

import java.util.concurrent.ConcurrentHashMap

/*
 * Adapted from OpenToonz, toonz/sources/common/tfx/tfxcachemanager.cpp
 * (cache ids and per-frame resources), include/toonz/tpassivecachemanager.h
 * (passive cache contexts) and toonz/previewer.cpp (per-frame context name).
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

/** One step of an effect chain: its name and its parameters. */
data class EffectStep(
    val name: String,
    val params: Map<String, String> = emptyMap()
)

/**
 * Cache of layer render results keyed by an alias string of the whole effect
 * chain, its parameters and the frame. Changed parameters or a new frame give
 * a new alias, so old entries stay until a frame context or [clear] releases
 * them.
 */
class RenderCacheManager<T>(private val releaser: (T) -> Unit = {}) {
    private val entries = ConcurrentHashMap<String, T>()
    private val frameAliases = ConcurrentHashMap<Int, MutableSet<String>>()
    private val lock = Any()

    private fun field(value: String): String = "${value.length}:$value"

    /** Alias string for [chain] at [frame], including order and sorted params. */
    fun alias(chain: List<EffectStep>, frame: Int): String {
        val steps = chain.joinToString("|") { step ->
            val params = step.params.toSortedMap().entries.joinToString(",") {
                "${field(it.key)}=${field(it.value)}"
            }
            "${field(step.name)}($params)"
        }
        return "fx[$steps]#frame=$frame"
    }

    fun size(): Int = entries.size

    fun getOrBuild(chain: List<EffectStep>, frame: Int, build: () -> T): T {
        val key = alias(chain, frame)
        synchronized(lock) {
            entries[key]?.let { return it }
            val value = build()
            entries[key] = value
            frameAliases.getOrPut(frame) { ConcurrentHashMap.newKeySet() }.add(key)
            return value
        }
    }

    /** Releases every entry cached for [frame]. */
    fun releaseFrame(frame: Int) {
        val keys = synchronized(lock) { frameAliases.remove(frame)?.toList().orEmpty() }
        keys.forEach { key ->
            entries.remove(key)?.let { releaser(it) }
        }
    }

    /** Releases every cached entry. */
    fun clear() {
        val values = synchronized(lock) {
            val all = entries.values.toList()
            entries.clear()
            frameAliases.clear()
            all
        }
        values.forEach { releaser(it) }
    }

    /** A context that caches results for one preview frame and releases them together. */
    fun frameContext(frame: Int): FrameCacheContext<T> = FrameCacheContext(this, frame)
}

/** Per-frame cache view; [release] frees all resources cached by this frame. */
class FrameCacheContext<T> internal constructor(
    private val owner: RenderCacheManager<T>,
    val frame: Int
) {
    fun getOrBuild(chain: List<EffectStep>, build: () -> T): T =
        owner.getOrBuild(chain, frame, build)

    fun release() {
        owner.releaseFrame(frame)
    }
}
