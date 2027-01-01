package com.example.inkstudio.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonElement

enum class StudioDestination {
    CANVAS,
    BENCH,
    CATALOGUE,
    /** New Explore page: CC0 image library, Saved assets and the Trace sheet. */
    EXPLORE
}

enum class ToolId(val label: String) {
    SELECT("Select"),
    DIRECT_SELECT("Direct Select"),
    PEN("Pen"),
    CURVATURE_PEN("Curvature Pen"),
    RECT("Rectangle"),
    ELLIPSE("Ellipse"),
    LINE("Line"),
    POLYGON("Polygon"),
    STAR("Star"),
    TEXT("Text"),
    CARD("Card"),
    BLOB("Blob"),
    EYEDROPPER("Eyedropper"),
    HAND("Hand"),
    // Phase H1
    LASSO("Lasso"),
    PENCIL("Pencil"),
    BRUSH("Brush"),
    MAGIC_WAND("Magic Wand"),
    BUCKET("Paint Bucket"),
    // Phase H2
    CROP("Crop")
}

/** Phase H2 item 16: non-destructive crop of an image node. Values are normalised source coordinates (0..1) plus a straighten angle in degrees. */
@Serializable
data class ImageCrop(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val angle: Float = 0f
) {
    val isIdentity: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f && kotlin.math.abs(angle) < 0.01f
}

/** Phase H2 item 16: non-destructive photo adjustments for an image node. Each value is -100..100; 0 is neutral. */
@Serializable
data class PhotoAdjust(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val exposure: Float = 0f
) {
    val isNeutral: Boolean
        get() = brightness == 0f && contrast == 0f && saturation == 0f && temperature == 0f && exposure == 0f

    fun with(field: String, value: Float): PhotoAdjust = when (field) {
        "brightness" -> copy(brightness = value)
        "contrast" -> copy(contrast = value)
        "saturation" -> copy(saturation = value)
        "temperature" -> copy(temperature = value)
        "exposure" -> copy(exposure = value)
        else -> this
    }
}

/** Phase H2 item 17: layer effects stored on a node. Blur radius and grain size are world px. */
@Serializable
data class LayerFx(
    val blur: Float = 0f,
    val grain: Float = 0f,
    val grainSize: Float = 1f,
    val texture: String? = null,
    val textureBlend: BlendModeType = BlendModeType.OVERLAY,
    val textureAmount: Float = 50f
) {
    val isActive: Boolean
        get() = blur > 0.5f || grain > 0f || (texture != null && textureAmount > 0f)
}

enum class NodeType {
    RECT,
    ELLIPSE,
    LINE,
    POLYGON,
    STAR,
    PATH,
    TEXT,
    CARD,
    BLOB,
    IMAGE,
    COMPONENT
}

enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    DIFFERENCE("Difference")
}

enum class GridMode(val label: String) {
    DOTS("Dots"),
    LINES("Lines"),
    ISOMETRIC("Isometric"),
    NONE("None")
}

enum class EasingType(val id: String, val label: String) {
    EXPO_OUT("expo-out", "Expo Out"),
    QUINT_OUT("quint-out", "Quint Out"),
    SPRING("spring", "Spring"),
    OVERSHOOT("overshoot", "Overshoot"),
    ELASTIC("elastic", "Elastic")
}

enum class MotionAtomType(val id: String, val title: String, val description: String) {
    METABALL_GOO("metaball-goo", "Metaball Goo", "Liquid threshold fusion contour"),
    THERMAL_HEAT("thermal-heat", "Thermal Heat-Word", "Incandescent thermal bloom glow"),
    ASCII_MATRIX("ascii-matrix", "ASCII Effect", "Glyph rasterization matrix overlay")
}

