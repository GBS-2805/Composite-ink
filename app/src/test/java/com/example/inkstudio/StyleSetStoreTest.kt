package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.data.SavedStyleSet
import com.example.inkstudio.data.StyleSetStore
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.DesignTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StyleSetStoreTest {

    private val tokens = DesignTokens(
        name = "Night ink",
        primaryHex = "#EB631B",
        accentHex = "#2563EB",
        surfaceHex = "#141418",
        inkHex = "#F4EFE6",
        mutedHex = "#8A8A92",
        radius = 18f,
        spacing = 10f
    )

    private val blockStyle = BlockStyle(
        title = "Weekly report",
        body = "Your highlights, summarised every Monday.",
        bgHex = "#18181B",
        surfaceHex = "#27272A",
        inkHex = "#FAFAFA",
        accentHex = "#EB631B",
        font = BlockFont.SERIF,
        size = 18,
        weight = 700,
        radius = 20,
        shadow = BlockShadow.LIFT
    )

    @Test
    fun styleSetRoundTripKeepsTokensAndBlockStyle() {
        val source = listOf(
            SavedStyleSet(
                id = "style-1",
                name = "Night ink",
                savedAt = 1234L,
                tokens = tokens,
                blockStyle = blockStyle
            )
        )

        val decoded = StyleSetStore.decode(StyleSetStore.encode(source))

        assertNotNull(decoded)
        assertEquals(1, decoded!!.size)
        assertEquals("Night ink", decoded[0].name)
        assertEquals(tokens, decoded[0].tokens)
        assertEquals("Weekly report", decoded[0].blockStyle?.title)
        assertEquals(BlockFont.SERIF, decoded[0].blockStyle?.font)
        assertEquals(BlockShadow.LIFT, decoded[0].blockStyle?.shadow)
    }

    @Test
    fun invalidJsonReturnsNullAndNoSets() {
        assertNull(StyleSetStore.decode("not json"))
        assertNull(StyleSetStore.decode("{}"))
    }

    @Test
    fun appSettingsRoundTripAndDefaults() {
        assertEquals(WheelPalette.GOO, AppSettings().wheelPalette)

        val decoded = AppSettingsStore.decode(AppSettingsStore.encode(AppSettings(WheelPalette.GOO)))
        assertEquals(WheelPalette.GOO, decoded?.wheelPalette)

        val fallback = AppSettingsStore.decode("broken") ?: AppSettings()
        assertEquals(WheelPalette.GOO, fallback.wheelPalette)
        assertTrue(AppSettingsStore.encode(AppSettings()).contains("GOO"))
    }

    @Test
    fun hapticsPrefDefaultsOnAndRoundTrips() {
        assertTrue(AppSettings().hapticsEnabled)
        val off = AppSettingsStore.decode(AppSettingsStore.encode(AppSettings(hapticsEnabled = false)))
        assertEquals(false, off?.hapticsEnabled)
        // An older settings file without the key keeps the default (on).
        val old = AppSettingsStore.decode("{\"wheelPalette\":\"GOO\"}")
        assertEquals(true, old?.hapticsEnabled)
    }
}
