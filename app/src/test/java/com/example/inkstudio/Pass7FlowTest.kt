package com.example.inkstudio

import com.example.inkstudio.data.AppSettings
import com.example.inkstudio.data.AppSettingsStore
import com.example.inkstudio.engine.InspectorSubTab
import com.example.inkstudio.engine.QuickFlowMath
import com.example.inkstudio.engine.QuickItemKind
import com.example.inkstudio.model.AlignMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Pass7FlowTest {

    private val testArtboard = Artboard(
        id = "ab-1",
        name = "Phone",
        x = 20f,
        y = 40f,
        width = 390f,
        height = 844f
    )

    private val testTokens = DesignTokens(
        name = "Test",
        primaryHex = "#FF5500",
        accentHex = "#00CC88",
        surfaceHex = "#FAF8F5",
        inkHex = "#112233",
        mutedHex = "#667788",
        radius = 16f,
        spacing = 12f
    )

    @Test
    fun createQuickItem_createsAllKindsInheritingTokensAndCentered() {
        var seq = 0
        for (kind in QuickItemKind.entries) {
            val node = QuickFlowMath.createQuickItem(
                kind = kind,
                artboard = testArtboard,
                tokens = testTokens,
                offsetIndex = 0,
                idFactory = { "${it}_${seq++}" }
            )
            assertEquals(testArtboard.id, node.artboardId)
            assertTrue("${kind.name} width should be positive", node.width > 0f)
            assertTrue("${kind.name} height should be positive", node.height > 0f)
            val expectedCenterX = testArtboard.x + testArtboard.width / 2f
            val actualCenterX = node.x + node.width / 2f
            assertEquals("${kind.name} centered X", expectedCenterX, actualCenterX, 1.5f)
            when (kind) {
                QuickItemKind.CARD -> {
                    assertEquals(NodeType.CARD, node.type)
                    assertEquals(testTokens.surfaceHex, node.fill.solidHex)
                    assertEquals(testTokens.mutedHex, node.strokeHex)
                    assertEquals(testTokens.radius, node.cornerRadius, 0.01f)
                }
                QuickItemKind.BUTTON -> {
                    assertEquals(testTokens.primaryHex, node.fill.solidHex)
                    assertTrue(node.height >= 48f)
                }
                QuickItemKind.PILL -> {
                    assertEquals(testTokens.surfaceHex, node.fill.solidHex)
                    assertEquals(999f, node.cornerRadius, 0.01f)
                }
                QuickItemKind.HEADING -> {
                    assertEquals(NodeType.TEXT, node.type)
                    assertEquals(testTokens.inkHex, node.textColorHex)
                }
                QuickItemKind.BADGE -> {
                    assertEquals(testTokens.accentHex, node.fill.solidHex)
                    assertEquals(999f, node.cornerRadius, 0.01f)
                }
                QuickItemKind.DIVIDER -> {
                    assertEquals(testTokens.mutedHex, node.fill.solidHex)
                    assertEquals(2f, node.height, 0.01f)
                }
            }
        }
    }

    @Test
    fun batchStyleUpdates_applyOnlyToSelectedAndClampRanges() {
        val nodes = listOf(
            SceneNode(id = "n1", name = "Rect 1", type = NodeType.RECT, x = 0f, y = 0f, width = 80f, height = 40f, fill = FillValue("#111111"), opacity = 1f, cornerRadius = 4f),
            SceneNode(id = "n2", name = "Text 1", type = NodeType.TEXT, x = 0f, y = 50f, width = 100f, height = 30f, fill = FillValue("#222222"), textColorHex = "#222222", opacity = 0.8f),
            SceneNode(id = "n3", name = "Unselected", type = NodeType.RECT, x = 0f, y = 90f, width = 80f, height = 40f, fill = FillValue("#333333"), opacity = 0.5f, cornerRadius = 8f)
        )
        val sel = setOf("n1", "n2")

        val filled = QuickFlowMath.applyBatchFill(nodes, sel, "#AA00FF")
        assertEquals("#AA00FF", filled[0].fill.solidHex)
        assertEquals("#AA00FF", filled[1].fill.solidHex)
        assertEquals("#AA00FF", filled[1].textColorHex)
        assertEquals("#333333", filled[2].fill.solidHex)

        val fadedHigh = QuickFlowMath.applyBatchOpacity(nodes, sel, 1.8f)
        assertEquals(1f, fadedHigh[0].opacity, 0.001f)
        assertEquals(1f, fadedHigh[1].opacity, 0.001f)
        assertEquals(0.5f, fadedHigh[2].opacity, 0.001f)

        val fadedLow = QuickFlowMath.applyBatchOpacity(nodes, sel, -0.4f)
        assertEquals(0f, fadedLow[0].opacity, 0.001f)

        val rounded = QuickFlowMath.applyBatchRadius(nodes, sel, 24f)
        assertEquals(24f, rounded[0].cornerRadius, 0.001f)
        assertEquals(24f, rounded[1].cornerRadius, 0.001f)
        assertEquals(8f, rounded[2].cornerRadius, 0.001f)

        val stroked = QuickFlowMath.applyBatchStroke(nodes, sel, strokeWidth = 3f, strokeHex = "#FFFFFF")
        assertEquals(3f, stroked[0].strokeWidth, 0.001f)
        assertEquals("#FFFFFF", stroked[0].strokeHex)
        assertEquals(0f, stroked[2].strokeWidth, 0.001f)
    }

    @Test
    fun batchSpacing_packsHorizontallyAndVerticallyFromFirstAnchor() {
        val nodes = listOf(
            SceneNode(id = "c", name = "C", type = NodeType.RECT, x = 220f, y = 260f, width = 60f, height = 50f),
            SceneNode(id = "a", name = "A", type = NodeType.RECT, x = 40f, y = 80f, width = 100f, height = 40f),
            SceneNode(id = "b", name = "B", type = NodeType.RECT, x = 150f, y = 140f, width = 80f, height = 30f),
            SceneNode(id = "other", name = "Other", type = NodeType.RECT, x = 500f, y = 500f, width = 20f, height = 20f)
        )
        val sel = setOf("a", "b", "c")

        val horiz = QuickFlowMath.applyBatchSpacing(nodes, sel, gap = 12f, horizontal = true)
            .associateBy { it.id }
        assertEquals(40f, horiz.getValue("a").x, 0.01f)
        assertEquals(152f, horiz.getValue("b").x, 0.01f) // 40 + 100 + 12
        assertEquals(244f, horiz.getValue("c").x, 0.01f) // 152 + 80 + 12
        assertEquals(500f, horiz.getValue("other").x, 0.01f)

        val vert = QuickFlowMath.applyBatchSpacing(nodes, sel, gap = 16f, horizontal = false)
            .associateBy { it.id }
        assertEquals(80f, vert.getValue("a").y, 0.01f)
        assertEquals(136f, vert.getValue("b").y, 0.01f) // 80 + 40 + 16
        assertEquals(182f, vert.getValue("c").y, 0.01f) // 136 + 30 + 16
        assertEquals(500f, vert.getValue("other").y, 0.01f)
    }

    @Test
    fun appSettings_roundTripsStayOpenOnDropAndInspectorSubTabsComplete() {
        val encoded = AppSettingsStore.encode(AppSettings(stayOpenOnDrop = true))
        val decoded = AppSettingsStore.decode(encoded)
        assertNotNull(decoded)
        assertEquals(true, decoded!!.stayOpenOnDrop)
        assertEquals(
            listOf(
                InspectorSubTab.LAYOUT,
                InspectorSubTab.STYLE,
                InspectorSubTab.FLOW,
                InspectorSubTab.MOTION
            ),
            InspectorSubTab.entries
        )
    }

    @Test
    fun inspectorAlignOrder_sixUniqueModesInRowThenColumnOrder() {
        val order = com.example.inkstudio.ui.components.InspectorAlignOrder
        assertEquals(
            listOf(
                AlignMode.LEFT,
                AlignMode.CENTER_X,
                AlignMode.RIGHT,
                AlignMode.TOP,
                AlignMode.CENTER_Y,
                AlignMode.BOTTOM
            ),
            order
        )
        assertEquals("each align mode appears once", AlignMode.entries.toSet(), order.toSet())
    }
}
