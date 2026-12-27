package dev.justinsmith.bellcrush.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import dev.justinsmith.bellcrush.platform.prefersReducedMotion
import kotlin.math.PI

/**
 * How far round a demonstration's athlete a finger has taken the eye, in radians from where it starts. Read while
 * drawing, so a turn redraws without recomposing.
 */
@Stable
class RepTurn(radians: Float = 0f) {
    var radians: Float by mutableFloatStateOf(radians)
        internal set
}

/**
 * A [RepTurn] for [rep], which comes round to its place as it is first shown when [arrives]: what says that it is a
 * figure in the round, and can be turned.
 */
@Composable
fun rememberRepTurn(rep: ExerciseRep, arrives: Boolean): RepTurn {
    val comes = arrives && rep.turns && !prefersReducedMotion()
    val turn = remember(rep) { RepTurn(if (comes) ARRIVES_FROM else 0f) }
    LaunchedEffect(turn) {
        if (turn.radians == 0f) return@LaunchedEffect
        animate(turn.radians, 0f, animationSpec = tween(Motion.TURN_MILLIS, easing = StandardEasing)) { at, _ ->
            turn.radians = at
        }
    }
    return turn
}

/** Dragged across, [rep]'s athlete turns under the finger, runs on a little as it is let go, and stays there. */
@Composable
fun Modifier.turnsAthlete(rep: ExerciseRep, turn: RepTurn): Modifier {
    if (!rep.turns) return this
    val still = prefersReducedMotion()
    var width by remember { mutableIntStateOf(1) }
    fun turned(pixels: Float) = -pixels / width * ACROSS
    return onSizeChanged { width = it.width.coerceAtLeast(1) }.draggable(
        state = rememberDraggableState { turn.radians += turned(it) },
        orientation = Orientation.Horizontal,
        onDragStopped = { velocity ->
            if (!still) {
                AnimationState(
                    turn.radians,
                    turned(velocity),
                ).animateDecay(exponentialDecay(frictionMultiplier = FRICTION)) {
                    turn.radians = value
                }
            }
        },
    )
}

/** Whether it can be seen from all round: one seen close is framed on the part of the picture that matters. */
private val ExerciseRep.turns: Boolean get() = crop == null

/** How far it turns for a drag all the way across: a little over half way round. */
private const val ACROSS = 1.2f * PI.toFloat()
private const val ARRIVES_FROM = -0.9f
private const val FRICTION = 2.4f
