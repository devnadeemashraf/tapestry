package io.github.devnadeemashraf.tapestry.updates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ReleaseTest {
    private val sha = "ab".repeat(32)
    private fun feed(
        version: String = "1.1.2",
        code: String = "10102",
        client: String = "10100",
        size: String = "2000000",
        sha256: String = sha,
        notes: String = """Fixes the thing\nAdds another""",
    ) = listOf("version=$version", "code=$code", "client=$client", "size=$size", "sha256=$sha256", "notes=$notes").joinToString("\n")

    @Test fun `reads a feed`() {
        val release = Release.parse(feed())
        assertEquals(Release("1.1.2", 10102, 10100, 2_000_000, sha, listOf("Fixes the thing", "Adds another")), release)
        assertEquals("https://github.com/devnadeemashraf/tapestry/releases/download/v1.1.2/tapestry.apk", release.url)
    }

    @Test fun `keeps rupee signs and apostrophes in the notes`() {
        assertEquals(listOf("₹27 isn't ₹270"), Release.parse(feed(notes = "₹27 isn't ₹270")).notes)
    }

    @Test fun `refuses anything that is not a proper feed`() {
        val bad = listOf(
            "", "<html>rate limited</html>", feed(version = "1.1.2/../../evil"), feed(version = "1.1"), feed(code = "x"), feed(code = "10199"),
            feed(sha256 = "abc"), feed(size = "0"), feed(size = "999999999"), feed(client = "10103"),
        )
        for (text in bad) assertThrows(text, BadFeedException::class.java) { Release.parse(text) }
    }

    @Test fun `a newer release for this client can be patched in`() {
        val running = Running(client = 10100, code = 10101, canPatch = true)
        assertEquals(Offer.Patch(Release.parse(feed())), Offer.of(Release.parse(feed()), running, rejected = null))
    }

    @Test fun `the same or an older release is never offered`() {
        assertNull(Offer.of(Release.parse(feed()), Running(10100, 10102, true), null))
        assertNull(Offer.of(Release.parse(feed()), Running(10100, 10103, true), null))
    }

    @Test fun `a new client, or a phone that cannot patch, needs the APK`() {
        val release = Release.parse(feed(version = "1.2.0", code = "10200", client = "10200"))
        assertEquals(Offer.NewApk(release), Offer.of(release, Running(10100, 10101, true), null))
        assertEquals(Offer.NewApk(Release.parse(feed())), Offer.of(Release.parse(feed()), Running(10100, 10100, false), null))
    }

    @Test fun `a patch that crashed here is only offered as an APK, and the next one as a patch`() {
        val running = Running(10100, 10100, true)
        assertEquals(Offer.NewApk(Release.parse(feed()), crashed = true), Offer.of(Release.parse(feed()), running, rejected = 10102))
        val next = Release.parse(feed(version = "1.1.3", code = "10103"))
        assertEquals(Offer.Patch(next), Offer.of(next, running, rejected = 10102))
    }
}
