package io.github.devnadeemashraf.tapestry.ui.trips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.Insights
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.domain.Stop
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.clock
import io.github.devnadeemashraf.tapestry.ui.common.friendly
import io.github.devnadeemashraf.tapestry.ui.common.rideTitle
import io.github.devnadeemashraf.tapestry.ui.common.short
import java.time.Duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripSheet(ride: Ride, state: AppState, stations: StationBook, actions: Actions, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        TripSheetContent(ride, state, stations, actions)
    }
}

@Composable
internal fun TripSheetContent(ride: Ride, state: AppState, stations: StationBook, actions: Actions, initialNaming: Stop? = null) {
    var naming by remember { mutableStateOf(initialNaming) }
    val stop = naming
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
        if (stop != null) StationPicker(
            stop,
            stations,
            state,
            onPick = { actions.nameStation(stop.gate, it); naming = null },
            onCancel = { naming = null },
        ) else {
            Text(rideTitle(ride), Modifier.padding(horizontal = 24.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(
                listOfNotNull(stations.operatorName(ride.to.gate.operator), ride.at.toLocalDate().friendly(state.today)).joinToString(", "),
                Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
                Fact("Fare", rupees(ride.farePaise))
                val saved = Insights.saved(ride.farePaise, state.discountPercent)
                if (saved > 0) Fact("Saved, estimated", rupees(saved))
                ride.balanceAfterPaise?.let { Fact("Balance after", rupees(it)) }
                ride.enteredAt?.let { Fact("Time inside", Duration.between(it, ride.at).short()) }
            }
            HorizontalDivider(Modifier.padding(horizontal = 24.dp))
            ride.from?.let { StopItem("In at ${ride.enteredAt?.clock()}", it) { naming = it } }
            StopItem("Out at ${ride.at.clock()}", ride.to) { naming = ride.to }
        }
    }
}

@Composable
private fun Fact(label: String, value: String) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Text(value, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun StopItem(time: String, stop: Stop, onClick: () -> Unit) = ListItem(
    headlineContent = { Text(stop.name ?: "Name this station") },
    overlineContent = { Text(time) },
    trailingContent = { Icon(painterResource(R.drawable.ic_tag), null) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClickLabel = "Change station name", onClick = onClick).padding(horizontal = 8.dp),
)

@Composable
private fun ColumnScope.StationPicker(stop: Stop, stations: StationBook, state: AppState, onPick: (String) -> Unit, onCancel: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val suggestion = remember(stop) { stations.suggest(stop.gate, state.tags) }
    val matches = remember(query) { stations.choices(stop.gate.operator).filter { it.contains(query.trim(), ignoreCase = true) } }
    Column(Modifier.padding(horizontal = 24.dp)) {
        Text("Which station is this?", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        Text("Every trip through this gate will use the name.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            query,
            { query = it },
            Modifier.fillMaxWidth().padding(top = 16.dp),
            label = { Text("Search or type a name") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (query.isNotBlank()) onPick(query) }),
        )
    }
    LazyColumn(Modifier.heightIn(max = 340.dp).padding(top = 8.dp)) {
        if (query.isBlank() && suggestion != null) item {
            StationItem(suggestion, "You named a gate next to this one") { onPick(suggestion) }
        }
        items(matches) { name -> if (name != suggestion || query.isNotBlank()) StationItem(name, null) { onPick(name) } }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), Arrangement.End, Alignment.CenterVertically) {
        if (stop.gate in state.tags) {
            TextButton({ onPick("") }) { Text("Remove name") }
            Spacer(Modifier.weight(1f))
        }
        TextButton(onCancel) { Text("Cancel") }
        Spacer(Modifier.width(8.dp))
        Button({ onPick(query) }, enabled = query.isNotBlank()) { Text("Use this name") }
    }
}

@Composable
private fun StationItem(name: String, note: String?, onClick: () -> Unit) = ListItem(
    headlineContent = { Text(name) },
    supportingContent = note?.let { { Text(it) } },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 8.dp),
)
