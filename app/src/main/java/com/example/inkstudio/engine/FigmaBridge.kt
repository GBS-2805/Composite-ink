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
import java.io.InputStream
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import kotlin.math.max
import kotlin.math.roundToInt

object FigmaBridge {

    // Compiled once. SVG import calls these per element and per path token, so
    // compiling them inside the parser made large files much slower.
    private val WS_SPLIT_RE = Regex("\\s+")
    private val PATH_TOKEN_RE = Regex("[a-zA-Z]|[-+]?[0-9]*\\.?[0-9]+(?:[eE][-+]?[0-9]+)?")
    private val NUMBER_RE = Regex("[-+]?[0-9]*\\.?[0-9]+(?:[eE][-+]?[0-9]+)?")
    private val SIMPLE_NUMBER_RE = Regex("[-+]?[0-9]*\\.?[0-9]+")
    private val TRANSFORM_FN_RE = Regex("(matrix|translate|scale|rotate|skewX|skewY)\\s*\\(([^)]*)\\)")
    private val STOP_COLOR_RE = Regex("stop-color\\s*:\\s*([^;]+)", RegexOption.IGNORE_CASE)
    private val CSS_CLASS_RE = Regex("\\.([\\w-]+)\\s*\\{([^}]*)\\}")
    private val URL_REF_RE = Regex("url\\(\\s*['\"]?#([^'\")\\s]+)")
    private val FILL_RULE_STYLE_RE = Regex("(?:^|;)\\s*fill-rule\\s*:\\s*([^;]+)", RegexOption.IGNORE_CASE)
    private val VIEWBOX_SPLIT_RE = Regex("[\\s,]+")
    private val PLUGIN_CREATE_RE = Regex("createRectangle|createEllipse|createPolygon|createStar|createText")

    /** Removes a <!DOCTYPE ...> declaration (including an internal subset) before XML parsing. */
    private fun stripDoctype(svg: String): String {
        val start = svg.indexOf("<!DOCTYPE", ignoreCase = true)
        if (start < 0) return svg
        var i = start + 9
        var depth = 0
        while (i < svg.length) {
            val c = svg[i]
            if (c == '[') depth++
            else if (c == ']') depth = (depth - 1).coerceAtLeast(0)
            else if (c == '>' && depth == 0) {
                i++
                break
            }
            i++
        }
        return svg.removeRange(start, i)
    }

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

