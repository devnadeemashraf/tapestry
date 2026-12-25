package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Answers the card's list of requested terminal data (tag 9F38). */
internal object Pdol {
    /** Terminal block that NCMC cards accept, around a clock and a nonce. 37 bytes in total. */
    private val head = "FF80F00001004000000000084800020743".unhex()
    private val tail = "FF013131323834353833".unhex()

    fun answer(pdol: ByteArray?, now: LocalDateTime, nonce: ByteArray): ByteArray {
        require(nonce.size == 4)
        val date = now.format(DateTimeFormatter.ofPattern("yyMMdd")).unhex()
        val time = now.format(DateTimeFormatter.ofPattern("HHmmss")).unhex()
        val standard = head + date + time + nonce + tail
        val wanted = pdol?.let(::entries).orEmpty()
        if (wanted.isEmpty() || wanted.sumOf { it.second } == standard.size) return standard

        return wanted.fold(ByteArray(0)) { acc, (tag, length) ->
            val value = when (tag) {
                0x9A -> date
                0x9F21 -> time
                0x9F37 -> nonce
                0x5F2A, 0x9F1A -> "0356".unhex() // India, rupee
                0x9F66 -> "FF80F000".unhex()
                0x9F35 -> "22".unhex()
                else -> ByteArray(0)
            }
            // Numeric fields are right-aligned, so pad or trim on the left.
            acc + if (value.size >= length) value.copyOfRange(value.size - length, value.size)
            else ByteArray(length - value.size) + value
        }
    }

    fun entries(pdol: ByteArray): List<Pair<Int, Int>> {
        val out = mutableListOf<Pair<Int, Int>>()
        var i = 0
        while (i < pdol.size) {
            var tag = pdol[i++].u()
            if (tag and 0x1F == 0x1F) {
                do {
                    if (i >= pdol.size) return out
                    tag = (tag shl 8) or pdol[i].u()
                } while (pdol[i++].u() and 0x80 != 0)
            }
            if (i >= pdol.size) return out
            out += tag to pdol[i++].u()
        }
        return out
    }
}
