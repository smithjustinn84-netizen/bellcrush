package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_calories
import dev.justinsmith.bellcrush.history.resources.history_days_trained
import dev.justinsmith.bellcrush.history.resources.history_goal_met
import dev.justinsmith.bellcrush.history.resources.history_goal_set
import dev.justinsmith.bellcrush.history.resources.history_goal_to_go
import dev.justinsmith.bellcrush.history.resources.history_kind_cd
import dev.justinsmith.bellcrush.history.resources.history_kind_conditioning
import dev.justinsmith.bellcrush.history.resources.history_kind_mobility
import dev.justinsmith.bellcrush.history.resources.history_kind_sport_days
import dev.justinsmith.bellcrush.history.resources.history_kind_strength
import dev.justinsmith.bellcrush.history.resources.history_kind_tally
import dev.justinsmith.bellcrush.history.resources.history_month_next_cd
import dev.justinsmith.bellcrush.history.resources.history_month_previous_cd
import dev.justinsmith.bellcrush.history.resources.history_planned_done
import dev.justinsmith.bellcrush.history.resources.history_planned_done_value
import dev.justinsmith.bellcrush.history.resources.history_range_all
import dev.justinsmith.bellcrush.history.resources.history_range_month
import dev.justinsmith.bellcrush.history.resources.history_range_week
import dev.justinsmith.bellcrush.history.resources.history_streak
import dev.justinsmith.bellcrush.history.resources.history_time
import dev.justinsmith.bellcrush.history.resources.history_week_conditioning
import dev.justinsmith.bellcrush.history.resources.history_week_days
import dev.justinsmith.bellcrush.history.resources.history_week_days_cd
import dev.justinsmith.bellcrush.history.resources.history_week_mobility
import dev.justinsmith.bellcrush.history.resources.history_week_of
import dev.justinsmith.bellcrush.history.resources.history_week_of_cd
import dev.justinsmith.bellcrush.history.resources.history_week_sports
import dev.justinsmith.bellcrush.history.resources.history_week_strength
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.InkedFor
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.ProgressBar
import dev.justinsmith.bellcrush.ui.RollingText
import dev.justinsmith.bellcrush.ui.SegmentedPicker
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.rememberRising
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.ui.tile
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Week, Month or All time. */
@Composable
internal fun RangePicker(range: TrainingRange, onRange: (TrainingRange) -> Unit, modifier: Modifier = Modifier) {
    SegmentedPicker(
        options = TrainingRange.entries,
        selected = range,
        label = {
            stringResource(
                when (it) {
                    TrainingRange.Week -> Res.string.history_range_week
                    TrainingRange.Month -> Res.string.history_range_month
                    TrainingRange.AllTime -> Res.string.history_range_all
                },
            )
        },
        onSelect = onRange,
        modifier = modifier,
        check = false,
        // With large text "All time" takes two lines rather than losing its end.
        maxLines = if (isLargeText()) 2 else 1,
    )
}

/** The summary's frame: a tile with its sections spaced out. */
@Composable
fun SummaryCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().tile().padding(Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space16),
        content = content,
    )
}

/**
 * This week on cast iron, what is done being done: the days trained as a number to read across a room against the
 * goal, the days standing under it, each opening its day, and the time and calories. What was done of each kind
 * against its plan is a tile of its own under it.
 */
@Composable
internal fun WeekSummary(
    weekGoal: WeekGoal,
    byKind: List<KindTally>,
    summary: RangeSummary,
    week: List<DayCell>,
    onDay: (Long) -> Unit,
    onSetGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        InkedFor(Fields.iron) {
            Column(
                Modifier.fillMaxWidth().field(Fields.iron).padding(Spacing.space16),
                verticalArrangement = Arrangement.spacedBy(Spacing.space20),
            ) {
                GoalRow(weekGoal, onSetGoal, split = byKind.isEmpty())
                WeekOfBells(week, onDay)
                // The figures once any time is logged: a week not begun, or of a class alone, has no 0:00 to show at
                // this size.
                if (summary.totalSeconds > 0) {
                    StatRow {
                        Stat(
                            stringResource(Res.string.history_time),
                            timeSpent(summary.totalSeconds),
                            summary.totalSeconds,
                        )
                        summary.calories?.let { Stat(stringResource(Res.string.history_calories), formatCount(it), it) }
                    }
                }
            }
        }
        if (byKind.isNotEmpty()) KindBars(byKind, Modifier.tile().padding(Spacing.space16))
    }
}

