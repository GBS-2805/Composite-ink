package com.example.inkstudio.engine

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * True vector export for one artboard. Shapes stay as shapes, text stays as
 * <text> with its family and size, gradients become <linearGradient>, and
 * image bytes are embedded as data URIs.
 *
 * This is intentionally pure JVM so the geometry and colour round trip can be
 * checked without an emulator.
 */
object SvgExporter {

    data class SvgImage(val mimeType: String, val base64: String) {
        fun dataUri(): String = "data:$mimeType;base64,$base64"
    }

    data class Options(
        val includeBackground: Boolean = true,
        val timeMs: Long = 0L,
        val images: Map<String, SvgImage> = emptyMap()
    )

    fun build(artboard: Artboard, nodes: List<SceneNode>, options: Options = Options()): String {
        val defs = StringBuilder()
        val body = StringBuilder()

        nodes.forEachIndexed { index, node ->
            val owner = node.artboardId.ifBlank { artboard.id }
            if (owner != artboard.id || !node.visible) return@forEachIndexed
            val eval = MotionEngine.evaluateNodeAtTime(node, options.timeMs, index)
            body.append(renderNode(node, eval, options, defs, index))
        }

        val background = if (!options.includeBackground) {
            ""
        } else {
            val hex = artboard.backgroundHex
                .takeUnless { it.isBlank() || it.equals("transparent", true) }
                ?: "#FFFFFF"
            "<rect x=\"${num(artboard.x)}\" y=\"${num(artboard.y)}\" " +
                "width=\"${num(artboard.width)}\" height=\"${num(artboard.height)}\" " +
                "fill=\"${color(hex)}\"/>"
        }

        return buildString {
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" ")
            append("width=\"${num(artboard.width)}\" height=\"${num(artboard.height)}\" ")
            append("viewBox=\"${num(artboard.x)} ${num(artboard.y)} ${num(artboard.width)} ${num(artboard.height)}\">")
            append("<title>${escape(artboard.name)}</title>")
            if (defs.isNotEmpty()) append("<defs>$defs</defs>")
            append(background)
            append(body)
            append("</svg>")
        }
    }

    fun fileName(artboard: Artboard): String = "${slug(artboard.name)}-board.svg"

    fun pngFileName(artboard: Artboard, scale: Int): String =
        "${slug(artboard.name)}-${artboard.width.toInt()}x${artboard.height.toInt()}@${scale}x.png"

    fun slug(value: String): String {
        val out = value.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return out.ifBlank { "poster" }
    }

    private fun renderNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        options: Options,
        defs: StringBuilder,
        index: Int
    ): String {
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val transform = transform(node, eval)
        val opacity = eval.opacity.coerceIn(0f, 1f)
        val blend = if (node.blendMode.name == "NORMAL") {
            ""
        } else {
            " style=\"mix-blend-mode:${node.blendMode.name.lowercase(Locale.US)}\""
        }

        val content = StringBuilder()
        val gradientId = "grad-${index}-${safeId(node.id)}"
        val gradient = node.fill.gradient
        if (gradient != null) {
            defs.append(linearGradient(gradientId, w, h, gradient.angle, gradient.stops.map { it.offset to it.colorHex }))
        }
        val solid = parseColor(node.fill.solidHex)
        val fill = if (gradient != null) "url(#$gradientId)" else if (solid.a == 0) "none" else "#${rgb(solid)}"
        val fillOpacity = if (gradient == null && solid.a != 255) num(solid.a / 255f) else null
        val stroke = parseColor(node.strokeHex)
        val strokeAttr = if (stroke.a == 0 || node.strokeWidth <= 0f) "" else {
            " stroke=\"#${rgb(stroke)}\" stroke-width=\"${num(max(0.01f, node.strokeWidth))}\"" +
                (if (stroke.a != 255) " stroke-opacity=\"${num(stroke.a / 255f)}\"" else "")
        }

        when (node.type) {
            NodeType.RECT -> {
                content.append(
                    "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                        "rx=\"${num(node.cornerRadius)}\" fill=\"$fill\"" +
                        (if (fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                        "$strokeAttr/>"
                )
            }
            NodeType.ELLIPSE -> {
                content.append(
                    "<ellipse cx=\"${num(w / 2f)}\" cy=\"${num(h / 2f)}\" " +
                        "rx=\"${num(w / 2f)}\" ry=\"${num(h / 2f)}\" fill=\"$fill\"" +
                        (if (fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                        "$strokeAttr/>"
                )
            }
            NodeType.LINE -> {
                val line = if (stroke.a != 0) "#${rgb(stroke)}" else if (solid.a != 0) "#${rgb(solid)}" else "#EB631B"
                content.append(
                    "<line x1=\"0\" y1=\"${num(h / 2f)}\" x2=\"${num(w)}\" y2=\"${num(h / 2f)}\" " +
                        "stroke=\"$line\" stroke-width=\"${num(max(1.5f, node.strokeWidth))}\" stroke-linecap=\"round\"/>"
                )
            }
            NodeType.POLYGON, NodeType.STAR, NodeType.PATH, NodeType.BLOB -> {
                val (anchors, closed) = if (!eval.anchors.isNullOrEmpty()) {
                    eval.anchors to node.closed
                } else {
                    VectorMath.nodeToAnchors(node.copy(width = w, height = h))
                }
                val pathFill = if (closed) fill else "none"
                content.append(
                    "<path d=\"${pathData(anchors, closed, node.cornerRadius)}\" " +
                        "fill=\"$pathFill\"" +
                        (if (closed && fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                        "$strokeAttr/>"
                )
            }
            NodeType.TEXT -> {
                val txtColor = parseColor(node.textColorHex ?: node.fill.solidHex)
                val family = fontFamily(node.fontFamily)
                val weight = fontWeight(node.fontWeight)
                val size = node.fontSize.coerceIn(10f, 96f)
                content.append(
                    textTag(
                        text = node.text ?: node.name,
                        x = 0f,
                        top = 0f,
                        size = size,
                        color = txtColor,
                        weight = weight,
                        family = family
                    )
                )
            }
            NodeType.CARD -> {
                val cardBg = if (solid.a == 0) parseColor("#F4EFE6") else solid
                val onCard = if (luminance(cardBg) < 0.52f) parseColor("#F4EFE6") else parseColor("#141417")
                content.append(
                    "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                        "rx=\"${num(node.cornerRadius)}\" fill=\"#${rgb(cardBg)}\"" +
                        (if (cardBg.a != 255) " fill-opacity=\"${num(cardBg.a / 255f)}\"" else "") +
                        "$strokeAttr/>"
                )
                var cursorY = 14f
                node.cardEyebrow?.let { eyebrow ->
                    content.append(textTag(eyebrow, 14f, cursorY, 9f, parseColor("#EB631B"), 700, "monospace"))
                    cursorY += 16f
                }
                node.cardTitle?.let { title ->
                    content.append(textTag(title, 14f, cursorY, 15f, onCard, 700, "sans-serif"))
                    cursorY += 22f
                }
                node.cardSubtitle?.let { subtitle ->
                    content.append(textTag(subtitle.take(70), 14f, cursorY, 11f, onCard.copy(a = 184), 400, "sans-serif"))
                }
                node.cardAction?.let { action ->
                    content.append(textTag(action, 14f, max(cursorY, h - 24f), 11f, parseColor("#EB631B"), 600, "monospace"))
                }
            }
            NodeType.IMAGE -> {
                val image = options.images[node.id]
                if (image == null) {
                    content.append(
                        "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                            "rx=\"${num(node.cornerRadius)}\" fill=\"#27272A\"/>"
                    )
                } else {
                    val clipId = "clip-${safeId(node.id)}"
                    defs.append(
                        "<clipPath id=\"$clipId\"><rect x=\"0\" y=\"0\" width=\"${num(w)}\" " +
                            "height=\"${num(h)}\" rx=\"${num(node.cornerRadius)}\"/></clipPath>"
                    )
                    val fit = if (node.imageFit == "fit") "xMidYMid meet" else "xMidYMid slice"
                    content.append(
                        "<image x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                            "preserveAspectRatio=\"$fit\" clip-path=\"url(#$clipId)\" " +
                            "href=\"${image.dataUri()}\"/>"
                    )
                }
            }
            NodeType.COMPONENT -> {
                val style = node.blockStyle
                val bg = parseColor(style?.bgHex ?: node.fill.solidHex)
                val radius = style?.radius?.toFloat() ?: node.cornerRadius
                content.append(
                    "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                        "rx=\"${num(radius)}\" fill=\"#${rgb(bg)}\"" +
                        (if (bg.a != 255) " fill-opacity=\"${num(bg.a / 255f)}\"" else "") +
                        "$strokeAttr/>"
                )
                if (style != null) {
                    val ink = parseColor(style.inkHex)
                    val accent = parseColor(style.accentHex)
                    val family = blockFamily(style.font)
                    val titleSize = style.size.toFloat().coerceIn(10f, 40f)
                    val weight = style.weight.coerceIn(300, 800)
                    content.append(textTag(style.title, 14f, 16f, titleSize, ink, weight, family))
                    content.append(textTag(style.body, 14f, 16f + titleSize * 1.3f, 11f, ink.copy(a = 190), 400, family))
                    content.append(textTag("EXPORT", 14f, max(16f + titleSize * 1.3f + 20f, h - 24f), 9f, accent, 700, family))
                }
            }
        }

        return "<g id=\"${escape(node.id)}\" transform=\"$transform\" opacity=\"${num(opacity)}\"$blend>${content}</g>"
    }

    private fun transform(node: SceneNode, eval: MotionEngine.EvaluatedTransform): String {
        val cx = max(2f, node.width) / 2f
        val cy = max(2f, node.height) / 2f
        return "translate(${num(eval.x)} ${num(eval.y)}) " +
            "translate(${num(cx)} ${num(cy)}) " +
            "rotate(${num(eval.rotation)}) " +
            "scale(${num(eval.scaleX)} ${num(eval.scaleY)}) " +
            "translate(${num(-cx)} ${num(-cy)})"
    }

    private fun textTag(
        text: String,
        x: Float,
        top: Float,
        size: Float,
        color: Rgba,
        weight: Int,
        family: String
    ): String {
        if (text.isBlank()) return ""
        val baseline = top + size * 0.8f
        return "<text xml:space=\"preserve\" x=\"${num(x)}\" y=\"${num(baseline)}\" fill=\"#${rgb(color)}\"" +
            (if (color.a != 255) " fill-opacity=\"${num(color.a / 255f)}\"" else "") +
            " font-family=\"${escape(family)}\" font-size=\"${num(size)}\" font-weight=\"$weight\">" +
            escape(text) +
            "</text>"
    }

    private fun linearGradient(
        id: String,
        w: Float,
        h: Float,
        angle: Float,
        stops: List<Pair<Float, String>>
    ): String {
        val rad = VectorMath.degToRad(angle)
        val dx = cos(rad).toFloat() * w / 2f
        val dy = sin(rad).toFloat() * h / 2f
        val stopXml = stops.ifEmpty { listOf(0f to "#EB631B", 1f to "#2E6BFF") }.joinToString("") { (offset, hex) ->
            val c = parseColor(hex)
            "<stop offset=\"${num(offset.coerceIn(0f, 1f))}\" stop-color=\"#${rgb(c)}\"" +
                (if (c.a != 255) " stop-opacity=\"${num(c.a / 255f)}\"" else "") +
                "/>"
        }
        return "<linearGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" " +
            "x1=\"${num(w / 2f - dx)}\" y1=\"${num(h / 2f - dy)}\" " +
            "x2=\"${num(w / 2f + dx)}\" y2=\"${num(h / 2f + dy)}\">$stopXml</linearGradient>"
    }

    private fun pathData(anchors: List<PathAnchor>, closed: Boolean, cornerRadius: Float): String {
        if (anchors.isEmpty()) return ""
        val n = anchors.size
        val out = StringBuilder()

        if (closed && cornerRadius > 0.5f && n >= 3) {
            data class Corner(val rounded: Boolean, val pIn: Pair<Float, Float>, val pOut: Pair<Float, Float>)
            val corners = anchors.mapIndexed { i, curr ->
                val prev = anchors[(i - 1 + n) % n]
                val next = anchors[(i + 1) % n]
                if (!VectorMath.isStraightSegment(prev, curr) || !VectorMath.isStraightSegment(curr, next)) {
                    Corner(false, curr.x to curr.y, curr.x to curr.y)
                } else {
                    val vPrevX = prev.x - curr.x
                    val vPrevY = prev.y - curr.y
                    val vNextX = next.x - curr.x
                    val vNextY = next.y - curr.y
                    val lenPrev = hypot(vPrevX, vPrevY)
                    val lenNext = hypot(vNextX, vNextY)
                    if (lenPrev < 1f || lenNext < 1f) {
                        Corner(false, curr.x to curr.y, curr.x to curr.y)
                    } else {
                        val r = min(cornerRadius, min(lenPrev * 0.45f, lenNext * 0.45f))
                        Corner(
                            true,
                            (curr.x + (vPrevX / lenPrev) * r) to (curr.y + (vPrevY / lenPrev) * r),
                            (curr.x + (vNextX / lenNext) * r) to (curr.y + (vNextY / lenNext) * r)
                        )
                    }
                }
            }

            out.append("M ${num(corners[0].pIn.first)} ${num(corners[0].pIn.second)}")
            for (i in 0 until n) {
                val currCorner = corners[i]
                val nextCorner = corners[(i + 1) % n]
                if (currCorner.rounded) {
                    val a = anchors[i]
                    out.append(" Q ${num(a.x)} ${num(a.y)} ${num(currCorner.pOut.first)} ${num(currCorner.pOut.second)}")
                }
                val curr = anchors[i]
                val next = anchors[(i + 1) % n]
                if (VectorMath.isStraightSegment(curr, next)) {
                    out.append(" L ${num(nextCorner.pIn.first)} ${num(nextCorner.pIn.second)}")
                } else {
                    out.append(
                        " C ${num(curr.outX)} ${num(curr.outY)} ${num(next.inX)} ${num(next.inY)} " +
                            "${num(nextCorner.pIn.first)} ${num(nextCorner.pIn.second)}"
                    )
                }
            }
            out.append(" Z")
            return out.toString()
        }

        val first = anchors[0]
        out.append("M ${num(first.x)} ${num(first.y)}")
        for (i in 1 until n) {
            val prev = anchors[i - 1]
            val curr = anchors[i]
            if (!VectorMath.isStraightSegment(prev, curr)) {
                out.append(" C ${num(prev.outX)} ${num(prev.outY)} ${num(curr.inX)} ${num(curr.inY)} ${num(curr.x)} ${num(curr.y)}")
            } else {
                out.append(" L ${num(curr.x)} ${num(curr.y)}")
            }
        }
        if (closed && n > 1) {
            val last = anchors[n - 1]
            if (!VectorMath.isStraightSegment(last, first)) {
                out.append(" C ${num(last.outX)} ${num(last.outY)} ${num(first.inX)} ${num(first.inY)} ${num(first.x)} ${num(first.y)}")
            }
            out.append(" Z")
        }
        return out.toString()
    }

    private data class Rgba(val r: Int, val g: Int, val b: Int, val a: Int = 255) {
        fun copy(a: Int): Rgba = Rgba(r, g, b, a)
    }

    private fun parseColor(hex: String?): Rgba {
        if (hex.isNullOrBlank() || hex.equals("transparent", true)) return Rgba(0, 0, 0, 0)
        val clean = hex.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> Rgba(clean.substring(0, 2).toInt(16), clean.substring(2, 4).toInt(16), clean.substring(4, 6).toInt(16))
                8 -> Rgba(
                    clean.substring(2, 4).toInt(16),
                    clean.substring(4, 6).toInt(16),
                    clean.substring(6, 8).toInt(16),
                    clean.substring(0, 2).toInt(16)
                )
                else -> Rgba(235, 99, 27)
            }
        } catch (_: Throwable) {
            Rgba(235, 99, 27)
        }
    }

    private fun color(hex: String): String {
        val c = parseColor(hex)
        return if (c.a == 0) "none" else "#${rgb(c)}"
    }

    private fun rgb(c: Rgba): String =
        String.format(Locale.US, "%02X%02X%02X", c.r.coerceIn(0, 255), c.g.coerceIn(0, 255), c.b.coerceIn(0, 255))

    private fun luminance(c: Rgba): Float =
        (c.r * 0.299f + c.g * 0.587f + c.b * 0.114f) / 255f

    private fun fontFamily(value: String): String = when (value) {
        "Serif" -> "Serif, serif"
        "Mono" -> "Mono, monospace"
        "Cursive" -> "Cursive, cursive"
        "Default" -> "Default, sans-serif"
        else -> "Sans, sans-serif"
    }

    private fun blockFamily(value: BlockFont): String = when (value) {
        BlockFont.SERIF -> "Serif, serif"
        BlockFont.MONO -> "Mono, monospace"
        BlockFont.SANS -> "Sans, sans-serif"
    }

    private fun fontWeight(value: Int): Int = when {
        value >= 700 -> 700
        value >= 600 -> 600
        else -> 400
    }

    private fun safeId(value: String): String = value.replace(Regex("[^A-Za-z0-9_-]"), "-")

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun num(value: Float): String {
        if (!value.isFinite()) return "0"
        return String.format(Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
    }
}
