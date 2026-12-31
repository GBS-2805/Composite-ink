package com.example.inkstudio.ui.sheets

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.inkstudio.data.ExportFiles
import com.example.inkstudio.data.KitsRepository
import com.example.inkstudio.data.MotionSnapshot
import com.example.inkstudio.data.ProjectSnapshot
import com.example.inkstudio.data.ProjectStore
import com.example.inkstudio.data.WheelPalette
import com.example.inkstudio.engine.VectorMath
import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.BlendModeType
import com.example.inkstudio.model.EasingType
import com.example.inkstudio.model.GridMode
import com.example.inkstudio.model.KeyframeProperty
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.SheetTab
import com.example.inkstudio.model.ToolId
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor
import com.example.inkstudio.viewmodel.StudioUiState
import com.example.inkstudio.viewmodel.StudioViewModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/* Tailwind theme tokens used by the Layers and Plug-ins panels (src/ink/index.css theme + ink.css). */
internal data class WebTwPalette(
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val ink: Color,
    val ink2: Color,
    val muted: Color,
    val line: Color,
    val lineStrong: Color,
    val accent: Color,
    val accentInk: Color,
    val rose: Color
)

internal fun webTwPalette(dark: Boolean): WebTwPalette =
    if (dark) WebTwPalette(
        surface = Color(0xFF17181B),
        surface2 = Color(0xFF1E2024),
        surface3 = Color(0xFF26282D),
        ink = Color(0xFFF1F1F2),
        ink2 = Color(0xFFD3D3D6),
        muted = Color(0xFFA4A4A8),
        line = Color(0x1AFFFFFF),
        lineStrong = Color(0x2EFFFFFF),
        accent = Color(0xFFC9A6E8),
        accentInk = Color(0xFF18181B),
        rose = Color(0xFFF43F5E)
    ) else WebTwPalette(
        surface = Color(0xFFFFFFFF),
        surface2 = Color(0xFFF4F4F5),
        surface3 = Color(0xFFE4E4E7),
        ink = Color(0xFF18181B),
        ink2 = Color(0xFF3F3F46),
        muted = Color(0xFF6B6B73),
        line = Color(0x1A18181B),
        lineStrong = Color(0x2E18181B),
        accent = Color(0xFFB583CE),
        accentInk = Color(0xFF18181B),
        rose = Color(0xFFE11D48)
    )

internal data class WebCodeOutput(val title: String, val code: String, val filename: String)

internal fun nodeAnchorCount(node: SceneNode): Int = VectorMath.nodeToAnchors(node).first.size

internal fun webLineStrong(pal: WebSheetPalette): Color =
    if (pal.bg == Color(0xFF0A0A0C)) Color(0x2EFFFFFF) else Color(0x3D121211)

/* Mockup native _sheet.css tokens that are not in WebSheetPalette. */
internal fun mockIsDark(pal: WebSheetPalette): Boolean = pal.bg == Color(0xFF0A0A0C)

/** `--card2`: rgba(242,238,230,.08) dark, rgba(255,255,255,.75) light. */
internal fun mockCard2(pal: WebSheetPalette): Color =
    if (mockIsDark(pal)) Color(0x14F2EEE6) else Color(0xBFFFFFFF)

/** `--line2`: rgba(242,238,230,.22) dark, rgba(18,18,17,.24) light. */
internal fun mockLine2(pal: WebSheetPalette): Color =
    if (mockIsDark(pal)) Color(0x38F2EEE6) else Color(0x3D121211)

/** `--cobalt`: #638BFF dark, #2457D6 light. */
internal fun mockCobalt(pal: WebSheetPalette): Color =
    if (mockIsDark(pal)) Color(0xFF638BFF) else Color(0xFF2457D6)

internal fun mockCobaltInk(): Color = Color(0xFF08102A)

