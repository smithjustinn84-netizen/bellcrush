package dev.justinsmith.bellcrush.history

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
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.history_coming_up
import dev.justinsmith.bellcrush.history.resources.history_edit_plan
import dev.justinsmith.bellcrush.history.resources.history_most_done
import dev.justinsmith.bellcrush.history.resources.history_resume
import dev.justinsmith.bellcrush.history.resources.history_start
import dev.justinsmith.bellcrush.history.resources.history_then
import dev.justinsmith.bellcrush.history.resources.history_times
import dev.justinsmith.bellcrush.history.resources.history_up_next
import dev.justinsmith.bellcrush.history.resources.notice_sport_logged
import dev.justinsmith.bellcrush.history.resources.preview_open_cd
import dev.justinsmith.bellcrush.history.resources.sport_log_it
import dev.justinsmith.bellcrush.plan.sportTitle
import dev.justinsmith.bellcrush.timer.weekdayOf
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.Corners
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.ListCard
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.StripeMark
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.bell.CoachLight
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.joined
import dev.justinsmith.bellcrush.ui.longestWordWidth
import dev.justinsmith.bellcrush.ui.surfaceButton
import dev.justinsmith.bellcrush.ui.weekdayText
import dev.justinsmith.bellcrush.ui.workoutDescription
import dev.justinsmith.lift.domain.program
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import org.jetbrains.compose.resources.stringResource

/** The next plan with a way to start it, the two after it in a line, and the way to the plan. */
@Composable
internal fun UpNextCard(upNext: List<UpNextItem>, actions: HistoryActions, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val next = upNext.first()
    ListCard(modifier) {
        Column(
            Modifier.padding(
                start = Spacing.space20,
                end = Spacing.space16,
                top = Spacing.space12,
                bottom = Spacing.space12,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.space8),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupLabelText(stringResource(Res.string.history_up_next, dayHeading(next.day)), Modifier.weight(1f))
                ChipButton(stringResource(Res.string.history_edit_plan), actions.onPlan)
            }
            UpNextLead(next, actions)
            UpNextLater(upNext.drop(1))
        }
    }
}

/**
 * Every plan of the next seven days in a card, a schedule: a row each, keyed by its day in a column. At its title's
 * end, the way to the plan. A row opens a look at it ([onLook], by its place).
 */
@Composable
internal fun ComingUp(
    upNext: List<UpNextItem>,
    actions: HistoryActions,
    onLook: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    TitledTile(
        stringResource(Res.string.history_coming_up),
        modifier,
        trailing = { ChipButton(stringResource(Res.string.history_edit_plan), actions.onPlan) },
    ) {
        // One raised Start a card, as Today has one: the first of today's that starts; the rest are quiet.
        val lead = upNext.indexOfFirst { it.day == HistoryDay.Today && it !is UpNextItem.SportDay }
        upNext.forEachIndexed { index, item ->
            if (index > 0) RowDivider()
            ComingUpRow(item, actions, onLook = { onLook(index) }, raised = index == lead)
        }
    }
}

/**
 * One plan coming up: its day in the column ("Today", "Sat"), its kind's mark, its name over one line of what it
 * is, and on today's rows the way to do it (Start, Resume, Log it), in the accent only when [raised]. A later row
 * shows its length instead and
 * opens a look at it before Start, where Start is; a sport, which nothing starts, has no look to open.
 */
