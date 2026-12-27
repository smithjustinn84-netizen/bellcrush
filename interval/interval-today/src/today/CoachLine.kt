package dev.justinsmith.bellcrush.today

import androidx.compose.runtime.Composable
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.home_coach_conditioning
import dev.justinsmith.bellcrush.today.resources.home_coach_done
import dev.justinsmith.bellcrush.today.resources.home_coach_done_goal
import dev.justinsmith.bellcrush.today.resources.home_coach_grip
import dev.justinsmith.bellcrush.today.resources.home_coach_hard
import dev.justinsmith.bellcrush.today.resources.home_coach_heart
import dev.justinsmith.bellcrush.today.resources.home_coach_mat
import dev.justinsmith.bellcrush.today.resources.home_coach_meets_goal
import dev.justinsmith.bellcrush.today.resources.home_coach_rest
import dev.justinsmith.bellcrush.today.resources.home_coach_sport
import dev.justinsmith.bellcrush.today.resources.home_coach_sport_flow
import dev.justinsmith.bellcrush.today.resources.home_coach_the_mat
import dev.justinsmith.bellcrush.today.resources.home_coach_the_run
import dev.justinsmith.bellcrush.today.resources.home_coach_the_wall
import dev.justinsmith.bellcrush.today.resources.home_coach_toward_goal
import dev.justinsmith.lift.domain.ReadinessReason
import org.jetbrains.compose.resources.stringResource

/**
 * The one thing worth saying of the day, under the day's name on Today's poster: that it is a day to
 * take easier and why, that it is the mat's and to loosen up first, that it is done, that rest is part of the week,
 * or where today takes the week. A plain training day has none of these, and the bell its own line.
 */
@Composable
internal fun coachText(note: CoachNote): String = when (note) {
    is CoachNote.Taxed -> stringResource(
        when (note.reason) {
            ReadinessReason.HardSession -> Res.string.home_coach_hard
            ReadinessReason.HardConditioning -> Res.string.home_coach_conditioning
            ReadinessReason.HeartLoad -> Res.string.home_coach_heart
            ReadinessReason.Mat -> Res.string.home_coach_mat
            ReadinessReason.Grip -> Res.string.home_coach_grip
        },
    )

    is CoachNote.ForSport -> {
        // Where the sport is done: the mat, the wall, the run; one of the user's own by its name.
        val place = when (val sport = note.sport) {
            Sport.Bjj -> stringResource(Res.string.home_coach_the_mat)
            Sport.Climbing -> stringResource(Res.string.home_coach_the_wall)
            Sport.Running -> stringResource(Res.string.home_coach_the_run)
            is Sport.Custom -> sport.name
        }
        stringResource(
            if (note.flowFirst) Res.string.home_coach_sport_flow else Res.string.home_coach_sport,
            place,
        )
    }

    is CoachNote.DayDone ->
        stringResource(if (note.goalMet) Res.string.home_coach_done_goal else Res.string.home_coach_done)

    CoachNote.RestDay -> stringResource(Res.string.home_coach_rest)

    is CoachNote.TowardGoal -> if (note.days >= note.goal) {
        stringResource(Res.string.home_coach_meets_goal)
    } else {
        stringResource(Res.string.home_coach_toward_goal, note.days, note.goal)
    }
}
