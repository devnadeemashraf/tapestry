package io.github.devnadeemashraf.tapestry.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

data class Route(val from: String, val to: String, val rides: Int, val spentPaise: Long)

data class MonthInsight(
    val month: YearMonth,
    val spentPaise: Long,
    val missingPaise: Long,
    val rides: Int,
    val savedPaise: Long,
    /** Running total at the end of each day, up to today or the month's end. */
    val runningPaise: List<Long>,
    val previousRunningPaise: List<Long>,
    val byWeekday: Map<DayOfWeek, Long>,
    val routes: List<Route>,
) {
    val averagePaise: Long get() = if (rides == 0) 0 else spentPaise / rides

    /** Last month up to the same day. Null when there is nothing to compare with. */
    val previousToDatePaise: Long?
        get() = previousRunningPaise.getOrNull(runningPaise.lastIndex.coerceAtMost(previousRunningPaise.lastIndex))
            ?.takeIf { previousRunningPaise.last() > 0 }
}

object Insights {
    /** Fares on the card are already discounted, so the saving is worked back from what was paid. */
    fun saved(paidPaise: Long, discountPercent: Int): Long =
        if (discountPercent !in 1..90) 0 else (paidPaise * discountPercent + (100 - discountPercent) / 2) / (100 - discountPercent)

    fun lifetimeSaved(timeline: Timeline, discountPercent: Int): Long =
        saved(timeline.rides.sumOf { it.farePaise }, discountPercent)

    /** How many more rides the balance covers at the recent average fare. */
    fun ridesLeft(timeline: Timeline, balancePaise: Long?): Int? {
        val recent = timeline.rides.takeLast(10).filter { it.farePaise > 0 }
        if (balancePaise == null || recent.isEmpty()) return null
        return (balancePaise / (recent.sumOf { it.farePaise } / recent.size)).toInt()
    }

    fun months(timeline: Timeline, today: LocalDate): List<YearMonth> {
        val current = YearMonth.from(today)
        val first = timeline.activities.minOfOrNull { YearMonth.from(it.at) } ?: return listOf(current)
        return generateSequence(first) { it.plusMonths(1) }.takeWhile { it <= current }.toList()
            .ifEmpty { listOf(current) }
    }

    fun month(timeline: Timeline, month: YearMonth, today: LocalDate, discountPercent: Int): MonthInsight {
        val rides = timeline.rides.filter { YearMonth.from(it.at) == month }
        val spent = rides.sumOf { it.farePaise }
        return MonthInsight(
            month = month,
            spentPaise = spent,
            missingPaise = timeline.activities.filterIsInstance<MissingSpend>()
                .filter { YearMonth.from(it.at) == month }.sumOf { it.amountPaise },
            rides = rides.size,
            savedPaise = saved(spent, discountPercent),
            runningPaise = running(timeline.rides, month, today),
            previousRunningPaise = running(timeline.rides, month.minusMonths(1), today),
            byWeekday = DayOfWeek.entries.associateWith { day ->
                rides.filter { it.at.dayOfWeek == day }.sumOf { it.farePaise }
            },
            routes = routes(rides),
        )
    }

    private fun running(rides: List<Ride>, month: YearMonth, today: LocalDate): List<Long> {
        val lastDay = if (month == YearMonth.from(today)) today.dayOfMonth else month.lengthOfMonth()
        val perDay = rides.filter { YearMonth.from(it.at) == month }
            .groupBy { it.at.dayOfMonth }.mapValues { (_, day) -> day.sumOf { it.farePaise } }
        return (1..lastDay).runningFold(0L) { total, day -> total + (perDay[day] ?: 0) }.drop(1)
    }

    /** Both directions of a commute are one route. */
    private fun routes(rides: List<Ride>): List<Route> = rides
        .mapNotNull { ride ->
            val a = ride.from?.name ?: return@mapNotNull null
            val b = ride.to.name ?: return@mapNotNull null
            if (a <= b) Triple(a, b, ride.farePaise) else Triple(b, a, ride.farePaise)
        }
        .groupBy { it.first to it.second }
        .map { (ends, group) -> Route(ends.first, ends.second, group.size, group.sumOf { it.third }) }
        .sortedWith(compareByDescending<Route> { it.rides }.thenByDescending { it.spentPaise })
}