@Composable
private fun ComingUpRow(
    item: UpNextItem,
    actions: HistoryActions,
    onLook: () -> Unit,
    modifier: Modifier = Modifier,
    raised: Boolean = true,
) {
    val palette = BellcrushTheme.palette
    val today = item.day == HistoryDay.Today
    val figure = upNextFigure(item)
    val looks = item.preview() != null
    val name = upNextName(item)
    val described = stringResource(Res.string.preview_open_cd, name)
    // With large text the way to do it, or the length, goes under the name rather than squeeze it to a word a line,
    // as it would beside a pill as wide as the larger words make it.
    val lead = IntervalSizes.dayColumn + IntervalSizes.stripe + Spacing.space12 * 2
    BesideOrUnder(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (looks) {
                    Modifier.clickable(onClickLabel = described, onClick = onLook)
                } else {
                    // Read as one row all the same.
                    Modifier.semantics(mergeDescendants = true) {}
                },
            )
            .heightIn(min = Sizes.listRow)
            .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
        gap = Spacing.space12,
        mainMinWidth = with(LocalDensity.current) { lead.roundToPx() } +
            longestWordWidth(name, BellcrushTheme.type.label),
        underStart = lead,
        under = isLargeText(),
        main = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                DayLabel(dayColumn(item.day, item.epochDay), today)
                StripeMark(kindColor(upNextKind(item)), height = IntervalSizes.historyMarkHeight)
                // Today's row has the pill where the figure would stand; its look says how long it is.
                UpNextText(name, upNextMeta(item), Modifier.weight(1f))
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                if (today) {
                    UpNextAction(item, actions, raised)
                } else {
                    figure?.let { Text(it, style = BellcrushTheme.type.value, color = palette.text) }
                    if (looks) {
                        Icon(
                            BellcrushIcons.Chevron,
                            null,
                            tint = palette.textDim,
                            modifier = Modifier.size(Sizes.chipIcon),
                        )
                    }
                }
            }
        },
    )
}

/**
 * The first [count] of [later], what comes after the lead, in a line: "Then tomorrow · Tabata · Sat · Lift
 * session".
 */
@Composable
fun UpNextLater(later: List<UpNextItem>, modifier: Modifier = Modifier, count: Int = 2) {
    if (later.isEmpty()) return
    val parts = later.take(count).map {
        stringResource(Res.string.common_joined, shortDay(it.day, it.epochDay, midSentence = true), upNextName(it))
    }
    Text(
        stringResource(Res.string.history_then, joined(parts)),
        style = BellcrushTheme.type.meta,
        color = BellcrushTheme.palette.textDim,
        modifier = modifier,
    )
}

/** Up next's lead: its kind's mark, its name over what it is and its length, and the way to do it. */
@Composable
private fun UpNextLead(next: UpNextItem, actions: HistoryActions, modifier: Modifier = Modifier) {
    val name = upNextName(next)
    val lead = IntervalSizes.stripe + Spacing.space12
    // As Coming up's rows: with large text the way to do it goes under the name.
    BesideOrUnder(
        modifier = modifier,
        gap = Spacing.space12,
        mainMinWidth = with(LocalDensity.current) { lead.roundToPx() } +
            longestWordWidth(name, BellcrushTheme.type.label),
        underStart = lead,
        under = isLargeText(),
        main = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
            ) {
                StripeMark(kindColor(upNextKind(next)), height = IntervalSizes.historyMarkHeight)
                UpNextText(name, joined(listOfNotNull(upNextMeta(next), upNextFigure(next))), Modifier.weight(1f))
            }
        },
        trailing = { UpNextAction(next, actions) },
    )
}

/**
 * The way to do what is up next: Start on a plan or a flow, Start or Resume on a session on Lift, Log it on a
 * sport's own day. Nothing starts a sport: before its day it is only named. The pill is the accent's unless
 * [raised] is off, as it is on a row after the card's first.
 */
