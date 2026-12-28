package com.example.inkstudio.ui.studio

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.model.BlockFont
import com.example.inkstudio.model.BlockIconName
import com.example.inkstudio.model.BlockShadow
import com.example.inkstudio.model.BlockStyle
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.data.BlockFamily
import com.example.inkstudio.data.blockFamilyFor
import com.example.inkstudio.ui.theme.DottedIcon
import com.example.inkstudio.ui.theme.parseHexColor

@Composable
fun blockIconVector(style: BlockStyle): ImageVector? {
    val context = LocalContext.current
    return remember(style.iconId, style.icon) {
        WebIcons.vector(context, style.iconId)
    }
}

fun blockIconDottedName(name: BlockIconName): String = when (name) {
    BlockIconName.SPARKLES -> "spark"
    BlockIconName.ZAP -> "bolt"
    BlockIconName.LAYERS -> "layers"
    BlockIconName.ARROW -> "arrow-right"
    BlockIconName.PLAY -> "play"
    BlockIconName.HEART -> "heart"
    BlockIconName.STAR -> "star"
    BlockIconName.POINTER -> "direct-select"
}

fun blockFontFamily(font: BlockFont): FontFamily = when (font) {
    BlockFont.SANS -> FontFamily.SansSerif
    BlockFont.SERIF -> FontFamily.Serif
    BlockFont.MONO -> FontFamily.Monospace
}

fun blockFontWeight(weight: Int): FontWeight = when {
    weight >= 700 -> FontWeight.Bold
    weight >= 600 -> FontWeight.SemiBold
    weight >= 500 -> FontWeight.Medium
    else -> FontWeight.Normal
}

/**
 * Renders ANY of the 584 Catalogue items as a live, editable Jetpack Compose block bound to BlockStyle.
 */
