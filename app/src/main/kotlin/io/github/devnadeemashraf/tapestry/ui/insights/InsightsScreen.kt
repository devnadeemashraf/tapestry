package io.github.devnadeemashraf.tapestry.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.Insights
import io.github.devnadeemashraf.tapestry.domain.MonthInsight
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.CardPicker
import io.github.devnadeemashraf.tapestry.ui.common.ReadingWidth
import io.github.devnadeemashraf.tapestry.ui.common.long
import io.github.devnadeemashraf.tapestry.ui.common.plural
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InsightsScreen(state: AppState, actions: Actions, openSettings: () -> Unit) {
    val card = state.selected
    Scaffold(
        topBar = {
            TopAppBar({
                Text("Insights", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.headlineSmall)
            }, actions = { CardPicker(state, actions) })
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        if (card == null || card.timeline.rides.isEmpty()) {
            Text(
                "Your spending appears here once a card has trips on it.",
                Modifier.padding(padding).padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
            return@Scaffold
        }
        Report(card, state, openSettings, Modifier.padding(padding))
    }
}

@Composable
private fun Report(card: TravelCard, state: AppState, openSettings: () -> Unit, modifier: Modifier = Modifier) {
    val months = remember(card.timeline, state.today) { Insights.months(card.timeline, state.today) }
    var back by rememberSaveable(card.id) { mutableIntStateOf(0) }
    val month = months[(months.lastIndex - back).coerceIn(months.indices)]
    val insight = remember(card.timeline, month, state.discountPercent, state.today) {
        Insights.month(card.timeline, month, state.today, state.discountPercent)
    }
    Column(modifier.widthIn(max = ReadingWidth).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(month.long(), Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            IconButton({ back++ }, enabled = month != months.first()) { Icon(painterResource(R.drawable.ic_prev), "Previous month") }
            IconButton({ back-- }, enabled = back > 0) { Icon(painterResource(R.drawable.ic_next), "Next month") }
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(rupees(insight.spentPaise), style = MaterialTheme.typography.displayMedium)
            Text(
                "spent on ${plural(insight.rides, "trip")}" + if (insight.rides > 0) ", ${rupees(insight.averagePaise)} each on average" else "",
                style = MaterialTheme.typography.bodyLarge,
            )
            comparison(insight, month == months.last())?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (insight.missingPaise > 0) Text(
                "Plus ${rupees(insight.missingPaise)} on trips the card no longer lists. Scan more often to catch them all.",
                Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MonthThread(insight, Modifier.padding(top = 20.dp))
        }

        Savings(card, state, insight, openSettings)

        if (insight.rides > 0) {
            Heading("By day of the week")
            WeekdayBars(insight.byWeekday, Modifier.padding(horizontal = 24.dp))
        }
        Heading("Where you ride most")
        if (insight.routes.isEmpty()) Text(
            "Name the stations on a trip and your regular routes show up here.",
            Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyLarge,
        ) else insight.routes.take(5).forEach {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${it.from} and ${it.to}", style = MaterialTheme.typography.titleMedium)
                    Text(plural(it.rides, "trip"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(rupees(it.spentPaise), Modifier.padding(start = 16.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

private fun comparison(insight: MonthInsight, current: Boolean): String? {
    val before = insight.previousToDatePaise ?: return null
    val name = insight.month.minusMonths(1).month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val gap = insight.spentPaise - before
    val by = if (current) " by this day" else ""
    return if (gap == 0L) "The same as $name$by" else "${rupees(abs(gap))} ${if (gap < 0) "less" else "more"} than $name$by"
}

@Composable
private fun Savings(card: TravelCard, state: AppState, insight: MonthInsight, openSettings: () -> Unit) {
    val sky = MaterialTheme.sky
    Column(Modifier.fillMaxWidth().padding(top = 32.dp).background(sky.saved).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp)) {
        if (state.discountPercent == 0) {
            Text("Savings are off", style = MaterialTheme.typography.headlineSmall, color = sky.onSaved)
            Text("Set your card's discount to see what it saves you.", style = MaterialTheme.typography.bodyLarge, color = sky.onSaved)
        } else {
            Text(
                "${rupees(Insights.lifetimeSaved(card.timeline, state.discountPercent))} saved so far",
                style = MaterialTheme.typography.headlineMedium,
                color = sky.onSaved,
            )
            Text(
                "${rupees(insight.savedPaise)} of it in ${insight.month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}. " +
                    "Estimated from the fares you paid, assuming a ${state.discountPercent}% card discount.",
                style = MaterialTheme.typography.bodyLarge,
                color = sky.onSaved,
            )
        }
        TextButton(openSettings, Modifier.align(Alignment.End), colors = ButtonDefaults.textButtonColors(contentColor = sky.onSaved)) {
            Text("Change discount")
        }
    }
}

@Composable
private fun Heading(text: String) =
    Text(text, Modifier.padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 10.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
