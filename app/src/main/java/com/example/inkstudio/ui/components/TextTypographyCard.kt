package com.example.inkstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.inkstudio.engine.TypographyMath
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.ui.sheets.SheetSlider
import com.example.inkstudio.ui.theme.Jakarta
import com.example.inkstudio.ui.theme.Mono
import com.example.inkstudio.ui.theme.StudioFonts
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Full typography & text editing panel for selected NodeType.TEXT layers inside the Inspector.
 * Uses 48dp touch targets across all chips, toggles, and buttons.
 */
@Composable
fun TextTypographyCard(
    node: SceneNode,
    backgroundHex: String,
    recentColors: List<String>,
    onUpdateNode: (recordHistory: Boolean, (SceneNode) -> SceneNode) -> Unit,
    onApplyTextColor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = rememberGatedHaptic()
    val surface = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
    val cardBg = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    var lastSizeTick by remember(node.id) { mutableIntStateOf(node.fontSize.roundToInt()) }
    val activeColor = node.textColorHex?.takeIf { it.startsWith("#") }
        ?: node.fill.solidHex.takeIf { it.startsWith("#") }
        ?: "#F2EEE6"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surface)
            .border(1.dp, outline, RoundedCornerShape(14.dp))
            .padding(12.dp)
            .testTag("text_typography_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "TYPOGRAPHY",
            fontFamily = Mono,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = accent
        )

        // Editable text box (multi-line)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(cardBg)
                .border(1.dp, outline, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = node.text ?: "",
                onValueChange = { next ->
                    onUpdateNode(true) { n ->
                        n.copy(text = next, name = next.lineSequence().firstOrNull()?.take(22)?.ifBlank { "Text" } ?: "Text")
                    }
                },
                textStyle = TextStyle(
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    color = ink
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inspector_text_input")
            )
            if ((node.text ?: "").isEmpty()) {
                Text(
                    text = "Enter text…",
                    fontFamily = Jakarta,
                    fontSize = 14.sp,
                    color = muted
                )
            }
        }

        // One-tap type scale presets
        TypeSectionLabel("SCALE PRESETS", muted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TypographyMath.TypePreset.entries.forEach { preset ->
                val isMatch = node.fontSize.roundToInt() == preset.fontSize.roundToInt() &&
                    node.fontWeight == preset.fontWeight &&
                    node.textTransform.equals(preset.textTransform, ignoreCase = true)
                TypeChip(
                    label = preset.label,
                    active = isMatch,
                    accent = accent,
                    ink = ink,
                    muted = muted,
                    outline = outline,
                    testTag = "type_preset_${preset.id}",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateNode(true) { n ->
                            n.copy(
                                fontSize = preset.fontSize,
                                fontWeight = preset.fontWeight,
                                lineHeightMultiplier = preset.lineHeightMultiplier,
                                letterSpacingEm = preset.letterSpacingEm,
                                textTransform = preset.textTransform
                            )
                        }
                    }
                )
            }
        }

        // Font family row (Classic)
        TypeSectionLabel("FONT · ${TypographyMath.displayName(node.fontFamily).uppercase(Locale.US)}", muted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TypographyMath.FONT_FAMILIES.forEach { fam ->
                val active = node.fontFamily.equals(fam, ignoreCase = true)
                TypeChip(
                    label = fam,
                    active = active,
                    accent = accent,
                    ink = ink,
                    muted = muted,
                    outline = outline,
                    modifier = Modifier.weight(1f),
                    testTag = "type_font_${fam.lowercase(Locale.US)}",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateNode(true) { n -> n.copy(fontFamily = fam) }
                    }
                )
            }
        }

        // Google Fonts picker (bundled offline TTFs with search & live preview)
        var googleFontCategory by remember { mutableStateOf("All") }
        var googleFontQuery by remember { mutableStateOf("") }
        val filteredGoogleFonts = remember(googleFontCategory, googleFontQuery) {
            TypographyMath.filterGoogleFonts(googleFontCategory, googleFontQuery)
        }
        TypeSectionLabel("GOOGLE FONTS (${filteredGoogleFonts.size})", muted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(cardBg)
                .border(1.dp, outline, RoundedCornerShape(10.dp))
                .padding(start = 10.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = muted,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                BasicTextField(
                    value = googleFontQuery,
                    onValueChange = { googleFontQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = Jakarta,
                        fontSize = 13.5.sp,
                        color = ink
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("type_gfont_search")
                )
                if (googleFontQuery.isEmpty()) {
                    Text(
                        text = "Search ${TypographyMath.GOOGLE_FONTS.size} Google Fonts…",
                        fontFamily = Jakarta,
                        fontSize = 13.sp,
                        color = muted
                    )
                }
            }
            if (googleFontQuery.isNotEmpty()) {
                IconButton(
                    onClick = { googleFontQuery = "" },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("type_gfont_search_clear")
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Clear font search",
                        tint = muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TypographyMath.GOOGLE_FONT_CATEGORIES.forEach { cat ->
                val active = googleFontCategory == cat
                TypeChip(
                    label = cat,
                    active = active,
                    accent = accent,
                    ink = ink,
                    muted = muted,
                    outline = outline,
                    testTag = "type_gfont_cat_${cat.lowercase(Locale.US)}",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        googleFontCategory = cat
                    }
                )
            }
        }
        if (filteredGoogleFonts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg)
                    .border(1.dp, outline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .testTag("type_gfont_empty"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No fonts match \"$googleFontQuery\"",
                    fontFamily = Jakarta,
                    fontSize = 12.5.sp,
                    color = muted
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("type_google_fonts_strip"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filteredGoogleFonts.forEach { fontOpt ->
                    val active = node.fontFamily.equals(fontOpt.id, ignoreCase = true)
                    val previewFamily = remember(fontOpt.id) { StudioFonts.resolve(fontOpt.id) }
                    Column(
                        modifier = Modifier
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) accent.copy(alpha = 0.18f) else cardBg)
                            .border(1.dp, if (active) accent else outline, RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateNode(true) { n -> n.copy(fontFamily = fontOpt.id) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .semantics { contentDescription = "Apply Google Font ${fontOpt.id}" }
                            .testTag("type_gfont_${fontOpt.id.lowercase(Locale.US).replace(' ', '_')}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Aa",
                            fontFamily = previewFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (active) accent else ink,
                            maxLines = 1
                        )
                        Text(
                            text = fontOpt.label,
                            fontFamily = Jakarta,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ink else muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Weight + Italic row
        TypeSectionLabel("WEIGHT & STYLE", muted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TypographyMath.FONT_WEIGHTS.forEach { w ->
                val active = node.fontWeight == w
                TypeChip(
                    label = w.toString(),
                    active = active,
                    accent = accent,
                    ink = ink,
                    muted = muted,
                    outline = outline,
                    modifier = Modifier.weight(1f),
                    testTag = "type_weight_$w",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateNode(true) { n -> n.copy(fontWeight = w) }
                    }
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateNode(true) { n -> n.copy(textItalic = !n.textItalic) }
                    }
                    .semantics { contentDescription = if (node.textItalic) "Turn italic off" else "Turn italic on" }
                    .testTag("type_italic_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (node.textItalic) accent.copy(alpha = 0.18f) else cardBg)
                        .border(1.dp, if (node.textItalic) accent else outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.FormatItalic,
                        contentDescription = null,
                        tint = if (node.textItalic) accent else ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Alignment + Case row
        TypeSectionLabel("ALIGNMENT & CASE", muted)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple("left", "Align left", Icons.AutoMirrored.Rounded.FormatAlignLeft),
                Triple("center", "Align center", Icons.Rounded.FormatAlignCenter),
                Triple("right", "Align right", Icons.AutoMirrored.Rounded.FormatAlignRight)
            ).forEach { (alignId, desc, icon) ->
                val active = node.textAlign.equals(alignId, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateNode(true) { n -> n.copy(textAlign = alignId) }
                        }
                        .semantics { contentDescription = desc }
                        .testTag("type_align_$alignId"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 42.dp, height = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) accent.copy(alpha = 0.18f) else cardBg)
                            .border(1.dp, if (active) accent else outline, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = if (active) accent else ink, modifier = Modifier.size(17.dp))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            listOf("none" to "Aa", "uppercase" to "AA", "lowercase" to "aa", "title" to "Tt").forEach { (caseId, label) ->
                val active = node.textTransform.equals(caseId, ignoreCase = true)
                TypeChip(
                    label = label,
                    active = active,
                    accent = accent,
                    ink = ink,
                    muted = muted,
                    outline = outline,
                    testTag = "type_case_$caseId",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateNode(true) { n -> n.copy(textTransform = caseId) }
                    }
                )
            }
        }

        // Font size slider
        SliderHeader("FONT SIZE", "${node.fontSize.roundToInt()} px", ink, muted)
        SheetSlider(
            value = node.fontSize.coerceIn(10f, 96f),
            min = 10f,
            max = 96f,
            onValueChange = { v ->
                val rounded = v.roundToInt()
                if (rounded != lastSizeTick) {
                    lastSizeTick = rounded
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onUpdateNode(false) { n -> n.copy(fontSize = rounded.toFloat()) }
            },
            trackColor = outline,
            accent = accent,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("type_size_slider")
        )

        // Line height slider
        SliderHeader(
            "LINE HEIGHT",
            "${String.format(Locale.US, "%.2f", node.lineHeightMultiplier)}×",
            ink,
            muted
        )
        SheetSlider(
            value = node.lineHeightMultiplier.coerceIn(0.85f, 2.4f),
            min = 0.85f,
            max = 2.4f,
            onValueChange = { v ->
                val snapped = (v * 20f).roundToInt() / 20f
                onUpdateNode(false) { n -> n.copy(lineHeightMultiplier = snapped) }
            },
            trackColor = outline,
            accent = accent,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("type_line_height_slider")
        )

        // Letter spacing slider
        val lsDisplay = if (node.letterSpacingEm == 0f) "Auto" else String.format(Locale.US, "%+.2fem", node.letterSpacingEm)
        SliderHeader("LETTER SPACING", lsDisplay, ink, muted)
        SheetSlider(
            value = node.letterSpacingEm.coerceIn(-0.08f, 0.30f),
            min = -0.08f,
            max = 0.30f,
            onValueChange = { v ->
                val snapped = (v * 100f).roundToInt() / 100f
                onUpdateNode(false) { n -> n.copy(letterSpacingEm = snapped) }
            },
            trackColor = outline,
            accent = accent,
            thumbRadius = 10.dp,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("type_letter_spacing_slider")
        )

        // Contrast & recent colors
        ColorContrastBar(
            foregroundHex = activeColor,
            backgroundHex = backgroundHex,
            recentColors = recentColors,
            onSelectSwatch = onApplyTextColor
        )
    }
}

@Composable
private fun TypeSectionLabel(label: String, muted: Color) {
    Text(
        text = label,
        fontFamily = Mono,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp,
        color = muted
    )
}

@Composable
private fun SliderHeader(label: String, value: String, ink: Color, muted: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontFamily = Mono, fontSize = 12.sp, letterSpacing = 0.8.sp, color = muted)
        Text(text = value, fontFamily = Mono, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = ink)
    }
}

@Composable
private fun TypeChip(
    label: String,
    active: Boolean,
    accent: Color,
    ink: Color,
    muted: Color,
    outline: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (active) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface)
                .border(1.dp, if (active) accent else outline, RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = Jakarta,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontStyle = FontStyle.Normal,
                color = if (active) ink else muted,
                maxLines = 1
            )
        }
    }
}
