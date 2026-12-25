package io.github.devnadeemashraf.tapestry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.ncmc.CardChannel
import io.github.devnadeemashraf.tapestry.ncmc.NcmcReader
import io.github.devnadeemashraf.tapestry.ncmc.NotNcmcException
import io.github.devnadeemashraf.tapestry.wallet.ScanOutcome
import io.github.devnadeemashraf.tapestry.wallet.Settings
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NfcStatus { READY, OFF, MISSING }

sealed interface ScanState {
    data object Hidden : ScanState
    data object Waiting : ScanState
    data object Reading : ScanState
    data class Done(val outcome: ScanOutcome) : ScanState
    data class Failed(val reason: Reason) : ScanState

    enum class Reason { MOVED, NOT_NCMC, UNREADABLE }
}

data class AppState(
    val loading: Boolean = true,
    val cards: List<TravelCard> = emptyList(),
    val selectedId: String? = null,
    val discountPercent: Int = Settings.DEFAULT_DISCOUNT,
    val tags: Map<Gate, String> = emptyMap(),
    val today: LocalDate = LocalDate.MIN,
) {
    val selected: TravelCard? get() = cards.firstOrNull { it.id == selectedId } ?: cards.firstOrNull()
}

class AppViewModel(
    private val wallet: Wallet,
    private val settings: Settings,
    val stations: StationBook,
    private val now: () -> LocalDateTime,
    private val reader: NcmcReader = NcmcReader(now),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val selectedId = MutableStateFlow<String?>(null)
    private val _scan = MutableStateFlow<ScanState>(ScanState.Hidden)
    val scan: StateFlow<ScanState> = _scan
    private val _nfc = MutableStateFlow(NfcStatus.READY)
    val nfc: StateFlow<NfcStatus> = _nfc
    private val _report = MutableStateFlow<List<String>>(emptyList())

    /** What the last scan sent and got back, by size and status only. */
    val report: StateFlow<List<String>> = _report

    val state: StateFlow<AppState> = combine(
        wallet.cards,
        wallet.stationNames,
        settings.discountPercent,
        selectedId,
    ) { cards, tags, discount, selected ->
        AppState(false, cards, selected, discount, tags, now().toLocalDate())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    fun setNfc(status: NfcStatus) { _nfc.value = status }
    fun select(cardId: String) { selectedId.value = cardId }
    fun openScan() { _scan.value = ScanState.Waiting }
    fun closeScan() { _scan.value = ScanState.Hidden }

    fun onCard(channel: CardChannel, close: () -> Unit) {
        if (_scan.value == ScanState.Reading) return close()
        _scan.value = ScanState.Reading
        viewModelScope.launch(io) {
            _scan.value = try {
                val snapshot = reader.read(channel)
                _report.value = snapshot.diagnostics + "Taps found: ${snapshot.taps.size}" +
                    "Balance found: ${snapshot.balancePaise != null}"
                val outcome = wallet.record(snapshot)
                selectedId.value = outcome.cardId
                ScanState.Done(outcome)
            } catch (e: CancellationException) {
                throw e
            } catch (e: NotNcmcException) {
                _report.value = e.diagnostics + "Stopped: ${e.message}"
                ScanState.Failed(ScanState.Reason.NOT_NCMC)
            } catch (e: IOException) { // includes TagLostException
                ScanState.Failed(ScanState.Reason.MOVED)
            } catch (e: SecurityException) { // Android: the tag left and came back mid-read
                ScanState.Failed(ScanState.Reason.MOVED)
            } catch (e: Exception) {
                _report.update { it + "Stopped: ${e.javaClass.simpleName}" }
                ScanState.Failed(ScanState.Reason.UNREADABLE)
            } finally {
                close()
            }
        }
    }

    fun addSamples() = run { wallet.addSamples() }
    fun removeSamples() = run { wallet.removeSamples() }
    fun removeCard(id: String) = run { wallet.remove(id) }
    fun restyle(id: String, nickname: String, kite: Int) = run { wallet.restyle(id, nickname, kite) }
    fun setDiscount(percent: Int) = run { settings.setDiscount(percent) }
    fun nameStation(gate: Gate, name: String) = run { wallet.nameStation(gate, name) }

    private fun run(block: suspend () -> Unit) { viewModelScope.launch { block() } }
}
