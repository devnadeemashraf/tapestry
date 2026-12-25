package io.github.devnadeemashraf.tapestry.mood

import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import java.time.Duration
import java.time.LocalDateTime

/** One warning about one card. [key] remembers that it was given. */
data class Alert(val card: TravelCard, val mood: Mood, val tripsLeft: Int) {
    val key = "${card.id}|${card.scannedAt}|$mood"
}

object Alerts {
    private const val MORNING = 8
    private const val NIGHT = 21
    private const val JUST_SCANNED_HOURS = 3

    /** The most urgent warning not given yet, or null. Each mood is worth one warning per scan, by day only. */
    fun next(cards: List<TravelCard>, warnAt: Int, given: Set<String>, now: LocalDateTime): Alert? {
        if (now.hour !in MORNING until NIGHT) return null
        return cards
            .filter { !it.sample && Duration.between(it.scannedAt, now).toHours() >= JUST_SCANNED_HOURS }
            .map { Alert(it, Moods.of(it, warnAt, now), Moods.tripsLeft(it, now) ?: 0) }
            .filter { it.mood.isLow && it.key !in given }
            .maxByOrNull { it.mood }
    }
}
