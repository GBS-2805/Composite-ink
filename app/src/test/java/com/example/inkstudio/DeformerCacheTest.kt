package com.example.inkstudio

import com.example.inkstudio.engine.DeformerCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DeformerCacheTest {

    @Test
    fun compiledDeformerIsReusedAcrossFramesAndRebuiltOnAffineChange() {
        val cache = DeformerCache<String, String, String, String>()
        fun run(key: String = "mesh-a", frame: Int, affine: String): String =
            cache.process(
                key = key,
                outputFrame = frame,
                skeletonAffine = affine,
                initialize = { "mesh" },
                compile = { mesh -> "$mesh|compiled|$affine" },
                deform = { compiled -> "$compiled|frame=$frame" }
            )

        assertEquals("mesh|compiled|A|frame=0", run(frame = 0, affine = "A"))
        assertEquals(1, cache.meshBuilds)
        assertEquals(1, cache.compiles)
        assertEquals(1, cache.deforms)

        // Same frame and affine: the whole chain is reused.
        assertEquals("mesh|compiled|A|frame=0", run(frame = 0, affine = "A"))
        assertEquals(1, cache.meshBuilds)
        assertEquals(1, cache.compiles)
        assertEquals(1, cache.deforms)

        // New output frame: only the deform stage runs, compile and mesh stay cached.
        val frameOne = run(frame = 1, affine = "A")
        assertEquals("mesh|compiled|A|frame=1", frameOne)
        assertEquals(1, cache.meshBuilds)
        assertEquals(1, cache.compiles)
        assertEquals(2, cache.deforms)
        assertNotEquals("mesh|compiled|A|frame=0", frameOne)

        // Skeleton affine change: compile and deform run, mesh stays cached.
        assertEquals("mesh|compiled|B|frame=1", run(frame = 1, affine = "B"))
        assertEquals(1, cache.meshBuilds)
        assertEquals(2, cache.compiles)
        assertEquals(3, cache.deforms)
    }

    @Test
    fun separateMeshKeysKeepSeparateEntries() {
        val cache = DeformerCache<String, String, String, String>()
        fun run(key: String, frame: Int): String = cache.process(
            key = key,
            outputFrame = frame,
            skeletonAffine = "A",
            initialize = { "mesh-$key" },
            compile = { mesh -> "$mesh-compiled" },
            deform = { compiled -> "$compiled-frame=$frame" }
        )

        assertEquals("mesh-a-compiled-frame=0", run("a", 0))
        assertEquals("mesh-b-compiled-frame=0", run("b", 0))
        assertEquals(2, cache.size())
        assertEquals(2, cache.meshBuilds)
        assertEquals(2, cache.compiles)
        assertEquals(2, cache.deforms)

        cache.release("a")
        assertEquals(1, cache.size())
        assertEquals("mesh-a-compiled-frame=0", run("a", 0))
        assertEquals(3, cache.meshBuilds)
        cache.clear()
        assertEquals(0, cache.size())
    }
}