    /** Expands a 3-digit hex colour (#RGB) to uppercase #RRGGBB. Other values stay as they are. */
    private fun expandShortHex(value: String): String {
        val v = value.trim()
        if (!v.startsWith("#")) return value
        val h = v.substring(1)
        if (h.length != 3 || !h.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return value
        return "#${h[0]}${h[0]}${h[1]}${h[1]}${h[2]}${h[2]}".uppercase()
    }

    fun importSvgString(svgRaw: String): List<SceneNode> {
        val text = svgRaw.trim()
        if (!text.contains("<")) return emptyList()
        val nodes = mutableListOf<SceneNode>()
        var seq = 0

        val doc = try {
            // Reject custom entities and drop any DOCTYPE so an untrusted SVG cannot expand
            // entities or pull in external files while the XML parser runs.
            if (text.contains("<!ENTITY", ignoreCase = true)) return emptyList()
            val safeText = stripDoctype(text)
            val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = true
            runCatching {
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
                factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
                factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
                factory.isXIncludeAware = false
                factory.isExpandEntityReferences = false
            }
            val builder = factory.newDocumentBuilder()
            builder.parse(org.xml.sax.InputSource(java.io.StringReader(safeText)))
        } catch (_: Throwable) {
            return emptyList()
        }
        val svgEl = doc.getElementsByTagName("svg").item(0) as? org.w3c.dom.Element ?: return emptyList()

        val gradients = mutableMapOf<String, String>()
        val allEls = svgEl.getElementsByTagName("*")
        for (i in 0 until allEls.length) {
            val el = allEls.item(i) as? org.w3c.dom.Element ?: continue
            val tag = el.tagName.lowercase()
            if (tag == "lineargradient" || tag == "radialgradient") {
                val stops = el.getElementsByTagName("stop")
                for (s in 0 until stops.length) {
                    val st = stops.item(s) as? org.w3c.dom.Element ?: continue
                    val sc = st.getAttribute("stop-color").takeIf { it.isNotBlank() }
                        ?: run {
                            val style = st.getAttribute("style")
                            STOP_COLOR_RE.find(style)?.groupValues?.get(1)?.trim()
                        }
                    if (!sc.isNullOrBlank()) {
                        val id = el.getAttribute("id")
                        if (id.isNotBlank()) gradients[id] = expandShortHex(sc)
                        break
                    }
                }
            }
        }

        val idMap = mutableMapOf<String, org.w3c.dom.Element>()
        val svgId = svgEl.getAttribute("id")
        if (svgId.isNotBlank()) idMap[svgId] = svgEl
        for (i in 0 until allEls.length) {
            val el = allEls.item(i) as? org.w3c.dom.Element ?: continue
            val id = el.getAttribute("id")
            if (id.isNotBlank()) idMap[id] = el
        }

        val classRules = mutableMapOf<String, MutableMap<String, String>>()
        val styleNodes = svgEl.getElementsByTagName("style")
        for (i in 0 until styleNodes.length) {
            val st = styleNodes.item(i) as? org.w3c.dom.Element ?: continue
            val css = st.textContent ?: ""
            CSS_CLASS_RE.findAll(css).forEach { m ->
                val decls = mutableMapOf<String, String>()
                m.groupValues[2].split(';').forEach { d ->
                    val idx = d.indexOf(':')
                    if (idx > 0) decls[d.substring(0, idx).trim()] = d.substring(idx + 1).trim()
                }
                val cls = m.groupValues[1]
                val prev = classRules.getOrPut(cls) { mutableMapOf() }
                prev.putAll(decls)
            }
        }

        data class Mat(val a: Float, val b: Float, val c: Float, val d: Float, val e: Float, val f: Float)
        val IDENT = Mat(1f, 0f, 0f, 1f, 0f, 0f)
        fun matMul(m: Mat, n: Mat): Mat = Mat(
            m.a * n.a + m.c * n.b,
            m.b * n.a + m.d * n.b,
            m.a * n.c + m.c * n.d,
            m.b * n.c + m.d * n.d,
            m.a * n.e + m.c * n.f + m.e,
            m.b * n.e + m.d * n.f + m.f
        )
        fun matPt(m: Mat, x: Float, y: Float): Pair<Float, Float> =
            Pair(m.a * x + m.c * y + m.e, m.b * x + m.d * y + m.f)
        fun parseTransform(attr: String?): Mat {
            if (attr.isNullOrBlank()) return IDENT
            var m: Mat = IDENT
            TRANSFORM_FN_RE.findAll(attr).forEach { match ->
                val args = NUMBER_RE.findAll(match.groupValues[2]).map { it.value.toFloatOrNull() ?: 0f }.toList()
                val kind = match.groupValues[1]
                var op: Mat = IDENT
                when (kind) {
                    "matrix" -> if (args.size >= 6) op = Mat(args[0], args[1], args[2], args[3], args[4], args[5])
                    "translate" -> if (args.size >= 1) op = Mat(1f, 0f, 0f, 1f, args[0], if (args.size > 1) args[1] else 0f)
                    "scale" -> if (args.size >= 1) op = Mat(args[0], 0f, 0f, if (args.size > 1) args[1] else args[0], 0f, 0f)
                    "rotate" -> if (args.size >= 1) {
                        val ang = Math.toRadians(args[0].toDouble())
                        val cos = Math.cos(ang).toFloat()
                        val sin = Math.sin(ang).toFloat()
                        if (args.size >= 3) {
                            val cx = args[1]; val cy = args[2]
                            op = Mat(cos, sin, -sin, cos, cx - (cos * cx - sin * cy), cy - (sin * cx + cos * cy))
                        } else {
                            op = Mat(cos, sin, -sin, cos, 0f, 0f)
                        }
                    }
                    "skewX" -> if (args.size >= 1) {
                        val t = Math.tan(Math.toRadians(args[0].toDouble())).toFloat()
                        op = Mat(1f, 0f, t, 1f, 0f, 0f)
                    }
                    "skewY" -> if (args.size >= 1) {
                        val t = Math.tan(Math.toRadians(args[0].toDouble())).toFloat()
                        op = Mat(1f, t, 0f, 1f, 0f, 0f)
                    }
                }
                m = matMul(m, op)
            }
            return m
        }
        fun axisAligned(m: Mat): Boolean = Math.abs(m.b) < 1e-9f && Math.abs(m.c) < 1e-9f
        fun resolvePaint(el: org.w3c.dom.Element): Triple<String?, String?, Float?> {
            val inline = mutableMapOf<String, String>()
            val styleAttr = el.getAttribute("style")
            if (styleAttr.isNotBlank()) styleAttr.split(';').forEach { d ->
                val idx = d.indexOf(':')
                if (idx > 0) inline[d.substring(0, idx).trim()] = d.substring(idx + 1).trim()
            }
            val fromClass = mutableMapOf<String, String>()
            el.getAttribute("class").split(WS_SPLIT_RE).filter { it.isNotBlank() }.forEach { c ->
                classRules[c]?.let { fromClass.putAll(it) }
            }
            fun styled(name: String): String? = inline[name] ?: fromClass[name]
            fun inherited(name: String): String? {
                var p: org.w3c.dom.Node? = el.parentNode
                while (p != null && p is org.w3c.dom.Element && p.tagName.lowercase() != "svg") {
                    val v = p.getAttribute(name)
                    if (v.isNotBlank()) return v
                    p = p.parentNode
                }
                return null
            }
            fun grad(v: String?): String? {
                if (v.isNullOrBlank()) return null
                val mm = URL_REF_RE.find(v)
                if (mm != null) return gradients[mm.groupValues[1]] ?: "#8a8a92"
                return expandShortHex(v)
            }
            val fillRaw = styled("fill") ?: el.getAttribute("fill").takeIf { it.isNotBlank() } ?: inherited("fill")
            val strokeRaw = styled("stroke") ?: el.getAttribute("stroke").takeIf { it.isNotBlank() } ?: inherited("stroke")
            val swRaw = styled("stroke-width") ?: el.getAttribute("stroke-width").takeIf { it.isNotBlank() } ?: inherited("stroke-width")
            return Triple(grad(fillRaw), grad(strokeRaw), swRaw?.toFloatOrNull())
        }

        val SKIP_TAGS = setOf("defs", "style", "title", "desc", "metadata", "clippath", "lineargradient", "radialgradient", "pattern", "mask", "filter", "marker")

        fun resolveFillRule(el: org.w3c.dom.Element): String {
            val styleAttr = el.getAttribute("style")
            FILL_RULE_STYLE_RE.find(styleAttr)?.let {
                return it.groupValues[1].trim().lowercase()
            }
            val fromClass = el.getAttribute("class").split(WS_SPLIT_RE).filter { it.isNotBlank() }
                .firstNotNullOfOrNull { c -> classRules[c]?.get("fill-rule") }
            if (!fromClass.isNullOrBlank()) return fromClass.trim().lowercase()
            val attr = el.getAttribute("fill-rule")
            if (attr.isNotBlank()) return attr.trim().lowercase()
            var p: org.w3c.dom.Node? = el.parentNode
            while (p != null && p is org.w3c.dom.Element) {
                val v = p.getAttribute("fill-rule")
                if (v.isNotBlank()) return v.trim().lowercase()
                p = p.parentNode
            }
            return "nonzero"
        }

        fun rawSourceProps(el: org.w3c.dom.Element): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            out["tag"] = el.tagName.lowercase()
            val attrs = el.attributes
            for (i in 0 until attrs.length) {
                val attr = attrs.item(i) as? org.w3c.dom.Attr ?: continue
                out[attr.name] = attr.value
            }
            return out
        }
        fun pushNode(n: SceneNode) { nodes.add(n); seq++ }
        fun pushNodeWithProps(el: org.w3c.dom.Element, n: SceneNode) {
            pushNode(n.copy(sourceProps = rawSourceProps(el)))
        }
        fun svgPathDToSubpaths(d: String): List<Pair<MutableList<PathAnchor>, Boolean>> {
            val subpaths = mutableListOf<Pair<MutableList<PathAnchor>, Boolean>>()
            val anchors = mutableListOf<PathAnchor>()
            var closed = false
            val tokens = PATH_TOKEN_RE.findAll(d).map { it.value }.toList()
            var i = 0
            var cx = 0f; var cy = 0f; var sx = 0f; var sy = 0f
            var cmd = ""
            var rel = false
            var lastQCtrl: Pair<Float, Float>? = null
            fun addAnchor(x: Float, y: Float): PathAnchor {
                val a = PathAnchor(VectorMath.uid("a"), x, y, x, y, x, y, AnchorMode.CORNER)
                anchors.add(a)
                return a
            }
            fun nextNums(n: Int): MutableList<Float> {
                val out = mutableListOf<Float>()
                while (out.size < n && i < tokens.size) {
                    val c0 = tokens[i].firstOrNull() ?: break
                    val numeric = c0 == '+' || c0 == '-' || c0 == '.' || c0 in '0'..'9' || c0 == 'e' || c0 == 'E'
                    if (!numeric) break
                    tokens[i].toFloatOrNull()?.let { out.add(it) }
                    i++
                }
                return out
            }
            fun relPt(v: Float, isX: Boolean): Float = if (rel) (if (isX) cx + v else cy + v) else v

            fun arcToCubic(x1: Float, y1: Float, rxIn: Float, ryIn: Float, phiDeg: Float, largeArc: Int, sweep: Int, x2: Float, y2: Float): List<Array<Float>> {
                val segs = mutableListOf<Array<Float>>()
                var rx = Math.abs(rxIn); var ry = Math.abs(ryIn)
                if (rx == 0f || ry == 0f || (x1 == x2 && y1 == y2)) {
                    segs.add(arrayOf(x1, y1, x2, y2, x2, y2))
                    return segs
                }
                val phi = Math.toRadians(phiDeg.toDouble())
                val cosPhi = Math.cos(phi); val sinPhi = Math.sin(phi)
                val dx2 = (x1 - x2) / 2.0; val dy2 = (y1 - y2) / 2.0
                val x1p = cosPhi * dx2 + sinPhi * dy2
                val y1p = -sinPhi * dx2 + cosPhi * dy2
                var lambda = (x1p * x1p) / (rx * rx) + (y1p * y1p) / (ry * ry)
                if (lambda > 1) {
                    val s = Math.sqrt(lambda)
                    rx *= s.toFloat(); ry *= s.toFloat()
                }
                val sign = if (largeArc != sweep) 1 else -1
                val den = rx * rx * y1p * y1p + ry * ry * x1p * x1p
                val co = if (den > 0) sign * Math.sqrt(Math.max(0.0, (rx * rx * ry * ry - den) / den)) else 0.0
                val cxp = (co * rx * y1p) / ry
                val cyp = (-co * ry * x1p) / rx
                val ccx = cosPhi * cxp - sinPhi * cyp + (x1 + x2) / 2.0
                val ccy = sinPhi * cxp + cosPhi * cyp + (y1 + y2) / 2.0
                val theta1 = Math.atan2((y1p - cyp) / ry, (x1p - cxp) / rx)
                val theta2 = Math.atan2((-y1p - cyp) / ry, (-x1p - cxp) / rx)
                var dTheta = theta2 - theta1
                if (sweep == 0 && dTheta > 0) dTheta -= 2 * Math.PI
                else if (sweep == 1 && dTheta < 0) dTheta += 2 * Math.PI
                val nSegs = maxOf(1, Math.ceil(Math.abs(dTheta) / (Math.PI / 2)).toInt())
                val delta = dTheta / nSegs
                val t = (4.0 / 3.0) * Math.tan(delta / 4.0)
                for (k in 0 until nSegs) {
                    val th1 = theta1 + k * delta
                    val th2 = th1 + delta
                    val px1 = ccx + rx * Math.cos(th1) * cosPhi - ry * Math.sin(th1) * sinPhi
                    val py1 = ccy + rx * Math.cos(th1) * sinPhi + ry * Math.sin(th1) * cosPhi
                    val px2 = ccx + rx * Math.cos(th2) * cosPhi - ry * Math.sin(th2) * sinPhi
                    val py2 = ccy + rx * Math.cos(th2) * sinPhi + ry * Math.sin(th2) * cosPhi
                    val d1x = (-rx * Math.sin(th1) * cosPhi - ry * Math.cos(th1) * sinPhi) * t
                    val d1y = (-rx * Math.sin(th1) * sinPhi + ry * Math.cos(th1) * cosPhi) * t
                    val d2x = (-rx * Math.sin(th2) * cosPhi - ry * Math.cos(th2) * sinPhi) * t
                    val d2y = (-rx * Math.sin(th2) * sinPhi + ry * Math.cos(th2) * cosPhi) * t
                    segs.add(arrayOf(
                        (px1 + d1x).toFloat(), (py1 + d1y).toFloat(),
                        (px2 - d2x).toFloat(), (py2 - d2y).toFloat(),
                        px2.toFloat(), py2.toFloat()
                    ))
                }
                return segs
            }

            while (i < tokens.size) {
                val t = tokens[i]
                if (t.length == 1 && (t[0] in 'a'..'z' || t[0] in 'A'..'Z')) { cmd = t; i++ }
                rel = cmd == cmd.lowercase()
                val C = cmd.uppercase()
                when (C) {
                    "M" -> {
                        val n = nextNums(2)
                        if (n.size < 2) break
                        if (anchors.isNotEmpty()) {
                            subpaths.add(Pair(anchors.toMutableList(), closed))
                            anchors.clear()
                            closed = false
                        }
                        val px = relPt(n[0], true); val py = relPt(n[1], false)
                        addAnchor(px, py)
                        sx = px; sy = py; cx = px; cy = py
                        lastQCtrl = null
                        cmd = if (rel) "l" else "L"
                    }
                    "L" -> {
                        val n = nextNums(2)
                        if (n.size < 2) break
                        val px = relPt(n[0], true); val py = relPt(n[1], false)
                        addAnchor(px, py)
                        cx = px; cy = py
                        lastQCtrl = null
                    }
                    "H" -> {
                        val n = nextNums(1)
                        if (n.size < 1) break
                        val px = relPt(n[0], true)
                        addAnchor(px, cy)
                        cx = px
                        lastQCtrl = null
                    }
                    "V" -> {
                        val n = nextNums(1)
                        if (n.size < 1) break
                        val py = relPt(n[0], false)
                        addAnchor(cx, py)
                        cy = py
                        lastQCtrl = null
                    }
                    "C" -> {
                        val n = nextNums(6)
                        if (n.size < 6) break
                        val x1 = relPt(n[0], true); val y1 = relPt(n[1], false)
                        val x2 = relPt(n[2], true); val y2 = relPt(n[3], false)
                        val px = relPt(n[4], true); val py = relPt(n[5], false)
                        val prev = anchors.lastOrNull()
                        if (prev != null && anchors.isNotEmpty()) { anchors[anchors.lastIndex] = prev.copy(outX = x1, outY = y1, mode = AnchorMode.SMOOTH) }
                        addAnchor(px, py)
                        anchors[anchors.lastIndex] = anchors.last().copy(inX = x2, inY = y2, mode = AnchorMode.SMOOTH)
                        cx = px; cy = py
                        lastQCtrl = null
                    }
                    "S" -> {
                        val n = nextNums(4)
                        if (n.size < 4) break
                        val prev = anchors.lastOrNull()
                        val x1 = prev?.let { 2 * it.x - it.outX } ?: cx
                        val y1 = prev?.let { 2 * it.y - it.outY } ?: cy
                        val x2 = relPt(n[0], true); val y2 = relPt(n[1], false)
                        val px = relPt(n[2], true); val py = relPt(n[3], false)
                        if (prev != null && anchors.isNotEmpty()) { anchors[anchors.lastIndex] = prev.copy(outX = x1, outY = y1, mode = AnchorMode.SMOOTH) }
                        addAnchor(px, py)
                        anchors[anchors.lastIndex] = anchors.last().copy(inX = x2, inY = y2, mode = AnchorMode.SMOOTH)
                        cx = px; cy = py
                        lastQCtrl = null
                    }
                    "Q" -> {
                        val n = nextNums(4)
                        if (n.size < 4) break
                        val qx = relPt(n[0], true); val qy = relPt(n[1], false)
                        val px = relPt(n[2], true); val py = relPt(n[3], false)
                        val c1x = cx + (qx - cx) * 2f / 3f; val c1y = cy + (qy - cy) * 2f / 3f
                        val c2x = px + (qx - px) * 2f / 3f; val c2y = py + (qy - py) * 2f / 3f
                        lastQCtrl = Pair(qx, qy)
                        val prev = anchors.lastOrNull()
                        if (prev != null && anchors.isNotEmpty()) { anchors[anchors.lastIndex] = prev.copy(outX = c1x, outY = c1y, mode = AnchorMode.SMOOTH) }
                        addAnchor(px, py)
                        anchors[anchors.lastIndex] = anchors.last().copy(inX = c2x, inY = c2y, mode = AnchorMode.SMOOTH)
                        cx = px; cy = py
                    }
                    "T" -> {
                        val n = nextNums(2)
                        if (n.size < 2) break
                        val px = relPt(n[0], true); val py = relPt(n[1], false)
                        val qx = lastQCtrl?.let { 2 * cx - it.first } ?: cx
                        val qy = lastQCtrl?.let { 2 * cy - it.second } ?: cy
                        val c1x = cx + (qx - cx) * 2f / 3f; val c1y = cy + (qy - cy) * 2f / 3f
                        val c2x = px + (qx - px) * 2f / 3f; val c2y = py + (qy - py) * 2f / 3f
                        val prev = anchors.lastOrNull()
                        if (prev != null && anchors.isNotEmpty()) { anchors[anchors.lastIndex] = prev.copy(outX = c1x, outY = c1y, mode = AnchorMode.SMOOTH) }
                        addAnchor(px, py)
                        anchors[anchors.lastIndex] = anchors.last().copy(inX = c2x, inY = c2y, mode = AnchorMode.SMOOTH)
                        lastQCtrl = Pair(qx, qy)
                        cx = px; cy = py
                    }
                    "A" -> {
                        val n = nextNums(7)
                        if (n.size < 7) break
                        val ex = if (rel) cx + n[5] else n[5]
                        val ey = if (rel) cy + n[6] else n[6]
                        val segs = arcToCubic(cx, cy, n[0], n[1], n[2], n[3].toInt(), n[4].toInt(), ex, ey)
                        for (s in segs) {
                            val prev = anchors.lastOrNull()
                            if (prev != null && anchors.isNotEmpty()) { anchors[anchors.lastIndex] = prev.copy(outX = s[0], outY = s[1], mode = AnchorMode.SMOOTH) }
                            addAnchor(s[4], s[5])
                            anchors[anchors.lastIndex] = anchors.last().copy(inX = s[2], inY = s[3], mode = AnchorMode.SMOOTH)
                        }
                        cx = ex; cy = ey
                        lastQCtrl = null
                    }
                    "Z" -> {
                        closed = true
                        cx = sx; cy = sy
                        lastQCtrl = null
                    }
                    else -> i++
                }
            }
            if (anchors.isNotEmpty()) subpaths.add(Pair(anchors.toMutableList(), closed))
            return subpaths
        }
        fun walk(el: org.w3c.dom.Element, m: Mat, groupOpacity: Float, ctxFill: String? = null, ctxStroke: String? = null, ctxSw: Float? = null, depth: Int = 0) {
            val tag = el.tagName.lowercase()
            if (SKIP_TAGS.contains(tag)) return
            val elM = matMul(m, parseTransform(el.getAttribute("transform")))
            val paints = resolvePaint(el)
            val opacity = (groupOpacity * (el.getAttribute("opacity").toFloatOrNull() ?: 1f)).coerceIn(0f, 1f)
            val fillRaw = paints.first?.takeIf { it != "inherit" } ?: ctxFill
            val strokeRaw = paints.second?.takeIf { it != "inherit" } ?: ctxStroke
            val swRaw = paints.third ?: ctxSw
            val fillV = if (fillRaw.isNullOrBlank() || fillRaw == "none") "transparent" else fillRaw
            val strokeV = if (strokeRaw.isNullOrBlank() || strokeRaw == "none") "transparent" else strokeRaw
            val swV = if (strokeV != "transparent") maxOf(1f, swRaw ?: 0f) else 0f

            if (tag == "use") {
                if (depth > 10) return
                val href = el.getAttribute("href").takeIf { it.isNotBlank() }
                    ?: el.getAttributeNS("http://www.w3.org/1999/xlink", "href").takeIf { it.isNotBlank() }
                    ?: el.getAttribute("xlink:href").takeIf { it.isNotBlank() }
                if (href != null && href.startsWith("#")) {
                    val ref = idMap[href.substring(1)]
                    if (ref != null && ref !== el) {
                        val ux = el.getAttribute("x").toFloatOrNull() ?: 0f
                        val uy = el.getAttribute("y").toFloatOrNull() ?: 0f
                        val useM = matMul(elM, Mat(1f, 0f, 0f, 1f, ux, uy))
                        walk(ref, useM, opacity, fillV, strokeV, swRaw, depth + 1)
                    }
                }
                return
            }

            if (tag == "g" || tag == "svg" || tag == "a" || tag == "switch" || tag == "symbol") {
                val kids = el.childNodes
                for (k in 0 until kids.length) {
                    val node = kids.item(k)
                    if (node is org.w3c.dom.Element) walk(node, elM, opacity, fillV, strokeV, swRaw, depth)
                }
                return
            }

            when (tag) {
                "path" -> {
                    val d = el.getAttribute("d")
                    if (d.isBlank()) return
                    val subpaths = svgPathDToSubpaths(d).map { sub ->
                        val pts = sub.first.map { a ->
                            val p = matPt(elM, a.x, a.y)
                            val pi = matPt(elM, a.inX, a.inY)
                            val po = matPt(elM, a.outX, a.outY)
                            a.copy(x = p.first, y = p.second, inX = pi.first, inY = pi.second, outX = po.first, outY = po.second)
                        }
                        sub.second to pts
                    }.filter { it.second.size >= 2 }
                    if (subpaths.isEmpty()) return
                    val baseName = el.getAttribute("id").takeIf { it.isNotBlank() }
                    var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY
                    var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
                    for ((_, pts) in subpaths) for (a in pts) {
                        minX = minOf(minX, a.x); maxX = maxOf(maxX, a.x); minY = minOf(minY, a.y); maxY = maxOf(maxY, a.y)
                    }
                    val x0 = minX; val y0 = minY
                    val w = maxOf(12f, maxX - minX); val h = maxOf(12f, maxY - minY)
                    fun local(pts: List<PathAnchor>) = pts.map { a ->
                        a.copy(x = a.x - x0, y = a.y - y0, inX = a.inX - x0, inY = a.inY - y0, outX = a.outX - x0, outY = a.outY - y0)
                    }
                    // One node keeps all subpaths of this <path>: contours stay unjoined, and a nested
                    // contour still cuts a hole through its parent instead of filling over it.
                    val mainIdx = subpaths.indices.maxByOrNull { idx ->
                        val pts = subpaths[idx].second
                        (pts.maxOf { it.x } - pts.minOf { it.x }) * (pts.maxOf { it.y } - pts.minOf { it.y })
                    } ?: 0
                    val main = subpaths[mainIdx]
                    val extras = subpaths.filterIndexed { idx, _ -> idx != mainIdx }.map { local(it.second) }
                    val hasFill = fillV != "transparent"
                    val anyClosed = subpaths.any { it.first }
                    pushNodeWithProps(el, SceneNode(
                        id = VectorMath.uid("svg"),
                        name = baseName ?: "Vector Path ${seq + 1}",
                        type = NodeType.PATH,
                        x = x0, y = y0, width = w, height = h,
                        fill = FillValue(fillV),
                        strokeHex = strokeV,
                        strokeWidth = swV,
                        opacity = opacity,
                        anchors = local(main.second),
                        anchorsModified = true,
                        closed = if (subpaths.size > 1) (hasFill || anyClosed) else main.first,
                        extraContours = extras.takeIf { it.isNotEmpty() },
                        evenOddFill = extras.isNotEmpty() && resolveFillRule(el) == "evenodd"
                    ))
                }
                "rect" -> {
                    val rx0 = el.getAttribute("x").toFloatOrNull() ?: 0f
                    val ry0 = el.getAttribute("y").toFloatOrNull() ?: 0f
                    val rw = el.getAttribute("width").toFloatOrNull() ?: 0f
                    val rh = el.getAttribute("height").toFloatOrNull() ?: 0f
                    if (rw <= 0 || rh <= 0) return
                    val rcorr = el.getAttribute("rx").toFloatOrNull() ?: 0f
                    val name = el.getAttribute("id").takeIf { it.isNotBlank() } ?: "SVG Rect ${seq + 1}"
                    if (axisAligned(elM)) {
                        val p = matPt(elM, rx0, ry0)
                        val ax = Math.abs(elM.a); val ay = Math.abs(elM.d)
                        val x0 = if (elM.a < 0) p.first - ax * rw else p.first
                        val y0 = if (elM.d < 0) p.second - ay * rh else p.second
                        pushNodeWithProps(el, SceneNode(
                            id = VectorMath.uid("svg"),
                            name = name,
                            type = NodeType.RECT,
                            x = x0, y = y0,
                            width = maxOf(12f, ax * rw),
                            height = maxOf(12f, ay * rh),
                            cornerRadius = (rcorr * minOf(ax, ay)),
                            fill = FillValue(fillV),
                            strokeHex = strokeV,
                            strokeWidth = swV,
                            opacity = opacity
                        ))
                    } else {
                        val corners = listOf(
                            matPt(elM, rx0, ry0),
                            matPt(elM, rx0 + rw, ry0),
                            matPt(elM, rx0 + rw, ry0 + rh),
                            matPt(elM, rx0, ry0 + rh)
                        )
                        val anchors = corners.map { pt ->
                            PathAnchor(VectorMath.uid("a"), pt.first, pt.second, pt.first, pt.second, pt.first, pt.second, AnchorMode.CORNER)
                        }.toMutableList()
                        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY
                        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
                        for (a in anchors) { minX = minOf(minX, a.x); maxX = maxOf(maxX, a.x); minY = minOf(minY, a.y); maxY = maxOf(maxY, a.y) }
                        val x0 = minX; val y0 = minY
                        val w = maxOf(12f, maxX - minX); val h = maxOf(12f, maxY - minY)
                        val newAnchors = anchors.map { a -> a.copy(x = a.x - x0, y = a.y - y0, inX = a.inX - x0, inY = a.inY - y0, outX = a.outX - x0, outY = a.outY - y0) }
                        pushNodeWithProps(el, SceneNode(
                            id = VectorMath.uid("svg"),
                            name = name,
                            type = NodeType.PATH,
                            x = x0, y = y0, width = w, height = h,
                            fill = FillValue(fillV),
                            strokeHex = strokeV,
                            strokeWidth = swV,
                            opacity = opacity,
                            anchors = newAnchors,
                            anchorsModified = true,
                            closed = true
                        ))
                    }
                }
                "circle", "ellipse" -> {
                    val cxx = el.getAttribute("cx").toFloatOrNull() ?: 0f
                    val cyy = el.getAttribute("cy").toFloatOrNull() ?: 0f
                    val rr = if (tag == "circle") (el.getAttribute("r").toFloatOrNull() ?: 0f) else 0f
                    val rxx = if (tag == "circle") rr else (el.getAttribute("rx").toFloatOrNull() ?: 0f)
                    val ryy = if (tag == "circle") rr else (el.getAttribute("ry").toFloatOrNull() ?: rxx)
                    if (rxx <= 0 || ryy <= 0) return
                    val name = el.getAttribute("id").takeIf { it.isNotBlank() } ?: "SVG Ellipse ${seq + 1}"
                    if (axisAligned(elM)) {
                        val p = matPt(elM, cxx, cyy)
                        pushNodeWithProps(el, SceneNode(
                            id = VectorMath.uid("svg"),
                            name = name,
                            type = NodeType.ELLIPSE,
                            x = p.first - Math.abs(elM.a) * rxx,
                            y = p.second - Math.abs(elM.d) * ryy,
                            width = maxOf(12f, 2 * Math.abs(elM.a) * rxx),
                            height = maxOf(12f, 2 * Math.abs(elM.d) * ryy),
                            fill = FillValue(fillV),
                            strokeHex = strokeV,
                            strokeWidth = swV,
                            opacity = opacity
                        ))
                    } else {
                        val k = 0.5522847498f
                        fun pt(ax: Float, ay: Float) = matPt(elM, cxx + ax, cyy + ay)
                        val anchors = mutableListOf<PathAnchor>()
                        val p0 = pt(rxx, 0f); val ip0 = pt(rxx, -ryy * k); val op0 = pt(rxx, ryy * k)
                        anchors.add(PathAnchor(VectorMath.uid("a"), p0.first, p0.second, ip0.first, ip0.second, op0.first, op0.second, AnchorMode.SMOOTH))
                        val p1 = pt(0f, ryy); val ip1 = pt(rxx * k, ryy); val op1 = pt(-rxx * k, ryy)
                        anchors.add(PathAnchor(VectorMath.uid("a"), p1.first, p1.second, ip1.first, ip1.second, op1.first, op1.second, AnchorMode.SMOOTH))
                        val p2 = pt(-rxx, 0f); val ip2 = pt(-rxx, ryy * k); val op2 = pt(-rxx, -ryy * k)
                        anchors.add(PathAnchor(VectorMath.uid("a"), p2.first, p2.second, ip2.first, ip2.second, op2.first, op2.second, AnchorMode.SMOOTH))
                        val p3 = pt(0f, -ryy); val ip3 = pt(-rxx * k, -ryy); val op3 = pt(rxx * k, -ryy)
                        anchors.add(PathAnchor(VectorMath.uid("a"), p3.first, p3.second, ip3.first, ip3.second, op3.first, op3.second, AnchorMode.SMOOTH))
                        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY
                        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
                        for (a in anchors) { minX = minOf(minX, a.x); maxX = maxOf(maxX, a.x); minY = minOf(minY, a.y); maxY = maxOf(maxY, a.y) }
                        val x0 = minX; val y0 = minY
                        val w = maxOf(12f, maxX - minX); val h = maxOf(12f, maxY - minY)
                        val newAnchors = anchors.map { a -> a.copy(x = a.x - x0, y = a.y - y0, inX = a.inX - x0, inY = a.inY - y0, outX = a.outX - x0, outY = a.outY - y0) }
                        pushNodeWithProps(el, SceneNode(
                            id = VectorMath.uid("svg"),
                            name = name,
                            type = NodeType.PATH,
                            x = x0, y = y0, width = w, height = h,
                            fill = FillValue(fillV),
                            strokeHex = strokeV,
                            strokeWidth = swV,
                            opacity = opacity,
                            anchors = newAnchors,
                            anchorsModified = true,
                            closed = true
                        ))
                    }
                }
                "line" -> {
                    val x1 = el.getAttribute("x1").toFloatOrNull() ?: 0f
                    val y1 = el.getAttribute("y1").toFloatOrNull() ?: 0f
                    val x2 = el.getAttribute("x2").toFloatOrNull() ?: 0f
                    val y2 = el.getAttribute("y2").toFloatOrNull() ?: 0f
                    val p1 = matPt(elM, x1, y1)
                    val p2 = matPt(elM, x2, y2)
                    pushNodeWithProps(el, SceneNode(
                        id = VectorMath.uid("svg"),
                        name = el.getAttribute("id").takeIf { it.isNotBlank() } ?: "SVG Line ${seq + 1}",
                        type = NodeType.LINE,
                        x = minOf(p1.first, p2.first),
                        y = minOf(p1.second, p2.second),
                        width = maxOf(12f, Math.abs(p2.first - p1.first)),
                        height = maxOf(4f, Math.abs(p2.second - p1.second)),
                        fill = FillValue("transparent"),
                        strokeHex = if (strokeV != "transparent") strokeV else fillV,
                        strokeWidth = maxOf(2f, swRaw ?: 3f),
                        opacity = opacity
                    ))
                }
                "polygon", "polyline" -> {
                    val rawPts = el.getAttribute("points")
                    val nums = NUMBER_RE.findAll(rawPts).mapNotNull { it.value.toFloatOrNull() }.toList()
                    if (nums.size >= 4) {
                        val anchors = mutableListOf<PathAnchor>()
                        for (k in 0 until nums.size - 1 step 2) {
                            val pt = matPt(elM, nums[k], nums[k + 1])
                            anchors.add(PathAnchor(VectorMath.uid("a"), pt.first, pt.second, pt.first, pt.second, pt.first, pt.second, AnchorMode.CORNER))
                        }
                        val isPolygon = tag == "polygon"
                        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY
                        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
                        for (a in anchors) { minX = minOf(minX, a.x); maxX = maxOf(maxX, a.x); minY = minOf(minY, a.y); maxY = maxOf(maxY, a.y) }
                        val x0 = minX; val y0 = minY
                        val w = maxOf(8f, maxX - minX); val h = maxOf(8f, maxY - minY)
                        val newAnchors = anchors.map { a -> a.copy(x = a.x - x0, y = a.y - y0, inX = a.inX - x0, inY = a.inY - y0, outX = a.outX - x0, outY = a.outY - y0) }
                        pushNodeWithProps(el, SceneNode(
                            id = VectorMath.uid("svg"),
                            name = el.getAttribute("id").takeIf { it.isNotBlank() } ?: "SVG Shape ${seq + 1}",
                            type = NodeType.PATH,
                            x = x0, y = y0, width = w, height = h,
                            fill = FillValue(fillV),
                            strokeHex = strokeV,
                            strokeWidth = swV,
                            opacity = opacity,
                            anchors = newAnchors,
                            anchorsModified = true,
                            closed = isPolygon
                        ))
                    }
                }
                "text" -> {
                    val x = el.getAttribute("x").toFloatOrNull() ?: 40f
                    val y = el.getAttribute("y").toFloatOrNull() ?: 60f
                    val fontSize = (el.getAttribute("font-size").replace("px", "").toFloatOrNull() ?: 20f) * if (axisAligned(elM)) Math.abs(elM.a) else 1f
                    val fs = maxOf(4f, fontSize)
                    val content = el.textContent?.trim()?.ifBlank { "SVG Text" } ?: "SVG Text"
                    val p = matPt(elM, x, y)
                    pushNodeWithProps(el, SceneNode(
                        id = VectorMath.uid("svg"),
                        name = content.take(20).ifBlank { "SVG Text ${seq + 1}" },
                        type = NodeType.TEXT,
                        x = p.first,
                        y = p.second - fs,
                        width = maxOf(60f, content.length * fs * 0.6f),
                        height = (fs * 1.4f),
                        fill = FillValue(fillV),
                        strokeHex = "transparent",
                        strokeWidth = 0f,
                        opacity = opacity,
                        text = content,
                        fontSize = fs,
                        fontWeight = 700
                    ))
                }
            }
        }

        // Map viewBox coordinates to the SVG viewport (uniform meet, centred).
        var rootM = IDENT
        val vbParts = svgEl.getAttribute("viewBox").trim().split(VIEWBOX_SPLIT_RE).mapNotNull { it.toFloatOrNull() }
        if (vbParts.size >= 4 && vbParts[2] > 0f && vbParts[3] > 0f) {
            fun parseDim(raw: String?): Float? {
                if (raw.isNullOrBlank() || raw.contains("%")) return null
                return SIMPLE_NUMBER_RE.find(raw)?.value?.toFloatOrNull()
            }
            val vpW = parseDim(svgEl.getAttribute("width")) ?: vbParts[2]
            val vpH = parseDim(svgEl.getAttribute("height")) ?: vbParts[3]
            val s = minOf(vpW / vbParts[2], vpH / vbParts[3])
            val offX = (vpW - vbParts[2] * s) / 2f
            val offY = (vpH - vbParts[3] * s) / 2f
            rootM = Mat(s, 0f, 0f, s, offX - vbParts[0] * s, offY - vbParts[1] * s)
        }

        walk(svgEl, rootM, 1f, null, null, null, 0)
        return nodes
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
        PLUGIN_CREATE_RE.findAll(script).forEach { m ->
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

    internal const val TOTAL_FETCH_TIMEOUT_MS: Long = 15_000L
    private const val FETCH_CONNECT_TIMEOUT_MS = 9_000
    private const val FETCH_READ_TIMEOUT_MS = 9_000
    private const val MAX_FETCH_REDIRECTS = 5
    private const val FETCH_REJECTED_MESSAGE = "Enter an https:// GitHub, raw JSON/SVG, or Figma plugin link."
    private const val FETCH_TIMEOUT_MESSAGE = "The link took too long to respond."

    // Only these hosts can be fetched, directly or through a redirect.
    private val ALLOWED_FETCH_HOSTS = setOf(
        "github.com",
        "www.github.com",
        "raw.githubusercontent.com",
        "gist.github.com",
        "gist.githubusercontent.com",
        "figma.com",
        "www.figma.com"
    )

    internal data class FetchResponse(
        val status: Int,
        val location: String? = null,
        val body: InputStream? = null,
        val close: () -> Unit = {}
    )

    internal fun interface FetchTransport {
        fun get(url: URL, connectTimeoutMs: Int, readTimeoutMs: Int): FetchResponse
    }

    internal sealed class FetchUrlCheck {
        data class Allowed(val url: String) : FetchUrlCheck()
        data class Rejected(val reason: String) : FetchUrlCheck()
    }

    private val urlConnectionTransport = FetchTransport { url, connectTimeoutMs, readTimeoutMs ->
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "GET"
            // Redirects are handled by hand so each hop can be checked first.
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "InkStudio-Android/1.0")
        }
        try {
            val status = conn.responseCode
            val location = conn.getHeaderField("Location")
            val body = if (status in 200..299) conn.inputStream else {
                runCatching { conn.errorStream?.close() }
                null
            }
            FetchResponse(status, location, body, close = { conn.disconnect() })
        } catch (e: Throwable) {
            conn.disconnect()
            throw e
        }
    }

