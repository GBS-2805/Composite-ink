package com.example.inkstudio.engine

import com.example.inkstudio.model.CharacterStyle
import com.example.inkstudio.model.GroupStyle
import com.example.inkstudio.model.ParagraphStyle

/** What happens to local and character formatting when a paragraph style is applied. */
enum class StyleOverrideChoice(val label: String) {
    KEEP_LOCAL_AND_CHARACTER("Keep local"),
    DROP_LOCAL_KEEP_CHARACTER("Keep character"),
    DROP_ALL("Drop both")
}

object TextStyleOps {
    fun resolveParagraph(style: ParagraphStyle, all: List<ParagraphStyle>): ParagraphStyle {
        val visited = HashSet<String>()
        fun resolve(s: ParagraphStyle): ParagraphStyle {
            val baseId = s.basedOnId ?: return s
            if (!visited.add(s.id)) return s
            val base = all.firstOrNull { it.id == baseId }?.let { resolve(it) } ?: return s
            visited.remove(s.id)
            fun pick(field: String, child: String, parent: String): String =
                if (field in s.overrides) child else parent
            fun pickF(field: String, child: Float, parent: Float): Float =
                if (field in s.overrides) child else parent
            val color = if ("colorHex" in s.overrides) s.colorHex else base.colorHex
            return s.copy(
                fontFamily = pick("fontFamily", s.fontFamily, base.fontFamily),
                fontWeight = if ("fontWeight" in s.overrides) s.fontWeight else base.fontWeight,
                fontSize = pickF("fontSize", s.fontSize, base.fontSize),
                lineHeight = pickF("lineHeight", s.lineHeight, base.lineHeight),
                letterSpacingEm = pickF("letterSpacingEm", s.letterSpacingEm, base.letterSpacingEm),
                align = pick("align", s.align, base.align),
                colorHex = color,
                spaceBefore = pickF("spaceBefore", s.spaceBefore, base.spaceBefore),
                spaceAfter = pickF("spaceAfter", s.spaceAfter, base.spaceAfter)
            )
        }
        return resolve(style)
    }

    fun paragraphOverrides(base: ParagraphStyle, child: ParagraphStyle, all: List<ParagraphStyle> = listOf(base)): Set<String> {
        val b = resolveParagraph(base, all)
        val out = LinkedHashSet<String>()
        if (child.fontFamily != b.fontFamily) out += "fontFamily"
        if (child.fontWeight != b.fontWeight) out += "fontWeight"
        if (child.fontSize != b.fontSize) out += "fontSize"
        if (child.lineHeight != b.lineHeight) out += "lineHeight"
        if (child.letterSpacingEm != b.letterSpacingEm) out += "letterSpacingEm"
        if (child.align != b.align) out += "align"
        if (child.colorHex != b.colorHex) out += "colorHex"
        if (child.spaceBefore != b.spaceBefore) out += "spaceBefore"
        if (child.spaceAfter != b.spaceAfter) out += "spaceAfter"
        return out
    }

    fun resolveCharacter(style: CharacterStyle, all: List<CharacterStyle>): CharacterStyle {
        val visited = HashSet<String>()
        fun resolve(s: CharacterStyle): CharacterStyle {
            val baseId = s.basedOnId ?: return s
            if (!visited.add(s.id)) return s
            val base = all.firstOrNull { it.id == baseId }?.let { resolve(it) } ?: return s
            visited.remove(s.id)
            return s.copy(
                fontFamily = if ("fontFamily" in s.overrides) s.fontFamily else base.fontFamily,
                fontWeight = if ("fontWeight" in s.overrides) s.fontWeight else base.fontWeight,
                fontSize = if ("fontSize" in s.overrides) s.fontSize else base.fontSize,
                letterSpacingEm = if ("letterSpacingEm" in s.overrides) s.letterSpacingEm else base.letterSpacingEm,
                textTransform = if ("textTransform" in s.overrides) s.textTransform else base.textTransform,
                colorHex = if ("colorHex" in s.overrides) s.colorHex else base.colorHex
            )
        }
        return resolve(style)
    }

    fun characterOverrides(base: CharacterStyle, child: CharacterStyle, all: List<CharacterStyle> = listOf(base)): Set<String> {
        val b = resolveCharacter(base, all)
        val out = LinkedHashSet<String>()
        if (child.fontFamily != b.fontFamily) out += "fontFamily"
        if (child.fontWeight != b.fontWeight) out += "fontWeight"
        if (child.fontSize != b.fontSize) out += "fontSize"
        if (child.letterSpacingEm != b.letterSpacingEm) out += "letterSpacingEm"
        if (child.textTransform != b.textTransform) out += "textTransform"
        if (child.colorHex != b.colorHex) out += "colorHex"
        return out
    }

    fun paragraphFields(s: ParagraphStyle): Map<String, Any?> = linkedMapOf(
        "fontFamily" to s.fontFamily, "fontWeight" to s.fontWeight, "fontSize" to s.fontSize,
        "lineHeight" to s.lineHeight, "letterSpacingEm" to s.letterSpacingEm,
        "align" to s.align, "colorHex" to s.colorHex,
        "spaceBefore" to s.spaceBefore, "spaceAfter" to s.spaceAfter
    )

    fun characterFields(s: CharacterStyle): Map<String, Any?> = linkedMapOf(
        "fontFamily" to s.fontFamily, "fontWeight" to s.fontWeight, "fontSize" to s.fontSize,
        "letterSpacingEm" to s.letterSpacingEm, "textTransform" to s.textTransform,
        "colorHex" to s.colorHex
    )

    /**
     * Computes overrides for an edited style. A field the user did not change
     * keeps its inherited or overridden state; a changed field becomes an
     * override only when it differs from the resolved base.
     */
    fun mergeOverrides(
        oldOverrides: Set<String>,
        oldFields: Map<String, Any?>,
        newFields: Map<String, Any?>,
        baseFields: Map<String, Any?>
    ): Set<String> {
        val out = LinkedHashSet<String>()
        for (field in newFields.keys) {
            val newValue = newFields[field]
            val changed = newValue != oldFields[field]
            if (changed || field in oldOverrides) {
                if (newValue != baseFields[field]) out += field
            }
        }
        return out
    }

    fun paragraphChain(styleId: String?, all: List<ParagraphStyle>): Set<String> {
        val out = LinkedHashSet<String>()
        var cur = styleId
        while (cur != null && out.add(cur)) {
            cur = all.firstOrNull { it.id == cur }?.basedOnId
        }
        return out
    }

    fun characterChain(styleId: String?, all: List<CharacterStyle>): Set<String> {
        val out = LinkedHashSet<String>()
        var cur = styleId
        while (cur != null && out.add(cur)) {
            cur = all.firstOrNull { it.id == cur }?.basedOnId
        }
        return out
    }

    fun resolveGroup(style: GroupStyle, all: List<GroupStyle>): GroupStyle {
        val visited = HashSet<String>()
        fun resolve(s: GroupStyle): GroupStyle {
            val baseId = s.basedOnId ?: return s
            if (!visited.add(s.id)) return s
            val base = all.firstOrNull { it.id == baseId }?.let { resolve(it) } ?: return s
            visited.remove(s.id)
            return s.copy(
                paragraphStyleIds = (base.paragraphStyleIds + s.paragraphStyleIds).distinct(),
                characterStyleIds = (base.characterStyleIds + s.characterStyleIds).distinct()
            )
        }
        return resolve(style)
    }
}
