package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.GridMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1DefaultsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun legacyAppSettingsJsonDecodesWithSafeDefaults() {
        val legacy = """{"wheelPalette":"THERMAL","snapThreshold":10.0,"gridOpacity":0.6}"""
        val decoded = AppSettingsStore.decode(legacy)
        assertNotNull(decoded)
        decoded!!
        assertEquals(10f, decoded.snapThreshold, 0.001f)
        assertEquals(0.6f, decoded.gridOpacity, 0.001f)
        assertEquals(GridMode.DOTS, decoded.gridMode)
        assertEquals(8f, decoded.gridSize, 0.001f)
        assertEquals("ab-first", decoded.defaultBoardPresetId)
        assertFalse(decoded.exportIncludeCropMarks)
        assertEquals("paper", decoded.exportBackgroundMode)
    }

    @Test
    fun appSettingsRoundTripPersistsGridAndExportDefaults() {
        val settings = AppSettings(
            gridMode = GridMode.ISOMETRIC,
            gridSize = 16f,
            defaultBoardPresetId = "ab-a3",
            exportIncludeCropMarks = true,
            exportBackgroundMode = "transparent"
        )
        val roundTrip = AppSettingsStore.decode(AppSettingsStore.encode(settings))
        assertNotNull(roundTrip)
        assertEquals(GridMode.ISOMETRIC, roundTrip!!.gridMode)
        assertEquals(16f, roundTrip.gridSize, 0.001f)
        assertEquals("ab-a3", roundTrip.defaultBoardPresetId)
        assertTrue(roundTrip.exportIncludeCropMarks)
        assertEquals("transparent", roundTrip.exportBackgroundMode)
    }

    @Test
    fun legacyDesignTokensJsonDecodesWithPhase1Defaults() {
        val legacy = """
            {
              "name":"Old System",
              "primaryHex":"#F59E0B",
              "accentHex":"#EB631B",
              "surfaceHex":"#18181B",
              "inkHex":"#F4F4F5",
              "mutedHex":"#71717A",
              "radius":4.0,
              "spacing":12.0
            }
        """.trimIndent()
        val decoded = json.decodeFromString(DesignTokens.serializer(), legacy)
        assertEquals("Old System", decoded.name)
        assertEquals(8f, decoded.gridSize, 0.001f)
        assertEquals("Space Grotesk", decoded.displayFont)
        assertEquals("Inter", decoded.bodyFont)
        assertEquals("JetBrains Mono", decoded.monoFont)
        assertEquals(1.5f, decoded.strokeWidth, 0.001f)
        assertEquals("#EFECE4", decoded.paperBgHex)
    }

    @Test
    fun colorSystemsIncludeReferencePresetsAndCohesiveTriplets() {
        val names = KitsRepository.COLOR_SYSTEMS.map { it.name }
        assertTrue("Riso Zine" in names)
        assertTrue("Hardware Radio" in names)
        assertTrue("Terminal Teal" in names)
        for (system in KitsRepository.COLOR_SYSTEMS) {
            assertTrue("${system.name} gridSize must be positive", system.gridSize >= 4f)
            assertTrue("${system.name} spacing must match gridSize", system.spacing == system.gridSize)
            assertTrue("${system.name} displayFont required", system.displayFont.isNotBlank())
            assertTrue("${system.name} bodyFont required", system.bodyFont.isNotBlank())
            assertTrue("${system.name} monoFont required", system.monoFont.isNotBlank())
            assertTrue("${system.name} paperBgHex must be explicit hex", system.paperBgHex.startsWith("#"))
        }
    }

    @Test
    fun plainAndPrintPresetsHaveExplicitBackgroundsAndTruePosterRatios() {
        val nonDevice = KitsRepository.ARTBOARD_PRESETS.filter { it.device.isBlank() }
        assertTrue(nonDevice.isNotEmpty())
        for (preset in nonDevice) {
            assertTrue(
                "${preset.name} must have an explicit hex background, got ${preset.backgroundHex}",
                preset.backgroundHex.startsWith("#")
            )
        }
        val poster = KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-poster" }
        assertEquals(2f / 3f, poster.width / poster.height, 0.01f)
        val a4 = KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-a4" }
        assertEquals(595f, a4.width, 0.001f)
        assertEquals(842f, a4.height, 0.001f)
        val a3 = KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-a3" }
        assertEquals(842f, a3.width, 0.001f)
        assertEquals(1191f, a3.height, 0.001f)
        val slide = KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-slide" }
        assertEquals(16f / 9f, slide.width / slide.height, 0.01f)
    }
}
