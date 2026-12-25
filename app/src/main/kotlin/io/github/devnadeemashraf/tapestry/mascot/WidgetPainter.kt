package io.github.devnadeemashraf.tapestry.mascot

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import io.github.devnadeemashraf.tapestry.R
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.mood.Lines
import io.github.devnadeemashraf.tapestry.mood.Mood
import io.github.devnadeemashraf.tapestry.mood.Moods
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Everything the widget says, worked out before anything is drawn. [tripsLeft] is null when there is no fare to go by. */
data class WidgetFace(
    val mood: Mood,
    val tripsLeft: Int?,
    val title: String,
    val amount: String,
    val line: String,
    val scanned: String?,
    val surelyEmpty: Boolean = false,
) {
    /** The picture has no text a screen reader can find, so this says it all. */
    val spoken get() = listOfNotNull(title, amount, line, scanned?.let { "Scanned $it" }).joinToString(". ")

    /** The fact behind the mood, for tiles without room for the kite's own words. */
    val fact get() = when {
        mood == Mood.GROUNDED -> if (surelyEmpty) "Top up to fly" else "Probably time to top up"
        mood == Mood.DOZING || tripsLeft == null -> scanned?.let { "Scanned $it" } ?: "Tap to scan"
        else -> (if (tripsLeft == 1) "About 1 trip" else "About $tripsLeft trips") + scanned?.let { ", $it" }.orEmpty()
    }

    companion object {
        private val day = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

        fun of(card: TravelCard?, warnAt: Int, now: LocalDateTime): WidgetFace {
            val mood = Moods.of(card, warnAt, now)
            val left = card?.let { Moods.tripsLeft(it, now) }
            val line = Lines.of(mood, left ?: 0, now.toLocalDate())
            if (card == null) return WidgetFace(mood, null, "Tapestry", "No card yet", line, null)
            return WidgetFace(
                mood,
                left,
                if (card.sample) "Sample: ${card.nickname}" else card.nickname,
                card.balancePaise?.let { rupees(it, dropZeroPaise = true) } ?: "No balance",
                line,
                card.scannedAt.format(day),
                Moods.isSurelyEmpty(card),
            )
        }
    }
}

/** Paints the whole widget as one picture. Launchers can't use the app's font, and an update can change this freely. */
class WidgetPainter(private val context: Context) {
    private val font: Typeface by lazy { ResourcesCompat.getFont(context, R.font.anek_latin) ?: Typeface.DEFAULT }

    fun paint(widthDp: Int, heightDp: Int, face: WidgetFace): Bitmap {
        // Very large tiles are drawn smaller as a whole, so they keep their shape.
        val density = context.resources.displayMetrics.density
        val dp = minOf(density, LARGEST / maxOf(widthDp, heightDp, 1).toFloat())
        val width = (widthDp * dp).toInt().coerceAtLeast(1)
        val height = (heightDp * dp).toInt().coerceAtLeast(1)
        val sp = dp * context.resources.configuration.fontScale.coerceIn(1f, LARGEST_TEXT)
        return createBitmap(width, height).also { Tile(Canvas(it), width.toFloat(), height.toFloat(), dp, sp, face).draw() }
    }

    /** One drawing. [sp] is [dp] with the rider's text size applied. */
    private inner class Tile(
        private val canvas: Canvas,
        private val width: Float,
        private val height: Float,
        private val dp: Float,
        private val sp: Float,
        private val face: WidgetFace,
    ) {
        private val look = Mascot.look(face.mood)

        fun draw() {
            val shape = Path().apply { addRoundRect(RectF(0f, 0f, width, height), CORNER * dp, CORNER * dp, Path.Direction.CW) }
            canvas.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = look.sky })
            if (width > height * WIDE_FROM) wide() else square()
        }

        private fun wide() {
            val pad = 16 * dp
            val kite = minOf(height, width * .44f)
            Mascot.draw(canvas, width - kite - 4 * dp, height - kite, kite, face.mood, face.tripsLeft)
            val column = width - kite - pad - 2 * dp
            val tall = height >= 108 * sp
            val title = if (tall || face.scanned == null) face.title else "${face.title}, ${face.scanned}"
            var y = if (tall) 14 * dp else 9 * dp
            y += text(title, pad, y, column, 13 * sp)
            y += text(face.amount, pad, y, column, (if (tall) 38 else 27) * sp, BIG)
            y += 2 * dp
            y += text(face.line, pad, y, column, 15 * sp, STRONG, lines = if (tall) 2 else 1)
            val note = height - 14 * dp - 15 * sp
            if (tall && face.scanned != null && y <= note) text("Scanned ${face.scanned}", pad, note, column, 12 * sp)
        }

        private fun square() {
            val pad = 14 * dp
            val words = 61 * sp
            val kite = minOf(width, height - words + 2 * dp)
            Mascot.draw(canvas, (width - kite) / 2, 2 * dp, kite, face.mood, face.tripsLeft)
            // The string fades into the sky before it reaches the words.
            val edge = height - words
            val fade = edge - 8 * dp
            canvas.drawRect(
                0f,
                fade,
                width,
                height - CORNER * dp,
                Paint().also { it.shader = LinearGradient(0f, fade, 0f, edge, look.sky and 0xFFFFFF, look.sky, Shader.TileMode.CLAMP) },
            )
            var y = edge - 1 * dp
            y += text(face.title, pad, y, width - 2 * pad, 12 * sp)
            y += text(face.amount, pad, y, width - 2 * pad, 24 * sp, BIG) - 2 * dp
            text(face.fact, pad, y, width - 2 * pad, 12 * sp)
        }

        /** Draws and returns the height used. Shrinks a single line that is too wide before cutting it off. */
        private fun text(
            words: String,
            x: Float,
            y: Float,
            width: Float,
            size: Float,
            style: String = PLAIN,
            lines: Int = 1,
        ): Float {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).also {
                it.typeface = font
                it.textSize = size
                it.color = look.text
                it.fontVariationSettings = style
                it.fontFeatureSettings = "tnum"
            }
            if (lines == 1) while (paint.textSize > size * .7f && paint.measureText(words) > width) paint.textSize *= .95f
            val layout = StaticLayout.Builder.obtain(words, 0, words.length, paint, width.toInt().coerceAtLeast(1))
                .setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false)
                .setLineSpacing(0f, if (style == BIG) .9f else 1f)
                .setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }
    }

    private companion object {
        const val CORNER = 24
        const val WIDE_FROM = 1.35f
        const val LARGEST = 1200
        const val LARGEST_TEXT = 1.3f
        const val PLAIN = "'wght' 500, 'wdth' 100"
        const val STRONG = "'wght' 650, 'wdth' 100"
        const val BIG = "'wght' 750, 'wdth' 80"
    }
}
