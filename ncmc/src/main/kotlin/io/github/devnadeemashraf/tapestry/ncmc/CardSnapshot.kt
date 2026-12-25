package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDate
import java.time.LocalDateTime

enum class TapKind { ENTRY, EXIT, PENALTY, TICKET, OTHER }

/** One line of the card's own log. Money is in paise. Times are Indian Standard Time. */
data class CardTap(
    val at: LocalDateTime,
    /** Acquirer and operator as six hex digits, e.g. 041783 for Delhi Metro. */
    val operator: String,
    /** Gate or reader as six hex digits. */
    val terminal: String,
    val sequence: Int,
    val kind: TapKind,
    val farePaise: Long,
    /** Balance before the fare came off. Null when the card did not record one. */
    val balanceBeforePaise: Long?,
)

/** Everything one scan reveals. [pan] is for matching only and must never be stored or logged. */
class CardSnapshot(
    val pan: String,
    val product: String,
    val expiry: LocalDate?,
    val issued: LocalDate?,
    /** Null when the card answered but its balance field could not be read. */
    val balancePaise: Long?,
    val taps: List<CardTap>,
    val diagnostics: List<String>,
) {
    override fun toString() = "CardSnapshot(${pan.takeLast(4)}, ${taps.size} taps)"
}

/** The tag answered, but it is not a RuPay NCMC card with a travel wallet. */
class NotNcmcException(message: String, val diagnostics: List<String>) : Exception(message)
