package com.example.inkstudio.engine

import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.model.SceneNode
import kotlin.math.roundToInt

/**
 * A real, static HTML/CSS export of one native component block.
 *
 * The web exporter captures the live React DOM. Native has no DOM, so this
 * exporter writes the same kind of hand-off file from the block's real
 * [BlockStyle] and Catalogue record: semantic markup plus a standalone CSS
 * card. It is deliberately not a React component export.
 */
data class BlockHtmlFiles(
    val base: String,
    val title: String,
    val html: String,
    val css: String
)

object BlockHtmlExporter {

    fun build(node: SceneNode, item: CatalogueItem?): BlockHtmlFiles {
        val style = node.blockStyle ?: defaultStyle(node)
        val title = style.title.ifBlank { node.name.ifBlank { item?.name ?: "Motion Lab block" } }
        val body = style.body.ifBlank { item?.description.orEmpty() }
        val base = "ml-" + slug(title)
        val brand = item?.brand?.name?.replaceFirstChar { it.uppercase() } ?: "Native"
        val category = item?.category.orEmpty().ifBlank { "block" }

        val css = buildCss(node, style)
        val markup = buildMarkup(
            node = node,
            item = item,
            style = style,
            title = title,
            body = body,
            brand = brand,
            category = category
        )
        val html = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${escapeHtml(title)}</title>
<style>
$css</style>
</head>
<body>
$markup
</body>
</html>
"""
        return BlockHtmlFiles(base = base, title = title, html = html, css = css)
    }

    private fun buildMarkup(
        node: SceneNode,
        item: CatalogueItem?,
        style: BlockStyle,
        title: String,
        body: String,
        brand: String,
        category: String
    ): String {
        val itemId = item?.id ?: node.blockItemId.orEmpty()
        val bodyMarkup = if (body.isBlank()) "" else
            "\n  <p class=\"ml-body\">${escapeHtml(body)}</p>"
        return """<main class="ml-block" data-export="1" data-block="${escapeHtml(node.id)}" data-item="${escapeHtml(itemId)}">
  <div class="ml-kicker">${escapeHtml(brand)} · ${escapeHtml(category)}</div>
  <h1 class="ml-title">${escapeHtml(title)}</h1>$bodyMarkup
  <span class="ml-cta">Open block</span>
</main>"""
    }

    private fun buildCss(node: SceneNode, style: BlockStyle): String {
        val bg = safeHex(style.bgHex, "#18181B")
        val surface = safeHex(style.surfaceHex, "#27272A")
        val ink = safeHex(style.inkHex, "#FAFAFA")
        val accent = safeHex(style.accentHex, "#EB631B")
        val width = node.width.roundToInt().coerceAtLeast(220).coerceAtMost(720)
        val size = style.size.coerceIn(8, 96)
        val weight = style.weight.coerceIn(100, 900)
        val radius = style.radius.coerceIn(0, 48)
        val border = style.border.coerceIn(0, 8)
        val tracking = style.tracking.coerceIn(-20, 40) / 100f
        val shadow = when (style.shadow) {
            BlockShadow.NONE -> "none"
            BlockShadow.SOFT -> "0 10px 30px -18px rgba(0, 0, 0, 0.45)"
            BlockShadow.LIFT -> "0 22px 60px -24px rgba(0, 0, 0, 0.55)"
        }
        val font = when (style.font) {
            BlockFont.SANS -> "ui-sans-serif, system-ui, -apple-system, \"Segoe UI\", sans-serif"
            BlockFont.SERIF -> "ui-serif, Georgia, \"Times New Roman\", serif"
            BlockFont.MONO -> "ui-monospace, \"SFMono-Regular\", Menlo, Consolas, monospace"
        }
        // The values above are all validated or clamped before they reach CSS.
        return """/* Motion Lab static block export. The same CSS is embedded in the HTML. */
:root {
  --ml-bg: $bg;
  --ml-surface: $surface;
  --ml-ink: $ink;
  --ml-accent: $accent;
  --ml-size: ${size}px;
  --ml-radius: ${radius}px;
  --ml-space: 20px;
}
html, body { margin: 0; padding: 0; }
body {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 32px;
  background: #F7F7F8;
  color: var(--ml-ink);
  font-family: $font;
  -webkit-font-smoothing: antialiased;
}
.ml-block {
  width: min(100%, ${width}px);
  box-sizing: border-box;
  padding: 28px 24px;
  background: var(--ml-bg);
  color: var(--ml-ink);
  font-family: $font;
  border: ${border}px solid var(--ml-surface);
  border-radius: var(--ml-radius);
  box-shadow: $shadow;
}
.ml-kicker {
  color: var(--ml-accent);
  font-family: ui-monospace, "SFMono-Regular", Menlo, Consolas, monospace;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}
.ml-title {
  margin: 14px 0 0;
  color: var(--ml-ink);
  font-size: ${size}px;
  font-weight: $weight;
  line-height: 1.06;
  letter-spacing: ${tracking}em;
}
.ml-body {
  margin: 12px 0 0;
  color: var(--ml-ink);
  opacity: 0.76;
  font-size: 14px;
  line-height: 1.5;
}
.ml-cta {
  display: inline-block;
  margin-top: 20px;
  padding: 10px 14px;
  color: var(--ml-bg);
  background: var(--ml-accent);
  border: 1px solid var(--ml-surface);
  border-radius: calc(var(--ml-radius) * 0.75);
  font-size: 12px;
  font-weight: 700;
}
"""
    }

    private fun defaultStyle(node: SceneNode): BlockStyle = BlockStyle(
        title = node.name.ifBlank { "Motion Lab block" },
        body = node.text.orEmpty(),
        bgHex = "#18181B",
        surfaceHex = "#27272A",
        inkHex = "#FAFAFA",
        accentHex = "#EB631B"
    )

    private fun safeHex(value: String, fallback: String): String =
        if (Regex("^#[0-9a-fA-F]{3,8}$").matches(value.trim())) value.trim() else fallback

    private fun slug(value: String): String {
        val safe = value.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(48)
            .trim('-')
        return safe.ifBlank { "block" }
    }

    private fun escapeHtml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
