package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_day_cd
import dev.justinsmith.bellcrush.history.resources.history_kind_conditioning
import dev.justinsmith.bellcrush.history.resources.history_kind_mobility
import dev.justinsmith.bellcrush.history.resources.history_kind_sport
import dev.justinsmith.bellcrush.history.resources.history_kind_strength
import dev.justinsmith.bellcrush.history.resources.history_sport_logged_cd
import dev.justinsmith.bellcrush.history.resources.history_sport_passed_cd
import dev.justinsmith.bellcrush.history.resources.history_sport_planned_cd
import dev.justinsmith.bellcrush.history.resources.history_state_done_cd
import dev.justinsmith.bellcrush.history.resources.history_state_missed_cd
import dev.justinsmith.bellcrush.history.resources.history_state_planned_cd
import dev.justinsmith.bellcrush.history.resources.history_state_rest_cd
import dev.justinsmith.bellcrush.plan.sportName
import dev.justinsmith.bellcrush.timer.DAYS_PER_WEEK
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Opacity
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.bell.BellDay
import dev.justinsmith.bellcrush.ui.bell.BellDays
import dev.justinsmith.bellcrush.ui.bell.DayStands
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.weekdayText
import org.jetbrains.compose.resources.stringResource

internal fun kindWord(kind: WorkoutKind) = when (kind) {
    WorkoutKind.Strength -> Res.string.history_kind_strength
    WorkoutKind.Conditioning -> Res.string.history_kind_conditioning
    WorkoutKind.Mobility -> Res.string.history_kind_mobility
    WorkoutKind.Sport -> Res.string.history_kind_sport
}

/**
 * Whole weeks, Monday first, a shelf each: every day done has the bell it was done with asleep on a bar of its time, as
 * the week has them, all of the month's to one scale; one planned is marked on the wall, one missed struck off. Under
 * each its number, underlined today.
 */
@Composable
internal fun MonthCalendar(cells: List<DayCell>, onDay: (Long) -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val coach = LocalCoach.current
    val days = remember(cells, coach) {
        cells.asBellDays(coach).mapIndexed { i, day ->
            if (cells[i].inMonth) day else BellDay(null, DayStands.Bare)
        }
    }
    val widest = remember(days) { days.mapNotNull { it.body }.maxByOrNull { it.kilograms } ?: coach }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.clearAndSetSemantics {}.padding(bottom = Spacing.space4)) {
            for (weekday in 1..DAYS_PER_WEEK) {
                Text(
                    weekdayText(weekday, WeekdayForm.Initial),
                    style = BellcrushTheme.type.caption,
                    color = palette.textDim,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        cells.chunked(DAYS_PER_WEEK).forEachIndexed { row, week ->
            Box {
                Column {
                    val from = row * DAYS_PER_WEEK
                    BellDays(
                        days.subList(from, from + week.size),
                        Modifier.fillMaxWidth().height(IntervalSizes.monthShelf),
                        widest = widest,
                    )
                    Row { week.forEach { DayNumber(it, Modifier.weight(1f)) } }
                }
                Row(Modifier.matchParentSize()) {
                    week.forEach { cell ->
                        CalendarDay(cell, { onDay(cell.epochDay) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

/** What most of a day done went on: the kind with the most time, or the sport of a day with none. */
val DayCell.workoutKind: WorkoutKind
    get() {
        val intervals = seconds - liftSeconds - mobilitySeconds
        return when {
            seconds == 0 && sportLogged -> WorkoutKind.Sport
            liftSeconds >= intervals && liftSeconds >= mobilitySeconds -> WorkoutKind.Strength
            intervals >= mobilitySeconds -> WorkoutKind.Conditioning
            else -> WorkoutKind.Mobility
        }
    }

/** A day's number under its bell: dim until there is something on it, struck through where it was missed. */
@Composable
private fun DayNumber(cell: DayCell, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val ink = when {
        !cell.inMonth -> palette.textDim.copy(alpha = Opacity.OUTSIDE_MONTH)
        cell.today || cell.state == DayState.Done -> palette.text
        else -> palette.textDim
    }
    Column(
        modifier.clearAndSetSemantics {}.padding(top = Spacing.space4, bottom = Spacing.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            cell.dayOfMonth.toString(),
            style = BellcrushTheme.type.label,
            color = ink,
            textDecoration = TextDecoration.LineThrough.takeIf { cell.inMonth && cell.state == DayState.Missed },
        )
        Box(
            Modifier
                .size(IntervalSizes.todayMarkWidth, IntervalSizes.todayMarkHeight)
                .background(if (cell.today) ink else Color.Transparent),
        )
    }
}

/** What lies over a day to open it, and says it. */
@Composable
private fun CalendarDay(cell: DayCell, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = dayDescription(cell.date, cell)
    Box(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    )
}

/**
 * A day and its state for screen readers: "Monday, done". A day of a sport says which and how it stands after it,
 * "Today, done, BJJ logged", and in place of "no workout" when the sport is all the day holds, "Today, BJJ planned".
 */
@Composable
fun dayDescription(name: String, cell: DayCell): String {
    val state = stringResource(
        when (cell.state) {
            DayState.Done -> Res.string.history_state_done_cd
            DayState.Planned -> Res.string.history_state_planned_cd
            DayState.Missed -> Res.string.history_state_missed_cd
            DayState.Rest -> Res.string.history_state_rest_cd
        },
    )
    val sport = cell.sport?.let {
        val standing = when {
            cell.sportLogged -> Res.string.history_sport_logged_cd
            cell.sportPassed -> Res.string.history_sport_passed_cd
            else -> Res.string.history_sport_planned_cd
        }
        stringResource(standing, sportName(it))
    }
    return when {
        sport == null -> stringResource(Res.string.history_day_cd, name, state)
        cell.state == DayState.Rest -> stringResource(Res.string.history_day_cd, name, sport)
        else -> stringResource(Res.string.history_day_cd, stringResource(Res.string.history_day_cd, name, state), sport)
    }
}