enum class BooleanOp(val label: String) {
    UNION("Union"),
    SUBTRACT("Subtract"),
    INTERSECT("Intersect"),
    EXCLUDE("Exclude"),
    /** Phase H3: removes the overlap; the non-overlapping parts stay as separate paths. */
    TRIM("Trim"),
    /** Phase H3: cuts the shapes into every separate piece they make together. */
    DIVIDE("Divide")
}

enum class LeftWheelAsset(val tab: SheetTab, val label: String) {
    SHAPES(SheetTab.SHAPES, "Shapes"),
    KITS(SheetTab.KITS, "Kits"),
    BLOCKS(SheetTab.BLOCKS, "Blocks"),
    IMAGES(SheetTab.IMAGES, "Images"),
    ICONS(SheetTab.ICONS, "Icons"),
    FIGMA(SheetTab.FIGMA, "Plug-ins")
}

enum class SheetTab {
    IMPORT,
    INSPECTOR,
    COLORS,
    SHAPES,
    STYLES,
    KITS,
    BLOCKS,
    IMAGES,
    DRIVE,
    ASSETS,
    EXPORT,
    ICONS,
    FIGMA,
    MOTION,
    TIMELINE,
    VECTOR,
    BLOCK_DETAIL,
    FRAME,
    LAYERS,
    SHARE,
    STATES,
    SETTINGS
}

enum class AnchorMode {
    CORNER,
    SMOOTH,
    SYMMETRIC
}

enum class AlignMode(val label: String) {
    LEFT("Left"),
    CENTER_X("Center X"),
    RIGHT("Right"),
    TOP("Top"),
    CENTER_Y("Center Y"),
    BOTTOM("Bottom")
}

@Serializable
data class NodeConstraints(
    val h: String = "fixed",
    val v: String = "fixed",
    val left: Float = 0f,
    val right: Float = 0f,
    val top: Float = 0f,
    val bottom: Float = 0f
)

@Serializable
data class PathAnchor(
    val id: String,
    val x: Float,
    val y: Float,
    val inX: Float,
    val inY: Float,
    val outX: Float,
    val outY: Float,
    val mode: AnchorMode = AnchorMode.CORNER
)

@Serializable
data class GradientStop(
    val offset: Float,
    val colorHex: String
)

@Serializable
data class LinearGradientFill(
    val angle: Float = 45f,
    val stops: List<GradientStop>
)

/** Radial gradient with the centre and radius in node-local fractions (0..1 of width/height). */
@Serializable
data class RadialGradientFill(
    val stops: List<GradientStop>,
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
    val radius: Float = 0.5f
)

/** Clip mask for one layer. Anchors are in the masked layer's local box (same space as [SceneNode.anchors]). */
@Serializable
data class NodeClip(
    val id: String = "",
    val anchors: List<PathAnchor>,
    val extraContours: List<List<PathAnchor>> = emptyList(),
    val evenOdd: Boolean = true
)

@Serializable
enum class PrototypeTransition(val label: String) {
    INSTANT("Instant"),
    FADE("Fade"),
    SLIDE("Slide")
}

@Serializable
enum class PrototypeTrigger(val label: String) {
    TAP("Tap"),
    SWIPE_LEFT("Swipe L"),
    SWIPE_RIGHT("Swipe R"),
    AUTO_DELAY("Auto")
}

@Serializable
enum class PlaybackLoopMode(val label: String) {
    LOOP("Loop"),
    BOOMERANG("Bounce"),
    ONCE("Once");

    fun next(): PlaybackLoopMode = when (this) {
        LOOP -> BOOMERANG
        BOOMERANG -> ONCE
        ONCE -> LOOP
    }
}

@Serializable
data class FillValue(
    val solidHex: String = "#EB631B",
    val gradient: LinearGradientFill? = null,
    val radial: RadialGradientFill? = null
) {
    val isGradient: Boolean get() = gradient != null || radial != null
}

@Serializable
data class SavedComponent(
    val id: String,
    val name: String,
    val node: SceneNode,
    val createdAt: Long = 0L
)

