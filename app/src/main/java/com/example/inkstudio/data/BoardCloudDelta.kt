package com.example.inkstudio.data

/**
 * Job 69 at board granularity: send only boards whose version changed since the last
 * send, and force a full resync of every board at a fixed interval.
 */
object BoardCloudDelta {
    const val FULL_RESYNC_INTERVAL_MS = 20_000L

    data class Plan(val ids: Set<String>, val fullResync: Boolean)

    fun plan(
        files: List<Pair<String, Long>>,
        lastSent: Map<String, Long>,
        nowMs: Long,
        lastFullResyncMs: Long,
        forceFull: Boolean = false
    ): Plan {
        val full = forceFull || lastFullResyncMs <= 0L || nowMs - lastFullResyncMs >= FULL_RESYNC_INTERVAL_MS
        if (full) return Plan(files.map { it.first }.toSet(), fullResync = true)
        val changed = files.filter { (id, version) -> lastSent[id] != version }.map { it.first }.toSet()
        return Plan(changed, fullResync = false)
    }

    fun recordSent(lastSent: MutableMap<String, Long>, id: String, version: Long) {
        lastSent[id] = version
    }
}
