package com.example.inkstudio.data

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.DesignTokens
import com.example.inkstudio.model.SceneNode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Native form of the web board link: the board JSON in the URL hash, encoded
 * with base64url and no padding. The payload names the same fields the web
 * link uses, so a web board link can be opened here and the native link keeps
 * the board data the web reader expects.
 */
object BoardLink {
    const val SCHEME = "motionlab://board#board="
    const val BOARD_FILE_FORMAT = "motion-lab-board"
    const val BOARD_FILE_VERSION = 1
    private const val MARKER = "board="

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    // Same key order and fields as web SharedLink: { artboards, artboard, nodes, tokens }.
    @Serializable
    private data class Payload(
        val artboards: List<Artboard>? = null,
        val artboard: Artboard? = null,
        val nodes: List<SceneNode>? = null,
        val tokens: DesignTokens? = null,
        val motion: MotionSnapshot? = null,
        val activeArtboardId: String? = null
    )

    /** Web boardFile.ts envelope: { format, version, savedAt, name, board }. */
    @Serializable
    private data class BoardFileEnvelope(
        val format: String,
        val version: Int = BOARD_FILE_VERSION,
        val savedAt: Long = 0L,
        val name: String = "Board",
        val board: Payload = Payload()
    )

    private fun payloadOf(snapshot: ProjectSnapshot): Payload {
        val active = snapshot.artboards.firstOrNull { it.id == snapshot.activeArtboardId }
            ?: snapshot.artboards.firstOrNull()
        return Payload(
            artboards = snapshot.artboards,
            artboard = active,
            nodes = snapshot.nodes,
            tokens = snapshot.tokens,
            motion = snapshot.motion,
            activeArtboardId = snapshot.activeArtboardId
        )
    }

    /** Web serializeBoardFile: one portable .motionlab.json text for the whole board. */
    fun encodeBoardFile(snapshot: ProjectSnapshot, name: String, savedAt: Long = System.currentTimeMillis()): String {
        val envelope = BoardFileEnvelope(
            format = BOARD_FILE_FORMAT,
            savedAt = savedAt,
            name = name.ifBlank { "Board" }.take(80),
            board = payloadOf(snapshot)
        )
        return json.encodeToString(BoardFileEnvelope.serializer(), envelope)
    }

    /** Web boardFileName: file-system-safe name ending in .motionlab.json. */
    fun boardFileName(name: String): String {
        val base = name.ifBlank { "board" }
            .replace(Regex("[^\\w\\-. ]+"), "")
            .replace(Regex("\\s+"), "-")
            .replace(Regex("^[-.]+|[-.]+$"), "")
            .take(60)
            .ifBlank { "board" }
        return "$base.motionlab.json"
    }

    /** Web parseBoardEnvelope: returns the board name and snapshot, or null for any other file. */
    fun decodeBoardFile(text: String): Pair<String, ProjectSnapshot>? {
        if (text.isBlank()) return null
        val env = runCatching { json.decodeFromString(BoardFileEnvelope.serializer(), text) }.getOrNull() ?: return null
        if (env.format != BOARD_FILE_FORMAT) return null
        if (env.version > BOARD_FILE_VERSION) return null
        val p = env.board
        val artboards = p.artboards?.takeIf { it.isNotEmpty() } ?: listOfNotNull(p.artboard)
        if (artboards.isEmpty() && p.nodes == null) return null
        val active = p.activeArtboardId
            ?.takeIf { id -> artboards.any { it.id == id } }
            ?: p.artboard?.id
            ?: artboards.firstOrNull()?.id
            ?: "ab-file"
        val snapshot = ProjectSnapshot(
            nodes = p.nodes.orEmpty().map { node ->
                if (node.artboardId.isBlank()) node.copy(artboardId = active) else node
            },
            artboards = artboards.ifEmpty {
                listOf(Artboard(id = "ab-file", name = env.name.ifBlank { "Board" }))
            },
            activeArtboardId = active,
            tokens = p.tokens ?: com.example.inkstudio.data.KitsRepository.STARTER_TOKENS,
            groups = emptyList(),
            motion = p.motion ?: MotionSnapshot()
        )
        return (env.name.ifBlank { "Board" }) to snapshot
    }

    fun encode(snapshot: ProjectSnapshot): String {
        val active = snapshot.artboards.firstOrNull { it.id == snapshot.activeArtboardId }
            ?: snapshot.artboards.first()
        val payload = Payload(
            artboards = snapshot.artboards,
            artboard = active,
            nodes = snapshot.nodes,
            tokens = snapshot.tokens
        )
        val encoded = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(json.encodeToString(Payload.serializer(), payload).toByteArray(StandardCharsets.UTF_8))
        return "$SCHEME$encoded"
    }

    fun decode(raw: String?): ProjectSnapshot? {
        if (raw.isNullOrBlank()) return null
        // A link comes from outside the app; reject huge payloads before base64/JSON decoding.
        if (raw.length > ImportLimits.MAX_BOARD_LINK_CHARS) return null
        val marker = Regex("[#&?]board=([^&]+)").find(raw) ?: return null
        val encoded = marker.groupValues[1]
        val payload = runCatching {
            val padded = encoded + "=".repeat((4 - encoded.length % 4) % 4)
            val text = String(Base64.getUrlDecoder().decode(padded), StandardCharsets.UTF_8)
            json.decodeFromString(Payload.serializer(), text)
        }.getOrNull() ?: return null

        // Same rule as the web reader: a JSON object without board data is not a board.
        val artboards = payload.artboards?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(payload.artboard)
        if (artboards.isEmpty() && payload.nodes == null) return null
        val active = payload.activeArtboardId
            ?.takeIf { id -> artboards.any { it.id == id } }
            ?: payload.artboard?.id
            ?: artboards.firstOrNull()?.id
            ?: "ab-link"
        return ProjectSnapshot(
            nodes = payload.nodes.orEmpty().map { node ->
                if (node.artboardId.isBlank()) node.copy(artboardId = active) else node
            },
            artboards = artboards.ifEmpty {
                listOf(Artboard(id = "ab-link", name = payload.artboard?.name ?: "Shared board"))
            },
            activeArtboardId = active,
            tokens = payload.tokens ?: com.example.inkstudio.data.KitsRepository.STARTER_TOKENS,
            groups = emptyList(),
            motion = payload.motion ?: MotionSnapshot()
        )
    }

}
