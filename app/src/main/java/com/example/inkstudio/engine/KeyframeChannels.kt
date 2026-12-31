package com.example.inkstudio.engine

import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.SceneNode
import kotlin.math.abs

/*
 * Adapted from OpenToonz, toonz/sources/include/toonz/tstageobject.h
 * (channel parameters and the lazily built KeyframeMap) and
 * toonzlib/tstageobject.cpp (saveData writes only non-default channels).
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

/** One animated channel: a curve object that owns its keys and its default value. */
class ChannelCurve(
    val property: KeyframeProperty,
    keys: List<Keyframe>,
    val defaultValue: Float
) {
    val keys: List<Keyframe> = keys.sortedBy { it.timeMs }

    /**
     * True when the channel adds nothing to the node: it has no keys, or all
     * keys sit at the node's default value. MORPH has no numeric default and
     * stays live when it has keys.
     */
    fun isDefault(): Boolean {
        if (keys.isEmpty()) return true
        if (property == KeyframeProperty.MORPH) return false
        return keys.all { abs(it.value - defaultValue) <= KeyframeChannels.DEFAULT_EPSILON }
    }
}

/**
 * Keyframe channels of one node. Curves own the keys; [keyframes] is the lazy
 * map view used by the timeline UI. [nonDefaultChannels] is what the file
 * format writes.
 */
class KeyframeChannels private constructor(
    private val curves: Map<KeyframeProperty, ChannelCurve>
) {
    val keyframes: Map<KeyframeProperty, List<Keyframe>> by lazy {
        curves.mapValues { it.value.keys }
    }

    fun channel(property: KeyframeProperty): ChannelCurve? = curves[property]

    fun nonDefaultChannels(): Map<KeyframeProperty, List<Keyframe>> =
        curves.values.filter { !it.isDefault() }.associate { it.property to it.keys }

    companion object {
        const val DEFAULT_EPSILON = 0.0001f

        /** Default value of each channel on [node], read from the node's base properties. */
        fun defaultsFor(node: SceneNode): Map<KeyframeProperty, Float> = mapOf(
            KeyframeProperty.X to node.x,
            KeyframeProperty.Y to node.y,
            KeyframeProperty.SCALE to 1f,
            KeyframeProperty.ROTATION to node.rotation,
            KeyframeProperty.OPACITY to node.opacity,
            KeyframeProperty.MORPH to Float.NaN
        )

        fun fromNode(node: SceneNode): KeyframeChannels {
            val defaults = defaultsFor(node)
            val curves = node.keyframes.mapValues { (property, keys) ->
                ChannelCurve(property, keys, defaults[property] ?: Float.NaN)
            }
            return KeyframeChannels(curves)
        }

        /** Copy of [node] with only non-default channels kept, as the board file writes it. */
        fun pruneNode(node: SceneNode): SceneNode =
            node.copy(keyframes = fromNode(node).nonDefaultChannels())
    }
}
