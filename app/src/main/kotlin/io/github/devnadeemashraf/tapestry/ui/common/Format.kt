package io.github.devnadeemashraf.tapestry.ui.common

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clock = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val dayMonthYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

fun LocalDateTime.clock(): String = format(clock).lowercase(Locale.ENGLISH)

fun LocalDate.friendly(today: LocalDate): String = when (this) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> format(if (year == today.year) dayMonth else dayMonthYear)
}

fun LocalDateTime.friendly(today: LocalDate): String = "${toLocalDate().friendly(today)}, ${clock()}"
fun LocalDate.long(): String = format(dayMonthYear)
fun YearMonth.long(): String = format(monthYear)
fun Duration.short(): String = if (toHours() == 0L) "${toMinutes()} min" else "${toHours()} h ${toMinutes() % 60} min"
fun plural(count: Int, one: String, many: String = one + "s"): String = "$count ${if (count == 1) one else many}"
