package dev.justinsmith.bellcrush.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.class_recorded
import dev.justinsmith.bellcrush.history.resources.class_rounds
import dev.justinsmith.bellcrush.history.resources.class_rounds_went_even
import dev.justinsmith.bellcrush.history.resources.class_rounds_went_rough
import dev.justinsmith.bellcrush.history.resources.class_rounds_went_well
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.history_calories_value
import dev.justinsmith.bellcrush.history.resources.history_cap_rounds
import dev.justinsmith.bellcrush.history.resources.history_done_week
import dev.justinsmith.bellcrush.history.resources.history_ended_early
import dev.justinsmith.bellcrush.history.resources.history_kind_conditioning
import dev.justinsmith.bellcrush.history.resources.history_kind_mobility
import dev.justinsmith.bellcrush.history.resources.history_kind_sparring
import dev.justinsmith.bellcrush.history.resources.history_kind_strength
import dev.justinsmith.bellcrush.history.resources.history_pr
import dev.justinsmith.bellcrush.history.resources.history_remove_cd
import dev.justinsmith.bellcrush.history.resources.history_sport_logged
import dev.justinsmith.bellcrush.history.resources.notice_plan_removed
import dev.justinsmith.bellcrush.model.Sport
import dev.justinsmith.bellcrush.plan.sportTitle
import dev.justinsmith.bellcrush.timer.Activity
import dev.justinsmith.bellcrush.timer.isFlowShaped
import dev.justinsmith.bellcrush.timer.isSparring
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.IconAction
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.Motion
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StandardEasing
import dev.justinsmith.bellcrush.ui.StripeMark
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.effortWord
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.longestWordWidth
import dev.justinsmith.bellcrush.ui.pressScale
import dev.justinsmith.bellcrush.ui.workoutDescription
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A day's heading over its card of workouts, each opening its page; the one open beside the log shows it. The
 * sports logged that day follow them, each with the way to take it off.
 */
@Composable
internal fun DaySection(
    section: HistorySection,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
    modifier: Modifier = Modifier,
) {
    TitledTile(dayHeading(section.day), modifier, style = BellcrushTheme.type.section) {
        Column {
            section.items.forEachIndexed { index, item ->
                if (index > 0) RowDivider()
                HistoryRow(item, actions.onOpenWorkout, onOpenLift = actions.onOpenLift, selected = selected(item))
            }
            sportLines(section.sports, section.classes).forEachIndexed { index, line ->
                if (index > 0 || section.items.isNotEmpty()) RowDivider()
                SportRow(line.sport, section.dayNumber, actions, recorded = line.recorded, logged = line.logged)
            }
        }
    }
}

/**
 * This week's finished workouts in one card, read like the schedule over it: each row keyed by its day in the
 * column, the first row of a day carrying it and the rest of that day blank under it; the sports logged on a day
 * follow its workouts, each with the way to take it off.
 */
@Composable
internal fun WeekDoneCard(
    sections: List<HistorySection>,
    actions: HistoryActions,
    selected: (HistoryItem) -> Boolean,
    modifier: Modifier = Modifier,
) {
    TitledTile(stringResource(Res.string.history_done_week), modifier) {
        var rows = 0
        sections.forEach { section ->
            val label = dayColumn(section.day, section.dayNumber)
            val today = section.day == HistoryDay.Today
            var shown = 0

            // The day on its first row alone.
            fun day() = DayMark(if (shown++ == 0) label else "", today)
            section.items.forEach { item ->
                if (rows++ > 0) RowDivider()
                HistoryRow(
                    item,
                    actions.onOpenWorkout,
                    onOpenLift = actions.onOpenLift,
                    selected = selected(item),
                    day = day(),
                )
            }
            sportLines(section.sports, section.classes).forEach { line ->
                if (rows++ > 0) RowDivider()
                SportRow(
                    line.sport,
                    section.dayNumber,
                    actions,
                    day = day(),
                    recorded = line.recorded,
                    logged = line.logged,
                )
            }
        }
    }
}

/** A row's day for its column: its words ("Today", "Wed"; none under the same day's row above) and whether today. */
internal class DayMark(val text: String, val today: Boolean)

/** A sport's row on a day: the class [recorded] of it, if one was, and whether the day was [logged]. */
internal class SportLine(val sport: Sport, val recorded: ClassRow?, val logged: Boolean)

