package dev.justinsmith.bellcrush.ui.bell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.landingSpring
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * The bell on what a page is about, [figures], before anyone has started: it comes down on them as the page opens and
 * looks about while it waits; or [asleep], with the lights down, on what the day came to. With no figures it lies on a
 * bar pressed flat: there is nothing to count.
 *
 * It can be picked up. Held by a finger it is awake at once, and it comes up off the number as far as it is pulled, a
 * heavy one less far for the same pull; far enough, and it goes ([onLift], what the page's Start does). Let go
 * sooner it falls back. A tap only wakes it ([onTap]). Whoever lays it out gives a button that does the same, and the
 * figures as words: it says nothing itself.
 */
@Composable
fun GripStage(
    set: SetOnStage,
    asleep: Boolean,
    head: Dp,
    modifier: Modifier = Modifier,
    reach: Dp = 0.dp,
    onTap: () -> Unit = {},
    onLift: (() -> Unit)? = null,
) {
    val still = prefersReducedMotion()
    val painter = rememberBellPainter()
    val drawing = remember(painter) { StageDrawing(painter) }
    val fades = LocalWordsBeside.current
    val haptics = LocalHapticFeedback.current
    var landed by rememberSaveable { mutableStateOf(still) }
    val player = remember { GripPlayer(set, asleep, landed) }
    val night = animateFloatAsState(if (asleep) 1f else 0f, tween(Motion.STATE_MILLIS, easing = StandardEasing))
    val scope = rememberCoroutineScope()
    val tapped by rememberUpdatedState(onTap)
    val lifted by rememberUpdatedState(onLift)
    LaunchedEffect(set, asleep, player.pokes) {
        player.show(set, asleep, still)
        landed = true
        player.idle()
    }
    val canLift = onLift != null
    Spacer(
        modifier
            .clearAndSetSemantics {}
            .pointerInput(Unit) {
                detectTapGestures {
                    player.poke()
                    tapped()
                }
            }
            .pointerInput(canLift) {
                if (!canLift) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { player.take() }
                    },
                    onDragEnd = { scope.launch { player.drop() } },
                    onDragCancel = { scope.launch { player.drop() } },
                ) { change, by ->
                    change.consume()
                    if (player.pull(by, size.width.toFloat())) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        scope.launch { player.away { lifted?.invoke() } }
                    }
                }
            }
            .drawBehind {
                val scene = player.scene()
                with(drawing) {
                    drawStage(
                        scene,
                        player.left(),
                        0f,
                        night.value,
                        size.height,
                        head.toPx(),
                        still,
                        beside = reach.toPx(),
                        fades = fades,
                    )
                }
            },
    )
}

/** Where a [GripStage]'s bell is: on its way down, waiting, or in someone's hand. */
@Stable
private class GripPlayer(set: SetOnStage, asleep: Boolean, landed: Boolean) {
    private var shown by mutableStateOf(set)
    private var before = set
    private var press by mutableStateOf(if (asleep) Press.Asleep else Press.Standing)
    private var gone by mutableFloatStateOf(SETTLED)
    private val nod = Animatable(0f)
    private var arrived = landed

    /** The first fall, by an animation that ends: a page that draws no more frames still has its bell on the floor. */
    private val fall = Animatable(if (landed) SETTLED else SWAP_LEAVES)
    private val raised = Animatable(0f)
    private var sway by mutableFloatStateOf(0f)
    private var held by mutableStateOf(false)
    private var pulled = 0f

    /** How often it has been tapped: each one wakes it. */
    var pokes by mutableIntStateOf(0)
        private set
    private var poked = 0

    fun poke() {
        pokes++
    }

    /** Brings [set] on: from over the top the first time, in place of the bell or the number there after that. */
    suspend fun show(set: SetOnStage, asleep: Boolean, still: Boolean) {
        val rests = if (asleep) Press.Asleep else Press.Standing
        val woken = pokes != poked
        poked = pokes
        before = shown
        shown = set
        press = when {
            !arrived -> Press.Swapped
            woken -> Press.Standing
            set.body != before.body -> Press.Swapped
            set.figures != before.figures -> Press.Grown
            else -> rests
        }
        val from = if (arrived) 0f else SWAP_LEAVES
        if (!still && (press != rests || woken)) {
            arrived = true
            fall.snapTo(from)
            fall.animateTo(SETTLED, tween(((SETTLED - from) * MILLIS).toInt(), easing = LinearEasing))
        }
        arrived = true
        press = rests
        fall.snapTo(SETTLED)
        // On its feet already; only a sleeper has something to do from the first of these seconds: it nods off, by an
        // animation that ends, as the fall does.
        if (asleep && !still) {
            nod.snapTo(0f)
            nod.animateTo(SETTLED, tween((SETTLED * MILLIS).toInt(), easing = LinearEasing)) { gone = value }
        }
        gone = SETTLED
    }