/**
 * A row a kind: its name, a bar of what was done of it against the plan, and the two as "1 of 2". The bars grow
 * in as the week's card arrives, as it does on a switch to Week.
 */
@Composable
private fun KindBars(tallies: List<KindTally>, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        tallies.forEach { tally ->
            val name = stringResource(
                when (tally.kind) {
                    WorkoutKind.Strength -> Res.string.history_kind_strength
                    WorkoutKind.Conditioning -> Res.string.history_kind_conditioning
                    WorkoutKind.Mobility -> Res.string.history_kind_mobility
                    WorkoutKind.Sport -> Res.string.history_kind_sport_days
                },
            )
            val description = stringResource(Res.string.history_kind_cd, name, tally.done, tally.of)
            Row(
                Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                Text(
                    name,
                    style = BellcrushTheme.type.meta,
                    color = palette.text,
                    // At its width at least, so the bars line up; wider with a large font, rather than wrapping.
                    modifier = Modifier.widthIn(min = IntervalSizes.kindLabel),
                )
                ProgressBar(tally.done.toFloat() / tally.of, kindColor(tally.kind), Modifier.weight(1f), growIn = true)
                Text(
                    stringResource(Res.string.history_kind_tally, tally.done, tally.of),
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = IntervalSizes.kindTally),
                )
            }
        }
    }
}

/** The mark of a kind, as the log's rows stripe it: ink for strength, the coach's for conditioning, else greys. */
@Composable
fun kindColor(kind: WorkoutKind): Color {
    val palette = BellcrushTheme.palette
    return when (kind) {
        WorkoutKind.Strength -> palette.accent
        WorkoutKind.Conditioning -> CoachLight.paint
        WorkoutKind.Mobility -> palette.mobilityMark
        WorkoutKind.Sport -> palette.sportMark
    }
}

/**
 * This week against the goal: the days trained out of it, what is left, and the streak at the end, or the way to a
 * goal. With [split] it says the week by kind in a line, where nothing under it shows them.
 */
@Composable
internal fun GoalRow(week: WeekGoal, onSetGoal: () -> Unit, split: Boolean = true) {
    val palette = BellcrushTheme.palette
    val goal = week.goal
    val said = if (goal == null) {
        pluralStringResource(Res.plurals.history_week_days_cd, week.count, week.count)
    } else {
        stringResource(Res.string.history_week_of_cd, week.count, goal)
    }
    val days = if (goal == null) {
        pluralStringResource(Res.plurals.history_week_days, week.count)
    } else {
        stringResource(Res.string.history_week_of, goal)
    }
    BesideOrUnder(
        modifier = Modifier.fillMaxWidth(),
        gap = Spacing.space12,
        under = isLargeText(),
        main = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.space4)) {
                Text(
                    "${week.count} $days",
                    style = BellcrushTheme.type.poster,
                    color = palette.text,
                    modifier = Modifier.semantics {
                        heading()
                        contentDescription = said
                    },
                )
                if (goal != null) {
                    val left = goal - week.count
                    Text(
                        if (left <= 0) {
                            stringResource(Res.string.history_goal_met)
                        } else {
                            pluralStringResource(Res.plurals.history_goal_to_go, left, left)
                        },
                        style = BellcrushTheme.type.meta,
                        color = palette.textDim,
                    )
                }
                if (split) WeekSplit(week)
            }
        },
        trailing = {
            if (goal == null) {
                ChipButton(stringResource(Res.string.history_goal_set), onSetGoal)
            } else {
                week.streak?.current?.takeIf { it > 0 }?.let { StreakText(it) }
            }
        },
    )
}

/** The streak in words, "3-week streak". */
@Composable
fun StreakText(weeks: Int, modifier: Modifier = Modifier) = Text(
    pluralStringResource(Res.plurals.history_streak, weeks, weeks),
    modifier,
    style = BellcrushTheme.type.label,
    color = BellcrushTheme.palette.textDim,
)

