package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.field
import kotlinx.coroutines.delay
import kotlin.math.hypot

/**
 * What a set asks for, on the stage: which set it is ([key]), with what, and how many or how long ([figures]); and what
 * is behind it, which it stands on ([pile]).
 */
@Immutable
data class SetOnStage(
    val key: Any,
    val body: BellBody,
    val figures: String,
    val pair: Boolean = false,
    val pile: StagePile? = null,
)

/** A rest on the stage: how long it is, in seconds, and how much of it is left, read where it is drawn. */
@Stable
class RestOnStage(val seconds: Int, val secondsLeft: () -> Float)

/**
 * A set waiting to be done: the bell to do it with, standing on how many there are of it. Done (the next [set], or a
 * [rest] begun), the bell goes through them to the floor at once ([onCrush] is that moment), and what comes next
 * comes up out of the bar that is left: the rest, with the lights down and the bell asleep on it, or the next set. As
 * the rest runs out the bell lands on what is next. Another bell for the same set comes down in place of the one there.
 *
 * It says nothing: whoever lays it out gives the set and the rest as words. The wall behind it is the page's
 * ([paintedWall]).
 */
@Composable
fun SetStage(
    set: SetOnStage,
    rest: RestOnStage?,
    night: () -> Float,
    head: Dp,
    onCrush: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val still = prefersReducedMotion()
    val painter = rememberBellPainter()
    val drawing = remember(painter) { StageDrawing(painter) }
    val player = remember { SetPlayer(set, resting = rest != null) }
    val fades = LocalWordsBeside.current
    val crushed by rememberUpdatedState(onCrush)
    val latestRest by rememberUpdatedState(rest)
    LaunchedEffect(set, rest != null) {
        player.play(set, resting = rest != null, still) { crushed() }
        player.run { latestRest }
    }
    Spacer(
        modifier.clearAndSetSemantics {}.drawBehind {
            val scene = player.scene(rest)
            with(drawing) {
                drawStage(scene, player.left(rest), 0f, night(), size.height, head.toPx(), still, fades = fades)
            }
        },
    )
}

/** Where a [SetStage] has got to: what is on it, since when, and how far through the reps the bell has gone. */
@Stable
private class SetPlayer(set: SetOnStage, resting: Boolean) {
    private var shown by mutableStateOf(set)
    private var before = set
    private var press by mutableStateOf(Press.Standing)
    private var resting by mutableStateOf(resting)
    private var gone by mutableFloatStateOf(0f)

    /** Whether the last bar of the pile is the set only now done, still to come off the number. */
    private var fresh by mutableStateOf(false)

    /** The rest as every frame sees it; not a number until the first of them. */
    private var restLeft by mutableFloatStateOf(Float.NaN)
    private val through = Animatable(0f)

    /** Brings on [set], or the rest after it, by what it is to the one there. */
    suspend fun play(set: SetOnStage, resting: Boolean, still: Boolean, onCrush: () -> Unit) {
        val done = !this.resting && (resting || set.key != shown.key)
        if (done) {
            if (!still) through.animateTo(1f, tween(CRUSH_MILLIS, easing = LinearEasing))
            onCrush()
        }
        before = shown
        fresh = done
        press = when {
            done -> Press.Grown
            !this.resting && !resting && set.body != shown.body -> Press.Swapped
            else -> Press.Standing
        }
        shown = set
        this.resting = resting
        restLeft = Float.NaN
        gone = 0f
        through.snapTo(0f)
    }

    /** Runs the frames for as long as this stands, none while nothing moves. */
    suspend fun run(rest: () -> RestOnStage?) {
        if (resting) {
            val clock = StageClock()
            while (true) {
                val now = rest() ?: return
                restLeft = withInfiniteAnimationFrameNanos { nanos -> clock.read(now.secondsLeft(), nanos) }
                if (!livelyAt(Press.Up, restLeft, now.seconds)) {
                    delay(untilNextSecond(restLeft))
                    clock.forget()
                }
            }
        }
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) {
            gone = withInfiniteAnimationFrameNanos { (it - start) / NANOS_IN_SECOND }.coerceAtMost(STANDS.toFloat())
            if (!livelyAt(press, STANDS - gone, STANDS)) delay(IDLE_LOOK_MILLIS)
        }
    }

    private val pile get() = shown.pile?.copy(fresh = fresh)

    fun scene(rest: RestOnStage?): StageScene {
        if (resting && rest != null) {
            return StageScene(shown.body, Press.Up, rest.seconds, StageLight.night(shown.body), pile = pile)
        }
        val body = if (press == Press.Swapped && gone < SWAP_LEAVES) before.body else shown.body
        return StageScene(
            body,
            press,
            STANDS,
            StageLight.day(body),
            shown.figures,
            shown.pair,
            through = through.value.let { it * it },
            pile = pile,
        )
    }

    fun left(rest: RestOnStage?): Float = if (resting && rest != null) {
        restLeft.let { if (it.isNaN()) rest.secondsLeft() else it }
    } else {
        STANDS - gone
    }
}

/**
 * The wall behind a whole page with a [SetStage] on it. A bell of another colour brings its own paint: it spreads from
 * where the bell comes down, [floorAt] down the page, as it lands. [night] is how low the lights are.
 */
@Composable
fun Modifier.paintedWall(body: BellBody, night: () -> Float, floorAt: Dp): Modifier {
    val still = prefersReducedMotion()
    var old by remember { mutableStateOf(body) }
    var new by remember { mutableStateOf(body) }
    val spread = remember { Animatable(1f) }
    LaunchedEffect(body) {
        if (body == new) return@LaunchedEffect
        old = new
        spread.snapTo(0f)
        new = body
        if (!still) delay((SWAP_LANDS * MILLIS_IN_SECOND).toLong())
        spread.animateTo(1f, tween(Motion.STATE_MILLIS, easing = StandardEasing))
        old = body
    }
    return drawBehind {
        val dark = StageLight.night(new).field.fill
        drawRect(lerp(StageLight.day(old).field.fill, dark, night()))
        if (spread.value > 0f) {
            val from = Offset(size.width / 2, floorAt.toPx())
            val reach = hypot(size.width / 2, maxOf(from.y, size.height - from.y))
            clipRect { drawCircle(lerp(StageLight.day(new).field.fill, dark, night()), reach * spread.value, from) }
        }
    }
}

/** How long a bell takes through what it stands on: too short to see it go, long enough to see that it went. */
private const val CRUSH_MILLIS = 90

/** How long a set waits before the bell on it stops looking about, in seconds. */
private const val STANDS = 4_000
private const val IDLE_LOOK_MILLIS = 80L
private const val MILLIS_IN_SECOND = 1000
private const val NANOS_IN_SECOND = 1e9f