data class CopiedLayerStyle(
    val fill: FillValue,
    val strokeHex: String,
    val strokeWidth: Float,
    val opacity: Float,
    val cornerRadius: Float,
    val shadowBlur: Float,
    val shadowColorHex: String,
    val blendMode: BlendModeType,
    val fontSize: Float? = null,
    val fontWeight: Int? = null,
    val fontFamily: String? = null,
    val textColorHex: String? = null,
    val strokeCap: String = "round",
    val strokeJoin: String = "round",
    val dashOn: Float = 0f,
    val dashOff: Float = 0f,
    val strokeAlign: String = "center"
)

enum class KeyframeProperty {
    X,
    Y,
    SCALE,
    ROTATION,
    OPACITY,
    MORPH
}

@Serializable
data class Keyframe(
    val id: String,
    val timeMs: Long,
    val value: Float,
    val easing: EasingType = EasingType.EXPO_OUT,
    val morphAnchors: List<PathAnchor>? = null
)

@Serializable
data class SceneNode(
    val id: String,
    val name: String,
    val type: NodeType,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotation: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val fill: FillValue = FillValue("#EB631B"),
    val strokeHex: String = "transparent",
    val strokeWidth: Float = 0f,
    val opacity: Float = 1f,
    val shadowBlur: Float = 0f,
    val shadowColorHex: String = "#000000",
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val visible: Boolean = true,
    val locked: Boolean = false,
    /** Layer colour tag used by named states and rule-based queries. */
    val colorTag: String = "",
    val cornerRadius: Float = 0f,
    /** Phase D: per-corner radii in px, order top-left, top-right, bottom-right, bottom-left. Null = all four use [cornerRadius]. */
    val cornerRadii: List<Float>? = null,
    /** Phase D: when true a corner drag or edit changes all four corners together. */
    val cornerLink: Boolean = true,
    /** Phase D: corner curve style: "round" (circular arc) or "smooth" (squircle-like). */
    val cornerMode: String = "round",
    val sides: Int = 6,
    val innerRadius: Float = 0.44f,
    val pointsCount: Int = 5,
    val anchors: List<PathAnchor>? = null,
    val anchorsModified: Boolean = false,
    val closed: Boolean = true,
    /** Extra closed contours in node-local space, drawn with [anchors]. Holds holes of a compound path. */
    val extraContours: List<List<PathAnchor>>? = null,
    /** Use the even-odd fill rule for [anchors] plus [extraContours]. */
    val evenOddFill: Boolean = false,
    /** Stroke end cap: "butt", "round" or "square". */
    val strokeCap: String = "round",
    /** Stroke corner join: "miter", "round" or "bevel". */
    val strokeJoin: String = "round",
    /** Dash length in local px. 0 means a solid stroke. */
    val dashOn: Float = 0f,
    /** Gap length in local px between dashes. */
    val dashOff: Float = 0f,
    /** Stroke position: "center", "inside" or "outside". */
    val strokeAlign: String = "center",
    /** Clip mask for this layer (null = no mask). */
    val clip: NodeClip? = null,
    val text: String? = null,
    val fontSize: Float = 20f,
    val fontWeight: Int = 600,
    val fontFamily: String = "Sans",
    val textColorHex: String? = null,
    val lineHeightMultiplier: Float = 1.25f,
    val letterSpacingEm: Float = 0f,
    val textAlign: String = "left",
    val textTransform: String = "none",
    val textItalic: Boolean = false,
    /** Phase G3: named paragraph style applied to this text frame (null = none). */
    val paragraphStyleId: String? = null,
    /** Phase G3: named character style applied to this text (null = none). */
    val characterStyleId: String? = null,
    /** Phase G3: paragraph space before the first line inside a frame, in px. */
    val spaceBefore: Float = 0f,
    /** Phase G3: paragraph space after the last line inside a frame, in px. */
    val spaceAfter: Float = 0f,
    /** Phase G4: how text frames behind this shape wrap around it: "none", "box" or "shape". */
    val wrapMode: String = "none",
    /** Phase G4: wrap offset in px (free space kept between the shape and the text). */
    val wrapOffset: Float = 0f,
    val imageUri: String? = null,
    /** Phase G6: linked asset source id; null = not a link (embedded copy or an old file). */
    val assetSourceId: String? = null,
    /** Phase G6: checksum of the source bytes at placement (see AssetLinks.checksum). */
    val assetChecksum: String? = null,
    /** Phase G6: modified time of the source file at placement. */
    val assetModifiedMs: Long = 0L,
    val cardEyebrow: String? = null,
    val cardTitle: String? = null,
    val cardSubtitle: String? = null,
    val cardAction: String? = null,
    val cardMeta: String? = null,
    val kitId: String? = null,
    val tokenBound: Boolean = false,
    val blockItemId: String? = null,
    val blockStyle: BlockStyle? = null,
    val effects: List<MotionAtomType> = emptyList(),
    val keyframes: Map<KeyframeProperty, List<Keyframe>> = emptyMap(),
    val staggerMs: Long = 0L,
    /** Id of the artboard that owns this node. Blank is treated as the active artboard. */
    val artboardId: String = "",
    /** Image paint: "fill" crops to fill the frame, "fit" shows the whole image. */
    val imageFit: String = "fill",
    /** Shared id for grouped layers. Null means the layer is not grouped. */
    val groupId: String? = null,
    /** Real HTML block (beUI or blocks.so) rendered by the in-app block renderer. */
    val htmlBlockId: String? = null,
    /** Web benchoBlock slug (for example "wake-slider") when this is a Bencho block. */
    val benchoBlock: String? = null,
    /** Per-block swatch overrides keyed by swatch key or color prop name (web blockProps). */
    val blockColors: Map<String, String> = emptyMap(),
    /** Legacy JS-bridge fields kept so old board JSON still loads. Not used by the editor. */
    val htmlTitle: String? = null,
    val htmlText: String? = null,
    val htmlPrimaryHex: String? = null,
    val htmlAccentHex: String? = null,
    /** Stable piece id map from the web blockAtoms.assignPieceIds. */
    val pieceIds: Map<String, String> = emptyMap(),
    /** Saved piece edits keyed by piece id (web atomEdits). */
    val atomEdits: Map<String, AtomEdit> = emptyMap(),
    /** Separate: the web atom rect this clone clips from its source block, plus the source block size. */
    val pieceClip: PieceClip? = null,
    /** Per-layer resize constraints (web Inspector CONSTRAINTS card). */
    val constraints: NodeConstraints? = null,
    /** Web SwapIconSheet: catalog icon id when this path was inserted or swapped as an icon. */
    val iconId: String? = null,
    /** Web variant group: nodes that share this id are variants of one block. */
    val variantGroupId: String? = null,
    /** Web iconOverrides: per-icon swap values (catalog id string or brand object). */
    val iconOverrides: Map<String, JsonElement> = emptyMap(),
    /** Phase G2: text story held by this frame (null for plain text layers). */
    val storyId: String? = null,
    /** Phase G2: next frame of the story chain (same page or another page). */
    val nextFrameId: String? = null,
    /** Phase G5: master object — repeats on every page unless turned off for a page. */
    val master: Boolean = false,
    /** Phase G5: page ids where this master object is turned off. */
    val masterOffPages: List<String> = emptyList(),
    /** Phase H2 item 16: non-destructive crop and straighten of an image node (null = whole image). */
    val crop: ImageCrop? = null,
    /** Phase H2 item 16: non-destructive photo adjustments of an image node (null = neutral). */
    val adjust: PhotoAdjust? = null,
    /** Phase H2 item 17: blur, grain and texture layer effects (null = none). */
    val fx: LayerFx? = null,
    /** Interactive prototype link target artboard id (null = not linked; "__back__" = navigate back). */
    val linkTargetArtboardId: String? = null,
    /** Transition style used by PrototypePreviewOverlay when following this link. */
    val linkTransition: PrototypeTransition = PrototypeTransition.SLIDE,
    /** Trigger that fires this prototype link (tap, swipe left/right, or auto-delay timer). */
    val linkTrigger: PrototypeTrigger = PrototypeTrigger.TAP,
    /** Delay in milliseconds before firing when linkTrigger is AUTO_DELAY. */
    val linkDelayMs: Long = 1200L,
    /** Raw properties from the imported source object (for SVG: tag and attributes). */
    val sourceProps: Map<String, String> = emptyMap(),
    /** Unknown fields kept from a newer project file for this object; written back on save. */
    @Transient val extraFields: Map<String, JsonElement> = emptyMap()
)

