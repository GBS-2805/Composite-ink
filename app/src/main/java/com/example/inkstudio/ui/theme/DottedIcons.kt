package com.example.inkstudio.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The dotted icon brand (mockups/dotted, approved 1.1.23).
 *
 * One 9 x 9 dot grid in a 24-unit box: pitch 2.4, origin 2.4, dot radius 0.95.
 * Round dots only. Same 24-unit footprint and meaning as the line icons.
 * Generated from mockups/dotted/icons.py by mockups/dotted/gen_kotlin.py.
 */
object DottedIcons {
    const val GRID = 9
    const val PITCH = 2.4f
    const val ORIGIN = 2.4f
    const val DOT_R = 0.95f

    /** Two 64-bit words per icon: rows 0..6 in word 0 (63 bits), rows 7..8 in word 1. */
    private val masks: Map<String, LongArray> = mapOf(
        "align-bottom" to longArrayOf(1516170745767526400L, 254L),
        "align-center-x" to longArrayOf(432917175014006784L, 16L),
        "align-center-y" to longArrayOf(361009123656998912L, 0L),
        "align-left" to longArrayOf(540537371263239168L, 2L),
        "align-right" to longArrayOf(4472091970691465216L, 128L),
        "align-top" to longArrayOf(360997441363901440L, 0L),
        "arrow-down" to longArrayOf(1011762905449766912L, 16L),
        "arrow-left" to longArrayOf(144273382997753856L, 0L),
        "arrow-right" to longArrayOf(578730017610006528L, 0L),
        "arrow-up" to longArrayOf(288794436905738240L, 16L),
        "arrow-up-right" to longArrayOf(72340190026326016L, 2L),
        "back" to longArrayOf(72163078704205824L, 8L),
        "blob" to longArrayOf(722969586330238976L, 0L),
        "bolt" to longArrayOf(54255133940301888L, 0L),
        "bookmark" to longArrayOf(4580240140794397950L, 56L),
        "brush" to longArrayOf(506374586925907968L, 12L),
        "bucket" to longArrayOf(868927299290947584L, 0L),
        "card" to longArrayOf(2346456378107362304L, 254L),
        "check" to longArrayOf(282853946491136L, 0L),
        "checkbox" to longArrayOf(-4584328687146106114L, 130305L),
        "checkbox-empty" to longArrayOf(-4584611540824096002L, 130305L),
        "chevron" to longArrayOf(289360678404227072L, 0L),
        "chevron-down" to longArrayOf(565707859296256L, 0L),
        "chevron-up" to longArrayOf(2395288228593664L, 0L),
        "close" to longArrayOf(1226387578426557440L, 130L),
        "cloud" to longArrayOf(3721746677256683520L, 0L),
        "code" to longArrayOf(722977420350586880L, 0L),
        "copy" to longArrayOf(2456654943860849664L, 248L),
        "crop" to longArrayOf(4469968049721051136L, 64L),
        "curvature-pen" to longArrayOf(105691094213056L, 0L),
        "diamond" to longArrayOf(1013186650074783744L, 16L),
        "direct-select" to longArrayOf(36099305620638720L, 50L),
        "distribute-h" to longArrayOf(2347864854649963520L, 130L),
        "distribute-v" to longArrayOf(1970332353297408L, 254L),
        "download" to longArrayOf(2342438606628462592L, 254L),
        "ellipse" to longArrayOf(1229562018014457856L, 56L),
        "expand" to longArrayOf(1226389231468413440L, 131714L),
        "eye" to longArrayOf(1230128818406051840L, 40L),
        "eye-off" to longArrayOf(1230689018506662912L, 168L),
        "fit" to longArrayOf(2341871806266838016L, 198L),
        "focus" to longArrayOf(2341872905778465792L, 198L),
        "folder" to longArrayOf(2346454742231161856L, 254L),
        "folder-open" to longArrayOf(2386776032644963328L, 252L),
        "frame" to longArrayOf(2346454725618695168L, 254L),
        "gear" to longArrayOf(3571452584698378256L, 8316L),
        "gradient" to longArrayOf(3466662339195043327L, 128L),
        "grid" to longArrayOf(2635256575090554880L, 124L),
        "grip" to longArrayOf(720578689168834560L, 0L),
        "group" to longArrayOf(2599642581684468736L, 240L),
        "heart" to longArrayOf(1013186702136442060L, 16L),
        "image" to longArrayOf(3211427333345508352L, 254L),
        "lasso" to longArrayOf(74173338432362512L, 6L),
        "layers" to longArrayOf(3570665537578522624L, 56L),
        "line" to longArrayOf(17454747090944L, 0L),
        "link" to longArrayOf(324901032448540672L, 12L),
        "lock" to longArrayOf(4296381139659026432L, 254L),
        "logout" to longArrayOf(115069828298443776L, 6L),
        "magic-wand" to longArrayOf(72340168526368768L, 2L),
        "minus" to longArrayOf(8521215115264L, 0L),
        "moon" to longArrayOf(1135998854441475072L, 126L),
        "more" to longArrayOf(10033043603456L, 0L),
        "motion" to longArrayOf(108581035731059712L, 2L),
        "move" to longArrayOf(293399680950235152L, 8248L),
        "nav" to longArrayOf(508641840132718592L, 6L),
        "paste" to longArrayOf(4580241240338499708L, 0L),
        "path" to longArrayOf(36178064345923584L, 0L),
        "pause" to longArrayOf(3682128954047594496L, 0L),
        "pen" to longArrayOf(721989096843573248L, 8208L),
        "pencil" to longArrayOf(181133010895208448L, 0L),
        "picker" to longArrayOf(255455598842224640L, 6L),
        "pin" to longArrayOf(288797181926731776L, 16L),
        "play" to longArrayOf(868648285848477696L, 16L),
        "plus" to longArrayOf(288801849471926272L, 0L),
        "polygon" to longArrayOf(3571433824281229312L, 124L),
        "redo" to longArrayOf(110351827945390080L, 28L),
        "refresh" to longArrayOf(1229562000817795088L, 56L),
        "repeat" to longArrayOf(4593750852971266048L, 2L),
        "review" to longArrayOf(1515606694167611448L, 28756L),
        "save" to longArrayOf(3355264897956576256L, 130234L),
        "save-as" to longArrayOf(2346452530881920000L, 130178L),
        "search" to longArrayOf(1153909008059873280L, 131200L),
        "select" to longArrayOf(397376563009031168L, 50L),
        "share" to longArrayOf(2346445776755904528L, 254L),
        "space" to longArrayOf(2347018777231097856L, 0L),
        "spark" to longArrayOf(570373804392448L, 0L),
        "star" to longArrayOf(4291798262836129808L, 130L),
        "straighten" to longArrayOf(4581647521079099392L, 0L),
        "sun" to longArrayOf(288253809497539600L, 8322L),
        "swap" to longArrayOf(1229588200135065600L, 0L),
        "swap-v" to longArrayOf(288794427778932736L, 8248L),
        "text" to longArrayOf(288794427768502272L, 56L),
        "trace" to longArrayOf(2348428911631202304L, 124L),
        "trash" to longArrayOf(1949362387475263488L, 124L),
        "undo" to longArrayOf(3458918868235321344L, 112L),
        "unlock" to longArrayOf(4296381131069091840L, 254L),
        "upload" to longArrayOf(2342435857859878912L, 254L),
        "wrap" to longArrayOf(81003512430984192L, 0L),
        "zoom-in" to longArrayOf(1153909561575880704L, 131200L),
        "zoom-out" to longArrayOf(1153909011817969664L, 131200L),
    )

