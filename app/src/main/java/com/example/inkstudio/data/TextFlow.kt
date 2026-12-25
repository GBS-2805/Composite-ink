package com.example.inkstudio.data

import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import com.example.inkstudio.model.TextStory
import kotlin.math.floor
import kotlin.math.max

/**
 * Phase G2: text frames and story flow.
 *
 * A frame is a TEXT node with a [SceneNode.storyId]. The story text lives in [TextStory],
 * separate from the frame box. A frame links to the next frame with [SceneNode.nextFrameId]
 * (on the same page or another page). [TextFlow.flow] lays the story out through the linked
 * frames: each frame holds as many wrapped lines as fit in its box, the rest flows into the
 * next frame, and text that fits in no frame is overset.
 */
data class FlowFrame(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val nextFrameId: String? = null,
    val fontSize: Float = 20f,
    val lineHeightMultiplier: Float = 1.25f,
    val letterSpacingEm: Float = 0f,
    val monospace: Boolean = false,
    val textAlign: String = "left",
    /** Phase G3: paragraph space before / after the text inside the frame, in px. */
    val spaceBefore: Float = 0f,
    val spaceAfter: Float = 0f
) {
    val lineHeight: Float get() = max(1f, fontSize * lineHeightMultiplier)
    /** Space the frame keeps free for the paragraph spacing before and after the text. */
    val inset: Float get() = spaceBefore.coerceAtLeast(0f) + spaceAfter.coerceAtLeast(0f)
    val capacity: Int get() = floor((height - inset).coerceAtLeast(0f) / lineHeight).toInt().coerceAtLeast(1)

    /** Everything that changes the layout inside this frame. */
    val signature: String
        get() = "$id|$x|$y|$width|$height|${nextFrameId ?: ""}|$fontSize|$lineHeightMultiplier|$letterSpacingEm|$monospace|$spaceBefore|$spaceAfter"
}

/** The lines one frame shows, in top to bottom order. */
data class FrameSlice(
    val frameId: String,
    val lines: List<String>,
    val lineHeight: Float,
    val fontSize: Float,
    val textAlign: String = "left",
    /** Phase G3: where the first line starts inside the box (paragraph space before). */
    val topInset: Float = 0f
)

/** The complete layout of one story through its frame chain. */
data class StoryFlow(
    val storyId: String,
    /** Frame ids in flow order (the chain that holds the story). */
    val order: List<String>,
    val slices: Map<String, FrameSlice>,
    /** Lines that fit in no frame. Empty when the story is placed. */
    val oversetLines: List<String>,
    val isOverset: Boolean,
    /** The last frame that holds the story, when text is overset: the red plus sits here. */
    val oversetFrameId: String?,
    /** Frames that hold as many lines as their box allows. */
    val fullFrameIds: Set<String>,
    val placedLines: Int
)

object TextFlow {
    /** How close (world units, edge to edge) a new frame must be to a full frame for the link chip. */
    const val LINK_GAP = 64f

    fun isMonospace(fontFamily: String): Boolean =
        fontFamily.lowercase().contains("mono")

    /** Width of one character in em units, from a small class table (no font files needed). */
    fun charEm(c: Char, monospace: Boolean): Float {
        if (monospace) return 0.6f
        return when (c) {
            ' ' -> 0.28f
            'i', 'l', 'j', 'I', '!', '|', '.', ',', ':', ';', '\'', '`', '’', '“', '”' -> 0.30f
            't', 'f', 'r', '(', ')', '[', ']', '-', '/', '"' -> 0.38f
            'm', 'w', 'M', 'W', '@', '%', '—' -> 0.85f
            in '0'..'9' -> 0.58f
            in 'A'..'Z' -> 0.68f
            else -> 0.56f
        }
    }

    /** Estimated width of a line in frame units for the given wrap settings. */
    fun lineWidth(text: String, frame: FlowFrame): Float {
        if (text.isEmpty()) return 0f
        var em = 0f
        for (c in text) em += charEm(c, frame.monospace)
        val tracking = frame.letterSpacingEm * frame.fontSize * (text.length - 1).coerceAtLeast(0)
        return em * frame.fontSize + tracking
    }