/** `--accent`: #FF6A2B dark, #E75911 light. */
internal fun mockAccent(pal: WebSheetPalette): Color =
    if (mockIsDark(pal)) Color(0xFFFF6A2B) else Color(0xFFE75911)

/** Mockup `.h1` + `.sub` title block (20px / 800 / -.045em, sub 8.4px). */
@Composable
internal fun MockTitle(
    text: String,
    sub: String,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            text = text,
            fontFamily = Jakarta,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.9).sp,
            color = pal.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = sub,
            fontFamily = Jakarta,
            fontSize = 12.5.sp,
            lineHeight = 18.1.sp,
            color = pal.muted,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.heightIn(min = 12.18.dp)
        )
    }
}

/** Mockup `.switch`: 31 x 18 pill, white 14 knob, cobalt when on. */
@Composable
internal fun MockSwitch(
    on: Boolean,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    tag: String = "",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(46.dp, 28.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) mockCobalt(pal) else mockLine2(pal))
            .clickable { onClick() }
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .padding(start = if (on) 21.dp else 4.dp, top = 4.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White)
        )
    }
}

internal enum class MockBtnStyle { CARD, INK, PRI }

/** Action button: 44 high, radius 12, Jakarta 12 weight 750. */
@Composable
internal fun MockBtn(
    label: String,
    style: MockBtnStyle,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "",
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = when (style) {
        MockBtnStyle.CARD -> pal.card
        MockBtnStyle.INK -> pal.ink
        MockBtnStyle.PRI -> mockCobalt(pal)
    }
    val fg = when (style) {
        MockBtnStyle.CARD -> pal.ink
        MockBtnStyle.INK -> pal.bg
        MockBtnStyle.PRI -> mockCobaltInk()
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(bg)
            .then(if (style == MockBtnStyle.CARD) Modifier.border(1.dp, pal.line, shape) else Modifier)
            .clickable(enabled = enabled) { onClick() }
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            lineHeight = 15.4.sp,
            fontWeight = FontWeight(750),
            color = fg,
            maxLines = 1
        )
    }
}

/** Option pill: 36 high, radius 99, Jakarta 12 weight 650. */
@Composable
internal fun MockPill(
    label: String,
    on: Boolean,
    pal: WebSheetPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = ""
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (on) pal.ink else pal.card)
            .border(1.dp, if (on) Color.Transparent else pal.line, RoundedCornerShape(99.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Jakarta,
            fontSize = 11.5.sp,
            fontWeight = FontWeight(650),
            color = if (on) pal.bg else pal.muted,
            maxLines = 1
        )
    }
}

/** Segmented option control: 46 high, 38 inner buttons, active ink. */
@Composable
internal fun MockSeg(
    options: List<Pair<String, Boolean>>,
    pal: WebSheetPalette,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tags: List<String> = emptyList()
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(pal.card)
            .border(1.dp, pal.line, RoundedCornerShape(13.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { i, (label, on) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) pal.ink else Color.Transparent)
                    .clickable { onSelect(i) }
                    .then(if (i < tags.size && tags[i].isNotBlank()) Modifier.testTag(tags[i]) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = Jakarta,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight(650),
                    color = if (on) pal.bg else pal.muted,
                    maxLines = 1
                )
            }
        }
    }
}

/** Mockup `.code` box: radius 10, dark rgba(0,0,0,.2), mono 5.8 / 1.7 muted. */
@Composable
internal fun MockCodeBox(
    text: String,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier,
    textColor: Color = pal.muted,
    onText: (@Composable () -> Unit)? = null,
    tag: String = ""
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (mockIsDark(pal)) Color(0x33000000) else Color(0x0B121211))
            .border(1.dp, pal.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp)
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
    ) {
        if (onText != null) onText() else Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            lineHeight = 17.8.sp,
            color = textColor
        )
    }
}

