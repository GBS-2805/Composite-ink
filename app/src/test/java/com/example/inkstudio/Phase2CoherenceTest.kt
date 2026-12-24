package com.example.inkstudio

import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.BlendModeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2CoherenceTest {

    @Test
    fun gridStepChipsUseStandardSteps() {
        assertEquals(listOf(4f, 8f, 12f, 16f, 24f, 32f), KitsRepository.GRID_STEPS)
    }

    @Test
    fun posterInkSetsAreCuratedTwoAndThreeInkPalettes() {
        val sets = KitsRepository.POSTER_INK_SETS
        assertTrue("at least five ink sets", sets.size >= 5)
        val hex = Regex("^#[0-9A-F]{6}$")
        for (set in sets) {
            assertTrue("${set.name} needs 2 or 3 inks", set.hexes.size in 2..3)
            for (ink in set.hexes) {
                assertTrue("${set.name} ink $ink must be #RRGGBB", hex.matches(ink))
            }
        }
        val names = sets.map { it.name }
        assertEquals(listOf("Fluoro", "Riso", "Mint", "Terminal", "Archival"), names)
        val fluoro = sets.first { it.name == "Fluoro" }
        assertEquals(listOf("#FF3B1F", "#7CFF00"), fluoro.hexes)
        val riso = sets.first { it.name == "Riso" }
        assertEquals(listOf("#00A6DE", "#FFE800", "#FF4A1C"), riso.hexes)
    }

    @Test
    fun quickBlendModesCoverTheOverprintSet() {
        assertEquals(
            listOf(
                BlendModeType.NORMAL,
                BlendModeType.MULTIPLY,
                BlendModeType.SCREEN,
                BlendModeType.OVERLAY,
                BlendModeType.DIFFERENCE
            ),
            KitsRepository.QUICK_BLEND_MODES
        )
    }
}
