package dev.justinsmith.bellcrush.workout

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.timer.Phase
import dev.justinsmith.bellcrush.timer.isSparring
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.of
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.next_block
import dev.justinsmith.bellcrush.workout.resources.next_block_rest
import dev.justinsmith.bellcrush.workout.resources.next_cool_down
import dev.justinsmith.bellcrush.workout.resources.next_last_round
import dev.justinsmith.bellcrush.workout.resources.next_rest
import dev.justinsmith.bellcrush.workout.resources.next_round
import dev.justinsmith.bellcrush.workout.resources.next_round_clock
import dev.justinsmith.bellcrush.workout.resources.next_set
import dev.justinsmith.bellcrush.workout.resources.next_set_clock
import dev.justinsmith.bellcrush.workout.resources.next_set_rest
import dev.justinsmith.bellcrush.workout.resources.next_warm_up
import dev.justinsmith.bellcrush.workout.resources.next_work
import dev.justinsmith.bellcrush.workout.resources.phase_block_rest
import dev.justinsmith.bellcrush.workout.resources.phase_cool_down
import dev.justinsmith.bellcrush.workout.resources.phase_done
import dev.justinsmith.bellcrush.workout.resources.phase_get_ready
import dev.justinsmith.bellcrush.workout.resources.phase_rest
import dev.justinsmith.bellcrush.workout.resources.phase_roll
import dev.justinsmith.bellcrush.workout.resources.phase_set_rest
import dev.justinsmith.bellcrush.workout.resources.phase_warm_up
import dev.justinsmith.bellcrush.workout.resources.phase_work
import dev.justinsmith.bellcrush.workout.resources.workout_paused
import dev.justinsmith.bellcrush.workout.resources.workout_status
import dev.justinsmith.bellcrush.workout.resources.workout_status_block
import dev.justinsmith.bellcrush.workout.resources.workout_status_cap
import dev.justinsmith.bellcrush.workout.resources.workout_status_left
import dev.justinsmith.bellcrush.workout.resources.workout_status_move
import dev.justinsmith.bellcrush.workout.resources.workout_status_set
import dev.justinsmith.lift.domain.sets
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * "Round 3 of 8 · 4:03 left", with the set first in a workout of sets ("Set 2 of 4 · Round 3 of 8 · 4:03 left");
 * in the warm-up and cool-down, outside the rounds, "12:03 left". A flow counts its moves: "Move 3 of 6 · 5:10 left".
 */
@Composable
internal fun RoundStatus(state: WorkoutUiState, modifier: Modifier = Modifier) {
    if (state.isDone) return
    val bookend = state.phase == Phase.WarmUp || state.phase == Phase.CoolDown
    val step = state.flow?.step
    val rounds = when {
        step != null -> stringResource(Res.string.workout_status_move, step.number, step.of, state.sessionLeft)

        bookend -> stringResource(Res.string.workout_status_left, state.sessionLeft)

        state.cap != null -> stringResource(
            Res.string.workout_status_cap,
            state.cap.rounds + 1,
            state.sessionLeft,
        )

        state.sets > 1 -> stringResource(
            Res.string.workout_status_set,
            state.set,
            state.sets,
            state.round,
            state.setRounds,
            state.sessionLeft,
        )

        else -> stringResource(Res.string.workout_status, state.round, state.setRounds, state.sessionLeft)
    }
    Text(
        if (state.blocks > 1 && !bookend && step == null) {
            stringResource(Res.string.workout_status_block, state.block + 1, state.blocks, rounds)
        } else {
            rounds
        },
        style = BellcrushTheme.type.label,
        color = BellcrushTheme.workout.onGround,
        modifier = modifier,
    )
}

/** What the phase is called: a flow's hold or move, sparring's roll. */
internal fun phaseWord(state: WorkoutUiState): StringResource = when {
    state.paused -> Res.string.workout_paused

    state.flow != null -> flowPhaseWord(state.phase, state.flow.step)

    else -> when (state.phase) {
        Phase.Prep -> Res.string.phase_get_ready
        Phase.WarmUp -> Res.string.phase_warm_up
        Phase.Work -> if (state.config.isSparring) Res.string.phase_roll else Res.string.phase_work
        Phase.Rest -> Res.string.phase_rest
        Phase.SetRest -> if (state.inBlockRest) Res.string.phase_block_rest else Res.string.phase_set_rest
        Phase.CoolDown -> Res.string.phase_cool_down
        Phase.Done -> Res.string.phase_done
    }
}

/** The line under the clock: what follows, in a flow's words for a flow. */
@Composable
internal fun nextText(state: WorkoutUiState): String =
    state.flow?.let { flowNextText(state.phase, it) } ?: nextUpText(state.next)

/** "Next: rest 0:15", "Last round — finish strong"; nothing once the workout is done. */
@Composable
private fun nextUpText(next: NextUp?): String = when (next) {
    is NextUp.Work -> stringResource(Res.string.next_work, next.clock)

    is NextUp.WarmUp -> stringResource(Res.string.next_warm_up, next.clock)

    is NextUp.CoolDown -> stringResource(Res.string.next_cool_down, next.clock)

    is NextUp.Rest -> stringResource(Res.string.next_rest, next.clock)

    is NextUp.Round -> next.clock?.let { stringResource(Res.string.next_round_clock, next.round, next.of, it) }
        ?: stringResource(Res.string.next_round, next.round, next.of)

    is NextUp.SetRest -> stringResource(Res.string.next_set_rest, next.clock)

    is NextUp.Set -> next.clock?.let { stringResource(Res.string.next_set_clock, next.set, next.of, it) }
        ?: stringResource(Res.string.next_set, next.set, next.of)

    is NextUp.Block -> stringResource(Res.string.next_block, next.block, next.of, next.clock)

    is NextUp.BlockRest -> stringResource(Res.string.next_block_rest, next.block, next.clock)

    NextUp.LastRound -> stringResource(Res.string.next_last_round)

    null -> ""
}