internal fun Modifier.webDashedBorder(color: Color, radius: Dp, stroke: Dp = 1.dp): Modifier =
    this.drawWithCache {
        val strokePx = stroke.toPx()
        val r = (radius.toPx() - strokePx / 2f).coerceAtLeast(0f)
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    Rect(strokePx / 2f, strokePx / 2f, size.width - strokePx / 2f, size.height - strokePx / 2f),
                    CornerRadius(r, r)
                )
            )
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()), 0f)
        onDrawBehind {
            drawPath(path, color, style = Stroke(width = strokePx, pathEffect = dash))
        }
    }

/* A compact set of the web's Lucide glyphs, drawn in a 24-unit box. */
@Composable
internal fun WebGlyph(
    kind: String,
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    stroke: Float = 2f
) {
    Canvas(modifier.size(size).then(modifier)) {
        val s = this.size.minDimension / 24f
        val sw = stroke * s
        val st = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), sw, StrokeCap.Round)
        fun path(style: Stroke = st, draw: Path.() -> Unit) {
            drawPath(Path().apply(draw), color, style = style)
        }
        fun fill(draw: Path.() -> Unit) = drawPath(Path().apply(draw), color)
        fun rect(x: Float, y: Float, w: Float, h: Float, r: Float = 0f, filled: Boolean = false) {
            if (filled) {
                drawRoundRect(color, Offset(x * s, y * s), Size(w * s, h * s), CornerRadius(r * s, r * s))
            } else {
                drawRoundRect(
                    color, Offset(x * s, y * s), Size(w * s, h * s),
                    CornerRadius(r * s, r * s), style = st
                )
            }
        }
        when (kind) {
            "play" -> fill {
                moveTo(6f * s, 4f * s)
                lineTo(20f * s, 12f * s)
                lineTo(6f * s, 20f * s)
                close()
            }
            "pause" -> {
                rect(6f, 4f, 4f, 16f, 1f, true)
                rect(14f, 4f, 4f, 16f, 1f, true)
            }
            "download" -> {
                line(12f, 3f, 12f, 15f)
                path { moveTo(7f * s, 10f * s); lineTo(12f * s, 15f * s); lineTo(17f * s, 10f * s) }
                path { moveTo(4f * s, 17f * s); lineTo(4f * s, 21f * s); lineTo(20f * s, 21f * s); lineTo(20f * s, 17f * s) }
            }
            "upload" -> {
                line(12f, 15f, 12f, 3f)
                path { moveTo(7f * s, 8f * s); lineTo(12f * s, 3f * s); lineTo(17f * s, 8f * s) }
                path { moveTo(4f * s, 17f * s); lineTo(4f * s, 21f * s); lineTo(20f * s, 21f * s); lineTo(20f * s, 17f * s) }
            }
            "code" -> {
                path { moveTo(18f * s, 16f * s); lineTo(22f * s, 12f * s); lineTo(18f * s, 8f * s) }
                path { moveTo(6f * s, 8f * s); lineTo(2f * s, 12f * s); lineTo(6f * s, 16f * s) }
                line(14.5f, 4f, 9.5f, 20f)
            }
            "fileJson", "file" -> {
                path {
                    moveTo(14f * s, 3f * s); lineTo(6f * s, 3f * s); lineTo(6f * s, 21f * s)
                    lineTo(18f * s, 21f * s); lineTo(18f * s, 7f * s); close()
                }
                path { moveTo(14f * s, 3f * s); lineTo(14f * s, 7f * s); lineTo(18f * s, 7f * s) }
                if (kind == "fileJson") {
                    path {
                        moveTo(9.4f * s, 11f * s)
                        quadraticBezierTo(8f * s, 11f * s, 8f * s, 12.5f * s)
                        lineTo(8f * s, 14f * s)
                        quadraticBezierTo(8f * s, 15f * s, 6.8f * s, 15.5f * s)
                        quadraticBezierTo(8f * s, 16f * s, 8f * s, 17f * s)
                        lineTo(8f * s, 18.5f * s)
                        quadraticBezierTo(8f * s, 20f * s, 9.4f * s, 20f * s)
                    }
                    path {
                        moveTo(14.6f * s, 11f * s)
                        quadraticBezierTo(16f * s, 11f * s, 16f * s, 12.5f * s)
                        lineTo(16f * s, 14f * s)
                        quadraticBezierTo(16f * s, 15f * s, 17.2f * s, 15.5f * s)
                        quadraticBezierTo(16f * s, 16f * s, 16f * s, 17f * s)
                        lineTo(16f * s, 18.5f * s)
                        quadraticBezierTo(16f * s, 20f * s, 14.6f * s, 20f * s)
                    }
                }
            }
            "share" -> {
                drawCircle(color, 2.6f * s, Offset(18f * s, 5f * s), style = st)
                drawCircle(color, 2.6f * s, Offset(6f * s, 12f * s), style = st)
                drawCircle(color, 2.6f * s, Offset(18f * s, 19f * s), style = st)
                line(8.6f, 13.5f, 15.4f, 17.5f)
                line(15.4f, 6.5f, 8.6f, 10.5f)
            }
            "link" -> {
                // Lucide Link2: M9 17H7A5 5 0 0 1 7 7h2 / M15 7h2a5 5 0 1 1 0 10h-2 / M8 12h8
                path {
                    moveTo(9f * s, 17f * s)
                    lineTo(7f * s, 17f * s)
                    arcTo(Rect(2f * s, 7f * s, 12f * s, 17f * s), 90f, 180f, false)
                    lineTo(9f * s, 7f * s)
                }
                path {
                    moveTo(15f * s, 7f * s)
                    lineTo(17f * s, 7f * s)
                    arcTo(Rect(12f * s, 7f * s, 22f * s, 17f * s), 270f, 180f, false)
                    lineTo(15f * s, 17f * s)
                }
                line(8f, 12f, 16f, 12f)
            }
            "trash" -> {
                line(3f, 6f, 21f, 6f)
                path { moveTo(8f * s, 6f * s); lineTo(8f * s, 3f * s); lineTo(16f * s, 3f * s); lineTo(16f * s, 6f * s) }
                path {
                    moveTo(19f * s, 6f * s); lineTo(18f * s, 21f * s); lineTo(6f * s, 21f * s); lineTo(5f * s, 6f * s)
                }
                line(10f, 11f, 10f, 17f)
                line(14f, 11f, 14f, 17f)
            }
            "external" -> {
                path { moveTo(15f * s, 3f * s); lineTo(21f * s, 3f * s); lineTo(21f * s, 9f * s) }
                line(10f, 14f, 21f, 3f)
                path {
                    moveTo(18f * s, 13f * s); lineTo(18f * s, 21f * s); lineTo(3f * s, 21f * s)
                    lineTo(3f * s, 6f * s); lineTo(11f * s, 6f * s)
                }
            }
            "sliders" -> {
                line(4f, 6f, 20f, 6f); line(4f, 12f, 20f, 12f); line(4f, 18f, 20f, 18f)
                drawCircle(color, 2f * s, Offset(9f * s, 6f * s), style = Stroke(sw))
                drawCircle(color, 2f * s, Offset(16f * s, 12f * s), style = Stroke(sw))
                drawCircle(color, 2f * s, Offset(11f * s, 18f * s), style = Stroke(sw))
            }
            "flame" -> path {
                moveTo(12f * s, 2f * s)
                cubicTo(15f * s, 7f * s, 20f * s, 9f * s, 20f * s, 15f * s)
                cubicTo(20f * s, 19f * s, 16.5f * s, 22f * s, 12f * s, 22f * s)
                cubicTo(7.5f * s, 22f * s, 4f * s, 19f * s, 4f * s, 15f * s)
                cubicTo(4f * s, 11f * s, 8f * s, 10f * s, 9f * s, 6f * s)
                cubicTo(10f * s, 9f * s, 11f * s, 10f * s, 12f * s, 11f * s)
                cubicTo(13f * s, 8f * s, 12f * s, 5f * s, 12f * s, 2f * s)
                close()
            }
            "copy" -> {
                rect(8f, 8f, 13f, 13f, 2f)
                path {
                    moveTo(16f * s, 8f * s); lineTo(16f * s, 5f * s)
                    quadraticBezierTo(16f * s, 3f * s, 14f * s, 3f * s)
                    lineTo(5f * s, 3f * s)
                    quadraticBezierTo(3f * s, 3f * s, 3f * s, 5f * s)
                    lineTo(3f * s, 14f * s)
                    quadraticBezierTo(3f * s, 16f * s, 5f * s, 16f * s)
                    lineTo(8f * s, 16f * s)
                }
            }
            "x" -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
            "check" -> path { moveTo(4f * s, 12.5f * s); lineTo(9.5f * s, 18f * s); lineTo(20f * s, 6.5f * s) }
            "arrowUp" -> {
                line(12f, 19f, 12f, 5f)
                path { moveTo(6f * s, 11f * s); lineTo(12f * s, 5f * s); lineTo(18f * s, 11f * s) }
            }
            "arrowDown" -> {
                line(12f, 5f, 12f, 19f)
                path { moveTo(6f * s, 13f * s); lineTo(12f * s, 19f * s); lineTo(18f * s, 13f * s) }
            }
            "eye" -> {
                path {
                    moveTo(2f * s, 12f * s)
                    quadraticBezierTo(12f * s, 3f * s, 22f * s, 12f * s)
                    quadraticBezierTo(12f * s, 21f * s, 2f * s, 12f * s)
                    close()
                }
                drawCircle(color, 3f * s, Offset(12f * s, 12f * s), style = st)
            }
            "eyeOff" -> {
                path {
                    moveTo(2f * s, 12f * s)
                    quadraticBezierTo(12f * s, 3f * s, 22f * s, 12f * s)
                    quadraticBezierTo(12f * s, 21f * s, 2f * s, 12f * s)
                    close()
                }
                drawCircle(color, 3f * s, Offset(12f * s, 12f * s), style = st)
                line(3f, 3f, 21f, 21f)
            }
            "lock" -> {
                rect(4f, 10f, 16f, 11f, 2f)
                path {
                    moveTo(8f * s, 10f * s); lineTo(8f * s, 7f * s)
                    cubicTo(8f * s, 2f * s, 16f * s, 2f * s, 16f * s, 7f * s)
                    lineTo(16f * s, 10f * s)
                }
            }
            "unlock" -> {
                rect(4f, 10f, 16f, 11f, 2f)
                path {
                    moveTo(8f * s, 10f * s); lineTo(8f * s, 7f * s)
                    cubicTo(8f * s, 2f * s, 16f * s, 2f * s, 16f * s, 6f * s)
                }
            }
            "board" -> {
                rect(3f, 3f, 18f, 18f, 0f)
                line(3f, 9f, 21f, 9f)
                line(9f, 9f, 9f, 21f)
            }
            "multi" -> {
                rect(4f, 4f, 11f, 11f, 0f)
                rect(9f, 9f, 11f, 11f, 0f)
            }
            "warning" -> {
                path { moveTo(12f * s, 3f * s); lineTo(22f * s, 21f * s); lineTo(2f * s, 21f * s); close() }
                line(12f, 9f, 12f, 14f)
                line(12f, 17.5f, 12f, 17.6f)
            }
            "json" -> {
                path {
                    moveTo(8f * s, 4f * s); cubicTo(5f * s, 4f * s, 5f * s, 7f * s, 5f * s, 8f * s)
                    lineTo(5f * s, 16f * s); cubicTo(5f * s, 19f * s, 6f * s, 20f * s, 8f * s, 20f * s)
                }
                path {
                    moveTo(16f * s, 4f * s); cubicTo(19f * s, 4f * s, 19f * s, 7f * s, 19f * s, 8f * s)
                    lineTo(19f * s, 16f * s); cubicTo(19f * s, 19f * s, 18f * s, 20f * s, 16f * s, 20f * s)
                }
                line(10f, 8f, 14f, 8f); line(10f, 12f, 14f, 12f); line(10f, 16f, 14f, 16f)
            }
            "svg" -> {
                path {
                    moveTo(5f * s, 19f * s); cubicTo(7f * s, 12f * s, 9f * s, 8f * s, 12f * s, 8f * s)
                    cubicTo(15f * s, 8f * s, 16f * s, 13f * s, 19f * s, 13f * s)
                }
                drawCircle(color, 1.6f * s, Offset(5f * s, 19f * s), style = st)
                drawCircle(color, 1.6f * s, Offset(19f * s, 13f * s), style = st)
            }
            "pdf", "ai" -> {
                path {
                    moveTo(6f * s, 3f * s); lineTo(14f * s, 3f * s); lineTo(18f * s, 7f * s)
                    lineTo(18f * s, 21f * s); lineTo(6f * s, 21f * s); close()
                }
                path { moveTo(14f * s, 3f * s); lineTo(14f * s, 7f * s); lineTo(18f * s, 7f * s) }
                if (kind == "ai") {
                    line(9f, 12f, 15f, 12f); line(9f, 16f, 13f, 16f)
                }
            }
            "psd" -> {
                rect(4f, 4f, 16f, 16f, 3f)
                line(4f, 9f, 20f, 9f); line(9f, 9f, 9f, 20f)
            }
            "plus" -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            "image" -> { rect(3f, 4f, 18f, 16f, 2f); drawCircle(color, 1.8f * s, Offset(8.5f * s, 9.5f * s), style = st); path { moveTo(21f * s, 15f * s); lineTo(16f * s, 11f * s); lineTo(5f * s, 20f * s) } }
            "grid" -> { rect(3f, 3f, 7f, 7f, 1f); rect(14f, 3f, 7f, 7f, 1f); rect(3f, 14f, 7f, 7f, 1f); rect(14f, 14f, 7f, 7f, 1f) }
            "layers" -> {
                path { moveTo(12f * s, 2f * s); lineTo(2f * s, 7f * s); lineTo(12f * s, 12f * s); lineTo(22f * s, 7f * s); close() }
                path { moveTo(2f * s, 12f * s); lineTo(12f * s, 17f * s); lineTo(22f * s, 12f * s) }
                path { moveTo(2f * s, 17f * s); lineTo(12f * s, 22f * s); lineTo(22f * s, 17f * s) }
            }
            "spark" -> {
                path {
                    moveTo(12f * s, 3f * s); lineTo(14f * s, 9f * s); lineTo(21f * s, 12f * s)
                    lineTo(14f * s, 15f * s); lineTo(12f * s, 21f * s); lineTo(10f * s, 15f * s)
                    lineTo(3f * s, 12f * s); lineTo(10f * s, 9f * s); close()
                }
            }
        }
    }
}

