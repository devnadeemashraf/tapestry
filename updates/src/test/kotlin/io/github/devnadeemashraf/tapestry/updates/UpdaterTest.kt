package io.github.devnadeemashraf.tapestry.updates

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdaterTest {
    @get:Rule val temp = TemporaryFolder()
    private val release = Release("1.1.1", 10101, 10100, 5, "ab".repeat(32), listOf("Better"))
    private var latest: () -> Release = { release }
    private var download: () -> Unit = {}
    private var genuine = true
    private var downloads = 0
    private val folder by lazy { PatchFolder(File(temp.root, "patches")) }
    private val seen = mutableListOf<UpdateState>()
    private var running = Running(10100, 10100, canPatch = true)

    private val updater by lazy {
        val source = object : ReleaseSource {
            override fun latest() = latest.invoke()
            override fun download(release: Release, target: File, progress: (Float) -> Unit) {
                downloads++
                progress(.5f)
                download()
                target.writeText("apk")
            }
        }
        Updater(source, { _, _ -> genuine }, folder, temp.root, running) { seen += it }
    }

    @Test fun `nothing is downloaded or installed until the rider asks`() {
        updater.check()
        assertEquals(UpdateState.Available(release), updater.state)
        assertEquals(0, downloads)
        updater.download()
        assertEquals(UpdateState.Downloaded(release), updater.state)
        assertNull(folder.installedCode)
        updater.install()
        assertEquals(UpdateState.Installed(release), updater.state)
        assertEquals(10101, folder.installedCode)
        assertTrue(UpdateState.Downloading(release, .5f) in seen)
    }

    @Test fun `an unsigned or foreign file is never installed`() {
        genuine = false
        updater.check()
        updater.download()
        updater.install()
        assertEquals(UpdateState.Failed(UpdateState.Problem.NOT_GENUINE, release), updater.state)
        assertNull(folder.installedCode)
        assertTrue(temp.root.walk().none { it.extension == "apk" })
    }

    @Test fun `being offline is said plainly and can be retried`() {
        latest = { throw IOException() }
        updater.check()
        assertEquals(UpdateState.Failed(UpdateState.Problem.OFFLINE, null), updater.state)
        latest = { release }
        updater.check()
        download = { throw IOException() }
        updater.download()
        assertEquals(UpdateState.Failed(UpdateState.Problem.OFFLINE, release), updater.state)
        download = {}
        updater.download()
        assertEquals(UpdateState.Downloaded(release), updater.state)
    }

    @Test fun `a quiet check keeps its failures to itself`() {
        latest = { throw IOException() }
        updater.check(quiet = true)
        assertEquals(UpdateState.Idle, updater.state)
        latest = { throw BadFeedException("no") }
        updater.check()
        assertEquals(UpdateState.Failed(UpdateState.Problem.NO_ANSWER, null), updater.state)
    }

    @Test fun `up to date, and new client`() {
        running = Running(10100, 10101, true)
        updater.check()
        assertEquals(UpdateState.UpToDate, updater.state)
        latest = { release.copy(version = "1.2.0", code = 10200, client = 10200) }
        updater.check()
        assertEquals(UpdateState.NeedsApk(latest()), updater.state)
        updater.download()
        assertEquals("a new client is never patched in", 0, downloads)
    }

    @Test fun `an installed update stays installed when checked again before the restart`() {
        updater.check()
        updater.download()
        updater.install()
        updater.check(quiet = true)
        assertEquals(UpdateState.Installed(release), updater.state)
    }
}
