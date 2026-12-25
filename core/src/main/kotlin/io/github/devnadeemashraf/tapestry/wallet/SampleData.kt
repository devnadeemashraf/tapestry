package io.github.devnadeemashraf.tapestry.wallet

import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/** Invented riders for trying the app without a card. Always shown with a "Sample" label. */
internal object SampleData {
    private const val DELHI = "041783"
    private const val BENGALURU = "020001"

    fun cards(today: LocalDate): List<StoredCard> = listOf(
        rider("sample-1", "4821", "Office commute", 0, today, DELHI, 27_00, "101B01" to "106F01", "106201", 41),
        rider("sample-2", "7090", "Weekend card", 1, today, BENGALURU, 36_00, "00C001" to "010001", "008001", 7),
        rider("sample-3", "3356", "Ammi's card", 2, today, DELHI, 18_00, "109201" to "105501", "10A601", 19),
    )

    private fun rider(
        id: String,
        lastFour: String,
        name: String,
        kite: Int,
        today: LocalDate,
        operator: String,
        fare: Long,
        commute: Pair<String, String>,
        outing: String,
        seed: Int,
    ): StoredCard {
        val random = Random(seed)
        val taps = mutableListOf<CardTap>()
        var balance = 300_00L
        var sequence = 0

        fun ride(day: LocalDate, hour: Int, from: String, to: String, cost: Long) {
            if (balance < 60_00) balance += 500_00
            val start = day.atTime(LocalTime.of(hour, random.nextInt(4, 55)))
            taps += CardTap(start, operator, from, ++sequence, TapKind.ENTRY, 0, null)
            taps += CardTap(start.plusMinutes(random.nextLong(17, 39)), operator, to, ++sequence, TapKind.EXIT, cost, balance)
            balance -= cost
        }

        var day = today.minusDays(68)
        while (day < today) {
            val weekend = day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY
            if (!weekend && random.nextInt(10) < if (kite == 0) 8 else 3) {
                ride(day, 9, commute.first, commute.second, fare)
                ride(day, 18, commute.second, commute.first, fare)
            } else if (weekend && random.nextInt(10) < 5) {
                ride(day, 12, commute.first, outing, fare + 9_00)
                ride(day, 20, outing, commute.first, fare + 9_00)
            }
            day = day.plusDays(1)
        }
        val card = CardRecord(
            id, lastFour, "RuPay Prepaid", name, kite, today.plusYears(4),
            balance, today.atTime(8, 40), sample = true,
        )
        return StoredCard(card, taps)
    }
}
