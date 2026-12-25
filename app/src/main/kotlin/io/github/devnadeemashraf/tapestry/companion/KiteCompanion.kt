package io.github.devnadeemashraf.tapestry.companion

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import io.github.devnadeemashraf.tapestry.MainActivity
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.mascot.Mascot
import io.github.devnadeemashraf.tapestry.mascot.WidgetFace
import io.github.devnadeemashraf.tapestry.mascot.WidgetPainter
import io.github.devnadeemashraf.tapestry.mood.Alert
import io.github.devnadeemashraf.tapestry.mood.Alerts
import io.github.devnadeemashraf.tapestry.mood.Lines
import io.github.devnadeemashraf.tapestry.mood.Mood
import io.github.devnadeemashraf.tapestry.mood.Moods
import io.github.devnadeemashraf.tapestry.wallet.Settings
import io.github.devnadeemashraf.tapestry.wallet.Wallet
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

/** The kite outside the app: on the home screen and in notifications. */
class KiteCompanion(
    private val context: Context,
    private val wallet: Wallet,
    private val settings: Settings,
    private val now: () -> LocalDateTime,
) {
    private val painter = WidgetPainter(context)

    // ---- widget

    suspend fun refreshWidgets() {
        val widgets = AppWidgetManager.getInstance(context) ?: return
        val ids = widgets.getAppWidgetIds(ComponentName(context, KiteWidget::class.java))
        if (ids.isEmpty()) return
        val warnAt = settings.lowBalance.first().trips
        val face = WidgetFace.of(Moods.facing(wallet.cards.first(), warnAt, now()), warnAt, now())
        for (id in ids) widgets.updateAppWidget(id, views(widgets.getAppWidgetOptions(id), face))
    }

    private fun views(options: Bundle, face: WidgetFace): RemoteViews {
        val sizes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) sizes(options) else emptyList()
        if (sizes.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return RemoteViews(sizes.associateWith { picture(it.width.toInt(), it.height.toInt(), face) })
        }
        fun size(key: String, usual: Int) = options.getInt(key).takeIf { it > 0 } ?: usual
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val width = size(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, WIDTH)
        val height = size(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, HEIGHT)
        return picture(width, height, face)
    }

    @Suppress("DEPRECATION") // The typed version needs Android 13.
    private fun sizes(options: Bundle): List<SizeF> =
        options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES).orEmpty().distinct().take(MOST_SIZES)

    private fun picture(width: Int, height: Int, face: WidgetFace) = RemoteViews(context.packageName, R.layout.widget).apply {
        setImageViewBitmap(R.id.widget_picture, painter.paint(width, height, face))
        setContentDescription(R.id.widget_picture, face.spoken)
        setOnClickPendingIntent(R.id.widget_picture, openApp())
    }

    // ---- low balance

    suspend fun warnIfLow() {
        val choice = settings.lowBalance.first()
        if (choice.notify != true || !mayNotify(context)) return
        val given = settings.warnings.first()
        val cards = wallet.cards.first()
        val alert = Alerts.next(cards, choice.trips, given, now()) ?: return
        show(alert)
        // Only warnings about the current scan of a card we still have can come up again.
        val current = cards.map { "${it.id}|${it.scannedAt}|" }
        settings.setWarnings(given.filter { key -> current.any(key::startsWith) }.toSet() + alert.key)
    }

    @SuppressLint("MissingPermission") // Checked by mayNotify.
    private fun show(alert: Alert) {
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Low balance", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "When a card is running out of trips"
            },
        )
        val card = alert.card
        val balance = rupees(card.balancePaise ?: 0, dropZeroPaise = true)
        val facts = when {
            alert.mood != Mood.GROUNDED -> "About ${alert.tripsLeft} ${if (alert.tripsLeft == 1) "trip" else "trips"} left"
            Moods.isSurelyEmpty(card) -> "Not enough for a usual trip"
            else -> "Probably not enough for a usual trip"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(portrait(alert))
            .setColor(Mascot.look(alert.mood).sky)
            .setContentTitle("$facts on ${card.nickname}")
            .setContentText("${Lines.of(alert.mood, alert.tripsLeft, now().toLocalDate())} It had $balance at your last scan.")
            .setStyle(NotificationCompat.BigTextStyle())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        manager.notify(card.id, NOTIFICATION, notification)
    }

    private fun portrait(alert: Alert): Bitmap = createBitmap(PORTRAIT, PORTRAIT).also {
        val size = PORTRAIT.toFloat()
        val canvas = Canvas(it)
        canvas.drawRoundRect(0f, 0f, size, size, size / 5, size / 5, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Mascot.look(alert.mood).sky })
        Mascot.draw(canvas, 0f, 0f, size, alert.mood, alert.tripsLeft)
    }

    private fun openApp() = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)

    companion object {
        private const val CHANNEL = "low_balance"
        private const val NOTIFICATION = 1
        private const val PORTRAIT = 192
        private const val WIDTH = 300
        private const val HEIGHT = 150
        private const val MOST_SIZES = 2

        fun mayNotify(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                )

        /** Null when the launcher doesn't let apps offer their widgets. */
        fun widgetOffer(context: Context): (() -> Unit)? {
            val widgets = AppWidgetManager.getInstance(context)?.takeIf { it.isRequestPinAppWidgetSupported } ?: return null
            return { widgets.requestPinAppWidget(ComponentName(context, KiteWidget::class.java), null, null) }
        }
    }
}