    /** True for localhost, loopback, link-local, private network and other local-only addresses. */
    private fun isLocalOrPrivateHost(host: String): Boolean {
        val h = host.lowercase().trimEnd('.')
        if (h == "localhost" || h.endsWith(".localhost") || h.endsWith(".local")) return true
        if (h.startsWith("[") && h.endsWith("]")) {
            val ip = h.substring(1, h.length - 1)
            return ip == "::1" || ip == "::" || ip.startsWith("fe80:") || ip.startsWith("fc") || ip.startsWith("fd") ||
                ip.startsWith("::ffff:127.") || ip.startsWith("::ffff:10.") || ip.startsWith("::ffff:192.168.") ||
                ip.startsWith("::ffff:172.") || ip.startsWith("::ffff:169.254.")
        }
        val parts = h.split('.')
        if (parts.size == 4 && parts.all { p -> p.isNotEmpty() && p.all { it.isDigit() } }) {
            val a = parts[0].toIntOrNull() ?: return false
            val b = parts[1].toIntOrNull() ?: return false
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
            if (a == 169 && b == 254) return true
        }
        return false
    }

    /** Returns the normalized URL to fetch, or a rejection with a plain message. */
    internal fun checkFetchUrl(raw: String): FetchUrlCheck {
        val trimmed = raw.trim()
        val parsed = try {
            URL(trimmed)
        } catch (_: Throwable) {
            return FetchUrlCheck.Rejected(FETCH_REJECTED_MESSAGE)
        }
        val protocol = parsed.protocol?.lowercase()
        if (protocol != "https") {
            return FetchUrlCheck.Rejected(
                if (protocol == "http") "Only https:// links are allowed." else FETCH_REJECTED_MESSAGE
            )
        }
        val host = parsed.host?.lowercase()?.trimEnd('.')
        if (host.isNullOrEmpty()) return FetchUrlCheck.Rejected(FETCH_REJECTED_MESSAGE)
        if (isLocalOrPrivateHost(host)) {
            return FetchUrlCheck.Rejected("Local and private network links are not allowed.")
        }
        if (parsed.port != -1 && parsed.port != 443) {
            return FetchUrlCheck.Rejected("Only the standard https port is allowed.")
        }
        if (host !in ALLOWED_FETCH_HOSTS) {
            return FetchUrlCheck.Rejected("That host is not allowed. Use a GitHub, raw JSON/SVG, or Figma link.")
        }
        val normalized = normalizeGithubToRaw(trimmed)
        val normalizedHost = try {
            URL(normalized).host?.lowercase()?.trimEnd('.')
        } catch (_: Throwable) {
            null
        }
        if (normalizedHost == null || normalizedHost !in ALLOWED_FETCH_HOSTS) {
            return FetchUrlCheck.Rejected("That host is not allowed. Use a GitHub, raw JSON/SVG, or Figma link.")
        }
        return FetchUrlCheck.Allowed(normalized)
    }

