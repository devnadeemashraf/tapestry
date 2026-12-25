package io.github.devnadeemashraf.tapestry

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import io.github.devnadeemashraf.tapestry.companion.KiteCompanion
import io.github.devnadeemashraf.tapestry.companion.KiteWidget
import io.github.devnadeemashraf.tapestry.domain.StationBook
import io.github.devnadeemashraf.tapestry.ncmc.CardSnapshot
import io.github.devnadeemashraf.tapestry.wallet.InMemoryCardStore
import io.github.devnadeemashraf.tapestry.wallet.InMemorySettings
import io.github.devnadeemashraf.tapestry.wallet.LowBalance
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class)
class KiteCompanionTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var time = LocalDateTime.of(2026, 12, 25, 9, 0)
    private val settings = InMemorySettings()
    private val wallet = Wallet(InMemoryCardStore(), settings, StationBook(emptyMap(), emptyMap())) { time }
    private val kite = KiteCompanion(app, wallet, settings) { time }
    private val notifications get() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications

    private fun scan(paise: Long) = runBlocking { wallet.record(CardSnapshot("6070000000001234", "RuPay", null, null, paise, emptyList(), emptyList())) }

    private fun allow() = shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

    @Test fun `warns once, in the evening, about an empty card`() = runBlocking {
        allow()
        settings.setLowBalance(LowBalance(notify = true))
        scan(0)
        kite.warnIfLow()
        assertEquals("the rider has just seen it", 0, notifications.size)
        time = time.withHour(19)
        repeat(2) { kite.warnIfLow() }
        val extras = notifications.single().extras
        assertTrue("Not enough" in extras.getCharSequence(Notification.EXTRA_TITLE)!!)
        assertTrue("₹0" in extras.getCharSequence(Notification.EXTRA_TEXT)!!)
        assertEquals(1, settings.warnings.first().size)
    }

    @Test fun `stays quiet unless the rider and Android both allow it`() = runBlocking {
        scan(0)
        time = time.withHour(19)
        allow()
        kite.warnIfLow()
        settings.setLowBalance(LowBalance(notify = false))
        kite.warnIfLow()
        settings.setLowBalance(LowBalance(notify = true))
        shadowOf(app).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        kite.warnIfLow()
        assertEquals(0, notifications.size)
        assertEquals("a warning nobody saw can still come later", emptySet<String>(), settings.warnings.first())
    }

    @Test fun `the widget shows the card and says it aloud`() = runBlocking {
        val widgets = shadowOf(AppWidgetManager.getInstance(app))
        val id = widgets.createWidget(KiteWidget::class.java, R.layout.widget)
        shadowOf(app.packageManager).addReceiverIfNotPresent(ComponentName(app, KiteWidget::class.java))
        scan(8_00)
        kite.refreshWidgets()
        val picture = widgets.getViewFor(id).findViewById<ImageView>(R.id.widget_picture)
        assertNotNull(picture.drawable)
        assertTrue(picture.contentDescription.toString(), "₹8" in picture.contentDescription)
    }
}
