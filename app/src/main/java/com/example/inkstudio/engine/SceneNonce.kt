package com.example.inkstudio.engine

/*
 * Adapted from Excalidraw, packages/element/src/Scene.ts (sceneNonce,
 * triggerUpdate, onUpdate, offUpdate) and
 * packages/excalidraw/scene/Renderer.ts (getRenderableElements memo key).
 * Excalidraw is Copyright (c) 2024 Excalidraw, MIT License.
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

/** Random scene nonce regenerated on each scene update. */
class SceneNonce(private val randomInteger: () -> Int = { java.util.Random().nextInt() }) {
    private var nonce: Int = randomInteger()
    private val callbacks = LinkedHashSet<() -> Unit>()

    val value: Int get() = nonce

    /** Bumps the nonce and tells every subscriber that the scene changed. */
    fun triggerUpdate(): Int {
        nonce = randomInteger()
        for (callback in callbacks.toList()) callback()
        return nonce
    }

    fun onUpdate(callback: () -> Unit) {
        require(callbacks.add(callback)) { "The callback is already registered" }
    }

    fun offUpdate(callback: () -> Unit) {
        require(callbacks.remove(callback)) { "The callback is not registered" }
    }

    /**
     * Memo key for derived render data. An element changed in place without a
     * scene update folds its own [elementNonce] into the key.
     */
    fun memoKey(elementNonce: Int? = null, inputs: Any? = null): SceneMemoKey =
        SceneMemoKey(nonce, elementNonce, inputs)
}

/** Key for one piece of derived render data. */
data class SceneMemoKey(
    val sceneNonce: Int,
    val elementNonce: Int? = null,
    val inputs: Any? = null
)

/**
 * One-entry memo for derived render data, like Excalidraw's Renderer memoize.
 * The build runs only when the key differs from the last key.
 */
class SceneRenderMemo<T> {
    private var key: SceneMemoKey? = null
    private var value: T? = null

    var builds: Int = 0
        private set

    fun get(key: SceneMemoKey, build: () -> T): T {
        val cached = value
        if (key == this.key && cached != null) return cached
        return build().also {
            this.key = key
            value = it
            builds++
        }
    }

    fun clear() {
        key = null
        value = null
    }
}