    /** Fails a read when the whole fetch has passed its total deadline. */
    private class DeadlineInputStream(
        private val inner: InputStream,
        private val deadlineNanos: Long
    ) : InputStream() {
        private fun checkDeadline() {
            if (System.nanoTime() >= deadlineNanos) throw SocketTimeoutException(FETCH_TIMEOUT_MESSAGE)
        }
        override fun read(): Int {
            checkDeadline()
            return inner.read()
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            checkDeadline()
            return inner.read(b, off, len)
        }
        override fun close() = inner.close()
    }

    suspend fun importFromUrl(rawUrl: String): ImportUrlResult =
        importFromUrl(rawUrl, TOTAL_FETCH_TIMEOUT_MS, urlConnectionTransport)

    internal suspend fun importFromUrl(
        rawUrl: String,
        totalTimeoutMs: Long,
        transport: FetchTransport
    ): ImportUrlResult = withContext(Dispatchers.IO) {
        val deadlineNanos = System.nanoTime() + totalTimeoutMs.coerceAtLeast(1L) * 1_000_000L
        try {
            fetchWithRedirects(rawUrl, deadlineNanos, transport)
        } catch (_: SocketTimeoutException) {
            ImportUrlResult(null, emptyList(), FETCH_TIMEOUT_MESSAGE)
        } catch (e: Throwable) {
            if (System.nanoTime() >= deadlineNanos) {
                ImportUrlResult(null, emptyList(), FETCH_TIMEOUT_MESSAGE)
            } else {
                ImportUrlResult(null, emptyList(), e.message ?: "Unable to fetch remote link")
            }
        }
    }

