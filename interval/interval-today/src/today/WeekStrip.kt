package dev.justinsmith.bellcrush.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.history.ChipButton
import dev.justinsmith.bellcrush.history.DayCell
import dev.justinsmith.bellcrush.history.StreakText
import dev.justinsmith.bellcrush.history.WeekGoal
import dev.justinsmith.bellcrush.history.WeekOfBells
import dev.justinsmith.bellcrush.today.resources.Res
import dev.justinsmith.bellcrush.today.resources.history_goal_set
import dev.justinsmith.bellcrush.today.resources.history_this_week
import dev.justinsmith.bellcrush.today.resources.history_week_count
import dev.justinsmith.bellcrush.today.resources.home_week_done
import dev.justinsmith.bellcrush.today.resources.home_week_goal_met
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.BesideOrUnder
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.tile
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** This week: how it stands against the goal, over its seven days as the bells they were done with. */
@Composable
internal fun WeekTile(
    goal: WeekGoal,
    week: List<DayCell>,
    onSetGoal: () -> Unit,
    onDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().tile().padding(vertical = Spacing.space16),
        verticalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        WeekHeader(goal, onSetGoal, Modifier.padding(horizontal = Spacing.space16))
        WeekOfBells(
            week,
            onDay,
            Modifier.padding(horizontal = Spacing.space8),
            height = IntervalSizes.weekOfBellsSmall,
            ink = BellcrushTheme.palette.text,
        )
    }
}

/**
 * This week in a line: "This week" over how it stands against the goal ("2 of 4 done", "Goal met"), with the streak at
 * its end; with no goal yet, the count ("3 workouts") and the way to set one.
 */
@Composable
internal fun WeekHeader(week: WeekGoal, onSetGoal: () -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val goal = week.goal
    // The chip drops under the count when beside it a word would break ("work / outs").
    BesideOrUnder(
        modifier = modifier.fillMaxWidth(),
        gap = Spacing.space12,
        under = isLargeText(),
        main = {
            Column {
                Text(
                    stringResource(Res.string.history_this_week),
                    style = BellcrushTheme.type.section,
                    color = palette.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    when {
                        goal == null -> pluralStringResource(Res.plurals.history_week_count, week.count, week.count)
                        week.count >= goal -> stringResource(Res.string.home_week_goal_met)
                        else -> stringResource(Res.string.home_week_done, week.count, goal)
                    },
                    style = BellcrushTheme.type.meta,
                    color = palette.textDim,
                )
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