/** One WCAG contrast readout from the Tester overlay (web TesterOverlay readContrastPairs). */
data class ContrastPair(val name: String, val ratio: Float)

/** Web LKLayer pieceClip ({x,y,w,h} in 520px page coords) and the source block's world size. */
@Serializable
data class PieceClip(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val blockW: Float = 420f,
    val blockH: Float = 640f
)

/** Fingerprint that pins an edit to the element it was made on (web blockAtoms.ts). */
@Serializable
data class AtomFingerprint(
    val tag: String,
    val text: String,
    val kind: String? = null
)

@Serializable
data class PieceSpring(
    val stiffness: Int = 170,
    val damping: Int = 16,
    val mass: Float = 1f
)

@Serializable
data class PieceMotion(
    val preset: String,
    val durationMs: Int = 600,
    val delayMs: Int = 0,
    val loop: Boolean = true,
    val spring: PieceSpring? = null
)

/** One saved edit for an atom: CSS overrides and/or a text swap (web AtomEdit). */
@Serializable
data class AtomEdit(
    val css: Map<String, String>? = null,
    val text: String? = null,
    val icon: String? = null,
    val src: String? = null,
    val fp: AtomFingerprint? = null,
    val motion: PieceMotion? = null
)

/** One selectable element collected from the live block DOM (web BlockAtom). */
@Serializable
data class BlockAtom(
    val id: String,
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
    val kind: String = "box",
    val tag: String = "",
    val text: String = "",
    val bg: String = "",
    val bgAlpha: Float = 1f,
    val gradient: Boolean = false,
    val color: String = "",
    val radius: Float = 0f,
    val stroke: String = "",
    val strokeW: Float = 0f,
    val fontSize: Float = 0f,
    val fontWeight: String = "",
    val fontFamily: String = "",
    val lineHeight: Float? = null,
    val letterSpacing: Float? = null,
    val opacity: Float = 1f,
    val src: String? = null
)

