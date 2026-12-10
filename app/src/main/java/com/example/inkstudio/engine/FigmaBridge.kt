package com.example.inkstudio.engine

import com.example.inkstudio.model.AnchorMode
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.FillValue
import com.example.inkstudio.model.InstalledPlugin
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.SceneNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

object FigmaBridge {

    data class PluginPackage(
        val manifestJson: String,
        val codeTs: String,
        val sceneJson: String
    )

    data class PluginRunResult(
        val nodes: List<SceneNode>,
        val message: String
    )

    data class ImportUrlResult(
        val plugin: InstalledPlugin?,
        val importedNodes: List<SceneNode>,
        val error: String? = null
    )

    fun importFigmaJson(rawJson: String): List<SceneNode> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        val out = mutableListOf<SceneNode>()

        try {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { walkFigmaNode(it, 0f, 0f, out) }
                }
            } else {
                val root = JSONObject(trimmed)
                val doc = root.optJSONObject("document")
                val nodesArr = root.optJSONArray("nodes")
                val children = root.optJSONArray("children")
                when {
                    doc != null -> walkFigmaNode(doc, 0f, 0f, out)
                    nodesArr != null -> {
                        for (i in 0 until nodesArr.length()) {
                            nodesArr.optJSONObject(i)?.let { walkFigmaNode(it, 0f, 0f, out) }
                        }
                    }
                    children != null -> {
                        for (i in 0 until children.length()) {
                            children.optJSONObject(i)?.let { walkFigmaNode(it, 0f, 0f, out) }
                        }
                    }
                    else -> walkFigmaNode(root, 0f, 0f, out)
                }
            }
        } catch (_: Throwable) {
            return emptyList()
        }
        return out
    }

    private fun walkFigmaNode(
        obj: JSONObject,
        offsetX: Float,
        offsetY: Float,
        out: MutableList<SceneNode>
    ) {
        val type = obj.optString("type", "RECTANGLE").uppercase()
        val name = obj.optString("name", "Imported Node").ifBlank { "Imported Node" }
        val box = obj.optJSONObject("absoluteBoundingBox")
        val x = box?.optDouble("x", obj.optDouble("x", 0.0))?.toFloat() ?: obj.optDouble("x", 0.0).toFloat()
        val y = box?.optDouble("y", obj.optDouble("y", 0.0))?.toFloat() ?: obj.optDouble("y", 0.0).toFloat()
        val w = max(8f, box?.optDouble("width", obj.optDouble("width", 120.0))?.toFloat() ?: obj.optDouble("width", 120.0).toFloat())
        val h = max(8f, box?.optDouble("height", obj.optDouble("height", 80.0))?.toFloat() ?: obj.optDouble("height", 80.0).toFloat())

        val fills = obj.optJSONArray("fills")
        val fillHex = parseFigmaPaintHex(fills) ?: "#EB631B"
        val strokes = obj.optJSONArray("strokes")
        val strokeHex = parseFigmaPaintHex(strokes) ?: "transparent"
        val strokeW = obj.optDouble("strokeWeight", 0.0).toFloat()
        val cornerRadius = obj.optDouble("cornerRadius", 0.0).toFloat()
        val opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.05f, 1f)

        val children = obj.optJSONArray("children")
        if ((type == "DOCUMENT" || type == "CANVAS" || type == "PAGE" || type == "GROUP") && children != null) {
            for (i in 0 until children.length()) {
                children.optJSONObject(i)?.let { walkFigmaNode(it, x, y, out) }
            }
            return
        }

        val finalX = if (box != null) x else x + offsetX
        val finalY = if (box != null) y else y + offsetY

        when (type) {
            "TEXT" -> {
                val chars = obj.optString("characters", name).ifBlank { name }
                val style = obj.optJSONObject("style")
                val fSize = style?.optDouble("fontSize", 18.0)?.toFloat() ?: 18f
                out.add(
                    SceneNode(
                        id = VectorMath.uid("fig"),
                        name = name,
                        type = NodeType.TEXT,
                        x = finalX,
                        y = finalY,
                        width = max(80f, w),
                        height = max(28f, h),
                        fill = FillValue(fillHex),
                        opacity = opacity,
                        text = chars,
                        fontSize = fSize,
                        fontWeight = style?.optInt("fontWeight", 600) ?: 600
                    )
                )
            }
            "ELLIPSE" -> {
                out.add(
                    SceneNode(
                        id = VectorMath.uid("fig"),
                        name = name,
                        type = NodeType.ELLIPSE,
                        x = finalX,
                        y = finalY,
                        width = w,
                        height = h,
                        fill = FillValue(fillHex),
                        strokeHex = strokeHex,
                        strokeWidth = strokeW,
                        opacity = opacity
                    )
                )
            }
            "STAR" -> {
                out.add(
                    SceneNode(
                        id = VectorMath.uid("fig"),
                        name = name,
                        type = NodeType.STAR,
                        x = finalX,
                        y = finalY,
                        width = w,
                        height = h,
                        fill = FillValue(fillHex),
                        strokeHex = strokeHex,
                        strokeWidth = strokeW,
                        opacity = opacity,
                        pointsCount = 5,
                        innerRadius = 0.44f
                    )
                )
            }
            "REGULAR_POLYGON" -> {
                out.add(
                    SceneNode(
                        id = VectorMath.uid("fig"),
                        name = name,
                        type = NodeType.POLYGON,
                        x = finalX,
                        y = finalY,
                        width = w,
                        height = h,
                        fill = FillValue(fillHex),
                        strokeHex = strokeHex,
                        strokeWidth = strokeW,
                        opacity = opacity,
                        sides = 6
                    )
                )
            }
            else -> {
                val nodeType = if (children != null && children.length() > 0 && type == "FRAME") NodeType.CARD else NodeType.RECT
                out.add(
                    SceneNode(
                        id = VectorMath.uid("fig"),
                        name = name,
                        type = nodeType,
                        x = finalX,
                        y = finalY,
                        width = w,
                        height = h,
                        fill = FillValue(fillHex),
                        strokeHex = strokeHex,
                        strokeWidth = strokeW,
                        cornerRadius = cornerRadius,
                        opacity = opacity,
                        cardTitle = if (nodeType == NodeType.CARD) name else null
                    )
                )
                if (children != null) {
                    for (i in 0 until children.length()) {
                        children.optJSONObject(i)?.let { walkFigmaNode(it, finalX, finalY, out) }
                    }
                }
            }
        }
    }

    private fun parseFigmaPaintHex(paints: JSONArray?): String? {
        if (paints == null || paints.length() == 0) return null
        for (i in 0 until paints.length()) {
            val paint = paints.optJSONObject(i) ?: continue
            if (paint.optBoolean("visible", true)) {
                val color = paint.optJSONObject("color") ?: continue
                val r = (color.optDouble("r", 0.92) * 255.0).roundToInt().coerceIn(0, 255)
                val g = (color.optDouble("g", 0.39) * 255.0).roundToInt().coerceIn(0, 255)
                val b = (color.optDouble("b", 0.11) * 255.0).roundToInt().coerceIn(0, 255)
                return "#%02X%02X%02X".format(r, g, b)
            }
        }
        return null
    }

    fun importSvgString(svgRaw: String): List<SceneNode> {
        val text = svgRaw.trim()
        if (!text.contains("<")) return emptyList()
        val nodes = mutableListOf<SceneNode>()

        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(text))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase()) {
                        "rect" -> {
                            val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 40f
                            val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 40f
                            val w = max(8f, parser.getAttributeValue(null, "width")?.toFloatOrNull() ?: 120f)
                            val h = max(8f, parser.getAttributeValue(null, "height")?.toFloatOrNull() ?: 90f)
                            val rx = parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 0f
                            val fill = parser.getAttributeValue(null, "fill")?.takeIf { it != "none" } ?: "#EB631B"
                            val stroke = parser.getAttributeValue(null, "stroke")?.takeIf { it != "none" } ?: "transparent"
                            val sw = parser.getAttributeValue(null, "stroke-width")?.toFloatOrNull() ?: 0f
                            nodes.add(
                                SceneNode(
                                    id = VectorMath.uid("svg"),
                                    name = "SVG Rect",
                                    type = NodeType.RECT,
                                    x = x,
                                    y = y,
                                    width = w,
                                    height = h,
                                    fill = FillValue(fill),
                                    strokeHex = stroke,
                                    strokeWidth = sw,
                                    cornerRadius = rx
                                )
                            )
                        }
                        "circle" -> {
                            val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 100f
                            val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 100f
                            val r = max(4f, parser.getAttributeValue(null, "r")?.toFloatOrNull() ?: 48f)
                            val fill = parser.getAttributeValue(null, "fill")?.takeIf { it != "none" } ?: "#2563EB"
                            nodes.add(
                                SceneNode(
                                    id = VectorMath.uid("svg"),
                                    name = "SVG Circle",
                                    type = NodeType.ELLIPSE,
                                    x = cx - r,
                                    y = cy - r,
                                    width = r * 2f,
                                    height = r * 2f,
                                    fill = FillValue(fill)
                                )
                            )
                        }
                        "ellipse" -> {
                            val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 100f
                            val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 100f
                            val rx = max(4f, parser.getAttributeValue(null, "rx")?.toFloatOrNull() ?: 60f)
                            val ry = max(4f, parser.getAttributeValue(null, "ry")?.toFloatOrNull() ?: 40f)
                            val fill = parser.getAttributeValue(null, "fill")?.takeIf { it != "none" } ?: "#59B8EB"
                            nodes.add(
                                SceneNode(
                                    id = VectorMath.uid("svg"),
                                    name = "SVG Ellipse",
                                    type = NodeType.ELLIPSE,
                                    x = cx - rx,
                                    y = cy - ry,
                                    width = rx * 2f,
                                    height = ry * 2f,
                                    fill = FillValue(fill)
                                )
                            )
                        }
                        "path" -> {
                            val d = parser.getAttributeValue(null, "d").orEmpty()
                            val fill = parser.getAttributeValue(null, "fill")?.takeIf { it != "none" } ?: "#EB631B"
                            val stroke = parser.getAttributeValue(null, "stroke")?.takeIf { it != "none" } ?: "transparent"
                            val sw = parser.getAttributeValue(null, "stroke-width")?.toFloatOrNull() ?: 2f
                            parseSvgPathData(d, fill, stroke, sw)?.let { nodes.add(it) }
                        }
                        "polygon", "polyline" -> {
                            val rawPts = parser.getAttributeValue(null, "points").orEmpty()
                            val nums = Regex("[-+]?[0-9]*\\.?[0-9]+").findAll(rawPts).mapNotNull { it.value.toFloatOrNull() }.toList()
                            if (nums.size >= 4) {
                                val anchors = mutableListOf<PathAnchor>()
                                for (i in 0 until nums.size - 1 step 2) {
                                    anchors.add(PathAnchor(VectorMath.uid("a"), nums[i], nums[i + 1], nums[i], nums[i + 1], nums[i], nums[i + 1], AnchorMode.CORNER))
                                }
                                val minX = anchors.minOf { it.x }
                                val minY = anchors.minOf { it.y }
                                val maxX = anchors.maxOf { it.x }
                                val maxY = anchors.maxOf { it.y }
                                val fill = parser.getAttributeValue(null, "fill")?.takeIf { it != "none" } ?: "#EB631B"
                                nodes.add(
                                    VectorMath.normalizeNodeFromAnchors(
                                        SceneNode(
                                            id = VectorMath.uid("svg"),
                                            name = "SVG Polygon",
                                            type = NodeType.PATH,
                                            x = 0f,
                                            y = 0f,
                                            width = max(8f, maxX - minX),
                                            height = max(8f, maxY - minY),
                                            fill = FillValue(fill),
                                            anchors = anchors,
                                            closed = parser.name.equals("polygon", ignoreCase = true)
                                        )
                                    )
                                )
                            }
                        }
                        "text" -> {
                            val x = parser.getAttributeValue(null, "x")?.toFloatOrNull() ?: 40f
                            val y = parser.getAttributeValue(null, "y")?.toFloatOrNull() ?: 60f
                            val fill = parser.getAttributeValue(null, "fill") ?: "#F4EFE6"
                            val fontSize = parser.getAttributeValue(null, "font-size")?.replace("px", "")?.toFloatOrNull() ?: 20f
                            val content = parser.nextText().trim().ifBlank { "SVG Text" }
                            nodes.add(
                                SceneNode(
                                    id = VectorMath.uid("svg"),
                                    name = content.take(20),
                                    type = NodeType.TEXT,
                                    x = x,
                                    y = y,
                                    width = max(80f, content.length * fontSize * 0.6f),
                                    height = fontSize * 1.4f,
                                    fill = FillValue(fill),
                                    text = content,
                                    fontSize = fontSize
                                )
                            )
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Throwable) {
            return nodes
        }
        return nodes
    }

    private fun parseSvgPathData(d: String, fill: String, stroke: String, strokeWidth: Float): SceneNode? {
        val tokens = Regex("[MLCQZmlcqz]|[-+]?[0-9]*\\.?[0-9]+").findAll(d).map { it.value }.toList()
        if (tokens.isEmpty()) return null
        val anchors = mutableListOf<PathAnchor>()
        var closed = false
        var i = 0
        var cmd = "M"
        var curX = 0f
        var curY = 0f
        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) {
                cmd = t
                i++
                if (cmd.equals("Z", ignoreCase = true)) {
                    closed = true
                }
                continue
            }
            when (cmd) {
                "M", "L" -> {
                    val x = tokens.getOrNull(i)?.toFloatOrNull() ?: break
                    val y = tokens.getOrNull(i + 1)?.toFloatOrNull() ?: break
                    curX = x; curY = y
                    anchors.add(PathAnchor(VectorMath.uid("a"), x, y, x, y, x, y, AnchorMode.CORNER))
                    i += 2
                }
                "m", "l" -> {
                    val dx = tokens.getOrNull(i)?.toFloatOrNull() ?: break
                    val dy = tokens.getOrNull(i + 1)?.toFloatOrNull() ?: break
                    curX += dx; curY += dy
                    anchors.add(PathAnchor(VectorMath.uid("a"), curX, curY, curX, curY, curX, curY, AnchorMode.CORNER))
                    i += 2
                }
                "C" -> {
                    val x1 = tokens.getOrNull(i)?.toFloatOrNull() ?: break
                    val y1 = tokens.getOrNull(i + 1)?.toFloatOrNull() ?: break
                    val x2 = tokens.getOrNull(i + 2)?.toFloatOrNull() ?: break
                    val y2 = tokens.getOrNull(i + 3)?.toFloatOrNull() ?: break
                    val x = tokens.getOrNull(i + 4)?.toFloatOrNull() ?: break
                    val y = tokens.getOrNull(i + 5)?.toFloatOrNull() ?: break
                    if (anchors.isNotEmpty()) {
                        anchors[anchors.lastIndex] = anchors.last().copy(outX = x1, outY = y1, mode = AnchorMode.SMOOTH)
                    }
                    curX = x; curY = y
                    anchors.add(PathAnchor(VectorMath.uid("a"), x, y, x2, y2, x, y, AnchorMode.SMOOTH))
                    i += 6
                }
                else -> i++
            }
        }
        if (anchors.size < 2) return null
        return VectorMath.normalizeNodeFromAnchors(
            SceneNode(
                id = VectorMath.uid("svg"),
                name = "SVG Path",
                type = NodeType.PATH,
                x = 0f,
                y = 0f,
                width = 100f,
                height = 100f,
                fill = FillValue(fill),
                strokeHex = stroke,
                strokeWidth = strokeWidth,
                anchors = anchors,
                closed = closed
            )
        )
    }

    fun executePluginScript(
        script: String,
        artboard: Artboard,
        tokens: DesignTokens
    ): PluginRunResult {
        val created = mutableListOf<SceneNode>()
        val cx = artboard.x + artboard.width / 2f
        val cy = artboard.y + artboard.height / 2f
        val lower = script.lowercase()

        var idx = 0
        Regex("createRectangle|createEllipse|createPolygon|createStar|createText").findAll(script).forEach { m ->
            val kind = m.value
            val offset = idx * 24f
            val node = when (kind) {
                "createEllipse" -> SceneNode(
                    id = VectorMath.uid("plg"),
                    name = "Plugin Ellipse ${idx + 1}",
                    type = NodeType.ELLIPSE,
                    x = cx - 48f + offset,
                    y = cy - 48f + offset,
                    width = 96f,
                    height = 96f,
                    fill = FillValue(tokens.accentHex)
                )
                "createStar" -> SceneNode(
                    id = VectorMath.uid("plg"),
                    name = "Plugin Star ${idx + 1}",
                    type = NodeType.STAR,
                    x = cx - 54f + offset,
                    y = cy - 54f + offset,
                    width = 108f,
                    height = 108f,
                    fill = FillValue(tokens.primaryHex)
                )
                "createPolygon" -> SceneNode(
                    id = VectorMath.uid("plg"),
                    name = "Plugin Polygon ${idx + 1}",
                    type = NodeType.POLYGON,
                    x = cx - 50f + offset,
                    y = cy - 50f + offset,
                    width = 100f,
                    height = 100f,
                    fill = FillValue(tokens.primaryHex),
                    sides = 6
                )
                "createText" -> SceneNode(
                    id = VectorMath.uid("plg"),
                    name = "Plugin Label ${idx + 1}",
                    type = NodeType.TEXT,
                    x = cx - 90f + offset,
                    y = cy - 20f + offset,
                    width = 180f,
                    height = 36f,
                    fill = FillValue(tokens.surfaceHex),
                    text = "Generated by Plugin",
                    fontSize = 20f
                )
                else -> SceneNode(
                    id = VectorMath.uid("plg"),
                    name = "Plugin Rect ${idx + 1}",
                    type = NodeType.RECT,
                    x = cx - 64f + offset,
                    y = cy - 42f + offset,
                    width = 128f,
                    height = 84f,
                    fill = FillValue(tokens.primaryHex),
                    cornerRadius = tokens.radius
                )
            }
            created.add(node)
            idx++
        }

        if (created.isEmpty() && lower.contains("<svg")) {
            created.addAll(importSvgString(script))
        } else if (created.isEmpty() && lower.trimStart().startsWith("{")) {
            created.addAll(importFigmaJson(script))
        }

        return if (created.isNotEmpty()) {
            PluginRunResult(created, "Plugin executed · +${created.size} node(s) on artboard")
        } else {
            val fallback = SceneNode(
                id = VectorMath.uid("plg"),
                name = "Plugin Artifact",
                type = NodeType.CARD,
                x = cx - 108f,
                y = cy - 60f,
                width = 216f,
                height = 120f,
                fill = FillValue(tokens.surfaceHex),
                cornerRadius = tokens.radius,
                cardEyebrow = "FIGMA SHIM",
                cardTitle = "Plugin Executed",
                cardSubtitle = "Created from installed script",
                cardAction = "Inspect ->"
            )
            PluginRunResult(listOf(fallback), "Ran Figma shim · created artifact card")
        }
    }

    suspend fun importFromUrl(rawUrl: String): ImportUrlResult = withContext(Dispatchers.IO) {
        val url = rawUrl.trim()
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return@withContext ImportUrlResult(null, emptyList(), "Enter an https:// GitHub, raw JSON/SVG, or Figma plugin link.")
        }
        try {
            val targetUrl = normalizeGithubToRaw(url)
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "InkStudio-Android/1.0")
            }
            val status = conn.responseCode
            if (status !in 200..299) {
                return@withContext ImportUrlResult(null, emptyList(), "Remote server returned HTTP $status")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }.take(350_000)
            val nodes = when {
                body.contains("<svg", ignoreCase = true) -> importSvgString(body)
                body.trimStart().startsWith("{") && (body.contains("\"absoluteBoundingBox\"") || body.contains("\"document\"")) ->
                    importFigmaJson(body)
                else -> emptyList()
            }
            val name = targetUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Remote Plugin" }
            val plugin = InstalledPlugin(
                id = VectorMath.uid("plg"),
                name = name,
                sourceUrl = url,
                kind = if (nodes.isNotEmpty()) "asset" else "script",
                description = "Fetched from ${URL(targetUrl).host}",
                rawPayload = body,
                codeJs = if (!body.trimStart().startsWith("<")) body else null,
                fetchedAt = System.currentTimeMillis()
            )
            ImportUrlResult(plugin, nodes)
        } catch (e: Throwable) {
            ImportUrlResult(null, emptyList(), e.message ?: "Unable to fetch remote link")
        }
    }

    private fun normalizeGithubToRaw(url: String): String {
        if (url.contains("github.com/") && url.contains("/blob/")) {
            return url
                .replace("https://github.com/", "https://raw.githubusercontent.com/")
                .replace("/blob/", "/")
        }
        return url
    }

    fun exportFigmaPluginPackage(
        nodes: List<SceneNode>,
        artboard: Artboard,
        tokens: DesignTokens
    ): PluginPackage {
        val manifest = """
        {
          "name": "Ink Studio Export · ${artboard.name.replace("\"", "'")}",
          "id": "ink-studio-${artboard.id}",
          "api": "1.0.0",
          "main": "code.js",
          "editorType": ["figma"]
        }
        """.trimIndent()

        val statements = nodes.joinToString("\n") { n ->
            when (n.type) {
                NodeType.ELLIPSE -> """
                  {
                    const el = figma.createEllipse();
                    el.name = "${n.name.replace("\"", "'")}";
                    el.x = ${n.x}; el.y = ${n.y};
                    el.resize(${max(1f, n.width)}, ${max(1f, n.height)});
                    el.fills = [{ type: 'SOLID', color: hexToRgb('${n.fill.solidHex}') }];
                    parent.appendChild(el);
                  }
                """.trimIndent()
                NodeType.TEXT -> """
                  {
                    const t = figma.createText();
                    t.name = "${n.name.replace("\"", "'")}";
                    t.x = ${n.x}; t.y = ${n.y};
                    t.characters = "${(n.text ?: n.name).replace("\"", "'")}";
                    t.fontSize = ${n.fontSize};
                    parent.appendChild(t);
                  }
                """.trimIndent()
                else -> """
                  {
                    const r = figma.createRectangle();
                    r.name = "${n.name.replace("\"", "'")}";
                    r.x = ${n.x}; r.y = ${n.y};
                    r.resize(${max(1f, n.width)}, ${max(1f, n.height)});
                    r.cornerRadius = ${n.cornerRadius};
                    r.fills = [{ type: 'SOLID', color: hexToRgb('${n.fill.solidHex}') }];
                    parent.appendChild(r);
                  }
                """.trimIndent()
            }
        }

        val codeTs = """
        // Ink Studio Figma Plugin Package (Tokens: ${tokens.name})
        async function main() {
          const parent = figma.createFrame();
          parent.name = "${artboard.name.replace("\"", "'")}";
          parent.resize(${artboard.width}, ${artboard.height});
          $statements
          figma.currentPage.selection = [parent];
          figma.viewport.scrollAndZoomIntoView([parent]);
          figma.closePlugin("Imported from Ink Studio");
        }
        function hexToRgb(hex) {
          const h = (hex || '#EB631B').replace('#','');
          const n = parseInt(h.length === 6 ? h : 'EB631B', 16);
          return { r: ((n >> 16) & 255)/255, g: ((n >> 8) & 255)/255, b: (n & 255)/255 };
        }
        main();
        """.trimIndent()

        val sceneSummary = """
        {
          "artboard": { "name": "${artboard.name.replace("\"", "'")}", "width": ${artboard.width}, "height": ${artboard.height} },
          "tokens": { "name": "${tokens.name}", "primary": "${tokens.primaryHex}", "surface": "${tokens.surfaceHex}" },
          "nodeCount": ${nodes.size}
        }
        """.trimIndent()

        return PluginPackage(manifest, codeTs, sceneSummary)
    }
}