/**
 * A day's sport rows: each sport logged, with the class recorded of it that day, then every other class, which
 * keeps a row so its recording can still be reached: a second class of a sport that day, and any whose day was
 * never logged or was taken off again. Only a sport's first row is [SportLine.logged], so a day is taken off once.
 */
internal fun sportLines(sports: List<Sport>, classes: List<ClassRow>): List<SportLine> {
    val logged = sports.map { sport -> SportLine(sport, classes.firstOrNull { it.sport == sport }, logged = true) }
    val shown = logged.mapNotNull { it.recorded }.toSet()
    return logged + classes.filter { it !in shown }.map { SportLine(it.sport, it, logged = false) }
}

/**
 * A day of a sport logged: its name, that it was logged, and the × that takes it off again. One with a class
 * [recorded] on a sensor says its rounds and length instead and opens the class's page; the rest have no page:
 * there is nothing more to them than the day. A class whose day isn't [logged] has no ×: its page deletes it.
 * With [day], its day stands in the column before it.
 */
@Composable
internal fun SportRow(
    sport: Sport,
    epochDay: Long,
    actions: HistoryActions,
    modifier: Modifier = Modifier,
    day: DayMark? = null,
    recorded: ClassRow? = null,
    logged: Boolean = true,
) {
    val palette = BellcrushTheme.palette
    val name = sportTitle(sport)
    val removed = stringResource(Res.string.notice_plan_removed, name)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (recorded == null) {
                    // Read as one row, its remove a button of its own.
                    Modifier.semantics(mergeDescendants = true) {}
                } else {
                    Modifier
                        .clickable(interaction, LocalIndication.current, role = Role.Button) {
                            actions.onOpenClass(recorded.startedAtEpochMillis)
                        }
                        .pressScale(interaction)
                },
            )
            .heightIn(min = Sizes.listRow)
            .padding(start = Spacing.space16, end = Spacing.space4, top = Spacing.space8, bottom = Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        day?.let { DayLabel(it.text, it.today) }
        StripeMark(palette.sportMark, height = IntervalSizes.historyMarkHeight)
        Column(Modifier.weight(1f)) {
            Text(name, style = BellcrushTheme.type.label, color = palette.text)
            JoinedText(
                recorded?.let { classLine(it) } ?: stringResource(Res.string.history_sport_logged),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
            )
        }
        if (logged) {
            IconAction(
                BellcrushIcons.Close,
                stringResource(Res.string.history_remove_cd, name),
                { actions.onUnlogSport(sport, epochDay, removed) },
                haptic = HapticFeedbackType.SegmentTick,
            )
        }
    }
}

/**
 * What a row's line leads with: its kind, and its shape where its name doesn't say it. A session on Lift is
 * "Strength"; a named workout "Conditioning · 20s on · 10s off · ×8" or "Mobility · 6 moves"; one named by its
 * shape its kind alone, or nothing when the shape says it (a flow's, "Mobility · 6 moves").
 */
@Composable
private fun kindLead(item: HistoryItem): String? = when {
    item.liftUid != null -> stringResource(Res.string.history_kind_strength)
    item.presetName != null -> kindDescription(item.config)
    item.config.isFlowShaped -> null
    item.config.activity == Activity.Mobility -> stringResource(Res.string.history_kind_mobility)
    item.config.isSparring -> stringResource(Res.string.history_kind_sparring)
    else -> stringResource(Res.string.history_kind_conditioning)
}

/**
 * A row's stripe: kettlebell sessions take the accent, as Lift draws them; mobility its green, as its rows on
 * Train do; interval workouts, the coach's paint.
 */
@Composable
private fun markOf(item: HistoryItem): Color = when {
    item.liftUid != null -> BellcrushTheme.palette.accent
    item.config.activity == Activity.Mobility -> BellcrushTheme.palette.mobilityMark
    else -> CoachLight.paint
}

/**
 * One finished workout, opening its page with a chevron saying so: an interval workout once stored, a
 * kettlebell session by [onOpenLift]. [selected] while its page is open beside the log, in the accent's tint.
 * With [day], its day stands in the column before it. Its line leads with its kind ("Strength · 7:42 AM",
 * "Conditioning · 20s on · 10s off · ×8 · ended early · 7:42 PM"), then how it went, its calories and its time.
 */
