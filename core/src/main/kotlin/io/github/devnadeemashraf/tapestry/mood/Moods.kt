package io.github.devnadeemashraf.tapestry.mood

import io.github.devnadeemashraf.tapestry.domain.Insights
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import java.time.Duration
import java.time.LocalDateTime

/** How the kite feels about a card, calmest first after the two quiet ones. */
enum class Mood {
    /** Nothing to go on: no card, no balance, or no scan for weeks. */
    DOZING,
    SOARING,

    /** At or under the number of trips the rider asked to be warned at. */
    NERVOUS,

    /** Two trips or fewer. */
    ANGRY,

    /** Not enough for a usual trip. */
    GROUNDED,
    ;

    val isLow get() = this >= NERVOUS
}

object Moods {
    private const val ANGRY_AT = 2
    private const val HABIT_DAYS = 28L
    private const val STALE_DAYS = 21L
    private const val HOURS_PER_DAY = 24.0

    fun of(card: TravelCard?, warnAt: Int, now: LocalDateTime): Mood {
        val balance = card?.balancePaise ?: return Mood.DOZING
        val left = tripsLeft(card, now) ?: if (balance <= 0) 0 else Int.MAX_VALUE
        return when {
            left == 0 -> Mood.GROUNDED
            left <= minOf(ANGRY_AT, warnAt) -> Mood.ANGRY
            left <= warnAt -> Mood.NERVOUS
            Duration.between(card.scannedAt, now).toDays() >= STALE_DAYS -> Mood.DOZING
            else -> Mood.SOARING
        }
    }

    /** Whether the last scan itself showed too little for a usual trip. Otherwise an empty card is only likely. */
    fun isSurelyEmpty(card: TravelCard): Boolean = card.balancePaise?.let { it <= 0 || Insights.ridesLeft(card.timeline, it) == 0 } ?: false

    /** The card the kite should talk about: the most urgent real one, then the latest scanned. */
    fun facing(cards: List<TravelCard>, warnAt: Int, now: LocalDateTime): TravelCard? = cards.maxWithOrNull(
        compareBy({ !it.sample }, { of(it, warnAt, now).takeIf(Mood::isLow) ?: Mood.DOZING }, { it.scannedAt }),
    )

    /**
     * Trips the balance still covers. The card can only be read by tapping it, so the trips the rider
     * usually makes are taken off as days pass. Null when there is no fare to go by.
     */
    fun tripsLeft(card: TravelCard, now: LocalDateTime): Int? {
        val atScan = Insights.ridesLeft(card.timeline, card.balancePaise) ?: return null
        val since = card.scannedAt.minusDays(HABIT_DAYS)
        val perDay = card.timeline.rides.count { it.at > since && it.at <= card.scannedAt } / HABIT_DAYS.toDouble()
        val days = (Duration.between(card.scannedAt, now).toHours() / HOURS_PER_DAY).coerceAtLeast(0.0)
        return (atScan - perDay * days).toInt().coerceAtLeast(0)
    }
}
