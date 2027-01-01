package com.example.inkstudio.engine

/*
 * Adapted from OpenToonz, toonz/sources/toonzlib/tstageobject.cpp
 * (TStageObject::computeLocalPlacement, TStageObject::getPlacement and
 * TStageObject::invalidate; lines 1339-1420): the absolute placement is the
 * parent's placement times the local placement, cached by frame, and a change
 * invalidates the object and everything below it.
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
 * Cached absolute placements for a parent tree of objects. A child's absolute
 * matrix is its parent's absolute matrix times its own local matrix. Both the
 * local matrix and the result are cached for one frame.
 *
 * A changed local token, parent or frame invalidates the entry and every
 * descendant. A descendant then recomputes from its parent's cached (or
 * recomputed) placement. The parent must be requested before its child for a
 * frame; asking for a child with no valid parent entry treats the parent as
 * the identity matrix.
 */
class PlacementCache<K : Any> {
    private class Entry<K>(
        var parent: K?,
        var frame: Long,
        var localToken: Any?,
        var local: Affine2D?,
        var localFrame: Long,
        var absolute: Affine2D?,
        var valid: Boolean,
        var localBuilder: (() -> Affine2D)?
    )

    private val entries = HashMap<K, Entry<K>>()
    private val children = HashMap<K, MutableSet<K>>()

    /** Full absolute placements computed. */
    var computes: Int = 0
        private set
    /** Placement requests served from the cache. */
    var hits: Int = 0
        private set
    /** Local placements computed (parent times local). */
    var localComputes: Int = 0
        private set
    /** Entries invalidated, including descendants. */
    var invalidations: Int = 0
        private set

    private fun invalidateDown(key: K) {
        val entry = entries[key] ?: return
        if (entry.valid) {
            entry.valid = false
            invalidations++
        }
        children[key]?.toList()?.forEach { invalidateDown(it) }
    }

    /** Invalidates [key] and every descendant down the tree. */
    fun invalidate(key: K) {
        invalidateDown(key)
    }

    /** Invalidates every entry. */
    fun clear() {
        entries.clear()
        children.clear()
    }

    fun cached(key: K): Affine2D? {
        val entry = entries[key] ?: return null
        return if (entry.valid) entry.absolute else null
    }

    private fun resolveParent(parent: K, frame: Long): Affine2D {
        val entry = entries[parent] ?: return Affine2D.IDENTITY
        val builder = entry.localBuilder
        if (builder != null) {
            return placement(parent, entry.parent, frame, entry.localToken, builder)
        }
        return if (entry.valid && entry.frame == frame) entry.absolute ?: Affine2D.IDENTITY
        else Affine2D.IDENTITY
    }

    /**
     * Returns the absolute placement of [key] at [frame]. [parent] is the
     * parent key (null for a root), and [local] builds the local placement for
     * [localToken]. A changed parent, local token or frame invalidates the
     * entry and its descendants before recomputing.
     */
    fun placement(
        key: K,
        parent: K?,
        frame: Long,
        localToken: Any?,
        local: () -> Affine2D
    ): Affine2D {
        var entry = entries[key]
        if (entry == null) {
            entry = Entry(parent, frame, localToken, null, Long.MIN_VALUE, null, false, local)
            entries[key] = entry
            // A child may have been asked for before its parent and cached an
            // identity parent; the late parent placement invalidates it.
            invalidateDown(key)
            parent?.let { p -> children.getOrPut(p) { LinkedHashSet() }.add(key) }
        } else if (entry.parent != parent) {
            invalidateDown(key)
            entry.parent?.let { p -> children[p]?.remove(key) }
            entry.parent = parent
            parent?.let { p -> children.getOrPut(p) { LinkedHashSet() }.add(key) }
        }
        if (entry.frame != frame) {
            invalidateDown(key)
            entry.frame = frame
        }
        if (entry.localToken != localToken) {
            invalidateDown(key)
            entry.localToken = localToken
            entry.local = null
            entry.localFrame = Long.MIN_VALUE
        }
        entry.localBuilder = local
        // Resolve the parent first: a parent change invalidates this entry down the tree.
        val parentMatrix = if (parent == null) Affine2D.IDENTITY else resolveParent(parent, frame)
        val cached = entry.absolute
        if (entry.valid && cached != null) {
            hits++
            return cached
        }
        val cachedLocal = entry.local
        val localMatrix = if (cachedLocal != null && entry.localFrame == frame) cachedLocal else {
            localComputes++
            local().also {
                entry.local = it
                entry.localFrame = frame
            }
        }
        val absolute = parentMatrix.concat(localMatrix)
        entry.absolute = absolute
        entry.valid = true
        computes++
        return absolute
    }
}
