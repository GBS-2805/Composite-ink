package com.example.inkstudio.viewmodel

import com.example.inkstudio.engine.TraceDoc
import com.example.inkstudio.engine.TraceSettings

/** State of the Explore page, its Saved detail and the Trace sheet. */
data class ExploreUiState(
    val loaded: Boolean = false,
    /** "All", a type label ("Wallpaper" ...) or "Saved". */
    val chip: String = "All",
    val query: String = "",
    /** Source id while the Trace sheet is open; null = closed. */
    val traceSourceId: String? = null,
    val traceSettings: TraceSettings = TraceSettings(),
    val traceBusy: Boolean = false,
    val traceProgress: Float = 0f,
    val traceProgressLabel: String = "",
    val traceMessage: String = "",
    val traceDoc: TraceDoc? = null,
    val traceEngineLine: String = "",
    val traceName: String = "",
    /** Local cached copy of the fetched source image, for the Trace sheet preview. */
    val tracePreviewPath: String? = null,
    /** Id of the saved asset created from the current result (cleared on a new trace). */
    val traceSavedId: String? = null,
    /** Saved asset id while its detail is open; null = closed. */
    val detailId: String? = null,
    val detailNameDraft: String? = null,
    val menuOpen: Boolean = false
) {
    val onSavedChip: Boolean get() = chip == "Saved"
}
