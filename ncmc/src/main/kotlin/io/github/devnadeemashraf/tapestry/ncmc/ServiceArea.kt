package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDate

/**
 * The 96-byte Common Service Area that gates write into each log record.
 *
 * Layout, from community reverse engineering (see docs/CARD_FORMAT.md):
 * ```
 *  0      version            4  acquirer     5-6   operator    7-9  terminal
 * 10-12   minutes since the card's effective date               20  status
 * 21-88   four 17-byte history entries:
 *         acquirer 1, operator 2, terminal 3, minutes 3, sequence 2,
 *         fare 2 (10 paise), balance before 20 bits (10 paise), status 4 bits
 * ```
 */
internal object ServiceArea {
    const val LENGTH = 96
    private const val HISTORY_AT = 21
    private const val ENTRY_LENGTH = 17
    private const val UTC_TO_IST_MINUTES = 330

    /** Operators known to write UTC. Everyone else writes Indian time. */
    private val utcOperators = setOf("010001", "050000")

    fun locate(record: ByteArray): ByteArray? {
        for (i in 0..record.size - LENGTH - 2) {
            if (record[i].u() == 0xFF && record[i + 1].u() == 0x01) {
                return record.copyOfRange(i + 2, i + 2 + LENGTH)
            }
        }
        return null
    }

    fun taps(area: ByteArray, epoch: LocalDate): List<CardTap> {
        require(area.size == LENGTH)
        val history = (0 until 4).mapNotNull { history(area, HISTORY_AT + it * ENTRY_LENGTH, epoch) }
        val latest = latest(area, epoch) ?: return history
        val known = history.any {
            it.at == latest.at && it.operator == latest.operator && it.terminal == latest.terminal
        }
        return if (known) history else history + latest
    }

    private fun latest(a: ByteArray, epoch: LocalDate): CardTap? {
        val minutes = a.u24(10)
        if (minutes == 0) return null
        val operator = a.copyOfRange(4, 7).hex()
        return CardTap(
            at = time(epoch, minutes, operator),
            operator = operator,
            terminal = a.copyOfRange(7, 10).hex(),
            sequence = 0,
            // This block has no fare, so an exit here cannot be priced. Only entries are safe to use.
            kind = if (a[20].u() ushr 4 == 1) TapKind.ENTRY else return null,
            farePaise = 0,
            balanceBeforePaise = null,
        )
    }

    private fun history(a: ByteArray, at: Int, epoch: LocalDate): CardTap? {
        val minutes = a.u24(at + 6)
        if (minutes == 0) return null
        val operator = a.copyOfRange(at, at + 3).hex()
        val fare = a.u16(at + 11) * 10L
        val balanceAndStatus = a.u24(at + 13)
        return CardTap(
            at = time(epoch, minutes, operator),
            operator = operator,
            terminal = a.copyOfRange(at + 3, at + 6).hex(),
            sequence = a.u16(at + 9),
            kind = kind(balanceAndStatus and 0xF, fare),
            farePaise = fare,
            balanceBeforePaise = (balanceAndStatus ushr 4) * 10L,
        )
    }

    /** Some gates swap the entry and exit codes. Only an exit takes a fare, so the fare decides. */
    private fun kind(code: Int, fare: Long) = when (code) {
        0, 1 -> if (fare > 0) TapKind.EXIT else TapKind.ENTRY
        2 -> TapKind.PENALTY
        3 -> TapKind.TICKET
        else -> TapKind.OTHER
    }

    private fun time(epoch: LocalDate, minutes: Int, operator: String) =
        epoch.atStartOfDay().plusMinutes(minutes + if (operator in utcOperators) UTC_TO_IST_MINUTES.toLong() else 0L)
}
