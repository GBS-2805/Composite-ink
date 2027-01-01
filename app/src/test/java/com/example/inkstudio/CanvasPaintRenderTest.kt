package com.example.inkstudio

import android.app.Application
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.engine.ScenePngExporter
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CanvasPaintRenderTest {

    @Test
    fun smallSceneRendersTheSameWithCachedAndFreshPaint() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val measurer = TextMeasurer(createFontFamilyResolver(app), Density(1f), LayoutDirection.Ltr, cacheSize = 0)
        val board = Artboard(id = "b", name = "B", x = 0f, y = 0f, width = 160f, height = 160f, backgroundHex = "#FFFFFF")
        val nodes = listOf(
            SceneNode(
                id = "rect",
                name = "Box",
                type = NodeType.RECT,
                x = 10f, y = 10f, width = 60f, height = 40f,
                fill = FillValue("#EB631B"),
                cornerRadius = 6f
            ),
            SceneNode(
                id = "oval",
                name = "Oval",
                type = NodeType.ELLIPSE,
                x = 80f, y = 10f, width = 50f, height = 50f,
                fill = FillValue("#2563EB"),
                strokeHex = "#111214",
                strokeWidth = 2f
            ),
            SceneNode(
                id = "path",
                name = "Diamond",
                type = NodeType.PATH,
                x = 10f, y = 80f, width = 60f, height = 60f,
                fill = FillValue("#10B981")
            ),
            SceneNode(
                id = "text",
                name = "Label",
                type = NodeType.TEXT,
                x = 80f, y = 80f, width = 70f, height = 30f,
                fill = FillValue("#18181B"),
                text = "Hi",
                fontSize = 18f
            )
        )

        CanvasRenderer.clearPaintCache()
        val first = ScenePngExporter.render(board, nodes, 1, true, 0L, measurer, emptyMap())
        val warm = ScenePngExporter.render(board, nodes, 1, true, 0L, measurer, emptyMap())
        assertTrue("warm frame equals first frame", first.bytes.contentEquals(warm.bytes))

        val rectStats = CanvasRenderer.paintCacheStats("rect")
        assertNotNull(rectStats)
        assertEquals(1, rectStats!!.pathBuilds)
        assertEquals(1, rectStats.brushBuilds)
        assertEquals(1, rectStats.transformBuilds)
        assertEquals(1, rectStats.clipBuilds)

        val changed = nodes.map { if (it.id == "rect") it.copy(fill = FillValue("#9333EA")) else it }
        val afterChange = ScenePngExporter.render(board, changed, 1, true, 0L, measurer, emptyMap())
        val changedStats = CanvasRenderer.paintCacheStats("rect")
        assertNotNull(changedStats)
        assertEquals(1, changedStats!!.pathBuilds)
        assertEquals(2, changedStats.brushBuilds)
        assertEquals(1, changedStats.transformBuilds)

        CanvasRenderer.clearPaintCache()
        val fresh = ScenePngExporter.render(board, changed, 1, true, 0L, measurer, emptyMap())
        assertTrue("after-change frame equals a fresh render", afterChange.bytes.contentEquals(fresh.bytes))
    }

    @Test
    fun closedShapeDrawnWhenFillTurnsOnAfterBothStylesWereOff() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val measurer = TextMeasurer(createFontFamilyResolver(app), Density(1f), LayoutDirection.Ltr, cacheSize = 0)
        val board = Artboard(id = "b", name = "B", x = 0f, y = 0f, width = 120f, height = 120f, backgroundHex = "#FFFFFF")
        val hidden = SceneNode(
            id = "closed",
            name = "Closed",
            type = NodeType.PATH,
            x = 20f, y = 20f, width = 60f, height = 60f,
            fill = FillValue("transparent"),
            strokeHex = "transparent",
            strokeWidth = 0f,
            closed = true
        )
        val nodes = listOf(hidden)
        CanvasRenderer.clearPaintCache()
        val invisible = ScenePngExporter.render(board, nodes, 1, true, 0L, measurer, emptyMap())

        val shown = hidden.copy(fill = FillValue("#EB631B"))
        val after = ScenePngExporter.render(board, listOf(shown), 1, true, 0L, measurer, emptyMap())
        assertTrue("turning the fill on changes the picture", !after.bytes.contentEquals(invisible.bytes))
        CanvasRenderer.clearPaintCache()
        val fresh = ScenePngExporter.render(board, listOf(shown), 1, true, 0L, measurer, emptyMap())
        assertTrue("after-fill frame equals a fresh render", after.bytes.contentEquals(fresh.bytes))
    }
}
