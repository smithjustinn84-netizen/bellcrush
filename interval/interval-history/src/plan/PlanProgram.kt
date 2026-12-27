package dev.justinsmith.bellcrush.plan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.history.resources.Res
import dev.justinsmith.bellcrush.history.resources.common_joined
import dev.justinsmith.bellcrush.history.resources.plan_program_cover
import dev.justinsmith.bellcrush.history.resources.plan_program_cover_none
import dev.justinsmith.bellcrush.history.resources.plan_program_pace
import dev.justinsmith.bellcrush.history.resources.plan_program_place
import dev.justinsmith.bellcrush.history.resources.plan_program_unplaced
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.SwatchTile
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.ProgramDay
import dev.justinsmith.lift.ui.LoadArt
import dev.justinsmith.lift.ui.field
import dev.justinsmith.lift.ui.programDayLine
import dev.justinsmith.lift.ui.programName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Whether the program followed asks for more days a week than the routine holds of it. */
internal val PlanUiState.unplaced: Boolean
    get() = programDay?.let { it.program.daysPerWeek > programWeekdays } == true

/** The program followed and the days it has in the week, while one is. */
internal fun LazyStaggeredGridScope.programItem(state: PlanUiState, onPlace: () -> Unit) {
    val day = state.programDay ?: return
    item(key = "program") { ProgramCard(day, state.programLoad, state.programWeekdays, onPlace, Modifier.seam()) }
}

/**
 * The program followed on Lift, by what its next day is done with: its name, where it stands and how many days a week
 * it asks for, and how many of those the routine holds a day of it on. Short of them all, it says how many have no day
 * yet, over the way to give them one ([onPlace]).
 */
@Composable
private fun ProgramCard(
    programDay: ProgramDay,
    load: Load?,
    weekdays: Int,
    onPlace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pace = programDay.program.daysPerWeek
    val left = pace - weekdays
    Column(modifier) {
        SwatchTile(
            load.field,
            programName(programDay.program),
            caption = stringResource(
                Res.string.common_joined,
                programDayLine(programDay),
                pluralStringResource(Res.plurals.plan_program_pace, pace, pace),
            ),
            detail = when {
                weekdays == 0 -> stringResource(Res.string.plan_program_cover_none)
                left > 0 -> pluralStringResource(Res.plurals.plan_program_unplaced, left, left, pace)
                else -> stringResource(Res.string.plan_program_cover, weekdays, pace)
            },
            art = { LoadArt(load, Modifier.fillMaxSize()) },
        )
        if (left > 0) {
            Column(Modifier.fillMaxWidth().tile().padding(Spacing.space16)) {
                AccentButton(
                    pluralStringResource(Res.plurals.plan_program_place, left, left),
                    onPlace,
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
