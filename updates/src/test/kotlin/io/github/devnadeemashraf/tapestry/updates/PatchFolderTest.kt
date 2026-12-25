package io.github.devnadeemashraf.tapestry.updates

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Runs before anything else in the app, so every odd state on disk has to end in a working start. */
class PatchFolderTest {
    @get:Rule val temp = TemporaryFolder()
    private val folder by lazy { PatchFolder(File(temp.root, "updates")) }
    private val client = 10100

    private fun install(code: Int = 10101, of: Int = client) {
        val apk = temp.newFile().apply { writeText("patch $code") }
        folder.install(apk, code, of)
    }
    private fun start(base: Int = 10100) = folder.start(client, base)

    @Test fun `nothing installed means nothing loaded`() {
        assertNull(start())
        assertNull(folder.rejected)
    }

    @Test fun `an installed patch is loaded and is read only`() {
        install()
        val apk = start()!!
        assertEquals("patch 10101", apk.readText())
        assertFalse("Android refuses to run code from a writable file", apk.canWrite())
        assertEquals(10101, folder.installedCode)
    }

    @Test fun `a newer patch replaces the older one and leaves no files behind`() {
        install(10101)
        install(10102)
        assertEquals("patch 10102", start()!!.readText())
        assertEquals(1, folder.directory.listFiles()!!.count { it.extension == "apk" })
    }

    @Test fun `three starts that never settle bring back the installed app`() {
        install()
        repeat(3) { assertTrue(start() != null) }
        assertNull(start())
        assertEquals(10101, folder.rejected)
        assertNull("stays off", start())
        assertTrue(folder.directory.listFiles()!!.none { it.extension == "apk" })
    }

    @Test fun `a settled start resets the count`() {
        install()
        repeat(10) {
            assertTrue(start() != null)
            folder.settled()
        }
        assertNull(folder.rejected)
    }

    @Test fun `a new client drops old patches`() {
        install(10101, of = 10100)
        assertNull(folder.start(client = 10200, base = 10200))
        assertNull(folder.installedCode)
    }

    @Test fun `an installed APK that is newer than the patch wins`() {
        install(10101)
        assertNull(start(base = 10102))
    }

    @Test fun `a working install clears an old rejection`() {
        install(10101)
        repeat(4) { start() }
        install(10102)
        assertTrue(start() != null)
        assertNull(folder.rejected)
    }

    @Test fun `damaged or missing files fall back to the installed app`() {
        install()
        File(folder.directory, "state.properties").writeText("\u0000garbage=\\u12")
        assertNull(start())
        install()
        folder.directory.listFiles()!!.filter { it.extension == "apk" }.forEach { it.setWritable(true); it.delete() }
        assertNull(start())
    }
}
