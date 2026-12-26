package com.example.inkstudio

import com.example.inkstudio.data.ArtboardScene
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.engine.MotionEngine
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtboardSceneTest {

    private fun node(id: String, x: Float = 0f, y: Float = 0f, w: Float = 100f, h: Float = 100f, owner: String = "") =
        SceneNode(id = id, name = id, type = NodeType.RECT, x = x, y = y, width = w, height = h, artboardId = owner)

    @Test
    fun presetsCoverRealDevicesAndCanvasSizes() {
        assertEquals(26, KitsRepository.ARTBOARD_PRESETS.size)
        assertEquals(
            listOf("Board", "Phone", "Tablet", "Laptop", "Canvas & Print"),
            KitsRepository.ARTBOARD_GROUPS.map { it.first }
        )
        assertEquals(1, KitsRepository.ARTBOARD_GROUPS[0].second.size)
        assertEquals(11, KitsRepository.ARTBOARD_GROUPS[1].second.size)
        assertEquals(4, KitsRepository.ARTBOARD_GROUPS[2].second.size)
        assertEquals(2, KitsRepository.ARTBOARD_GROUPS[3].second.size)
        assertEquals(8, KitsRepository.ARTBOARD_GROUPS[4].second.size)
        assertEquals(26, KitsRepository.ARTBOARD_GROUPS.sumOf { it.second.size })
    }

    @Test
    fun everyPresetHasAGroupAndTags() {
        KitsRepository.ARTBOARD_PRESETS.forEach { preset ->
            assertTrue("${preset.name} needs a group", preset.group.isNotBlank())
            assertTrue("${preset.name} needs tags", preset.tags.isNotEmpty())
            val group = KitsRepository.ARTBOARD_GROUPS.find { it.first == preset.group }
            assertTrue("${preset.name} is in its group list", group?.second?.contains(preset) == true)
        }
    }

    @Test
    fun addPlacesBoardToTheRightAndKeepsNamesUnique() {
        val first = Artboard("ab-first", "My first board", 0f, 0f, 390f, 700f)
        val ipad = KitsRepository.ARTBOARD_PRESETS.first { it.id == "ab-ipad-pro-11" }
        val added = ArtboardScene.add(listOf(first), ipad, "new-1")
        assertEquals(2, added.size)
        assertEquals(first.x + first.width + ArtboardScene.GAP, added[1].x)
        assertEquals(0f, added[1].y)
        assertEquals("new-1", added[1].id)
        assertEquals("iPad Pro 11-inch (M4)", added[1].name)
        assertEquals(listOf("tablet", "ipad"), added[1].tags)
        assertEquals("ipad-pro-11-m4", added[1].device)

        val second = ArtboardScene.add(added, ipad, "new-2")
        assertEquals("iPad Pro 11-inch (M4) 2", second.last().name)
        assertEquals(18f, added[1].x + added[1].width + 18f + ArtboardScene.GAP, second.last().x)
    }

    @Test
    fun deleteRemovesBoardButNeverTheLastOne() {
        val a = KitsRepository.ARTBOARD_PRESETS[0]
        val b = KitsRepository.ARTBOARD_PRESETS[1]
        val two = listOf(a, b)
        assertTrue(ArtboardScene.canDelete(two))
        assertEquals(listOf(b), ArtboardScene.delete(two, a.id))

        val one = listOf(a)
        assertFalse(ArtboardScene.canDelete(one))
        assertSame(one, ArtboardScene.delete(one, a.id))
    }

    @Test
    fun deviceArtboardsKeepTheirFrameScreenSize() {
        val wrong = Artboard("a", "Phone", 0f, 0f, 390f, 700f, device = "iphone-16-pro")
        val fixed = ArtboardScene.sized(wrong)
        assertEquals("iphone-16-pro", fixed.device)
        assertEquals(402f, fixed.width, 0.001f)
        assertEquals(874f, fixed.height, 0.001f)
        assertEquals(wrong.copy(width = 402f, height = 874f), fixed)

        val landscape = ArtboardScene.sized(Artboard("b", "Tab", 0f, 0f, 800f, 1280f, device = "galaxy-tab-s9-landscape"))
        assertEquals(1280f, landscape.width, 0.001f)
        assertEquals(800f, landscape.height, 0.001f)

        val plain = Artboard("c", "Plain", 0f, 0f, 512f, 512f)
        assertSame(plain, ArtboardScene.sized(plain))
        val list = ArtboardScene.sizedAll(listOf(wrong, plain))
        assertEquals(402f, list[0].width, 0.001f)
        assertSame(plain, list[1])
    }

    @Test
    fun addingADevicePresetKeepsItsRealScreenSize() {
        val first = KitsRepository.ARTBOARD_PRESETS[0]
        val wrongPreset = Artboard("ab-x", "Phone", 0f, 0f, 390f, 700f, device = "iphone-16-pro")
        val added = ArtboardScene.add(listOf(first), wrongPreset, "new-1")
        assertEquals(402f, added[1].width, 0.001f)
        assertEquals(874f, added[1].height, 0.001f)
    }

    @Test
    fun everyNodeGetsAnOwnerAndKeepsAnExistingOne() {
        val nodes = listOf(node("a"), node("b"), node("c", owner = "ab-other"))
        val owned = ArtboardScene.assign(nodes, "ab-active")
        assertEquals("ab-active", owned[0].artboardId)
        assertEquals("ab-active", owned[1].artboardId)
        assertEquals("ab-other", owned[2].artboardId)
        assertEquals(listOf("a", "b"), ArtboardScene.owned(owned, "ab-active").map { it.id })
        assertEquals(listOf("c"), ArtboardScene.owned(owned, "ab-other").map { it.id })
    }

    @Test
    fun fitBoundsCoverEveryBoard() {
        val a = Artboard("a", "A", 0f, 0f, 390f, 700f)
        val b = Artboard("b", "B", 470f, 0f, 512f, 512f)
        val bounds = ArtboardScene.bounds(listOf(a, b))!!
        assertEquals(0f, bounds.x)
        assertEquals(0f, bounds.y)
        assertEquals(982f, bounds.width)
        assertEquals(700f, bounds.height)
        assertEquals(982f, bounds.right)
        assertEquals(700f, bounds.bottom)
    }

    @Test
    fun landingBoardRowsSlideInOnTime() {
        val tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)
        val nodes = KitsRepository.createInitialScene(tokens)
        val rowOne = nodes.first { it.name == "Row One Row" }
        val rowTwo = nodes.first { it.name == "Row Two Row" }
        val card = nodes.first { it.name == "Weekly report" }
        // Delays are keyframe offsets now, not staggerMs (staggerMs x layer index).
        assertEquals(0L, rowOne.staggerMs)
        assertEquals(0L, rowTwo.staggerMs)
        assertEquals(0L, card.staggerMs)

        val i1 = nodes.indexOf(rowOne)
        val i2 = nodes.indexOf(rowTwo)
        val iCard = nodes.indexOf(card)
        // At t = 0 each layer waits below its resting place.
        assertEquals(rowOne.y + 14f, MotionEngine.evaluateNodeAtTime(rowOne, 0L, i1).y, 0.01f)
        assertEquals(rowTwo.y + 14f, MotionEngine.evaluateNodeAtTime(rowTwo, 0L, i2).y, 0.01f)
        assertEquals(card.y + 16f, MotionEngine.evaluateNodeAtTime(card, 0L, iCard).y, 0.01f)
        // Row one holds until 200 ms and lands at 850 ms; row two holds until 250 ms and lands at 900 ms.
        assertEquals(rowOne.y + 14f, MotionEngine.evaluateNodeAtTime(rowOne, 200L, i1).y, 0.01f)
        assertEquals(rowOne.y, MotionEngine.evaluateNodeAtTime(rowOne, 850L, i1).y, 0.01f)
        assertEquals(rowTwo.y + 14f, MotionEngine.evaluateNodeAtTime(rowTwo, 250L, i2).y, 0.01f)
        assertEquals(rowTwo.y, MotionEngine.evaluateNodeAtTime(rowTwo, 900L, i2).y, 0.01f)
        // Both rows rest at their places well inside the 2.4 s timeline.
        assertEquals(rowOne.y, MotionEngine.evaluateNodeAtTime(rowOne, 2400L, i1).y, 0.01f)
        assertEquals(rowTwo.y, MotionEngine.evaluateNodeAtTime(rowTwo, 2400L, i2).y, 0.01f)
    }

    @Test
    fun contentOutsideTheFrameDoesNotIntersectIt() {
        val board = Artboard("a", "A", 0f, 0f, 390f, 700f)
        assertTrue(ArtboardScene.intersects(node("in", x = 100f, y = 100f), board))
        assertTrue(ArtboardScene.intersects(node("edge", x = -50f, y = 100f), board))
        assertFalse(ArtboardScene.intersects(node("left", x = -100f, y = 100f, w = 100f), board))
        assertFalse(ArtboardScene.intersects(node("below", x = 100f, y = 700f), board))
    }
}
