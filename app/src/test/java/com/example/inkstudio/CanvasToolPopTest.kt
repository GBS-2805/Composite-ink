package com.example.inkstudio

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.components.CanvasBottomState
import com.example.inkstudio.ui.components.CanvasToolPopModel
import com.example.inkstudio.ui.components.canvasBottomState
import com.example.inkstudio.ui.components.selectionLeadLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasToolPopTest {

    private fun node(id: String, type: NodeType) = SceneNode(
        id = id,
        name = id,
        type = type,
        x = 0f,
        y = 0f,
        width = 100f,
        height = 100f
    )

    /* ---------------------------------------------------- asset rows */

    @Test
    fun assetRows_haveFivePicksInMockupOrder() {
        val rows = CanvasToolPopModel.assetRows()
        assertEquals(listOf("Shapes", "Kits", "Images", "Icons", "Plug-ins"), rows.map { it.label })
        assertEquals(
            listOf(
                CanvasToolPopModel.ASSET_SHAPES,
                CanvasToolPopModel.ASSET_KITS,
                CanvasToolPopModel.ASSET_IMAGES,
                CanvasToolPopModel.ASSET_ICONS,
                CanvasToolPopModel.ASSET_PLUGINS
            ),
            rows.map { it.id }
        )
    }

    @Test
    fun assetRows_openTheirRealSheetTab() {
        assertEquals(SheetTab.SHAPES, CanvasToolPopModel.assetTab(CanvasToolPopModel.ASSET_SHAPES))
        assertEquals(SheetTab.KITS, CanvasToolPopModel.assetTab(CanvasToolPopModel.ASSET_KITS))
        assertEquals(SheetTab.IMAGES, CanvasToolPopModel.assetTab(CanvasToolPopModel.ASSET_IMAGES))
        assertEquals(SheetTab.ICONS, CanvasToolPopModel.assetTab(CanvasToolPopModel.ASSET_ICONS))
        assertEquals(SheetTab.FIGMA, CanvasToolPopModel.assetTab(CanvasToolPopModel.ASSET_PLUGINS))
        assertNull(CanvasToolPopModel.assetTab("blocks"))
        assertNull(CanvasToolPopModel.assetTab("unknown"))
    }

    /* ----------------------------------------------------- tool rows */

    @Test
    fun toolRows_haveSixPicksInMockupOrder() {
        val rows = CanvasToolPopModel.toolRows()
        // The six mockup picks keep their order; Phase H1 tools follow them.
        assertEquals(
            listOf("Select", "Direct Select", "Pen", "Curvature Pen", "Text", "Picker"),
            rows.take(6).map { it.label }
        )
        assertEquals(
            listOf("select", "direct_select", "pen", "curvature_pen", "text", "picker"),
            rows.take(6).map { it.id }
        )
        assertEquals(
            listOf("Lasso", "Pencil", "Brush", "Magic Wand", "Paint Bucket", "Crop"),
            rows.drop(6).map { it.label }
        )
        assertEquals(
            listOf("lasso", "pencil", "brush", "magic_wand", "bucket", "crop"),
            rows.drop(6).map { it.id }
        )
    }

    @Test
    fun phaseH1RowsPickTheirRealTools() {
        assertEquals(ToolId.LASSO, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_LASSO))
        assertEquals(ToolId.PENCIL, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_PENCIL))
        assertEquals(ToolId.BRUSH, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_BRUSH))
        assertEquals(ToolId.MAGIC_WAND, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_WAND))
        assertEquals(ToolId.BUCKET, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_BUCKET))
        assertEquals(CanvasToolPopModel.ROW_LASSO, CanvasToolPopModel.activeToolRow(ToolId.LASSO))
        assertEquals(CanvasToolPopModel.ROW_PENCIL, CanvasToolPopModel.activeToolRow(ToolId.PENCIL))
        assertEquals(CanvasToolPopModel.ROW_BRUSH, CanvasToolPopModel.activeToolRow(ToolId.BRUSH))
        assertEquals(CanvasToolPopModel.ROW_WAND, CanvasToolPopModel.activeToolRow(ToolId.MAGIC_WAND))
        assertEquals(CanvasToolPopModel.ROW_BUCKET, CanvasToolPopModel.activeToolRow(ToolId.BUCKET))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.LASSO))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.PENCIL))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.BRUSH))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.MAGIC_WAND))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.BUCKET))
        assertEquals(ToolId.CROP, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_CROP))
        assertEquals(CanvasToolPopModel.ROW_CROP, CanvasToolPopModel.activeToolRow(ToolId.CROP))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.CROP))
    }

    @Test
    fun eachToolRowPicksTheRealTool() {
        assertEquals(ToolId.SELECT, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_SELECT))
        assertEquals(ToolId.DIRECT_SELECT, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_DIRECT_SELECT))
        assertEquals(ToolId.PEN, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_PEN))
        assertEquals(ToolId.CURVATURE_PEN, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_CURVATURE_PEN))
        assertEquals(ToolId.TEXT, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_TEXT))
        assertEquals(ToolId.EYEDROPPER, CanvasToolPopModel.toolForRow(CanvasToolPopModel.ROW_PICKER))
        assertNull(CanvasToolPopModel.toolForRow("unknown"))
    }

    @Test
    fun eachToolMapsToItsCheckedRow() {
        assertEquals(CanvasToolPopModel.ROW_SELECT, CanvasToolPopModel.activeToolRow(ToolId.SELECT))
        assertEquals(CanvasToolPopModel.ROW_DIRECT_SELECT, CanvasToolPopModel.activeToolRow(ToolId.DIRECT_SELECT))
        assertEquals(CanvasToolPopModel.ROW_PEN, CanvasToolPopModel.activeToolRow(ToolId.PEN))
        assertEquals(CanvasToolPopModel.ROW_CURVATURE_PEN, CanvasToolPopModel.activeToolRow(ToolId.CURVATURE_PEN))
        assertEquals(CanvasToolPopModel.ROW_TEXT, CanvasToolPopModel.activeToolRow(ToolId.TEXT))
        assertEquals(CanvasToolPopModel.ROW_PICKER, CanvasToolPopModel.activeToolRow(ToolId.EYEDROPPER))
    }

    @Test
    fun drawingToolsHaveNoCheckedToolRow() {
        // Shape tools are not in the six-row quick pop-up; the Tools pill names them.
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.RECT))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.ELLIPSE))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.LINE))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.POLYGON))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.STAR))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.BLOB))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.CARD))
        assertNull(CanvasToolPopModel.activeToolRow(ToolId.HAND))
    }

    @Test
    fun toolRowRoundTripIsStable() {
        CanvasToolPopModel.toolRows().forEach { row ->
            val tool = CanvasToolPopModel.toolForRow(row.id)
            assertEquals(row.id, CanvasToolPopModel.activeToolRow(tool!!))
        }
    }

    @Test
    fun toolsPillShowsToolNameExceptSelectModes() {
        assertEquals("Tools", CanvasToolPopModel.toolsPillLabel(ToolId.SELECT))
        assertEquals("Tools", CanvasToolPopModel.toolsPillLabel(ToolId.DIRECT_SELECT))
        assertEquals("Pen", CanvasToolPopModel.toolsPillLabel(ToolId.PEN))
        assertEquals("Curvature Pen", CanvasToolPopModel.toolsPillLabel(ToolId.CURVATURE_PEN))
        assertEquals("Text", CanvasToolPopModel.toolsPillLabel(ToolId.TEXT))
        assertEquals("Eyedropper", CanvasToolPopModel.toolsPillLabel(ToolId.EYEDROPPER))
        assertEquals("Rectangle", CanvasToolPopModel.toolsPillLabel(ToolId.RECT))
        assertEquals("Star", CanvasToolPopModel.toolsPillLabel(ToolId.STAR))
    }

    @Test
    fun toolsPillIsHotOnlyForDrawingTools() {
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.PEN))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.CURVATURE_PEN))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.RECT))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.ELLIPSE))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.LINE))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.POLYGON))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.STAR))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.BLOB))
        assertTrue(CanvasToolPopModel.toolsPillHot(ToolId.CARD))
        assertFalse(CanvasToolPopModel.toolsPillHot(ToolId.SELECT))
        assertFalse(CanvasToolPopModel.toolsPillHot(ToolId.DIRECT_SELECT))
        assertFalse(CanvasToolPopModel.toolsPillHot(ToolId.TEXT))
        assertFalse(CanvasToolPopModel.toolsPillHot(ToolId.EYEDROPPER))
        assertFalse(CanvasToolPopModel.toolsPillHot(ToolId.HAND))
    }

    /* --------------------------------------------- selection lead label */

    @Test
    fun leadLabel_emptySelectionIsNull() {
        assertNull(selectionLeadLabel(emptyList()))
    }

    @Test
    fun leadLabel_singleLayerNamesItsType() {
        assertEquals("TEXT", selectionLeadLabel(listOf(node("t", NodeType.TEXT))))
        assertEquals("CARD", selectionLeadLabel(listOf(node("c", NodeType.CARD))))
        assertEquals("CARD", selectionLeadLabel(listOf(node("c", NodeType.COMPONENT))))
        assertEquals("IMAGE", selectionLeadLabel(listOf(node("i", NodeType.IMAGE))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("r", NodeType.RECT))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("e", NodeType.ELLIPSE))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("l", NodeType.LINE))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("p", NodeType.POLYGON))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("s", NodeType.STAR))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("b", NodeType.BLOB))))
        assertEquals("PATH", selectionLeadLabel(listOf(node("v", NodeType.PATH))))
    }

    @Test
    fun leadLabel_multiSelectionCountsLayers() {
        assertEquals("2 LAYERS", selectionLeadLabel(listOf(node("a", NodeType.RECT), node("b", NodeType.TEXT))))
        assertEquals("3 LAYERS", selectionLeadLabel(listOf(node("a", NodeType.RECT), node("b", NodeType.TEXT), node("c", NodeType.CARD))))
    }

    /* ------------------------------------------------- bottom state */

    @Test
    fun bottomState_picksPlaceholderHintOrSelectionBar() {
        assertEquals(CanvasBottomState.EMPTY_BOARD, canvasBottomState(layerCount = 0, selectedCount = 0))
        assertEquals(CanvasBottomState.EMPTY_BOARD, canvasBottomState(layerCount = 0, selectedCount = 1))
        assertEquals(CanvasBottomState.NO_SELECTION, canvasBottomState(layerCount = 4, selectedCount = 0))
        assertEquals(CanvasBottomState.SELECTION, canvasBottomState(layerCount = 4, selectedCount = 1))
        assertEquals(CanvasBottomState.SELECTION, canvasBottomState(layerCount = 4, selectedCount = 3))
    }
}
