package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What every [CardStore] must do. The in-memory fake and the Room store both run these tests. */
abstract class CardStoreContract {
    protected abstract val store: CardStore

    private val time = LocalDateTime.of(2026, 12, 25, 10, 0)
    private val gate = Gate("099999", "00D104")
    private fun card(id: String, sample: Boolean = false) =
        CardRecord(id, "1234", "RuPay Prepaid", "Metro card", 0, LocalDate.of(2031, 7, 31), 7300, time, sample)
    private fun tap(day: Int, kind: TapKind = TapKind.EXIT) =
        CardTap(LocalDateTime.of(2026, 12, day, 9, 30), gate.operator, gate.terminal, day, kind, 2700, 10000)

    @Test fun `gives back exactly what was saved`() = runBlocking {
        store.save(card("a"), listOf(tap(1)))
        assertEquals(StoredCard(card("a"), listOf(tap(1))), store.cards.first().single())
        assertEquals(card("a"), store.find("a"))
    }

    @Test fun `keeps missing values missing`() = runBlocking {
        val bare = card("a").copy(expiry = null, balancePaise = null)
        store.save(bare, listOf(tap(1).copy(balanceBeforePaise = null)))
        assertEquals(StoredCard(bare, listOf(tap(1).copy(balanceBeforePaise = null))), store.cards.first().single())
    }

    @Test fun `saving again updates the card, keeps old taps and counts only new ones`() = runBlocking {
        assertEquals(2, store.save(card("a"), listOf(tap(1), tap(2))))
        assertEquals(1, store.save(card("a").copy(balancePaise = 100), listOf(tap(2), tap(3))))
        val saved = store.cards.first().single()
        assertEquals(100L, saved.card.balancePaise)
        assertEquals(setOf(1, 2, 3), saved.taps.map { it.sequence }.toSet())
    }

    @Test fun `an entry and an exit in the same minute are two taps`() = runBlocking {
        assertEquals(2, store.save(card("a"), listOf(tap(1), tap(1, TapKind.ENTRY))))
    }

    @Test fun `cards keep their own taps, and removing one leaves the other`() = runBlocking {
        store.save(card("a"), listOf(tap(1)))
        store.save(card("b"), listOf(tap(1), tap(2)))
        assertEquals(listOf(1, 2), store.cards.first().map { it.taps.size })
        store.remove("a")
        assertEquals(listOf("b"), store.cards.first().map { it.card.id })
        store.save(card("a"), emptyList())
        assertTrue(store.cards.first().first { it.card.id == "a" }.taps.isEmpty())
    }

    @Test fun `real cards come before samples, oldest first`() = runBlocking {
        store.save(card("s", sample = true), emptyList())
        store.save(card("a"), emptyList())
        store.save(card("b"), emptyList())
        store.save(card("a"), emptyList())
        assertEquals(listOf("a", "b", "s"), store.cards.first().map { it.card.id })
        assertEquals(3, store.count())
        store.removeSamples()
        assertEquals(2, store.count())
        assertNull(store.find("s"))
    }

    @Test fun `restyling changes only the name and the kite`() = runBlocking {
        store.save(card("a"), listOf(tap(1)))
        store.restyle("a", "Office", 3)
        assertEquals(StoredCard(card("a").copy(nickname = "Office", kite = 3), listOf(tap(1))), store.cards.first().single())
    }

    @Test fun `a gate has one name, which can be replaced and forgotten`() = runBlocking {
        store.tag(gate, "Hazratgan")
        store.tag(gate, "Hazratganj")
        assertEquals(mapOf(gate to "Hazratganj"), store.tags.first())
        store.untag(gate)
        assertTrue(store.tags.first().isEmpty())
    }
}
