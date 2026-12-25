package io.github.devnadeemashraf.tapestry.ui.common

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.presentation.AppState

/** Shows which card a screen is about, and switches it when there is more than one. */
@Composable
internal fun CardPicker(state: AppState, actions: Actions) {
    val card = state.selected ?: return
    val label = if (card.sample) "Sample: ${card.nickname}" else card.nickname
    if (state.cards.size < 2) {
        if (card.sample) Text(label, Modifier.padding(end = 24.dp), style = MaterialTheme.typography.labelLarge)
        return
    }
    var open by remember { mutableStateOf(false) }
    TextButton({ open = true }) {
        Text(label)
        Icon(painterResource(R.drawable.ic_drop), "Switch card")
    }
    DropdownMenu(open, { open = false }) {
        state.cards.forEach {
            DropdownMenuItem(
                text = { Text("${it.nickname}, ${it.lastFour}") },
                onClick = { actions.select(it.id); open = false },
                trailingIcon = { if (it.id == card.id) Icon(painterResource(R.drawable.ic_check), "Selected") },
            )
        }
    }
}
