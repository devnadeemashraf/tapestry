package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow

/** A card as it is saved. [id] is a keyed hash, so the card number itself never gets this far. */
data class CardRecord(
    val id: String,
    val lastFour: String,
    val product: String,
    val nickname: String,
    val kite: Int,
    val expiry: LocalDate?,
    val balancePaise: Long?,
    val scannedAt: LocalDateTime,
    val sample: Boolean = false,
)

data class StoredCard(val card: CardRecord, val taps: List<CardTap>)

/** Where cards and their history live. `CardStoreContract` in the test fixtures defines the behaviour. */
interface CardStore {
    /** Real cards first, then samples, each oldest first. */
    val cards: Flow<List<StoredCard>>
    val tags: Flow<Map<Gate, String>>

    suspend fun find(cardId: String): CardRecord?
    suspend fun count(): Int

    /** Saves the card and adds taps it has not seen, all or nothing. Returns how many were new. */
    suspend fun save(card: CardRecord, taps: List<CardTap>): Int
    suspend fun restyle(cardId: String, nickname: String, kite: Int)
    suspend fun remove(cardId: String)
    suspend fun removeSamples()
    suspend fun tag(gate: Gate, name: String)
    suspend fun untag(gate: Gate)
}

/** [notify] is null until the rider has said yes or no. [trips] is how many trips count as low. */
data class LowBalance(val notify: Boolean? = null, val trips: Int = DEFAULT_TRIPS) {
    companion object {
        const val DEFAULT_TRIPS = 5
        val TRIPS_RANGE = 2..10
    }
}

/** What the rider chose. `SettingsContract` in the test fixtures defines the behaviour. */
interface Settings {
    val discountPercent: Flow<Int>
    suspend fun setDiscount(percent: Int)

    val lowBalance: Flow<LowBalance>
    suspend fun setLowBalance(choice: LowBalance)

    /** Keys of low-balance warnings already given. */
    val warnings: Flow<Set<String>>
    suspend fun setWarnings(keys: Set<String>)

    /** Whether the app looks for a new version by itself. It never downloads one by itself. */
    val checksForUpdates: Flow<Boolean>
    suspend fun setChecksForUpdates(on: Boolean)

    /** Random per install. Keys the hash that recognises a card without storing its number. */
    suspend fun cardSecret(): ByteArray

    companion object {
        const val DEFAULT_DISCOUNT = 10
        val DISCOUNT_RANGE = 0..50
    }
}
