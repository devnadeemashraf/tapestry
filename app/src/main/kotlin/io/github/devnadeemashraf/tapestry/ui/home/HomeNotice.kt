package io.github.devnadeemashraf.tapestry.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.BuildConfig
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.ReadingWidth
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import io.github.devnadeemashraf.tapestry.updates.UpdateState

/** One thing at a time, most pressing first, and nothing most days. */
@Composable
internal fun HomeNotice(state: AppState, update: UpdateState, justUpdated: Boolean, actions: Actions, openSettings: () -> Unit) {
    var seen by rememberSaveable { mutableStateOf(false) }
    when {
        update is UpdateState.Installed -> Notice("Restart to finish the update", "Restart" to actions.restart)
        update is UpdateState.Downloaded -> Notice("${update.release.version} is ready to install", "Open" to openSettings)
        update is UpdateState.Available -> Notice("Tapestry ${update.release.version} is here", "See what's new" to openSettings)
        update is UpdateState.NeedsApk && update.crashed ->
            Notice("${update.release.version} didn't start. You're back on ${BuildConfig.VERSION_NAME}.", "Open" to openSettings)
        update is UpdateState.NeedsApk -> Notice("Tapestry ${update.release.version} needs a fresh install", "Open" to openSettings)
        update is UpdateState.Failed && update.release != null -> Notice("The update didn't finish", "Open" to openSettings)
        justUpdated && !seen -> Notice("You're now on ${BuildConfig.VERSION_NAME}", "Got it" to { seen = true })
        state.lowBalance.notify == null && state.cards.any { !it.sample } -> Notice(
            "Want a warning before your balance runs out?",
            "Warn me" to { actions.setAlerts(true) },
            "No thanks" to { actions.setAlerts(false) },
        )
    }
}

/** Written straight on the sky, because the travel card is the only card here. */
@Composable
private fun Notice(text: String, action: Pair<String, () -> Unit>, refusal: Pair<String, () -> Unit>? = null) {
    val white = MaterialTheme.sky.onSky
    val place = Modifier.widthIn(max = ReadingWidth).fillMaxWidth().padding(start = 24.dp, end = 12.dp)
    if (refusal == null) Row(place, verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = white)
        Choice(action, TextDecoration.Underline)
    } else Column(place) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = white)
        // The buttons' own padding would push their words off the margin.
        Row(Modifier.offset(x = (-12).dp)) {
            Choice(action, TextDecoration.Underline)
            Choice(refusal, null)
        }
    }
}

@Composable
private fun Choice(choice: Pair<String, () -> Unit>, decoration: TextDecoration?) =
    TextButton(choice.second, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.sky.onSky)) {
        Text(choice.first, textDecoration = decoration)
    }
