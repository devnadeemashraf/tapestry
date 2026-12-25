package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The byte-level corners: long lengths, other card layouts, and the block written by the latest gate. */
class DecodingTest {
    private val now = LocalDateTime.of(2026, 12, 25, 9, 40)
    private val reader = NcmcReader(now = { now }, nonce = { ByteArray(4) })
    private val epoch = LocalDate.of(2026, 8, 1)
    private fun tlv(tag: String, value: String) = FakeCard.tlv(tag, value.unhex())

    /** Answers by command, "6A82" for anything not listed. */
    private fun card(vararg replies: Pair<String, ByteArray>, seen: MutableList<String> = mutableListOf()) = CardChannel { command ->
        val key = command.hex().also(seen::add)
        replies.firstOrNull { key.startsWith(it.first) }?.second?.plus("9000".unhex()) ?: "6A82".unhex()
    }
    private val rupay = "00A4040007A0000005241010"
    private val options = "80A8"
    private val wallet = "DF33" + "20" + "00".repeat(23) + "000000001500" + "000000"

    @Test fun `TLV lengths of one, two and three bytes`() {
        for ((prefix, size) in listOf("7F" to 127, "8180" to 128, "820100" to 256, "83000101" to 257)) {
            val node = Tlv.parse("5A".unhex() + prefix.unhex() + ByteArray(size) { 7 }).single()
            assertEquals(size, node.value.size)
            assertEquals(0x5A, node.tag)
        }
        assertTrue(Tlv.parse("5A8400000001AA".unhex()).isEmpty())
        assertTrue(Tlv.parse("5A80AA".unhex()).isEmpty())
    }

    @Test fun `TLV padding, long tags and nesting`() {
        val parsed = Tlv.parse("0000FF".unhex() + "70079F3801AA5A01BB".unhex() + "DF810102CCDD".unhex())
        assertEquals("AA", parsed.find(0x9F38)?.value?.hex())
        assertEquals("BB", parsed.find(0x5A)?.value?.hex())
        assertEquals("CCDD", parsed.find(0xDF8101)?.value?.hex())
        assertNull(parsed.find(0x99))
    }

    @Test fun `hex survives a round trip and refuses half a byte`() {
        assertArrayEquals(byteArrayOf(0, 0x7F, -128, -1), "00 7F 80 FF".unhex())
        assertEquals("007F80FF", byteArrayOf(0, 0x7F, -128, -1).hex())
        assertThrows(IllegalArgumentException::class.java) { "ABC".unhex() }
    }

    @Test fun `commands are exactly what the card expects`() {
        assertEquals("00A4040002ABCD00", Apdu.select("ABCD".unhex()).hex())
        assertEquals("00B2038400", Apdu.readRecord(16, 3).hex())
        assertEquals("80A8000004830201020 0".replace(" ", ""), Apdu.processingOptions("0102".unhex()).hex())
    }

    @Test fun `the usual terminal answer is 37 bytes with the time inside`() {
        val answer = Pdol.answer(null, now, "01020304".unhex()).hex()
        assertEquals("FF80F00001004000000000084800020743" + "261225094000" + "01020304" + "FF013131323834353833", answer)
        assertEquals(37, answer.length / 2)
        assertEquals("0000", Pdol.answer("9F0302".unhex(), now, ByteArray(4)).hex())
        assertEquals("25", Pdol.answer("9A01".unhex(), now, ByteArray(4)).hex())
        assertThrows(IllegalArgumentException::class.java) { Pdol.answer(null, now, ByteArray(3)) }
    }

    @Test fun `reads the number from track data when that is all there is`() {
        val track = tlv("70", "57" + "0B" + "6070000000001234D31072" + "5F2403310731")
        val snapshot = reader.read(card(rupay to tlv("9F12", "52555041592044454249 54".replace(" ", "")), options to tlv("77", wallet), "00B2010C" to track))
        assertEquals("6070000000001234", snapshot.pan)
        assertEquals("RuPay Debit", snapshot.product)
        assertEquals(1500L, snapshot.balancePaise)
        assertEquals(LocalDate.of(2031, 7, 31), snapshot.expiry)
    }

