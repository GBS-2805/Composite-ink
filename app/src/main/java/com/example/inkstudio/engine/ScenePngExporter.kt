package com.example.inkstudio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.example.inkstudio.data.DeviceFrames
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.canvas.CanvasRenderer
import com.example.inkstudio.ui.theme.parseHexColor
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Raster export through the same CanvasRenderer that draws the editor. Text,
 * vector paths, gradients and blend modes therefore keep their on-canvas look.
 * Images are drawn after the vector plate because the editor shows them as a
 * Compose overlay.
 */
object ScenePngExporter {

    const val POSTER_WIDTH = 1080
    const val POSTER_HEIGHT = 1350

    data class Rendered(val name: String, val bytes: ByteArray)

    fun loadImages(context: Context, nodes: List<SceneNode>, artboard: Artboard): Map<String, Bitmap> {
        val result = HashMap<String, Bitmap>()
        nodes.forEach { node ->
            val owner = node.artboardId.ifBlank { artboard.id }
            if (owner != artboard.id || node.type != NodeType.IMAGE) return@forEach
            val uriString = node.imageUri ?: return@forEach
            val bitmap = runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
            if (bitmap != null) result[node.id] = bitmap
        }
        return result
    }

    fun render(
        artboard: Artboard,
        nodes: List<SceneNode>,
        scale: Int,
        includeBackground: Boolean,
        timeMs: Long,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        htmlPreviews: Map<String, Bitmap> = emptyMap()
    ): Rendered {
        val safeScale = scale.coerceIn(1, 4)
        val margins = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)?.let { DeviceFrames.margins(it) }
        val ml = margins?.left ?: 0f
        val mt = margins?.top ?: 0f
        val mr = margins?.right ?: 0f
        val mb = margins?.bottom ?: 0f
        val width = ((artboard.width + ml + mr) * safeScale).roundToInt().coerceAtLeast(1)
        val height = ((artboard.height + mt + mb) * safeScale).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap.asImageBitmap())

        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(width.toFloat(), height.toFloat())
        ) {
            if (includeBackground) {
                val background = if (
                    artboard.backgroundHex.isBlank() ||
                    artboard.backgroundHex.equals("transparent", true)
                ) {
                    Color.White
                } else {
                    parseHexColor(artboard.backgroundHex, Color.White)
                }
                drawRect(color = background, size = Size(width.toFloat(), height.toFloat()))
            }

            withTransform({
                scale(safeScale.toFloat(), safeScale.toFloat(), pivot = Offset.Zero)
                translate(-artboard.x + ml, -artboard.y + mt)
            }) {
                drawArtboardContent(
                    artboard = artboard,
                    nodes = nodes,
                    timeMs = timeMs,
                    textMeasurer = textMeasurer,
                    images = images,
                    htmlPreviews = htmlPreviews,
                    themeDark = false,
                    drawBackground = false,
                    skipLiveBlocks = false
                )
            }
        }

        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        bitmap.recycle()
        return Rendered(SvgExporter.pngFileName(artboard, safeScale), output.toByteArray())
    }

    /** Renders one opaque RGB frame scaled to exact even pixel dimensions for MP4 and GIF encoding. */
    fun renderFrameBitmap(
        artboard: Artboard,
        nodes: List<SceneNode>,
        outWidth: Int,
        outHeight: Int,
        timeMs: Long,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        htmlPreviews: Map<String, Bitmap> = emptyMap()
    ): Bitmap {
        val w = outWidth.coerceAtLeast(16)
        val h = outHeight.coerceAtLeast(16)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap.asImageBitmap())
        val margins = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)?.let { DeviceFrames.margins(it) }
        val ml = margins?.left ?: 0f
        val mt = margins?.top ?: 0f
        val boxW = (artboard.width + ml + (margins?.right ?: 0f)).coerceAtLeast(1f)
        val boxH = (artboard.height + mt + (margins?.bottom ?: 0f)).coerceAtLeast(1f)
        val fit = min(w / boxW, h / boxH)
        val offX = (w - boxW * fit) / 2f
        val offY = (h - boxH * fit) / 2f
        // Same fill as the still PNG export: a transparent artboard sits on white and the
        // device screen uses the light screen fill, independent of the app theme.
        val bgColor = if (
            artboard.backgroundHex.isBlank() || artboard.backgroundHex.equals("transparent", true)
        ) {
            Color.White
        } else {
            parseHexColor(artboard.backgroundHex, Color.White)
        }

        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(w.toFloat(), h.toFloat())
        ) {
            drawRect(color = bgColor, size = Size(w.toFloat(), h.toFloat()))
            withTransform({
                translate(offX, offY)
                scale(fit, fit, pivot = Offset.Zero)
                translate(-artboard.x + ml, -artboard.y + mt)
            }) {
                drawArtboardContent(
                    artboard = artboard,
                    nodes = nodes,
                    timeMs = timeMs,
                    textMeasurer = textMeasurer,
                    images = images,
                    htmlPreviews = htmlPreviews,
                    themeDark = false,
                    drawBackground = true,
                    skipLiveBlocks = false
                )
            }
        }
        return bitmap
    }

    /**
     * Renders the active artboard fitted and centred on a poster canvas with a chosen
     * aspect preset and optional top-left MY / + HUD badge.
     */
    fun renderPoster(
        artboard: Artboard,
        nodes: List<SceneNode>,
        themeDark: Boolean,
        timeMs: Long,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        aspect: LayoutMath.PosterAspect = LayoutMath.PosterAspect.PORTRAIT_4_5,
        includeHud: Boolean = true,
        shrink: Int = 1
    ): Rendered {
        val posterW = aspect.width
        val posterH = aspect.height
        val bitmap = Bitmap.createBitmap(posterW, posterH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap.asImageBitmap())
        val dark = if (themeDark) Color(0xFF0D0D0F) else Color(0xFFF7F7F8)
        val margins = DeviceFrames.forArtboard(artboard.device, artboard.deviceFinish)?.let { DeviceFrames.margins(it) }
        val ml = margins?.left ?: 0f
        val mt = margins?.top ?: 0f
        val boxW = artboard.width + ml + (margins?.right ?: 0f)
        val boxH = artboard.height + mt + (margins?.bottom ?: 0f)
        val fit = min(
            posterW / boxW.coerceAtLeast(1f),
            posterH / boxH.coerceAtLeast(1f)
        )
        val offX = (posterW - boxW * fit) / 2f
        val offY = (posterH - boxH * fit) / 2f

        CanvasDrawScope().draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(posterW.toFloat(), posterH.toFloat())
        ) {
            drawRect(color = dark, size = Size(posterW.toFloat(), posterH.toFloat()))
            withTransform({
                translate(offX, offY)
                scale(fit, fit, pivot = Offset.Zero)
                translate(-artboard.x + ml, -artboard.y + mt)
            }) {
                drawArtboardContent(
                    artboard = artboard,
                    nodes = nodes,
                    timeMs = timeMs,
                    textMeasurer = textMeasurer,
                    images = images,
                    themeDark = themeDark,
                    drawBackground = true,
                    skipLiveBlocks = true
                )
            }

            if (includeHud) {
                val hudMx = 148f
                val hudMy = 17f
                val hudMw = 48f
                val hudH = 47f
                drawRoundRect(
                    color = Color(0xFFC8AAE8),
                    topLeft = Offset(hudMx, hudMy),
                    size = Size(hudMw, hudH),
                    cornerRadius = CornerRadius(15f, 15f)
                )
                val myText = textMeasurer.measure(
                    AnnotatedString("MY"),
                    TextStyle(color = Color(0xFF2C1B44), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                )
                drawText(
                    myText,
                    topLeft = Offset(
                        hudMx + (hudMw - myText.size.width) / 2f,
                        hudMy + (hudH - myText.size.height) / 2f
                    )
                )
                val hudPx = hudMx + hudMw + 4f
                val hudPw = 42f
                drawRoundRect(
                    color = Color(0xFF25272A),
                    topLeft = Offset(hudPx, hudMy),
                    size = Size(hudPw, hudH),
                    cornerRadius = CornerRadius(15f, 15f)
                )
                drawRoundRect(
                    color = Color(0xFF3A3C40),
                    topLeft = Offset(hudPx, hudMy),
                    size = Size(hudPw, hudH),
                    cornerRadius = CornerRadius(15f, 15f),
                    style = Stroke(width = 2f)
                )
                val plusCx = hudPx + hudPw / 2f
                val plusCy = hudMy + hudH / 2f
                drawLine(Color(0xFFD3D3D6), Offset(plusCx - 8f, plusCy), Offset(plusCx + 8f, plusCy), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(Color(0xFFD3D3D6), Offset(plusCx, plusCy - 8f), Offset(plusCx, plusCy + 8f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }
        }

        val safeShrink = shrink.coerceAtLeast(1)
        val outW = (posterW / safeShrink).coerceAtLeast(1)
        val outH = (posterH / safeShrink).coerceAtLeast(1)
        val finalBitmap = if (safeShrink > 1) {
            Bitmap.createScaledBitmap(bitmap, outW, outH, true).also { bitmap.recycle() }
        } else {
            bitmap
        }
        val output = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        finalBitmap.recycle()
        val slug = artboard.name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "poster" }
        val suffix = if (includeHud) "" else "-clean"
        return Rendered("$slug-poster-${outW}x${outH}$suffix.png", output.toByteArray())
    }

    /** Draws the artboard inside the current transform; device presets clip to the rounded screen and draw the frame on top. */
    private fun DrawScope.drawArtboardContent(
        artboard: Artboard,
        nodes: List<SceneNode>,
        timeMs: Long,
        textMeasurer: TextMeasurer,
        images: Map<String, Bitmap>,
        htmlPreviews: Map<String, Bitmap> = emptyMap(),
        themeDark: Boolean,
        drawBackground: Boolean,
        skipLiveBlocks: Boolean
    ) {
        val screenPath = CanvasRenderer.deviceScreenPath(artboard)
        if (screenPath != null) {
            with(CanvasRenderer) {
                drawArtboard(artboard, themeDark, textMeasurer, fontScale = 1f, showLabel = false)
            }
        } else if (
            drawBackground &&
            artboard.backgroundHex.isNotBlank() &&
            !artboard.backgroundHex.equals("transparent", true)
        ) {
            drawRect(
                color = parseHexColor(artboard.backgroundHex, Color.White),
                topLeft = Offset(artboard.x, artboard.y),
                size = Size(artboard.width, artboard.height)
            )
        }

        val paintNodes: DrawScope.() -> Unit = {
            nodes.forEachIndexed { index, node ->
                val owner = node.artboardId.ifBlank { artboard.id }
                if (owner != artboard.id || !node.visible) return@forEachIndexed
                // Web poster clones the SVG only; live HTML/bencho blocks are overlays and do not ride along.
                if (skipLiveBlocks && node.type == NodeType.COMPONENT && (!node.htmlBlockId.isNullOrBlank() || node.benchoBlock != null)) {
                    return@forEachIndexed
                }
                val eval = MotionEngine.evaluateNodeAtTime(node, timeMs, index)
                // Live HTML blocks draw from their rendered block picture, keyed by node id.
                // A live block without a picture keeps the legacy vector card below.
                val htmlPreview = htmlPreviews[node.id]?.asImageBitmap()
                val fxBlur = node.fx?.blur ?: 0f
                if (fxBlur > 0.5f && node.type != NodeType.IMAGE && node.htmlBlockId.isNullOrBlank()) {
                    // Phase H2 item 17: vector nodes with a blur radius render to a layer, blur, then composite.
                    drawBlurredNode(node, eval, fxBlur, textMeasurer)
                } else {
                    with(CanvasRenderer) {
                        drawSceneNode(node, eval, textMeasurer, themeDark = false, fontScale = 1f, htmlPreview = htmlPreview)
                    }
                }
                if (node.type == NodeType.IMAGE) {
                    // Phase H2 items 16 and 17: crop, straighten, adjustments and effects are baked into exports.
                    images[node.id]?.let { image -> drawImageNode(node, eval, PhotoFx.apply(image, node)) }
                } else if (node.type == NodeType.COMPONENT && htmlPreview == null) {
                    drawComponentFallback(node, eval, textMeasurer)
                }
            }
        }

        if (screenPath != null) {
            clipPath(screenPath) { paintNodes() }
            with(CanvasRenderer) {
                drawDeviceOverlay(artboard, themeDark, active = true)
            }
        } else {
            clipRect(
                left = artboard.x,
                top = artboard.y,
                right = artboard.x + artboard.width,
                bottom = artboard.y + artboard.height
            ) { paintNodes() }
        }
    }

    /** Phase H2 item 17: renders a node to its own bitmap, applies the blur, and draws it back at the node position. */
    private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBlurredNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        blurPx: Float,
        textMeasurer: TextMeasurer
    ) {
        val pad = ceil(blurPx * 2f + 4f).toInt()
        val bw = node.width.roundToInt().coerceAtLeast(2) + pad * 2
        val bh = node.height.roundToInt().coerceAtLeast(2) + pad * 2
        if (bw <= 0 || bh <= 0 || bw > 4096 || bh > 4096) return
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val target = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, target, Size(bw.toFloat(), bh.toFloat())) {
            with(CanvasRenderer) {
                drawSceneNode(
                    node = node,
                    eval = eval.copy(x = eval.x - node.x + pad, y = eval.y - node.y + pad),
                    textMeasurer = textMeasurer,
                    themeDark = false,
                    fontScale = 1f,
                    htmlPreview = null
                )
            }
        }
        val px = IntArray(bw * bh)
        bmp.getPixels(px, 0, bw, 0, 0, bw, bh)
        PhotoFx.blurPixels(px, bw, bh, blurPx)
        bmp.setPixels(px, 0, bw, 0, 0, bw, bh)
        drawImage(
            image = bmp.asImageBitmap(),
            dstOffset = IntOffset((eval.x - pad).roundToInt(), (eval.y - pad).roundToInt()),
            dstSize = IntSize(bw, bh),
            alpha = eval.opacity.coerceIn(0f, 1f),
            filterQuality = FilterQuality.High,
            blendMode = CanvasRenderer.toComposeBlendMode(node.blendMode)
        )
    }

    private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawImageNode(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        bitmap: Bitmap
    ) {
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        withTransform({
            translate(eval.x, eval.y)
            rotate(eval.rotation, pivot = Offset(w / 2f, h / 2f))
            scale(eval.scaleX, eval.scaleY, pivot = Offset(w / 2f, h / 2f))
        }) {
            val radius = node.cornerRadius.coerceAtLeast(0f)
            val clip = Path().apply {
                addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(radius, radius)))
            }
            clipPath(clip) {
                val imageW = bitmap.width.toFloat().coerceAtLeast(1f)
                val imageH = bitmap.height.toFloat().coerceAtLeast(1f)
                val factor = if (node.imageFit == "fit") {
                    min(w / imageW, h / imageH)
                } else {
                    max(w / imageW, h / imageH)
                }
                val drawW = max(1f, imageW * factor)
                val drawH = max(1f, imageH * factor)
                drawImage(
                    image = bitmap.asImageBitmap(),
                    dstOffset = IntOffset(
                        ((w - drawW) / 2f).roundToInt(),
                        ((h - drawH) / 2f).roundToInt()
                    ),
                    dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()),
                    alpha = eval.opacity.coerceIn(0f, 1f),
                    filterQuality = FilterQuality.High,
                    blendMode = CanvasRenderer.toComposeBlendMode(node.blendMode)
                )
            }
        }
    }

    private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawComponentFallback(
        node: SceneNode,
        eval: MotionEngine.EvaluatedTransform,
        textMeasurer: TextMeasurer
    ) {
        val style = node.blockStyle ?: return
        val w = max(2f, node.width)
        val h = max(2f, node.height)
        val background = parseHexColor(style.bgHex, Color.Transparent)
        val ink = parseHexColor(style.inkHex, Color(0xFF141417))
        val accent = parseHexColor(style.accentHex, Color(0xFFEB631B))
        val family = when (style.font.id) {
            "serif" -> FontFamily.Serif
            "mono" -> FontFamily.Monospace
            else -> FontFamily.SansSerif
        }
        withTransform({
            translate(eval.x, eval.y)
            rotate(eval.rotation, pivot = Offset(w / 2f, h / 2f))
            scale(eval.scaleX, eval.scaleY, pivot = Offset(w / 2f, h / 2f))
        }) {
            drawRoundRect(
                color = background.copy(alpha = background.alpha * eval.opacity),
                size = Size(w, h),
                cornerRadius = CornerRadius(style.radius.toFloat(), style.radius.toFloat())
            )
            val titleSize = style.size.coerceIn(10, 40).toFloat()
            textMeasurer.measure(
                AnnotatedString(style.title),
                TextStyle(
                    color = ink.copy(alpha = eval.opacity),
                    fontSize = titleSize.sp,
                    fontWeight = if (style.weight >= 600) FontWeight.SemiBold else FontWeight.Normal,
                    fontFamily = family
                )
            ).let { drawText(it, topLeft = Offset(14f, 16f)) }
            textMeasurer.measure(
                AnnotatedString(style.body),
                TextStyle(
                    color = ink.copy(alpha = 0.72f * eval.opacity),
                    fontSize = 11.sp,
                    fontFamily = family
                )
            ).let { drawText(it, topLeft = Offset(14f, 18f + titleSize * 1.3f)) }
            textMeasurer.measure(
                AnnotatedString("EXPORT"),
                TextStyle(
                    color = accent.copy(alpha = eval.opacity),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            ).let { drawText(it, topLeft = Offset(14f, max(38f + titleSize, h - 24f))) }
        }
    }
}
