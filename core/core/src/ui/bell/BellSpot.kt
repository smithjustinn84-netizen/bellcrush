package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Opacity

/**
 * A place on a shelf for one [body]: its mark on the wall while it is [here] not at all, and as it comes, the bell
 * itself, dropped in, its eyes open; given back it goes out the way it came. A rack draws every place to one scale, a
 * [hand] of so much ([handIn]), so a heavy one is bigger than a light one. A [pair]'s place is for the second of two:
 * the first of them stands there already. Drawn, not read: what holds it says the weight.
 */
@Composable
fun BellSpot(
    body: BellBody,
    here: Boolean,
    hand: Dp,
    modifier: Modifier = Modifier,
    pair: Boolean = false,
    ink: Color = BellcrushTheme.palette.text,
) {
    val painter = rememberBellPainter()
    val still = prefersReducedMotion()
    val gone = remember { Animatable(if (here) RACK_SECONDS else NOT_HERE) }
    LaunchedEffect(here) { gone.come(here, still) }
    Spacer(
        modifier.clearAndSetSemantics {}.clipToBounds().drawBehind {
            val scale = hand.toPx()
            val apart = if (pair) body.breadth * scale * (PAIR_ACROSS - 1) else 0f
            val foot = Offset(size.width / 2 + apart / 2, size.height)
            with(painter) {
                // The mark is on the wall, so what stands there already is in front of it.
                if (gone.value != RACK_SECONDS) {
                    drawSilhouette(body, BellPose(), foot, scale, ink.copy(alpha = Opacity.UPCOMING))
                }
                if (pair) drawBell(body, BellPose.awake(body), foot.copy(x = foot.x - apart), scale, Color.Transparent)
                if (gone.value != NOT_HERE) drawFalling(body, place = null, foot, scale, dropIn(gone.value))
            }
        },
    )
}

/** Down into its place, or up and out of it: in seconds since it was let go. */
private suspend fun Animatable<Float, AnimationVector1D>.come(here: Boolean, still: Boolean) {
    val to = if (here) RACK_SECONDS else NOT_HERE
    when {
        value == to -> Unit

        still -> snapTo(to)

        here -> {
            snapTo(0f)
            animateTo(to, tween((RACK_SECONDS * MILLIS).toInt(), easing = LinearEasing))
        }

        else -> {
            snapTo(RACK_FALLS)
            animateTo(0f, tween(LEAVES_MILLIS, easing = LinearEasing))
            snapTo(NOT_HERE)
        }
    }
}

/** The hand to draw a rack to, for the widest of its bells to have [width] to itself; two of them, of a [pair]. */
fun BellBody.handIn(width: Dp, pair: Boolean = false): Dp = width / (breadth * if (pair) PAIR_ACROSS else 1f)

/** How tall it stands, handle and all, by a [hand] of so much, and the room it takes across. */
fun BellBody.tallBy(hand: Dp): Dp = hand * standing

fun BellBody.wideBy(hand: Dp): Dp = hand * breadth

private const val NOT_HERE = -1f
private const val MILLIS = 1000
private const val LEAVES_MILLIS = 260

/** How much more room two take than one: the second stands half behind the first. */
private const val PAIR_ACROSS = 1.55f
