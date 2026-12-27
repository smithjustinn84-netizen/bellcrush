package dev.justinsmith.bellcrush.weeksetup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.plan.sportName
import dev.justinsmith.bellcrush.resources.Res
import dev.justinsmith.bellcrush.resources.setup_goal
import dev.justinsmith.bellcrush.resources.setup_pick_program
import dev.justinsmith.bellcrush.resources.setup_sport_another
import dev.justinsmith.bellcrush.resources.setup_week
import dev.justinsmith.bellcrush.resources.setup_week_days
import dev.justinsmith.bellcrush.resources.setup_week_empty
import dev.justinsmith.bellcrush.resources.setup_week_kept
import dev.justinsmith.bellcrush.resources.setup_week_name_sport
import dev.justinsmith.bellcrush.resources.setup_week_no_bell
import dev.justinsmith.bellcrush.resources.setup_week_no_day
import dev.justinsmith.bellcrush.resources.setup_week_no_equipment
import dev.justinsmith.bellcrush.resources.setup_week_no_room
import dev.justinsmith.bellcrush.resources.setup_week_no_room_conditioning
import dev.justinsmith.bellcrush.resources.setup_week_pick_days
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.InkedFor
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.weekdayText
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
                style = BellcrushTheme.type.title,
                color = BellcrushTheme.palette.text,
                modifier = Modifier.padding(horizontal = Spacing.space16).semantics { heading() },
            )
            if (state.unanswered) {
                Text(
                    stringResource(Res.string.setup_week_empty),
                    style = BellcrushTheme.type.meta,
                    color = BellcrushTheme.palette.textDim,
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
    val palette = BellcrushTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(name, style = BellcrushTheme.type.label, color = palette.text)
        if (detail != null) Text(detail, style = BellcrushTheme.type.meta, color = palette.textDim)
    }
}
