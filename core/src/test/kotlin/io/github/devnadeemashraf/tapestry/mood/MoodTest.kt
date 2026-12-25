package io.github.devnadeemashraf.tapestry.mood

import io.github.devnadeemashraf.tapestry.domain.Gate
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.Stop
import io.github.devnadeemashraf.tapestry.domain.Timeline
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodTest {
    private val scan = LocalDateTime.of(2026, 12, 25, 9, 0)
    private val gate = Stop(Gate("099999", "00D104"), "Charbagh")

    /** Two ₹27 trips a day for [days] days before the scan. */
    private fun rides(days: Int) = (1..days).flatMap { day ->
        listOf(9, 18).map { hour ->
            Ride(scan.toLocalDate().minusDays(day.toLong()).atTime(hour, 0), null, null, gate, 2700, null, TapKind.EXIT)
        }
    }.sortedBy { it.at }

    private fun card(balance: Long?, days: Int = 28, id: String = "a", sample: Boolean = false, scannedAt: LocalDateTime = scan) =
        TravelCard(id, "1234", "RuPay", "Office", 0, null, balance, scannedAt, sample, Timeline(rides(days), null))

    private fun mood(balance: Long?, now: LocalDateTime = scan, days: Int = 28) = Moods.of(card(balance, days), WARN_AT, now)

    @Test fun `mood follows how many trips are left`() {
        assertEquals(Mood.SOARING, mood(27_00L * 20))
        assertEquals(Mood.SOARING, mood(27_00L * 6))
        assertEquals(Mood.NERVOUS, mood(27_00L * 5))
        assertEquals(Mood.NERVOUS, mood(27_00L * 3))
        assertEquals(Mood.ANGRY, mood(27_00L * 2))
        assertEquals(Mood.ANGRY, mood(27_00L))
        assertEquals(Mood.GROUNDED, mood(26_00))
        assertEquals(Mood.GROUNDED, mood(0))
    }

    @Test fun `it gets crosser as usual trips use up the balance`() {
        val balance = 27_00L * 8
        assertEquals(Mood.SOARING, mood(balance, scan.plusHours(1)))
        assertEquals(Mood.NERVOUS, mood(balance, scan.plusDays(2)))
        assertEquals(Mood.ANGRY, mood(balance, scan.plusDays(3)))
        assertEquals(Mood.GROUNDED, mood(balance, scan.plusDays(4)))
    }

    @Test fun `a rare rider is not nagged as if they commuted`() {
        assertEquals(Mood.SOARING, mood(27_00L * 8, scan.plusDays(5), days = 1))
    }

    @Test fun `it dozes off when nobody scans, unless money is the problem`() {
        assertEquals(Mood.DOZING, mood(27_00L * 500, scan.plusDays(21)))
        assertEquals(Mood.GROUNDED, mood(10_00, scan.plusDays(40)))
    }

    @Test fun `without a balance or a fare to compare it stays calm`() {
        assertEquals(Mood.DOZING, mood(null))
        assertEquals(Mood.SOARING, mood(500_00, days = 0))
        assertEquals(Mood.GROUNDED, mood(0, days = 0))
        assertEquals(Mood.DOZING, Moods.of(null, WARN_AT, scan))
    }

    @Test fun `the estimate never says more than the last scan did`() {
        assertEquals(8, Moods.tripsLeft(card(27_00L * 8), scan))
        assertEquals(8, Moods.tripsLeft(card(27_00L * 8), scan.minusDays(3)))
        assertEquals(0, Moods.tripsLeft(card(27_00L * 8), scan.plusDays(30)))
    }

    @Test fun `it knows an empty card from one that is only probably empty`() {
        assertTrue(Moods.isSurelyEmpty(card(10_00)))
        assertTrue(Moods.isSurelyEmpty(card(0, days = 0)))
        assertFalse("only a guess, however late", Moods.isSurelyEmpty(card(27_00L * 8)))
        assertFalse(Moods.isSurelyEmpty(card(null)))
    }

    @Test fun `trip counts are always given as estimates`() {
        val counted = Mood.entries.flatMap { mood -> (0L..9L).map { Lines.of(mood, 2, scan.toLocalDate().plusDays(it)) } }.filter { "2 trips" in it }
        assertTrue(counted.isNotEmpty() && counted.all { "About 2 trips" in it })
    }

    @Test fun `alerts wait for the morning and come once per mood per scan`() {
        val low = card(27_00L * 2)
        assertNull("just scanned, the rider has seen it", Alerts.next(listOf(low), WARN_AT, emptySet(), scan.plusHours(1)))
        assertNull("night", Alerts.next(listOf(low), WARN_AT, emptySet(), scan.withHour(23)))
        val alert = Alerts.next(listOf(low), WARN_AT, emptySet(), scan.withHour(19))!!
        assertEquals(Mood.ANGRY, alert.mood)
        assertEquals("a", alert.card.id)
        assertNull("already said", Alerts.next(listOf(low), WARN_AT, setOf(alert.key), scan.withHour(20)))
        assertEquals("worse now", Mood.GROUNDED, Alerts.next(listOf(low), WARN_AT, setOf(alert.key), scan.plusDays(2))?.mood)
        val rescanned = card(27_00L * 2, scannedAt = scan.plusDays(1))
        assertNotNull("new scan, new warning", Alerts.next(listOf(rescanned), WARN_AT, setOf(alert.key), scan.plusDays(1).withHour(19)))
    }

    @Test fun `alerts skip samples and healthy cards and pick the worst one`() {
        val evening = scan.withHour(19)
        assertNull(Alerts.next(listOf(card(0, sample = true), card(500_00)), WARN_AT, emptySet(), evening))
        val worst = Alerts.next(listOf(card(27_00L * 4, id = "nervous"), card(0, id = "empty")), WARN_AT, emptySet(), evening)
        assertEquals("empty", worst?.card?.id)
    }

    @Test fun `the kite talks about the most urgent real card`() {
        val cards = listOf(card(0, id = "sample", sample = true), card(27_00L * 4, id = "nervous"), card(500_00, id = "new", scannedAt = scan.plusHours(1)))
        assertEquals("nervous", Moods.facing(cards, WARN_AT, scan.plusHours(2))?.id)
        val calm = listOf(card(500_00, id = "old"), card(500_00, id = "new", scannedAt = scan.plusHours(1)))
        assertEquals("new", Moods.facing(calm, WARN_AT, scan.plusHours(2))?.id)
        assertEquals("sample", Moods.facing(cards.take(1), WARN_AT, scan)?.id)
        assertNull(Moods.facing(emptyList(), WARN_AT, scan))
    }

    @Test fun `every mood has something to say, with the facts filled in`() {
        for (mood in Mood.entries) {
            for (day in 0L..9L) {
                val line = Lines.of(mood, 2, scan.toLocalDate().plusDays(day))
                assertTrue(line, line.isNotBlank() && line.length <= Lines.LONGEST && "{" !in line)
            }
        }
        assertEquals("same all day", Lines.of(Mood.ANGRY, 2, scan.toLocalDate()), Lines.of(Mood.ANGRY, 2, scan.toLocalDate()))
        assertTrue((0L..9L).map { Lines.of(Mood.ANGRY, 1, scan.toLocalDate().plusDays(it)) }.none { "1 trips" in it })
    }

    private companion object { const val WARN_AT = 5 }
}
