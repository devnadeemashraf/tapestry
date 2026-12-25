package io.github.devnadeemashraf.tapestry.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.domain.Activity
import io.github.devnadeemashraf.tapestry.domain.MissingSpend
import io.github.devnadeemashraf.tapestry.domain.Ride
import io.github.devnadeemashraf.tapestry.domain.Timeline
import io.github.devnadeemashraf.tapestry.domain.TopUp
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.ncmc.TapKind
import io.github.devnadeemashraf.tapestry.ui.card.KITE_X
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import java.time.LocalDate

/** Where the thread runs down the left of every list. */
val ThreadX = 32.dp
private val ThreadWidth = 2.dp

/** Sky left under the card deck, in dp. The thread crosses it. */
const val SKY_BELOW_CARD = 36
val DeckWidth = 340.dp

/** Lists and charts stop here on wide screens, so amounts stay near their labels. */
val ReadingWidth = 640.dp

private const val KNOT_SMALL = 4f
private const val KNOT_LARGE = 11f

/**
 * The thread leaving the card, sweeping past the balance and dropping into the list below.
 * The deck is centred, or begins at [deckStart] when the balance sits beside it.
 */
@Composable
fun Modifier.threadFromCard(cardId: String, deckStart: Dp? = null): Modifier {
    val color = MaterialTheme.sky.thread
    val onSky = MaterialTheme.sky.onSky
    var drawn by remember(cardId) { mutableStateOf(false) }
    LaunchedEffect(cardId) { drawn = true }
    val progress by animateFloatAsState(if (drawn) 1f else .35f, tween(700), label = "thread")
    return drawBehind {
        val path = Path().apply {
            // Starts under the front card, where the kite's spine meets its lower edge.
            val card = minOf(DeckWidth.toPx(), size.width - 60.dp.toPx())
            val spine = (deckStart?.toPx() ?: (size.width / 2 - card / 2)) + card * (KITE_X + .024f)
            moveTo(spine, -(SKY_BELOW_CARD + 4).dp.toPx())
            if (deckStart != null) {
                cubicTo(spine, size.height * .9f, ThreadX.toPx(), -size.height * .2f, ThreadX.toPx(), size.height)
                return@apply
            }
            cubicTo(size.width * .72f, size.height * .02f, size.width * .93f, size.height * .02f, size.width * .93f, size.height * .36f)
            cubicTo(size.width * .93f, size.height * .72f, size.width * .86f, size.height - 30.dp.toPx(), size.width * .60f, size.height - 26.dp.toPx())
            cubicTo(size.width * .36f, size.height - 20.dp.toPx(), ThreadX.toPx(), size.height - 30.dp.toPx(), ThreadX.toPx(), size.height)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val shown = Path().also { measure.getSegment(0f, measure.length * progress, it, true) }
        val stroke = Stroke(ThreadWidth.toPx(), cap = StrokeCap.Round)
        // White against the sky, magenta once it reaches the page.
        clipRect(top = -200.dp.toPx(), bottom = 0f) { drawPath(shown, onSky, style = stroke) }
        clipRect(top = 0f, bottom = size.height + stroke.width) { drawPath(shown, color, style = stroke) }
    }
}

/** One knot on the thread. A bigger fare ties a bigger knot. */
@Composable
fun ActivityRow(activity: Activity, timeline: Timeline, today: LocalDate, last: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val sky = MaterialTheme.sky
    val ground = MaterialTheme.colorScheme.surface
    val ink = MaterialTheme.colorScheme.onSurface
    val (title, detail, amount) = describe(activity, today)
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "Trip details", onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) {}
            .drawBehind {
                val x = ThreadX.toPx()
                val middle = Offset(x, size.height / 2)
                drawLine(sky.thread, Offset(x, 0f), if (last) middle else Offset(x, size.height), ThreadWidth.toPx())
                knot(activity, (activity as? Ride)?.let(timeline::fareWeight) ?: 0f, middle, sky.thread, ink, ground)
            }
            .heightIn(min = 64.dp)
            .padding(start = 56.dp, end = 24.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(16.dp))
        Text(amount, style = MaterialTheme.typography.titleMedium)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.knot(activity: Activity, weight: Float, at: Offset, thread: Color, ink: Color, ground: Color) {
    when (activity) {
        is Ride -> {
            val radius = (KNOT_SMALL + (KNOT_LARGE - KNOT_SMALL) * weight).dp.toPx()
            drawCircle(ground, radius + 3.dp.toPx(), at)
            drawCircle(thread, radius, at)
        }
        is TopUp -> {
            // A small kite: money going up.
            val r = 9.dp.toPx()
            val kite = Path().apply {
                moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close()
            }
            drawCircle(ground, r + 3.dp.toPx(), at)
            drawPath(kite, ink)
        }
        is MissingSpend -> {
            drawCircle(ground, 9.dp.toPx(), at)
            drawCircle(thread, 6.dp.toPx(), at, style = Stroke(2.dp.toPx()))
        }
    }
}

private fun describe(activity: Activity, today: LocalDate): Triple<String, String, String> = when (activity) {
    is Ride -> Triple(rideTitle(activity), activity.at.friendly(today), rupees(activity.farePaise))
    is TopUp -> Triple("Top-up", "By ${activity.at.friendly(today)}", "+${rupees(activity.amountPaise)}")
    is MissingSpend -> Triple("Older trips", "Before ${activity.at.friendly(today)}", rupees(activity.amountPaise))
}

fun rideTitle(ride: Ride): String {
    val from = ride.from?.name
    val to = ride.to.name
    return when {
        ride.kind == TapKind.PENALTY -> "Penalty" + (to?.let { " at $it" } ?: "")
        from != null && to != null -> "$from to $to"
        to != null -> "To $to"
        from != null -> "From $from"
        else -> "Trip, station not named"
    }
}
