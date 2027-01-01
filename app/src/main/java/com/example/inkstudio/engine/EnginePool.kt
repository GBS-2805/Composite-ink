package com.example.inkstudio.engine

/*
 * Adapted from lottie-web, player/js/utils/pooling/pool_factory.js and
 * player/js/utils/pooling/pooling.js (fixed-size pools that double when
 * exhausted), player/js/utils/shapes/ShapeProperty.js (shapesEqual and
 * setVValue: compare before cloning, release the old shape when a new value
 * arrives) and player/js/modifiers/TrimModifier.js (pooled length data).
 *
 * lottie-web
 * Copyright (c) 2018 the respective contributors
 * MIT License
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

/**
 * Small pool of reusable objects. It starts with [capacity] free slots and
 * doubles that capacity whenever an acquire finds none free and the pool has
 * grown to its capacity. [release] resets the object and puts it back for the
 * next acquire.
 */
class EnginePool<T : Any>(
    initialCapacity: Int = 8,
    private val create: () -> T,
    private val reset: (T) -> Unit = {}
) {
    private val initialCapacity: Int = initialCapacity.coerceAtLeast(1)
    private val free = ArrayList<T>(this.initialCapacity)

    var capacity: Int = this.initialCapacity
        private set
    /** Objects created by [create] since the last [clear]. */
    var created: Int = 0
        private set
    /** Acquires that reused a released object. */
    var reused: Int = 0
        private set
    /** Objects returned by [release]. */
    var released: Int = 0
        private set

    val freeCount: Int get() = free.size

    @Synchronized
    fun acquire(): T {
        if (free.isNotEmpty()) {
            reused++
            return free.removeAt(free.lastIndex)
        }
        if (created >= capacity) capacity *= 2
        created++
        return create()
    }

    @Synchronized
    fun release(item: T) {
        reset(item)
        free.add(item)
        released++
    }

    @Synchronized
    fun clear() {
        free.clear()
        capacity = initialCapacity
        created = 0
        reused = 0
        released = 0
    }
}
