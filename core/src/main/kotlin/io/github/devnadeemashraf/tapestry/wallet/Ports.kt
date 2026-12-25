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

interface Settings {
    val discountPercent: Flow<Int>
    suspend fun setDiscount(percent: Int)

    /** Random per install. Keys the hash that recognises a card without storing its number. */
    suspend fun cardSecret(): ByteArray

    companion object {
        const val DEFAULT_DISCOUNT = 10
        val DISCOUNT_RANGE = 0..50
    }
}
