package com.example.inkstudio.data

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Raised when a picked or fetched file is larger than the importer accepts. */
class ImportTooLargeException(val maxBytes: Long) :
    Exception("That file is too large (max ${maxBoundedMb(maxBytes)} MB).") {
    private companion object {
        fun maxBoundedMb(bytes: Long): Long = (bytes / (1024L * 1024L)).coerceAtLeast(1L)
    }
}

/**
 * Shared size limits for files that enter the app from outside (file pickers, links, network).
 * Keeps a bad or huge input from filling storage or running the app out of memory.
 */
object ImportLimits {
    const val MAX_DOCUMENT_BYTES: Long = 64L * 1024 * 1024
    const val MAX_IMAGE_BYTES: Long = 48L * 1024 * 1024
    const val MAX_SVG_BYTES: Long = 12L * 1024 * 1024
    const val MAX_FETCH_CHARS: Int = 350_000
    const val MAX_BOARD_LINK_CHARS: Int = 4_000_000

    /** Copies [input] to [output]. Throws [ImportTooLargeException] once it passes [maxBytes]. */
    fun copyWithLimit(input: InputStream, output: OutputStream, maxBytes: Long): Long {
        val chunk = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw ImportTooLargeException(maxBytes)
            output.write(chunk, 0, read)
        }
        return total
    }

    /** Reads UTF-8 text of at most [maxBytes]. Throws [ImportTooLargeException] when it is larger. */
    fun readTextWithLimit(input: InputStream, maxBytes: Long): String {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(16 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw ImportTooLargeException(maxBytes)
            out.write(chunk, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * Reads at most [maxChars] characters of UTF-8 text. Stops reading once the limit is reached,
     * so a large or endless response cannot exhaust memory. Returns the text read.
     */
    fun readCharsWithLimit(input: InputStream, maxChars: Int): String {
        val reader = input.bufferedReader(Charsets.UTF_8)
        val out = StringBuilder(minOf(maxChars, 64 * 1024))
        val chunk = CharArray(8 * 1024)
        var remaining = maxChars
        while (remaining > 0) {
            val read = reader.read(chunk, 0, minOf(chunk.size, remaining))
            if (read < 0) break
            out.append(chunk, 0, read)
            remaining -= read
        }
        return out.toString()
    }
}