/** The picked piece shown by the Inspector (web atomPick). */
data class AtomPick(
    val nodeId: String,
    val atomId: String,
    val atom: BlockAtom
)

@Serializable
data class Artboard(
    val id: String,
    val name: String,
    val x: Float = 0f,
    val y: Float = 0f,
    val width: Float = 390f,
    val height: Float = 700f,
    val backgroundHex: String = "transparent",
    val group: String = "",
    val tags: List<String> = emptyList(),
    val radius: Float = 16f,
    /** Device mockup frame id (see data/DeviceFrames.kt); empty for a plain board. */
    val device: String = "",
    /** Optional frame colour id (see DeviceFrames.FINISHES); empty uses the model's colour. */
    val deviceFinish: String = "",
    /** User-pinned draggable ruler guides stored in artboard-local coordinates. */
    val pinnedGuides: List<PinnedGuide> = emptyList(),
    /** Parametric layout grids (columns, modular, baseline) drawn over this artboard. */
    val layoutGrids: List<LayoutGrid> = emptyList(),
    /** Marks this board as the starting screen when launching interactive prototype preview. */
    val isPrototypeStart: Boolean = false,
    /**
     * Guides layer (lines, arcs, points) added in document version 2. Old boards
     * decode with an empty list. Guides are never part of an export, are never
     * picked as shapes, and are never counted by spacing.
     */
    val guides: List<com.example.inkstudio.engine.touch.EditorGuide> = emptyList(),
    /**
     * Logo grid builder settings (square grid, radial grid, construction circles,
     * snap to grid). Stored with the board, version 3. Guides only: never exported.
     */
    val logoGrid: com.example.inkstudio.engine.touch.LogoGridSettings =
        com.example.inkstudio.engine.touch.LogoGridSettings()
)

