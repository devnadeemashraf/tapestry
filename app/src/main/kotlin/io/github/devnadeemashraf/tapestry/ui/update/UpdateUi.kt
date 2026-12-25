package io.github.devnadeemashraf.tapestry.ui.update

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.BuildConfig
import io.github.devnadeemashraf.tapestry.mascot.Mascot
import io.github.devnadeemashraf.tapestry.mood.Mood
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import java.util.Locale

private const val BYTES_PER_MB = 1_000_000f
private const val SWAY_FROM = .4f
private const val SWAY_MILLIS = 1_600

/** Every step of an update, from looking for one to restarting into it. */
@Composable
internal fun UpdateSection(state: UpdateState, actions: Actions, modifier: Modifier = Modifier) {
    val links = LocalUriHandler.current
    when (state) {
        UpdateState.Idle, UpdateState.Checking, UpdateState.UpToDate -> Resting(state, actions, modifier)

        is UpdateState.Available -> Step("Tapestry ${state.release.version} is here", modifier, state.release.notes) {
            Button(actions.downloadUpdate) { Text("Download, ${megabytes(state.release.size.toFloat())}") }
        }

        is UpdateState.Downloading -> Step(
            "Downloading ${state.release.version}",
            modifier,
            listOf("${megabytes(state.release.size * state.progress)} of ${megabytes(state.release.size.toFloat())}"),
            picture = { Reel(state.progress) },
        )

        is UpdateState.Downloaded -> Step("${state.release.version} is downloaded", modifier, state.release.notes) {
            Button(actions.installUpdate) { Text("Install") }
        }

        is UpdateState.Installing -> Step("Installing ${state.release.version}", modifier, picture = { Reel(null) })

        is UpdateState.Installed -> Step("Restart to finish", modifier, listOf("${state.release.version} is installed. It starts working after a restart.")) {
            Button(actions.restart) { Text("Restart now") }
        }

        is UpdateState.NeedsApk -> Step(
            if (state.crashed) "${state.release.version} didn't start" else "${state.release.version} needs a fresh install",
            modifier,
            listOf(
                (if (state.crashed) "Tapestry went back to ${BuildConfig.VERSION_NAME}. " else "It changes parts of the app that an update can't reach. ") +
                    "Download the APK and open it. Your cards and trips stay.",
            ) + state.release.notes,
        ) {
            Button({ links.openUri(state.release.url) }) { Text("Get the APK") }
        }

        is UpdateState.Failed -> Step(state.title, modifier, listOf(state.advice)) {
            Button(if (state.release == null) actions.checkForUpdate else actions.downloadUpdate) { Text("Try again") }
        }
    }
}

@Composable
private fun Resting(state: UpdateState, actions: Actions, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val status = when (state) {
                UpdateState.Checking -> "Looking for a newer version"
                UpdateState.UpToDate -> "You have the latest version"
                else -> "No news yet"
            }
            Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
            Text("You're on ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(actions.checkForUpdate, enabled = state != UpdateState.Checking) { Text("Check now") }
    }
}

@Composable
private fun Step(
    title: String,
    modifier: Modifier = Modifier,
    notes: List<String> = emptyList(),
    picture: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(4.dp)) {
        val margin = Modifier.padding(horizontal = 24.dp)
        Text(title, margin.semantics { heading(); liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
        notes.forEach { Text(it, margin, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (picture != null) Box(Modifier.padding(top = 8.dp)) { picture() }
        if (action != null) Box(margin.padding(top = 6.dp)) { action() }
    }
}

/** The kite reels itself in across a strip of sky. With no [progress] to show, it sways in the middle. */
@Composable
private fun Reel(progress: Float?, modifier: Modifier = Modifier) {
    val sky = MaterialTheme.sky
    val sway by rememberInfiniteTransition(label = "sway").animateFloat(
        SWAY_FROM,
        1 - SWAY_FROM,
        infiniteRepeatable(tween(SWAY_MILLIS), RepeatMode.Reverse),
        label = "sway",
    )
    Canvas(
        modifier.fillMaxWidth().height(104.dp).background(sky.sky).clipToBounds().semantics {
            progressBarRangeInfo = if (progress == null) ProgressBarRangeInfo.Indeterminate else ProgressBarRangeInfo(progress, 0f..1f)
        },
    ) {
        val kite = 92.dp.toPx()
        val string = Path().apply {
            moveTo(0f, size.height - 14.dp.toPx())
            quadraticTo(size.width * .55f, size.height + 2.dp.toPx(), size.width - kite * .56f, size.height * .8f)
        }
        val measure = PathMeasure().apply { setPath(string, false) }
        drawPath(string, sky.onSky.copy(alpha = .35f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        val reached = measure.length * (progress ?: sway)
        if (progress != null) {
            val done = Path().also { measure.getSegment(0f, reached, it, true) }
            drawPath(done, sky.onSky, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        val at = measure.getPosition(reached)
        drawIntoCanvas { Mascot.drawKite(it.nativeCanvas, at.x - kite * .46f, at.y - kite * .8f, kite, Mood.SOARING) }
    }
}

/** Offers the restart as soon as an update is in place. "Later" leaves the button in Settings and on the first screen. */
@Composable
internal fun RestartPrompt(state: UpdateState, restart: () -> Unit) {
    val installed = (state as? UpdateState.Installed)?.release ?: return
    var later by rememberSaveable(installed.version) { mutableStateOf(false) }
    if (later) return
    AlertDialog(
        onDismissRequest = { later = true },
        title = { Text("Restart into ${installed.version}?") },
        text = { Text("The update is installed. Tapestry closes and opens again by itself, and your cards and trips stay as they are.") },
        confirmButton = { Button(restart) { Text("Restart now") } },
        dismissButton = { TextButton({ later = true }) { Text("Later") } },
    )
}

private fun megabytes(bytes: Float) = String.format(Locale.ENGLISH, "%.1f MB", bytes / BYTES_PER_MB)

private val UpdateState.Failed.title get() = when (problem) {
    UpdateState.Problem.OFFLINE -> if (release == null) "Couldn't reach GitHub" else "The download stopped"
    UpdateState.Problem.NO_ANSWER -> "GitHub's answer made no sense"
    UpdateState.Problem.NOT_GENUINE -> "This update isn't genuine"
    UpdateState.Problem.NO_SPACE -> "Couldn't save the update"
}

private val UpdateState.Failed.advice get() = when (problem) {
    UpdateState.Problem.OFFLINE -> "Check your internet connection and try again."
    UpdateState.Problem.NO_ANSWER -> "Some networks show a sign-in page instead. Try another one, or try later."
    UpdateState.Problem.NOT_GENUINE -> "It isn't signed like the app you have, so it was deleted. Nothing changed."
    UpdateState.Problem.NO_SPACE -> "Your phone may be out of storage. Free some space and try again. Nothing changed."
}
