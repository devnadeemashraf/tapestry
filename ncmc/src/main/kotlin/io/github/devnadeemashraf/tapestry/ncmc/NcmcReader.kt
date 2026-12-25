package io.github.devnadeemashraf.tapestry.ncmc

import java.security.SecureRandom
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Reads a RuPay NCMC card over [CardChannel]. Read-only by construction, see [Apdu]. */
class NcmcReader(
    private val now: () -> LocalDateTime = { LocalDateTime.now(ZoneId.of("Asia/Kolkata")) },
    private val nonce: () -> ByteArray = { ByteArray(4).also(SecureRandom()::nextBytes) },
) {
    fun read(channel: CardChannel): CardSnapshot {
        val session = Session(channel)
        val profile = session.selectRuPay()
        val options = session.openWallet(profile)
        val wallet = options.find(SERVICE_DATA)?.value
        session.diagnostics += "Wallet block: ${wallet?.size ?: 0} bytes"

        val holder = session.identify(options)
        val pan = holder.pan?.takeIf { it.length >= SHORTEST_PAN }
            ?: throw NotNcmcException("The card did not share its number", session.diagnostics)
        val areas = session.serviceAreas(profile)
        if (wallet == null && areas.isEmpty()) throw NotNcmcException("This RuPay card has no travel wallet", session.diagnostics)

        return CardSnapshot(
            pan = pan,
            product = product(profile),
            expiry = holder.expiry,
            issued = holder.issued,
            balancePaise = wallet?.let(::balance),
            // Log times count from the effective date. Without it they would be wrong, so skip them.
            taps = holder.issued?.let { issued -> areas.flatMap { ServiceArea.taps(it, issued) } }.orEmpty()
                .distinctBy { listOf(it.at, it.operator, it.terminal, it.kind) }
                .sortedWith(compareBy({ it.at }, { it.sequence })),
            diagnostics = session.diagnostics,
        )
    }

    private class Holder(val pan: String?, val expiry: LocalDate?, val issued: LocalDate?) {
        val complete get() = pan != null && expiry != null && issued != null
    }

    /** One conversation with a card, and a record of it that names sizes and statuses only. */
    private inner class Session(private val channel: CardChannel) {
        val diagnostics = mutableListOf<String>()

        private fun send(name: String, command: ByteArray) = Reply(channel.transceive(command)).also {
            diagnostics += "$name -> %04X, %d bytes".format(it.status, it.data.size)
        }

        fun selectRuPay(): List<Tlv> {
            send("SELECT PPSE", Apdu.select(PPSE))
            val selected = send("SELECT RuPay", Apdu.select(RUPAY))
            if (!selected.ok) throw NotNcmcException("Not a RuPay card", diagnostics)
            return Tlv.parse(selected.data)
        }

        fun openWallet(profile: List<Tlv>): List<Tlv> {
            val answer = Pdol.answer(profile.find(0x9F38)?.value, now(), nonce())
            return Tlv.parse(send("GET PROCESSING OPTIONS", Apdu.processingOptions(answer)).data)
        }

        /** The details are spread over several records, so keep the first of each until none is missing. */
        fun identify(options: List<Tlv>): Holder {
            var holder = Holder(null, null, null)
            for ((file, record) in recordsToRead(options)) {
                if (holder.complete) break
                val reply = send("READ $file.$record", Apdu.readRecord(file, record))
                if (!reply.ok) continue
                val tlvs = Tlv.parse(reply.data)
                holder = Holder(
                    holder.pan ?: pan(tlvs),
                    holder.expiry ?: tlvs.find(0x5F24)?.value?.bcdDate(),
                    holder.issued ?: tlvs.find(0x5F25)?.value?.bcdDate(),
                )
            }
            return holder
        }

        fun serviceAreas(profile: List<Tlv>): List<ByteArray> {
            val locator = profile.find(0x9F4D)?.value?.takeIf { it.size >= 2 }
            val file = locator?.get(0)?.u()?.takeIf { it in 1..30 } ?: DEFAULT_LOG_FILE
            val size = locator?.get(1)?.u()?.takeIf { it in 1..30 } ?: DEFAULT_LOG_SIZE
            return (1..size).asSequence()
                .map { send("LOG $it", Apdu.readRecord(file, it)) }
                .takeWhile { it.ok }
                .mapNotNull { ServiceArea.locate(it.data) }
                .toList()
        }
    }

    private fun pan(record: List<Tlv>): String? =
        record.find(0x5A)?.value?.hex()?.trimEnd('F') ?: record.find(0x57)?.value?.hex()?.substringBefore('D')

    private fun product(profile: List<Tlv>): String {
        val label = (profile.find(0x50) ?: profile.find(0x9F12))?.value
            ?.toString(Charsets.US_ASCII).orEmpty()
        return listOf("Prepaid", "Debit", "Credit")
            .firstOrNull { label.contains(it, ignoreCase = true) }
            ?.let { "RuPay $it" } ?: "RuPay"
    }

    /** The card's own file list first, then the usual places. */
    private fun recordsToRead(options: List<Tlv>): List<Pair<Int, Int>> {
        val locator = options.find(0x94)?.value ?: options.find(0x80)?.value?.drop(2)?.toByteArray()
        val listed = locator?.toList()?.chunked(4)?.filter { it.size == 4 }?.flatMap { entry ->
            val first = entry[1].u()
            val last = entry[2].u().coerceAtMost(first + 15)
            (first..last).map { (entry[0].u() ushr 3) to it }
        }.orEmpty()
        return (listed + (1..4).flatMap { file -> (1..3).map { file to it } }).distinct()
    }

    /** Six BCD bytes of paise at offset 23. */
    private fun balance(block: ByteArray): Long? =
        if (block.size < 29) null else block.copyOfRange(23, 29).hex().toLongOrNull()

    private fun ByteArray.bcdDate(): LocalDate? = runCatching {
        LocalDate.of(2000 + "%02X".format(this[0]).toInt(), "%02X".format(this[1]).toInt(), "%02X".format(this[2]).toInt())
    }.getOrNull()

    private companion object {
        val PPSE = "2PAY.SYS.DDF01".toByteArray(Charsets.US_ASCII)
        val RUPAY = "A0000005241010".unhex()
        const val SERVICE_DATA = 0xDF33
        const val SHORTEST_PAN = 12
        const val DEFAULT_LOG_FILE = 16
        const val DEFAULT_LOG_SIZE = 10
    }
}
