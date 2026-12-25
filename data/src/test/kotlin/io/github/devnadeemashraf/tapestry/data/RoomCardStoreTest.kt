package io.github.devnadeemashraf.tapestry.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.ncmc.CardSnapshot
import io.github.devnadeemashraf.tapestry.wallet.CardStoreContract
import io.github.devnadeemashraf.tapestry.wallet.InMemorySettings
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomCardStoreTest : CardStoreContract() {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val file = "contract.db"
    override val store = RoomCardStore.open(context, file)

    @After fun close() {
        store.close()
        context.deleteDatabase(file)
    }

    @Test fun `the card number never reaches the disk`() {
        val wallet = Wallet(store, InMemorySettings(), StationBook(emptyMap(), emptyMap())) { LocalDateTime.of(2026, 12, 25, 10, 0) }
        runBlocking { wallet.record(CardSnapshot("6070000000001234", "RuPay", null, null, 100, emptyList(), emptyList())) }
        store.close()
        val stored = context.getDatabasePath(file).parentFile!!.listFiles()!!
            .filter { it.name.startsWith(file) }.joinToString("") { it.readBytes().toString(Charsets.ISO_8859_1) }
        assertTrue("1234" in stored)
        assertFalse("607000" in stored)
    }
}

@RunWith(RobolectricTestRunner::class)
class DataStoreSettingsTest {
    @Test fun `remembers the discount and keeps one secret`() = runBlocking {
        val settings = DataStoreSettings(ApplicationProvider.getApplicationContext())
        assertEquals(10, settings.discountPercent.first())
        settings.setDiscount(80)
        assertEquals(50, settings.discountPercent.first())
        val secret = settings.cardSecret()
        assertEquals(32, secret.size)
        assertFalse(secret.all { it == 0.toByte() })
        assertArrayEquals(secret, settings.cardSecret())
    }
}
