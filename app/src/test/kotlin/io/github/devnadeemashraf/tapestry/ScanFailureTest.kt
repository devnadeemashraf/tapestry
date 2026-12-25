package io.github.devnadeemashraf.tapestry

import io.github.devnadeemashraf.tapestry.ncmc.NotNcmcException
import io.github.devnadeemashraf.tapestry.presentation.ScanState
import io.github.devnadeemashraf.tapestry.presentation.ScanState.Reason
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScanFailureTest {
    private val now = { LocalDateTime.of(2026, 12, 25, 10, 0) }

    @Before fun setMain() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After fun resetMain() = Dispatchers.resetMain()

    private fun scan(reply: () -> ByteArray): ScanState {
        val model = testModel(now)
        var closed = false
        model.onCard({ reply() }, { closed = true })
        assertTrue("the card connection must always be closed", closed)
        return model.scan.value
    }

    @Test fun `a card that moves away asks the rider to try again`() {
        assertEquals(ScanState.Failed(Reason.MOVED), scan { throw IOException() })
        assertEquals(ScanState.Failed(Reason.MOVED), scan { throw SecurityException("Tag is out of date") })
    }

    @Test fun `another kind of card is named as such`() {
        assertEquals(ScanState.Failed(Reason.NOT_NCMC), scan { byteArrayOf(0x6A, 0x82.toByte()) })
        assertEquals(ScanState.Failed(Reason.NOT_NCMC), scan { throw NotNcmcException("Not a smart card", emptyList()) })
    }

    @Test fun `anything else is reported, never a crash`() {
        assertEquals(ScanState.Failed(Reason.UNREADABLE), scan { throw IllegalStateException() })
    }
}
