package dev.justinsmith.bellcrush.workout

import androidx.compose.runtime.Composable
import dev.justinsmith.bellcrush.timer.formatClock
import dev.justinsmith.bellcrush.ui.presetNameOrCustom
import dev.justinsmith.bellcrush.ui.workoutDescription
import dev.justinsmith.bellcrush.workout.resources.Res
import dev.justinsmith.bellcrush.workout.resources.common_joined
import dev.justinsmith.bellcrush.workout.resources.share_workout
import dev.justinsmith.bellcrush.workout.resources.share_workout_calories
import dev.justinsmith.bellcrush.workout.resources.share_workout_figures
import dev.justinsmith.bellcrush.workout.resources.share_workout_moves
import dev.justinsmith.bellcrush.workout.resources.workout_stat_rounds_value
import kotlinx.coroutines.flow.flow
import org.jetbrains.compose.resources.stringResource

/**
 * The finished workout in words to send: its name and shape, then its rounds, time and calories:
 * "Tabata · 20s on · 10s off · ×8" over "8/8 rounds · 4:00 · 62 kcal", and under them the summary's note.
 */
@Composable
internal fun workoutShareText(state: WorkoutUiState): String {
    val shape = stringResource(
        Res.string.common_joined,
        presetNameOrCustom(state.presetName),
        workoutDescription(state.config),
    )
    // A time cap's rounds have no count to be out of: "14 rounds".
    val counted = if (state.caps.isNotEmpty()) {
        state.capRounds.toString()
    } else {
        stringResource(Res.string.workout_stat_rounds_value, state.countDone, state.countOf)
    }
    val figures = stringResource(
        if (state.flow != null) Res.string.share_workout_moves else Res.string.share_workout_figures,
        counted,
        formatClock(state.elapsedSeconds),
    )
    val line = state.calories?.let { stringResource(Res.string.share_workout_calories, figures, it) } ?: figures
    val text = stringResource(Res.string.share_workout, shape, line)
    val note = state.note.trim()
    return if (note.isEmpty()) text else stringResource(Res.string.share_workout, text, note)
}
