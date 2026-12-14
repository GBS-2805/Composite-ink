package com.example.inkstudio.engine

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Small pure-JVM zip writer so the archive contents can be unit tested. */
object ExportArchive {
    data class Entry(val name: String, val bytes: ByteArray)

    fun zip(entries: List<Entry>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            entries.forEach { entry ->
                zip.putNextEntry(ZipEntry(entry.name))
                zip.write(entry.bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