    /** A frame node as a [FlowFrame], or null when the node is not a story frame. */
    fun frameOf(node: SceneNode): FlowFrame? {
        if (node.storyId.isNullOrBlank()) return null
        if (node.type != NodeType.TEXT) return null
        return FlowFrame(
            id = node.id,
            x = node.x,
            y = node.y,
            width = node.width,
            height = node.height,
            nextFrameId = node.nextFrameId?.takeIf { it.isNotBlank() },
            fontSize = node.fontSize,
            lineHeightMultiplier = node.lineHeightMultiplier,
            letterSpacingEm = node.letterSpacingEm,
            monospace = isMonospace(node.fontFamily),
            textAlign = node.textAlign,
            spaceBefore = node.spaceBefore.coerceAtLeast(0f),
            spaceAfter = node.spaceAfter.coerceAtLeast(0f)
        )
    }

    /** All story frames in the node list, in node order. */
    fun framesOf(nodes: List<SceneNode>): List<FlowFrame> =
        nodes.mapNotNull { frameOf(it) }

    /**
     * Builds one line at a time from a text cursor. The same cursor moves between frames,
     * so a paragraph can be broken in the middle of a word when a frame edge lands there.
     */
    private class LineCursor(val text: String, val frame: FlowFrame) {
        var pos: Int = 0

        fun next(): String? {
            if (pos >= text.length) return null
            val nl = text.indexOf('\n', pos)
            val paraEnd = if (nl < 0) text.length else nl
            // A blank paragraph line.
            if (pos == paraEnd) {
                pos = paraEnd + 1
                return ""
            }
            val maxW = frame.width.coerceAtLeast(frame.fontSize)
            val start = pos
            var lineEnd = -1
            var i = start
            while (i < paraEnd) {
                var wEnd = i
                while (wEnd < paraEnd && text[wEnd] != ' ') wEnd++
                if (lineWidth(text.substring(start, wEnd), frame) <= maxW) {
                    lineEnd = wEnd
                    i = wEnd
                    while (i < paraEnd && text[i] == ' ') i++
                } else {
                    break
                }
            }
            val nextPos: Int
            if (lineEnd < 0) {
                // The first word is wider than the frame: break it by characters (at least one).
                var k = start + 1
                while (k < paraEnd && lineWidth(text.substring(start, k + 1), frame) <= maxW) k++
                lineEnd = k
                nextPos = k
            } else {
                nextPos = lineEnd
                var j = lineEnd
                while (j < paraEnd && text[j] == ' ') j++
                // nextPos skips the spaces between words when the line broke at a word boundary.
                pos = if (j >= paraEnd) paraEnd + 1 else j
                return text.substring(start, lineEnd).trimEnd()
            }
            val line = text.substring(start, lineEnd).trimEnd()
            pos = if (nextPos >= paraEnd) paraEnd + 1 else nextPos
            return line
        }
    }

    /** Frame order for flow: start at a frame with no incoming link, follow the links. */
    fun chainFor(frames: List<FlowFrame>): List<FlowFrame> {
        if (frames.isEmpty()) return emptyList()
        val byId = frames.associateBy { it.id }
        val ids = byId.keys
        val incoming = frames.mapNotNull { it.nextFrameId }.filter { it in ids }.toSet()
        val readingOrder = compareBy<FlowFrame>({ floor(it.y / 8f).toInt() }, { it.x }, { it.id })
        val start = frames.filter { it.id !in incoming }.minWithOrNull(readingOrder) ?: frames.minWith(readingOrder)
        val chain = mutableListOf<FlowFrame>()
        val seen = mutableSetOf<String>()
        var cur: FlowFrame? = start
        while (cur != null && seen.add(cur.id)) {
            chain += cur
            val nextId = cur.nextFrameId ?: break
            cur = byId[nextId]
        }
        return chain
    }