    @Test fun `follows the card's own file list, in either format`() {
        for (reply in listOf(tlv("77", "9404" + "28020300$wallet"), tlv("80", "3800" + "28020300"))) {
            val seen = mutableListOf<String>()
            runCatching { reader.read(card(rupay to tlv("50", "41"), options to reply, seen = seen)) }
            val records = seen.filter { it.startsWith("00B2") }
            assertEquals(listOf("00B2022C00", "00B2032C00", "00B2010C00"), records.take(3))
        }
    }

    @Test fun `reads the log where the card says it is, and stops at the first gap`() {
        val identity = tlv("70", "5A086070000000001234" + "5F2503260801")
        val seen = mutableListOf<String>()
        val entry = "FF01" + area(latestStatus = 1).hex()
        reader.read(
            card(
                rupay to tlv("6F", "9F4D020B03"),
                options to tlv("77", wallet),
                "00B2010C" to identity,
                "00B2015C" to entry.unhex(),
                "00B2025C" to entry.unhex(),
                seen = seen,
            ),
        )
        assertEquals(listOf("00B2015C00", "00B2025C00", "00B2035C00"), seen.filter { it.endsWith("5C00") })
    }

    @Test fun `a card without its number is refused`() {
        assertThrows(NotNcmcException::class.java) { reader.read(card(rupay to tlv("50", "41"), options to tlv("77", wallet))) }
        assertThrows(NotNcmcException::class.java) {
            reader.read(card(rupay to tlv("50", "41"), options to tlv("77", wallet), "00B2010C" to tlv("70", "5A0260 70".replace(" ", ""))))
        }
    }

    private fun area(latestStatus: Int, minutes: Int = 0x000A05) = ByteArray(ServiceArea.LENGTH).also {
        "099999".unhex().copyInto(it, 4)
        "00D104".unhex().copyInto(it, 7)
        byteArrayOf((minutes shr 16).toByte(), (minutes shr 8).toByte(), minutes.toByte()).copyInto(it, 10)
        it[20] = (latestStatus shl 4).toByte()
    }

    @Test fun `the latest block counts only when it is an entry`() {
        val tap = ServiceArea.taps(area(latestStatus = 1), epoch).single()
        assertEquals(CardTap(epoch.atStartOfDay().plusMinutes(0x0A05), "099999", "00D104", 0, TapKind.ENTRY, 0, null), tap)
        assertTrue(ServiceArea.taps(area(latestStatus = 0), epoch).isEmpty())
        assertTrue(ServiceArea.taps(area(latestStatus = 1, minutes = 0), epoch).isEmpty())
    }

    @Test fun `the latest block is not repeated when history already has it`() {
        val area = area(latestStatus = 1)
        area.copyOfRange(4, 13).copyInto(area, 21)
        assertEquals(1, ServiceArea.taps(area, epoch).size)
        area[21 + 5] = 0x05
        assertEquals(2, ServiceArea.taps(area, epoch).size)
    }

    @Test fun `finds the service area at the very end of a record and not in a short one`() {
        val area = area(latestStatus = 1)
        assertArrayEquals(area, ServiceArea.locate("AAFF".unhex() + "FF01".unhex() + area))
        assertNull(ServiceArea.locate("FF01".unhex() + area.copyOf(95)))
        assertNull(ServiceArea.locate(ByteArray(200)))
    }

    @Test fun `penalties, tickets and unknown codes keep their meaning`() {
        val at = now.minusDays(1)
        fun kind(code: Int) = reader.read(FakeCard(records = listOf(listOf(FakeCard.Entry(at, 100, 500, code))))).taps.single().kind
        assertEquals(listOf(TapKind.EXIT, TapKind.PENALTY, TapKind.TICKET, TapKind.OTHER), listOf(0, 2, 3, 4).map(::kind))
    }
}
