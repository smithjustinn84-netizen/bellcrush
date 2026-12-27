package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_best_streak
import dev.justinsmith.bellcrush.history.resources.history_calories
import dev.justinsmith.bellcrush.history.resources.history_days_trained
import dev.justinsmith.bellcrush.history.resources.history_goal_line
import dev.justinsmith.bellcrush.history.resources.history_last_12_weeks
import dev.justinsmith.bellcrush.history.resources.history_pile
import dev.justinsmith.bellcrush.history.resources.history_pile_cd
import dev.justinsmith.bellcrush.history.resources.history_since
import dev.justinsmith.bellcrush.history.resources.history_this_week
import dev.justinsmith.bellcrush.history.resources.history_time
import dev.justinsmith.bellcrush.history.resources.history_weeks
import dev.justinsmith.bellcrush.history.resources.history_weeks_cd
import dev.justinsmith.bellcrush.history.resources.trends_open
import dev.justinsmith.bellcrush.platform.days
import dev.justinsmith.bellcrush.timer.DAYS_PER_WEEK
import dev.justinsmith.bellcrush.timer.SECONDS_PER_MINUTE
import dev.justinsmith.bellcrush.timer.formatCount
import dev.justinsmith.bellcrush.ui.Bar
import dev.justinsmith.bellcrush.ui.Bars
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.Fields
import dev.justinsmith.bellcrush.ui.InkedFor
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.bell.Pile
import dev.justinsmith.bellcrush.ui.bell.PileLayer
import dev.justinsmith.bellcrush.ui.field
import dev.justinsmith.bellcrush.ui.seam
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Everything so far: the last twelve weeks pressed into a pile ([WeeksPile]), then the totals, the best streak and the
 * heatmap, and the way to Trends, which draws how the training has gone.
 */
@Composable
internal fun AllTimeSummary(
    summary: RangeSummary,
    streak: Streak?,
    goal: Int?,
    weeks: List<WeekCount>,
    modifier: Modifier = Modifier,
    heatmap: List<HeatmapDay> = emptyList(),
    onDay: (Long) -> Unit = {},
    onTrends: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        WeeksPile(heatmap, summary.since)
        AllTimeFigures(summary, streak, goal, weeks, heatmap, onDay, onTrends)
    }
}

@Composable
private fun AllTimeFigures(
    summary: RangeSummary,
    streak: Streak?,
    goal: Int?,
    weeks: List<WeekCount>,
    heatmap: List<HeatmapDay>,
    onDay: (Long) -> Unit,
    onTrends: () -> Unit,
) {
    SummaryCard {
        StatRow {
            Stat(stringResource(Res.string.history_days_trained), summary.days.toString(), summary.days)
            Stat(
                stringResource(Res.string.history_time),
                timeSpent(summary.totalSeconds),
                summary.totalSeconds,
            )
        }
        val calories = summary.calories
        // A best streak once there is one: "0 weeks" says nothing.
        val best = streak?.best?.takeIf { it > 0 }
        if (calories != null || best != null) {
            StatRow {
                calories?.let { Stat(stringResource(Res.string.history_calories), formatCount(it), it) }
                best?.let {
                    Stat(
                        stringResource(Res.string.history_best_streak),
                        pluralStringResource(Res.plurals.history_weeks, it, it),
                        it,
                    )
                }
            }
        }
        // The days themselves say how many there were a week; the bars stand in only where there are none to draw.
        if (heatmap.isNotEmpty()) TrainingHeatmap(heatmap, onDay) else WeekBars(goal, weeks)
        ChipButton(stringResource(Res.string.trends_open), onTrends)
    }
}

/**
 * The last weeks trained in, each its minutes pressed flat in the paint of its heaviest bell, the newest on
 * the top. Nothing until there is a week to press.
 */
@Composable
private fun WeeksPile(heatmap: List<HeatmapDay>, since: String?, modifier: Modifier = Modifier) {
    val coach = LocalCoach.current
    val minutes = remember(heatmap) {
        heatmap.chunked(DAYS_PER_WEEK).map { week -> week.sumOf { it.totalSeconds } / SECONDS_PER_MINUTE }
            .dropWhile { it == 0 }
    }
    if (minutes.isEmpty()) return
    val layers = remember(heatmap, coach) {
        val most = minutes.max().toFloat()
        val weeks = heatmap.chunked(DAYS_PER_WEEK).takeLast(minutes.size)
        minutes.zip(weeks) { spent, week ->
            val kg = week.mapNotNull { it.bellKg }.maxOrNull()
            PileLayer(
                if (spent == 0) "" else spent.toString(),
                spent / most,
                kg?.let(::BellBody) ?: coach,
                since = week.first().date,
            )
        }
    }
    val description = stringResource(Res.string.history_pile_cd, minutes.asReversed().joinToString())
    InkedFor(Fields.iron) {
        Column(
            modifier.fillMaxWidth().field(Fields.iron).padding(Spacing.space16),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.space16),
        ) {
            Pile(layers, Modifier.widthIn(max = IntervalSizes.pile))
            Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
                Text(
                    stringResource(Res.string.history_pile),
                    style = BellcrushTheme.type.section,
                    color = BellcrushTheme.palette.text,
                )
                since?.let {
                    Text(
                        stringResource(Res.string.history_since, it),
                        style = BellcrushTheme.type.meta,
                        color = BellcrushTheme.palette.textDim,
                    )
                }
            }
        }
    }
}

/** A bar a week, this week outlined as it is still going; a dashed line marks the goal when there is one. */
@Composable
private fun WeekBars(goal: Int?, weeks: List<WeekCount>, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val description = stringResource(Res.string.history_weeks_cd, weeks.joinToString { it.count.toString() })
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                stringResource(Res.string.history_last_12_weeks),
                style = BellcrushTheme.type.caption,
                color = palette.textDim,
                modifier = Modifier.weight(1f),
            )
            goal?.let {
                Text(
                    pluralStringResource(Res.plurals.history_goal_line, it, it),
                    style = BellcrushTheme.type.caption,
                    color = palette.textDim,
                )
            }
        }
        Bars(
            bars = weeks.map { week ->
                Bar(week.count.toFloat(), filled = goal == null || week.count >= goal, outlined = week.current)
            },
            // The most days trained in a week, at least the goal so its line fits.
            max = maxOf(weeks.maxOfOrNull { it.count } ?: 0, goal ?: 0, 1).toFloat(),
            description = description,
            line = goal?.toFloat(),
        )
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(Res.string.history_this_week),
                style = BellcrushTheme.type.caption,
                color = palette.accent,
            )
        }
    }
}
