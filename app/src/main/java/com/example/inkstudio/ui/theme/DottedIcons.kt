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
 * Pulse Dot Icons standard (v1.0.0): 48-unit box, 11 x 11 lattice, pitch 4,
 * origin 4, one uniform dot radius 1.62. Round dots only.
 * Generated from mockups/dotted/icons.py by mockups/dotted/gen_kotlin.py.
 */
object DottedIcons {
    const val BOX = 48f
    const val GRID = 11
    const val PITCH = 4f
    const val ORIGIN = 4f
    const val DOT_R = 1.62f

    /** Two 64-bit words per icon: dots 0..62 in word 0, dots 63..120 in word 1. */
    private val masks: Map<String, LongArray> = mapOf(
        "align-bottom" to longArrayOf(-3023391615939969024L, 34309375328L),
        "align-center-x" to longArrayOf(-143550106778402816L, 2200098832641L),
        "align-center-y" to longArrayOf(-64524461784694784L, 1080757603L),
        "align-left" to longArrayOf(-72020226757095424L, 137508126739L),
        "align-right" to longArrayOf(-58538063519285248L, 52802344458243L),
        "align-top" to longArrayOf(-3023391615401070592L, 1074464096L),
        "arrow-down" to longArrayOf(1153484729572458496L, 2202783190368L),
        "arrow-left" to longArrayOf(-71283400345911296L, 537133155L),
        "arrow-right" to longArrayOf(-64738694619201536L, 2148535299L),
        "arrow-up" to longArrayOf(1160451922776358912L, 2200097521920L),
        "arrow-up-right" to longArrayOf(1163058453939159040L, 137841803392L),
        "back" to longArrayOf(-35993509517295616L, 1099914477591L),
        "blob" to longArrayOf(1168931081437741056L, 5500243811440L),
        "bolt" to longArrayOf(-1136024755907330048L, 412518646208L),
        "bookmark" to longArrayOf(81104395048063998L, 7730890772498L),
        "brush" to longArrayOf(577024252550053888L, 412787081664L),
        "bucket" to longArrayOf(220783137951612928L, 6605397760051L),
        "card" to longArrayOf(4118299986008989696L, 34926749585426L),
        "check" to longArrayOf(-2302463108322426880L, 268796168L),
        "checkbox" to longArrayOf(-4530581623379337216L, 34927287112242L),
        "checkbox-empty" to longArrayOf(81104395048050688L, 34926749585426L),
        "chevron" to longArrayOf(-2304153746935881728L, 825439814400L),
        "chevron-down" to longArrayOf(2883718953241149440L, 256L),
        "chevron-up" to longArrayOf(2883711411278577664L, 7280L),
        "close" to longArrayOf(1154332282766495744L, 35335105086080L),
        "cloud" to longArrayOf(-139750195163299840L, 17062404081L),
        "code" to longArrayOf(79024787241828352L, 2685668450L),
        "copy" to longArrayOf(-4239958848975937536L, 34102319191122L),
        "crop" to longArrayOf(-4321060923096678400L, 8800404636736L),
        "curvature-pen" to longArrayOf(576743059966918656L, 100696160L),
        "diamond" to longArrayOf(-63119800984862720L, 2202783191011L),
        "direct-select" to longArrayOf(-286118832689364992L, 4400465970112L),
        "distribute-h" to longArrayOf(2964815531448733696L, 35339066446482L),
        "distribute-v" to longArrayOf(1970324839067648L, 70231305225088L),
        "download" to longArrayOf(-285274613884059648L, 34943799493504L),
        "ellipse" to longArrayOf(81103380940029952L, 7709875441682L),
        "expand" to longArrayOf(2883714540171695105L, 70454717123680L),
        "eye" to longArrayOf(4121463331384983552L, 8323733810L),
        "eye-off" to longArrayOf(4121744806378471424L, 16913668914L),
        "fit" to longArrayOf(-1436783639163805696L, 27230170023872L),
        "focus" to longArrayOf(4035792633460449280L, 27230168187136L),
        "folder" to longArrayOf(234160777295097856L, 34943803562035L),
        "folder-open" to longArrayOf(229795784852750336L, 34935477999667L),
        "frame" to longArrayOf(81104395048050688L, 34926749585426L),
        "gear" to longArrayOf(-4309268519196008448L, 27247220332848L),
        "gradient" to longArrayOf(-1135179815060506625L, 35214451547651L),
        "grid" to longArrayOf(-57871364311228416L, 34943800023347L),
        "grip" to longArrayOf(-1207562830306414592L, 68065500864243L),
        "group" to longArrayOf(1242466023773433856L, 68187983450610L),
        "heart" to longArrayOf(-36028797021064194L, 2202783191011L),
        "image" to longArrayOf(82511769931603968L, 34930509517458L),
        "lasso" to longArrayOf(-4174764250783825920L, 275012323265L),
        "layers" to longArrayOf(4183142601429860352L, 7712559402721L),
        "line" to longArrayOf(-72057594037927936L, 3L),
        "link" to longArrayOf(-62482769621614592L, 4261748965651L),
        "lock" to longArrayOf(-65087685089067008L, 70264540340211L),
        "logout" to longArrayOf(-787953926988079104L, 824969431123L),
        "magic-wand" to longArrayOf(1154049607362707456L, 137573302400L),
        "minus" to longArrayOf(-72057594037927936L, 3L),
        "moon" to longArrayOf(2234876663538237440L, 17076659913200L),
        "more" to longArrayOf(1224979098644774912L, 2L),
        "motion" to longArrayOf(-286118832555147264L, 551635780544L),
        "move" to longArrayOf(-2908726949943476192L, 4511297283035415L),
        "nav" to longArrayOf(-559001053382049792L, 482043463617L),
        "paste" to longArrayOf(90045588750458880L, 34943795237138L),
        "path" to longArrayOf(-128348189185015808L, 137506095217L),
        "pause" to longArrayOf(-1207554326271168512L, 68065517084403L),
        "pen" to longArrayOf(2889836620419981820L, 2200098308736L),
        "pencil" to longArrayOf(-279496126631247872L, 550360679392L),
        "picker" to longArrayOf(4341192689983881216L, 275348130753L),
        "pin" to longArrayOf(-286259088772071424L, 2200097521920L),
        "play" to longArrayOf(-286119107567271936L, 550561514432L),
        "plus" to longArrayOf(-71494369072316416L, 2200097521923L),
        "polygon" to longArrayOf(81107798323093504L, 34940043628562L),
        "redo" to longArrayOf(229761752622432256L, 7700742211633L),
        "refresh" to longArrayOf(216278369824768096L, 7704907159603L),
        "repeat" to longArrayOf(1101642596352L, 566801596416L),
        "review" to longArrayOf(-4321061936171597712L, 15779646765401152L),
        "save" to longArrayOf(83075681957712380L, 34930509517714L),
        "save-as" to longArrayOf(79979044628467836L, 34926749585426L),
        "search" to longArrayOf(1081444736314705950L, 35192965170688L),
        "select" to longArrayOf(-141933516437839872L, 6600426193376L),
        "share" to longArrayOf(563224965709856L, 70248560627728L),
        "space" to longArrayOf(1234588849607278592L, 17255403794L),
        "spark" to longArrayOf(-2907318887529775104L, 2202783191959L),
        "star" to longArrayOf(-126118381756383200L, 35355046154209L),
        "straighten" to longArrayOf(82516135748042752L, 34309378706L),
        "sun" to longArrayOf(1277021150782754848L, 4541137515650166L),
        "swap" to longArrayOf(-26983010117091328L, 13294047255L),
        "swap-v" to longArrayOf(1153484729908166688L, 2202781876480L),
        "text" to longArrayOf(1153484731569922048L, 7700340015360L),
        "trace" to longArrayOf(-344413165479534592L, 70248698845106L),
        "trash" to longArrayOf(-1288654028925599744L, 34925473894113L),
        "undo" to longArrayOf(148727759638634496L, 7713228593187L),
        "unlock" to longArrayOf(-65087685089067008L, 70264540340211L),
        "upload" to longArrayOf(1153484730478592000L, 17062402096L),
        "wrap" to longArrayOf(-144106409160609792L, 142542848L),
        "zoom-in" to longArrayOf(1081585731534669854L, 35192965170688L),
        "zoom-out" to longArrayOf(1081444994012743710L, 35192965170688L),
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
        val k = size.minDimension / DottedIcons.BOX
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
    iconSize: Dp = 22.dp,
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
