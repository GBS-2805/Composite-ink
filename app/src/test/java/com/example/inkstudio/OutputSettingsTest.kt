package com.example.inkstudio

import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.OutputSettings
import com.example.inkstudio.model.SceneOutputs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputSettingsTest {

    private val tokens = DesignTokens(
        name = "Ink",
        primaryHex = "#EB631B",
        accentHex = "#2563EB",
        surfaceHex = "#F4EFE6",
        inkHex = "#18181B",
        mutedHex = "#71717A",
        radius = 12f,
        spacing = 8f
    )

    @Test
    fun mainAndPreviewShareOneSettingsClassAndDifferOnlyInRangeAndShrink() {
        val outputs = SceneOutputs()
        val main = outputs.main
        val preview = outputs.preview
        assertEquals(main.copy(rangeStart = preview.rangeStart, rangeEnd = preview.rangeEnd, shrink = preview.shrink), preview)
        assertEquals(1, main.shrink)
        assertEquals(2, preview.shrink)
    }

    @Test
    fun previewRangeAndShrinkCanDifferWhileOtherFieldsStayEqual() {
        val main = OutputSettings(rangeStart = 0, rangeEnd = 240, shrink = 1, fps = 30.0, path = "/out/final", bits = 32, colorSpace = "sRGB", threads = 8, tileSize = 2048, stereo = false)
        val preview = main.copy(rangeStart = 12, rangeEnd = 48, shrink = 4)
        assertNotEquals(main.rangeStart, preview.rangeStart)
        assertNotEquals(main.rangeEnd, preview.rangeEnd)
        assertNotEquals(main.shrink, preview.shrink)
        assertEquals(main.copy(rangeStart = preview.rangeStart, rangeEnd = preview.rangeEnd, shrink = preview.shrink), preview)
        val outputs = SceneOutputs(main = main, preview = preview)
        assertEquals(main, outputs.main)
        assertEquals(preview, outputs.preview)
    }

    @Test
    fun sceneStoresBothOutputBlocksThroughProjectRoundTrip() {
        val artboard = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)
        val main = OutputSettings(rangeStart = 0, rangeEnd = 100, step = 2, shrink = 1, fps = 24.0, path = "/out/main", bits = 32, colorSpace = "sRGB", threads = 4, tileSize = 1024, stereo = false)
        val preview = main.copy(rangeStart = 10, rangeEnd = 40, shrink = 3)
        val snapshot = ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens,
            outputs = SceneOutputs(main = main, preview = preview)
        )
        val decoded = ProjectStore.decode(ProjectStore.encode(snapshot))
        assertNotNull(decoded)
        assertEquals(main, decoded!!.outputs.main)
        assertEquals(preview, decoded.outputs.preview)
    }

    @Test
    fun savedValuesAreClampedToUsableRanges() {
        val raw = SceneOutputs(
            main = OutputSettings(rangeStart = -4, rangeEnd = -1, fps = 0.0, shrink = 0),
            preview = OutputSettings(rangeStart = -2, rangeEnd = 0, fps = 999.0, shrink = 99)
        )
        val clean = raw.sanitized()
        assertEquals(0, clean.main.rangeStart)
        assertEquals(0, clean.main.rangeEnd)
        assertEquals(24.0, clean.main.fps, 0.0)
        assertEquals(1, clean.main.shrink)
        assertEquals(0, clean.preview.rangeStart)
        assertEquals(0, clean.preview.rangeEnd)
        assertEquals(240.0, clean.preview.fps, 0.0)
        assertEquals(16, clean.preview.shrink)
        val reversed = OutputSettings(rangeStart = 48, rangeEnd = 12).sanitized()
        assertEquals(48, reversed.rangeStart)
        assertEquals(49, reversed.rangeEnd)
        assertEquals(SceneOutputs(), SceneOutputs().sanitized())
    }

    @Test
    fun oldSceneWithoutOutputsDecodesWithDefaultBlocks() {
        val artboard = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)
        val snapshot = ProjectSnapshot(
            nodes = emptyList(),
            artboards = listOf(artboard),
            activeArtboardId = artboard.id,
            tokens = tokens
        )
        val raw = ProjectStore.encode(snapshot)
        val withoutOutputs = JsonObject(Json.parseToJsonElement(raw).jsonObject - "outputs").toString()
        val decoded = ProjectStore.decode(withoutOutputs)
        assertNotNull(decoded)
        assertEquals(SceneOutputs(), decoded!!.outputs)
        assertTrue(decoded.outputs.preview.shrink > decoded.outputs.main.shrink)
    }
}
