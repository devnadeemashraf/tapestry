package io.github.devnadeemashraf.tapestry.domain

import io.github.devnadeemashraf.tapestry.ncmc.CardTap
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import java.time.Duration
import java.time.LocalDateTime

/** Turns raw gate taps into rides and fills the gaps in the balance with top-ups. */
class TimelineBuilder(private val stationName: (Gate) -> String?) {

    fun build(taps: List<CardTap>, balancePaise: Long?, scannedAt: LocalDateTime?): Timeline {
        val ledger = Ledger()
        var entry: CardTap? = null
        for (tap in taps.sortedWith(compareBy({ it.at }, { it.sequence }))) {
            ledger.seen(tap)
            if (tap.kind == TapKind.ENTRY) {
                entry = tap
            } else if (tap.farePaise > 0 || tap.kind != TapKind.OTHER) {
                ledger.ride(tap, entry?.takeIf { it.operator == tap.operator && it.within(tap.at) })
                entry = null
            }
        }
        if (scannedAt == null) return Timeline(ledger.activities, null)
        if (balancePaise != null) ledger.reconcile(balancePaise, scannedAt)
        return Timeline(ledger.activities, entry?.takeIf { it.within(scannedAt) }?.let { InTransit(it.stop(), it.at) })
    }

    /** Follows the balance from tap to tap and writes down whatever the taps do not explain. */
    private inner class Ledger {
        val activities = mutableListOf<Activity>()
        private var known: Checkpoint? = null

        fun seen(tap: CardTap) {
            tap.balanceBefore()?.let { reconcile(it, tap.at) }
        }

        fun ride(tap: CardTap, start: CardTap?) {
            val after = tap.balanceBefore()?.minus(tap.farePaise)
            activities += Ride(tap.at, start?.at, start?.stop(), tap.stop(), tap.farePaise, after, tap.kind)
            if (after != null) known = Checkpoint(after, tap.at)
        }

        fun reconcile(balance: Long, at: LocalDateTime) {
            val previous = known
            known = Checkpoint(balance, at)
            if (previous == null) return
            val gained = balance - previous.paise
            if (gained > 0) activities += TopUp(previous.at, at, gained)
            if (gained < 0) activities += MissingSpend(previous.at, at, -gained)
        }
    }

    /** Gates often leave the balance blank on entry, so zero there means "not recorded". */
    private fun CardTap.balanceBefore() = balanceBeforePaise?.takeIf { it > 0 || farePaise > 0 }

    private fun CardTap.within(end: LocalDateTime) = Duration.between(at, end) in Duration.ZERO..LONGEST_RIDE

    private fun CardTap.stop() = Gate(operator, terminal).let { Stop(it, stationName(it)) }

    private data class Checkpoint(val paise: Long, val at: LocalDateTime)

    private companion object {
        val LONGEST_RIDE: Duration = Duration.ofHours(5)
    }
}
