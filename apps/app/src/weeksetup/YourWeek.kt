package dev.justinsmith.interval.weeksetup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.interval.plan.sportName
import dev.justinsmith.interval.resources.Res
import dev.justinsmith.interval.resources.setup_goal
import dev.justinsmith.interval.resources.setup_pick_program
import dev.justinsmith.interval.resources.setup_sport_another
import dev.justinsmith.interval.resources.setup_week
import dev.justinsmith.interval.resources.setup_week_days
import dev.justinsmith.interval.resources.setup_week_empty
import dev.justinsmith.interval.resources.setup_week_kept
import dev.justinsmith.interval.resources.setup_week_name_sport
import dev.justinsmith.interval.resources.setup_week_no_bell
import dev.justinsmith.interval.resources.setup_week_no_day
import dev.justinsmith.interval.resources.setup_week_no_equipment
import dev.justinsmith.interval.resources.setup_week_no_room
import dev.justinsmith.interval.resources.setup_week_no_room_conditioning
import dev.justinsmith.interval.resources.setup_week_pick_days
import dev.justinsmith.interval.ui.Fields
import dev.justinsmith.interval.ui.InkedFor
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.QuietTextButton
import dev.justinsmith.interval.ui.RowDivider
import dev.justinsmith.interval.ui.Spacing
import dev.justinsmith.interval.ui.WeekdayForm
import dev.justinsmith.interval.ui.field
import dev.justinsmith.interval.ui.joined
import dev.justinsmith.interval.ui.weekdayText
import dev.justinsmith.lift.ui.estimateLine
import dev.justinsmith.lift.ui.programName
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The week the answers come to, before it is built: the sport on its days, the program by name with about how
 * long a day of it takes and the days it goes on, any conditioning days, and the goal they add up to. On cast iron,
 * apart from the questions over it: it is their answer.
 */
@Composable
internal fun YourWeek(state: WeekSetupUiState, onPrograms: () -> Unit) {
    val week = state.week
    InkedFor(Fields.iron) {
        Column(Modifier.fillMaxWidth().field(Fields.iron).padding(vertical = Spacing.space16)) {
            Text(
                stringResource(Res.string.setup_week),
                style = IntervalTheme.type.title,
                color = IntervalTheme.palette.text,
                modifier = Modifier.padding(horizontal = Spacing.space16).semantics { heading() },
            )
            if (state.unanswered) {
                Text(
                    stringResource(Res.string.setup_week_empty),
                    style = IntervalTheme.type.meta,
                    color = IntervalTheme.palette.textDim,
                    modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
                )
            } else {
                if (state.asksDays) {
                    SportLine(state)
                    RowDivider()
                }
                val showStrength = !state.isConditioningOnly || week.program != null
                if (showStrength) {
                    StrengthLine(state)
                }
                ConditioningLine(state, showStrength)
                week.goal?.let { goal ->
                    RowDivider()
                    WeekLine(pluralStringResource(Res.plurals.setup_goal, goal, goal))
                }
            }
            if (week.program != null) QuietTextButton(stringResource(Res.string.setup_pick_program), onPrograms)
        }
    }
}

/** Weekly conditioning days, or a note when conditioning-only has no free day left. */
@Composable
private fun ConditioningLine(state: WeekSetupUiState, afterStrength: Boolean) {
    val week = state.week
    val conditioning = week.conditioning
    when {
        conditioning != null && week.conditioningDays.isNotEmpty() -> Column {
            if (afterStrength) RowDivider()
            WeekLine(conditioning.name, daysLine(week.conditioningDays))
        }

        state.isConditioningOnly && week.program == null ->
            WeekLine(stringResource(Res.string.setup_week_no_room_conditioning))
    }
}

/** The sport and its days, or what is still missing of them. */
@Composable
private fun SportLine(state: WeekSetupUiState) {
    val sport = state.answeredSport
    val name = sport?.let { sportName(it) } ?: stringResource(Res.string.setup_sport_another)
    val detail = when {
        sport == null -> stringResource(Res.string.setup_week_name_sport)
        state.week.sportDays.isEmpty() -> stringResource(Res.string.setup_week_pick_days)
        else -> daysLine(state.week.sportDays)
    }
    WeekLine(name, detail)
}

/** The program and its days, or why there is none. */
@Composable
private fun StrengthLine(state: WeekSetupUiState) {
    val week = state.week
    val program = week.program
    if (program == null) {
        val why = when {
            state.equipment.isEmpty() -> Res.string.setup_week_no_equipment
            state.hasKettlebells && state.bells.isEmpty() && state.equipment.size == 1 -> Res.string.setup_week_no_bell
            else -> Res.string.setup_week_no_room
        }
        WeekLine(stringResource(why))
        return
    }
    val about = if (week.keepsProgram) {
        stringResource(Res.string.setup_week_kept)
    } else {
        state.programMinutes?.let { estimateLine(it) }
    }
    val days = if (week.liftDays.isEmpty()) stringResource(Res.string.setup_week_no_day) else daysLine(week.liftDays)
    WeekLine(programName(program), joined(listOfNotNull(about, days)))
}

/** "Mon, Wed, Fri". */
@Composable
private fun daysLine(days: Set<Int>): String = days.sorted()
    .map { weekdayText(it, WeekdayForm.Short) }
    .reduce { all, day -> stringResource(Res.string.setup_week_days, all, day) }

/** A line of the week: what it is over how it stands, read out as one. */
@Composable
private fun WeekLine(name: String, detail: String? = null) {
    val palette = IntervalTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(name, style = IntervalTheme.type.label, color = palette.text)
        if (detail != null) Text(detail, style = IntervalTheme.type.meta, color = palette.textDim)
    }
}
