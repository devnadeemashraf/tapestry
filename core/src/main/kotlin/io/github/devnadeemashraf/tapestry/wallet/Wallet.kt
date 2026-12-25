package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.domain.Timeline
import io.github.devnadeemashraf.tapestry.domain.TimelineBuilder
import io.github.devnadeemashraf.tapestry.ncmc.CardSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/** A saved card together with everything worked out from its taps. */
data class TravelCard(
    val id: String,
    val lastFour: String,
    val product: String,
    val nickname: String,
    val kite: Int,
    val expiry: LocalDate?,
    val balancePaise: Long?,
    val scannedAt: LocalDateTime,
    val sample: Boolean,
    val timeline: Timeline,
)

data class ScanOutcome(val cardId: String, val isNew: Boolean, val newTaps: Int, val balanceChangePaise: Long?)

/** What the rider can do with their cards. */
class Wallet(
    private val store: CardStore,
    private val settings: Settings,
    private val stations: StationBook,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val now: () -> LocalDateTime,
) {
    val stationNames: Flow<Map<Gate, String>> = store.tags

    val cards: Flow<List<TravelCard>> = combine(store.cards, store.tags) { cards, tags ->
        val builder = TimelineBuilder { stations.name(it, tags) }
        cards.map { (card, taps) -> card.with(builder.build(taps, card.balancePaise, card.scannedAt)) }
    }.flowOn(dispatcher)

    suspend fun record(snapshot: CardSnapshot): ScanOutcome {
        val id = fingerprint(snapshot.pan)
        val existing = store.find(id)
        store.removeSamples()
        val card = CardRecord(
            id = id,
            lastFour = snapshot.pan.takeLast(4),
            product = snapshot.product,
            nickname = existing?.nickname ?: DEFAULT_NAME,
            kite = existing?.kite ?: (store.count() % KITES),
            expiry = snapshot.expiry ?: existing?.expiry,
            // An unreadable balance must not look like a fresh one, so it replaces the old value.
            balancePaise = snapshot.balancePaise,
            scannedAt = now().withNano(0),
        )
        val added = store.save(card, snapshot.taps)
        val change = existing?.balancePaise?.let { old -> snapshot.balancePaise?.minus(old) }
        return ScanOutcome(id, existing == null, added, change)
    }

    suspend fun addSamples() {
        if (store.count() > 0) return
        SampleData.cards(now().toLocalDate()).forEach { (card, taps) -> store.save(card, taps) }
    }

    suspend fun removeSamples() = store.removeSamples()

    suspend fun remove(cardId: String) = store.remove(cardId)

    suspend fun restyle(cardId: String, nickname: String, kite: Int) =
        store.restyle(cardId, nickname.trim().ifEmpty { DEFAULT_NAME }, kite)

    /** A blank [name] forgets the station. */
    suspend fun nameStation(gate: Gate, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) store.untag(gate) else store.tag(gate, clean)
    }

    private suspend fun fingerprint(pan: String): String = Mac.getInstance("HmacSHA256").run {
        init(SecretKeySpec(settings.cardSecret(), algorithm))
        doFinal(pan.toByteArray()).take(16).joinToString("") { "%02x".format(it) }
    }

    private fun CardRecord.with(timeline: Timeline) =
        TravelCard(id, lastFour, product, nickname, kite, expiry, balancePaise, scannedAt, sample, timeline)

    companion object {
        /** How many card designs there are. */
        const val KITES = 4
        const val DEFAULT_NAME = "Metro card"
    }
}
