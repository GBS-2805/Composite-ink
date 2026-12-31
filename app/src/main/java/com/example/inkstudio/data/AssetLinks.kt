package com.example.inkstudio.data

import android.content.Context
import android.net.Uri
import com.example.inkstudio.model.NodeType
import com.example.inkstudio.model.SceneNode
import java.io.File
import java.util.zip.CRC32

/**
 * Phase G6: linked assets.
 *
 * A placed image or imported file keeps its source id ([SceneNode.assetSourceId]) with the
 * checksum and modified time of the source file at placement. The link status is:
 *  - "ok": the source can be read and its checksum (or modified time when no checksum was kept) matches;
 *  - "changed": the source can be read but differs from the recorded checksum / modified time;
 *  - "missing": the source cannot be read (file moved or deleted).
 * A node without a source id is not a link (embedded copy or an old file).
 */
object AssetLinks {
    const val OK = "ok"
    const val MISSING = "missing"
    const val CHANGED = "changed"

    /** What the source file looks like right now. */
    data class SourceState(val checksum: String?, val modifiedMs: Long)

    /** A link row for the Links section of one page. */
    data class PageLink(val nodeId: String, val fileName: String, val status: String, val sourceId: String)

    fun isLink(node: SceneNode): Boolean =
        node.type == NodeType.IMAGE && !node.assetSourceId.isNullOrBlank()

    /** CRC32 of the bytes as 8 hex digits, with the byte count: a cheap content checksum. */
    fun checksum(bytes: ByteArray): String {
        val crc = CRC32()
        crc.update(bytes)
        return "%08x:%d".format(crc.value, bytes.size)
    }

    /** Status of a link with the recorded checksum / modified time against the current source. */
    fun status(expectedChecksum: String?, expectedModifiedMs: Long, current: SourceState?): String {
        if (current == null) return MISSING
        if (!expectedChecksum.isNullOrBlank()) {
            return if (current.checksum == expectedChecksum) OK else CHANGED
        }
        if (expectedModifiedMs > 0L) {
            return if (current.modifiedMs == expectedModifiedMs) OK else CHANGED
        }
        return OK
    }

    /** Status of one node. A node that is not a link is always ok. */
    fun statusOf(node: SceneNode, probe: (SceneNode) -> SourceState?): String {
        if (!isLink(node)) return OK
        return status(node.assetChecksum, node.assetModifiedMs, probe(node))
    }

    /** File name shown in a link row: the last path part of the source. */
    fun fileName(node: SceneNode): String {
        val source = node.assetSourceId ?: node.imageUri ?: return node.name
        val decoded = runCatching { Uri.parse(source).lastPathSegment }.getOrNull() ?: source.substringAfterLast('/')
        // A content document id can still hold a path ("raw:/storage/.../relinked.png"): take its last part.
        val candidate = if ('/' in decoded) decoded.substringAfterLast('/') else decoded
        return if ('.' in candidate) candidate else node.name.ifBlank { candidate.ifBlank { "Linked file" } }
    }

    /** Links of one page (own image nodes of that page), in node order. */
    fun pageLinks(
        nodes: List<SceneNode>,
        pageId: String,
        firstBoardId: String,
        probe: (SceneNode) -> SourceState?
    ): List<PageLink> = nodes.mapNotNull { node ->
        if (!isLink(node)) return@mapNotNull null
        val owner = node.artboardId.ifBlank { firstBoardId }
        if (owner != pageId) return@mapNotNull null
        PageLink(node.id, fileName(node), statusOf(node, probe), node.assetSourceId.orEmpty())
    }

    /** The node after relinking it to a new source: new uri, source id, checksum and modified time. */
    fun relinked(node: SceneNode, newImageUri: String, sourceId: String, state: SourceState): SceneNode =
        node.copy(
            imageUri = newImageUri,
            assetSourceId = sourceId,
            assetChecksum = state.checksum,
            assetModifiedMs = state.modifiedMs
        )

    /** The node after embedding its copy: it no longer depends on a source and is no longer a link. */
    fun embedded(node: SceneNode): SceneNode =
        node.copy(assetSourceId = null, assetChecksum = null, assetModifiedMs = 0L)

    /** How a one-pass link run treats each node. */
    enum class MediaLinkPolicy {
        /** Offer every node to the linker. */
        LINK_ALL,
        /** Keep links that already have a source id; link only unlinked images. */
        SKIP_EXISTING,
        /** Skip nodes with a blank name, like a blank media name in a linker policy. */
        SKIP_BLANK_NAME
    }

    /**
     * Links all media nodes in one pass after a read or import. The caller supplies the
     * policy and probe; the result has the same node order, with linked nodes replaced.
     */
    fun linkAll(
        nodes: List<SceneNode>,
        probe: (SceneNode) -> SourceState?,
        policy: MediaLinkPolicy = MediaLinkPolicy.LINK_ALL
    ): List<SceneNode> = nodes.map { node ->
        val skip = when (policy) {
            MediaLinkPolicy.LINK_ALL -> false
            MediaLinkPolicy.SKIP_EXISTING -> !node.assetSourceId.isNullOrBlank()
            MediaLinkPolicy.SKIP_BLANK_NAME -> node.name.isBlank()
        }
        if (skip) node else withSource(node, probe)
    }

    /** Marks an image node as a link to its own image file, when that file can be read. */
    fun withSource(node: SceneNode, probe: (SceneNode) -> SourceState?): SceneNode {
        if (node.type != NodeType.IMAGE || node.imageUri.isNullOrBlank()) return node
        if (!node.assetSourceId.isNullOrBlank()) return node
        val state = probe(node) ?: return node
        return node.copy(
            assetSourceId = node.imageUri,
            assetChecksum = state.checksum,
            assetModifiedMs = state.modifiedMs
        )
    }

    /** Reads the source of [node] (the file at its image uri). Null when it cannot be read. */
    fun probeUri(context: Context, uriString: String?): SourceState? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" || uri.scheme == null) {
                val file = File(uri.path ?: uriString)
                if (!file.isFile) return null
                SourceState(checksum(file.readBytes()), file.lastModified())
            } else {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
                SourceState(checksum(bytes), 0L)
            }
        }.getOrNull()
    }
}