@Composable
fun EditableBlockRenderer(
    item: CatalogueItem?,
    style: BlockStyle,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    val bg = parseHexColor(style.bgHex, Color(0xFF18181B))
    val surface = parseHexColor(style.surfaceHex, Color(0xFF27272A))
    val ink = parseHexColor(style.inkHex, Color(0xFFFAFAFA))
    val accent = parseHexColor(style.accentHex, Color(0xFFEB631B))
    val fontFamily = blockFontFamily(style.font)
    val fontWeight = blockFontWeight(style.weight)
    val radius = style.radius.coerceIn(0, 36).dp
    val borderWidth = style.border.coerceIn(0, 4).dp
    val elevation = when (style.shadow) {
        BlockShadow.NONE -> 0.dp
        BlockShadow.SOFT -> 4.dp
        BlockShadow.LIFT -> 12.dp
    }

    val containerBg = when (style.posterPreset) {
        "aurora" -> Brush.linearGradient(listOf(bg, accent.copy(alpha = 0.25f), surface))
        "mesh" -> Brush.radialGradient(listOf(accent.copy(alpha = 0.24f), bg))
        else -> Brush.linearGradient(listOf(bg, bg))
    }

    Box(
        modifier = modifier
            .shadow(elevation, RoundedCornerShape(radius), clip = false)
            .clip(RoundedCornerShape(radius))
            .background(containerBg)
            .then(
                if (style.border > 0) Modifier.border(borderWidth, ink.copy(alpha = 0.16f), RoundedCornerShape(radius))
                else Modifier
            )
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val id = item?.id.orEmpty()
        val cat = item?.category?.lowercase().orEmpty()
        val family = item?.let { blockFamilyFor(it) } ?: BlockFamily.SECTION

        when (family) {
            BlockFamily.TEXT -> AnimatedTextBlock(style, surface, ink, accent, fontFamily, fontWeight, interactive)
            BlockFamily.CONTROL -> when {
                id.contains("heat-word") -> BenchoHeatWordBlock(style, ink, accent, fontFamily)
                id.contains("drag-ball") -> BenchoDragBallBlock(style, surface, ink, accent, interactive)
                id.contains("liq-toggle") || cat.contains("toggle") -> BenchoLiquidToggleBlock(style, ink, accent, fontFamily)
                id.contains("signature") -> BenchoSignatureBlock(style, surface, ink, accent, interactive)
                id.contains("wake-slider") || cat.contains("slider") -> BenchoLikeAndSliderBlock(true, style, ink, accent, fontFamily)
                id.contains("like") -> BenchoLikeAndSliderBlock(false, style, ink, accent, fontFamily)
                cat.contains("button") || id.contains("button") || id.contains("cta") ->
                    SpringButtonBlock(style, surface, ink, accent, fontFamily, fontWeight)
                else -> ControlBlock(style, surface, ink, accent, fontFamily, fontWeight)
            }
            BlockFamily.NAVIGATION -> when {
                id.contains("tabs") -> SpringTabsBlock(style, surface, ink, accent, fontFamily)
                else -> NavigationBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
            }
            BlockFamily.DATA -> when {
                cat.contains("chart") || cat.contains("stat") || cat.contains("metric") ||
                    id.contains("chart") || id.contains("meter") ->
                    TelemetryMetricBlock(style, surface, ink, accent, fontFamily, fontWeight)
                else -> DataTableBlock(style, surface, ink, accent, fontFamily, fontWeight)
            }
            BlockFamily.FORM -> FormBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.OVERLAY -> OverlayBlock(style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.SECTION -> SectionBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.MEDIA -> MediaBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.AGENT -> AgentActivityBlock(style, surface, ink, accent, fontFamily)
            BlockFamily.TIMELINE -> TimelineBlock(style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.NOT_FOUND -> NotFoundBlock(style, surface, ink, accent, fontFamily, fontWeight)
            BlockFamily.UNKNOWN -> SectionBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
        }
    }
}

@Composable
private fun SpringButtonBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    var count by remember { mutableIntStateOf(0) }
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btn"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .scale(scale)
                .clip(RoundedCornerShape(style.radius.coerceIn(4, 99).dp))
                .background(accent)
                .clickable {
                    pressed = !pressed
                    count++
                }
                .padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (style.showIcon) {
                val webIcon = blockIconVector(style)
                if (webIcon != null) Icon(webIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                else DottedIcon(name = blockIconDottedName(style.icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Text(
                text = style.title.ifBlank { "Action" },
                color = Color.White,
                fontSize = style.size.coerceIn(12, 22).sp,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                letterSpacing = style.tracking.sp
            )
        }
        if (style.body.isNotBlank()) {
            Text(
                text = if (count > 0) "${style.body} · tapped $count" else style.body,
                color = ink.copy(alpha = 0.65f),
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpringTabsBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily
) {
    val tabs = listOf("Overview", "Tokens", "Motion")
    var selected by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(style.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(style.radius.dp))
                .background(surface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = idx == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape((style.radius - 4).coerceAtLeast(4).dp))
                        .background(if (active) accent else Color.Transparent)
                        .clickable { selected = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.White else ink.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedTextBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    interactive: Boolean
) {
    val inf = rememberInfiniteTransition(label = "txt")
    val shimmer by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer"
    )
    var replayCount by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface.copy(alpha = 0.45f))
            .then(if (interactive) Modifier.clickable { replayCount++ } else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (style.showIcon) {
                val webIcon = blockIconVector(style)
                if (webIcon != null) Icon(webIcon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                else DottedIcon(name = blockIconDottedName(style.icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = style.title.ifBlank { "Kinetic Display" },
                color = ink.copy(alpha = shimmer),
                fontSize = (style.size + 4).coerceIn(16, 30).sp,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                letterSpacing = style.tracking.sp
            )
        }
        if (style.body.isNotBlank()) {
            Text(style.body, color = ink.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TelemetryMetricBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(style.title, color = ink, fontSize = 13.sp, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("+18.4%", color = accent, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
        Text("99.98%", color = ink, fontSize = (style.size + 8).coerceIn(22, 32).sp, fontWeight = fontWeight, fontFamily = fontFamily)
        LinearProgressIndicator(
            progress = { 0.82f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = accent,
            trackColor = ink.copy(alpha = 0.12f)
        )
    }
}

@Composable
private fun AgentActivityBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
            Text(style.title, color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = fontFamily)
            Spacer(Modifier.weight(1f))
            Text("LIVE", color = accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        Text(
            text = style.body.ifBlank { "Streaming agent execution trace and token budget." },
            color = ink.copy(alpha = 0.72f),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StructuredSurfaceBlock(
    item: CatalogueItem?,
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (style.showIcon) {
                Box(
                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    val webIcon = blockIconVector(style)
                    if (webIcon != null) Icon(webIcon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    else DottedIcon(name = blockIconDottedName(style.icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = style.title.ifBlank { item?.name ?: "Block" },
                    color = ink,
                    fontSize = style.size.coerceIn(13, 24).sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    letterSpacing = style.tracking.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item != null) {
                    Text(
                        text = "${item.brand.displayName()} · ${item.category}",
                        color = accent,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        if (style.body.isNotBlank()) {
            Text(
                text = style.body,
                color = ink.copy(alpha = 0.76f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BlockIconBadge(style: BlockStyle, tint: Color, size: Int = 28) {
    if (!style.showIcon) return
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        val webIcon = blockIconVector(style)
        if (webIcon != null) Icon(
            webIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.58f).dp)
        ) else DottedIcon(
            name = blockIconDottedName(style.icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.58f).dp)
        )
    }
}

@Composable
private fun ControlBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    var active by remember { mutableStateOf(true) }
    var level by remember { mutableStateOf(0.64f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BlockIconBadge(style, accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(style.title, color = ink, fontSize = 14.sp, fontFamily = fontFamily, fontWeight = fontWeight)
                Text(style.body, color = ink.copy(alpha = 0.62f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("LIVE", color = accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Enabled", color = ink.copy(alpha = 0.72f), fontSize = 11.sp, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(24.dp)
                    .clip(CircleShape)
                    .background(if (active) accent else ink.copy(alpha = 0.2f))
                    .clickable { active = !active }
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(if (active) Alignment.CenterEnd else Alignment.CenterStart)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Level", color = ink.copy(alpha = 0.72f), fontSize = 11.sp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.12f))
            ) {
                Box(Modifier.fillMaxWidth(level).height(6.dp).clip(CircleShape).background(accent))
            }
            Text("${(level * 100).toInt()}%", color = accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

private enum class NavMode { COMMAND, FOLDER, DOCK, SIDEBAR, TABS }

private fun navModeFor(item: CatalogueItem?): NavMode {
    val id = item?.id?.lowercase().orEmpty()
    val cat = item?.category?.lowercase().orEmpty()
    return when {
        id.contains("command") || cat.contains("command") -> NavMode.COMMAND
        id.contains("folder") -> NavMode.FOLDER
        id.contains("dock") -> NavMode.DOCK
        id.contains("sidebar") || cat.contains("sidebar") -> NavMode.SIDEBAR
        else -> NavMode.TABS
    }
}

@Composable
private fun NavigationBlock(
    item: CatalogueItem?,
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    var picked by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            BlockIconBadge(style, accent, 26)
            Column(modifier = Modifier.weight(1f)) {
                Text(style.title, color = ink, fontSize = 13.sp, fontFamily = fontFamily, fontWeight = fontWeight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(style.body, color = ink.copy(alpha = 0.6f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        when (navModeFor(item)) {
            NavMode.COMMAND -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ink.copy(alpha = 0.06f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Search or jump to…", color = ink.copy(alpha = 0.48f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("⌘K", color = ink.copy(alpha = 0.4f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                    listOf("Open board" to "⌘O", "Export poster" to "⇧E", "Motion & export" to "M").forEach { (label, key) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                            Text(label, color = ink, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            Text(key, color = ink.copy(alpha = 0.42f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            NavMode.FOLDER -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(accent.copy(alpha = 0.10f + idx * 0.05f))
                                .border(1.dp, ink.copy(alpha = 0.12f), RoundedCornerShape(9.dp))
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            DottedIcon(name = "layers", contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text("0${idx + 1}", color = ink, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text("3 boards · updated 4 min ago", color = ink.copy(alpha = 0.52f), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
            NavMode.DOCK -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "spark" to "Home",
                        "layers" to "Layers",
                        "heart" to "Like",
                        "star" to "Saved"
                    ).forEachIndexed { idx, (icon, label) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) accent else ink.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                DottedIcon(name = icon, contentDescription = label, tint = if (idx == 0) Color.White else ink, modifier = Modifier.size(15.dp))
                            }
                            Text(label, color = ink.copy(alpha = 0.62f), fontSize = 8.sp)
                        }
                    }
                }
            }
            NavMode.SIDEBAR -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Overview", "Layers", "Motion").forEachIndexed { idx, label ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (idx == 0) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(if (idx == 0) accent else ink.copy(alpha = 0.3f)))
                            Text(label, color = if (idx == 0) accent else ink.copy(alpha = 0.72f), fontSize = 10.sp, modifier = Modifier.weight(1f))
                            if (idx == 0) Text("LIVE", color = accent, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
            NavMode.TABS -> {
                val tabs = listOf("Overview", "Tokens", "Motion")
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(style.radius.dp)).background(ink.copy(alpha = 0.06f)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape((style.radius - 4).coerceAtLeast(4).dp))
                                .background(if (idx == picked) accent else Color.Transparent)
                                .clickable { picked = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (idx == picked) Color.White else ink.copy(alpha = 0.68f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataTableBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    val rows = listOf(
        Triple("Hero section", "Live", "128"),
        Triple("Pricing card", "Draft", "96"),
        Triple("Motion test", "Live", "64")
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlockIconBadge(style, accent, 24)
            Text(style.title, color = ink, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = fontWeight, modifier = Modifier.weight(1f))
            Text("+12.4%", color = accent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("LAYER", color = ink.copy(alpha = 0.45f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1.6f))
            Text("STATUS", color = ink.copy(alpha = 0.45f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
            Text("VIEWS", color = ink.copy(alpha = 0.45f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.8f))
        }
        rows.forEach { (name, status, views) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(modifier = Modifier.weight(1.6f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Text(name, color = ink, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        status,
                        color = if (status == "Live") accent else ink.copy(alpha = 0.55f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.clip(CircleShape).background(if (status == "Live") accent.copy(alpha = 0.12f) else ink.copy(alpha = 0.06f)).padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(views, color = ink.copy(alpha = 0.72f), fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun FormField(label: String, ink: Color, surface: Color, radius: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius.dp))
            .background(surface.copy(alpha = 0.55f))
            .border(1.dp, ink.copy(alpha = 0.12f), RoundedCornerShape(radius.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, color = ink.copy(alpha = 0.48f), fontSize = 9.sp)
    }
}

@Composable
private fun FormBlock(
    item: CatalogueItem?,
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    val id = item?.id?.lowercase().orEmpty()
    val cat = item?.category?.lowercase().orEmpty()
    val upload = id.contains("upload") || cat.contains("file upload")
    val login = id.contains("login") || cat.contains("login")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            BlockIconBadge(style, accent, 22)
            Text(style.title, color = ink, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = fontWeight, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (upload) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.06f))
                    .padding(vertical = 8.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                                        DottedIcon(name = "layers", contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text("Drop a file or browse", color = ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("PNG · PDF · SVG · 20 MB", color = ink.copy(alpha = 0.5f), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
        } else {
            FormField(if (login) "Email address" else "Search or enter a value", ink, surface, style.radius)
            if (login) FormField("Password", ink, surface, style.radius)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent)
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (login) "Sign in" else "Continue", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                if (login) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(1.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(7.dp))
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("G", color = ink.copy(alpha = 0.72f), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun OverlayBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(ink.copy(alpha = 0.10f))
            .padding(7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(style.radius.dp))
                .background(surface)
                .border(1.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(style.radius.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                BlockIconBadge(style, accent, 22)
                Text(style.title, color = ink, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = fontWeight, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("ESC", color = ink.copy(alpha = 0.4f), fontSize = 7.sp, fontFamily = FontFamily.Monospace)
            }
            Text(style.body, color = ink.copy(alpha = 0.66f), fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).border(1.dp, ink.copy(alpha = 0.16f), RoundedCornerShape(6.dp)).padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Cancel", color = ink.copy(alpha = 0.7f), fontSize = 9.sp) }
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(accent).padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Confirm", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun SectionBlock(
    item: CatalogueItem?,
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    val id = item?.id?.lowercase().orEmpty()
    val cat = item?.category?.lowercase().orEmpty()
    val pricing = id.contains("pricing") || cat.contains("pricing")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = (item?.brand?.displayName() ?: "Section").uppercase() + " / " + (item?.category ?: "Block").uppercase(),
                color = accent,
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            BlockIconBadge(style, accent, 22)
        }
        Text(
            text = style.title,
            color = ink,
            fontSize = (style.size + 2).coerceIn(16, 24).sp,
            lineHeight = (style.size + 6).sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = style.tracking.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(style.body, color = ink.copy(alpha = 0.66f), fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (pricing) "$24 / month" else "No credit card",
                color = if (pricing) ink else ink.copy(alpha = 0.45f),
                fontSize = if (pricing) 13.sp else 8.sp,
                fontFamily = fontFamily,
                fontWeight = if (pricing) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(accent).padding(horizontal = 11.dp, vertical = 6.dp)
            ) { Text(if (pricing) "Choose plan" else "Get started", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun MediaBlock(
    item: CatalogueItem?,
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    val id = item?.id?.lowercase().orEmpty()
    val cat = item?.category?.lowercase().orEmpty()
    val audio = id.contains("sound") || id.contains("audio") || cat.contains("sound")
    val video = id.contains("video") || cat.contains("video")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(Brush.linearGradient(listOf(surface, accent.copy(alpha = 0.32f))))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                if (audio) "AUDIO" else if (video) "VIDEO" else "VISUAL",
                color = accent,
                fontSize = 7.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).background(accent.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Text(style.title, color = ink, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = fontWeight, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BlockIconBadge(style, accent, 22)
        }
        if (audio) {
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                repeat(18) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((6 + (idx * 7) % 22).dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.42f + (idx % 3) * 0.16f))
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("00:12", color = ink.copy(alpha = 0.6f), fontSize = 8.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                Text("Tap to play", color = accent, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), surface.copy(alpha = 0.2f)))),
                contentAlignment = Alignment.Center
            ) {
                if (video) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(accent),
                        contentAlignment = Alignment.Center
                    ) { DottedIcon(name = "play", contentDescription = "Play", tint = Color.White, modifier = Modifier.size(18.dp)) }
                } else {
                    Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(accent.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                        BlockIconBadge(style, Color.White, 22)
                    }
                }
            }
            Text(style.body, color = ink.copy(alpha = 0.68f), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TimelineBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    val events = listOf("JAN 04" to style.title.ifBlank { "First chapter" }, "MAR 12" to "Second chapter", "JUN 20" to "Third chapter")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BlockIconBadge(style, accent, 25)
            Text(style.title, color = ink, fontSize = 12.sp, fontFamily = fontFamily, fontWeight = fontWeight, modifier = Modifier.weight(1f))
            Text("PLAY", color = accent, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(accent.copy(alpha = 0.25f)))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            events.forEach { (date, title) ->
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(date, color = accent, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text(title, color = ink, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("00:00", color = ink.copy(alpha = 0.45f), fontSize = 9.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
            Text("02:24", color = ink.copy(alpha = 0.45f), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun NotFoundBlock(
    style: BlockStyle,
    surface: Color,
    ink: Color,
    accent: Color,
    fontFamily: FontFamily,
    fontWeight: FontWeight
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(style.radius.dp))
            .background(surface)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("404", color = accent.copy(alpha = 0.32f), fontSize = 32.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BlockIconBadge(style, accent, 20)
                        Text(
                style.title.ifBlank { "Page not found" },
                color = ink,
                fontSize = 11.sp,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(style.body, color = ink.copy(alpha = 0.62f), fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(accent).padding(horizontal = 11.dp, vertical = 5.dp)
        ) { Text("Back to board", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold) }
    }
}
