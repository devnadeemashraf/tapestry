package io.github.devnadeemashraf.tapestry.domain

import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.LocalDateTime

/** One fare gate or reader, as the card identifies it. */
data class Gate(val operator: String, val terminal: String)

/** A gate the card touched. [name] is null until the station is known. */
data class Stop(val gate: Gate, val name: String?)

/** Something that changed the card's balance. Money is in paise. */
sealed interface Activity {
    val at: LocalDateTime
    val id: String
}

data class Ride(
    override val at: LocalDateTime,
    val enteredAt: LocalDateTime?,
    val from: Stop?,
    val to: Stop,
    val farePaise: Long,
    val balanceAfterPaise: Long?,
    val kind: TapKind,
) : Activity {
    override val id get() = "ride-$at-${to.gate.terminal}-$kind"
}

/** Money that appeared between two taps. The card does not log top-ups, so the time is a range. */
data class TopUp(val after: LocalDateTime, override val at: LocalDateTime, val amountPaise: Long) : Activity {
    override val id get() = "topup-$at"
}

/** Money that left between two taps we never saw, usually because the card's log rolled over. */
data class MissingSpend(val after: LocalDateTime, override val at: LocalDateTime, val amountPaise: Long) : Activity {
    override val id get() = "missing-$at"
}

/** Oldest first, plus the ride still under way, if there is one. */
data class Timeline(val activities: List<Activity>, val inTransit: InTransit?) {
    val rides: List<Ride> = activities.filterIsInstance<Ride>()

    /** Where a fare sits between this card's lowest (0) and highest (1). The middle when they are all the same. */
    fun fareWeight(ride: Ride): Float {
        val low = rides.minOfOrNull { it.farePaise } ?: return MIDDLE
        val high = rides.maxOf { it.farePaise }
        return if (high == low) MIDDLE else (ride.farePaise - low).toFloat() / (high - low)
    }

    companion object {
        private const val MIDDLE = .5f
        val Empty = Timeline(emptyList(), null)
    }
}

data class InTransit(val from: Stop, val since: LocalDateTime)
