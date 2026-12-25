package io.github.devnadeemashraf.tapestry.ui.card

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.devnadeemashraf.tapestry.ui.common.long
import io.github.devnadeemashraf.tapestry.wallet.TravelCard
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

const val CARD_RATIO = 1.586f
private const val VISIBLE = 3
private val CardShape = RoundedCornerShape(20.dp)

/** A stack of cards. Swipe sends the front one to the back, a tap turns it over. */
@Composable
fun CardDeck(cards: List<TravelCard>, selected: TravelCard, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val front = cards.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
    Box(modifier.fillMaxWidth().aspectRatio(CARD_RATIO)) {
        for (card in cards) {
            key(card.id) {
                val depth = Math.floorMod(cards.indexOf(card) - front, cards.size)
                DeckCard(
                    card,
                    depth,
                    cards.size,
                    onNext = { onSelect(cards[(front + 1) % cards.size].id) },
                )
            }
        }
    }
}

@Composable
private fun DeckCard(card: TravelCard, depth: Int, count: Int, onNext: () -> Unit) {
    val scope = rememberCoroutineScope()
    val motion = rememberMotionAllowed()
    val isFront = depth == 0
    val place by animateFloatAsState(depth.coerceAtMost(VISIBLE).toFloat(), spring(stiffness = Spring.StiffnessMediumLow), label = "place")
    val slide = remember { Animatable(0f) }
    var flipped by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if (flipped && isFront) 180f else 0f, spring(dampingRatio = .75f, stiffness = 180f), label = "turn")
    val lean by rememberDeviceTilt(enabled = motion && isFront)
    var width by remember { mutableFloatStateOf(1f) }

    val rotationY by remember { derivedStateOf { turn + (slide.value / width * 38f).coerceIn(-38f, 38f) + lean.x * -9f } }
    val rotationX by remember { derivedStateOf { 8f + lean.y * 7f } }
    val showsBack by remember { derivedStateOf { cos(rotationY * PI / 180) < 0 } }

    if (depth > VISIBLE && abs(slide.value) < 1f) return

    val action = if (flipped) "Show the front" else "Show card details"
    Box(
        Modifier
            .fillMaxSize()
            .zIndex((count - depth).toFloat())
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = slide.value
                translationY = -place * 15.dp.toPx()
                scaleX = 1f - place * .055f
                scaleY = scaleX
                rotationZ = -3f + place * 4.5f + slide.value / width * 9f
                transformOrigin = TransformOrigin(.5f, .5f)
                alpha = if (place > VISIBLE - .99f) (VISIBLE - place).coerceIn(0f, 1f) else 1f
            }
            .draggable(
                rememberDraggableState { delta -> scope.launch { slide.snapTo(slide.value + delta) } },
                Orientation.Horizontal,
                enabled = isFront,
                onDragStopped = { velocity ->
                    val away = count > 1 && (abs(slide.value) > width * .28f || abs(velocity) > 1400f)
                    scope.launch {
                        if (away) {
                            val direction = if (slide.value + velocity * .1f < 0) -1 else 1
                            slide.animateTo(direction * width * 1.15f, tween(170))
                            flipped = false
                            onNext()
                        }
                        slide.animateTo(0f, spring(dampingRatio = .7f, stiffness = 260f))
                    }
                },
            )
            .then(
                if (!isFront) Modifier.clearAndSetSemantics { } else Modifier
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = action) { flipped = !flipped }
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${card.nickname}, card ending ${card.lastFour}"
                        if (count > 1) customActions = listOf(CustomAccessibilityAction("Next card") { onNext(); true })
                        onClick(action, null)
                    },
            ),
    ) {
        // Everything inside shares one 3D rotation: shadow, edge, then the face.
        val spatial = Modifier.graphicsLayer {
            this.rotationY = rotationY
            this.rotationX = rotationX
            cameraDistance = 14f * density
        }
        CardShadow(rotationY, rotationX)
        val kite = Kite.of(card.kite)
        CardEdge(kite, rotationY, rotationX, spatial)
        Box(spatial.fillMaxSize()) {
            if (showsBack) CardBack(card, kite, Modifier.graphicsLayer { this.rotationY = 180f })
            else CardFront(card, kite, place, rotationY)
        }
    }
}

