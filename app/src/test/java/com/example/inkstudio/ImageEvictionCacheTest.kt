package com.example.inkstudio

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.ImageEvictionCache
import com.example.inkstudio.engine.MemoryPressure
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.ui.studio.BlockPreviewStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Job 110: image cache items are evicted by last use under memory pressure, not by a fixed cap. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImageEvictionCacheTest {

    @Test
    fun lastAccessOrderAndPressureDropOldestUnreferencedItems() {
        val dropped = mutableListOf<String>()
        val cache = ImageEvictionCache<String>(onDrop = { id, _ -> dropped += id })
        cache.put("a", "A", bytes = 10L)
        cache.put("b", "B", bytes = 10L)
        cache.put("c", "C", bytes = 10L)
        cache.put("d", "D", bytes = 10L)
        // Reading "a" makes it the newest; order becomes b, c, d, a.
        assertEquals("A", cache.get("a"))
        assertEquals(listOf("b", "c", "d", "a"), cache.idsByLastAccess())

        // "c" is referenced (in use): only b and d may go.
        cache.setPinned(listOf("c"))
        assertTrue(cache.isPinned("c"))
        assertFalse(cache.isPinned("b"))
        // Normal pressure does nothing.
        assertFalse(cache.trim(MemoryPressure.NORMAL).changed)
        assertEquals(4, cache.size)

        // Low pressure keeps half of 4 = 2: b (oldest) and d (next oldest unreferenced) go.
        val result = cache.trim(MemoryPressure.RUNNING_LOW)
        assertEquals(2, result.dropped)
        assertEquals(20L, result.freedBytes)
        assertEquals(listOf("b", "d"), dropped)
        assertEquals(listOf("c", "a"), cache.idsByLastAccess())
        assertTrue(cache.isPinned("c"))

        // Critical pressure keeps a quarter of 2 -> 1: "a" is the oldest unreferenced one.
        val critical = cache.trim(MemoryPressure.RUNNING_CRITICAL)
        assertEquals(1, critical.dropped)
        // The referenced item survives; complete pressure drops everything else.
        val complete = cache.trim(MemoryPressure.COMPLETE)
        assertEquals(0, complete.dropped) // only the pinned entry is left
        assertEquals(1, cache.size)
        cache.setPinned(emptyList())
        assertEquals(1, cache.trim(MemoryPressure.COMPLETE).dropped)
        assertEquals(0, cache.size)
    }

    @Test
    fun sharedIdsPointAtTheSameImageAndAreDroppedTogether() {
        val cache = ImageEvictionCache<String>()
        cache.put("main", "IMAGE", bytes = 5L, sharedIds = listOf("alias-1"))
        // A second shared id bound through an existing alias resolves to the same entry.
        assertTrue(cache.share("alias-2", "alias-1"))
        assertEquals(1, cache.size)
        assertSame("IMAGE", cache.get("alias-2"))
        assertEquals("main", cache.primaryIdOf("alias-2"))
        assertEquals(setOf("main", "alias-1", "alias-2"), cache.sharedIdsOf("alias-2"))
        assertTrue(cache.contains("alias-1"))

        cache.setPinned(listOf("alias-1"))
        assertTrue(cache.isPinned("main"))
        assertTrue(cache.trim(MemoryPressure.COMPLETE).dropped == 0)

        cache.setPinned(emptyList())
        assertEquals(1, cache.trim(MemoryPressure.COMPLETE).dropped)
        assertNull(cache.get("main"))
        assertNull(cache.get("alias-1"))
        assertNull(cache.get("alias-2"))
        assertFalse(cache.contains("alias-2"))
    }

    @Test
    fun compressorShrinksUnreferencedItemsButLeavesReferencedOnes() {
        val cache = ImageEvictionCache<String>(compressItem = { value -> if (value.length > 1) value.take(1) else null })
        cache.put("a", "AAAA", bytes = 100L)
        cache.put("b", "BBBB", bytes = 100L)
        cache.put("c", "CCCC", bytes = 100L)
        cache.put("d", "DDDD", bytes = 100L)
        cache.put("e", "EEEE", bytes = 100L)
        cache.setPinned(listOf("a", "b"))
        // Low pressure keeps 3 of 5: c and d (oldest unreferenced) are dropped, e survives compressed.
        val result = cache.trim(MemoryPressure.RUNNING_LOW)
        assertEquals(3, result.compressed) // only c, d, e; a and b are referenced
        assertEquals(2, result.dropped)
        assertEquals("AAAA", cache.get("a"))
        assertEquals("BBBB", cache.get("b"))
        assertNull(cache.get("c"))
        assertNull(cache.get("d"))
        assertEquals("E", cache.get("e"))
        assertEquals(250L, cache.bytes())
        // Already compressed items are not compressed a second time.
        assertEquals(0, cache.trim(MemoryPressure.RUNNING_LOW).compressed)
    }

    @Test
    fun androidTrimLevelsMapToPressureAndDropPreviewImages() {
        assertEquals(MemoryPressure.COMPLETE, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_COMPLETE))
        assertEquals(MemoryPressure.RUNNING_CRITICAL, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_MODERATE))
        assertEquals(MemoryPressure.RUNNING_LOW, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND))
        assertEquals(MemoryPressure.RUNNING_CRITICAL, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL))
        assertEquals(MemoryPressure.RUNNING_LOW, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW))
        assertEquals(MemoryPressure.NORMAL, BlockPreviewStore.memoryPressureFor(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN))
        assertEquals(MemoryPressure.NORMAL, BlockPreviewStore.memoryPressureFor(0))

        // Start from an empty store so the assertions only see these four previews.
        BlockPreviewStore.setPinned(emptyList())
        BlockPreviewStore.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        assertEquals(0, BlockPreviewStore.cachedCount())

        val context = ApplicationProvider.getApplicationContext<Application>()
        val ids = listOf("job110-a", "job110-b", "job110-c", "job110-d")
        ids.forEachIndexed { i, id ->
            val record = HtmlBlockRecord(id, "brand", "slug$i", "Name $i", "cat", "desc")
            val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(0xFF000000.toInt() or i)
            BlockPreviewStore.save(context, record, bitmap)
        }
        // Compose map and cache are in sync; reading "job110-a" makes it the newest.
        ids.forEach { id -> assertTrue(BlockPreviewStore.hasMemory(id)) }
        assertEquals(4, BlockPreviewStore.cachedCount())
        assertEquals(ids, BlockPreviewStore.idsByLastAccess())
        assertTrue(BlockPreviewStore.image(ids[0]) != null)
        assertEquals(listOf(ids[1], ids[2], ids[3], ids[0]), BlockPreviewStore.idsByLastAccess())

        // The preview on screen (job110-c) is referenced.
        BlockPreviewStore.setPinned(listOf(ids[2]))
        val result = BlockPreviewStore.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
        assertEquals(2, result.dropped)
        // Oldest unreferenced first: job110-b, then job110-d (job110-c is skipped, it is pinned).
        assertFalse(BlockPreviewStore.hasMemory(ids[1]))
        assertFalse(BlockPreviewStore.hasMemory(ids[3]))
        assertTrue(BlockPreviewStore.hasMemory(ids[2]))
        assertTrue(BlockPreviewStore.hasMemory(ids[0]))
        assertNull(BlockPreviewStore.images[ids[1]])

        // Moderate (UI hidden) pressure is not a shortage: nothing more is dropped.
        assertEquals(0, BlockPreviewStore.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN).dropped)
        // Complete pressure drops every unreferenced preview, the pinned one stays.
        BlockPreviewStore.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        assertTrue(BlockPreviewStore.hasMemory(ids[2]))
        assertFalse(BlockPreviewStore.hasMemory(ids[0]))
        assertEquals(1, BlockPreviewStore.cachedCount())
        BlockPreviewStore.setPinned(emptyList())
        // Leave the store clean for other tests.
        BlockPreviewStore.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        assertEquals(0, BlockPreviewStore.cachedCount())
    }
}
