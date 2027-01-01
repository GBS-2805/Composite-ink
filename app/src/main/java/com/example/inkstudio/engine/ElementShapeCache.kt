package com.example.inkstudio.engine

import java.lang.ref.WeakReference

/*
 * Adapted from Excalidraw, packages/element/src/shape.ts (ShapeCache.get,
 * ShapeCache.delete, ShapeCache.generateElementShape) and
 * packages/excalidraw/scene/export.ts.
 *
 * Excalidraw
 * Copyright (c) 2024 Excalidraw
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
 * Weak, identity-keyed cache of one generated shape per element object. A weak
 * map keys by the element object itself (not its value), so a replaced element
 * gets a fresh shape and an unchanged element keeps its shape while it is
 * alive. The theme is stored with the shape: a lookup with another theme miss
 * and regenerates the shape. Regeneration deletes the old entry and calls
 * [releaser] on the old shape, which is where a cached bitmap is freed.
 *
 * [theme] may be null; the compare uses equality. Pass [ANY_THEME] to [get] to
 * accept a cached shape for any theme.
 */
class ElementShapeCache<K : Any, V : Any>(
    private val releaser: (V) -> Unit = {}
) {
    private class Entry<K, V>(
        val key: WeakReference<K>,
        val theme: Any?,
        var shape: V?
    )

    private val entries = ArrayList<Entry<K, V>>()

    /** Shapes generated since the last [clear]. */
    var generations: Int = 0
        private set
    /** Cached shapes returned without regenerating. */
    var hits: Int = 0
        private set
    /** Old shapes handed to [releaser]. */
    var releases: Int = 0
        private set

    private fun purgeDead() {
        val it = entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (entry.key.get() == null) {
                entry.shape?.let { releaser(it); releases++ }
                it.remove()
            }
        }
    }

    private fun findIndex(element: K): Int {
        for (i in entries.indices) {
            if (entries[i].key.get() === element) return i
        }
        return -1
    }

    /** Cached shape for [element], or null when absent or generated for another theme. */
    @Synchronized
    fun get(element: K, theme: Any? = ANY_THEME): V? {
        purgeDead()
        val index = findIndex(element)
        if (index < 0) return null
        val entry = entries[index]
        if (theme !== ANY_THEME && entry.theme != theme) return null
        val shape = entry.shape ?: return null
        hits++
        return shape
    }

    /**
     * Returns the cached shape for [element] and [theme], or runs [generate]
     * and caches the result. Regenerating releases the previous shape and
     * deletes its entry first.
     */
    @Synchronized
    fun getOrGenerate(element: K, theme: Any?, generate: () -> V): V {
        purgeDead()
        val index = findIndex(element)
        if (index >= 0) {
            val entry = entries[index]
            val cached = entry.shape
            if (cached != null && entry.theme == theme) {
                hits++
                return cached
            }
            entries.removeAt(index)
            cached?.let { releaser(it); releases++ }
        }
        val shape = generate()
        entries.add(Entry(WeakReference(element), theme, shape))
        generations++
        return shape
    }

    /** Deletes the cached shape of [element] and releases it. */
    @Synchronized
    fun delete(element: K) {
        val index = findIndex(element)
        if (index < 0) return
        val entry = entries.removeAt(index)
        entry.shape?.let { releaser(it); releases++ }
    }

    /** Number of live element entries (dead weak keys are purged first). */
    @Synchronized
    fun size(): Int {
        purgeDead()
        return entries.size
    }

    @Synchronized
    fun clear() {
        for (entry in entries) {
            entry.shape?.let { releaser(it); releases++ }
        }
        entries.clear()
    }

    companion object {
        /** Theme wildcard for [get]: accept the shape cached for any theme. */
        val ANY_THEME = Any()
    }
}