    /** Runs the frames for as long as this stands, none while nothing moves. */
    suspend fun idle() {
        val since = gone
        val start = withInfiniteAnimationFrameNanos { it }
        while (true) {
            gone = withInfiniteAnimationFrameNanos { since + (it - start) / NANOS }.coerceAtMost(STANDS.toFloat())
            if (!livelyAt(press, STANDS - gone, STANDS)) delay(LOOK_MILLIS)
        }
    }

    suspend fun take() {
        pulled = 0f
        held = true
        raised.animateTo(TAKEN, landingSpring())
    }

    /** Pulls it by so much of a finger's way on a stage [wide]; true once, as it comes free. */
    fun pull(by: Offset, wide: Float): Boolean {
        if (!held || wide <= 0f) return false
        val gives = 1f - shown.body.heft * HEAVIER
        pulled = (pulled - by.y / wide * gives).coerceAtLeast(0f)
        sway = (sway + by.x / wide).coerceIn(-SWAYS, SWAYS)
        if (pulled < FREE_AT) {
            carried = TAKEN + pulled
            return false
        }
        held = false
        return true
    }

    /** Where the hand has it: set as it moves, not animated to. */
    private var carried by mutableFloatStateOf(0f)

    /** Let go: it falls as anything does, from however high it was. */
    suspend fun drop() {
        if (!held) return
        held = false
        val from = maxOf(carried, raised.value)
        carried = 0f
        raised.snapTo(from)
        raised.animateTo(0f, tween((sqrt(from) * FALLS_MILLIS).toInt().coerceAtLeast(1), easing = FallEasing))
        sway = 0f
        gone = 0f
        poke()
    }

    /** Up and out of the top of the page; then [then], and it is back where it was for whoever comes back. */
    suspend fun away(then: () -> Unit) {
        raised.snapTo(carried)
        carried = 0f
        raised.animateTo(OUT_OF_SIGHT, tween(Motion.CONTENT_MILLIS, easing = FallEasing))
        then()
        delay(Motion.STATE_MILLIS.toLong())
        sway = 0f
        raised.snapTo(0f)
    }

    fun scene(): StageScene {
        val falling = fall.value < SETTLED
        val body = if (press == Press.Swapped && falling && fall.value < SWAP_LEAVES) before.body else shown.body
        val night = press == Press.Asleep
        return StageScene(
            body,
            press,
            STANDS,
            if (night) StageLight.night(body) else StageLight.day(body),
            shown.figures.ifEmpty { NOTHING },
            shown.pair,
            through = if (shown.figures.isEmpty()) 1f else 0f,
            raised = maxOf(carried, raised.value),
            sway = sway,
            whole = true,
            pile = shown.pile,
        )
    }

    fun left(): Float = STANDS - if (fall.value < SETTLED) fall.value else gone

    private companion object {
        /** How long until a bell that has come down has nothing left of it, in seconds. */
        const val SETTLED = 1.7f
        const val STANDS = 4_000
        const val LOOK_MILLIS = 80L
        const val MILLIS = 1000
        const val NANOS = 1e9f

        /** Pressed flat it is only a bar, whatever it was. */
        const val NOTHING = "0"

        /** In widths of the stage: how far it is up in a hand that only holds it, and from where it is free. */
        const val TAKEN = 0.018f
        const val FREE_AT = 0.15f
        const val OUT_OF_SIGHT = 2.4f
        const val SWAYS = 0.25f

        /** How much less of a pull the heaviest gives way to. */
        const val HEAVIER = 0.5f
        const val FALLS_MILLIS = 420
    }
}

/** As things fall, and as they are let go of the other way: slow to leave, fast at the end. */
private val FallEasing = Easing { it * it }
