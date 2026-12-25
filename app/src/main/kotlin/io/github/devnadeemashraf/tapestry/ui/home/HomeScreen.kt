package io.github.devnadeemashraf.tapestry.ui.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.mood.Moods
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.presentation.NfcStatus
import io.github.devnadeemashraf.tapestry.ui.card.CARD_RATIO
import io.github.devnadeemashraf.tapestry.ui.card.CardDeck
import io.github.devnadeemashraf.tapestry.ui.card.CardEdge
import io.github.devnadeemashraf.tapestry.ui.card.CardShadow
import io.github.devnadeemashraf.tapestry.ui.card.Kite
import io.github.devnadeemashraf.tapestry.ui.card.drawKite
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.ActivityRow
import io.github.devnadeemashraf.tapestry.ui.common.DeckWidth
import io.github.devnadeemashraf.tapestry.ui.common.ReadingWidth
import io.github.devnadeemashraf.tapestry.ui.common.SKY_BELOW_CARD
import io.github.devnadeemashraf.tapestry.ui.common.clock
import io.github.devnadeemashraf.tapestry.ui.common.friendly
import io.github.devnadeemashraf.tapestry.ui.common.plural
import io.github.devnadeemashraf.tapestry.ui.common.threadFromCard
import io.github.devnadeemashraf.tapestry.ui.theme.Ink
import io.github.devnadeemashraf.tapestry.ui.theme.Marigold
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.wallet.TravelCard

@Composable
internal fun HomeScreen(
    state: AppState,
    nfc: NfcStatus,
    update: UpdateState,
    justUpdated: Boolean,
    actions: Actions,
    openSettings: () -> Unit,
    openTrips: () -> Unit,
    openRide: (Ride) -> Unit,
) {
    val card = state.selected
    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { padding ->
        if (state.loading) return@Scaffold
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            // With room to spare, the balance moves up beside the card and the trips get the space below.
            val wide = maxWidth >= WideFrom
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item(key = "sky") {
                    Sky(openSettings, wide, { HomeNotice(state, update, justUpdated, actions, openSettings) }) {
                        if (card == null) BlankCard()
                        else {
                            CardDeck(state.cards, card, actions.select, Modifier.widthIn(max = DeckWidth))
                            if (wide) BalanceBeside(card, state, actions.scan)
                        }
                    }
                }
                when {
                    card == null -> item(key = "welcome") { Welcome(nfc, actions) }
                    wide -> item(key = "thread") { Spacer(Modifier.fillMaxWidth().height(40.dp).threadFromCard(card.id, DeckStart)) }
                    else -> item(key = "balance") { BalanceBelow(card, state, actions.scan) }
                }
                if (card != null) recentTrips(card, state, openTrips, openRide)
            }
        }
    }
}

private val WideFrom = 700.dp
private val DeckStart = 40.dp

private fun LazyListScope.recentTrips(card: TravelCard, state: AppState, openTrips: () -> Unit, openRide: (Ride) -> Unit) {
    val recent = card.timeline.activities.asReversed().take(5)
    itemsIndexed(recent, key = { _, activity -> activity.id }) { index, activity ->
        ActivityRow(
            activity,
            card.timeline,
            state.today,
            index == recent.lastIndex,
            (activity as? Ride)?.let { { openRide(it) } },
            Modifier.widthIn(max = ReadingWidth),
        )
    }
    item(key = "more") {
        if (recent.isEmpty()) Text(
            "No trips on this card yet. They appear after your next ride and scan.",
            Modifier.padding(start = 56.dp, end = 24.dp, top = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
        ) else TextButton(openTrips, Modifier.padding(start = 44.dp, top = 4.dp)) { Text("See all trips") }
    }
}

@Composable
private fun Sky(openSettings: () -> Unit, wide: Boolean, notice: @Composable () -> Unit, content: @Composable () -> Unit) {
    val sky = MaterialTheme.sky
    Column(
        Modifier.fillMaxWidth().background(sky.sky).statusBarsPadding().padding(bottom = SKY_BELOW_CARD.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tapestry", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall, color = sky.onSky)
            IconButton(openSettings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = sky.onSky) }
        }
        notice()
        // Side by side when wide. On a phone the deck is the only child, so it sits in the middle.
        Row(
            if (wide) Modifier.fillMaxWidth().padding(start = DeckStart, end = 24.dp, top = 36.dp)
            else Modifier.padding(start = 30.dp, end = 30.dp, top = 44.dp),
            Arrangement.spacedBy(48.dp),
            Alignment.CenterVertically,
        ) { content() }
    }
}

