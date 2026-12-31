package com.example.inkstudio

import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.engine.AnimatedGifExporter
import com.example.inkstudio.engine.OutputPlan
import com.example.inkstudio.engine.SceneVideoExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.OutputSettings
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.SceneOutputs
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputPlanTest {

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
    private val board = Artboard(id = "ab-1", name = "Board", width = 390f, height = 700f)

    private fun snapshot(outputs: SceneOutputs) = ProjectSnapshot(
        nodes = emptyList(),
        artboards = listOf(board),
        activeArtboardId = board.id,
        tokens = tokens,
        outputs = outputs
    )

    @Test
    fun savedMainRangeAndFpsAreUsedByTheExportPlan() {
        val main = OutputSettings(rangeStart = 12, rangeEnd = 48, step = 1, fps = 30.0)
        val raw = ProjectStore.encode(snapshot(SceneOutputs(main = main)))
        val decoded = ProjectStore.decode(raw)
        assertNotNull(decoded)
        val outputs = decoded!!.outputs
        val plan = OutputPlan.forExport(outputs, sceneDurationMs = 2400L, legacyDefaultFps = 24)
        assertFalse(plan.legacyDefaults)
        assertEquals(30, plan.fps)
        assertEquals(12, plan.startFrame)
        assertEquals(48, plan.endFrame)
        assertEquals(400L, plan.startMs)
        assertEquals(1200L, plan.spanMs)
        assertEquals(36, plan.frameCount)

        val spec = SceneVideoExporter.computeSpec(
            artboard = board,
            outputs = outputs,
            sceneDurationMs = 2400L,
            resolution = SceneVideoExporter.ExportResolution.HD_720,
            loopMode = PlaybackLoopMode.LOOP
        )
        assertEquals(30, spec.fps)
        assertEquals(36, spec.totalFrames)
    }

    @Test
    fun defaultsMatchTheOldExportResult() {
        val outputs = SceneOutputs()
        val oldVideo = SceneVideoExporter.computeSpec(
            board, 2400L, SceneVideoExporter.ExportResolution.HD_720, 24, PlaybackLoopMode.LOOP
        )
        val newVideo = SceneVideoExporter.computeSpec(
            board, outputs, 2400L, SceneVideoExporter.ExportResolution.HD_720, PlaybackLoopMode.LOOP
        )
        assertEquals(oldVideo, newVideo)

        val oldGif = AnimatedGifExporter.computeSpec(board, 2400L, PlaybackLoopMode.LOOP, 12)
        val newGif = AnimatedGifExporter.computeSpec(board, outputs, 2400L, PlaybackLoopMode.LOOP)
        assertEquals(oldGif, newGif)
        assertEquals(12, newGif.fps)

        val videoPlan = OutputPlan.forExport(outputs, 2400L)
        assertTrue(videoPlan.legacyDefaults)
        assertEquals(0L, videoPlan.startMs)
        assertEquals(2400L, videoPlan.spanMs)
    }

    @Test
    fun oldSceneWithoutOutputsStillExportsAsBefore() {
        val raw = ProjectStore.encode(snapshot(SceneOutputs()))
        val withoutOutputs = JsonObject(Json.parseToJsonElement(raw).jsonObject - "outputs").toString()
        val decoded = ProjectStore.decode(withoutOutputs)
        assertNotNull(decoded)
        assertEquals(SceneOutputs(), decoded!!.outputs)
        val oldVideo = SceneVideoExporter.computeSpec(
            board, 2400L, SceneVideoExporter.ExportResolution.HD_720, 24, PlaybackLoopMode.LOOP
        )
        val newVideo = SceneVideoExporter.computeSpec(
            board, decoded.outputs, 2400L, SceneVideoExporter.ExportResolution.HD_720, PlaybackLoopMode.LOOP
        )
        assertEquals(oldVideo, newVideo)
        val oldGif = AnimatedGifExporter.computeSpec(board, 2400L, PlaybackLoopMode.LOOP, 12)
        val newGif = AnimatedGifExporter.computeSpec(board, decoded.outputs, 2400L, PlaybackLoopMode.LOOP)
        assertEquals(oldGif, newGif)
    }

    @Test
    fun stillExportUsesMainRangeAndFpsWhileDefaultsKeepTheOldTime() {
        val main = OutputSettings(rangeStart = 12, rangeEnd = 48, fps = 30.0)
        val outputs = SceneOutputs(main = main)
        // Main starts at frame 12 at 30 fps = 400 ms, not the playhead at 777 ms.
        assertEquals(400L, OutputPlan.stillExportTimeMs(outputs, 2400L, legacyTimeMs = 777L))
        // Defaults and old scenes without outputs keep the old playhead time.
        assertEquals(777L, OutputPlan.stillExportTimeMs(SceneOutputs(), 2400L, legacyTimeMs = 777L))
        val raw = ProjectStore.encode(snapshot(SceneOutputs(main = main)))
        val withoutOutputs = JsonObject(Json.parseToJsonElement(raw).jsonObject - "outputs").toString()
        val decoded = ProjectStore.decode(withoutOutputs)
        assertNotNull(decoded)
        assertEquals(777L, OutputPlan.stillExportTimeMs(decoded!!.outputs, 2400L, legacyTimeMs = 777L))
    }

    @Test
    fun previewPlaybackUsesPreviewRangeFrameRateAndShrink() {
        val main = OutputSettings(rangeStart = 0, rangeEnd = 120, fps = 30.0)
        val preview = OutputSettings(rangeStart = 10, rangeEnd = 40, fps = 12.0, shrink = 3)
        val outputs = SceneOutputs(main = main, preview = preview)
        val playback = OutputPlan.previewPlayback(outputs, 4800L)
        assertFalse(playback.legacyDefaults)
        assertEquals(833L, playback.startMs)
        assertEquals(2500L, playback.spanMs)
        assertEquals(83L, playback.frameDelayMs)
        assertEquals(1833L, playback.timeAt(1000L, PlaybackLoopMode.LOOP).timeMs)
        val once = playback.timeAt(3000L, PlaybackLoopMode.ONCE)
        assertEquals(3333L, once.timeMs)
        assertTrue(once.stop)

        val legacy = OutputPlan.previewPlayback(SceneOutputs(), 2400L)
        assertTrue(legacy.legacyDefaults)
        assertEquals(0L, legacy.startMs)
        assertEquals(2400L, legacy.spanMs)
    }

    @Test
    fun shrinkOnlyChangesAreNotLegacy() {
        val shrinkMain = SceneOutputs(main = OutputSettings(shrink = 2))
        val mainPlan = OutputPlan.forExport(shrinkMain, 2400L)
        assertFalse(mainPlan.legacyDefaults)
        assertEquals(2, mainPlan.shrink)
        assertEquals(2, OutputPlan.stillExportShrink(shrinkMain, 2400L))

        val shrinkPreview = SceneOutputs(preview = OutputSettings(shrink = 3))
        val previewPlan = OutputPlan.forPreview(shrinkPreview, 2400L)
        assertFalse(previewPlan.legacyDefaults)
        assertEquals(3, previewPlan.shrink)
        assertFalse(OutputPlan.previewPlayback(shrinkPreview, 2400L).legacyDefaults)

        assertTrue(OutputPlan.forExport(SceneOutputs(), 2400L).legacyDefaults)
        assertTrue(OutputPlan.forPreview(SceneOutputs(), 2400L).legacyDefaults)
    }

    @Test
    fun previewPlanReadsThePreviewBlock() {
        val main = OutputSettings(rangeStart = 0, rangeEnd = 120, fps = 30.0)
        val preview = OutputSettings(rangeStart = 10, rangeEnd = 40, fps = 12.0, shrink = 3)
        val outputs = SceneOutputs(main = main, preview = preview)
        val mainPlan = OutputPlan.forExport(outputs, 4800L)
        val previewPlan = OutputPlan.forPreview(outputs, 4800L)
        assertEquals(30, mainPlan.fps)
        assertEquals(12, previewPlan.fps)
        assertEquals(10, previewPlan.startFrame)
        assertEquals(40, previewPlan.endFrame)
        assertEquals(3, previewPlan.shrink)
        val oldPreview = OutputPlan.forPreview(SceneOutputs(), 2400L, legacyDefaultFps = 12)
        assertTrue(oldPreview.legacyDefaults)
        assertEquals(12, oldPreview.fps)
        assertEquals(2, oldPreview.shrink)
    }
}
