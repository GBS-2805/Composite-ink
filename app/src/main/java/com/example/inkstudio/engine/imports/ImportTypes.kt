package com.example.inkstudio.engine.imports

import com.example.inkstudio.model.Artboard
import com.example.inkstudio.model.LayerGroup
import com.example.inkstudio.model.SceneNode

/**
 * One honest import result. [notes] are the short per-file report shown in the
 * Import sheet; [error] is set only when nothing usable could be read.
 */
data class ImportReport(
    val fileName: String = "",
    val kind: String = "",
    val imported: Int = 0,
    val skipped: Int = 0,
    val groups: Int = 0,
    val notes: List<String> = emptyList(),
    val error: String? = null
) {
    val ok: Boolean get() = error == null && imported > 0

    val headline: String
        get() = error ?: buildString {
            append(if (kind.isBlank()) "Imported" else "Imported $kind")
            append(": $imported layer")
            if (imported != 1) append("s")
            if (skipped > 0) append(", $skipped skipped")
        }
}

/** New boards and nodes are already in world coordinates and owned by a board. */
data class ImportedArtwork(
    val artboards: List<Artboard> = emptyList(),
    val nodes: List<SceneNode> = emptyList(),
    val groups: List<LayerGroup> = emptyList(),
    val report: ImportReport
)
