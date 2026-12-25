package io.github.devnadeemashraf.tapestry.ui.card

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.ui.theme.Cobalt
import io.github.devnadeemashraf.tapestry.ui.theme.Ink
import io.github.devnadeemashraf.tapestry.ui.theme.Leaf
import io.github.devnadeemashraf.tapestry.ui.theme.Magenta
import io.github.devnadeemashraf.tapestry.ui.theme.Marigold
import io.github.devnadeemashraf.tapestry.ui.theme.Paper

/** One paper kite: a card's ground colour and the tissue panels pasted onto it. */
enum class Kite(val title: String, val ground: Color, val ink: Color, val edge: Color, val a: Color, val b: Color, val c: Color) {
    GULABI("Gulabi", Magenta, Color.White, Color(0xFFA8124A), Marigold, Ink, Paper),
    DHAANI("Dhaani", Leaf, Color.White, Color(0xFF04543A), Paper, Marigold, Cobalt),
    BASANTI("Basanti", Marigold, Ink, Color(0xFFD08A08), Magenta, Leaf, Paper),
    NEEL("Neel", Ink, Color.White, Color(0xFF0A1230), Color(0xFF4F7BFF), Magenta, Marigold),
    ;

    companion object { fun of(index: Int) = entries[Math.floorMod(index, entries.size)] }
}

/** Where the spine sits across the card, as a fraction of its width. */
const val KITE_X = 0.73f

private class Frame(size: Size) {
    /** Not called "center": inside a draw block that would mean the card's centre. */
    val middle = Offset(size.width * KITE_X, size.height * 0.47f)
    val r = size.height * 0.60f
    val top = middle + Offset(0f, -r)
    val right = middle + Offset(r, 0f)
    val bottom = middle + Offset(0f, r)
    val left = middle + Offset(-r, 0f)
}

private fun shape(vararg points: Pair<Float, Float>) = Path().apply {
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
    close()
}

private fun diamond(at: Offset, r: Float) = shape(at.x to at.y - r, at.x + r to at.y, at.x to at.y + r, at.x - r to at.y)

/** The kite's outline on a card of this [size]. */
fun kiteBody(size: Size): Path = Frame(size).run { diamond(middle, r) }

/**
 * Draws the kite large and cropped by the card's right side, leaving the left clear for text.
 * Panels are tissue: where two sheets overlap, both colours show through as a third.
 */
fun DrawScope.drawKite(kite: Kite) {
    drawRect(kite.ground)
    Frame(size).run {
        val body = diamond(middle, r)
        // How far neighbouring sheets are pasted over each other.
        val seam = r * .06f
        fun tissue(path: Path, color: Color) = drawPath(path, color, blendMode = BlendMode.Multiply)
        fun tissue(color: Color, from: Offset, to: Offset) =
            drawRect(color, from, Size(to.x - from.x, to.y - from.y), blendMode = BlendMode.Multiply)

        // The tail, pasted under the body.
        drawPath(shape(bottom.x to bottom.y - r * .22f, bottom.x + r * .3f to bottom.y + r * .2f, bottom.x - r * .3f to bottom.y + r * .2f), kite.b)

        clipPath(body) {
            when (kite) {
                Kite.GULABI -> {
                    drawRect(kite.a)
                    tissue(diamond(middle, r * .66f), Magenta)
                    drawPath(diamond(middle, r * .54f), kite.ground)
                    drawCircle(kite.c, r * .24f, middle)
                }
                Kite.DHAANI -> {
                    drawRect(kite.a)
                    tissue(kite.b, Offset(middle.x - seam, top.y), Offset(right.x, bottom.y))
                    tissue(kite.c, Offset(left.x, middle.y - r * .17f), Offset(right.x, middle.y + r * .17f))
                }
                Kite.BASANTI -> {
                    drawRect(kite.c)
                    tissue(kite.a, Offset(middle.x - seam, top.y), Offset(right.x, middle.y + seam))
                    tissue(kite.a, Offset(left.x, middle.y - seam), Offset(middle.x + seam, bottom.y))
                    tissue(kite.b, Offset(left.x, top.y), Offset(middle.x + seam, middle.y + seam))
                }
                Kite.NEEL -> {
                    drawRect(kite.a)
                    fun chevron(y: Float) = shape(
                        left.x to y,
                        middle.x to y - r * .62f,
                        right.x to y,
                        right.x to y + r * .34f,
                        middle.x to y - r * .28f,
                        left.x to y + r * .34f,
                    )
                    val upper = chevron(middle.y - r * .05f)
                    val lower = chevron(middle.y + r * .21f)
                    drawPath(upper, kite.b)
                    drawPath(lower, kite.c)
                    clipPath(upper) { tissue(lower, kite.b) }
                }
            }
        }

        // Bamboo: a straight spine and the bowed spar.
        val bamboo = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
        val wood = Ink.copy(alpha = if (kite == Kite.NEEL) .9f else .75f)
        drawLine(wood, top, bottom, bamboo.width, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(left.x, left.y)
                quadraticTo(middle.x, middle.y - r * 1.02f, right.x, right.y)
            },
            wood,
            style = bamboo,
        )
    }
}

/** The card turned over: the same kite, faint through the back of the paper. */
fun DrawScope.drawKiteBack(kite: Kite) {
    drawKite(kite)
    drawRect(kite.edge.copy(alpha = .88f))
}
