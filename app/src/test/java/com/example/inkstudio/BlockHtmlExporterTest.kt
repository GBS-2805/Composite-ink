package com.example.inkstudio

import com.example.inkstudio.engine.BlockHtmlExporter
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockHtmlExporterTest {

    private val style = BlockStyle(
        title = "Weekly report",
        body = "Your highlights, summarised every Monday.",
        bgHex = "#18181B",
        surfaceHex = "#27272A",
        inkHex = "#FAFAFA",
        accentHex = "#EB631B",
        font = BlockFont.SERIF,
        size = 28,
        weight = 700,
        tracking = -2,
        radius = 18,
        border = 2,
        shadow = BlockShadow.LIFT
    )

    private fun node() = SceneNode(
        id = "node-1",
        name = "Weekly report",
        type = NodeType.COMPONENT,
        x = 0f,
        y = 0f,
        width = 320f,
        height = 196f,
        blockItemId = "bencho-weekly",
        blockStyle = style
    )

    private fun item() = CatalogueItem(
        id = "bencho-weekly",
        brand = BrandId.bencho,
        name = "Weekly report",
        kind = "block",
        category = "Data",
        description = "A compact report card.",
        install = ""
    )

    @Test
    fun htmlIsStandaloneAndUsesTheRealStyleValues() {
        val files = BlockHtmlExporter.build(node(), item())

        assertTrue(files.html.startsWith("<!doctype html>"))
        assertTrue(files.html.contains("data-export=\"1\""))
        assertTrue(files.html.contains("data-block=\"node-1\""))
        assertTrue(files.html.contains("Weekly report"))
        assertTrue(files.html.contains("Your highlights, summarised every Monday."))
        assertTrue(files.html.contains("<style>\n${files.css}</style>"))
        assertTrue(files.html.contains("width: min(100%, 320px)"))
        assertTrue(files.css.contains("--ml-bg: #18181B"))
        assertTrue(files.css.contains("--ml-surface: #27272A"))
        assertTrue(files.css.contains("--ml-ink: #FAFAFA"))
        assertTrue(files.css.contains("--ml-accent: #EB631B"))
        assertTrue(files.css.contains("font-size: 28px"))
        assertTrue(files.css.contains("font-weight: 700"))
        assertTrue(files.css.contains("border-radius: var(--ml-radius)"))
        assertTrue(files.css.contains("border: 2px solid var(--ml-surface)"))
        assertTrue(files.css.contains("ui-serif"))
    }

    @Test
    fun titleAndBodyAreEscapedInMarkupAndDocumentTitle() {
        val unsafe = style.copy(title = "<Hello & goodbye>", body = "A <b>bold</b> & risky body")
        val files = BlockHtmlExporter.build(node().copy(blockStyle = unsafe), item())

        assertTrue(files.html.contains("&lt;Hello &amp; goodbye&gt;"))
        assertTrue(files.html.contains("A &lt;b&gt;bold&lt;/b&gt; &amp; risky body"))
        assertFalse(files.html.contains("<b>bold</b>"))
        assertFalse(files.html.contains("<Hello"))
    }

    @Test
    fun baseIsASafeSlug() {
        val files = BlockHtmlExporter.build(
            node().copy(name = "My Block!! / 2026", blockStyle = style.copy(title = "My Block!! / 2026")),
            item()
        )

        assertEquals("ml-my-block-2026", files.base)
        assertTrue(files.base.matches(Regex("^ml-[a-z0-9-]+$")))
    }

    @Test
    fun missingOrInvalidStyleFallsBackWithoutBreakingCss() {
        val files = BlockHtmlExporter.build(
            node().copy(blockStyle = style.copy(bgHex = "not-a-color", accentHex = "javascript:alert(1)")),
            null
        )

        assertTrue(files.css.contains("--ml-bg: #18181B"))
        assertTrue(files.css.contains("--ml-accent: #EB631B"))
        assertFalse(files.css.contains("javascript:"))
        assertTrue(files.html.contains("data-item=\"bencho-weekly\""))
    }
}
