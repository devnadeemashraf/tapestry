package io.github.devnadeemashraf.tapestry.ui.settings

import android.content.ClipData
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.BuildConfig
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.presentation.AppState
import io.github.devnadeemashraf.tapestry.ui.card.CARD_RATIO
import io.github.devnadeemashraf.tapestry.ui.card.Kite
import io.github.devnadeemashraf.tapestry.ui.card.drawKite
import io.github.devnadeemashraf.tapestry.ui.common.Actions
import io.github.devnadeemashraf.tapestry.ui.update.UpdateSection
import io.github.devnadeemashraf.tapestry.updates.PROJECT_URL
import io.github.devnadeemashraf.tapestry.updates.UpdateState
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(state: AppState, update: UpdateState, report: List<String>, actions: Actions, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<TravelCard?>(null) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val links = LocalUriHandler.current
    // Decided once per visit, so the section never moves under the rider's finger.
    val newsFirst = rememberSaveable { update !is UpdateState.Idle && update !is UpdateState.Checking && update !is UpdateState.UpToDate }
    var copied by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                { Text("Settings", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            if (newsFirst) Updates(state, update, actions)
            Discount(state.discountPercent, actions.setDiscount)

            LowBalanceSettings(state, actions)

            if (state.cards.isNotEmpty()) Heading("Your cards")
            state.cards.forEach { card ->
                Item(card.nickname, "${if (card.sample) "Sample card" else card.product}, ending ${card.lastFour}", R.drawable.ic_next, "Edit card", leading = {
                    Box(Modifier.width(52.dp).aspectRatio(CARD_RATIO).clip(RoundedCornerShape(6.dp)).drawBehind { drawKite(Kite.of(card.kite)) })
                }) { editing = card }
            }
            if (state.cards.any {
                    it.sample
                }
            ) Item("Remove sample cards", "They also go away when you scan a real card", null, null) { actions.removeSamples() }

            if (!newsFirst) Updates(state, update, actions)

            Heading("Help and about")
            Item(
                if (copied) "Scan report copied" else "Copy scan report",
                if (report.isEmpty()) "Scan a card first. The report lists what it answered, without your card number or trips."
                else "What your card answered, without its number or your trips. Useful for a bug report.",
                R.drawable.ic_copy,
                "Copy",
                enabled = report.isNotEmpty(),
            ) {
                scope.launch {
                    val text = (
                        listOf("Tapestry ${BuildConfig.VERSION_NAME} on client ${BuildConfig.CLIENT_CODE}, Android ${android.os.Build.VERSION.RELEASE}") +
                            report
                        ).joinToString("\n")
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Tapestry scan report", text)))
                    copied = true
                }
            }
            Item("Source code and licences", "Opens GitHub in your browser", R.drawable.ic_open, "Open") { links.openUri(PROJECT_URL) }
            Text(
                "Your cards and trips stay on this phone. The app goes online only to look for its own updates on GitHub, and sends nothing about you. " +
                    "It only reads cards. It can't add money or pay at a gate. " +
                    "Independent project, not affiliated with RuPay, NPCI, any bank or any metro.",
                Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Signature()
        }
    }
    editing?.let { EditCard(it, actions) { editing = null } }
}

@Composable
private fun Discount(percent: Int, onChange: (Int) -> Unit) {
    var value by remember(percent) { mutableFloatStateOf(percent.toFloat()) }
    Heading("Card discount")
    Column(Modifier.padding(horizontal = 24.dp)) {
        Text(if (value < .5f) "Off" else "${value.roundToInt()}%", style = MaterialTheme.typography.displaySmall)
        Slider(
            value,
            { value = it },
            valueRange = 0f..30f,
            steps = 29,
            onValueChangeFinished = { onChange(value.roundToInt()) },
            modifier = Modifier.semantics { contentDescription = "Card discount percent" },
        )
        Text(
            "Used to estimate savings. Lucknow Metro takes 10% off with an NCMC card. Other metros differ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditCard(card: TravelCard, actions: Actions, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(card.nickname) }
    var kite by remember { mutableStateOf(Kite.of(card.kite)) }
    var confirming by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp), Arrangement.spacedBy(16.dp)) {
            Text("Card ending ${card.lastFour}", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(name, { name = it.take(24) }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
            Row(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp)) {
                Kite.entries.forEach {
                    val chosen = kite == it
                    Column(
                        Modifier.weight(1f).selectable(chosen, role = Role.RadioButton) { kite = it }.padding(vertical = 6.dp),
                        Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth()
                                .border(
                                    if (chosen) 3.dp else 0.dp,
                                    if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    RoundedCornerShape(12.dp),
                                )
                                .padding(5.dp).aspectRatio(CARD_RATIO).clip(RoundedCornerShape(8.dp)).drawBehind { drawKite(it) },
                        )
                        Text(it.title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Row(Modifier.fillMaxWidth()) {
                TextButton({
                    confirming = true
                }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Remove card") }
                Spacer(Modifier.weight(1f))
                Button({ actions.restyle(card.id, name, kite.ordinal); onDismiss() }) { Text("Save") }
            }
        }
    }
    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text("Remove ${card.nickname}?") },
        text = { Text("Its trip history is deleted from this phone. The card only remembers its latest trips, so older ones can't be recovered.") },
        confirmButton = { TextButton({ actions.removeCard(card.id); confirming = false; onDismiss() }) { Text("Remove card") } },
        dismissButton = { TextButton({ confirming = false }) { Text("Keep it") } },
    )
}

@Composable
private fun Updates(state: AppState, update: UpdateState, actions: Actions) {
    Heading("Updates")
    UpdateSection(update, actions)
    SwitchItem(
        "Look for updates",
        "When you open the app. Nothing downloads until you say so.",
        state.checksForUpdates,
        actions.setUpdateChecks,
    )
}

/** Which version this is and who made it. */
@Composable
private fun Signature() {
    Text(
        "Version ${BuildConfig.VERSION_NAME}\nMade by Nadeem Ashraf",
        Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun SwitchItem(title: String, note: String, on: Boolean, onChange: (Boolean) -> Unit) = ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(note) },
    trailingContent = { Switch(on, null) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange).padding(horizontal = 8.dp),
)

@Composable
internal fun Heading(text: String) =
    Text(text, Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 6.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
internal fun Item(
    title: String,
    note: String,
    icon: Int?,
    action: String?,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) = ListItem(
    headlineContent = { Text(title) },
    supportingContent = { Text(note) },
    leadingContent = leading,
    trailingContent = icon?.let { { Icon(painterResource(it), null, Modifier.size(24.dp)) } },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(enabled, onClickLabel = action, onClick = onClick).padding(horizontal = 8.dp),
)
