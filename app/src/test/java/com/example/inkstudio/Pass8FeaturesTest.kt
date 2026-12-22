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
    fun prototypeMath_playerClockSegmentsAndScrub() {
        assertEquals("0:00.6", PrototypeMath.formatPlayerTime(600L))
        assertEquals("0:02.0", PrototypeMath.formatPlayerTime(2000L))
        assertEquals("0:00.0", PrototypeMath.formatPlayerTime(-40L))
        assertEquals("1:05.3", PrototypeMath.formatPlayerTime(65_300L))

        assertEquals(400L, PrototypeMath.playerDurationMs(120L))
        assertEquals(2400L, PrototypeMath.playerDurationMs(2400L))

        val boards = listOf(boardA, boardB, boardC)
        assertEquals(
            listOf(
                PrototypeMath.PlayerSegmentState.DONE,
                PrototypeMath.PlayerSegmentState.ACTIVE,
                PrototypeMath.PlayerSegmentState.UPCOMING
            ),
            PrototypeMath.playerSegmentStates(boards, "b")
        )
        assertEquals(
            listOf(
                PrototypeMath.PlayerSegmentState.ACTIVE,
                PrototypeMath.PlayerSegmentState.UPCOMING,
                PrototypeMath.PlayerSegmentState.UPCOMING
            ),
            PrototypeMath.playerSegmentStates(boards, "a")
        )
        assertEquals(PrototypeMath.PlayerSegmentState.ACTIVE, PrototypeMath.playerSegmentStates(boards, "c").last())
        assertTrue(PrototypeMath.playerSegmentStates(boards, "missing").all { it == PrototypeMath.PlayerSegmentState.UPCOMING })

        assertEquals(0L, PrototypeMath.scrubTime(-20f, 200f, 2000L))
        assertEquals(1000L, PrototypeMath.scrubTime(100f, 200f, 2000L))
        assertEquals(2000L, PrototypeMath.scrubTime(500f, 200f, 2000L))
        assertEquals(0L, PrototypeMath.scrubTime(50f, 0f, 2000L))
    }

    @Test
    fun prototypeMath_flowLinksInBoardOrderWithBadges() {
        val tap = SceneNode(
            id = "n1", name = "Card", type = NodeType.RECT, artboardId = "a",
            x = 0f, y = 0f, width = 80f, height = 40f,
            linkTargetArtboardId = "b", linkTrigger = PrototypeTrigger.TAP,
            linkTransition = PrototypeTransition.SLIDE
        )
        val swipe = SceneNode(
            id = "n2", name = "Hero", type = NodeType.RECT, artboardId = "a",
            x = 0f, y = 50f, width = 80f, height = 40f,
            linkTargetArtboardId = "c", linkTrigger = PrototypeTrigger.SWIPE_LEFT,
            linkTransition = PrototypeTransition.FADE
        )
        val auto = SceneNode(
            id = "n3", name = "Splash", type = NodeType.RECT, artboardId = "a",
            x = 0f, y = 100f, width = 80f, height = 40f,
            linkTargetArtboardId = "c", linkTrigger = PrototypeTrigger.AUTO_DELAY,
            linkDelayMs = 1200L
        )
        val back = SceneNode(
            id = "n4", name = "Back", type = NodeType.RECT, artboardId = "c",
            x = 0f, y = 0f, width = 48f, height = 48f,
            linkTargetArtboardId = PrototypeMath.BACK_TARGET, linkTrigger = PrototypeTrigger.TAP,
            linkTransition = PrototypeTransition.INSTANT
        )
        val hidden = SceneNode(
            id = "n5", name = "Hidden", type = NodeType.RECT, artboardId = "a",
            x = 0f, y = 150f, width = 40f, height = 40f, visible = false,
            linkTargetArtboardId = "c", linkTrigger = PrototypeTrigger.SWIPE_RIGHT
        )
        val missingTarget = SceneNode(
            id = "n6", name = "Ghost", type = NodeType.RECT, artboardId = "b",
            x = 0f, y = 0f, width = 40f, height = 40f,
            linkTargetArtboardId = "nope", linkTrigger = PrototypeTrigger.TAP
        )
        val blankTarget = SceneNode(
            id = "n7", name = "Blank", type = NodeType.RECT, artboardId = "b",
            x = 0f, y = 40f, width = 40f, height = 40f,
            linkTargetArtboardId = "  ", linkTrigger = PrototypeTrigger.TAP
        )
        val boards = listOf(boardA, boardB, boardC)
        val nodes = listOf(hidden, tap, swipe, auto, back, missingTarget, blankTarget)

        val links = PrototypeMath.flowLinks(boards, nodes)
        assertEquals(listOf("n1", "n2", "n3", "n4"), links.map { it.layerId })
        assertEquals(listOf("a", "a", "a", "c"), links.map { it.boardId })
        assertEquals(listOf("b", "c", "c", PrototypeMath.BACK_TARGET), links.map { it.targetBoardId })

        assertEquals("Tap on Card", PrototypeMath.flowLinkTriggerLabel(links[0]))
        assertEquals("Slide →", PrototypeMath.flowLinkTargetLabel(links[0]))
        assertEquals("Swipe L on Hero", PrototypeMath.flowLinkTriggerLabel(links[1]))
        assertEquals("Fade →", PrototypeMath.flowLinkTargetLabel(links[1]))
        assertEquals("Auto 1.2s", PrototypeMath.flowLinkTriggerLabel(links[2]))
        assertEquals(1200L, links[2].delayMs)
        assertEquals(PrototypeTrigger.AUTO_DELAY, links[2].trigger)
        assertEquals("Tap on Back", PrototypeMath.flowLinkTriggerLabel(links[3]))
        assertEquals("Back", PrototypeMath.flowLinkTargetLabel(links[3]))
        assertEquals(PrototypeTransition.INSTANT, links[3].transition)

        val byBoard = PrototypeMath.flowLinksByBoard(boards, nodes)
        assertEquals(listOf("a", "b", "c"), byBoard.keys.toList())
        assertEquals(3, byBoard["a"]?.size)
        assertTrue(byBoard["b"]?.isEmpty() == true)
        assertEquals(1, byBoard["c"]?.size)
        assertTrue(PrototypeMath.flowLinks(emptyList(), nodes).isEmpty())
        assertTrue(PrototypeMath.flowLinks(boards, emptyList()).isEmpty())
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
