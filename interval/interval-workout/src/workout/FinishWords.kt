package dev.justinsmith.bellcrush.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.timer.WeekStanding
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Field
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellRack
import dev.justinsmith.bellcrush.ui.bell.RackBell
import dev.justinsmith.bellcrush.ui.bell.RackPlace
import dev.justinsmith.bellcrush.ui.bell.StageLight
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.history_streak
import dev.justinsmith.bellcrush.workout.resources.summary_goal_met
import dev.justinsmith.bellcrush.workout.resources.summary_week_count
import dev.justinsmith.bellcrush.workout.resources.summary_week_of_goal
import dev.justinsmith.bellcrush.workout.resources.workout_summary_ended
import dev.justinsmith.bellcrush.workout.resources.workout_summary_finished
import dev.justinsmith.bellcrush.workout.resources.workout_summary_moves
import dev.justinsmith.bellcrush.workout.resources.workout_summary_moves_ended
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The dark it ends in, with its bell's own colour in it. */
internal val WorkoutUiState.finishField: Field get() = StageLight.night(bell).field

/** What the pile under the finish is made of, "8 rounds", or a flow's "6 moves": what the bell says it of. */
@Composable
internal fun pileText(state: WorkoutUiState): String {
    val done = if (state.config.hasCap) state.pile.done else state.countDone
    return if (state.flow != null) {
        pluralStringResource(Res.plurals.workout_summary_moves, done, done)
    } else {
        pluralStringResource(Res.plurals.workout_summary_finished, done, done)
    }
}

/** "8 rounds", or how far an ended workout got; a flow counts its moves. */
@Composable
internal fun roundsText(state: WorkoutUiState): String {
    val flow = state.flow
    return when {
        flow != null && state.ended ->
            pluralStringResource(Res.plurals.workout_summary_moves_ended, flow.of, flow.done, flow.of)

        flow != null -> pluralStringResource(Res.plurals.workout_summary_moves, flow.of, flow.of)

        state.ended -> pluralStringResource(
            Res.plurals.workout_summary_ended,
            state.rounds,
            state.completedRounds,
            state.rounds,
        )

        else -> pluralStringResource(Res.plurals.workout_summary_finished, state.rounds, state.rounds)
    }
}

/** The week's days as bells, the workout's own come down last, over where the week stands with it in. */
@Composable
internal fun FinishWeek(state: WorkoutUiState, modifier: Modifier = Modifier) {
    val week = state.week ?: return
    Column(
        modifier.fillMaxWidth().tile().padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        BellRack(
            List(maxOf(week.count, week.goal ?: 0)) { day ->
                RackBell(state.bell, if (day < week.count) RackPlace.Lifted else RackPlace.Ahead)
            },
            ink = BellcrushTheme.palette.text,
            lands = true,
        )
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(weekText(week), style = BellcrushTheme.type.label, color = BellcrushTheme.palette.text)
            if (week.streak > 1) {
                Text(
                    pluralStringResource(Res.plurals.history_streak, week.streak, week.streak),
                    style = BellcrushTheme.type.label,
                    color = BellcrushTheme.palette.textDim,
                )
            }
        }
    }
}

/** "3 of 4 days this week", "Goal met this week", or with no goal set, the count. */
@Composable
private fun weekText(week: WeekStanding): String {
    val goal = week.goal
    return when {
        goal == null -> pluralStringResource(Res.plurals.summary_week_count, week.count, week.count)
        week.goalMet -> stringResource(Res.string.summary_goal_met)
        else -> stringResource(Res.string.summary_week_of_goal, week.count, goal)
    }
}