@Serializable
data class PinnedGuide(
    val id: String,
    val isVertical: Boolean,
    val position: Float
)

@Serializable
enum class LayoutGridType(val label: String, val shortLabel: String) {
    COLUMNS("Columns", "Cols"),
    MODULAR("Modular", "Modular"),
    BASELINE("Baseline", "Base")
}

/**
 * A parametric layout grid on an artboard, in the spirit of Illustrator layout grids.
 * Values are artboard pixels, or percent of the artboard width/height when [usePercent].
 * Column fields apply to COLUMNS and MODULAR. Row fields apply to MODULAR. Baseline fields apply to BASELINE.
 */
@Serializable
data class LayoutGrid(
    val id: String = "lg-1",
    val type: LayoutGridType = LayoutGridType.COLUMNS,
    val visible: Boolean = true,
    val columns: Int = 6,
    val gutter: Float = 24f,
    val rows: Int = 4,
    val rowGutter: Float = 24f,
    val marginTop: Float = 32f,
    val marginRight: Float = 32f,
    val marginBottom: Float = 32f,
    val marginLeft: Float = 32f,
    val baselineSpacing: Float = 24f,
    val baselineOffset: Float = 0f,
    val usePercent: Boolean = false,
    val colorHex: String = "#06B6D4",
    val opacity: Float = 0.7f
)

@Serializable
data class DesignTokens(
    val name: String,
    val primaryHex: String,
    val accentHex: String,
    val surfaceHex: String,
    val inkHex: String,
    val mutedHex: String,
    val radius: Float,
    val spacing: Float,
    val gridSize: Float = 8f,
    val displayFont: String = "Space Grotesk",
    val bodyFont: String = "Inter",
    val monoFont: String = "JetBrains Mono",
    val strokeWidth: Float = 1.5f,
    val paperBgHex: String = "#EFECE4"
)

@Serializable
data class CanvasViewport(
    val panX: Float = 0f,
    val panY: Float = 16f,
    val zoom: Float = 1f,
    val rotation: Float = 0f
)

data class SmartGuide(
    val id: String,
    val isVertical: Boolean,
    val position: Float,
    val start: Float,
    val end: Float,
    val label: String? = null,
    /** When set, the guide is an angled line from (position, start) to (x2, y2). */
    val x2: Float = Float.NaN,
    val y2: Float = Float.NaN
)

data class EditorSnapshot(
    val nodes: List<SceneNode>,
    val selectedIds: List<String>,
    val artboards: List<Artboard>,
    val activeArtboardId: String,
    val tokens: DesignTokens,
    val groups: List<LayerGroup> = emptyList(),
    val pages: List<Page> = emptyList(),
    val stories: List<TextStory> = emptyList(),
    val paragraphStyles: List<ParagraphStyle> = emptyList(),
    val characterStyles: List<CharacterStyle> = emptyList(),
    val groupStyles: List<GroupStyle> = emptyList(),
    val layerStates: List<LayerState> = emptyList()
)

/**
 * Phase G2: one text story. A frame (TEXT node with a storyId) holds the story in its box;
 * the story text is separate from the box. Stored once, in document order.
 */
@Serializable
data class TextStory(
    val id: String,
    val text: String = ""
)

