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
import com.example.inkstudio.model.BrandId
import com.example.inkstudio.model.CatalogueItem
import com.example.inkstudio.ui.theme.parseHexColor

fun blockIconVector(name: BlockIconName): ImageVector = when (name) {
    BlockIconName.SPARKLES -> Icons.Rounded.AutoAwesome
    BlockIconName.ZAP -> Icons.Rounded.Bolt
    BlockIconName.LAYERS -> Icons.Rounded.Layers
    BlockIconName.ARROW -> Icons.AutoMirrored.Rounded.ArrowForward
    BlockIconName.PLAY -> Icons.Rounded.PlayArrow
    BlockIconName.HEART -> Icons.Rounded.Favorite
    BlockIconName.STAR -> Icons.Rounded.Star
    BlockIconName.POINTER -> Icons.Rounded.Mouse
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
        val brand = item?.brand ?: BrandId.beui

        when {
            id.contains("heat-word") -> BenchoHeatWordBlock(style, ink, accent, fontFamily)
            id.contains("drag-ball") -> BenchoDragBallBlock(style, surface, ink, accent, interactive)
            id.contains("liq-toggle") || cat.contains("toggle") -> BenchoLiquidToggleBlock(style, ink, accent, fontFamily)
            id.contains("signature") -> BenchoSignatureBlock(style, surface, ink, accent, interactive)
            id.contains("wake-slider") || cat.contains("slider") -> BenchoLikeAndSliderBlock(true, style, ink, accent, fontFamily)
            id.contains("like") -> BenchoLikeAndSliderBlock(false, style, ink, accent, fontFamily)
            brand == BrandId.reactbits || cat.contains("text animation") -> {
                AnimatedTextBlock(style, surface, ink, accent, fontFamily, fontWeight, interactive)
            }
            cat.contains("button") || id.contains("button") || id.contains("cta") -> {
                SpringButtonBlock(style, surface, ink, accent, fontFamily, fontWeight)
            }
            cat.contains("navigation") || id.contains("tabs") || id.contains("dock") -> {
                SpringTabsBlock(style, surface, ink, accent, fontFamily)
            }
            cat.contains("chart") || cat.contains("stat") || cat.contains("metric") || id.contains("chart") || id.contains("meter") -> {
                TelemetryMetricBlock(style, surface, ink, accent, fontFamily, fontWeight)
            }
            cat.contains("agent") || id.contains("agent") || id.contains("chat") -> {
                AgentActivityBlock(style, surface, ink, accent, fontFamily)
            }
            else -> {
                StructuredSurfaceBlock(item, style, surface, ink, accent, fontFamily, fontWeight)
            }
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
                Icon(blockIconVector(style.icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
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
                Icon(blockIconVector(style.icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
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
                    Icon(blockIconVector(style.icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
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