@Composable
private fun BalanceBelow(card: TravelCard, state: AppState, scan: () -> Unit) = Balance(
    card,
    state,
    scan,
    MaterialTheme.colorScheme.onSurface,
    MaterialTheme.colorScheme.onSurfaceVariant,
    MaterialTheme.colorScheme.error,
    ButtonDefaults.buttonColors(),
    Modifier.fillMaxWidth().threadFromCard(card.id).padding(start = 24.dp, end = 56.dp, top = 22.dp, bottom = 52.dp),
)

@Composable
private fun BalanceBeside(card: TravelCard, state: AppState, scan: () -> Unit) = MaterialTheme.sky.onSky.let { white ->
    Balance(card, state, scan, white, white, white, ButtonDefaults.buttonColors(Marigold, Ink), Modifier)
}

@Composable
private fun Balance(
    card: TravelCard,
    state: AppState,
    scan: () -> Unit,
    ink: Color,
    quiet: Color,
    warning: Color,
    button: ButtonColors,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        val balance = card.balancePaise
        if (balance == null) {
            Text("Balance not readable", style = MaterialTheme.typography.headlineMedium, color = ink)
            Text("The card answered but did not share its balance. Try scanning again.", style = MaterialTheme.typography.bodyLarge, color = ink)
        } else {
            val shown by animateIntAsState(balance.toInt(), tween(600), label = "balance")
            Text(rupees(shown.toLong()), style = MaterialTheme.typography.displayLarge, color = ink, maxLines = 1)
            state.tripsLeft(card)?.let { left ->
                Text(
                    when {
                        left > 0 -> "About ${plural(left, "more trip")}"
                        Moods.isSurelyEmpty(card) -> "Not enough for a usual trip"
                        else -> "Probably not enough for a usual trip"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (left <= FEW_TRIPS) warning else ink,
                )
            }
        }
        val transit = card.timeline.inTransit
        Text(
            if (transit != null) "On a trip since ${transit.since.clock()}" + (transit.from.name?.let { " from $it" } ?: "")
            else "Scanned ${card.scannedAt.friendly(state.today).replaceFirstChar { it.lowercase() }}",
            style = MaterialTheme.typography.bodyMedium,
            color = quiet,
        )
        Button(scan, Modifier.padding(top = 14.dp), colors = button, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
            Icon(painterResource(R.drawable.ic_contactless), null, Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(if (card.sample) "Scan your card" else "Refresh balance")
        }
    }
}

private const val FEW_TRIPS = 2

/** An unpainted kite waiting for a card. */
@Composable
private fun BlankCard() {
    Box(Modifier.widthIn(max = DeckWidth).fillMaxWidth().aspectRatio(CARD_RATIO).graphicsLayer { rotationZ = -3f }) {
        val spatial = Modifier.graphicsLayer { rotationX = 8f; cameraDistance = 14f * density }
        CardShadow(0f, 8f)
        CardEdge(Kite.GULABI, 0f, 8f, spatial)
        Box(spatial.fillMaxSize().clip(RoundedCornerShape(20.dp)).drawBehind { drawKite(Kite.GULABI) }.padding(20.dp)) {
            Text("Your card\ngoes here", style = MaterialTheme.typography.titleLarge, color = Kite.GULABI.ink)
        }
    }
}

@Composable
private fun Welcome(nfc: NfcStatus, actions: Actions) {
    Column(Modifier.padding(24.dp).padding(top = 8.dp).widthIn(max = 520.dp), Arrangement.spacedBy(12.dp)) {
        Text("Tap your metro card to begin", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(
            when (nfc) {
                NfcStatus.READY -> "Hold any RuPay NCMC card flat against the back of your phone. You'll see its balance, trips and what you've spent."
                NfcStatus.OFF -> "NFC is off. Turn it on so your phone can read the card."
                NfcStatus.MISSING -> "This phone has no NFC, so it can't read cards. You can still look around with sample cards."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
            when (nfc) {
                NfcStatus.READY -> Button(actions.scan) { Text("Scan card") }
                NfcStatus.OFF -> Button(actions.openNfcSettings) { Text("Turn on NFC") }
                NfcStatus.MISSING -> Unit
            }
            FilledTonalButton(actions.addSamples) { Text("Try sample cards") }
        }
        Text(
            "Your card data stays on this phone. Tapestry only goes online to look for its own updates.",
            Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