@Composable
internal fun WebPanelTitle(
    text: String,
    pal: WebSheetPalette,
    sub: String,
    uppercaseTitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        // No fixed heights here: a capped box clips the descenders (the "g" in "Bring a file in.").
        Text(
            text = if (uppercaseTitle) text.uppercase(Locale.US) else text,
            fontFamily = Jakarta,
            fontSize = if (uppercaseTitle) 16.sp else 27.sp,
            lineHeight = if (uppercaseTitle) 20.sp else 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (uppercaseTitle) (-0.16).sp else (-1.35).sp,
            color = pal.ink,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)
        )
        Spacer(Modifier.height(if (uppercaseTitle) 4.dp else 5.dp))
        Text(
            text = sub,
            fontFamily = Jakarta,
            fontSize = if (uppercaseTitle) 12.sp else 13.sp,
            lineHeight = if (uppercaseTitle) 17.sp else 18.sp,
            color = pal.muted,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.wrapContentHeight(align = Alignment.Top, unbounded = true)
        )
    }
}

@Composable
internal fun WebSecRow(
    title: String,
    right: String,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier,
    top: Dp = 13.dp
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = top),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            letterSpacing = 1.105.sp,
            fontWeight = FontWeight.Medium,
            color = pal.ink.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = right.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 14.7.sp,
            letterSpacing = 0.6.sp,
            color = pal.muted,
            maxLines = 1
        )
    }
}

