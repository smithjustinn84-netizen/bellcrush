package dev.justinsmith.bellcrush.history

import androidx.compose.runtime.Composable
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.history_today
import dev.justinsmith.bellcrush.history.resources.history_tomorrow
import dev.justinsmith.bellcrush.history.resources.history_yesterday
import dev.justinsmith.bellcrush.platform.TimestampFormatter
import org.jetbrains.compose.resources.stringResource

/** The heading over one day: "Today", "Yesterday", "Tomorrow", or its date. */
sealed interface HistoryDay {
    data object Today : HistoryDay

    data object Yesterday : HistoryDay

    data object Tomorrow : HistoryDay

    /** Any other day, as the platform formats its date: "Sunday, Oct 11". */
    data class On(val date: String) : HistoryDay
}

/** A day's heading: Today, Yesterday or Tomorrow beside [today], else its date. */
fun TimestampFormatter.heading(day: Long, today: Long): HistoryDay = when (day) {
    today -> HistoryDay.Today
    today - 1 -> HistoryDay.Yesterday
    today + 1 -> HistoryDay.Tomorrow
    else -> HistoryDay.On(dateOfDay(day))
}

/** A day's heading: "Today", "Yesterday", "Tomorrow", or the date. */
@Composable
fun dayHeading(day: HistoryDay): String = when (day) {
    HistoryDay.Today -> stringResource(Res.string.history_today)
    HistoryDay.Yesterday -> stringResource(Res.string.history_yesterday)
    HistoryDay.Tomorrow -> stringResource(Res.string.history_tomorrow)
    is HistoryDay.On -> day.date
}
