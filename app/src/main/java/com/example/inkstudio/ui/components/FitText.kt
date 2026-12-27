package com.example.inkstudio.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * One-line text that shrinks its font size until the full text fits the width it is
 * given. At large font scales the label gets smaller instead of being cut at the
 * screen edge. It only falls back to an ellipsis below [minFontSize].
 */
@Composable
fun FitText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    minFontSize: TextUnit = 6.sp,
    maxLines: Int = 1
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth && maxWidthPx > 0
        val fitted = remember(
            text, fontSize, maxWidthPx, bounded, fontFamily, fontWeight, letterSpacing,
            density.density, density.fontScale
        ) {
            if (fontSize == TextUnit.Unspecified || !bounded) {
                fontSize
            } else {
                val style = TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing
                )
                val floor = minOf(fontSize.value, minFontSize.value)
                var size = fontSize.value
                var guard = 0
                while (guard < 8) {
                    guard++
                    val width = measurer.measure(
                        text = text,
                        style = style.copy(fontSize = size.sp),
                        softWrap = false,
                        maxLines = maxLines
                    ).size.width
                    if (width <= maxWidthPx || size <= floor) break
                    val next = (size * maxWidthPx.toFloat() / width.toFloat() * 0.96f)
                        .coerceAtLeast(floor)
                    if (next >= size) break
                    size = next
                }
                size.sp
            }
        }
        val fittedLine = if (lineHeight != TextUnit.Unspecified && fontSize != TextUnit.Unspecified &&
            fontSize.value > 0f && fitted.value < fontSize.value
        ) {
            (lineHeight.value * fitted.value / fontSize.value).sp
        } else {
            lineHeight
        }
        Text(
            text = text,
            color = color,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fitted,
            letterSpacing = letterSpacing,
            lineHeight = fittedLine,
            maxLines = maxLines,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Text that wraps onto up to [maxLines] lines and shrinks its font size until the
 * whole text fits the width it is given. Long titles stay readable instead of
 * being cut with an ellipsis. It only falls back to an ellipsis below [minFontSize].
 */
@Composable
fun FitWrapText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    minFontSize: TextUnit = 12.sp,
    maxLines: Int = 2
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val bounded = constraints.hasBoundedWidth && maxWidthPx > 0
        val fitted = remember(
            text, fontSize, maxWidthPx, bounded, maxLines, fontFamily, fontWeight,
            letterSpacing, density.density, density.fontScale
        ) {
            if (fontSize == TextUnit.Unspecified || !bounded) {
                fontSize
            } else {
                val style = TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing
                )
                val floor = minOf(fontSize.value, minFontSize.value)
                var size = fontSize.value
                var guard = 0
                val textConstraints = Constraints(maxWidth = maxWidthPx)
                while (guard < 12) {
                    guard++
                    val layout = measurer.measure(
                        text = text,
                        style = style.copy(fontSize = size.sp),
                        overflow = TextOverflow.Ellipsis,
                        softWrap = true,
                        maxLines = maxLines,
                        constraints = textConstraints
                    )
                    val cut = layout.lineCount > maxLines ||
                        (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
                    if (!cut || size <= floor) break
                    val next = (size * 0.94f).coerceAtLeast(floor)
                    if (next >= size) break
                    size = next
                }
                size.sp
            }
        }
        val fittedLine = if (lineHeight != TextUnit.Unspecified && fontSize != TextUnit.Unspecified &&
            fontSize.value > 0f && fitted.value < fontSize.value
        ) {
            (lineHeight.value * fitted.value / fontSize.value).sp
        } else {
            lineHeight
        }
        Text(
            text = text,
            color = color,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fitted,
            letterSpacing = letterSpacing,
            lineHeight = fittedLine,
            maxLines = maxLines,
            softWrap = true,
            overflow = TextOverflow.Ellipsis
        )
    }
}