/**
 * This week's workouts by kind, "1 strength · 2 conditioning · 1 mobility · 1 sport day", once a session on Lift, a
 * sport day or mobility is among them; a week of intervals alone says nothing more than its count.
 */
@Composable
private fun WeekSplit(week: WeekGoal) {
    // Each kind counts its workouts; the week's count is of days, so nothing here is worked out from it.
    if (week.lifts == 0 && week.sports == 0 && week.mobility == 0) return
    val intervals = week.intervals
    val parts = listOfNotNull(
        week.lifts.takeIf { it > 0 }?.let { stringResource(Res.string.history_week_strength, it) },
        intervals.takeIf { it > 0 }?.let { stringResource(Res.string.history_week_conditioning, it) },
        week.mobility.takeIf { it > 0 }?.let { stringResource(Res.string.history_week_mobility, it) },
        week.sports.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.history_week_sports, it, it) },
    )
    Text(
        joined(parts),
        style = BellcrushTheme.type.meta,
        color = BellcrushTheme.palette.textDim,
    )
}

/**
 * A row of [Stat]s sharing the width, or with large text one a line, so a figure such as "16 min" stays whole
 * rather than breaking over two lines in half the card.
 */
@Composable
internal fun StatRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
        maxItemsInEachRow = if (isLargeText()) 1 else Int.MAX_VALUE,
        content = content,
    )
}

/**
 * A small figure under its caption, rolling to its new value as [rank] (the number behind it) rises or
 * falls; a figure that never changes on its page passes none. Always in the text's ink: the accent is kept for
 * what can be tapped and for strength's mark, so a number in it would read as a link.
 */
@Composable
internal fun RowScope.Stat(caption: String, value: String, rank: Int = 0) {
    val palette = BellcrushTheme.palette
    Column(Modifier.weight(1f)) {
        Text(caption, style = BellcrushTheme.type.caption, color = palette.textDim)
        RollingText(
            value,
            rising = rememberRising(rank),
            style = BellcrushTheme.type.stat,
            color = palette.text,
        )
    }
}

/**
 * A month on cast iron, as the week is: its title between the ways to the months either side, a shelf of bells for each
 * of its weeks, and its figures under it.
 */
@Composable
internal fun MonthSummary(
    month: MonthView,
    summary: RangeSummary,
    onShiftMonth: (Int) -> Unit,
    onDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
) = InkedFor(Fields.iron) {
    val palette = BellcrushTheme.palette
    Column(modifier.fillMaxWidth().field(Fields.iron).padding(top = Spacing.space8)) {
        Row(Modifier.padding(horizontal = Spacing.space4), verticalAlignment = Alignment.CenterVertically) {
            IconAction(BellcrushIcons.ChevronBack, stringResource(Res.string.history_month_previous_cd), {
                onShiftMonth(-1)
            })
            Text(
                month.title,
                style = BellcrushTheme.type.headline,
                color = palette.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconAction(BellcrushIcons.Chevron, stringResource(Res.string.history_month_next_cd), { onShiftMonth(1) })
        }
        MonthCalendar(month.cells, onDay, Modifier.padding(horizontal = Spacing.space8).padding(top = Spacing.space8))
        StatRow(
            Modifier.padding(horizontal = Spacing.space16).padding(top = Spacing.space12, bottom = Spacing.space16),
        ) {
            Stat(stringResource(Res.string.history_days_trained), summary.days.toString(), summary.days)
            Stat(stringResource(Res.string.history_time), timeSpent(summary.totalSeconds), summary.totalSeconds)
            if (summary.plannedDue > 0) {
                Stat(
                    stringResource(Res.string.history_planned_done),
                    stringResource(
                        Res.string.history_planned_done_value,
                        summary.plannedDone,
                        summary.plannedDue,
                    ),
                    summary.plannedDone,
                )
            }
        }
    }
}

private const val SECONDS_PER_MINUTE = 60

/** A quiet action as wide as its words, such as "Set a weekly goal". */
@Composable
fun ChipButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .heightIn(min = Sizes.segment)
            .surfaceButton(interaction, Corners.control, palette.surfaceVariant, onClick)
            .padding(horizontal = Spacing.space16),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = BellcrushTheme.type.label, color = palette.text)
    }
}