    private val zero = LongArray(2)

    val names: Set<String> get() = masks.keys

    fun has(name: String): Boolean = masks.containsKey(name)

    fun bits(name: String): LongArray = masks[name] ?: zero
}

/** Draws one dotted icon in a square Canvas. [modifier] sets the size. */
@Composable
fun DottedIcon(
    name: String,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val color = if (tint == Color.Unspecified) MaterialTheme.colorScheme.onSurface else tint
    val bits = DottedIcons.bits(name)
    Canvas(
        modifier = modifier.then(
            if (contentDescription != null) {
                Modifier.clearAndSetSemantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        )
    ) {
        val k = size.minDimension / 24f
        val r = DottedIcons.DOT_R * k
        val low = bits.getOrElse(0) { 0L }
        val high = bits.getOrElse(1) { 0L }
        for (row in 0 until DottedIcons.GRID) {
            for (col in 0 until DottedIcons.GRID) {
                val idx = row * DottedIcons.GRID + col
                val word = if (idx < 63) low else high
                val bit = if (idx < 63) idx else idx - 63
                if (((word ushr bit) and 1L) != 0L) {
                    drawCircle(
                        color = color,
                        radius = r,
                        center = Offset(
                            (DottedIcons.ORIGIN + col * DottedIcons.PITCH) * k,
                            (DottedIcons.ORIGIN + row * DottedIcons.PITCH) * k
                        )
                    )
                }
            }
        }
    }
}

/**
 * Flat icon button for the dotted brand: a hairline circle, no shadow, and a
 * [size] x [size] tap target (48 dp default, never below 44 dp).
 */
@Composable
fun DottedIconButton(
    name: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    tag: String? = null,
    size: Dp = 48.dp,
    circle: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    background: Color = Color.Transparent,
    border: Color = MaterialTheme.colorScheme.outline,
    active: Boolean = false,
    activeTint: Color = MaterialTheme.colorScheme.primary
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .then(if (tag != null) Modifier.testTag(tag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(circle)
                .clip(shape)
                .background(if (active) activeTint.copy(alpha = 0.16f) else background)
                .border(1.dp, if (active) activeTint else border, shape),
            contentAlignment = Alignment.Center
        ) {
            DottedIcon(
                name = name,
                modifier = Modifier.size(iconSize),
                tint = if (active) activeTint else tint
            )
        }
    }
}
