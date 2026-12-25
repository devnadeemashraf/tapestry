package io.github.devnadeemashraf.tapestry.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.mascot.Mascot
import io.github.devnadeemashraf.tapestry.mood.Mood
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.wallet.LowBalance
import kotlin.math.roundToInt

/** The kite shows the mood that the chosen number brings on. */
@Composable
internal fun LowBalanceSettings(state: AppState, actions: Actions) {
    var value by remember(state.lowBalance.trips) { mutableFloatStateOf(state.lowBalance.trips.toFloat()) }
    val trips = value.roundToInt()
    val nervous = trips > LowBalance.TRIPS_RANGE.first
    val effect = if (nervous) "Your kite gets nervous then, and angry at 2." else "Your kite goes straight to angry."

    Heading("Low balance")
    Column(Modifier.padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Warn me at $trips trips", style = MaterialTheme.typography.titleMedium)
                Text(
                    effect,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Portrait(if (nervous) Mood.NERVOUS else Mood.ANGRY, trips)
        }
        Slider(
            value,
            { value = it },
            valueRange = LowBalance.TRIPS_RANGE.first.toFloat()..LowBalance.TRIPS_RANGE.last.toFloat(),
            steps = LowBalance.TRIPS_RANGE.last - LowBalance.TRIPS_RANGE.first - 1,
            onValueChangeFinished = { actions.setWarnAt(trips) },
            modifier = Modifier.semantics {
                contentDescription = "Trips left that count as low"
                stateDescription = "$trips trips"
            },
        )
    }
    SwitchItem("Notify me", "In the daytime, worked out from your last scan and how often you ride", state.warns, actions.setAlerts)
    actions.addWidget?.let {
        Item("Add the kite to your home screen", "A widget with your balance and its mood", R.drawable.ic_next, "Add widget", onClick = it)
    }
}

/** Decoration. The words beside it say the same. */
@Composable
private fun Portrait(mood: Mood, tripsLeft: Int, modifier: Modifier = Modifier) {
    Canvas(
        modifier.size(88.dp).clip(RoundedCornerShape(20.dp)).background(Color(Mascot.look(mood).sky)),
    ) {
        drawIntoCanvas { Mascot.draw(it.nativeCanvas, 0f, 0f, size.width, mood, tripsLeft) }
    }
}