@Composable
internal fun HistoryRow(
    item: HistoryItem,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenLift: (String) -> Unit = {},
    selected: Boolean = false,
    day: DayMark? = null,
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val fill by animateColorAsState(
        if (selected) palette.accentTint else Color.Transparent,
        tween(Motion.STATE_MILLIS, easing = StandardEasing),
        label = "selected",
    )
    val id = item.id
    val lift = item.liftUid
    val click: (() -> Unit)? = when {
        id != null -> ({ onOpen(id) })
        lift != null -> ({ onOpenLift(lift) })
        else -> null
    }
    val name = item.presetName ?: workoutDescription(item.config)
    // With large text the length and chevron go under the name rather than squeeze its line to a word or two.
    val lead =
        (if (day != null) IntervalSizes.dayColumn + Spacing.space12 else 0.dp) + IntervalSizes.stripe + Spacing.space12
    BesideOrUnder(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .drawBehind { drawRect(fill) }
            // Only the open row says so: a phone's log has no selection to read out.
            .then(if (selected) Modifier.semantics { this.selected = true } else Modifier)
            .then(
                if (click == null) {
                    // Read as one row all the same.
                    Modifier.semantics(mergeDescendants = true) {}
                } else {
                    Modifier
                        .clickable(
                            interaction,
                            LocalIndication.current,
                            role = Role.Button,
                            onClick = click,
                        )
                        .pressScale(interaction)
                },
            )
            .padding(start = Spacing.space16, end = Spacing.space12, top = Spacing.space12, bottom = Spacing.space12),
        gap = Spacing.space12,
        mainMinWidth = with(LocalDensity.current) { lead.roundToPx() } +
            longestWordWidth(name, BellcrushTheme.type.label),
        underStart = lead,
        under = isLargeText(),
        main = { HistoryRowText(item, name, day) },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                Text(item.total, style = BellcrushTheme.type.value, color = palette.text)
                if (click != null) {
                    Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.icon))
                }
            }
        },
    )
}

/** A finished workout's row without its length: its day in the column, its kind's stripe, its name over its line. */
@Composable
private fun HistoryRowText(item: HistoryItem, name: String, day: DayMark?) {
    val palette = BellcrushTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.space12)) {
        day?.let { DayLabel(it.text, it.today) }
        StripeMark(markOf(item), height = IntervalSizes.historyMarkHeight)
        Column(Modifier.weight(1f)) {
            val detail = listOfNotNull(
                kindLead(item),
                stringResource(Res.string.history_pr).takeIf { item.hasPr },
                item.capRounds?.let { pluralStringResource(Res.plurals.history_cap_rounds, it, it) },
                stringResource(Res.string.history_ended_early).takeIf { item.endedEarly },
                item.effort?.let { effortWord(it.level) },
                item.calories?.let { stringResource(Res.string.history_calories_value, it) },
                item.time,
            )
            // The shape is put into words only for a row with no name to show.
            Text(name, style = BellcrushTheme.type.label, color = palette.text)
            // Wraps after a dot, never before one.
            JoinedText(joined(detail), style = BellcrushTheme.type.meta, color = palette.textDim)
            item.note?.let { note ->
                Text(
                    note,
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * What a recorded class's row says of it: "5 rounds · 2 went well · 1:02:10", how the rounds went only where one is
 * tagged so, or its length alone with no round found.
 */
@Composable
internal fun classLine(recorded: ClassRow): String =
    if (recorded.rounds == 0) {
        stringResource(Res.string.class_recorded, recorded.length)
    } else {
        stringResource(Res.string.common_joined, roundsWent(recorded.rounds, recorded.went), recorded.length)
    }

/** "5 rounds", then how many went well, even and rough, each where any did: "5 rounds · 2 went well · 1 went rough". */
@Composable
fun roundsWent(rounds: Int, went: WentCounts): String {
    val parts = listOfNotNull(
        pluralStringResource(Res.plurals.class_rounds, rounds, rounds),
        went.well.takeIf { it > 0 }?.let { stringResource(Res.string.class_rounds_went_well, it) },
        went.even.takeIf { it > 0 }?.let { stringResource(Res.string.class_rounds_went_even, it) },
        went.rough.takeIf { it > 0 }?.let { stringResource(Res.string.class_rounds_went_rough, it) },
    )
    return parts.reduce { joined, part -> stringResource(Res.string.common_joined, joined, part) }
}
