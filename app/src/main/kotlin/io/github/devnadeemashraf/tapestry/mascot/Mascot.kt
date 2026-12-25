package io.github.devnadeemashraf.tapestry.mascot

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import androidx.core.graphics.toColorInt
import io.github.devnadeemashraf.tapestry.mood.Mood
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tapestry's kite with a face. It is drawn by hand on a plain canvas, so the widget, notifications and
 * screens share one drawing. Each trip left is a knot on its string, up to [MOST_KNOTS]. An unknown number has none.
 */
object Mascot {
    const val MOST_KNOTS = 5

    private val PAPER = "#EEF3FF".toColorInt()
    private val INK = "#14204A".toColorInt()
    private val COBALT = "#1C4FD8".toColorInt()
    private val MAGENTA = "#DB1F64".toColorInt()
    private val MARIGOLD = "#FFB01F".toColorInt()

    /** The sky behind each mood, what is written on it, and the kite's own two colours. */
    class Look(val sky: Int, val text: Int, val wings: Int, val tail: Int, val tilt: Float)

    fun look(mood: Mood) = when (mood) {
        Mood.SOARING -> Look(COBALT, Color.WHITE, MARIGOLD, MAGENTA, 9f)
        Mood.NERVOUS -> Look(MARIGOLD, INK, COBALT, MAGENTA, -5f)
        Mood.ANGRY -> Look(MAGENTA, Color.WHITE, MARIGOLD, INK, -3f)
        Mood.GROUNDED -> Look(INK, Color.WHITE, MAGENTA, MARIGOLD, 26f)
        Mood.DOZING -> Look("#33427A".toColorInt(), Color.WHITE, COBALT, MARIGOLD, -14f)
    }

    /** Draws into a square of [size] pixels at [left], [top]. The string leaves through the bottom. */
    fun draw(canvas: Canvas, left: Float, top: Float, size: Float, mood: Mood, tripsLeft: Int?) {
        val look = look(mood)
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(size / BOX, size / BOX)
        if (mood == Mood.GROUNDED) branch(canvas)
        string(canvas, look, mood, tripsLeft)
        kite(canvas, look, mood)
        canvas.restore()
    }

    private fun kite(canvas: Canvas, look: Look, mood: Mood) {
        canvas.translate(CENTER_X, CENTER_Y)
        canvas.rotate(look.tilt)
        body(canvas, look, mood)
        when (mood) {
            Mood.SOARING -> happy(canvas)
            Mood.NERVOUS -> nervous(canvas)
            Mood.ANGRY -> angry(canvas)
            Mood.GROUNDED -> fedUp(canvas)
            Mood.DOZING -> asleep(canvas, look)
        }
    }

    /** Only the kite, for places that draw their own string. */
    fun drawKite(canvas: Canvas, left: Float, top: Float, size: Float, mood: Mood) {
        canvas.save()
        canvas.translate(left, top)
        canvas.scale(size / BOX, size / BOX)
        kite(canvas, look(mood), mood)
        canvas.restore()
    }

    private const val BOX = 100f
    private const val CENTER_X = 52f
    private const val CENTER_Y = 42f

