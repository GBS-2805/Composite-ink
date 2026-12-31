package com.example.inkstudio.engine

import kotlin.math.abs

/*
 * Adapted from lottie-web, player/js/utils/PropertyFactory.js
 * (getValueAtCurrentTime, setVValue, processEffectsSequence),
 * player/js/utils/TransformProperty.js (processKeys, precalculateMatrix) and
 * player/js/utils/shapes/ShapeProperty.js (shapesEqual, setVValue).
 * lottie-web is Copyright (c) 2018 the respective contributors, MIT License.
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
 * One evaluated property guarded by the frame identifier that produced it.
 * A second consumer in the same frame gets the stored value without computing
 * it again. A new frame compares the new value with the old one and sets
 * [modified] only when the value really moved.
 */
class FrameProperty<T> internal constructor(
    val id: String,
    private val same: (T, T) -> Boolean
) {
    var frameId: Int = UNSET
        private set
    var value: T? = null
        private set
    var hasValue: Boolean = false
        private set
    /** True when the latest evaluation of a new frame produced a real change. */
    var modified: Boolean = false
        private set
    private var writtenFrameId: Int = UNSET

    @Suppress("UNCHECKED_CAST")
    fun evaluate(frameId: Int, compute: () -> T): T {
        if (hasValue && frameId == this.frameId) return value as T
        val next = compute()
        val old = if (hasValue) value as T else null
        modified = !hasValue || old == null || !same(old, next)
        value = next
        hasValue = true
        this.frameId = frameId
        return next
    }

    fun invalidate() {
        frameId = UNSET
        modified = false
        writtenFrameId = UNSET
    }

    internal fun markWritten(frameId: Int) {
        writtenFrameId = frameId
    }

    internal fun wasWrittenIn(frameId: Int): Boolean = writtenFrameId == frameId

    companion object {
        const val UNSET = Int.MIN_VALUE
    }
}

/**
 * Evaluates and writes [property] for [frameId]. The write runs only when the
 * value changed, or on the first evaluation. Returns whether it wrote.
 */
fun <T> FrameProperty<T>.writeIfModified(frameId: Int, compute: () -> T, write: (T) -> Unit): Boolean {
    val next = evaluate(frameId, compute)
    if (!modified || wasWrittenIn(frameId)) return false
    markWritten(frameId)
    write(next)
    return true
}

/**
 * Set of guarded properties shared by several consumers. Numbers compare with a
 * small epsilon; shapes compare element by element.
 */
class FramePropertyGroup(val epsilon: Float = DEFAULT_EPSILON) {
    private val properties = LinkedHashMap<String, FrameProperty<*>>()

    fun <T> property(id: String, same: (T, T) -> Boolean): FrameProperty<T> {
        @Suppress("UNCHECKED_CAST")
        properties[id]?.let { return it as FrameProperty<T> }
        return FrameProperty(id, same).also { properties[id] = it }
    }

    fun number(id: String): FrameProperty<Float> = property(id) { a, b ->
        abs(a - b) <= epsilon
    }

    fun shape(id: String): FrameProperty<FloatArray> = property(id) { a, b ->
        if (a.size != b.size) return@property false
        for (i in a.indices) {
            if (abs(a[i] - b[i]) > epsilon) return@property false
        }
        true
    }

    fun <T> writeIfModified(id: String, frameId: Int, compute: () -> T, write: (T) -> Unit): Boolean =
        property<T>(id) { a, b -> a == b }.writeIfModified(frameId, compute, write)

    fun reset() {
        properties.values.forEach { it.invalidate() }
        properties.clear()
    }

    companion object {
        const val DEFAULT_EPSILON = 1.0e-5f
    }
}
