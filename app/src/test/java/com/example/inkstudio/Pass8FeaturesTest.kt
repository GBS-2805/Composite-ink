package com.example.inkstudio

import com.example.inkstudio.engine.MultiPagePdfExporter
import com.example.inkstudio.engine.PrototypeMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PrototypeTransition
import com.example.inkstudio.model.PrototypeTrigger
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass8FeaturesTest {

    private val boardA = Artboard(id = "a", name = "Splash", width = 390f, height = 844f)
    private val boardB = Artboard(id = "b", name = "Home", width = 390f, height = 844f, isPrototypeStart = true)
    private val boardC = Artboard(id = "c", name = "Detail", width = 390f, height = 844f)

    @Test
    fun prototypeMath_resolvesStartBoardWithExplicitPriority() {
        assertEquals("b", PrototypeMath.resolveStartBoardId(listOf(boardA, boardB, boardC), activeArtboardId = "c"))
        val plain = listOf(boardA, boardC)
        assertEquals("c", PrototypeMath.resolveStartBoardId(plain, activeArtboardId = "c"))
        assertEquals("a", PrototypeMath.resolveStartBoardId(plain, activeArtboardId = "missing"))
    }

    @Test
    fun prototypeMath_matchesSwipeAutoAndBackLinks() {
        val nodes = listOf(
            SceneNode(
                id = "n1", name = "Tap", type = NodeType.RECT, artboardId = "a",
                x = 0f, y = 0f, width = 80f, height = 40f,
                linkTargetArtboardId = "b", linkTrigger = PrototypeTrigger.TAP
            ),
            SceneNode(
                id = "n2", name = "SwipeL", type = NodeType.RECT, artboardId = "a",
                x = 0f, y = 50f, width = 80f, height = 40f,
                linkTargetArtboardId = "c", linkTrigger = PrototypeTrigger.SWIPE_LEFT
            ),
            SceneNode(
                id = "n3", name = "Auto", type = NodeType.RECT, artboardId = "a",
                x = 0f, y = 100f, width = 80f, height = 40f,
                linkTargetArtboardId = "b", linkTrigger = PrototypeTrigger.AUTO_DELAY, linkDelayMs = 2000L
            ),
            SceneNode(
                id = "n4", name = "Back", type = NodeType.RECT, artboardId = "c",
                x = 0f, y = 0f, width = 48f, height = 48f,
                linkTargetArtboardId = PrototypeMath.BACK_TARGET, linkTrigger = PrototypeTrigger.TAP
            ),
            SceneNode(
                id = "n5", name = "Hidden", type = NodeType.RECT, artboardId = "a",
                x = 0f, y = 150f, width = 40f, height = 40f, visible = false,
                linkTargetArtboardId = "c", linkTrigger = PrototypeTrigger.SWIPE_RIGHT
            )
        )

        val boardANodes = PrototypeMath.visibleBoardNodes(nodes, "a", firstBoardId = "a")
        assertEquals(1, PrototypeMath.tapHotspots(boardANodes).size)
        assertEquals("n2", PrototypeMath.matchSwipeLink(boardANodes, swipeRight = false)?.id)
        assertNull(PrototypeMath.matchSwipeLink(boardANodes, swipeRight = true))
        assertEquals("n3", PrototypeMath.firstAutoDelayLink(boardANodes)?.id)
        assertTrue(PrototypeMath.isBackTarget(PrototypeMath.BACK_TARGET))
        assertFalse(PrototypeMath.isBackTarget("b"))

        val summary = PrototypeMath.computeFlowSummary(listOf(boardA, boardB, boardC), nodes)
        assertEquals("b", summary.startBoardId)
        assertEquals(4, summary.totalLinks)
        assertEquals(3, summary.linksPerBoard["a"])
        assertEquals(0, summary.linksPerBoard["b"])
        assertEquals(1, summary.linksPerBoard["c"])
        assertEquals(1, summary.autoLinkCount)
        assertEquals(1, summary.backLinkCount)
    }

    @Test
    fun prototypeMath_clampsAndFormatsAutoDelay() {
        assertEquals(300L, PrototypeMath.clampedDelayMs(50L))
        assertEquals(10_000L, PrototypeMath.clampedDelayMs(25_000L))
        assertEquals("0.6s", PrototypeMath.formatDelayLabel(600L))
        assertEquals("2s", PrototypeMath.formatDelayLabel(2000L))
    }

    @Test
    fun multiPagePdfExporter_ordersStartFirstAndSizesPagesCorrectly() {
        val ordered = MultiPagePdfExporter.orderedArtboards(listOf(boardA, boardB, boardC), activeArtboardId = "a", startFirst = true)
        assertEquals(listOf("b", "a", "c"), ordered.map { it.id })

        val kept = MultiPagePdfExporter.orderedArtboards(listOf(boardA, boardB, boardC), activeArtboardId = "a", startFirst = false)
        assertEquals(listOf("a", "b", "c"), kept.map { it.id })

        assertEquals("splash.pdf", MultiPagePdfExporter.fileName(listOf(boardA)))
        assertEquals("inkstudio-3-boards.pdf", MultiPagePdfExporter.fileName(listOf(boardA, boardB, boardC)))

        val normal = MultiPagePdfExporter.pageDimensionsPt(boardA)
        assertEquals(390, normal.widthPt)
        assertEquals(844, normal.heightPt)

        val huge = MultiPagePdfExporter.pageDimensionsPt(Artboard(id = "h", name = "Huge", width = 2880f, height = 1440f))
        assertEquals(1440, huge.widthPt)
        assertEquals(720, huge.heightPt)

        val tiny = MultiPagePdfExporter.pageDimensionsPt(Artboard(id = "t", name = "Tiny", width = 40f, height = 20f))
        assertEquals(120, tiny.widthPt)
        assertEquals(72, tiny.heightPt)
    }

    @Test
    fun prototypeFields_roundTripThroughJson() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val node = SceneNode(
            id = "link1", name = "Next", type = NodeType.RECT,
            x = 10f, y = 20f, width = 100f, height = 48f,
            linkTargetArtboardId = PrototypeMath.BACK_TARGET,
            linkTransition = PrototypeTransition.FADE,
            linkTrigger = PrototypeTrigger.AUTO_DELAY,
            linkDelayMs = 1500L
        )
        val encoded = json.encodeToString(SceneNode.serializer(), node)
        val decoded = json.decodeFromString(SceneNode.serializer(), encoded)
        assertEquals(PrototypeMath.BACK_TARGET, decoded.linkTargetArtboardId)
        assertEquals(PrototypeTransition.FADE, decoded.linkTransition)
        assertEquals(PrototypeTrigger.AUTO_DELAY, decoded.linkTrigger)
        assertEquals(1500L, decoded.linkDelayMs)

        val boardEnc = json.encodeToString(Artboard.serializer(), boardB)
        val boardDec = json.decodeFromString(Artboard.serializer(), boardEnc)
        assertNotNull(boardDec)
        assertTrue(boardDec.isPrototypeStart)
    }
}