@Composable
private fun UpNextAction(item: UpNextItem, actions: HistoryActions, raised: Boolean = true) {
    when (item) {
        is UpNextItem.Planned -> StartPill(primary = raised, onClick = { actions.onStart(item.name, item.config) })

        is UpNextItem.Lift -> StartPill(
            primary = raised,
            // Lift starts nothing while a session is in progress, so with one under way this resumes it.
            onClick = { actions.onStartLift(item.programDay?.program?.key.takeUnless { item.resume }) },
            label = stringResource(if (item.resume) Res.string.history_resume else Res.string.history_start),
        )

        // Left out of History's list (HistoryViewModel), which is of what is planned: drawn all the same.
        is UpNextItem.Flow -> StartPill(primary = raised, onClick = {
            actions.onStart(item.flow.name, item.flow.config)
        })

        is UpNextItem.SportDay -> if (item.day == HistoryDay.Today) {
            val logged = stringResource(Res.string.notice_sport_logged, sportTitle(item.sport))
            StartPill(
                primary = false,
                onClick = { actions.onLogSport(item.sport, item.epochDay, logged) },
                label = stringResource(Res.string.sport_log_it),
            )
        }
    }
}

/** Up next's headline: its name over a line of what it is, which wraps after a dot, never before one. */
@Composable
private fun UpNextText(name: String, detail: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(name, style = BellcrushTheme.type.label, color = BellcrushTheme.palette.text)
        JoinedText(
            detail,
            style = BellcrushTheme.type.meta,
            color = BellcrushTheme.palette.textDim,
        )
    }
}

/** A group heading's look, inside a card. */
@Composable
private fun GroupLabelText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = BellcrushTheme.type.caption, color = BellcrushTheme.palette.textDim, modifier = modifier)
}

/** Start, or another [label], as a small pill: accent when [primary], on a quiet fill otherwise. */
@Composable
fun StartPill(
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(Res.string.history_start),
) {
    val palette = BellcrushTheme.palette
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = Sizes.segment)
            .surfaceButton(
                interaction,
                Corners.control,
                if (primary) palette.accent else palette.surfaceVariant,
                onClick,
            )
            .padding(horizontal = Spacing.space16),
        verticalAlignment = Alignment.CenterVertically,
        // Centred, for a pill held wider than its words.
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8, Alignment.CenterHorizontally),
    ) {
        val ink = if (primary) palette.onAccent else palette.text
        if (primary) Icon(BellcrushIcons.Play, null, tint = ink, modifier = Modifier.size(Sizes.chipIcon))
        Text(label, style = BellcrushTheme.type.label, color = ink)
    }
}

/** All time's most done shapes, by preset name where one matches, with how often. */
@Composable
internal fun MostDone(rows: List<ShapeRow>, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    TitledTile(stringResource(Res.string.history_most_done), modifier) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) RowDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.listRow)
                        .padding(horizontal = Spacing.space16, vertical = Spacing.space12),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
                ) {
                    StripeMark(CoachLight.paint, height = IntervalSizes.historyMarkHeight)
                    Column(Modifier.weight(1f)) {
                        val shape = workoutDescription(row.config)
                        Text(row.name ?: shape, style = BellcrushTheme.type.label, color = palette.text)
                        val total = longTotal(row.totalSeconds)
                        Text(
                            if (row.name != null) stringResource(Res.string.common_joined, shape, total) else total,
                            style = BellcrushTheme.type.meta,
                            color = palette.textDim,
                        )
                    }
                    Text(
                        stringResource(Res.string.history_times, row.count),
                        style = BellcrushTheme.type.value,
                        color = palette.text,
                    )
                }
            }
        }
    }
}

/**
 * A day of the week to come: "Today", "Tomorrow", else its weekday, "Fri" in a line of them or in full by [form];
 * [midSentence], after "Then", "tomorrow".
 */
@Composable
fun shortDay(
    day: HistoryDay,
    epochDay: Long,
    midSentence: Boolean = false,
    form: WeekdayForm = WeekdayForm.Short,
): String = when (day) {
    HistoryDay.Today, HistoryDay.Tomorrow, HistoryDay.Yesterday ->
        dayHeading(day).let { if (midSentence) it.replaceFirstChar { first -> first.lowercase() } else it }

    is HistoryDay.On -> weekdayText(weekdayOf(epochDay), form)
}
