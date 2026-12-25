package io.github.devnadeemashraf.tapestry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.domain.Stop
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.presentation.NfcStatus
import io.github.devnadeemashraf.tapestry.presentation.ScanState
import io.github.devnadeemashraf.tapestry.ui.Tab
import io.github.devnadeemashraf.tapestry.ui.TapestryContent
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.scan.ScanSheetContent
import io.github.devnadeemashraf.tapestry.ui.theme.TapestryTheme
import io.github.devnadeemashraf.tapestry.ui.trips.TripSheetContent
import io.github.devnadeemashraf.tapestry.ui.update.RestartPrompt
import io.github.devnadeemashraf.tapestry.ui.update.UpdateSection
import io.github.devnadeemashraf.tapestry.updates.Release
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.wallet.InMemoryCardStore
import io.github.devnadeemashraf.tapestry.wallet.InMemorySettings
import io.github.devnadeemashraf.tapestry.wallet.ScanOutcome
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws each screen to build/outputs/roborazzi. The landing page uses the same images. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE, application = android.app.Application::class)
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 25)
    private val stations = File("src/main/assets/stations.txt").useLines { StationBook.parse(it) }
    private val cards = runBlocking {
        val settings = InMemorySettings()
        Wallet(InMemoryCardStore(), settings, stations) { today.atTime(8, 40) }.run { addSamples(); cards.first() }
    }
    private val state = AppState(false, cards, today = today)
    private val release =
        Release(
            "1.1.1",
            10101,
            10100,
            2_050_000,
            "ab".repeat(32),
            listOf("Trips after midnight land on the right day", "The balance is easier to read outdoors"),
        )

    private fun shoot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent { TapestryTheme(dark) { content() } }
        save(name)
    }

    private fun save(name: String) = compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Composable
    private fun App(
        state: AppState = this.state,
        tab: Tab = Tab.CARD,
        settings: Boolean = false,
        nfc: NfcStatus = NfcStatus.READY,
        update: UpdateState = UpdateState.Idle,
    ) =
        TapestryContent(state, ScanState.Hidden, nfc, emptyList(), stations, Actions(addWidget = {}), tab, settings, update)

    @Test fun home() = shoot("home") { App() }

    @Test fun homeDark() = shoot("home-dark", dark = true) { App() }

    @Test fun homeSecondCard() = shoot("home-second") { App(state.copy(selectedId = "sample-2")) }

    @Test fun homeEmpty() = shoot("home-empty") { App(AppState(false, today = today)) }

    @Test fun homeUnreadable() = shoot("home-unreadable") { App(state.copy(cards = cards.take(1).map { it.copy(balancePaise = null, sample = false) })) }

    @Test fun trips() = shoot("trips") { App(tab = Tab.TRIPS) }

    @Test fun tripsDark() = shoot("trips-dark", dark = true) { App(tab = Tab.TRIPS) }

    @Test fun insights() = shoot("insights") { App(tab = Tab.INSIGHTS) }

    @Test fun insightsDark() = shoot("insights-dark", dark = true) { App(tab = Tab.INSIGHTS) }

    @Test fun settings() = shoot("settings") { App(settings = true) }

    @Test fun homeUpdate() = shoot("home-update") { App(update = UpdateState.Available(release)) }

    @Test fun homeUpdateDark() = shoot("home-update-dark", dark = true) { App(update = UpdateState.Available(release)) }

    @Test fun homeAsksToWarn() = shoot("home-ask") { App(state.copy(cards = cards.map { it.copy(sample = false) })) }

    @Test fun settingsUpdates() = settingsAt("Updates", "settings-updates", UpdateState.UpToDate)

    @Test fun settingsUpdatesDark() = settingsAt("Updates", "settings-updates-dark", UpdateState.Downloading(release, .55f), dark = true)

    private fun settingsAt(heading: String, name: String, update: UpdateState, dark: Boolean = false) {
        compose.setContent { TapestryTheme(dark) { App(settings = true, update = update) } }
        compose.onNodeWithText("Made by Nadeem Ashraf", substring = true).performScrollTo()
        compose.onNodeWithText(heading).assertExists()
        save(name)
    }

    @Test fun updateSteps() = shoot("update-steps") {
        Surface {
            Column(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
                listOf(
                    UpdateState.Available(release),
                    UpdateState.Downloading(release, .6f),
                    UpdateState.Downloaded(release.copy(notes = emptyList())),
                    UpdateState.Installed(release),
                    UpdateState.Failed(UpdateState.Problem.OFFLINE, release),
                ).forEach { UpdateSection(it, Actions()) }
            }
        }
    }

    @Test fun updateTrouble() = shoot("update-trouble") {
        Surface {
            Column(Modifier.padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
                listOf(
                    UpdateState.NeedsApk(release.copy(version = "1.2.0")),
                    UpdateState.NeedsApk(release, crashed = true),
                    UpdateState.Failed(UpdateState.Problem.NOT_GENUINE, release),
                    UpdateState.Failed(UpdateState.Problem.NO_ANSWER, null),
                ).forEach { UpdateSection(it, Actions()) }
            }
        }
    }

    @Test fun updateInstalling() = shoot("update-installing") { App(settings = true, update = UpdateState.Installing(release)) }

    @Test fun settingsNews() = shoot("settings-news") { App(settings = true, update = UpdateState.Available(release)) }

    @Test @Config(qualifiers = PHONE, fontScale = 1.3f) fun settingsLargeText() = shoot("settings-large-text") { App(settings = true) }

    @Test fun homeRolledBack() = shoot("home-rolled-back") { App(update = UpdateState.NeedsApk(release, crashed = true)) }

    @Test fun updateRestart() {
        compose.setContent { TapestryTheme { RestartPrompt(UpdateState.Installed(release)) {} } }
        compose.onNode(isDialog()).captureRoboImage("build/outputs/roborazzi/update-restart.png")
    }

    @Test fun insightsLower() {
        compose.setContent { TapestryTheme { App(tab = Tab.INSIGHTS) } }
        compose.onNodeWithText("Where you ride most").performScrollTo()
        save("insights-lower")
    }

    @Test fun cardBack() {
        compose.setContent { TapestryTheme { App() } }
        compose.onNode(hasContentDescription("Office commute", substring = true)).performClick()
        compose.waitForIdle()
        save("home-back")
    }

    @Test @Config(qualifiers = PHONE, fontScale = 1.3f) fun homeLargeText() = shoot("home-large-text") { App() }

    @Test @Config(qualifiers = TABLET) fun homeTablet() = shoot("home-tablet") { App() }

    @Test @Config(qualifiers = TABLET) fun tripsTablet() = shoot("trips-tablet") { App(tab = Tab.TRIPS) }

    @Test @Config(qualifiers = TABLET) fun insightsTablet() = shoot("insights-tablet") { App(tab = Tab.INSIGHTS) }

    @Test fun homeKites() = shoot("home-kites") { App(state.copy(selectedId = "sample-3", cards = cards.mapIndexed { i, card -> card.copy(kite = i + 1) })) }

    @Test fun tripSheet() = shoot("trip-sheet") { Sheet { TripSheetContent(cards[0].timeline.rides.last(), state, stations, Actions()) } }

    @Test fun naming() = shoot("trip-naming") {
        Sheet {
            TripSheetContent(
                cards[0].timeline.rides.last(),
                state,
                stations,
                Actions(),
                initialNaming = cards[0].timeline.rides.last().to.let {
                    Stop(it.gate.copy(operator = "099999"), null)
                },
            )
        }
    }

    @Test fun scanWaiting() = shoot("scan-waiting") { Sheet { ScanSheetContent(ScanState.Waiting, NfcStatus.READY, state, Actions()) } }

    @Test fun scanDone() = shoot("scan-done") {
        Sheet { ScanSheetContent(ScanState.Done(ScanOutcome("sample-1", false, 2, 500_00)), NfcStatus.READY, state, Actions()) }
    }

    @Test fun scanFailed() = shoot("scan-failed") { Sheet { ScanSheetContent(ScanState.Failed(ScanState.Reason.NOT_NCMC), NfcStatus.READY, state, Actions()) } }

    @Composable
    private fun Sheet(content: @Composable () -> Unit) = Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { Box(Modifier) { content() } }
}

private const val TABLET = "w900dp-h640dp-land-mdpi"
private const val PHONE = "w411dp-h891dp-440dpi"
