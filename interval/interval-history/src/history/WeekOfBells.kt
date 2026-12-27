package dev.justinsmith.bellcrush.history

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_today
import dev.justinsmith.bellcrush.plan.sportShort
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.IntervalSizes
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.WeekdayForm
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.BellDay
import dev.justinsmith.bellcrush.ui.bell.BellDays
import dev.justinsmith.bellcrush.ui.bell.DayStands
import dev.justinsmith.bellcrush.ui.bell.LocalCoach
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.weekdayText
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/**
 * Monday to Sunday as the bells they were done with ([BellDays]): each on a bar of the day's time, the coach on a
 * day of the clock, the heaviest bell lifted on one of strength, or the one it is still to be done with. A day's
 * name under it is underlined today and struck through where it was missed, and a day of a sport has that named too
 * ("BJJ", "Climb") where the week has any. Each day is a button that opens it, read as "Today, done, BJJ logged". A day
 * done since the page last drew the week comes down into its place.
 *
 * The bars are [ink], or with none in their bells' own paint, for a wall that is dark.
 */
@Composable
fun WeekOfBells(
    week: List<DayCell>,
    onDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = IntervalSizes.weekOfBells,
    ink: Color? = null,
) {
    val coach = LocalCoach.current
    val days = remember(week, coach) { week.asBellDays(coach) }
    val doneNow = week.filter { it.state == DayState.Done }.map { it.epochDay }
    var drawn by rememberSaveable(stateSaver = doneDaysSaver) { mutableStateOf(doneNow.toSet()) }
    val lands = remember(doneNow) { week.indexOfFirst { it.epochDay in doneNow && it.epochDay !in drawn } }
    LaunchedEffect(doneNow) { drawn = doneNow.toSet() }
    val sports = week.any { it.sport != null } && !isLargeText()
    // With no bell in it the week is a line of names, and a day still a finger's width to touch.
    Box(modifier.fillMaxWidth().heightIn(min = Sizes.pillHeight), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.space8)) {
            BellDays(days, Modifier.fillMaxWidth().height(height), ink, landing = lands.takeIf { it >= 0 })
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                week.forEach { DayLabel(it, sports, Modifier.weight(1f)) }
            }
        }
        Row(Modifier.matchParentSize()) {
            week.forEach { day ->
                key(day.epochDay) { DayButton(day, { onDay(day.epochDay) }, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

/** The week's days as they stand: the most time any took is the tallest bar. */
internal fun List<DayCell>.asBellDays(coach: BellBody): List<BellDay> {
    val most = maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    return map { day ->
        when (day.state) {
            DayState.Done -> BellDay(
                when (day.workoutKind) {
                    WorkoutKind.Strength -> day.bellKg?.let(::BellBody) ?: coach
                    WorkoutKind.Conditioning, WorkoutKind.Mobility -> coach
                    WorkoutKind.Sport -> null
                },
                DayStands.Done,
                day.seconds.toFloat() / most,
            )

            DayState.Planned -> BellDay(
                day.bellKg?.let(::BellBody) ?: coach,
                if (day.today) DayStands.Today else DayStands.Planned,
            )

            DayState.Missed -> BellDay(null, DayStands.Missed)

            DayState.Rest -> BellDay(null, DayStands.Bare)
        }
    }
}

@Composable
private fun DayButton(day: DayCell, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val name = if (day.today) stringResource(Res.string.history_today) else weekdayText(day.weekday)
    val description = dayDescription(name, day)
    Box(
        modifier
            .clickable(interaction, LocalIndication.current, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick {
                    onClick()
                    true
                }
            },
    )
}

@Composable
private fun DayLabel(day: DayCell, sports: Boolean, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    val ink = if (day.today || day.state == DayState.Done) palette.text else palette.textDim
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            weekdayText(day.weekday, if (isLargeText()) WeekdayForm.Initial else WeekdayForm.Short),
            style = BellcrushTheme.type.label,
            color = ink,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            textDecoration = TextDecoration.LineThrough.takeIf { day.state == DayState.Missed },
        )
        Box(
            Modifier
                .size(IntervalSizes.todayMarkWidth, IntervalSizes.todayMarkHeight)
                .background(if (day.today) ink else Color.Transparent),
        )
        if (sports) {
            Text(
                day.sport?.let { sportShort(it) }.orEmpty(),
                style = BellcrushTheme.type.caption,
                color = if (day.sportLogged) palette.text else palette.textDim,
                maxLines = 1,
                softWrap = false,
                // A name wider than its day runs into the room beside it, not off its end.
                overflow = TextOverflow.Visible,
            )
        }
    }
}

/** The days drawn done, kept across the entry's recreation: a `Set<Long>` saved as a list. */
private val doneDaysSaver = listSaver<Set<Long>, Long>(save = { it.toList() }, restore = { it.toSet() })
