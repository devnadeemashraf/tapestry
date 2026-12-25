package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NcmcReaderTest {
    private val now = LocalDateTime.of(2026, 12, 25, 9, 40)
    private val reader = NcmcReader(now = { now }, nonce = { byteArrayOf(1, 2, 3, 4) })
    private val entry = FakeCard.Entry(LocalDateTime.of(2026, 12, 24, 9, 5), 0, 4135, 1, terminal = 0xD001)
    private val exit = FakeCard.Entry(LocalDateTime.of(2026, 12, 24, 9, 32), 270, 4135, 0, terminal = 0xD104, seq = 2)

    @Test fun `reads balance, product and dates`() {
        val card = reader.read(FakeCard())
        assertEquals(38650L, card.balancePaise)
        assertEquals("RuPay Prepaid", card.product)
        assertEquals(LocalDate.of(2031, 7, 31), card.expiry)
        assertEquals("1234", card.pan.takeLast(4))
    }

    @Test fun `decodes an entry and an exit`() {
        val taps = reader.read(FakeCard(records = listOf(listOf(exit, entry)))).taps
        assertEquals(listOf(TapKind.ENTRY, TapKind.EXIT), taps.map { it.kind })
        assertEquals(entry.at, taps[0].at)
        assertEquals(2700L, taps[1].farePaise)
        assertEquals(41350L, taps[1].balanceBeforePaise)
        assertEquals("099999", taps[1].operator)
        assertEquals("00D104", taps[1].terminal)
    }

    @Test fun `the same tap in several log records counts once`() {
        val taps = reader.read(FakeCard(records = listOf(listOf(exit, entry), listOf(entry)))).taps
        assertEquals(2, taps.size)
    }

    @Test fun `a fare decides exit when the status code is swapped`() {
        val swapped = exit.copy(status = 1)
        assertEquals(TapKind.EXIT, reader.read(FakeCard(records = listOf(listOf(swapped)))).taps.single().kind)
    }

    @Test fun `operators that log in UTC are shifted to Indian time`() {
        val bus = exit.copy(operator = 0x050000)
        assertEquals(exit.at.plusMinutes(330), reader.read(FakeCard(records = listOf(listOf(bus)))).taps.single().at)
    }

    @Test fun `skips the log when the card hides its effective date`() {
        assertTrue(reader.read(FakeCard(issued = null)).taps.isEmpty())
    }

    @Test fun `rejects cards that are not RuPay or have no wallet`() {
        assertThrows(NotNcmcException::class.java) { reader.read(FakeCard(rupay = false)) }
        assertThrows(NotNcmcException::class.java) { reader.read(FakeCard(hasWallet = false)) }
    }

    @Test fun `only ever sends read commands`() {
        val card = FakeCard(records = listOf(listOf(exit, entry)))
        reader.read(card)
        assertTrue(card.sent.map { it[1].u() }.toSet().all { it in setOf(0xA4, 0xA8, 0xB2) })
    }

    @Test fun `diagnostics never contain the card number`() {
        val result = reader.read(FakeCard())
        assertFalse(result.diagnostics.any { result.pan in it })
        assertFalse(result.pan in result.toString())
    }

    @Test fun `fills an unusual PDOL to the length the card asked for`() {
        val pdol = "9F66049A039F37045F2A02".unhex()
        val answer = Pdol.answer(pdol, now, byteArrayOf(1, 2, 3, 4))
        assertEquals("FF80F000" + "261225" + "01020304" + "0356", answer.hex())
    }

    @Test fun `broken TLV data does not throw`() {
        assertTrue(Tlv.parse("9F".unhex()).isEmpty())
        assertTrue(Tlv.parse("5A20AA".unhex()).isEmpty())
        assertNull(Tlv.parse("5A01AA9F3805".unhex()).find(0x9F38))
        val random = java.util.Random(7)
        repeat(5_000) { Tlv.parse(ByteArray(random.nextInt(64)).also(random::nextBytes)) }
    }
}
