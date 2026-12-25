package io.github.devnadeemashraf.tapestry.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.presentation.AppViewModel
import io.github.devnadeemashraf.tapestry.presentation.NfcStatus
import io.github.devnadeemashraf.tapestry.presentation.ScanState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.home.HomeScreen
import io.github.devnadeemashraf.tapestry.ui.insights.InsightsScreen
import io.github.devnadeemashraf.tapestry.ui.scan.ScanSheet
import io.github.devnadeemashraf.tapestry.ui.settings.SettingsScreen
import io.github.devnadeemashraf.tapestry.ui.trips.TripSheet
import io.github.devnadeemashraf.tapestry.ui.trips.TripsScreen
import io.github.devnadeemashraf.tapestry.ui.update.RestartPrompt
import io.github.devnadeemashraf.tapestry.updates.UpdateState

enum class Tab(val label: String, @DrawableRes val icon: Int, @DrawableRes val active: Int) {
    CARD("Card", R.drawable.ic_card, R.drawable.ic_card_filled),
    TRIPS("Trips", R.drawable.ic_route, R.drawable.ic_route_filled),
    INSIGHTS("Insights", R.drawable.ic_insights, R.drawable.ic_insights_filled),
}

@Composable
internal fun TapestryApp(
    model: AppViewModel,
    openNfcSettings: () -> Unit,
    setAlerts: (Boolean) -> Unit,
    addWidget: (() -> Unit)?,
    restart: () -> Unit,
    justUpdated: Boolean,
) {
    val state by model.state.collectAsStateWithLifecycle()
    val scan by model.scan.collectAsStateWithLifecycle()
    val nfc by model.nfc.collectAsStateWithLifecycle()
    val report by model.report.collectAsStateWithLifecycle()
    val update by model.update.collectAsStateWithLifecycle()
    val actions = remember(model) {
        Actions(
            model::select, model::openScan, model::closeScan, openNfcSettings, model::addSamples, model::removeSamples,
            model::removeCard, model::restyle, model::setDiscount, model::nameStation,
            setAlerts, model::setWarnAt, addWidget, model::setChecksForUpdates, model::checkForUpdate, model::downloadUpdate,
            model::installUpdate, restart,
        )
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(scan) {
        if (scan is ScanState.Done) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (scan is ScanState.Failed) haptics.performHapticFeedback(HapticFeedbackType.Reject)
    }
    TapestryContent(state, scan, nfc, report, model.stations, actions, update = update, justUpdated = justUpdated)
}

@Composable
internal fun TapestryContent(
    state: AppState,
    scan: ScanState,
    nfc: NfcStatus,
    report: List<String>,
    stations: StationBook,
    actions: Actions,
    initialTab: Tab = Tab.CARD,
    initialSettings: Boolean = false,
    update: UpdateState = UpdateState.Idle,
    justUpdated: Boolean = false,
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var settings by rememberSaveable { mutableStateOf(initialSettings) }
    var openRide by rememberSaveable { mutableStateOf<String?>(null) }

    if (settings) {
        BackHandler { settings = false }
        SettingsScreen(state, update, report, actions, onBack = { settings = false })
    } else {
        BackHandler(enabled = tab != Tab.CARD) { tab = Tab.CARD }
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                Tab.entries.forEach {
                    item(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(painterResource(if (tab == it) it.active else it.icon), null) },
                        label = { Text(it.label) },
                    )
                }
            },
        ) {
            AnimatedContent(tab, transitionSpec = { fadeIn(tween(180, 60)) togetherWith fadeOut(tween(60)) }, label = "tab") {
                when (it) {
                    Tab.CARD -> HomeScreen(state, nfc, update, justUpdated, actions, { settings = true }, { tab = Tab.TRIPS }, { ride -> openRide = ride.id })
                    Tab.TRIPS -> TripsScreen(state, actions) { ride -> openRide = ride.id }
                    Tab.INSIGHTS -> InsightsScreen(state, actions, openSettings = { settings = true })
                }
            }
        }
    }

    val ride: Ride? = openRide?.let { id -> state.selected?.timeline?.rides?.firstOrNull { it.id == id } }
    if (ride != null) TripSheet(ride, state, stations, actions, onDismiss = { openRide = null })
    RestartPrompt(update, actions.restart)
    if (scan != ScanState.Hidden) ScanSheet(scan, nfc, state, actions)
}
