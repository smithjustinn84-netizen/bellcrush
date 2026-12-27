package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.Opacity
import dev.justinsmith.bellcrush.ui.Sizes
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.exp

/** Where a bell of a [BellRack] has got to: lifted, and asleep; the one to lift next, awake; or still to come. */
enum class RackPlace { Lifted, Next, Ahead }

/** One of a [BellRack]'s. */
@Immutable
data class RackBell(val body: BellBody, val place: RackPlace)

/**
 * A run of days as the bells lifted on them, small, standing in a row on one floor at their own sizes: those behind you
 * asleep, the next one up awake, those to come only marked on the wall in [ink]. With [lands] the last one lifted comes
 * down into its place once the page has arrived. Drawn, not read: the line beside it says how many.
 */
@Composable
fun BellRack(
    bells: List<RackBell>,
    modifier: Modifier = Modifier,
    ink: Color = BellcrushTheme.workout.onGround,
    lands: Boolean = false,
) {
    val painter = rememberBellPainter()
    val still = prefersReducedMotion()
    var landed by rememberSaveable { mutableStateOf(still || !lands) }
    val gone = remember { Animatable(if (landed) RACK_SECONDS else 0f) }
    LaunchedEffect(Unit) {
        if (landed) return@LaunchedEffect
        delay(Motion.COUNT_UP_MILLIS.toLong() + Motion.CONTENT_MILLIS)
        landed = true
        gone.animateTo(RACK_SECONDS, tween((RACK_SECONDS * MILLIS).toInt(), easing = LinearEasing))
    }
    val last = bells.indexOfLast { it.place == RackPlace.Lifted }
    Spacer(
        modifier.fillMaxWidth().height(Sizes.bellRack).clearAndSetSemantics {}.drawBehind {
            if (bells.isEmpty()) return@drawBehind
            // The tallest of them touches the top, and all of them fit across.
            val hand = minOf(
                size.height / bells.maxOf { it.body.standing },
                size.width / bells.sumOf { it.body.breadth.toDouble() }.toFloat(),
            )
            var left = 0f
            bells.forEachIndexed { i, bell ->
                val at = Offset(left + hand * bell.body.breadth / 2, size.height)
                left += hand * bell.body.breadth
                with(painter) {
                    if (bell.place == RackPlace.Ahead) {
                        drawSilhouette(bell.body, BellPose(), at, hand, ink.copy(alpha = Opacity.UPCOMING))
                        return@forEachIndexed
                    }
                    val fall = if (i == last) dropIn(gone.value) else Fall(0f, 1f)
                    drawFalling(bell.body, i.takeIf { bell.place != RackPlace.Next }, at, hand, fall)
                }
            }
        },
    )
}

/** How far over its place a bell coming down is, in hands, and how it gives as it lands. */
internal class Fall(val lift: Float, val squash: Float)

internal fun dropIn(gone: Float): Fall {
    if (gone < RACK_FALLS) {
        val share = gone / RACK_FALLS
        return Fall(FROM_HANDS * (1 - share * share), 1f)
    }
    val since = gone - RACK_FALLS
    return Fall(0f, 1 - GIVES * exp(-since * SETTLES) * cos(since * RINGS))
}

/** Asleep, each leaning its own way a little: a row put down by hand, not printed. */
internal fun BellPose.asleep(place: Int): BellPose =
    copy(lidLeft = 1f, lidRight = 1f, roll = LEANS[place % LEANS.size], browLift = SLUMPED)

/** How tall it stands, in hands. */
internal val BellBody.standing: Float get() = girth * BALL_TALL + HANDLE_TALL

/** The room it has on the floor, in hands: a little more than it is wide. */
internal val BellBody.breadth: Float get() = maxOf(girth * 2, HANDLE_WIDE) * ROOM

private const val BALL_TALL = 1.72f
private const val HANDLE_TALL = 0.90f
private const val HANDLE_WIDE = 1.72f
private const val ROOM = 1.16f
private const val SLUMPED = -0.06f
private val LEANS = floatArrayOf(0.05f, -0.03f, 0.02f, -0.06f, 0.04f)

private const val MILLIS = 1000
internal const val RACK_SECONDS = 1.1f
internal const val RACK_FALLS = 0.26f
private const val FROM_HANDS = 5f
internal const val SEEN = 4.9f
private const val GIVES = 0.16f
private const val SETTLES = 8f
private const val RINGS = 30f
