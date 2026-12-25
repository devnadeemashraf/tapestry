package io.github.devnadeemashraf.tapestry.data

import android.content.Context
import androidx.room.Room
import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import io.github.devnadeemashraf.tapestry.wallet.CardRecord
import io.github.devnadeemashraf.tapestry.wallet.CardStore
import io.github.devnadeemashraf.tapestry.wallet.StoredCard
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Keeps cards in SQLite. Dates are ISO text, so they sort and read well in any database tool. */
class RoomCardStore internal constructor(private val database: TapestryDatabase) : CardStore, AutoCloseable {
    private val dao = database.dao()

    override val cards: Flow<List<StoredCard>> =
        dao.cards().map { cards -> cards.map { (card, taps) -> StoredCard(card.toRecord(), taps.map { it.toTap() }) } }

    override val tags: Flow<Map<Gate, String>> =
        dao.tags().map { tags -> tags.associate { Gate(it.operator, it.terminal) to it.name } }

    override suspend fun find(cardId: String) = dao.card(cardId)?.toRecord()
    override suspend fun count() = dao.cardCount()
    override suspend fun save(card: CardRecord, taps: List<CardTap>) = dao.record(card.toEntity(), taps.map { it.toEntity(card.id) })
    override suspend fun restyle(cardId: String, nickname: String, kite: Int) = dao.restyle(cardId, nickname, kite)
    override suspend fun remove(cardId: String) = dao.remove(cardId)
    override suspend fun removeSamples() = dao.removeSamples()
    override suspend fun tag(gate: Gate, name: String) = dao.tag(StationTagEntity(gate.operator, gate.terminal, name))
    override fun close() = database.close()
    override suspend fun untag(gate: Gate) = dao.untag(gate.operator, gate.terminal)

    private fun CardRecord.toEntity() = CardEntity(
        id, lastFour, product, nickname, kite, expiry?.toString(), balancePaise, scannedAt.toString(), sample,
    )

    private fun CardEntity.toRecord() = CardRecord(
        id, lastFour, product, nickname, kite, expiry?.let(LocalDate::parse), balancePaise, LocalDateTime.parse(scannedAt), sample,
    )

    private fun CardTap.toEntity(cardId: String) =
        TapEntity(cardId, at.toString(), operator, terminal, kind.name, sequence, farePaise, balanceBeforePaise)

    private fun TapEntity.toTap() =
        CardTap(LocalDateTime.parse(at), operator, terminal, sequence, TapKind.valueOf(kind), farePaise, balanceBeforePaise)

    companion object {
        fun open(context: Context, file: String = "tapestry.db") =
            RoomCardStore(Room.databaseBuilder(context, TapestryDatabase::class.java, file).build())
    }
}
