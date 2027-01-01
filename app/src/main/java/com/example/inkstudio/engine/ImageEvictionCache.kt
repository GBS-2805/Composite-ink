package com.example.inkstudio.engine

import kotlin.math.ceil

/*
 * Adapted from OpenToonz, toonz/sources/include/timagecache.h (lines 40-66,
 * TImageCache: id table, item history and the used-image reference) and
 * toonz/sources/common/tcache/timagecache.cpp (lines 705-726, 804-835,
 * 1184-1250 and 1701-1760: compress and remove): images are stored once and
 * shared ids point at the same image. A last-access history orders the items.
 * When the system reports a memory shortage, the oldest unreferenced items are
 * compressed or dropped until the shortage ends.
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

/** How hard the system asks the app to give memory back. Mirrors the Android trim levels. */
enum class MemoryPressure(val keepFraction: Float) {
    /** No shortage; nothing is touched. */
    NORMAL(1f),
    /** Running low: keep at most half of the cache (the newest items). */
    RUNNING_LOW(0.5f),
    /** Running critical: keep at most a quarter of the cache. */
    RUNNING_CRITICAL(0.25f),
    /** Memory is nearly gone: drop every unreferenced item. */
    COMPLETE(0f)
}

/** What one memory-pressure pass did. */
data class ImageTrimResult(
    val compressed: Int = 0,
    val dropped: Int = 0,
    val freedBytes: Long = 0L
) {
    val changed: Boolean get() = compressed > 0 || dropped > 0
}

/**
 * Last-use image cache with shared ids and memory-pressure eviction.
 *
 * - One item is stored per primary id; [share] lets other ids point at the
 *   same image instead of storing it again.
 * - Entries are kept in a last-access order ([get] and [touch] move an entry
 *   to the newest end), so the first unreferenced entry found is the oldest one.
 * - [setPinned] marks the items that are still referenced (on screen or being
 *   exported). Pinned items are never compressed or dropped.
 * - [trim] answers a memory shortage: it compresses the unreferenced items that
 *   can be compressed, then drops the oldest unreferenced items until the cache
 *   is down to the share the pressure level allows.
 *
 * [onDrop] is called for every item removed from the cache so the owner can
 * clear its own references.
 */
class ImageEvictionCache<V : Any>(
    private val compressItem: ((V) -> V?)? = null,
    private val onDrop: (String, V) -> Unit = { _, _ -> }
) {
    private class Entry<V : Any>(val id: String, var value: V, var bytes: Long) {
        val aliases = LinkedHashSet<String>()
        var pinned = false
    }

    // Access order: iteration starts at the least recently used entry.
    private val entries = LinkedHashMap<String, Entry<V>>(16, 0.75f, true)
    private val aliases = HashMap<String, String>()

    val size: Int get() = entries.size

    /** Primary ids in last-access order, oldest first. */
    fun idsByLastAccess(): List<String> = entries.keys.toList()

    fun bytes(): Long = entries.values.sumOf { it.bytes }

    /** Last-access lookup: moves the entry to the newest end and returns it. */
    private fun resolve(id: String): Entry<V>? {
        val primary = aliases[id] ?: id
        return entries[primary]
    }

    /** Lookup that does not move the entry in the last-access order. */
    private fun find(id: String): Entry<V>? {
        val primary = aliases[id] ?: id
        if (!entries.containsKey(primary)) return null
        for ((key, entry) in entries) if (key == primary) return entry
        return null
    }

    fun contains(id: String): Boolean = find(id) != null

    /**
     * Stores [value] under [id]. An existing entry is replaced, and [sharedIds]
     * are bound to the same image.
     */
    fun put(id: String, value: V, bytes: Long = 1L, sharedIds: List<String> = emptyList()) {
        aliases.remove(id)
        val old = entries.remove(id)
        if (old != null) {
            old.aliases.forEach { aliases.remove(it) }
            onDrop(old.id, old.value)
        }
        val entry = Entry(id, value, bytes.coerceAtLeast(1L))
        for (alias in sharedIds) {
            if (alias == id) continue
            aliases.remove(alias)
            entry.aliases.add(alias)
            aliases[alias] = id
        }
        entries[id] = entry
    }

    /** Binds [aliasId] to the same image as [id]. False when [id] is not cached. */
    fun share(aliasId: String, id: String): Boolean {
        val entry = resolve(id) ?: return false
        if (aliasId == entry.id) return true
        aliases.remove(aliasId)
        entry.aliases.add(aliasId)
        aliases[aliasId] = entry.id
        return true
    }

    /** Returns the image for [id] or any of its shared ids and marks it as just used. */
    fun get(id: String): V? = resolve(id)?.value

    /** Moves [id] to the newest end of the last-access history without returning it. */
    fun touch(id: String) {
        resolve(id)
    }

    /** Primary id an alias resolves to, or null when it is not cached. */
    fun primaryIdOf(id: String): String? = find(id)?.id

    /** Ids that point at the same image as [id], including shared ids. */
    fun sharedIdsOf(id: String): Set<String> {
        val entry = find(id) ?: return emptySet()
        return setOf(entry.id) + entry.aliases
    }

    /**
     * Marks the resolved items of [ids] as referenced; every other item becomes
     * unreferenced. Marking is not a use, so the last-access order is unchanged.
     */
    fun setPinned(ids: Collection<String>) {
        entries.values.forEach { it.pinned = false }
        for (id in ids) find(id)?.pinned = true
    }

    fun isPinned(id: String): Boolean = find(id)?.pinned == true

    private fun removeEntry(entry: Entry<V>) {
        entries.remove(entry.id)
        entry.aliases.forEach { aliases.remove(it) }
        entry.aliases.clear()
        onDrop(entry.id, entry.value)
    }

    /** Drops one entry by id (used when a caller frees an image on purpose). */
    fun remove(id: String): Boolean {
        val entry = find(id) ?: return false
        removeEntry(entry)
        return true
    }

    /**
     * Answers a memory shortage. Unreferenced items are compressed first (when
     * a compressor is set); then the oldest unreferenced items are dropped until
     * the cache is down to the allowed share. Returns what was done.
     */
    fun trim(pressure: MemoryPressure): ImageTrimResult {
        if (pressure == MemoryPressure.NORMAL || entries.isEmpty()) return ImageTrimResult()
        var compressed = 0
        var dropped = 0
        var freed = 0L
        val compressor = compressItem
        if (compressor != null) {
            for (entry in entries.values.toList()) {
                if (entry.pinned) continue
                val next = compressor(entry.value)
                if (next != null && next !== entry.value) {
                    entry.value = next
                    entry.bytes = (entry.bytes / 2L).coerceAtLeast(1L)
                    compressed++
                }
            }
        }
        val keep = ceil(entries.size * pressure.keepFraction).toInt()
        while (entries.size > keep) {
            val victim = entries.values.firstOrNull { !it.pinned } ?: break
            freed += victim.bytes
            dropped++
            removeEntry(victim)
        }
        return ImageTrimResult(compressed, dropped, freed)
    }

    /** Removes every entry, referenced or not. */
    fun clear() {
        val all = entries.values.toList()
        entries.clear()
        aliases.clear()
        all.forEach { onDrop(it.id, it.value) }
    }
}
