package com.example.inkstudio

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.BlockFitClass
import com.example.inkstudio.data.BlockFitClasses
import com.example.inkstudio.engine.HtmlBlockBounds
import com.example.inkstudio.engine.HtmlBlockDropZone
import com.example.inkstudio.engine.HtmlBlockRules
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockContentBox
import com.example.inkstudio.model.CanvasViewport
import com.example.inkstudio.model.HtmlBlockRecord
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasPoint
import com.example.inkstudio.ui.canvas.LiveBlockChrome
import com.example.inkstudio.ui.canvas.canvasWorldToScreen
import com.example.inkstudio.ui.canvas.liveBlockChromeHit
import com.example.inkstudio.ui.canvas.liveBlockTouchFraction
import com.example.inkstudio.viewmodel.StudioViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/** Block touch plan: fit classes, whole-rect live touch, chrome hit, drop and fit geometry. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BlockTouchTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val board = Artboard(id = "ab", name = "Main", x = 0f, y = 0f, width = 400f, height = 600f)
    private val viewport = CanvasViewport(panX = 0f, panY = 0f, zoom = 1f)
    private val cw = 800f
    private val ch = 1200f

    private fun liveNode() = SceneNode(
        id = "n1", name = "Btn", type = NodeType.COMPONENT,
        x = 40f, y = 100f, width = 200f, height = 120f, htmlBlockId = "rec1"
    )

    private fun screen(wx: Float, wy: Float): Pair<Float, Float> {
        val p = canvasWorldToScreen(CanvasPoint(wx, wy), viewport, board, cw, ch)
        return p.x to p.y
    }

    @Test
    fun fitClassUsesCuratedOverrideThenRule() {
        val compact = HtmlBlockRecord("a", "beui", "button", "Button", "micro", "", fit = "compact")
        val layout = HtmlBlockRecord("b", "beui", "shader-bg", "Shader BG", "micro", "", fit = "layout")
        val rule = HtmlBlockRecord("c", "beui", "button-x", "Button X", "micro", "")
        val unknown = HtmlBlockRecord("d", "other", "thing", "Thing", "other", "")
        assertEquals(BlockFitClass.COMPACT, BlockFitClasses.classFor(compact))
        assertEquals(BlockFitClass.LAYOUT, BlockFitClasses.classFor(layout))
        assertEquals(BlockFitClass.COMPACT, BlockFitClasses.classFor(rule))
        assertEquals(BlockFitClass.LAYOUT, BlockFitClasses.classFor(unknown))
        // Runtime safety net.
        assertEquals(BlockFitClass.COMPACT, BlockFitClasses.runtimeAdjust(BlockFitClass.LAYOUT, BlockContentBox(0f, 0f, 180f, 60f)))
        assertEquals(BlockFitClass.LAYOUT, BlockFitClasses.runtimeAdjust(BlockFitClass.COMPACT, BlockContentBox(0f, 0f, 520f, 90f)))
    }

    @Test
    fun liveTouchCoversTheWholeBlockRectangle() {
        val n = liveNode()
        // Near the top-left corner (inside the old border guard) still hits.
        val corner = screen(41f, 101f)
        assertNotNull(liveBlockTouchFraction(n, corner.first, corner.second, viewport, board, cw, ch))
        // Centre is 0.5, 0.5.
        val centre = screen(140f, 160f)
        val frac = liveBlockTouchFraction(n, centre.first, centre.second, viewport, board, cw, ch)
        assertNotNull(frac)
        assertEquals(0.5f, frac!!.first, 0.02f)
        assertEquals(0.5f, frac.second, 0.02f)
        // Outside the body is null.
        val out = screen(30f, 160f)
        assertNull(liveBlockTouchFraction(n, out.first, out.second, viewport, board, cw, ch))
    }

    @Test
    fun chromeHitSeparatesCornerGripBandAndBody() {
        val n = liveNode()
        fun chrome(wx: Float, wy: Float): LiveBlockChrome {
            val s = screen(wx, wy)
            return liveBlockChromeHit(n, s.first, s.second, viewport, board, cw, ch)
        }
        assertEquals(LiveBlockChrome.RESIZE, chrome(40f, 100f))
        assertEquals(LiveBlockChrome.RESIZE, chrome(240f, 220f))
        assertEquals(LiveBlockChrome.ROTATE, chrome(140f, 76f))
        assertEquals(LiveBlockChrome.MOVE_GRIP, chrome(140f, 38f))
        assertEquals(LiveBlockChrome.MOVE_BAND, chrome(30f, 160f))
        assertEquals(LiveBlockChrome.NONE, chrome(140f, 160f))
    }

    @Test
    fun hiddenMoveGripDoesNotTakeTouchesWhileNudgePadIsOpen() {
        val n = liveNode()
        // With the nudge pad open the grip pill is hidden; its spot must not start a grip move.
        val grip = screen(140f, 38f)
        assertEquals(
            LiveBlockChrome.NONE,
            liveBlockChromeHit(n, grip.first, grip.second, viewport, board, cw, ch, gripEnabled = false)
        )
        // The rest of the live block chrome still responds.
        val band = screen(30f, 160f)
        assertEquals(
            LiveBlockChrome.MOVE_BAND,
            liveBlockChromeHit(n, band.first, band.second, viewport, board, cw, ch, gripEnabled = false)
        )
        val corner = screen(40f, 100f)
        assertEquals(
            LiveBlockChrome.RESIZE,
            liveBlockChromeHit(n, corner.first, corner.second, viewport, board, cw, ch, gripEnabled = false)
        )
    }

    @Test
    fun defaultDropGeometryIsUnchangedWithoutArtboard() {
        val node = HtmlBlockRules.buildHtmlBlockNode(
            "rec", "Block", "ab", HtmlBlockDropZone(140f, 160f, HtmlBlockBounds(0f, 0f, 400f, 600f)),
            emptyList()
        )
        assertEquals(HtmlBlockRules.DEFAULT_X, node.x, 0.001f)
        assertEquals(HtmlBlockRules.DEFAULT_Y, node.y, 0.001f)
        assertEquals(HtmlBlockRules.DEFAULT_WIDTH, node.width, 0.001f)
        assertEquals(HtmlBlockRules.DEFAULT_HEIGHT, node.height, 0.001f)
    }

    @Test
    fun layoutDropFillsTheBoardAndCompactDropIsCentred() {
        val wide = Artboard(id = "w", name = "Wide", x = 20f, y = 0f, width = 600f, height = 800f)
        val zone = HtmlBlockDropZone(320f, 300f, HtmlBlockBounds(20f, 0f, 620f, 800f))
        val layout = HtmlBlockRules.buildHtmlBlockNode("a", "Hero", "w", zone, emptyList(), artboard = wide, fitClass = BlockFitClass.LAYOUT)
        assertEquals(wide.x, layout.x, 0.001f)
        assertEquals(wide.width, layout.width, 0.001f)
        val compact = HtmlBlockRules.buildHtmlBlockNode("b", "Button", "w", zone, emptyList(), artboard = wide, fitClass = BlockFitClass.COMPACT)
        assertEquals(wide.x + (wide.width - compact.width) / 2f, compact.x, 0.001f)
        assertTrue(compact.width < wide.width)
    }

    private fun loadedVm(): StudioViewModel {
        val vm = StudioViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (vm.uiState.value.boards.isNotEmpty() && vm.uiState.value.htmlBlocks.isNotEmpty()) return vm
            Thread.sleep(50)
        }
        throw AssertionError("ViewModel state did not load in time")
    }

    @Test
    fun compactBlockSettlesAtNaturalSizeAndFitActionsWork() {
        val vm = loadedVm()
        val s0 = vm.uiState.value
        val compactRec = s0.htmlBlocks.firstOrNull { it.fit == "compact" }
            ?: throw AssertionError("No compact record in catalogue")
        val layoutRec = s0.htmlBlocks.firstOrNull { it.fit == "layout" }
            ?: throw AssertionError("No layout record in catalogue")

        vm.dropHtmlBlock(layoutRec)
        val layoutNode = vm.uiState.value.nodes.last()
        assertEquals(s0.artboard.width, layoutNode.width, 0.001f)
        assertEquals(s0.artboard.x, layoutNode.x, 0.001f)

        vm.dropHtmlBlock(compactRec)
        val n0 = vm.uiState.value.nodes.last()
        assertTrue(n0.id in vm.uiState.value.pendingNaturalFit)
        vm.updateBlockEngineState(n0.id, 120f, emptyList(), emptyMap(), BlockContentBox(x = 120f, y = 40f, w = 180f, h = 90f))
        val s1 = vm.uiState.value
        val settled = s1.nodes.first { it.id == n0.id }
        assertEquals(180f, settled.width, 0.001f)
        assertEquals(90f, settled.height, 0.001f)
        assertEquals(s1.artboard.x + (s1.artboard.width - 180f) / 2f, settled.x, 0.001f)
        assertTrue(n0.id !in s1.pendingNaturalFit)

        vm.setBlockWidth(n0.id, 360f)
        val wide = vm.uiState.value.nodes.first { it.id == n0.id }
        assertEquals(360f, wide.width, 0.001f)
        assertEquals(180f, wide.height, 0.001f)

        vm.fitBlockToBoard(n0.id, fill = false)
        val fit = vm.uiState.value.nodes.first { it.id == n0.id }
        assertEquals(180f, fit.width, 0.01f)
        assertEquals(s1.artboard.x + (s1.artboard.width - 180f) / 2f, fit.x, 0.01f)

        vm.fitBlockToBoard(n0.id, fill = true)
        val filled = vm.uiState.value.nodes.first { it.id == n0.id }
        assertEquals(s1.artboard.width, filled.width, 0.01f)
        assertEquals(s1.artboard.x, filled.x, 0.01f)
    }
}
