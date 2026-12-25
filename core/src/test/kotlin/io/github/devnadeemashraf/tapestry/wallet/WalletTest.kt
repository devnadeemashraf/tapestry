package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.domain.MissingSpend
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.ncmc.CardSnapshot
import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InMemoryCardStoreTest : CardStoreContract() {
    override val store = InMemoryCardStore()
}

class WalletTest {
    private val now = LocalDateTime.of(2026, 12, 25, 10, 0)
    private val store = InMemoryCardStore()
    private val wallet = Wallet(store, InMemorySettings(), StationBook(emptyMap(), emptyMap())) { now }

    private fun tap(day: Int, hour: Int, fare: Long, before: Long?) = CardTap(
        LocalDateTime.of(2026, 12, day, hour, 0),
        "099999",
        if (fare > 0) "00D104" else "00D001",
        0,
        if (fare > 0) TapKind.EXIT else TapKind.ENTRY,
        fare,
        before,
    )
    private fun snapshot(balance: Long?, vararg taps: CardTap, pan: String = "6070000000001234") =
        CardSnapshot(pan, "RuPay Prepaid", null, null, balance, taps.toList(), emptyList())
    private suspend fun only() = wallet.cards.first().single()

    @Test fun `a second scan updates the same card and adds only new taps`() = runBlocking {
        val first = wallet.record(snapshot(7300, tap(1, 9, 0, null), tap(1, 10, 2700, 10000)))
        val second = wallet.record(snapshot(4600, tap(1, 10, 2700, 10000), tap(2, 9, 0, null), tap(2, 10, 2700, 7300)))
        assertTrue(first.isNew)
        assertNull(first.balanceChangePaise)
        assertEquals(ScanOutcome(first.cardId, isNew = false, newTaps = 2, balanceChangePaise = -2700), second)
        assertEquals(2, only().timeline.activities.size)
    }

    @Test fun `history outlives the card's own log`() = runBlocking {
        wallet.record(snapshot(7300, tap(1, 10, 2700, 10000)))
        wallet.record(snapshot(4600, tap(2, 10, 2700, 7300)))
        assertEquals(2, only().timeline.rides.size)
    }

    @Test fun `only the last four digits are kept`() = runBlocking {
        wallet.record(snapshot(100))
        val saved = store.cards.first().single().toString()
        assertTrue("1234" in saved)
        assertFalse("607000" in saved)
    }

    @Test fun `a balance that could not be read replaces the old one`() = runBlocking {
        wallet.record(snapshot(100))
        assertNull(wallet.record(snapshot(null)).balanceChangePaise)
        assertNull(only().balancePaise)
    }

    @Test fun `different cards stay apart and get different kites`() = runBlocking {
        wallet.record(snapshot(100))
        wallet.record(snapshot(200, pan = "6070000000005678"))
        val (a, b) = wallet.cards.first()
        assertNotEquals(a.id, b.id)
        assertNotEquals(a.kite, b.kite)
    }

    @Test fun `scanning keeps the name and kite the rider chose`() = runBlocking {
        val id = wallet.record(snapshot(100)).cardId
        wallet.restyle(id, "  Office ", 3)
        wallet.record(snapshot(200))
        assertEquals("Office" to 3, only().nickname to only().kite)
        wallet.restyle(id, " ", 3)
        assertEquals("Metro card", only().nickname)
    }

    @Test fun `samples never mix with real cards`() = runBlocking {
        wallet.addSamples()
        assertEquals(3, wallet.cards.first().size)
        wallet.record(snapshot(100))
        assertFalse(only().sample)
        wallet.addSamples()
        assertFalse(only().sample)
    }

    @Test fun `the first real card starts with the first kite even after samples`() = runBlocking {
        wallet.addSamples()
        wallet.record(snapshot(100))
        assertEquals(0, only().kite)
    }

    @Test fun `sample cards add up`() = runBlocking {
        wallet.addSamples()
        wallet.cards.first().forEach { card ->
            assertTrue(card.sample)
            assertTrue(card.timeline.rides.size > 10)
            assertTrue(card.timeline.activities.none { it is MissingSpend })
        }
    }

    @Test fun `naming a gate names every trip through it`() = runBlocking {
        val gate = Gate("099999", "00D104")
        wallet.record(snapshot(4600, tap(1, 10, 2700, 10000), tap(2, 10, 2700, 7300)))
        wallet.nameStation(gate, " Hazratganj ")
        assertEquals(listOf("Hazratganj", "Hazratganj"), only().timeline.rides.map { it.to.name })
        wallet.nameStation(gate, "")
        assertNull(only().timeline.rides.first().to.name)
    }
}

class InMemorySettingsTest : SettingsContract() {
    override val settings = InMemorySettings()
}
