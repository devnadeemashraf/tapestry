package io.github.devnadeemashraf.tapestry

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import io.github.devnadeemashraf.tapestry.mascot.Mascot
import io.github.devnadeemashraf.tapestry.mascot.WidgetFace
import io.github.devnadeemashraf.tapestry.mascot.WidgetPainter
import io.github.devnadeemashraf.tapestry.mood.Lines
import io.github.devnadeemashraf.tapestry.mood.Mood
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", application = Application::class)
class MascotTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val painter = WidgetPainter(app)
    private val trips = mapOf(Mood.SOARING to 15, Mood.NERVOUS to 4, Mood.ANGRY to 2, Mood.GROUNDED to 0, Mood.DOZING to 5)
    private val amounts = mapOf(Mood.SOARING to "₹460", Mood.NERVOUS to "₹118.50", Mood.ANGRY to "₹68", Mood.GROUNDED to "₹8", Mood.DOZING to "₹240")

    private fun face(mood: Mood, day: Int = 25) = WidgetFace(
        mood,
        trips.getValue(mood),
        "Office commute",
        amounts.getValue(mood),
        Lines.of(mood, trips.getValue(mood), LocalDate.of(2026, 12, day)),
        "25 Dec",
        surelyEmpty = true,
    )

    private fun sheet(name: String, tiles: List<Bitmap>, columns: Int) {
        val gap = 24
        val cell = tiles.maxOf { it.width } + gap
        val row = tiles.maxOf { it.height } + gap
        val sheet = createBitmap(cell * columns + gap, row * ((tiles.size + columns - 1) / columns) + gap)
        Canvas(sheet).apply {
            drawColor(Color.parseColor("#9AA5B8"))
            tiles.forEachIndexed { i, tile -> drawBitmap(tile, (gap + i % columns * cell).toFloat(), (gap + i / columns * row).toFloat(), null) }
        }
        File("build/outputs/roborazzi").apply { mkdirs() }.resolve("$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun `paints every mood at the sizes launchers use`() {
        sheet(
            "widget-wide",
            Mood.entries.map {
                painter.paint(320, 150, face(it))
            } + painter.paint(320, 150, WidgetFace.of(null, 5, LocalDate.of(2026, 12, 25).atTime(9, 0))),
            2,
        )
        sheet("widget-square", Mood.entries.map { painter.paint(155, 155, face(it)) }, 5)
        val large = WidgetPainter(app.createConfigurationContext(Configuration(app.resources.configuration).apply { fontScale = 1.3f }))
        sheet(
            "widget-large-text",
            listOf(large.paint(320, 150, face(Mood.NERVOUS)), large.paint(155, 155, face(Mood.ANGRY)), large.paint(300, 84, face(Mood.ANGRY))),
            3,
        )
        sheet("widget-short", listOf(Mood.SOARING, Mood.ANGRY).map { painter.paint(300, 84, face(it, 26)) }, 2)
    }

    /** The picture in the widget picker is a real one. Copy it to res/drawable-nodpi when the drawing changes. */
    @Test fun `draws the picker preview`() {
        File("build/outputs/roborazzi/widget_preview.png").apply { parentFile!!.mkdirs() }.outputStream().use {
            painter.paint(300, 150, face(Mood.SOARING).copy(title = "Sample: Office commute")).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun `draws the moods for the website`() = listOf(Mood.SOARING, Mood.NERVOUS, Mood.ANGRY, Mood.GROUNDED).forEach { mood ->
        File("build/outputs/roborazzi/mood-${mood.name.lowercase()}.png").apply { parentFile!!.mkdirs() }.outputStream().use {
            painter.paint(300, 140, face(mood)).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun `words are readable on every sky`() = Mood.entries.forEach {
        val look = Mascot.look(it)
        assertTrue(it.name, ColorUtils.calculateContrast(look.text, look.sky) >= 4.5)
    }

    @Test fun `an unknown fare is never turned into a number of trips`() {
        assertEquals("Scanned 25 Dec", face(Mood.SOARING).copy(tripsLeft = null).fact)
        assertEquals("About 15 trips, 25 Dec", face(Mood.SOARING).fact)
        assertEquals("Probably time to top up", face(Mood.GROUNDED).copy(surelyEmpty = false).fact)
    }

    @Test fun `very large tiles keep their shape`() {
        val tile = painter.paint(800, 300, face(Mood.SOARING))
        assertEquals(800f / 300, tile.width.toFloat() / tile.height, .02f)
    }

    @Test fun `a screen reader hears what the picture shows`() {
        val spoken = face(Mood.ANGRY).spoken
        assertTrue(spoken, listOf("Office commute", "₹68", "25 Dec").all { it in spoken })
    }
}
