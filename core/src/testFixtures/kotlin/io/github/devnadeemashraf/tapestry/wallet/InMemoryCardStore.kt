package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A fast [CardStore] for tests. Held to the same contract as the real one. */
class InMemoryCardStore : CardStore {
    private val saved = MutableStateFlow(linkedMapOf<String, StoredCard>())
    override val tags = MutableStateFlow(emptyMap<Gate, String>())
    override val cards = saved.map { all -> all.values.sortedBy { it.card.sample } }

    override suspend fun find(cardId: String) = saved.value[cardId]?.card
    override suspend fun count() = saved.value.size

    override suspend fun save(card: CardRecord, taps: List<CardTap>): Int {
        val old = saved.value[card.id]?.taps.orEmpty()
        val known = old.map(::key).toSet()
        val new = taps.distinctBy(::key).filter { key(it) !in known }
        change { it[card.id] = StoredCard(card, old + new) }
        return new.size
    }

    override suspend fun restyle(cardId: String, nickname: String, kite: Int) = change { all ->
        all.computeIfPresent(cardId) { _, saved -> saved.copy(card = saved.card.copy(nickname = nickname, kite = kite)) }
    }

    override suspend fun remove(cardId: String) = change { it.remove(cardId) }
    override suspend fun removeSamples() = change { all -> all.values.removeIf { it.card.sample } }
    override suspend fun tag(gate: Gate, name: String) = tags.update { it + (gate to name) }
    override suspend fun untag(gate: Gate) = tags.update { it - gate }

    private fun key(tap: CardTap) = listOf(tap.at, tap.operator, tap.terminal, tap.kind)
    private fun change(block: (LinkedHashMap<String, StoredCard>) -> Unit) = saved.update { LinkedHashMap(it).also(block) }
}

class InMemorySettings(discount: Int = Settings.DEFAULT_DISCOUNT) : Settings {
    override val discountPercent = MutableStateFlow(discount)
    override suspend fun setDiscount(percent: Int) { discountPercent.value = percent.coerceIn(Settings.DISCOUNT_RANGE) }
    override val lowBalance = MutableStateFlow(LowBalance())
    override suspend fun setLowBalance(choice: LowBalance) {
        lowBalance.value = choice.copy(trips = choice.trips.coerceIn(LowBalance.TRIPS_RANGE))
    }
    override val warnings = MutableStateFlow(emptySet<String>())
    override suspend fun setWarnings(keys: Set<String>) { warnings.value = keys }
    override val checksForUpdates = MutableStateFlow(true)
    override suspend fun setChecksForUpdates(on: Boolean) { checksForUpdates.value = on }
    override suspend fun cardSecret() = ByteArray(32) { 7 }
}
