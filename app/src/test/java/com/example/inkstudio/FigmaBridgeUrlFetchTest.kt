package com.example.inkstudio

import com.example.inkstudio.engine.FigmaBridge
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.SocketTimeoutException
import java.net.URL

class FigmaBridgeUrlFetchTest {

    private val neverFetch = FigmaBridge.FetchTransport { _, _, _ ->
        throw IllegalStateException("transport must not be called")
    }

    private fun fetch(
        url: String,
        transport: FigmaBridge.FetchTransport,
        timeoutMs: Long = 5_000L
    ): FigmaBridge.ImportUrlResult = runBlocking {
        FigmaBridge.importFromUrl(url, timeoutMs, transport)
    }

    private fun svgResponse(svg: String) = FigmaBridge.FetchResponse(
        status = 200,
        body = ByteArrayInputStream(svg.toByteArray())
    )

    private fun assertRejected(result: FigmaBridge.ImportUrlResult, part: String) {
        assertNull("plugin must not be created", result.plugin)
        assertTrue("no nodes expected", result.importedNodes.isEmpty())
        val error = result.error
        assertNotNull("an error message is expected", error)
        assertTrue("error '$error' should contain '$part'", error!!.contains(part))
    }

    @Test
    fun rejectsPlainHttp() {
        val result = fetch("http://raw.githubusercontent.com/user/repo/main/a.svg", neverFetch)
        assertRejected(result, "https://")
    }

    @Test
    fun rejectsNonHttpsScheme() {
        val result = fetch("ftp://github.com/user/repo/a.svg", neverFetch)
        assertRejected(result, "https://")
    }

    @Test
    fun rejectsUnknownHosts() {
        assertRejected(fetch("https://example.com/a.svg", neverFetch), "host is not allowed")
        assertRejected(fetch("https://raw.githubusercontent.com.evil.example/a.svg", neverFetch), "host is not allowed")
        assertRejected(fetch("https://github.com@evil.example/a.svg", neverFetch), "host is not allowed")
    }

    @Test
    fun rejectsLocalAndPrivateAddresses() {
        val urls = listOf(
            "https://localhost/a.svg",
            "https://app.localhost/a.svg",
            "https://printer.local/a.svg",
            "https://127.0.0.1/a.svg",
            "https://10.0.0.5/a.svg",
            "https://172.16.4.9/a.svg",
            "https://192.168.1.20/a.svg",
            "https://169.254.169.254/latest/meta-data/",
            "https://0.0.0.0/a.svg",
            "https://[::1]/a.svg"
        )
        for (url in urls) {
            assertRejected(fetch(url, neverFetch), "Local and private network links are not allowed.")
        }
    }

    @Test
    fun rejectsNonStandardPort() {
        assertRejected(fetch("https://github.com:8443/a.svg", neverFetch), "standard https port")
    }

    @Test
    fun allowsKnownHttpsHostsAndNormalizesGithubBlob() {
        val blob = FigmaBridge.checkFetchUrl("https://github.com/user/repo/blob/main/file.svg")
        assertTrue(blob is FigmaBridge.FetchUrlCheck.Allowed)
        assertEquals("https://raw.githubusercontent.com/user/repo/main/file.svg", (blob as FigmaBridge.FetchUrlCheck.Allowed).url)

        for (url in listOf(
            "https://raw.githubusercontent.com/user/repo/main/file.svg",
            "https://gist.githubusercontent.com/user/id/raw/file.svg",
            "https://www.figma.com/community/plugin/123",
            "https://github.com/user/repo/blob/main/file.svg"
        )) {
            assertTrue("$url should be allowed", FigmaBridge.checkFetchUrl(url) is FigmaBridge.FetchUrlCheck.Allowed)
        }
    }

    @Test
    fun blocksRedirectToPlainHttp() {
        val transport = FigmaBridge.FetchTransport { _, _, _ ->
            FigmaBridge.FetchResponse(status = 302, location = "http://raw.githubusercontent.com/a.svg")
        }
        assertRejected(fetch("https://github.com/user/repo/blob/main/a.svg", transport), "https://")
    }