    /** Lays a story through its linked frames. Pure: same input, same output. */
    fun flow(story: TextStory, frames: List<FlowFrame>): StoryFlow {
        val chain = chainFor(frames)
        val order = chain.map { it.id }
        if (chain.isEmpty()) {
            return StoryFlow(story.id, emptyList(), emptyMap(), emptyList(), false, null, emptySet(), 0)
        }
        val text = story.text.replace("\r\n", "\n").replace("\r", "\n")
        val slices = LinkedHashMap<String, FrameSlice>()
        val full = LinkedHashSet<String>()
        var cursorPos = 0
        var placed = 0
        for (frame in chain) {
            val cap = frame.capacity
            val lines = ArrayList<String>(cap)
            val cursor = LineCursor(text, frame)
            cursor.pos = cursorPos
            while (lines.size < cap) {
                val line = cursor.next() ?: break
                lines += line
            }
            cursorPos = cursor.pos
            placed += lines.size
            slices[frame.id] = FrameSlice(frame.id, lines, frame.lineHeight, frame.fontSize, frame.textAlign, frame.spaceBefore.coerceAtLeast(0f))
            if (lines.size >= cap) full += frame.id
        }
        // Frames of the story that the chain does not reach show an empty box.
        for (f in frames) {
            if (f.id !in slices) slices[f.id] = FrameSlice(f.id, emptyList(), f.lineHeight, f.fontSize, f.textAlign, f.spaceBefore.coerceAtLeast(0f))
        }
        val rest = if (cursorPos < text.length) text.substring(cursorPos) else ""
        val overset: List<String> = if (rest.isEmpty()) {
            emptyList()
        } else {
            // Show what did not fit, wrapped by the last frame's settings.
            val last = chain.last()
            val c = LineCursor(text, last)
            c.pos = cursorPos
            val out = mutableListOf<String>()
            while (true) out += (c.next() ?: break)
            out
        }
        val isOverset = rest.isNotEmpty()
        return StoryFlow(
            storyId = story.id,
            order = order,
            slices = slices,
            oversetLines = overset,
            isOverset = isOverset,
            oversetFrameId = if (isOverset) order.lastOrNull() else null,
            fullFrameIds = full,
            placedLines = placed
        )
    }

    /** Flows for every story that has at least one frame. */
    fun flowsOf(stories: List<TextStory>, nodes: List<SceneNode>): Map<String, StoryFlow> {
        val out = LinkedHashMap<String, StoryFlow>()
        for (story in stories) {
            val storyFrames = nodes.mapNotNull { n -> frameOf(n)?.takeIf { n.storyId == story.id } }
            if (storyFrames.isEmpty()) continue
            out[story.id] = flow(story, storyFrames)
        }
        return out
    }

    /** Edge-to-edge gap between two boxes: 0 when they overlap or touch on that axis. */
    fun boxGap(a: FlowFrame, b: FlowFrame): Float {
        val dx = max(0f, max(a.x - (b.x + b.width), b.x - (a.x + a.width)))
        val dy = max(0f, max(a.y - (b.y + b.height), b.y - (a.y + a.height)))
        return max(dx, dy)
    }

    /**
     * The full frame next to a newly drawn frame that the "Link to this frame" chip offers,
     * or null. A full frame that already links to another frame is not offered.
     */
    fun linkCandidate(
        newFrame: FlowFrame,
        allNodes: List<SceneNode>,
        stories: List<TextStory>
    ): String? {
        val flows = flowsOf(stories, allNodes)
        val best = allNodes
            .mapNotNull { frameOf(it) }
            .filter { it.id != newFrame.id }
            .filter { it.nextFrameId == null }
            .filter { f -> flows.values.any { f.id in it.fullFrameIds } }
            .filter { boxGap(newFrame, it) <= LINK_GAP }
            .minWithOrNull(compareBy<FlowFrame>({ boxGap(newFrame, it) }, { it.id }))
        return best?.id
    }
}

/**
 * Cache for story flow. A story is laid out again only when its text, a box in its chain
 * (position, size, link) or a wrap setting changes. [recomputations] counts the real layouts.
 */
class TextFlowCache {
    private val entries = HashMap<String, Pair<String, StoryFlow>>()

    var recomputations: Int = 0
        private set

    fun flows(stories: List<TextStory>, nodes: List<SceneNode>): Map<String, StoryFlow> {
        val out = HashMap<String, StoryFlow>()
        val alive = HashSet<String>()
        for (story in stories) {
            val storyFrames = nodes.mapNotNull { n -> TextFlow.frameOf(n)?.takeIf { n.storyId == story.id } }
            if (storyFrames.isEmpty()) continue
            alive += story.id
            val key = story.text + "\u0001" + storyFrames.map { it.signature }.sorted().joinToString("\u0002")
            val hit = entries[story.id]
            if (hit != null && hit.first == key) {
                out[story.id] = hit.second
            } else {
                val computed = TextFlow.flow(story, storyFrames)
                entries[story.id] = key to computed
                recomputations++
                out[story.id] = computed
            }
        }
        entries.keys.retainAll(alive)
        return out
    }

    fun clear() {
        entries.clear()
    }
}
