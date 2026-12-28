package com.example.inkstudio.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.inkstudio.ui.theme.DottedIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Small shared pieces copied from public/mockups/native/_sheet.css.
 * Keep the mockup's numbers here instead of re-inventing them per screen.
 */

/** One sheet handle for every modal and full page; it follows the shared accent token. */
@Composable
fun MockupSheetHandle(
    alpha: Float = 0.9f,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(4.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = alpha),
                    RoundedCornerShape(99.dp)
                )
        )
    }
}

@Composable
fun MockupMono(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 11.5.sp,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tracking: TextUnit = 0.9.sp,
    weight: FontWeight = FontWeight.Medium,
    maxLines: Int = 1
) {
    Text(
        text = text,
        modifier = modifier,
        fontFamily = Mono,
        fontSize = size,
        lineHeight = size * 1.18f,
        letterSpacing = tracking,
        fontWeight = weight,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** The mockup .sec row: mono label left, mono detail right. */
@Composable
fun MockupSection(
    title: String,
    detail: String = "",
    modifier: Modifier = Modifier,
    topPadding: Dp = 12.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        MockupMono(
            text = title.uppercase(),
            color = MaterialTheme.colorScheme.onSurface,
            size = 11.5.sp,
            weight = FontWeight.Bold,
            tracking = 1.1.sp
        )
        if (detail.isNotEmpty()) {
            MockupMono(text = detail.uppercase(), size = 11.sp, tracking = 0.6.sp)
        }
    }
}

/** Mockup .pill / .brandrow button. */
@Composable
fun MockupPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    fontSize: TextUnit = 12.sp,
    mono: Boolean = true,
    inkSelected: Boolean = false,
    cobaltSelected: Boolean = false,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(99.dp)
    val selectedBg = when {
        cobaltSelected -> MaterialTheme.colorScheme.tertiary
        inkSelected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.primary
    }
    val selectedInk = when {
        cobaltSelected -> MaterialTheme.colorScheme.onTertiary
        inkSelected -> MaterialTheme.colorScheme.background
        else -> MaterialTheme.colorScheme.onPrimary
    }
    Surface(
        shape = shape,
        color = if (selected) selectedBg else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(height)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = if (mono) Mono else Jakarta,
                fontSize = fontSize,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = if (mono) 0.3.sp else (-0.2).sp,
                color = if (selected) selectedInk else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** Mockup .card: 1 dp line, 13 dp radius, flat #18181B surface. */
@Composable
fun MockupCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(13.dp)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(13.dp)
            )
    ) {
        content()
    }
}

/** Card row: 46 dp tall, hairline above. */
@Composable
fun MockupMetaRow(
    label: String,
    value: String,
    showDivider: Boolean = true,
    valueMono: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = if (valueMono) Mono else Jakarta,
                fontSize = if (valueMono) 12.5.sp else 13.sp,
                letterSpacing = if (valueMono) 0.4.sp else 0.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The mockup .btn / .btn.pri row. Primary actions use the mockup cobalt, not the wheel accent. */
@Composable
fun MockupActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    height: Dp = 46.dp,
    enabled: Boolean = true,
    testTag: String? = null,
    outlined: Boolean = false,
    content: (@Composable RowScope.() -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    val onCobalt = MaterialTheme.colorScheme.onTertiary
    Surface(
        shape = shape,
        color = if (outlined) Color.Transparent else MaterialTheme.colorScheme.tertiary,
        border = if (outlined) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
        modifier = modifier
            .height(height)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                DottedIcon(
                    name = icon,
                    contentDescription = null,
                    tint = if (outlined) MaterialTheme.colorScheme.onSurface else onCobalt,
                    modifier = Modifier.padding(end = 5.dp).height(13.dp)
                )
            }
            Text(
                text = text,
                fontFamily = Jakarta,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.1.sp,
                color = if (outlined) MaterialTheme.colorScheme.onSurface else onCobalt,
                maxLines = 1
            )
            if (content != null) content()
        }
    }
}

/** Field box: label over value, 54 dp minimum. */
@Composable
fun MockupField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(),
            fontFamily = Mono,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.7.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = Mono,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/** Switch: 46 x 28, 20 dp knob. */
@Composable
fun MockupSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(28.dp)
            .background(
                if (checked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(99.dp)
            )
            .clickable { onCheckedChange(!checked) }
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (checked) 22.dp else 4.dp, y = 4.dp)
                .width(20.dp)
                .height(20.dp)
                .background(Color.White, RoundedCornerShape(99.dp))
        )
    }
}
