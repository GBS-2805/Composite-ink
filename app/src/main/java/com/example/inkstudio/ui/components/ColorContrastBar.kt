package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.LayoutMath
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.parseHexColor

/**
 * Compact reusable strip showing live WCAG contrast between [foregroundHex] and
 * [backgroundHex] plus persisted recent color swatches with 48dp touch targets.
 */
@Composable
fun ColorContrastBar(
    foregroundHex: String,
    backgroundHex: String,
    recentColors: List<String>,
    onSelectSwatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fgNorm = LayoutMath.normalizeHex6(foregroundHex) ?: "#F2EEE6"
    val bgNorm = LayoutMath.normalizeHex6(backgroundHex) ?: "#121211"
    val ratio = LayoutMath.colorContrastRatio(fgNorm, bgNorm)
    val grade = LayoutMath.wcagGrade(ratio)
    val ratioText = LayoutMath.formatContrastRatio(ratio)

    val gradeBg = when (grade) {
        "AAA" -> Color(0xFF1F6E43)
        "AA" -> Color(0xFF2563EB)
        "AA Lg" -> Color(0xFFB45309)
        else -> Color(0xFFB91C1C)
    }

    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val outlineColor = MaterialTheme.colorScheme.outline
    val inkColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(surfaceColor)
            .border(1.dp, outlineColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("color_contrast_bar"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(parseHexColor(fgNorm))
                        .border(1.dp, outlineColor, RoundedCornerShape(4.dp))
                )
                Text(
                    text = "on",
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    color = mutedColor
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(parseHexColor(bgNorm))
                        .border(1.dp, outlineColor, RoundedCornerShape(4.dp))
                )
                Text(
                    text = "$ratioText",
                    fontFamily = Mono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkColor
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(gradeBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("wcag_grade_badge")
            ) {
                Text(
                    text = "WCAG $grade",
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }
        }

        if (recentColors.isNotEmpty()) {
            Text(
                text = "RECENT COLORS",
                fontFamily = Mono,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                color = mutedColor
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                recentColors.take(12).forEach { hex ->
                    val normalized = LayoutMath.normalizeHex6(hex) ?: return@forEach
                    val selected = normalized.equals(fgNorm, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable { onSelectSwatch(normalized) }
                            .semantics { contentDescription = "Apply recent color $normalized" }
                            .testTag("recent_swatch_${normalized.removePrefix("#")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(parseHexColor(normalized))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else outlineColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Colors you pick will appear here for one-tap reuse.",
                fontFamily = Mono,
                fontSize = 12.sp,
                color = mutedColor,
                modifier = Modifier.height(16.dp)
            )
        }
    }
}