    private fun fetchWithRedirects(
        rawUrl: String,
        deadlineNanos: Long,
        transport: FetchTransport
    ): ImportUrlResult {
        val checked = checkFetchUrl(rawUrl)
        if (checked is FetchUrlCheck.Rejected) return ImportUrlResult(null, emptyList(), checked.reason)
        var currentUrl = (checked as FetchUrlCheck.Allowed).url
        var hops = 0
        while (true) {
            val remaining = (deadlineNanos - System.nanoTime()) / 1_000_000L
            if (remaining <= 0L) return ImportUrlResult(null, emptyList(), FETCH_TIMEOUT_MESSAGE)
            val url = URL(currentUrl)
            val connectBudget = minOf(FETCH_CONNECT_TIMEOUT_MS.toLong(), remaining).toInt().coerceAtLeast(1)
            val readBudget = minOf(FETCH_READ_TIMEOUT_MS.toLong(), remaining).toInt().coerceAtLeast(1)
            val response = transport.get(url, connectBudget, readBudget)
            try {
                if (response.status in 300..399 && response.status != 304) {
                    val location = response.location?.trim()
                    if (location.isNullOrEmpty()) {
                        return ImportUrlResult(null, emptyList(), "Remote server sent a redirect without a location.")
                    }
                    if (hops >= MAX_FETCH_REDIRECTS) {
                        return ImportUrlResult(null, emptyList(), "Too many redirects.")
                    }
                    val next = try {
                        URL(url, location).toString()
                    } catch (_: Throwable) {
                        return ImportUrlResult(null, emptyList(), "Remote server sent a bad redirect.")
                    }
                    when (val hop = checkFetchUrl(next)) {
                        is FetchUrlCheck.Rejected -> return ImportUrlResult(null, emptyList(), hop.reason)
                        is FetchUrlCheck.Allowed -> currentUrl = hop.url
                    }
                    hops++
                    continue
                }
                if (response.status !in 200..299) {
                    return ImportUrlResult(null, emptyList(), "Remote server returned HTTP ${response.status}")
                }
                val stream = response.body
                    ?: return ImportUrlResult(null, emptyList(), "Remote server returned an empty response.")
                // Stop reading at the limit so a huge or endless response cannot exhaust memory.
                val body = DeadlineInputStream(stream, deadlineNanos).use {
                    com.example.inkstudio.data.ImportLimits.readCharsWithLimit(
                        it,
                        com.example.inkstudio.data.ImportLimits.MAX_FETCH_CHARS
                    )
                }
                val targetUrl = currentUrl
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
                    sourceUrl = rawUrl.trim(),
                    kind = if (nodes.isNotEmpty()) "asset" else "script",
                    description = "Fetched from ${URL(targetUrl).host}",
                    rawPayload = body,
                    codeJs = if (!body.trimStart().startsWith("<")) body else null,
                    fetchedAt = System.currentTimeMillis()
                )
                return ImportUrlResult(plugin, nodes)
            } finally {
                response.close()
            }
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
