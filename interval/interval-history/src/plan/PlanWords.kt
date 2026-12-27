package dev.justinsmith.bellcrush.plan

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.plan_lift_any
import dev.justinsmith.bellcrush.history.resources.plan_lift_program_day
import dev.justinsmith.bellcrush.model.PlanWorkout
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import org.jetbrains.compose.resources.stringResource

/** What a plan is called: an interval workout by its name, a session on Lift by its kind, a sport day by its sport. */
@Composable
internal fun planName(workout: PlanWorkout): String = when (workout) {
    is PlanWorkout.Interval -> workout.name
    PlanWorkout.Lift.ProgramDay -> stringResource(Res.string.plan_lift_program_day)
    PlanWorkout.Lift.AnySession -> stringResource(Res.string.plan_lift_any)
    is PlanWorkout.SportDay -> sportTitle(workout.sport)
}

/**
 * The colour a plan is marked in, as History's rows mark the kinds: the coach's paint, Lift's accent, or for a sport,
 * which the app has no part in, the dim of secondary text.
 */
@Composable
internal fun planMark(workout: PlanWorkout): Color = when (workout) {
    is PlanWorkout.Interval -> CoachLight.paint
    is PlanWorkout.Lift -> BellcrushTheme.palette.accent
    is PlanWorkout.SportDay -> BellcrushTheme.palette.textDim
}

/** The icon beside a plan's name, so its kind reads by more than colour: the timer, a kettlebell, or a pennant. */
internal fun planIcon(workout: PlanWorkout): ImageVector = when (workout) {
    is PlanWorkout.Interval -> BellcrushIcons.Timer
    is PlanWorkout.Lift -> BellcrushIcons.Bell
    is PlanWorkout.SportDay -> BellcrushIcons.Sport
}
