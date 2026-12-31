package com.example.inkstudio.data

/**
 * Job 101: a flat media folder for an export bundle.
 *
 * Every source gets a unique, safe base name directly in one folder. A name that
 * collides with an earlier entry or with a reserved bundle name is suffixed, so no
 * file is ever overwritten. Missing sources follow an explicit policy.
 */
object FlatMediaFolder {
    enum class MissingPolicy {
        /** Stop the whole bundle when any source cannot be read. */
        ERROR,
        /** Copy readable sources and list the missing ones. */
        SKIP_MISSING,
        /** When any source is missing, mark every source missing and copy none. */
        MARK_ALL_MISSING
    }

    data class Source(val id: String, val fileName: String, val bytes: ByteArray?)

    data class Entry(val fileName: String, val bytes: ByteArray, val sourceId: String)

    data class Result(
        val entries: List<Entry>,
        val missingIds: List<String>,
        val error: Boolean = false,
        val allMarkedMissing: Boolean = false
    )

    fun collect(
        sources: List<Source>,
        policy: MissingPolicy = MissingPolicy.SKIP_MISSING,
        reservedNames: Set<String> = emptySet()
    ): Result {
        val missing = sources.filter { it.bytes == null }.map { it.id }
        if (missing.isNotEmpty() && policy == MissingPolicy.ERROR) {
            return Result(emptyList(), missing, error = true)
        }
        if (missing.isNotEmpty() && policy == MissingPolicy.MARK_ALL_MISSING) {
            return Result(emptyList(), sources.map { it.id }, allMarkedMissing = true)
        }

        val used = reservedNames.map { it.lowercase() }.toMutableSet()
        val seenIds = mutableSetOf<String>()
        val entries = mutableListOf<Entry>()
        for (source in sources) {
            if (source.bytes == null) continue
            if (source.id.isNotBlank() && !seenIds.add(source.id)) continue
            val name = uniqueName(safeName(source.fileName), used)
            used.add(name.lowercase())
            entries.add(Entry(name, source.bytes, source.id))
        }
        return Result(entries, missing)
    }

    /** Last path part only, with characters that are unsafe in a zip entry replaced. */
    fun safeName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
        return base.ifBlank { "media" }
    }

    private fun uniqueName(base: String, used: Set<String>): String {
        if (base.lowercase() !in used) return base
        val dot = base.lastIndexOf('.')
        var n = 2
        while (true) {
            val candidate = if (dot <= 0) "$base-$n" else base.substring(0, dot) + "-$n" + base.substring(dot)
            if (candidate.lowercase() !in used) return candidate
            n++
        }
    }
}
