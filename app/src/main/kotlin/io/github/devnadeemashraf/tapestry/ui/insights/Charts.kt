package io.github.devnadeemashraf.tapestry.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.devnadeemashraf.tapestry.domain.MonthInsight
import io.github.devnadeemashraf.tapestry.domain.rupees
import io.github.devnadeemashraf.tapestry.ui.theme.sky
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil

/** Money spent so far this month, as a thread, over last month's in grey. Drag to read a day. */
@Composable
fun MonthThread(insight: MonthInsight, modifier: Modifier = Modifier) {
    val sky = MaterialTheme.sky
    val ink = MaterialTheme.colorScheme.onSurface
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ground = MaterialTheme.colorScheme.surface
    val label = MaterialTheme.typography.labelMedium
    val measurer = rememberTextMeasurer()
    var touched by remember(insight) { mutableStateOf<Int?>(null) }

    val days = maxOf(insight.month.lengthOfMonth(), insight.previousRunningPaise.size)
    val top = niceCeiling(maxOf(insight.runningPaise.lastOrNull() ?: 0, insight.previousRunningPaise.lastOrNull() ?: 0))
    val monthName = insight.month.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val previousName = insight.month.minusMonths(1).month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val hasPrevious = (insight.previousRunningPaise.lastOrNull() ?: 0) > 0
    val day = (touched ?: insight.runningPaise.lastIndex).coerceIn(0, days - 1)

    Column(
        modifier.semantics(mergeDescendants = true) {
            contentDescription =
                "Spending through ${insight.month.month}: ${rupees(insight.runningPaise.lastOrNull() ?: 0)} by day ${insight.runningPaise.size}."
        },
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
            Key("$monthName ${day + 1}", insight.runningPaise.getOrNull(day)?.let(::rupees) ?: "No data yet", sky.thread)
            if (hasPrevious) Key(
                "$previousName ${day + 1}",
                insight.previousRunningPaise.getOrNull(day)?.let(::rupees) ?: "No data",
                sky.threadFaint,
                dashed = true,
            )
        }
        Canvas(
            Modifier.fillMaxWidth().height(172.dp).padding(top = 14.dp).pointerInput(insight) {
                fun dayAt(x: Float) = (x / size.width * (days - 1) + .5f).toInt().coerceIn(0, days - 1)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    touched = dayAt(down.position.x)
                    horizontalDrag(down.id) { touched = dayAt(it.position.x); it.consume() }
                }
            },
        ) {
            val bottom = size.height - 24.dp.toPx()
            fun x(i: Int) = size.width * i / (days - 1)
            fun y(paise: Long) = bottom - (bottom - 16.dp.toPx()) * paise / top
            for (step in 0..2) {
                val value = top * step / 2
                drawLine(grid, Offset(0f, y(value)), Offset(size.width, y(value)), 1.dp.toPx())
                if (step > 0) drawText(measurer, rupees(value, true), Offset(0f, y(value) - 18.dp.toPx()), label.copy(color = quiet))
            }
            fun line(points: List<Long>) = Path().apply {
                points.forEachIndexed { i, v -> if (i == 0) moveTo(x(0), y(v)) else lineTo(x(i), y(v)) }
            }
            if (hasPrevious) drawPath(
                line(insight.previousRunningPaise),
                sky.threadFaint,
                style = Stroke(
                    2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())),
                ),
            )
            drawPath(line(insight.runningPaise), sky.thread, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (touched != null) drawLine(ink.copy(alpha = .4f), Offset(x(day), 0f), Offset(x(day), bottom), 1.dp.toPx())
            insight.runningPaise.getOrNull(day)?.let {
                drawCircle(ground, 8.dp.toPx(), Offset(x(day), y(it)))
                drawCircle(sky.thread, 5.dp.toPx(), Offset(x(day), y(it)))
            }
            for (i in listOf(0, 9, 19, days - 1)) {
                val text = measurer.measure("${i + 1}", label.copy(color = quiet))
                drawText(text, topLeft = Offset((x(i) - text.size.width / 2).coerceIn(0f, size.width - text.size.width), bottom + 5.dp.toPx()))
            }
        }
    }
}

@Composable
private fun Key(name: String, value: String, color: androidx.compose.ui.graphics.Color, dashed: Boolean = false) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.width(18.dp).height(4.dp)) {
            drawLine(
                color,
                Offset(0f, center.y),
                Offset(size.width, center.y),
                2.5.dp.toPx(),
                StrokeCap.Round,
                if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())) else null,
            )
        }
        Text("$name, $value", style = MaterialTheme.typography.labelMedium)
    }

@Composable
fun WeekdayBars(byDay: Map<DayOfWeek, Long>, modifier: Modifier = Modifier) {
    val sky = MaterialTheme.sky
    val most = byDay.values.max().coerceAtLeast(1)
    Row(modifier.fillMaxWidth().height(150.dp), Arrangement.spacedBy(6.dp), Alignment.Bottom) {
        byDay.forEach { (day, paise) ->
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = "${day.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}, ${rupees(paise)}"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (paise >
                        0
                    ) rupees((paise + 50) / 100 * 100, true) else "",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                )
                val color = if (paise == most) sky.thread else sky.threadFaint
                Box(Modifier.padding(top = 4.dp).width(24.dp).height((96f * paise / most).coerceAtLeast(2f).dp)) {
                    Canvas(Modifier.matchParentSize()) {
                        val r = CornerRadius(minOf(4.dp.toPx(), size.height / 2))
                        drawPath(Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), topLeft = r, topRight = r)) }, color)
                    }
                }
                Text(
                    day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A round axis top in paise, a little above the largest value. */
internal fun niceCeiling(paise: Long): Long {
    val rupees = (paise / 100.0).coerceAtLeast(1.0)
    val steps = listOf(20, 50, 100, 200, 300, 400, 500, 600, 800, 1000, 1200, 1600, 2000, 3000, 4000, 5000)
    return (steps.firstOrNull { it >= rupees } ?: (ceil(rupees / 2000).toInt() * 2000)) * 100L
}
