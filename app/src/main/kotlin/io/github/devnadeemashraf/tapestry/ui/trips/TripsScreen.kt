package io.github.devnadeemashraf.tapestry.ui.trips

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.TopUp
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.ActivityRow
import io.github.devnadeemashraf.tapestry.ui.common.CardPicker
import io.github.devnadeemashraf.tapestry.ui.common.ReadingWidth
import io.github.devnadeemashraf.tapestry.ui.common.long
import java.time.YearMonth

private enum class Show(val label: String) { ALL("All"), RIDES("Trips"), TOP_UPS("Top-ups") }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun TripsScreen(state: AppState, actions: Actions, openRide: (Ride) -> Unit) {
    var show by rememberSaveable { mutableStateOf(Show.ALL) }
    val card = state.selected
    Scaffold(
        topBar = {
            TopAppBar({
                Text("Trips", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.headlineSmall)
            }, actions = { CardPicker(state, actions) })
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (card == null || card.timeline.activities.isEmpty()) {
            Text(
                if (card == null) "Scan a card to see where it has been." else "No trips on this card yet. They appear after your next ride and scan.",
                Modifier.padding(padding).padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            return@Scaffold
        }
        val months = remember(card.timeline, show) {
            card.timeline.activities.asReversed()
                .filter { show == Show.ALL || (show == Show.RIDES && it is Ride) || (show == Show.TOP_UPS && it is TopUp) }
                .groupBy { YearMonth.from(it.at) }
        }
        LazyColumn(Modifier.padding(padding).widthIn(max = ReadingWidth).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "filters") {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
                    Show.entries.forEach { FilterChip(show == it, { show = it }, { Text(it.label) }) }
                }
            }
            if (months.isEmpty()) item {
                Text(
                    "No top-ups found yet. They show up when your balance rises between scans.",
                    Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            months.forEach { (month, activities) ->
                stickyHeader(key = month.toString()) {
                    val total = if (show == Show.TOP_UPS) activities.filterIsInstance<TopUp>().sumOf { it.amountPaise }
                    else activities.filterIsInstance<Ride>().sumOf { it.farePaise }
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 24.dp, vertical = 12.dp),
                        Arrangement.SpaceBetween,
                    ) {
                        Text(month.long(), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                        Text((if (show == Show.TOP_UPS) "+" else "") + rupees(total), style = MaterialTheme.typography.titleLarge)
                    }
                }
                itemsIndexed(activities, key = { _, activity -> activity.id }) { index, activity ->
                    ActivityRow(activity, card.timeline, state.today, index == activities.lastIndex, (activity as? Ride)?.let { { openRide(it) } })
                }
            }
        }
    }
}
