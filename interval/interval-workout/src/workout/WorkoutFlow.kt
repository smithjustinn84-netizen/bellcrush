package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.justinsmith.bellcrush.timer.FlowSide
import dev.justinsmith.bellcrush.timer.FlowStep
import dev.justinsmith.bellcrush.timer.Move
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.timer.WorkoutEngine
import dev.justinsmith.bellcrush.timer.builtInFlows
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.ExerciseDemoColors
import dev.justinsmith.bellcrush.ui.LARGE_FONT_SCALE
import dev.justinsmith.bellcrush.ui.MoveFigureBand
import dev.justinsmith.bellcrush.ui.PreviewFormFactors
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TextScaleAtMost
import dev.justinsmith.bellcrush.ui.bell.saidStyle
import dev.justinsmith.bellcrush.ui.rep
import dev.justinsmith.bellcrush.ui.windowIsRoomy
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.common_joined
import dev.justinsmith.bellcrush.workout.resources.flow_hold
import dev.justinsmith.bellcrush.workout.resources.flow_left_side
import dev.justinsmith.bellcrush.workout.resources.flow_move
import dev.justinsmith.bellcrush.workout.resources.flow_right_side
import dev.justinsmith.bellcrush.workout.resources.flow_switch_sides
import dev.justinsmith.bellcrush.workout.resources.next_last_move
import dev.justinsmith.bellcrush.workout.resources.next_move
import dev.justinsmith.bellcrush.workout.resources.next_right_side
import dev.justinsmith.bellcrush.workout.resources.phase_done
import dev.justinsmith.bellcrush.workout.resources.phase_get_ready
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A flow's move under the stage's floor, where a workout has what its bell says: the figure doing it, its name and the
 * side it is on as the headline, how it is done in a line, and where the flow stands. In a change-over it is the move
 * coming, so there is its whole length to read it in. A move's name keeps its line's room and the figure its own
 * whenever the flow has one to show, so the floor never moves; [filling] the height there is, the figure takes what the
 * words leave.
 */
@Composable
internal fun FlowWords(
    state: WorkoutUiState,
    flow: FlowNow,
    onOpenMove: () -> Unit,
    asides: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    filling: Boolean = false,
) {
    val move = flow.step?.move
    // No larger than large text begins, so the stage keeps its room.
    TextScaleAtMost(LARGE_FONT_SCALE) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
            if (flow.figures) {
                val band = if (windowIsRoomy()) Sizes.figureBandWide else Sizes.figureBand
                val room = if (filling) Modifier.weight(1f) else Modifier.height(band)
                FlowFigure(move, state.paused, onOpenMove, room.fillMaxWidth())
            }
            Text(
                move?.name.orEmpty(),
                style = if (windowIsRoomy()) saidStyle() else BellcrushTheme.type.title,
                color = BellcrushTheme.workout.onGround,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(
                move?.cue.orEmpty(),
                style = BellcrushTheme.type.meta,
                color = BellcrushTheme.workout.onGround,
                minLines = CUE_LINES,
                maxLines = CUE_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            val word = phaseWord(state)
            // "Move 1 of 6" already says that it is one.
            val named = stringResource(word).takeUnless { word == Res.string.flow_move }
            val side = flow.step?.side?.let { stringResource(sideWord(it)) }
            val said = listOfNotNull(named, side).reduceOrNull { a, b ->
                stringResource(Res.string.common_joined, a, b)
            }
            WhereItStands(state, said, asides)
        }
    }
}

/** The lines a move's cue is given, used or not. */
private const val CUE_LINES = 2

/**
 * The figure doing the move held, or coming: Lift's, in white as a timed block has it, holding still while [paused]; a
 * tap opens the move's page ([onOpen]). Its room is kept for a move without one.
 */
@Composable
private fun FlowFigure(move: Move?, paused: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val rep = move?.rep
    Box(modifier) {
        if (move != null && rep != null) {
            MoveFigureBand(
                move,
                rep,
                paused = paused,
                onOpen = onOpen,
                modifier = Modifier.fillMaxHeight(),
                fill = Color.Transparent,
                border = Color.Transparent,
                colors = ExerciseDemoColors.workout(),
            )
        }
    }
}

private fun sideWord(side: FlowSide): StringResource =
    if (side == FlowSide.Left) Res.string.flow_left_side else Res.string.flow_right_side

/**
 * The phase word of a flow: "Hold" (or "Move", for one moved through) while its [step] is done, "Switch sides"
 * between its two, and "Get ready" in the change-over before it.
 */
internal fun flowPhaseWord(phase: Phase, step: FlowStep?): StringResource = when (phase) {
    Phase.Work -> if (step?.move?.held == false) Res.string.flow_move else Res.string.flow_hold
    Phase.Rest -> Res.string.flow_switch_sides
    Phase.Done -> Res.string.phase_done
    else -> Res.string.phase_get_ready
}

/**
 * What follows the move being held: "Next: right side", "Next: Cat-cow", or "Last move". Nothing in a
 * change-over, where the heading already names what is coming.
 */
@Composable
internal fun flowNextText(phase: Phase, flow: FlowNow): String {
    val step = flow.step
    val next = flow.next
    return when {
        phase != Phase.Work || step == null -> ""
        next == null -> stringResource(Res.string.next_last_move)
        next.number == step.number -> stringResource(Res.string.next_right_side)
        else -> stringResource(Res.string.next_move, next.move.name)
    }
}

/** The first of the flows with a move held for a while, or with all of them [done]. */
private fun previewFlow(done: Boolean): WorkoutUiState {
    val states = generateSequence(WorkoutEngine.start(builtInFlows.first().config).state) {
        WorkoutEngine.advance(it).state
    }
    val state = if (done) states.first { it.isDone } else WorkoutEngine.tick(states.elementAt(1), PREVIEW_HELD).state
    return state.toUiState(running = !done, elapsedSeconds = state.config.totalSeconds, flows = builtInFlows)
}

private const val PREVIEW_HELD = 9_000L

@PreviewFormFactors
@Composable
private fun WorkoutFlowPreview() = WorkoutPreview(previewFlow(done = false))

@PreviewFormFactors
@Composable
private fun WorkoutFlowSummaryPreview() = WorkoutPreview(previewFlow(done = true))
