package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.engine.AnimatedGifExporter
import com.example.inkstudio.engine.LayoutMath
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.engine.SceneVideoExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.GradientStop
import com.example.inkstudio.model.Keyframe
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.LinearGradientFill
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PlaybackLoopMode
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.SavedComponent
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass6FeaturesTest {

    @Test
    fun sampleMotionTime_handlesLoopBoomerangAndOnce() {
        assertEquals(0L, MotionEngine.sampleMotionTime(0L, 1000L, PlaybackLoopMode.LOOP))
        assertEquals(250L, MotionEngine.sampleMotionTime(1250L, 1000L, PlaybackLoopMode.LOOP))

        assertEquals(400L, MotionEngine.sampleMotionTime(400L, 1000L, PlaybackLoopMode.BOOMERANG))
        assertEquals(1000L, MotionEngine.sampleMotionTime(1000L, 1000L, PlaybackLoopMode.BOOMERANG))
        assertEquals(750L, MotionEngine.sampleMotionTime(1250L, 1000L, PlaybackLoopMode.BOOMERANG))
        assertEquals(0L, MotionEngine.sampleMotionTime(2000L, 1000L, PlaybackLoopMode.BOOMERANG))

        assertEquals(1000L, MotionEngine.sampleMotionTime(1800L, 1000L, PlaybackLoopMode.ONCE))
        assertEquals(0L, MotionEngine.sampleMotionTime(-50L, 1000L, PlaybackLoopMode.ONCE))
    }

    @Test
    fun sampleMotionPath_returnsInterpolatedCenters() {
        val node = SceneNode(
            id = "mover",
            name = "Mover",
            type = NodeType.RECT,
            x = 10f,
            y = 20f,
            width = 100f,
            height = 40f,
            keyframes = mapOf(
                KeyframeProperty.X to listOf(
                    Keyframe("k1", 0L, 10f, EasingType.EXPO_OUT),
                    Keyframe("k2", 1000L, 110f, EasingType.EXPO_OUT)
                )
            )
        )
        val path = MotionEngine.sampleMotionPath(node, 1000L, steps = 10)
        assertEquals(11, path.size)
        assertEquals(60f, path.first().first, 0.01f)
        assertEquals(40f, path.first().second, 0.01f)
        assertEquals(160f, path.last().first, 0.01f)
        assertEquals(40f, path.last().second, 0.01f)
    }

    @Test
    fun repeatGridAndRadialDuplicates_computeExpectedCountsAndPositions() {
        var seq = 0
        val src = SceneNode(
            id = "base",
            name = "Card",
            type = NodeType.RECT,
            x = 100f,
            y = 100f,
            width = 50f,
            height = 40f
        )

        val grid = LayoutMath.generateRepeatGrid(src, rows = 2, cols = 3, gapX = 10f, gapY = 20f) { p -> "${p}_${seq++}" }
        assertEquals(5, grid.size)
        assertTrue(grid.any { it.x == 160f && it.y == 100f })
        assertTrue(grid.any { it.x == 220f && it.y == 160f })

        val radial = LayoutMath.generateRadialDuplicates(src, count = 4, radius = 100f) { p -> "${p}_${seq++}" }
        assertEquals(4, radial.size)
        assertEquals(125f, radial[0].x + radial[0].width / 2f, 0.5f)
        assertEquals(20f, radial[0].y + radial[0].height / 2f, 0.5f)
        assertEquals(225f, radial[1].x + radial[1].width / 2f, 0.5f)
        assertEquals(120f, radial[1].y + radial[1].height / 2f, 0.5f)
    }

    @Test
    fun animatedGifExporter_writesValidGif89aWithNetscapeLoopAndTrailer() {
        val w = 16
        val h = 16
        val frameA = AnimatedGifExporter.ArgbFrame(w, h, IntArray(w * h) { 0xFFEB631B.toInt() })
        val frameB = AnimatedGifExporter.ArgbFrame(w, h, IntArray(w * h) { 0xFF3466E8.toInt() })
        val bytes = AnimatedGifExporter.encodeGif(listOf(frameA, frameB), delayCs = 8, loopForever = true)

        assertTrue(bytes.size > 100)
        val header = String(bytes.copyOfRange(0, 6), Charsets.US_ASCII)
        assertEquals("GIF89a", header)
        val fullAscii = String(bytes, Charsets.ISO_8859_1)
        assertTrue(fullAscii.contains("NETSCAPE2.0"))
        assertEquals(0x3B.toByte(), bytes.last())
    }

    @Test
    fun videoExporter_computeSpecHonorsResolutionFpsAndEvenDimensions() {
        val board = Artboard(id = "b1", name = "Wide", width = 1920f, height = 1080f)
        val hd = SceneVideoExporter.computeSpec(board, 2000L, SceneVideoExporter.ExportResolution.HD_720, 24, PlaybackLoopMode.LOOP)
        val fhd = SceneVideoExporter.computeSpec(board, 2000L, SceneVideoExporter.ExportResolution.FHD_1080, 30, PlaybackLoopMode.BOOMERANG)

        assertEquals(720, hd.width)
        assertEquals(0, hd.height % 2)
        assertEquals(24, hd.fps)
        assertEquals(48, hd.totalFrames)

        assertEquals(1080, fhd.width)
        assertEquals(0, fhd.height % 2)
        assertEquals(30, fhd.fps)
        assertEquals(118, fhd.totalFrames) // 60 * 2 - 2
    }

    @Test
    fun syncTokensToNodes_updatesBoundNativeAndHtmlBlocksAcrossArtboards() {
        val tokens = DesignTokens(
            name = "Signal",
            primaryHex = "#FF3366",
            accentHex = "#00D4FF",
            surfaceHex = "#111827",
            inkHex = "#F9FAFB",
            mutedHex = "#9CA3AF",
            radius = 14f,
            spacing = 12f
        )
        val nodes = listOf(
            SceneNode(
                id = "btn",
                name = "Primary Button",
                type = NodeType.RECT,
                x = 0f, y = 0f, width = 120f, height = 44f,
                kitId = "kit-button",
                tokenBound = true,
                artboardId = "a1"
            ),
            SceneNode(
                id = "native",
                name = "Native Card",
                type = NodeType.CARD,
                x = 0f, y = 0f, width = 200f, height = 120f,
                artboardId = "a2",
                blockStyle = BlockStyle(
                    title = "Title",
                    body = "Body",
                    bgHex = "#FFFFFF",
                    surfaceHex = "#FFFFFF",
                    inkHex = "#000000",
                    accentHex = "#111111",
                    radius = 4
                )
            ),
            SceneNode(
                id = "html",
                name = "Live Block",
                type = NodeType.RECT,
                x = 0f, y = 0f, width = 300f, height = 240f,
                artboardId = "a2",
                htmlBlockId = "beui-hero",
                blockColors = mapOf("primary" to "#000000", "surface" to "#FFFFFF", "border" to "#CCCCCC")
            )
        )

        val synced = LayoutMath.syncTokensToNodes(nodes, tokens)
        assertEquals("#FF3366", synced[0].fill.solidHex)
        assertEquals(14f, synced[0].cornerRadius, 0.01f)
        assertEquals("#111827", synced[1].blockStyle?.surfaceHex)
        assertEquals("#F9FAFB", synced[1].blockStyle?.inkHex)
        assertEquals(14, synced[1].blockStyle?.radius)
        assertEquals("#FF3366", synced[2].blockColors["primary"])
        assertEquals("#111827", synced[2].blockColors["surface"])
        assertEquals("#3F3F46", synced[2].blockColors["border"])
    }

    @Test
    fun styleCopyPasteAndSettingsRoundTrip() {
        val grad = LinearGradientFill(
            angle = 135f,
            stops = listOf(GradientStop(0f, "#111111"), GradientStop(1f, "#FF5500"))
        )
        val source = SceneNode(
            id = "s1",
            name = "Styled",
            type = NodeType.RECT,
            x = 10f, y = 20f, width = 80f, height = 80f,
            fill = FillValue("#111111", gradient = grad),
            strokeHex = "#FFFFFF",
            strokeWidth = 3f,
            opacity = 0.8f,
            cornerRadius = 22f,
            linkTargetArtboardId = "board2",
            linkTransition = PrototypeTransition.FADE
        )
        val target = SceneNode(
            id = "t1",
            name = "Plain",
            type = NodeType.RECT,
            x = 200f, y = 300f, width = 120f, height = 60f
        )

        val copied = LayoutMath.copyStyleFrom(source)
        val applied = LayoutMath.applyStyleTo(target, copied)
        assertEquals(grad, applied.fill.gradient)
        assertEquals("#FFFFFF", applied.strokeHex)
        assertEquals(3f, applied.strokeWidth, 0.01f)
        assertEquals(22f, applied.cornerRadius, 0.01f)
        assertEquals(200f, applied.x, 0.01f) // geometry preserved

        val settings = AppSettings(
            savedComponents = listOf(SavedComponent(id = "sym1", name = "CTA", node = source, createdAt = 123L)),
            liveTokenSyncEnabled = false
        )
        val decoded = AppSettingsStore.decode(AppSettingsStore.encode(settings))
        assertNotNull(decoded)
        assertEquals(false, decoded!!.liveTokenSyncEnabled)
        assertEquals("CTA", decoded.savedComponents.first().name)
        assertEquals("board2", decoded.savedComponents.first().node.linkTargetArtboardId)
        assertEquals(PrototypeTransition.FADE, decoded.savedComponents.first().node.linkTransition)

        // Legacy MotionSnapshot compatibility check
        val legacySnap = MotionSnapshot(loop = false, loopMode = PlaybackLoopMode.LOOP)
        assertEquals(PlaybackLoopMode.ONCE, legacySnap.toState().loopMode)
    }
}
