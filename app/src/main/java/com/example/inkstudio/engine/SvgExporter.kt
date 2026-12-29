package com.example.inkstudio.engine

import com.example.inkstudio.data.DeviceCutoutType
import com.example.inkstudio.data.DeviceFrame
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.engine.CornerMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.PathAnchor
import com.example.inkstudio.model.RadialGradientFill
import com.example.inkstudio.model.GradientStop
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
        val images: Map<String, SvgImage> = emptyMap(),
        /** Phase G5: all document pages, so master objects are placed on this board. */
        val artboards: List<Artboard> = emptyList(),
        /** Phase G5: 1-based page number for the {page} token; 0 leaves the token as written. */
        val pageNumber: Int = 0
    )

    fun build(artboard: Artboard, nodes: List<SceneNode>, options: Options = Options()): String {
        val defs = StringBuilder()
        val body = StringBuilder()

        // Phase G5: own nodes plus the master objects that show on this board (shifted into it).
        val placed = if (options.artboards.isNotEmpty()) {
            com.example.inkstudio.data.MasterPages.placedOn(nodes, options.artboards, artboard.id)
        } else {
            nodes.mapNotNull { node ->
                val owner = node.artboardId.ifBlank { artboard.id }
                if (owner == artboard.id) com.example.inkstudio.data.MasterPages.Placed(node) else null
            }
        }
        placed.forEachIndexed { index, p ->
            val raw = p.node
            if (!raw.visible) return@forEachIndexed
            val node = if (p.master) raw.copy(x = raw.x + p.dx, y = raw.y + p.dy) else raw
            val eval = MotionEngine.evaluateNodeAtTime(node, options.timeMs, index)
            body.append(renderNode(node, eval, options, defs, index))
        }

        val frame = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)
        if (frame != null) return buildDeviceSvg(artboard, frame, body.toString(), defs, options)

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

    /**
     * One file with every artboard (Stage 9c). Each board sits in its own
     * `<g id="board-<slug>">` group placed by [ExportLayout], start board first.
     * The board's own viewBox origin is removed with a translate so its world
     * coordinates land at the layout offset.
     */
    fun buildAll(
        artboards: List<Artboard>,
        nodes: List<SceneNode>,
        options: Options = Options(),
        activeArtboardId: String = artboards.firstOrNull()?.id.orEmpty(),
        imagesByBoard: Map<String, Map<String, SvgImage>> = emptyMap(),
        scale: Int = 1,
        gap: Float = ExportLayout.DEFAULT_GAP
    ): String {
        require(artboards.isNotEmpty()) { "No artboards to export" }
        val layout = ExportLayout.layout(artboards, activeArtboardId, scale, gap)
        val usedIds = HashMap<String, Int>()
        val groups = StringBuilder()
        layout.placements.forEachIndexed { index, place ->
            val board = artboards.first { it.id == place.artboardId }
            val boardOptions = (if (imagesByBoard.isEmpty()) options else options.copy(images = imagesByBoard[board.id].orEmpty()))
                .copy(
                    artboards = artboards,
                    pageNumber = artboards.indexOfFirst { it.id == board.id } + 1
                )
            val single = build(board, nodes, boardOptions)
            val inner = single.substring(single.indexOf('>').coerceAtLeast(-1) + 1).substringBeforeLast("</svg>")
                .replace("device-screen-clip", "device-screen-clip-$index")
            val viewBox = Regex("viewBox=\"([^\"]+)\"").find(single)?.groupValues?.getOrNull(1)?.trim()?.split(Regex("\\s+"))
            val originX = viewBox?.getOrNull(0)?.toFloatOrNull() ?: board.x
            val originY = viewBox?.getOrNull(1)?.toFloatOrNull() ?: board.y
            val baseSlug = slug(board.name)
            val count = (usedIds[baseSlug] ?: 0) + 1
            usedIds[baseSlug] = count
            val groupId = if (count == 1) "board-$baseSlug" else "board-$baseSlug-$count"
            groups.append("<g id=\"$groupId\" transform=\"translate(${place.x} ${place.y}) translate(${num(-originX)} ${num(-originY)})\">")
            groups.append(inner)
            groups.append("</g>")
        }
        return buildString {
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" ")
            append("width=\"${layout.width}\" height=\"${layout.height}\" ")
            append("viewBox=\"0 0 ${layout.width} ${layout.height}\">")
            append("<title>${escape(artboards.first().name)} · all boards</title>")
            append(groups)
            append("</svg>")
        }
    }

    /** Device export: expand the viewBox to the frame, clip content to the screen, draw the chrome on top. */
    private fun buildDeviceSvg(
        artboard: Artboard,
        frame: DeviceFrame,
        body: String,
        defs: StringBuilder,
        options: Options
    ): String {
        val m = DeviceFrames.margins(frame)
        val topR = frame.screenRadiusTop ?: frame.screenRadius
        val clipId = "device-screen-clip"
        val screenPath = roundedRectPath(
            artboard.x, artboard.y, artboard.width, artboard.height,
            topR, topR, frame.screenRadius, frame.screenRadius
        )
        defs.append("<clipPath id=\"$clipId\"><path d=\"$screenPath\"/></clipPath>")
        val explicit = artboard.backgroundHex
            .takeUnless { it.isBlank() || it.equals("transparent", true) }
        val screenFill = when {
            options.includeBackground -> DeviceFrames.screenFillHex(artboard.backgroundHex, themeDark = false)
            explicit != null -> explicit
            else -> null
        }
        val background = if (screenFill != null) {
            "<rect x=\"${num(artboard.x)}\" y=\"${num(artboard.y)}\" width=\"${num(artboard.width)}\" " +
                "height=\"${num(artboard.height)}\" fill=\"${color(screenFill)}\"/>"
        } else ""
        val viewW = artboard.width + m.left + m.right
        val viewH = artboard.height + m.top + m.bottom
        return buildString {
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" ")
            append("width=\"${num(viewW)}\" height=\"${num(viewH)}\" ")
            append("viewBox=\"${num(artboard.x - m.left)} ${num(artboard.y - m.top)} ${num(viewW)} ${num(viewH)}\">")
            append("<title>${escape(artboard.name)}</title>")
            append("<defs>$defs</defs>")
            append("<g clip-path=\"url(#$clipId)\">$background$body</g>")
            append(deviceFrameMarkup(artboard, frame))
            append("</svg>")
        }
    }

    private fun deviceFrameMarkup(artboard: Artboard, frame: DeviceFrame): String {
        val x = artboard.x
        val y = artboard.y
        val w = artboard.width
        val h = artboard.height
        val b = frame.bezel
        val bb = frame.bezelBottom
        val bodyFill = color(frame.body)
        val rimEdge = color(frame.rimEdge)
        val glass = color(frame.glass)
        val cx = x + w / 2f
        val hinge = frame.hinge
        val topR = frame.screenRadiusTop ?: frame.screenRadius
        val outerTopR = topR + b
        val outerBottomR = frame.screenRadius + b
        val outerX = x - b
        val outerY = y - b
        val outerW = w + 2f * b
        val outerH = h + b + bb
        val glassX = outerX + frame.rim
        val glassY = outerY + frame.rim
        val glassW = outerW - 2f * frame.rim
        val glassH = outerH - 2f * frame.rim
        val glassTopR = max(1f, outerTopR - frame.rim)
        val glassBottomR = max(1f, outerBottomR - frame.rim)

        return buildString {
            frame.base?.let { base ->
                val lidBottom = y + h + bb
                val deckY = lidBottom + base.thickness
                val deckW = w + 2f * b + 2f * base.spread
                val deckX = x - b - base.spread
                val hingeW = (w + 2f * b) * 0.78f
                append("<rect x=\"${num(cx - hingeW / 2f)}\" y=\"${num(lidBottom - 1f)}\" width=\"${num(hingeW)}\" height=\"${num(base.thickness + 2f)}\" rx=\"${num((base.thickness + 2f) / 2f)}\" fill=\"#1B1C1F\"/>")
                append("<rect x=\"${num(deckX)}\" y=\"${num(deckY)}\" width=\"${num(deckW)}\" height=\"${num(base.height)}\" rx=\"16\" fill=\"$bodyFill\" stroke=\"$rimEdge\" stroke-width=\"1\"/>")
                append("<rect x=\"${num(cx - 70f)}\" y=\"${num(deckY - 1f)}\" width=\"140\" height=\"9\" rx=\"4.5\" fill=\"#000000\" fill-opacity=\"0.2\"/>")
                append("<rect x=\"${num(cx - base.trackpadWidth / 2f)}\" y=\"${num(deckY + (base.height - base.trackpadHeight) / 2f + 3f)}\" width=\"${num(base.trackpadWidth)}\" height=\"${num(base.trackpadHeight)}\" rx=\"6\" fill=\"#000000\" fill-opacity=\"0.1\" stroke=\"$rimEdge\" stroke-width=\"0.8\"/>")
                append("<rect x=\"${num(deckX)}\" y=\"${num(deckY + base.height)}\" width=\"${num(deckW)}\" height=\"3\" rx=\"1.5\" fill=\"#000000\" fill-opacity=\"0.3\"/>")
            }
            if (hinge > 0f) {
                append("<rect x=\"${num(x - b - hinge + 0.5f)}\" y=\"${num(y - b + 2f)}\" width=\"${num(hinge + 1.5f)}\" height=\"${num(h + b + bb - 4f)}\" rx=\"${num(min(hinge / 2f + 1f, 6f))}\" fill=\"$bodyFill\" stroke=\"$rimEdge\" stroke-width=\"0.8\"/>")
            }
            val outerPath = roundedRectPath(outerX, outerY, outerW, outerH, outerTopR, outerTopR, outerBottomR, outerBottomR)
            val glassPath = roundedRectPath(glassX, glassY, glassW, glassH, glassTopR, glassTopR, glassBottomR, glassBottomR)
            val screenPath = roundedRectPath(x, y, w, h, topR, topR, frame.screenRadius, frame.screenRadius)
            append("<path d=\"$outerPath $glassPath\" fill-rule=\"evenodd\" fill=\"$bodyFill\"/>")
            append("<path d=\"$outerPath\" fill=\"none\" stroke=\"$rimEdge\" stroke-width=\"1.2\"/>")
            append("<path d=\"$glassPath $screenPath\" fill-rule=\"evenodd\" fill=\"$glass\"/>")
            frame.buttons.forEach { btn ->
                val out = DeviceFrames.BUTTON_OUT + 1.5f
                val vertical = btn.side != "top"
                val bx = when (btn.side) {
                    "left" -> x - b - DeviceFrames.BUTTON_OUT - hinge + 1f
                    "right" -> x + w + b - 1.5f
                    else -> x + btn.offset
                }
                val by = if (btn.side == "top") y - b - DeviceFrames.BUTTON_OUT + 1f else y + btn.offset
                val bw = if (vertical) out else btn.length
                val bh = if (vertical) btn.length else out
                append("<rect x=\"${num(bx)}\" y=\"${num(by)}\" width=\"${num(bw)}\" height=\"${num(bh)}\" rx=\"${num(min(2.4f, btn.length / 2f))}\" fill=\"$bodyFill\" stroke=\"$rimEdge\" stroke-width=\"0.8\"/>")
            }
            val cut = frame.cutout
            when (cut.type) {
                DeviceCutoutType.ISLAND -> {
                    append("<rect x=\"${num(cx - cut.width / 2f)}\" y=\"${num(y + cut.top)}\" width=\"${num(cut.width)}\" height=\"${num(cut.height)}\" rx=\"${num(cut.radius)}\" fill=\"#000000\"/>")
                    val lensX = cx + cut.width * 0.28f
                    val lensY = y + cut.top + cut.height / 2f
                    append("<circle cx=\"${num(lensX)}\" cy=\"${num(lensY)}\" r=\"5\" fill=\"#12151C\" stroke=\"#262A33\" stroke-width=\"1\"/>")
                }
                DeviceCutoutType.NOTCH -> {
                    val left = cx - cut.width / 2f
                    val top = y - 0.5f
                    val notchH = cut.height + 0.5f
                    val rr = min(cut.radius, min(cut.width / 2f, notchH))
                    append("<path d=\"M ${num(left)} ${num(top)} H ${num(left + cut.width)} V ${num(top + notchH - rr)} Q ${num(left + cut.width)} ${num(top + notchH)} ${num(left + cut.width - rr)} ${num(top + notchH)} H ${num(left + rr)} Q ${num(left)} ${num(top + notchH)} ${num(left)} ${num(top + notchH - rr)} Z\" fill=\"#000000\"/>")
                    append("<circle cx=\"${num(cx)}\" cy=\"${num(y + cut.height * 0.52f)}\" r=\"2.4\" fill=\"#1B1E25\" stroke=\"#2C303A\" stroke-width=\"0.6\"/>")
                }
                DeviceCutoutType.PUNCH -> {
                    val centerX = cx
                    val centerY = y + cut.top + cut.radius
                    append("<circle cx=\"${num(centerX)}\" cy=\"${num(centerY)}\" r=\"${num(cut.width / 2f)}\" fill=\"#000000\"/>")
                    append("<circle cx=\"${num(centerX)}\" cy=\"${num(centerY)}\" r=\"${num(cut.radius * 0.55f)}\" fill=\"#101319\" stroke=\"#2B2F3A\" stroke-width=\"0.6\"/>")
                }
                DeviceCutoutType.FLIP_COVER -> {
                    val fx = x + w - cut.width
                    val fy = y + h - cut.height
                    val fcy = fy + cut.height / 2f
                    val island = roundedRectPath(fx, fy, cut.width, cut.height, cut.radius, 0f, frame.screenRadius, 0f)
                    append("<path d=\"$island\" fill=\"#050506\"/>")
                    append("<circle cx=\"${num(fx + 34f)}\" cy=\"${num(fcy)}\" r=\"8\" fill=\"#F2EEE6\" stroke=\"#6F747C\" stroke-width=\"1\"/>")
                    listOf(104f, 160f).forEach { dx ->
                        val cameraX = fx + dx
                        append("<circle cx=\"${num(cameraX)}\" cy=\"${num(fcy)}\" r=\"24\" fill=\"#0E1014\" stroke=\"#5B6069\" stroke-width=\"2\"/>")
                        append("<circle cx=\"${num(cameraX)}\" cy=\"${num(fcy)}\" r=\"15\" fill=\"#08090C\" stroke=\"#292D35\" stroke-width=\"1\"/>")
                        append("<circle cx=\"${num(cameraX - 7f)}\" cy=\"${num(fcy - 7f)}\" r=\"3.2\" fill=\"#4B5D7A\" fill-opacity=\"0.75\"/>")
                    }
                }
                DeviceCutoutType.NONE -> Unit
            }
            if (frame.cameraDot) {
                val dotX = when (frame.cameraDotSide) {
                    "right" -> x + w + b / 2f
                    "left" -> x - b / 2f
                    else -> cx
                }
                val dotY = if (frame.cameraDotSide == "top") y - b / 2f else y + h / 2f
                append("<circle cx=\"${num(dotX)}\" cy=\"${num(dotY)}\" r=\"2.6\" fill=\"#101216\" stroke=\"$rimEdge\" stroke-width=\"0.7\"/>")
                append("<circle cx=\"${num(dotX - 0.8f)}\" cy=\"${num(dotY - 0.8f)}\" r=\"0.8\" fill=\"#3A4A66\"/>")
            }
            frame.homeIndicator?.let { home ->
                val light = DeviceFrames.isDarkHex(DeviceFrames.screenFillHex(artboard.backgroundHex, themeDark = false))
                val fill = if (light) "#FFFFFF" else "#111114"
                val opacity = if (light) "0.62" else "0.5"
                append("<rect x=\"${num(cx + home.offsetX - home.width / 2f)}\" y=\"${num(y + h - home.bottom - home.height)}\" width=\"${num(home.width)}\" height=\"${num(home.height)}\" rx=\"${num(home.height / 2f)}\" fill=\"$fill\" fill-opacity=\"$opacity\"/>")
            }
        }
    }

    private fun roundedRectPath(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        tl: Float,
        tr: Float,
        br: Float,
        bl: Float
    ): String {
        fun cap(v: Float): Float = max(0f, min(v, min(w / 2f, h / 2f)))
        val a = cap(tl)
        val b = cap(tr)
        val c = cap(br)
        val d = cap(bl)
        return "M ${num(x + a)} ${num(y)} H ${num(x + w - b)} A ${num(b)} ${num(b)} 0 0 1 ${num(x + w)} ${num(y + b)} " +
            "V ${num(y + h - c)} A ${num(c)} ${num(c)} 0 0 1 ${num(x + w - c)} ${num(y + h)} " +
            "H ${num(x + d)} A ${num(d)} ${num(d)} 0 0 1 ${num(x)} ${num(y + h - d)} " +
            "V ${num(y + a)} A ${num(a)} ${num(a)} 0 0 1 ${num(x + a)} ${num(y)} Z"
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
        // Phase H2 item 17: blur on non-image nodes becomes an SVG gaussian blur filter on the node group.
        // Image nodes carry their blur inside the embedded picture (data/ExportFiles.kt).
        val fxBlur = if (node.type == NodeType.IMAGE) 0f else (node.fx?.blur ?: 0f)
        val filterAttr = if (fxBlur > 0.5f) {
            val fid = "fxblur-${index}-${safeId(node.id)}"
            defs.append(
                "<filter id=\"$fid\" x=\"-30%\" y=\"-30%\" width=\"160%\" height=\"160%\">" +
                    "<feGaussianBlur stdDeviation=\"${num(fxBlur / 2f)}\"/></filter>"
            )
            " filter=\"url(#$fid)\""
        } else ""

        val content = StringBuilder()
        val gradientId = "grad-${index}-${safeId(node.id)}"
        val gradient = node.fill.gradient
        val radial = node.fill.radial
        if (gradient != null) {
            defs.append(linearGradient(gradientId, w, h, gradient.angle, gradient.stops.map { it.offset to it.colorHex }))
        } else if (radial != null) {
            defs.append(radialGradientDef(gradientId, w, h, radial))
        }
        val solid = parseColor(node.fill.solidHex)
        val hasGradient = gradient != null || radial != null
        val fill = if (hasGradient) "url(#$gradientId)" else if (solid.a == 0) "none" else "#${rgb(solid)}"
        val fillOpacity = if (!hasGradient && solid.a != 255) num(solid.a / 255f) else null
        val stroke = parseColor(node.strokeHex)
        val strokeAttr = if (stroke.a == 0 || node.strokeWidth <= 0f) "" else {
            buildString {
                append(" stroke=\"#${rgb(stroke)}\" stroke-width=\"${num(max(0.01f, node.strokeWidth))}\"")
                if (stroke.a != 255) append(" stroke-opacity=\"${num(stroke.a / 255f)}\"")
                val cap = when (node.strokeCap.lowercase()) { "butt" -> "butt"; "square" -> "square"; else -> "round" }
                val join = when (node.strokeJoin.lowercase()) { "miter" -> "miter"; "bevel" -> "bevel"; else -> "round" }
                append(" stroke-linecap=\"$cap\" stroke-linejoin=\"$join\"")
                if (node.dashOn > 0.1f) {
                    append(" stroke-dasharray=\"${num(node.dashOn)} ${num(max(0.1f, node.dashOff))}\"")
                }
                if (node.strokeAlign.equals("inside", true) || node.strokeAlign.equals("outside", true)) {
                    append(" data-stroke-align=\"${node.strokeAlign.lowercase()}\"")
                }
            }
        }

        when (node.type) {
            NodeType.RECT -> {
                // Phase H3: one <rect rx> when every corner matches; per-corner radii (or a smooth
                // curve) export as a <path> with the real corner curves.
                val radii = CornerMath.radiiOf(node)
                val uniform = radii.tl == radii.tr && radii.tr == radii.br && radii.br == radii.bl
                val smooth = node.cornerMode.equals(CornerMath.MODE_SMOOTH, ignoreCase = true)
                if (uniform && !smooth) {
                    content.append(
                        "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                            "rx=\"${num(node.cornerRadius)}\" fill=\"$fill\"" +
                            (if (fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                            "$strokeAttr/>"
                    )
                } else {
                    val shape = CornerMath.roundRectAnchors(w, h, radii, node.cornerMode)
                    content.append(
                        "<path d=\"${pathData(shape, closed = true, cornerRadius = 0f)}\" fill=\"$fill\"" +
                            (if (fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                            "$strokeAttr/>"
                    )
                }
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
                // Phase H3: per-corner radii on a closed path (index mod 4, like the canvas) are
                // baked into the anchors; a uniform radius keeps the single-radius pathData route.
                val radii = CornerMath.radiiOf(node)
                val perCorner = closed && node.cornerRadii != null && radii.list.any { it > 0.01f }
                val radiusAt: (Int) -> Float = { i -> radii.list[i % 4] }
                val drawAnchors = if (perCorner) CornerMath.roundedPathAnchors(anchors, true, radiusAt, node.cornerMode) else anchors
                val drawRadius = if (perCorner) 0f else node.cornerRadius
                // Extra contours from an imported compound path stay in the same <path> so holes
                // survive the round trip; the fill rule picks winding or even-odd.
                val extraData = node.extraContours.orEmpty().joinToString("") { contour ->
                    if (perCorner) pathData(CornerMath.roundedPathAnchors(contour, true, radiusAt, node.cornerMode), closed = true, cornerRadius = 0f)
                    else pathData(contour, closed = true, cornerRadius = node.cornerRadius)
                }
                val fillRule = if (node.evenOddFill) " fill-rule=\"evenodd\"" else ""
                content.append(
                    "<path d=\"${pathData(drawAnchors, closed, drawRadius)}$extraData\" " +
                        "fill=\"$pathFill\"$fillRule" +
                        (if (closed && fillOpacity != null) " fill-opacity=\"$fillOpacity\"" else "") +
                        "$strokeAttr/>"
                )
            }
            NodeType.TEXT -> {
                val txtColor = parseColor(node.textColorHex ?: node.fill.solidHex)
                val family = fontFamily(node.fontFamily)
                val weight = fontWeight(node.fontWeight)
                val size = node.fontSize.coerceIn(10f, 96f)
                val rawText = node.text ?: node.name
                val shownText = if (options.pageNumber > 0) com.example.inkstudio.data.MasterPages.resolveText(rawText, options.pageNumber) else rawText
                val transformed = TypographyMath.applyTransform(shownText, node.textTransform)
                val anchor = TypographyMath.svgTextAnchor(node.textAlign)
                val xPos = when (anchor) {
                    "middle" -> w / 2f
                    "end" -> w
                    else -> 0f
                }
                val trackingPx = TypographyMath.effectiveLetterSpacingPx(size, node.letterSpacingEm)
                val lineHeightPx = TypographyMath.effectiveLineHeightPx(size, node.lineHeightMultiplier)
                content.append(
                    textTag(
                        text = transformed,
                        x = xPos,
                        top = 0f,
                        size = size,
                        color = txtColor,
                        weight = weight,
                        family = family,
                        italic = node.textItalic,
                        anchor = anchor,
                        letterSpacingPx = trackingPx,
                        lineHeightPx = lineHeightPx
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
                    val fit = if (node.imageFit == "fit") "xMidYMid meet" else "xMidYMid slice"
                    content.append(imageTag(node, image, defs, fit))
                }
            }
            NodeType.COMPONENT -> {
                // A live HTML block is embedded as its rendered picture under the node id.
                // A legacy static block (blockStyle) keeps its vector card drawing.
                val liveImage = options.images[node.id]
                if (liveImage != null) {
                    content.append(imageTag(node, liveImage, defs, "xMidYMid meet"))
                    if (stroke.a != 0 && node.strokeWidth > 0f) {
                        content.append(
                            "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                                "rx=\"${num(node.cornerRadius)}\" fill=\"none\"$strokeAttr/>"
                        )
                    }
                } else {
                    content.append(staticBlockContent(node, strokeAttr))
                }
            }
        }

        // Closing pass: grain and texture on non-image nodes carry into SVG as tiled pattern fills
        // with a blend mode, the same model the canvas draws (repeated 64 px tile over the node body,
        // clipped to the rounded box, alpha = amount).
        if (FxExport.hasOverlay(node)) {
            val fx = node.fx!!
            val fxClipId = "fxclip-${index}-${safeId(node.id)}"
            defs.append(
                "<clipPath id=\"$fxClipId\"><rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
                    "rx=\"${num(node.cornerRadius.coerceAtLeast(0f))}\"/></clipPath>"
            )
            var layerIndex = 0
            fun fxLayer(tile: IntArray, amount: Float, blend: com.example.inkstudio.model.BlendModeType) {
                val a = (amount / 100f).coerceIn(0f, 1f)
                if (a <= 0f) return
                val pid = "fxp-${index}-${safeId(node.id)}-${layerIndex++}"
                defs.append(
                    "<pattern id=\"$pid\" patternUnits=\"userSpaceOnUse\" width=\"${LayerFx.TILE}\" height=\"${LayerFx.TILE}\">" +
                        "<image x=\"0\" y=\"0\" width=\"${LayerFx.TILE}\" height=\"${LayerFx.TILE}\" href=\"${FxExport.tileDataUri(tile)}\"/></pattern>"
                )
                content.append(
                    "<rect x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" fill=\"url(#$pid)\" " +
                        "clip-path=\"url(#$fxClipId)\" opacity=\"${num(a)}\" " +
                        "style=\"mix-blend-mode:${FxExport.cssBlend(blend)}\"/>"
                )
            }
            if (fx.grain > 0f) fxLayer(FxExport.grainTile(fx.grainSize), fx.grain, com.example.inkstudio.model.BlendModeType.OVERLAY)
            val texture = fx.texture
            if (texture != null && fx.textureAmount > 0f) fxLayer(LayerFx.texturePixels(texture), fx.textureAmount, fx.textureBlend)
        }

        val clip = node.clip
        if (clip != null) {
            val clipId = "mask-${index}-${safeId(node.id)}"
            val d = buildString {
                append(pathData(clip.anchors, closed = true, cornerRadius = 0f))
                clip.extraContours.forEach { contour -> append(pathData(contour, closed = true, cornerRadius = 0f)) }
            }
            defs.append("<clipPath id=\"$clipId\"><path d=\"$d\" clip-rule=\"evenodd\"/></clipPath>")
            return "<g id=\"${escape(node.id)}\" transform=\"$transform\" opacity=\"${num(opacity)}\"$blend$filterAttr>" +
                "<g clip-path=\"url(#$clipId)\">$content</g></g>"
        }
        return "<g id=\"${escape(node.id)}\" transform=\"$transform\" opacity=\"${num(opacity)}\"$blend$filterAttr>${content}</g>"
    }

    /** One clipped `<image>` tag; the clip path is added to [defs] under the node id. */
    private fun imageTag(
        node: SceneNode,
        image: SvgImage,
        defs: StringBuilder,
        fit: String
    ): String {
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val clipId = "clip-${safeId(node.id)}"
        defs.append(
            "<clipPath id=\"$clipId\"><rect x=\"0\" y=\"0\" width=\"${num(w)}\" " +
                "height=\"${num(h)}\" rx=\"${num(node.cornerRadius)}\"/></clipPath>"
        )
        return "<image x=\"0\" y=\"0\" width=\"${num(w)}\" height=\"${num(h)}\" " +
            "preserveAspectRatio=\"$fit\" clip-path=\"url(#$clipId)\" href=\"${image.dataUri()}\"/>"
    }

    /** Legacy static block card: a rounded rect with title, body and an EXPORT label. */
    private fun staticBlockContent(node: SceneNode, strokeAttr: String): String {
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val style = node.blockStyle
        val bg = parseColor(style?.bgHex ?: node.fill.solidHex)
        val radius = style?.radius?.toFloat() ?: node.cornerRadius
        val out = StringBuilder()
        out.append(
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
            out.append(textTag(style.title, 14f, 16f, titleSize, ink, weight, family))
            out.append(textTag(style.body, 14f, 16f + titleSize * 1.3f, 11f, ink.copy(a = 190), 400, family))
            out.append(textTag("EXPORT", 14f, max(16f + titleSize * 1.3f + 20f, h - 24f), 9f, accent, 700, family))
        }
        return out.toString()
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
        family: String,
        italic: Boolean = false,
        anchor: String = "start",
        letterSpacingPx: Float = 0f,
        lineHeightPx: Float = size * 1.25f
    ): String {
        if (text.isBlank()) return ""
        val baseline = top + size * 0.8f
        val lines = text.split('\n')
        val styleAttrs = buildString {
            if (color.a != 255) append(" fill-opacity=\"${num(color.a / 255f)}\"")
            if (italic) append(" font-style=\"italic\"")
            if (anchor != "start") append(" text-anchor=\"$anchor\"")
            if (letterSpacingPx != 0f) append(" letter-spacing=\"${num(letterSpacingPx)}\"")
        }
        val body = if (lines.size == 1) {
            escape(text)
        } else {
            lines.mapIndexed { idx, line ->
                val dy = if (idx == 0) "0" else num(lineHeightPx)
                "<tspan x=\"${num(x)}\" dy=\"$dy\">${escape(line)}</tspan>"
            }.joinToString("")
        }
        return "<text xml:space=\"preserve\" x=\"${num(x)}\" y=\"${num(baseline)}\" fill=\"#${rgb(color)}\"" +
            styleAttrs +
            " font-family=\"${escape(family)}\" font-size=\"${num(size)}\" font-weight=\"$weight\">" +
            body +
            "</text>"
    }

    private fun radialGradientDef(
        id: String,
        w: Float,
        h: Float,
        radial: RadialGradientFill
    ): String {
        val stopXml = radial.stops.sortedBy { it.offset }.ifEmpty { listOf(GradientStop(0f, "#EB631B"), GradientStop(1f, "#2E6BFF")) }.joinToString("") { stop ->
            val c = parseColor(stop.colorHex)
            "<stop offset=\"${num(stop.offset.coerceIn(0f, 1f))}\" stop-color=\"#${rgb(c)}\" " +
                (if (c.a != 255) " stop-opacity=\"${num(c.a / 255f)}\" " else "") +
                "/>"
        }
        val cx = w * radial.cx
        val cy = h * radial.cy
        val r = max(1f, max(w, h) * radial.radius.coerceAtLeast(0.01f))
        return "<radialGradient id=\"$id\" gradientUnits=\"userSpaceOnUse\" " +
            "cx=\"${num(cx)}\" cy=\"${num(cy)}\" r=\"${num(r)}\" fx=\"${num(cx)}\" fy=\"${num(cy)}\">$stopXml</radialGradient>"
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
                3 -> Rgba(
                    (hexByte(clean[0]) * 17),
                    (hexByte(clean[1]) * 17),
                    (hexByte(clean[2]) * 17)
                )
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

    private fun hexByte(c: Char): Int {
        val d = Character.digit(c, 16)
        if (d < 0) throw NumberFormatException("bad hex")
        return d
    }

    private fun rgb(c: Rgba): String =
        String.format(Locale.US, "%02X%02X%02X", c.r.coerceIn(0, 255), c.g.coerceIn(0, 255), c.b.coerceIn(0, 255))

    private fun luminance(c: Rgba): Float =
        (c.r * 0.299f + c.g * 0.587f + c.b * 0.114f) / 255f

    private fun fontFamily(value: String): String = TypographyMath.svgFontFamily(value)

    private fun blockFamily(value: BlockFont): String = when (value) {
        BlockFont.SERIF -> "Serif, serif"
        BlockFont.MONO -> "Mono, monospace"
        BlockFont.SANS -> "Sans, sans-serif"
    }

    /** Keeps the real CSS weight (100..900) so every type-scale step stays exact. */
    private fun fontWeight(value: Int): Int = value.coerceIn(100, 900)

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
