package com.example.inkstudio

import com.example.inkstudio.engine.CachedPaint
import com.example.inkstudio.engine.PaintUpdateFlag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PaintCacheTest {

    @Test
    fun flagsAreDistinctBitsAndAllCoversEveryFlag() {
        val flags = listOf(
            PaintUpdateFlag.PATH,
            PaintUpdateFlag.COLOR,
            PaintUpdateFlag.GRADIENT,
            PaintUpdateFlag.STROKE,
            PaintUpdateFlag.TRANSFORM,
            PaintUpdateFlag.IMAGE,
            PaintUpdateFlag.GRADIENT_STROKE,
            PaintUpdateFlag.BLEND,
            PaintUpdateFlag.CLIP,
            PaintUpdateFlag.CHILDREN
        )
        assertEquals(flags.size, flags.toSet().size)
        flags.forEach { assertEquals(it, it and PaintUpdateFlag.ALL) }
        val combined = flags.fold(0) { a, b -> a or b }
        assertEquals(0x3ff, combined and 0x3ff)
        // ThorVG order: GradientStroke, Blend, Clip and Children follow Image.
        assertEquals(1 shl 6, PaintUpdateFlag.GRADIENT_STROKE)
        assertEquals(1 shl 7, PaintUpdateFlag.BLEND)
        assertEquals(1 shl 8, PaintUpdateFlag.CLIP)
        assertEquals(1 shl 9, PaintUpdateFlag.CHILDREN)
        assertEquals(0xffff, PaintUpdateFlag.ALL)
    }

    @Test
    fun updateSkipsWhenIncomingFlagsMissOwnDirtyFlags() {
        val paint = CachedPaint<String>()
        var builds = 0
        val first = paint.update(PaintUpdateFlag.PATH) { builds++; "a" }
        assertEquals(1, builds)
        assertEquals(PaintUpdateFlag.NONE, paint.renderFlag)
        val cached = paint.update(PaintUpdateFlag.TRANSFORM or PaintUpdateFlag.COLOR) { builds++; "b" }
        assertSame(first, cached)
        assertEquals(1, builds)
    }

    @Test
    fun markedFlagRebuildsOnlyWhenIncomingSetContainsItAndClearsAfterUpdate() {
        val paint = CachedPaint<List<Int>>(PaintUpdateFlag.NONE)
        var builds = 0
        paint.update(PaintUpdateFlag.NONE) { builds++; listOf(1) }
        paint.mark(PaintUpdateFlag.PATH)
        val skipped = paint.update(PaintUpdateFlag.COLOR) { builds++; listOf(2) }
        assertEquals(listOf(1), skipped)
        assertEquals(1, builds)
        val rebuilt = paint.update(PaintUpdateFlag.PATH or PaintUpdateFlag.COLOR) { builds++; listOf(3) }
        assertEquals(listOf(3), rebuilt)
        assertEquals(2, builds)
        assertEquals(PaintUpdateFlag.NONE, paint.renderFlag)
        val afterClear = paint.update(PaintUpdateFlag.PATH) { builds++; listOf(4) }
        assertEquals(listOf(3), afterClear)
        assertEquals(2, builds)
    }

    @Test
    fun firstUpdateAlwaysBuildsEvenWithNoIncomingFlags() {
        val paint = CachedPaint<String>(PaintUpdateFlag.NONE)
        var builds = 0
        assertEquals("built", paint.update(PaintUpdateFlag.NONE) { builds++; "built" })
        assertEquals(1, builds)
        assertEquals(1, paint.updateCount)
    }
}
