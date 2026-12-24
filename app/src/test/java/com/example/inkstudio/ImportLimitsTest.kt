package com.example.inkstudio

import com.example.inkstudio.data.BoardLink
import com.example.inkstudio.data.ImportLimits
import com.example.inkstudio.data.ImportTooLargeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

class ImportLimitsTest {

    @Test
    fun copyWithLimitCopiesFilesUpToTheLimit() {
        val source = ByteArray(1000) { (it % 251).toByte() }
        val out = ByteArrayOutputStream()
        val copied = ImportLimits.copyWithLimit(ByteArrayInputStream(source), out, maxBytes = 1000)
        assertEquals(1000L, copied)
        assertTrue(out.toByteArray().contentEquals(source))
    }

    @Test
    fun copyWithLimitStopsFilesOverTheLimit() {
        val source = ByteArray(1001) { 7 }
        val out = ByteArrayOutputStream()
        val error = assertThrows(ImportTooLargeException::class.java) {
            ImportLimits.copyWithLimit(ByteArrayInputStream(source), out, maxBytes = 1000)
        }
        assertEquals(1000L, error.maxBytes)
        assertTrue("error message names the limit", error.message!!.contains("too large"))
    }

    @Test
    fun readTextWithLimitReadsUtf8AndRejectsLargerFiles() {
        val text = "héllo ✓"
        val bytes = text.toByteArray(Charsets.UTF_8)
        assertEquals(text, ImportLimits.readTextWithLimit(ByteArrayInputStream(bytes), bytes.size.toLong()))
        assertThrows(ImportTooLargeException::class.java) {
            ImportLimits.readTextWithLimit(ByteArrayInputStream(bytes), bytes.size - 1L)
        }
    }

    @Test
    fun readCharsWithLimitStopsAtTheLimitWithoutReadingTheWholeStream() {
        var bytesRead = 0
        val endless = object : InputStream() {
            override fun read(): Int {
                bytesRead++
                return 'a'.code
            }

            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = minOf(len, 8192)
                java.util.Arrays.fill(b, off, off + n, 'a'.code.toByte())
                bytesRead += n
                return n
            }
        }
        val text = ImportLimits.readCharsWithLimit(endless, maxChars = 1000)
        assertEquals("returns exactly the limit", 1000, text.length)
        assertTrue("read only a small buffer ahead (read $bytesRead bytes)", bytesRead <= 16 * 1024)
    }

    @Test
    fun oversizedBoardLinksAreRejectedBeforeDecoding() {
        val raw = "motionlab://board#board=" + "A".repeat(ImportLimits.MAX_BOARD_LINK_CHARS)
        assertNull(BoardLink.decode(raw))
    }
}