    @Test
    fun blocksRedirectToLocalAddress() {
        for (location in listOf("https://127.0.0.1/a.svg", "https://localhost/a.svg", "https://192.168.1.5/a.svg")) {
            val transport = FigmaBridge.FetchTransport { _, _, _ ->
                FigmaBridge.FetchResponse(status = 302, location = location)
            }
            assertRejected(
                fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport),
                "Local and private network links are not allowed."
            )
        }
    }

    @Test
    fun blocksRedirectToUnknownHost() {
        val transport = FigmaBridge.FetchTransport { _, _, _ ->
            FigmaBridge.FetchResponse(status = 307, location = "https://example.com/a.svg")
        }
        assertRejected(fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport), "host is not allowed")
    }

    @Test
    fun blocksTooManyRedirectsAndMissingLocation() {
        var calls = 0
        val loop = FigmaBridge.FetchTransport { _, _, _ ->
            calls++
            FigmaBridge.FetchResponse(status = 302, location = "https://raw.githubusercontent.com/user/repo/main/a.svg")
        }
        assertRejected(fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", loop), "Too many redirects")
        assertEquals("should stop after the redirect cap", 6, calls)

        val missing = FigmaBridge.FetchTransport { _, _, _ -> FigmaBridge.FetchResponse(status = 302) }
        assertRejected(fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", missing), "without a location")
    }

    @Test
    fun followsAllowedHttpsRedirectAndImportsSvg() {
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 10 10\"><rect x=\"0\" y=\"0\" width=\"10\" height=\"10\" fill=\"#abc\"/></svg>"
        var host = ""
        val transport = FigmaBridge.FetchTransport { url: URL, _, _ ->
            host = url.host
            if (host == "github.com") {
                FigmaBridge.FetchResponse(status = 302, location = "https://raw.githubusercontent.com/user/repo/main/next.svg")
            } else {
                svgResponse(svg)
            }
        }
        val result = fetch("https://github.com/user/repo/blob/main/next.svg", transport)
        assertNull(result.error)
        assertNotNull("plugin should be created", result.plugin)
        assertEquals("raw.githubusercontent.com", host)
        assertEquals(1, result.importedNodes.size)
        assertEquals("Fetched from raw.githubusercontent.com", result.plugin!!.description)
        assertEquals("https://github.com/user/repo/blob/main/next.svg", result.plugin!!.sourceUrl)
    }

    @Test
    fun stopsAtTotalTimeLimitOnSlowBody() {
        val transport = FigmaBridge.FetchTransport { _, _, _ ->
            Thread.sleep(150)
            svgResponse("<svg xmlns=\"http://www.w3.org/2000/svg\"><rect width=\"10\" height=\"10\"/></svg>")
        }
        val result = fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport, timeoutMs = 50L)
        assertRejected(result, "took too long")
    }

    @Test
    fun stopsAtTotalTimeLimitWhenTransportTimesOut() {
        val transport = FigmaBridge.FetchTransport { _, _, _ -> throw SocketTimeoutException("read timed out") }
        val result = fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport, timeoutMs = 50L)
        assertRejected(result, "took too long")
    }

    @Test
    fun passesRemainingTimeAsConnectAndReadBudgets() {
        var connectBudget = -1
        var readBudget = -1
        val transport = FigmaBridge.FetchTransport { _, connectTimeoutMs, readTimeoutMs ->
            connectBudget = connectTimeoutMs
            readBudget = readTimeoutMs
            svgResponse("<svg xmlns=\"http://www.w3.org/2000/svg\"><rect width=\"10\" height=\"10\"/></svg>")
        }
        fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport, timeoutMs = 250L)
        assertTrue("connect budget $connectBudget should fit the total limit", connectBudget in 1..250)
        assertTrue("read budget $readBudget should fit the total limit", readBudget in 1..250)
    }

    @Test
    fun reportsHttpErrorStatus() {
        val transport = FigmaBridge.FetchTransport { _, _, _ -> FigmaBridge.FetchResponse(status = 404) }
        assertRejected(fetch("https://raw.githubusercontent.com/user/repo/main/a.svg", transport), "HTTP 404")
    }
}
