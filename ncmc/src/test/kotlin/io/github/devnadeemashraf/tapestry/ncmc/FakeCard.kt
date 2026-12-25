package io.github.devnadeemashraf.tapestry.ncmc

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** A simulated NCMC card. Every number here is made up. */
internal class FakeCard(
    private val pan: String = "6070000000001234",
    private val issued: LocalDate? = LocalDate.of(2026, 8, 1),
    private val balancePaise: Long = 38650,
    private val records: List<List<Entry>> = emptyList(),
    private val hasWallet: Boolean = true,
    private val pdol: ByteArray? = null,
    private val rupay: Boolean = true,
) : CardChannel {

    data class Entry(
        val at: LocalDateTime,
        val fareTenPaise: Int,
        val beforeTenPaise: Int,
        val status: Int,
        val terminal: Int = 0x00D001,
        val operator: Int = 0x099999,
        val seq: Int = 1,
    )

    val sent = mutableListOf<ByteArray>()

    override fun transceive(command: ByteArray): ByteArray {
        sent += command
        return when (command[1].u()) {
            0xA4 -> select(command)
            0xA8 -> ok(tlv("77", tlv("82", "3800".unhex()) + tlv("94", "08030300".unhex()) + if (hasWallet) tlv("DF33", wallet()) else ByteArray(0)))
            0xB2 -> record(command[3].u() ushr 3, command[2].u())
            else -> error("Unexpected instruction ${command[1].u().toString(16)}")
        }
    }

    private fun select(c: ByteArray): ByteArray {
        if (c.copyOfRange(5, 5 + c[4]).toString(Charsets.US_ASCII).startsWith("2PAY")) return NOT_FOUND
        if (!rupay) return NOT_FOUND
        val inner = tlv("50", "RuPay Prepaid".toByteArray()) + (pdol?.let { tlv("9F38", it) } ?: ByteArray(0)) +
            tlv("BF0C", tlv("9F4D", "100A".unhex()))
        return ok(tlv("6F", tlv("A5", inner)))
    }

    private fun wallet() = ByteArray(23) + "%012d".format(balancePaise).unhex() + ByteArray(3)

    private fun record(file: Int, number: Int): ByteArray = when {
        file == 1 && number == 3 -> ok(
            tlv(
                "70",
                tlv("5A", pan.unhex()) + tlv("5F24", "310731".unhex()) +
                    (issued?.let { tlv("5F25", "%02d%02d%02d".format(it.year % 100, it.monthValue, it.dayOfMonth).unhex()) } ?: ByteArray(0)),
            ),
        )
        file == 16 && number <= records.size -> ok("AABBCC".unhex() + "FF01".unhex() + area(records[number - 1]) + ByteArray(4))
        else -> NOT_FOUND
    }

    private fun area(entries: List<Entry>): ByteArray {
        val a = ByteArray(ServiceArea.LENGTH)
        a[0] = 0x10
        entries.forEachIndexed { i, e ->
            val minutes = Duration.between(issued!!.atStartOfDay(), e.at).toMinutes().toInt()
            put(a, 21 + i * 17, 3, e.operator)
            put(a, 24 + i * 17, 3, e.terminal)
            put(a, 27 + i * 17, 3, minutes)
            put(a, 30 + i * 17, 2, e.seq)
            put(a, 32 + i * 17, 2, e.fareTenPaise)
            put(a, 34 + i * 17, 3, (e.beforeTenPaise shl 4) or e.status)
        }
        return a
    }

    private fun put(a: ByteArray, at: Int, size: Int, value: Int) =
        repeat(size) { a[at + it] = (value ushr (8 * (size - 1 - it))).toByte() }

    private fun ok(data: ByteArray) = data + "9000".unhex()

    companion object {
        val NOT_FOUND = "6A82".unhex()
        fun tlv(tag: String, value: ByteArray): ByteArray {
            val length = if (value.size < 128) byteArrayOf(value.size.toByte()) else byteArrayOf(0x81.toByte(), value.size.toByte())
            return tag.unhex() + length + value
        }
    }
}
