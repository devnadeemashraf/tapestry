package io.github.devnadeemashraf.tapestry.domain

import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DomainTest {
    private val builder = TimelineBuilder { gate -> mapOf("A" to "Charbagh", "B" to "Hazratganj")[gate.terminal] }
    private fun at(day: Int, hour: Int, minute: Int = 0, month: Int = 12) = LocalDateTime.of(2026, month, day, hour, minute)
    private fun entry(at: LocalDateTime, terminal: String = "A") = CardTap(at, "099999", terminal, 0, TapKind.ENTRY, 0, null)
    private fun exit(at: LocalDateTime, fare: Long, before: Long, terminal: String = "B") =
        CardTap(at, "099999", terminal, 0, TapKind.EXIT, fare, before)

    @Test fun `pairs an entry with its exit`() {
        val ride = builder.build(listOf(exit(at(1, 9, 30), 2700, 10000), entry(at(1, 9))), 7300, at(1, 10)).activities.single() as Ride
        assertEquals("Charbagh", ride.from?.name)
        assertEquals("Hazratganj", ride.to.name)
        assertEquals(7300L, ride.balanceAfterPaise)
    }

    @Test fun `does not pair taps from different days`() {
        val ride = builder.build(listOf(entry(at(1, 9)), exit(at(2, 9), 2700, 10000)), null, null).rides.single()
        assertNull(ride.from)
    }

    @Test fun `finds a top-up between two rides`() {
        val timeline = builder.build(listOf(exit(at(1, 9), 2700, 5000), exit(at(3, 9), 2700, 52300)), 49600, at(3, 10))
        assertEquals(50000L, timeline.activities.filterIsInstance<TopUp>().single().amountPaise)
        assertEquals(3, timeline.activities.size)
    }

    @Test fun `reports spending the card no longer remembers`() {
        val timeline = builder.build(listOf(exit(at(1, 9), 2700, 10000)), 4600, at(9, 10))
        assertEquals(2700L, timeline.activities.filterIsInstance<MissingSpend>().single().amountPaise)
    }

    @Test fun `shows a ride in progress only while it is fresh`() {
        assertNotNull(builder.build(listOf(entry(at(1, 9))), 5000, at(1, 9, 20)).inTransit)
        assertNull(builder.build(listOf(entry(at(1, 9))), 5000, at(2, 9)).inTransit)
    }

    @Test fun `works the saving back from the discounted fare`() {
        assertEquals(300L, Insights.saved(2700, 10)) // ₹30 fare, ₹27 paid
        assertEquals(0L, Insights.saved(2700, 0))
    }

    @Test fun `month totals, running spend and comparison agree`() {
        val timeline = builder.build(
            listOf(
                exit(at(2, 9, month = 11), 1000, 50000),
                exit(at(28, 9, month = 11), 4000, 49000),
                entry(at(3, 8)),
                exit(at(3, 9), 2700, 45000),
                entry(at(3, 18), "B"),
                exit(at(3, 19), 2700, 42300, "A"),
            ),
            39600,
            at(5, 9),
        )
        val month = Insights.month(timeline, YearMonth.of(2026, 12), LocalDate.of(2026, 12, 5), 10)
        assertEquals(5400L, month.spentPaise)
        assertEquals(listOf(0L, 0L, 5400L, 5400L, 5400L), month.runningPaise)
        assertEquals(1000L, month.previousToDatePaise)
        assertEquals(600L, month.savedPaise)
        assertEquals(2, month.routes.single().rides)
        assertEquals(month.spentPaise, month.byWeekday.values.sum())
    }

    @Test fun `estimates rides left from recent fares`() {
        val timeline = builder.build(listOf(exit(at(1, 9), 2000, 10000)), 8000, at(1, 10))
        assertEquals(4, Insights.ridesLeft(timeline, 8000))
        assertNull(Insights.ridesLeft(timeline, null))
    }

    @Test fun `station tags win over the list and neighbours only suggest`() {
        val book = StationBook.parse(sequenceOf("# note", "@020001|Bengaluru Metro", "020001|004???|Baiyappanahalli"))
        assertEquals("Baiyappanahalli", book.name(Gate("020001", "004A11"), emptyMap()))
        val tags = mapOf(Gate("099999", "00D104") to "Hazratganj")
        assertEquals("Hazratganj", book.name(Gate("099999", "00D104"), tags))
        assertNull(book.name(Gate("099999", "00D105"), tags))
        assertEquals("Hazratganj", book.suggest(Gate("099999", "00D105"), tags))
        assertEquals(21, book.choices("099999").size)
    }

    @Test fun `formats rupees with Indian grouping`() {
        assertEquals("₹386.50", rupees(38650))
        assertEquals("₹12,34,567.00", rupees(123456700))
        assertEquals("₹500", rupees(50000, dropZeroPaise = true))
    }

    @Test fun `knots spread across the fares this card really pays`() {
        val mixed = builder.build(listOf(exit(at(1, 9), 2700, 50000), exit(at(2, 9), 3600, 47300), exit(at(3, 9), 4500, 43700)), null, null)
        assertEquals(listOf(0f, .5f, 1f), mixed.rides.map(mixed::fareWeight))
        val same = builder.build(listOf(exit(at(1, 9), 2700, 50000)), null, null)
        assertEquals(.5f, same.fareWeight(same.rides.single()))
    }
}