// Mockup `.sec` on Share/States/Settings: mono 6.5 tracked heading with a mono micro label.
@Composable
internal fun WebLiSec(
    title: String,
    right: String,
    pal: WebSheetPalette,
    modifier: Modifier = Modifier,
    top: Dp = 13.dp
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = top),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            letterSpacing = 1.105.sp,
            fontWeight = FontWeight.Medium,
            color = pal.ink.copy(alpha = 0.82f),
            maxLines = 1
        )
        Text(
            text = right.uppercase(Locale.US),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 14.7.sp,
            letterSpacing = 0.6.sp,
            color = pal.muted,
            maxLines = 1
        )
    }
}

@Composable
internal fun WebNote(text: String, pal: WebSheetPalette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            fontFamily = Jakarta,
            fontSize = 12.sp,
            lineHeight = 17.4.sp,
            color = pal.muted
        )
    }
}

@Composable
internal fun rememberPosterBitmap(
    state: StudioUiState
): ImageBitmap? {
    val context = LocalContext.current
    val fontResolver = LocalFontFamilyResolver.current
    val bitmap by produceState<ImageBitmap?>(null, state.artboard, state.nodes, state.themeDark, state.outputs, state.motion.durationMs) {
        value = runCatching {
            // Preview output block: defaults keep the old 3000 ms poster preview.
            val file = ExportFiles.previewPosterFile(
                context = context,
                artboard = state.artboard,
                nodes = state.nodes,
                themeDark = state.themeDark,
                fontResolver = fontResolver,
                outputs = state.outputs,
                sceneDurationMs = state.motion.durationMs
            )
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            bmp.asImageBitmap()
        }.getOrNull()
    }
    return bitmap
}

