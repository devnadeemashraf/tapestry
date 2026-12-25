package io.github.devnadeemashraf.tapestry

import io.github.devnadeemashraf.tapestry.updates.Release
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.wallet.InMemorySettings
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class UpdateFlowTest {
    @get:Rule val temp = TemporaryFolder()
    private val release = Release("1.1.1", 10_101, 10_100, 3, "ab".repeat(32), emptyList())
    private var time = LocalDateTime.of(2026, 12, 25, 10, 0)
    private val settings = InMemorySettings()
    private var checks = 0
    private val model by lazy {
        testModel({ time }, settings, temp.root) {
            checks++
            release
        }
    }

    @Before fun setMain() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After fun resetMain() = Dispatchers.resetMain()

    @Test fun `opening the app looks for an update but never fetches one`() {
        model.lookForUpdateQuietly()
        assertEquals(UpdateState.Available(release), model.update.value)
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }

    @Test fun `it looks once every few hours at most`() {
        repeat(3) { model.lookForUpdateQuietly() }
        assertEquals(1, checks)
        time = time.plusHours(7)
        model.lookForUpdateQuietly()
        assertEquals(2, checks)
    }

    @Test fun `it doesn't look when the rider said not to`() {
        model.setChecksForUpdates(false)
        model.lookForUpdateQuietly()
        assertEquals(0, checks)
        model.checkForUpdate()
        assertEquals("asking still works", 1, checks)
    }

    @Test fun `three taps from available to installed`() {
        model.checkForUpdate()
        model.downloadUpdate()
        assertEquals(UpdateState.Downloaded(release), model.update.value)
        model.installUpdate()
        assertEquals(UpdateState.Installed(release), model.update.value)
    }
}
