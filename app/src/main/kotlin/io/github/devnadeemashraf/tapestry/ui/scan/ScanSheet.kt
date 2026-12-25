package io.github.devnadeemashraf.tapestry.ui.scan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.presentation.NfcStatus
import io.github.devnadeemashraf.tapestry.presentation.ScanState
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.common.plural
import io.github.devnadeemashraf.tapestry.ui.theme.sky

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScanSheet(scan: ScanState, nfc: NfcStatus, state: AppState, actions: Actions) {
    ModalBottomSheet(actions.closeScan, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ScanSheetContent(scan, nfc, state, actions)
    }
}

@Composable
internal fun ScanSheetContent(scan: ScanState, nfc: NfcStatus, state: AppState, actions: Actions) {
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        Arrangement.spacedBy(10.dp),
        Alignment.CenterHorizontally,
    ) {
        when {
            scan is ScanState.Done -> {
                Sign(R.drawable.ic_check, MaterialTheme.colorScheme.tertiary)
                val card = state.cards.firstOrNull { it.id == scan.outcome.cardId }
                val balance = card?.balancePaise
                Title(if (balance != null) rupees(balance) else "Card read")
                Note(summary(scan, balance != null))
                Action("Done", actions.closeScan)
            }
            scan is ScanState.Failed -> {
                Sign(R.drawable.ic_error, MaterialTheme.colorScheme.error)
                when (scan.reason) {
                    ScanState.Reason.MOVED -> { Title("The card moved"); Note("Hold it still against the phone for about two seconds.") }
                    ScanState.Reason.NOT_NCMC -> {
                        Title("Not a travel card")
                        Note("Tapestry reads RuPay cards with the NCMC travel wallet. This card doesn't have one, or hasn't used it yet.")
                    }
                    ScanState.Reason.UNREADABLE -> {
                        Title("Couldn't read this card"); Note("It answered in a way Tapestry doesn't know yet. Settings has a scan report you can share.")
                    }
                }
                Action("Try again", actions.scan)
            }
            nfc == NfcStatus.MISSING -> {
                Sign(R.drawable.ic_error, MaterialTheme.colorScheme.error); Title("No NFC on this phone"); Note("Reading a card needs a phone with NFC.")
                Action("Close", actions.closeScan)
            }
            nfc == NfcStatus.OFF -> {
                Sign(R.drawable.ic_contactless); Title("NFC is off"); Note("Turn it on, then come back and tap your card.")
                Action("Open NFC settings", actions.openNfcSettings)
            }
            scan == ScanState.Reading -> {
                CircularProgressIndicator(Modifier.size(56.dp).padding(4.dp)); Title("Reading your card"); Note("Keep it against the phone.")
            }
            else -> {
                Sign(R.drawable.ic_contactless); Title("Hold your card to the phone")
                Note("Place it flat on the back, near the camera. Added money in your bank's app? Update the card there first, then scan it here.")
            }
        }
    }
}

private fun summary(scan: ScanState.Done, balanceKnown: Boolean): String {
    val change = scan.outcome.balanceChangePaise
    val taps = scan.outcome.newTaps
    return when {
        !balanceKnown -> "The trips were saved, but the balance was not readable."
        scan.outcome.isNew -> "Card added with ${plural(taps, "gate tap")} from its history."
        change != null && change > 0 -> "Up ${rupees(change)} since your last scan."
        change != null && change < 0 -> "Down ${rupees(-change)} since your last scan."
        else -> "No change since your last scan."
    }
}

@Composable private fun Sign(icon: Int, tint: Color = MaterialTheme.sky.thread) =
    Icon(painterResource(icon), null, Modifier.size(56.dp), tint = tint)

@Composable private fun Title(
    text: String,
) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)

@Composable private fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)

@Composable private fun Action(text: String, onClick: () -> Unit) = Button(onClick, Modifier.fillMaxWidth().padding(top = 12.dp)) { Text(text) }