/**
 * Phase G3: a named paragraph style for text frames. Applying it writes these settings into
 * the frame and records [id] on the frame; editing the style updates every frame that uses it.
 */
@Serializable
data class ParagraphStyle(
    val id: String,
    val name: String,
    val fontFamily: String = "Sans",
    val fontWeight: Int = 600,
    val fontSize: Float = 20f,
    val lineHeight: Float = 1.25f,
    val letterSpacingEm: Float = 0f,
    val align: String = "left",
    val colorHex: String? = null,
    val spaceBefore: Float = 0f,
    val spaceAfter: Float = 0f,
    /** Based-on parent; null = a root style. */
    val basedOnId: String? = null,
    /** Next Style in a chain; null = no next style. */
    val nextStyleId: String? = null,
    /** Fields that this style overrides from [basedOnId]. */
    val overrides: Set<String> = emptySet()
)

/** A named visibility and effect combination for layers. */
@Serializable
data class LayerState(
    val id: String,
    val name: String,
    val visibility: Map<String, Boolean> = emptyMap(),
    val effects: Map<String, LayerFx?> = emptyMap()
)

/** A layer query: match by name, type, lock state or colour tag. */
@Serializable
data class LayerQuery(
    val nameContains: String? = null,
    val nameRegex: String? = null,
    val types: Set<NodeType> = emptySet(),
    val locked: Boolean? = null,
    val tagColor: String? = null
)

enum class LayerQueryScope { DOCUMENT, SELECTION, ARTBOARD }

/** A named group style that applies paragraph and character styles together. */
@Serializable
data class GroupStyle(
    val id: String,
    val name: String,
    val basedOnId: String? = null,
    val paragraphStyleIds: List<String> = emptyList(),
    val characterStyleIds: List<String> = emptyList()
)

/** Phase G3: a named character style: font, weight, size, tracking, case and colour. */
@Serializable
data class CharacterStyle(
    val id: String,
    val name: String,
    val fontFamily: String = "Sans",
    val fontWeight: Int = 600,
    val fontSize: Float = 20f,
    val letterSpacingEm: Float = 0f,
    val textTransform: String = "none",
    val colorHex: String? = null,
    val basedOnId: String? = null,
    val overrides: Set<String> = emptySet()
)

/**
 * Phase G1: one document page. A page owns one artboard (same id, which holds the frame
 * geometry and its layers) and adds print margins and bleed. Stored in page order.
 */
@Serializable
data class Page(
    val id: String,
    val name: String = "Page",
    val width: Float = 390f,
    val height: Float = 700f,
    val marginTop: Float = 24f,
    val marginRight: Float = 24f,
    val marginBottom: Float = 24f,
    val marginLeft: Float = 24f,
    val bleed: Float = 0f
)

/** A layer row target: either one group or one scene node. */
data class LayerTarget(
    val groupId: String? = null,
    val nodeId: String? = null
)

/** Metadata for a layer group. Nodes point at the group with [SceneNode.groupId]. */
@Serializable
data class LayerGroup(
    val id: String,
    val name: String,
    val parentGroupId: String? = null,
    val collapsed: Boolean = false
)

data class MotionState(
    val isPlaying: Boolean = false,
    val currentTimeMs: Long = 0L,
    val durationMs: Long = 2400L,
    val bpm: Int = 120,
    val beatSnap: Boolean = false,
    val cutOnMotion: Boolean = false,
    val loop: Boolean = true,
    val loopMode: PlaybackLoopMode = PlaybackLoopMode.LOOP,
    /** Job 1: show fractional frames while playing instead of truncated integer frames. */
    val subframe: Boolean = false
)

@Serializable
data class InstalledPlugin(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val kind: String,
    val description: String = "",
    val manifestJson: String? = null,
    val codeJs: String? = null,
    val uiHtml: String? = null,
    val rawPayload: String? = null,
    val author: String? = null,
    val fetchedAt: Long = 0L
)