/** Soft shadow on the sky, sliding away from the side that lifts. */
@Composable
internal fun CardShadow(rotationY: Float, rotationX: Float) = Canvas(Modifier.fillMaxSize()) {
    val shift = Offset(sin(rotationY * PI / 180).toFloat() * -14.dp.toPx(), (10 + rotationX * .8f).dp.toPx())
    for (i in 6 downTo 1) {
        val spread = i * 2.5.dp.toPx()
        drawRoundRect(
            Color(0xFF071340).copy(alpha = .045f),
            shift + Offset(6.dp.toPx() - spread, 6.dp.toPx() - spread),
            androidx.compose.ui.geometry.Size(size.width - 12.dp.toPx() + spread * 2, size.height - 12.dp.toPx() + spread * 2),
            CornerRadius(20.dp.toPx() + spread),
        )
    }
}

/** The card's thickness: thin slices stacked behind the face in the direction it turns away. */
@Composable
internal fun CardEdge(kite: Kite, rotationY: Float, rotationX: Float, modifier: Modifier = Modifier) = Canvas(modifier.fillMaxSize()) {
    val facing = if (cos(rotationY * PI / 180) < 0) -1 else 1
    val dx = sin(rotationY * PI / 180).toFloat() * facing
    val dy = sin(rotationX * PI / 180).toFloat()
    for (slice in 8 downTo 1) {
        val step = slice * .9.dp.toPx()
        drawRoundRect(kite.edge, Offset(-dx * step * 1.6f, dy * step * 2.2f), size, CornerRadius(20.dp.toPx()))
    }
}

@Composable
private fun CardFront(card: TravelCard, kite: Kite, place: Float, rotationY: Float) {
    val veil = MaterialTheme.colorScheme.scrim
    Box(
        Modifier
            .fillMaxSize()
            .clip(CardShape)
            .drawBehind { drawKite(kite) }
            .drawWithContent {
                drawContent()
                // Light raking across the paper as the card turns. It stays on the kite, so it never washes out the text.
                val x = size.width * (.5f + rotationY / 38f * .9f)
                clipPath(kiteBody(size)) {
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = .26f), Color.Transparent),
                            Offset(x - size.width * .32f, 0f),
                            Offset(x + size.width * .32f, size.height),
                        ),
                    )
                }
                drawRoundRect(
                    Color.White.copy(alpha = .28f),
                    Offset(.5.dp.toPx(), .5.dp.toPx()),
                    androidx.compose.ui.geometry.Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                    CornerRadius(20.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
                )
                if (place > .01f) drawRect(veil.copy(alpha = (.16f * place).coerceAtMost(.4f)))
            },
    ) {
        Column(Modifier.fillMaxHeight().fillMaxWidth(.52f).padding(20.dp), Arrangement.SpaceBetween) {
            Column {
                Text(card.nickname, style = MaterialTheme.typography.titleLarge, color = kite.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (card.sample) "Sample card" else card.product, style = MaterialTheme.typography.bodyMedium, color = kite.ink)
            }
            LastFour(card.lastFour, kite.ink)
        }
    }
}

@Composable
private fun LastFour(digits: String, color: Color) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("•••• $digits", style = MaterialTheme.typography.titleMedium, color = color)
}

@Composable
private fun CardBack(card: TravelCard, kite: Kite, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().clip(CardShape).drawBehind { drawKiteBack(kite) }.padding(20.dp),
        Arrangement.SpaceBetween,
    ) {
        BackRow("Card ending", card.lastFour, kite)
        BackRow("Type", if (card.sample) "Sample" else card.product, kite)
        BackRow("Valid until", card.expiry?.long() ?: "Not shared", kite)
        BackRow("Trips recorded", card.timeline.rides.size.toString(), kite)
    }
}

@Composable
private fun BackRow(label: String, value: String, kite: Kite) = Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = kite.ink)
    Text(value, style = MaterialTheme.typography.titleMedium, color = kite.ink)
}
