package com.example.inkstudio

import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.SvgImport
import com.example.inkstudio.engine.FigmaBridge
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FigmaBridgeSvgImportTest {

    private fun assertFiniteAndBounded(nodes: List<SceneNode>) {
        assertTrue("expected nodes", nodes.isNotEmpty())
        for (n in nodes) {
            assertTrue("non-finite x", n.x.isFinite())
            assertTrue("non-finite y", n.y.isFinite())
            assertTrue("bad width", n.width > 0f && n.width < 20_000f)
            assertTrue("bad height", n.height > 0f && n.height < 20_000f)
        }
    }

    @Test
    fun keepsRawSourcePropertiesForImportedObjects() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <rect id="hero" x="10" y="12" width="30" height="20" rx="3" fill="#ff0000" data-part="cover"/>
              <path id="line" d="M0 0 L10 10" stroke="#000"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertEquals(2, nodes.size)
        val rect = nodes.first { it.name == "hero" }
        assertEquals("rect", rect.sourceProps["tag"])
        assertEquals("hero", rect.sourceProps["id"])
        assertEquals("#ff0000", rect.sourceProps["fill"])
        assertEquals("3", rect.sourceProps["rx"])
        assertEquals("cover", rect.sourceProps["data-part"])
        val path = nodes.first { it.name == "line" }
        assertEquals("path", path.sourceProps["tag"])
        assertEquals("M0 0 L10 10", path.sourceProps["d"])

        // Raw properties are saved with the project and load again.
        val snapshot = ProjectSnapshot(
            nodes = nodes,
            artboards = listOf(Artboard("ab-1", "Board")),
            activeArtboardId = "ab-1",
            tokens = DesignTokens("Ink", "#EB631B", "#2563EB", "#F4EFE6", "#18181B", "#71717A", 12f, 8f)
        )
        val decoded = ProjectStore.decode(ProjectStore.encode(snapshot))
        assertNotNull(decoded)
        val savedRect = decoded!!.nodes.first { it.name == "hero" }
        assertEquals(rect.sourceProps, savedRect.sourceProps)
    }

    @Test
    fun importsNestedTransformsAndGroups() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <g transform="translate(10,10) rotate(45 50 50)">
                <rect x="0" y="0" width="20" height="20" fill="#ff0000" rx="3"/>
                <circle cx="50" cy="50" r="10" fill="#00ff00"/>
                <path d="M0 0 L10 0 L10 10 Z" fill="#0000ff"/>
              </g>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(3, nodes.size)
        // All three shapes sit under a rotated group, so each becomes a path in rotated space.
        assertTrue(nodes.all { it.type == NodeType.PATH })
        // The rotated group's children must not sit at the raw (0,0) origin only.
        assertTrue(nodes.any { it.x > 10f || it.y > 10f })
    }

    @Test
    fun importsFullPathCommandSet() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" width="200" height="200">
              <path d="M 10 10 C 20 20 30 30 40 40 S 50 50 60 60 Q 70 70 80 80 T 90 90 A 5 5 0 0 1 95 95 Z" fill="#111"/>
              <path d="m10 10 l20 0 l0 20 z M 50 50 c 10 0 10 10 0 10 s -10 -10 0 -10 q 5 5 10 0 t 10 0 a 8 8 0 0 1 10 10" fill="#333" stroke="#000" stroke-width="2"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        // One node per <path>; the second path keeps both subpaths as contours on its node.
        assertEquals(2, nodes.size)
        for (n in nodes) {
            assertEquals(NodeType.PATH, n.type)
            assertTrue("path needs anchors", (n.anchors?.size ?: 0) >= 2)
        }
        assertTrue("smooth anchors expected", nodes.any { n -> n.anchors!!.any { it.mode == AnchorMode.SMOOTH } })
    }

    @Test
    fun keepsSeparateSubpathsAsSeparateContours() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <path d="M 0 0 L 10 0 L 10 10 Z M 80 80 L 90 80 L 90 90 Z" fill="#000"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(1, nodes.size)
        val n = nodes[0]
        // Two separate closed contours on one node: no line joins (0,0) to (80,80).
        assertEquals(3, n.anchors!!.size)
        assertEquals(1, n.extraContours!!.size)
        assertEquals(3, n.extraContours!![0].size)
        assertEquals(0f, n.x, 0.01f)
        assertEquals(0f, n.y, 0.01f)
        assertEquals(90f, n.width, 0.01f)
        assertEquals(90f, n.height, 0.01f)
        assertEquals(80f, n.extraContours!![0][0].x, 0.01f)
        assertEquals(80f, n.extraContours!![0][0].y, 0.01f)
    }

    @Test
    fun keepsHolesInCompoundPaths() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <path fill-rule="evenodd" d="M 0 0 H 100 V 100 H 0 Z M 25 25 H 75 V 75 H 25 Z" fill="#000"/>
              <path d="M 0 0 H 10 V 10 H 0 Z M 2 2 V 8 H 8 V 2 Z" fill="#f00"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(2, nodes.size)
        // Even-odd donut: outer square as the main contour, inner square kept as a hole contour.
        val donut = nodes[0]
        assertEquals(100f, donut.width, 0.01f)
        assertEquals(100f, donut.height, 0.01f)
        assertEquals(4, donut.anchors!!.size)
        assertEquals(1, donut.extraContours!!.size)
        assertEquals(4, donut.extraContours!![0].size)
        assertTrue(donut.closed)
        assertTrue(donut.evenOddFill)
        assertEquals(25f, donut.extraContours!![0].minOf { it.x }, 0.01f)
        assertEquals(25f, donut.extraContours!![0].minOf { it.y }, 0.01f)
        // Non-zero donut (default rule): the reversed inner contour still cuts the hole by winding.
        val winding = nodes[1]
        assertEquals(1, winding.extraContours!!.size)
        assertTrue(winding.closed)
        assertFalse(winding.evenOddFill)
        assertEquals(4, winding.anchors!!.size)
        assertEquals(4, winding.extraContours!![0].size)
    }

    @Test
    fun handlesViewBoxWithNonZeroOrigin() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="100 200 50 50">
              <rect x="100" y="200" width="50" height="50" fill="#abc"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(1, nodes.size)
        // No width/height: viewport equals the viewBox, so only the offset is applied.
        assertEquals(0f, nodes[0].x, 0.01f)
        assertEquals(0f, nodes[0].y, 0.01f)
        assertEquals(50f, nodes[0].width, 0.01f)
        assertEquals(50f, nodes[0].height, 0.01f)
    }

    @Test
    fun scalesViewBoxToViewport() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="200" height="200">
              <rect x="10" y="20" width="30" height="40" fill="#abc"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(1, nodes.size)
        // ViewBox 100 -> viewport 200: everything doubles.
        assertEquals(20f, nodes[0].x, 0.01f)
        assertEquals(40f, nodes[0].y, 0.01f)
        assertEquals(60f, nodes[0].width, 0.01f)
        assertEquals(80f, nodes[0].height, 0.01f)
    }

    @Test
    fun resolvesUseAndSymbolReferences() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" viewBox="0 0 100 100">
              <defs>
                <symbol id="sym" viewBox="0 0 10 10">
                  <rect x="0" y="0" width="10" height="10" fill="inherit"/>
                </symbol>
                <g id="grp"><circle cx="5" cy="5" r="5" fill="#00ff00"/></g>
              </defs>
              <use href="#sym" x="30" y="40" fill="#ff0000"/>
              <use xlink:href="#grp" x="60" y="10"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(2, nodes.size)
        val rect = nodes.first { it.type == NodeType.RECT }
        assertTrue(rect.x in 29f..31f)
        assertTrue(rect.y in 39f..41f)
        assertEquals("#ff0000", rect.fill.solidHex)
        val circle = nodes.first { it.type == NodeType.ELLIPSE }
        assertTrue(circle.x in 59f..61f)
        assertTrue(circle.y in 9f..11f)
        assertEquals("#00ff00", circle.fill.solidHex)
    }

    @Test
    fun resolvesStylesClassesAndGradients() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <defs>
                <linearGradient id="g1"><stop offset="0" stop-color="#123456"/></linearGradient>
                <style>.red { fill: #ff0000; }</style>
              </defs>
              <rect x="0" y="0" width="10" height="10" class="red"/>
              <rect x="20" y="0" width="10" height="10" fill="url(#g1)"/>
              <g fill="#00ff00"><rect x="40" y="0" width="10" height="10"/></g>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertEquals(3, nodes.size)
        assertEquals("#ff0000", nodes[0].fill.solidHex)
        assertEquals("#123456", nodes[1].fill.solidHex)
        assertEquals("#00ff00", nodes[2].fill.solidHex)
    }

    @Test
    fun importedNodesCenterOnArtboard() {
        val svg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">
              <g transform="translate(20,30)">
                <rect x="0" y="0" width="40" height="20" fill="#abc"/>
                <rect x="40" y="20" width="40" height="20" fill="#def"/>
              </g>
            </svg>
        """.trimIndent()
        val created = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(created)
        val left = created.minOf { it.x }
        val top = created.minOf { it.y }
        val right = created.maxOf { it.x + it.width }
        val bottom = created.maxOf { it.y + it.height }
        val shift = SvgImport.centerShift(
            left = left, top = top, right = right, bottom = bottom,
            artboardX = 390f, artboardY = 0f, artboardWidth = 390f, artboardHeight = 700f
        )
        val centeredLeft = left + shift.dx
        val centeredRight = right + shift.dx
        val centeredTop = top + shift.dy
        val centeredBottom = bottom + shift.dy
        assertEquals(390f + 195f, (centeredLeft + centeredRight) / 2f, 0.01f)
        assertEquals(350f, (centeredTop + centeredBottom) / 2f, 0.01f)
    }

    @Test
    fun skipsDefsAndDoesNotCrashOnMalformedSvg() {
        val malformed = "<svg><rect x='0' y='0' width='10' height='10'"
        // Must not throw.
        FigmaBridge.importSvgString(malformed)
        val withDefs = """
            <svg xmlns="http://www.w3.org/2000/svg">
              <defs><rect x="0" y="0" width="10" height="10"/></defs>
              <rect x="5" y="5" width="10" height="10" fill="#abc"/>
            </svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(withDefs)
        assertEquals(1, nodes.size)
        assertFalse(nodes.isEmpty())
    }

    @Test
    fun rejectsCustomEntityDeclarationsInSvg() {
        val svg = """
            <!DOCTYPE svg [<!ENTITY xxe "file:///etc/hosts">]>
            <svg xmlns="http://www.w3.org/2000/svg"><text>&xxe;</text><rect width="10" height="10"/></svg>
        """.trimIndent()
        assertTrue("an SVG with custom entities is rejected", FigmaBridge.importSvgString(svg).isEmpty())
    }

    @Test
    fun acceptsLegacyDoctypeWithoutEntities() {
        val svg = """
            <!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN" "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd">
            <svg xmlns="http://www.w3.org/2000/svg"><rect x="0" y="0" width="10" height="10" fill="#abc"/></svg>
        """.trimIndent()
        val nodes = FigmaBridge.importSvgString(svg)
        assertEquals(1, nodes.size)
    }

    @Test
    fun importsRealHeavySvgFromInternet() {
        // Ghostscript Tiger SVG from Wikimedia Commons (240 paths, matrix transforms, groups).
        val stream = javaClass.getResourceAsStream("/svg/heavy-tiger.svg")
        assertNotNull("missing tiger fixture", stream)
        val svg = stream!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val nodes = FigmaBridge.importSvgString(svg)
        assertFiniteAndBounded(nodes)
        assertTrue("expected many nodes, got ${nodes.size}", nodes.size >= 100)
        for (n in nodes) {
            assertTrue("tiger node too big: ${n.width}x${n.height}", n.width < 5_000f && n.height < 5_000f)
            assertTrue("node type must be vector", n.type != NodeType.IMAGE)
        }
    }
}
