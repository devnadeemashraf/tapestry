package io.github.devnadeemashraf.tapestry.updates

import com.sun.net.httpserver.HttpServer
import java.io.File
import java.io.IOException
import java.net.InetSocketAddress
import java.security.MessageDigest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Against a real local web server, with GitHub's habit of redirecting downloads. */
class GitHubReleasesTest {
    @get:Rule val temp = TemporaryFolder()
    private val apk = ByteArray(300_000) { (it * 31).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private val release = Release("1.1.1", 10101, 10100, apk.size.toLong(), sha, emptyList())
    private var body = apk
    private var status = 200
    private lateinit var server: HttpServer
    private lateinit var source: GitHubReleases

    @Before fun serve() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/releases/latest/download/update.properties") {
            it.responseHeaders.add("Location", "/files/feed")
            it.sendResponseHeaders(302, -1)
            it.close()
        }
        server.createContext("/files/feed") {
            val feed = listOf("version=1.1.1", "code=10101", "client=10100", "size=${apk.size}", "sha256=$sha", "notes=Hi").joinToString("\n").toByteArray()
            it.sendResponseHeaders(status, feed.size.toLong())
            it.responseBody.use { out -> out.write(feed) }
        }
        server.createContext("/releases/download/v1.1.1/tapestry.apk") {
            it.sendResponseHeaders(status, 0)
            runCatching { it.responseBody.use { out -> out.write(body) } }
        }
        server.start()
        source = GitHubReleases("http://127.0.0.1:${server.address.port}")
    }

    @After fun stop() = server.stop(0)

    @Test fun `finds the latest release through a redirect`() = assertEquals("1.1.1", source.latest().version)

    @Test fun `downloads, reports progress and checks the file`() {
        val target = File(temp.root, "new.apk")
        val steps = mutableListOf<Float>()
        source.download(release, target, steps::add)
        assertArrayEquals(apk, target.readBytes())
        assertEquals(steps.sorted(), steps)
        assertEquals(1f, steps.last())
    }

    @Test fun `a changed, short or oversized file is thrown away`() {
        val bodies = listOf(apk.copyOf().also { it[500] = 1 }, apk.copyOf(1000), apk + ByteArray(200_000))
        for (bad in bodies) {
            body = bad
            val target = File(temp.root, "bad.apk")
            assertThrows(IOException::class.java) { source.download(release, target) {} }
            assertFalse(target.exists())
        }
    }

    @Test fun `server errors are errors`() {
        status = 500
        assertThrows(IOException::class.java) { source.latest() }
        assertThrows(IOException::class.java) { source.download(release, File(temp.root, "x.apk")) {} }
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }
}