// -------- Studio & Catalogue Editable Blocks Models --------

@Serializable
enum class BrandId {
    beui,
    reactbits,
    blocksso,
    bencho;

    fun displayName(): String = when (this) {
        beui -> "beUI"
        reactbits -> "React Bits"
        blocksso -> "blocks.so"
        bencho -> "Bencho"
    }
}

@Serializable
data class BrandAtoms(
    val colour: List<String>,
    val type: String,
    val radius: String,
    val motion: String
)

@Serializable
data class BrandCounts(
    val atoms: Int,
    val blocks: Int
)

@Serializable
data class BrandInfo(
    val id: BrandId,
    val name: String,
    val url: String,
    val tagline: String,
    val read: String,
    val stack: List<String>,
    val licence: String,
    val install: String,
    val registry: String? = null,
    val atoms: BrandAtoms,
    val counts: BrandCounts
)

@Serializable
data class HtmlBlockRecord(
    val id: String,
    val brand: String,
    val slug: String,
    val name: String,
    val category: String,
    val description: String,
    val assetPath: String? = null,
    val previewAsset: String? = null,
    /** Curated fit class from block_catalogue.json: "layout", "compact" or null. */
    val fit: String? = null
) {
    val brandLabel: String get() = when (brand) {
        "blocksso" -> "blocks.so"
        "beui" -> "beUI"
        "reactbits" -> "reactbits"
        "bencho" -> "bencho"
        "motionlab" -> "motion lab"
        else -> brand
    }
    val pageFile: String get() = assetPath ?: "$brand/$slug.html"
}

/** Visible painted content box of a live block page, in 520-px page CSS coordinates. */
data class BlockContentBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

/** Latest text and colour values read back from a live block page by the JS bridge. */
data class BlockDomSnapshot(
    val title: String = "",
    val text: String = "",
    val primaryHex: String = "",
    val accentHex: String = "",
    val titleTag: String = "",
    val textTag: String = "",
    val primaryTag: String = "",
    val accentTag: String = "",
    val rootChildren: Int = 0,
    val bodyChars: Int = 0
)

@Serializable
data class CatalogueItem(
    val id: String,
    val brand: BrandId,
    val name: String,
    val kind: String,
    val category: String,
    val description: String,
    val install: String,
    val deps: List<String> = emptyList(),
    val source: String = "",
    val frame: Int? = null,
    val align: String = "center",
    val acceptsContent: Boolean = false,
    val preview: Boolean = true
)

enum class BlockFont(val id: String, val label: String) {
    SANS("sans", "Sans"),
    SERIF("serif", "Serif"),
    MONO("mono", "Mono")
}

enum class BlockShadow(val id: String, val label: String) {
    NONE("none", "None"),
    SOFT("soft", "Soft"),
    LIFT("lift", "Lifted")
}

enum class BlockIconName(val id: String, val label: String) {
    SPARKLES("sparkles", "Sparkles"),
    ZAP("zap", "Zap"),
    LAYERS("layers", "Layers"),
    ARROW("arrow", "Arrow"),
    PLAY("play", "Play"),
    HEART("heart", "Heart"),
    STAR("star", "Star"),
    POINTER("pointer", "Pointer")
}

@Serializable
data class BlockStyle(
    val title: String,
    val body: String,
    val bgHex: String,
    val surfaceHex: String,
    val inkHex: String,
    val accentHex: String,
    val font: BlockFont = BlockFont.SANS,
    val size: Int = 16,
    val weight: Int = 500,
    val tracking: Int = -2,
    val radius: Int = 16,
    val border: Int = 1,
    val shadow: BlockShadow = BlockShadow.SOFT,
    val icon: BlockIconName = BlockIconName.SPARKLES,
    val iconId: String = "",
    val showIcon: Boolean = true,
    val posterPreset: String = ""
)

@Serializable
data class StudioBlock(
    val id: String,
    val itemId: String,
    val style: BlockStyle
)