@Composable
internal fun WebCodeDialog(
    output: WebCodeOutput,
    pal: WebSheetPalette,
    tw: WebTwPalette,
    onDismiss: () -> Unit,
    onAnnounce: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA6000000))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tw.surface)
                    .border(0.8.dp, tw.line, RoundedCornerShape(12.dp))
                    .testTag("code_modal")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = output.title,
                        fontFamily = Jakarta,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = tw.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDismiss() }
                            .testTag("code_close"),
                        contentAlignment = Alignment.Center
                    ) { WebGlyph("x", 18.dp, tw.muted) }
                }
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(tw.line))
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp)
                        .fillMaxWidth()
                        .background(tw.surface3)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Text(
                        text = output.code,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 18.7.sp,
                        color = tw.ink,
                        modifier = Modifier.testTag("code_body")
                    )
                }
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(tw.line))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.8.dp, tw.lineStrong, RoundedCornerShape(12.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(output.code))
                                copied = true
                                onAnnounce("${output.title} copied")
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("code_copy"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WebGlyph(if (copied) "check" else "copy", 15.dp, tw.ink)
                        Text(
                            text = if (copied) "Copied" else "Copy",
                            fontFamily = Jakarta,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tw.ink
                        )
                    }
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tw.accent)
                            .clickable {
                                scope.launch {
                                    val file = ExportFiles.write(context, output.filename, output.code.toByteArray(Charsets.UTF_8))
                                    if (!ExportFiles.share(context, listOf(file), "text/plain", "Download ${output.filename}")) {
                                        onAnnounce("Saved ${file.name}")
                                    } else {
                                        onAnnounce("Saved ${file.name}")
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp)
                            .testTag("code_download"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WebGlyph("download", 15.dp, tw.accentInk)
                        Text(
                            text = "Download ${output.filename}",
                            fontFamily = Jakarta,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tw.accentInk,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

internal fun easeDisplayName(e: EasingType): String =
    e.id.split("-").joinToString("-") { w ->
        w.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
    }

internal fun easeCurveText(e: EasingType): String = when (e) {
    EasingType.SPRING -> "cubic-bezier(0.34, 1.56, 0.64, 1)"
    EasingType.EXPO_OUT -> "cubic-bezier(0.16, 1, 0.3, 1)"
    EasingType.QUINT_OUT -> "cubic-bezier(0.22, 1, 0.36, 1)"
    EasingType.OVERSHOOT -> "cubic-bezier(0.34, 1.56, 0.64, 1)"
    EasingType.ELASTIC -> "cubic-bezier(0.68, -0.55, 0.27, 1.55)"
}

internal fun currentSnapshot(state: StudioUiState): ProjectSnapshot = ProjectSnapshot(
    nodes = state.nodes,
    artboards = state.artboards,
    activeArtboardId = state.activeArtboardId,
    tokens = state.tokens,
    groups = state.groups,
    motion = MotionSnapshot.from(state.motion)
)

/** Import result card, moved here from the removed ShellTabs sheet stack. */
@Composable
fun ImportReportCard(report: com.example.inkstudio.engine.imports.ImportReport) {
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (report.error != null) {
            androidx.compose.material3.MaterialTheme.colorScheme.errorContainer
        } else {
            androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.fillMaxWidth().testTag("import_report_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                report.headline,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (report.error != null) androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer else androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(if (report.error != null) "import_report_error" else "import_report")
            )
            report.notes.forEach { note ->
                Text(
                    "• $note",
                    fontSize = 13.5.sp,
                    color = if (report.error != null) androidx.compose.material3.MaterialTheme.colorScheme.onErrorContainer else androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Curated poster ink swatches and quick blend-mode chips for the Inspector fill area. */
@Composable
internal fun PosterInkControls(
    node: SceneNode,
    pal: WebSheetPalette,
    onPickInk: (String) -> Unit,
    onPickBlend: (BlendModeType) -> Unit
) {
    Spacer(Modifier.height(8.dp))
    WebSecRow("POSTER INKS", "${KitsRepository.POSTER_INK_SETS.size} SETS", pal, top = 0.dp)
    Column(
        modifier = webCardModifier(pal, 13, 7).padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KitsRepository.POSTER_INK_SETS.forEach { set ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = set.name.uppercase(Locale.US),
                    fontFamily = Mono,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp,
                    color = pal.muted,
                    modifier = Modifier.width(64.dp),
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    set.hexes.forEachIndexed { idx, hex ->
                        val on = node.fill.solidHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(parseHexColor(hex))
                                .border(
                                    if (on) 2.dp else 1.dp,
                                    if (on) pal.ink else pal.line,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onPickInk(hex) }
                                .testTag("poster_ink_${set.name.lowercase(Locale.US)}_$idx")
                        )
                    }
                }
            }
        }
    }
    WebSecRow("BLEND MODE", node.blendMode.label.uppercase(Locale.US), pal)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        KitsRepository.QUICK_BLEND_MODES.forEach { mode ->
            val on = node.blendMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) pal.ink else pal.card)
                    .border(1.dp, if (on) pal.ink else pal.line, RoundedCornerShape(9.dp))
                    .clickable { onPickBlend(mode) }
                    .testTag("blend_mode_${mode.name.lowercase(Locale.US)}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label.uppercase(Locale.US),
                    fontFamily = Mono,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    color = if (on) pal.bg else pal.ink,
                    maxLines = 1
                )
            }
        }
    }
}
