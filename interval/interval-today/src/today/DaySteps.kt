package dev.justinsmith.interval.today

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.interval.history.UpNextItem
import dev.justinsmith.interval.model.Sport
import dev.justinsmith.interval.plan.sportTitle
import dev.justinsmith.interval.timer.Activity
import dev.justinsmith.interval.timer.IntervalConfig
import dev.justinsmith.interval.today.resources.Res
import dev.justinsmith.interval.today.resources.home_resume_session
import dev.justinsmith.interval.today.resources.home_start_day
import dev.justinsmith.interval.today.resources.home_start_day_easier
import dev.justinsmith.interval.today.resources.home_start_session
import dev.justinsmith.interval.today.resources.notice_sport_logged
import dev.justinsmith.interval.ui.IntervalSizes
import dev.justinsmith.interval.ui.IntervalTheme
import dev.justinsmith.interval.ui.Slab
import dev.justinsmith.lift.domain.ProgramDay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A tile's own button: quiet, and one width down the page, so "Log it" and "Do it now" start and end level. */
@Composable
internal fun QuietSlab(label: StringResource, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = IntervalTheme.palette
    Slab(
        stringResource(label),
        onClick,
        palette.surfaceVariant,
        palette.text,
        modifier.widthIn(min = IntervalSizes.stepButton),
    )
}

/** Logging [sport] today, with the words the notice says it in: "BJJ class logged". */
@Composable
internal fun logSport(sport: Sport, actions: HomeActions): () -> Unit {
    val logged = stringResource(Res.string.notice_sport_logged, sportTitle(sport))
    return { actions.onLogSport(sport, logged) }
}

/**
 * What a session's Start says: Resume, or the program's day by its number ([eased]: "Start day 3, easier"), or a
 * session of one's own.
 */
@Composable
internal fun liftStartLabel(item: UpNextItem.Lift, day: ProgramDay?, eased: Boolean): String = when {
    item.resume -> stringResource(Res.string.home_resume_session)
    day != null && eased -> stringResource(Res.string.home_start_day_easier, day.number)
    day != null -> stringResource(Res.string.home_start_day, day.number)
    else -> stringResource(Res.string.home_start_session)
}

/**
 * The followed program's day with no plan of a session on Lift behind it, and none under way: "Not today" puts it
 * off.
 */
internal val UpNextItem.isProgramUnplanned: Boolean
    get() = this is UpNextItem.Lift && planId == null && !resume && programDay != null

/**
 * The plan behind a step that "Not today" can move to a day after: an interval workout planned or a session on
 * Lift planned, not one under way. A sport keeps its day, and the program's day unplanned and a flow have no plan.
 */
internal val UpNextItem.movablePlan: Long?
    get() = when (this) {
        is UpNextItem.Planned -> planId
        is UpNextItem.Lift -> planId.takeUnless { resume }
        is UpNextItem.SportDay, is UpNextItem.Flow -> null
    }

/** Whether a workout is one to move through rather than work: a flow, by its activity. */
internal val IntervalConfig.isMobility: Boolean get() = activity == Activity.Mobility