    /** Far enough right to leave any picture the kite is drawn in. */
    private const val OFF_THE_EDGE = 180f
    private const val WIDE = 32f
    private const val TALL = 35f

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).also { it.color = color }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).also {
        it.color = color
        it.style = Paint.Style.STROKE
        it.strokeWidth = width
        it.strokeCap = Paint.Cap.ROUND
        it.strokeJoin = Paint.Join.ROUND
    }

    private fun shape(vararg xy: Float) = Path().apply {
        moveTo(xy[0], xy[1])
        for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
        close()
    }

    private fun string(canvas: Canvas, look: Look, mood: Mood, tripsLeft: Int?) {
        val angle = Math.toRadians(look.tilt.toDouble())
        val x = CENTER_X - sin(angle).toFloat() * TALL
        val y = CENTER_Y + cos(angle).toFloat() * TALL
        val path = Path().apply {
            moveTo(x, y)
            // Snapped when there is nothing left on the card.
            if (mood == Mood.GROUNDED) cubicTo(x - 6f, y + 8f, x + 6f, y + 10f, x - 3f, y + 17f)
            else cubicTo(x + 2f, y + 16f, x - 22f, y + 6f, x - 34f, BOX + 2f)
        }
        canvas.drawPath(path, stroke(look.text, 1.5f))
        if (tripsLeft == null || mood == Mood.GROUNDED || mood == Mood.DOZING) return
        val measure = PathMeasure(path, false)
        val at = FloatArray(2)
        repeat(tripsLeft.coerceIn(0, MOST_KNOTS)) { knot ->
            measure.getPosTan(measure.length * (.42f + knot * .125f), at, null)
            canvas.drawCircle(at[0], at[1], 2.1f, fill(look.text))
        }
    }

    private fun body(canvas: Canvas, look: Look, mood: Mood) {
        canvas.drawPath(shape(0f, TALL - 6f, 11f, TALL + 11f, 0f, TALL + 6f, -11f, TALL + 11f), fill(look.tail))
        canvas.drawPath(shape(0f, -TALL, WIDE, 0f, 0f, TALL, -WIDE, 0f), fill(PAPER))
        val inner = WIDE * .62f
        val edge = TALL * (1 - .62f)
        for (side in listOf(-1f, 1f)) {
            canvas.drawPath(shape(side * WIDE, 0f, side * inner, -edge, side * inner, edge), fill(look.wings))
        }
        // Bamboo, kept faint so the face stays clear.
        val bamboo = stroke(INK, 1f).also { it.alpha = if (mood == Mood.GROUNDED) 90 else 60 }
        canvas.drawLine(0f, -TALL, 0f, -TALL * .5f, bamboo)
        canvas.drawPath(Path().apply { moveTo(-WIDE, 0f); quadTo(0f, -TALL * 1.02f, WIDE, 0f) }, bamboo)
        if (mood == Mood.GROUNDED) {
            // Mended once already.
            val stitch = stroke(INK, 1.3f)
            canvas.drawLine(-15f, 13f, -7f, 21f, stitch)
            for (i in 0..2) canvas.drawLine(-15.5f + i * 3.4f, 17.5f + i * 3.2f, -11.5f + i * 3.4f, 13.5f + i * 3.2f, stitch)
        }
    }

    private fun happy(canvas: Canvas) {
        for (side in listOf(-1f, 1f)) {
            canvas.drawOval(RectF(side * 9f - 4f, -9f, side * 9f + 4f, 2f), fill(INK))
            canvas.drawCircle(side * 9f + 1.3f, -5.6f, 1.5f, fill(Color.WHITE))
            canvas.drawCircle(side * 14.5f, 5.5f, 2.6f, fill(MAGENTA).also { it.alpha = 150 })
        }
        canvas.drawPath(
            Path().apply { moveTo(-7f, 6f); quadTo(0f, 17f, 7f, 6f); close() },
            fill(INK),
        )
        canvas.drawPath(Path().apply { moveTo(-3.6f, 10.4f); quadTo(0f, 8.4f, 3.6f, 10.4f); quadTo(0f, 13.2f, -3.6f, 10.4f) }, fill(MAGENTA))
    }

    private fun eye(canvas: Canvas, x: Float, y: Float, radius: Float, pupil: Float, lookX: Float, lookY: Float) {
        canvas.drawCircle(x, y, radius, fill(Color.WHITE))
        canvas.drawCircle(x + lookX, y + lookY, pupil, fill(INK))
        canvas.drawCircle(x, y, radius, stroke(INK, 1.5f))
    }

    private fun nervous(canvas: Canvas) {
        val brow = stroke(INK, 2.4f)
        for (side in listOf(-1f, 1f)) {
            eye(canvas, side * 9f, -2f, 6.6f, 2.2f, -1.4f, 3f)
            canvas.drawLine(side * 14f, -11.5f, side * 5.5f, -15f, brow)
        }
        canvas.drawPath(
            Path().apply { moveTo(-7f, 11.5f); quadTo(-4.6f, 8f, -2.3f, 11.5f); quadTo(0f, 15f, 2.3f, 11.5f); quadTo(4.6f, 8f, 7f, 11.5f) },
            stroke(INK, 2.2f),
        )
        canvas.drawPath(
            Path().apply {
                moveTo(25f, -30f); cubicTo(30.5f, -21.5f, 28f, -18.5f, 25f, -18.5f); cubicTo(22f, -18.5f, 19.5f, -21.5f, 25f, -30f)
            },
            fill(COBALT),
        )
    }

    /** An eye with its top cut off by a heavy brow. */
    private fun glare(canvas: Canvas, side: Float, slope: Float) {
        val lid = shape(side * 18f, -12f, side * 1.5f, -12f + slope, side * 1.5f, 12f, side * 18f, 12f)
        canvas.save()
        canvas.clipPath(lid)
        eye(canvas, side * 9.5f, -1.5f, 7f, 2.9f, -side * 1.6f, 1.2f)
        canvas.restore()
        canvas.drawLine(side * 17f, -11.6f, side * 2.8f, -12f + slope * .92f, stroke(INK, 4f))
    }

    private fun angry(canvas: Canvas) {
        glare(canvas, -1f, 10f)
        glare(canvas, 1f, 10f)
        val mouth = RectF(-9f, 9f, 9f, 16.5f)
        canvas.drawRoundRect(mouth, 3f, 3f, fill(Color.WHITE))
        val line = stroke(INK, 1.4f)
        for (tooth in listOf(-4.5f, 0f, 4.5f)) canvas.drawLine(tooth, mouth.top, tooth, mouth.bottom, line)
        canvas.drawLine(mouth.left, mouth.centerY(), mouth.right, mouth.centerY(), line)
        canvas.drawRoundRect(mouth, 3f, 3f, stroke(INK, 2f))
    }

    private fun fedUp(canvas: Canvas) {
        glare(canvas, -1f, 6f)
        canvas.drawPath(Path().apply { moveTo(5f, -4f); lineTo(14f, -1f); lineTo(5f, 2.5f) }, stroke(INK, 2.4f))
        canvas.drawPath(Path().apply { moveTo(-3f, 14f); quadTo(3f, 7.5f, 9.5f, 11.5f) }, stroke(INK, 2.6f))
    }

    private fun asleep(canvas: Canvas, look: Look) {
        val lash = stroke(INK, 2.2f)
        for (side in listOf(-1f, 1f)) canvas.drawPath(Path().apply { moveTo(side * 14f, -2f); quadTo(side * 9f, 3.5f, side * 4f, -2f) }, lash)
        canvas.drawOval(RectF(-2.4f, 7f, 2.4f, 12f), fill(INK))
        canvas.rotate(-look.tilt)
        for ((x, y, size) in listOf(Triple(24f, -20f, 5f), Triple(32f, -31f, 7f))) {
            canvas.drawPath(Path().apply { moveTo(x, y); lineTo(x + size, y); lineTo(x, y + size); lineTo(x + size, y + size) }, stroke(look.text, 1.7f))
        }
    }

    private fun branch(canvas: Canvas) {
        val wood = stroke("#5A6796".toColorInt(), 4f)
        canvas.drawPath(Path().apply { moveTo(OFF_THE_EDGE, 60f); quadTo(130f, 66f, 104f, 66f); cubicTo(80f, 66f, 62f, 78f, 34f, 74f) }, wood)
        wood.strokeWidth = 2.6f
        canvas.drawPath(Path().apply { moveTo(74f, 69.5f); quadTo(74f, 56f, 86f, 48f) }, wood)
        canvas.drawPath(Path().apply { moveTo(50f, 75.5f); quadTo(44f, 84f, 34f, 86f) }, wood)
    }
}
