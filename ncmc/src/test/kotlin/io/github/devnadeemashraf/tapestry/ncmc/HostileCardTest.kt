package io.github.devnadeemashraf.tapestry.ncmc

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whatever a card sends back, reading ends in a snapshot or a clear refusal, never a crash. */
class HostileCardTest {
    private val now = LocalDateTime.of(2026, 12, 25, 9, 40)
    private val reader = NcmcReader(now = { now }, nonce = { ByteArray(4) })
    private val history = listOf(
        listOf(FakeCard.Entry(now.minusDays(1), 270, 4135, 0), FakeCard.Entry(now.minusDays(1).minusMinutes(30), 0, 4135, 1)),
    )

    private fun survives(seed: Int, channel: CardChannel) {
        try {
            val card = reader.read(channel)
            assertTrue("seed $seed", card.pan.length >= 12)
            assertTrue("seed $seed", card.taps.all { it.farePaise >= 0 })
        } catch (_: NotNcmcException) {
            // A clear refusal is a fine answer.
        } catch (e: Exception) {
            throw AssertionError("seed $seed broke the reader", e)
        }
    }

    @Test fun `random replies`() = repeat(5_000) { seed ->
        val random = Random(seed)
        survives(seed) { random.nextBytes(random.nextInt(0, 260)) }
    }

    @Test fun `random replies that claim success`() = repeat(5_000) { seed ->
        val random = Random(seed)
        survives(seed) { random.nextBytes(random.nextInt(0, 260)) + "9000".unhex() }
    }

    @Test fun `a real card with bytes flipped, dropped or cut short`() = repeat(10_000) { seed ->
        val random = Random(seed)
        val card = FakeCard(records = history)
        survives(seed) { command ->
            val reply = card.transceive(command)
            when (random.nextInt(6)) {
                0 -> reply.copyOf().also { it[random.nextInt(it.size)] = random.nextInt().toByte() }
                1 -> reply.copyOf(random.nextInt(reply.size + 1))
                2 -> reply.toMutableList().also { it.removeAt(random.nextInt(it.size)) }.toByteArray()
                else -> reply
            }
        }
    }

    @Test fun `a balance with letters in it is unknown, not a crash or a guess`() {
        val card = FakeCard()
        val snapshot = reader.read { command ->
            card.transceive(command).also { reply ->
                val at = reply.toList().windowed(2).indexOf("DF33".unhex().toList())
                if (at >= 0) reply[at + 3 + 25] = 0xAB.toByte()
            }
        }
        assertEquals(null, snapshot.balancePaise)
    }

    @Test fun `every fare and balance the format can hold comes back unchanged`() {
        val random = Random(1)
        repeat(2_000) {
            val fare = random.nextInt(1, 0x10000)
            val before = random.nextInt(0, 0x100000)
            val at = LocalDate.of(2026, 8, 1).atStartOfDay().plusMinutes(random.nextLong(1, 0x1000000))
            val tap = reader.read(FakeCard(records = listOf(listOf(FakeCard.Entry(at, fare, before, 0))))).taps.single()
            assertEquals(Triple(at, fare * 10L, before * 10L), Triple(tap.at, tap.farePaise, tap.balanceBeforePaise))
        }
    }
}
