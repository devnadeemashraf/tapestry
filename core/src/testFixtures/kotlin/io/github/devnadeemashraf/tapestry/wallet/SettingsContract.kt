package io.github.devnadeemashraf.tapestry.wallet

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What every [Settings] must do. */
abstract class SettingsContract {
    abstract val settings: Settings

    @Test fun `remembers the discount and keeps it sensible`() = runBlocking {
        assertEquals(10, settings.discountPercent.first())
        settings.setDiscount(80)
        assertEquals(50, settings.discountPercent.first())
    }

    @Test fun `keeps one secret`() = runBlocking {
        val secret = settings.cardSecret()
        assertEquals(32, secret.size)
        assertFalse(secret.all { it == 0.toByte() })
        assertArrayEquals(secret, settings.cardSecret())
    }

    @Test fun `knows an unanswered question from a no`() = runBlocking {
        assertEquals(LowBalance(null, 5), settings.lowBalance.first())
        settings.setLowBalance(LowBalance(false, 3))
        assertEquals(LowBalance(false, 3), settings.lowBalance.first())
        settings.setLowBalance(LowBalance(true, 99))
        assertEquals(LowBalance(true, 10), settings.lowBalance.first())
        settings.setLowBalance(LowBalance(null, 4))
        assertEquals(LowBalance(null, 4), settings.lowBalance.first())
    }

    @Test fun `remembers warnings and the update choice`() = runBlocking {
        assertEquals(emptySet<String>(), settings.warnings.first())
        settings.setWarnings(setOf("a", "b"))
        assertEquals(setOf("a", "b"), settings.warnings.first())
        assertTrue(settings.checksForUpdates.first())
        settings.setChecksForUpdates(false)
        assertFalse(settings.checksForUpdates.first())
    }
}
