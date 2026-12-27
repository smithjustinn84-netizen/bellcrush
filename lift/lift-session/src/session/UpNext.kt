package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.LocalNotices
import dev.justinsmith.bellcrush.ui.NoticeAction
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Slab
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.bell.BellBody
import dev.justinsmith.bellcrush.ui.bell.StagePile
import dev.justinsmith.bellcrush.ui.isLargeText
import dev.justinsmith.bellcrush.ui.seam
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.DEFAULT_BAR_KG
import dev.justinsmith.lift.domain.LiftSession
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.openingBellKg
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.density_cap
import dev.justinsmith.lift.session.resources.next_change
import dev.justinsmith.lift.session.resources.next_day_done
import dev.justinsmith.lift.session.resources.next_emom_log
import dev.justinsmith.lift.session.resources.next_progress
import dev.justinsmith.lift.session.resources.next_sets_done
import dev.justinsmith.lift.session.resources.next_skip
import dev.justinsmith.lift.session.resources.next_title
import dev.justinsmith.lift.session.resources.notice_block_skipped
import dev.justinsmith.lift.session.resources.session_log
import dev.justinsmith.lift.session.resources.session_undo
import dev.justinsmith.lift.ui.BarbellDiagram
import dev.justinsmith.lift.ui.liftName
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * In a program day: the next planned set, its load a step lighter or heavier for the rest of its block and its reps for
 * this set alone; the session's foot logs the set or starts its EMOM. Once the day's sets are done the board says so,
 * the bell on how many there were.
 */
@Composable
internal fun upNextBoard(state: SessionUiState, actions: SessionActions): SetBoard? {
    val next = state.upNext ?: return if (state.dayDone) dayDoneBoard(state) else null
    val set = next.set
    return SetBoard(
        number = next.number,
        eyebrow = stringResource(
            Res.string.common_joined,
            stringResource(Res.string.next_title),
            // A density block's one planned set is its whole cap: its minutes, not "1 of 1 sets".
            next.densityMinutes?.let { stringResource(Res.string.density_cap, it) }
                ?: stringResource(Res.string.next_progress, next.number, next.total),
        ),
        name = liftName(set.exercise, set.double),
        load = next.load,
        // An EMOM's or a density block's reps are every round's, so they don't step.
        count = boardCount(set.reps, set.held, set.side, actions.onStepCount.takeIf { next.countSteps }),
        loadStep = loadStep(next.load, state, actions.onStepLoad),
        bell = state.coach(next.load),
        pile = state.session.pile(state.coach(Load.Mat), of = next.total),
        detail = next.superset?.let { supersetLine(it, next.toPartner, next.switchRest, next.round, next.rounds) },
        note = boardNote(next.load, state.bar, next.lastTime),
    )
}

/** Every set of the day done: how many there were, under the bell the last of them was done with. */
@Composable
private fun dayDoneBoard(state: SessionUiState): SetBoard {
    val sets = state.session?.sets.orEmpty()
    val last = sets.lastOrNull()?.load ?: Load.Mat
    return SetBoard(
        number = sets.size + 1,
        eyebrow = pluralStringResource(Res.plurals.next_sets_done, sets.size, sets.size),
        name = stringResource(Res.string.next_day_done),
        load = last,
        count = null,
        loadStep = null,
        bell = state.coach(last),
        pile = state.session.pile(state.coach(Load.Mat)),
    )
}

/**
 * The sets of [this] session as its stage has them on the floor, each a bar in the colour of the bell it was done with,
 * [coach]'s for any that weren't; with room for all [of] its day.
 */
internal fun LiftSession?.pile(coach: BellBody, of: Int = 0): StagePile {
    val sets = this?.sets.orEmpty()
    return StagePile(
        sets.size,
        maxOf(of, PILE_ROOM),
        bells = sets.map { set -> (set.load as? Load.Bell)?.let { BellBody(it.kg) } ?: coach },
    )
}

/** The sets a session's pile has room for before it packs down. */
private const val PILE_ROOM = 12

/** Who stands on a set: the bell it is done with, or for any other [load] the one the user would pick up first. */
internal fun SessionUiState.coach(load: Load): BellBody =
    BellBody((load as? Load.Bell)?.kg ?: openingBellKg(bells))

/**
 * What goes with the next planned set, under its board: the figure doing it with How to (the exercise's page), a hold
 * or an EMOM to log as done without its clock, then Change, to open its block to change for today, and Skip
 * lift, to skip the rest of it.
 */
@Composable
internal fun ColumnScope.UpNextTiles(
    state: SessionUiState,
    actions: SessionActions,
    onChange: (Int) -> Unit,
    celebrating: Long? = null,
) {
    val next = state.upNext ?: return
    val set = next.set
    FigureTile(
        set.exercise,
        set.double,
        actions.onOpenExercise,
        celebrating = celebrating,
    )
    (next.load as? Load.Bar)?.let { bar ->
        BarbellDiagram(
            bar.kg,
            state.bar ?: DEFAULT_BAR_KG,
            Modifier.fillMaxWidth().tile().padding(Spacing.space16),
        )
    }
    if (set.held) ActionTile(stringResource(Res.string.session_log), actions.onLogNext)
    // The EMOM done with its clock off, or run on it without Set done: its sets, logged in one go.
    next.emomMinutes?.let {
        ActionTile(pluralStringResource(Res.plurals.next_emom_log, it, it), actions.onLogPlannedEmom)
    }
    PlanActions(next, actions, onChange)
}

/** One more thing to do with the set up next: a slab across its own tile. */
@Composable
internal fun ActionTile(text: String, onClick: () -> Unit) {
    val palette = BellcrushTheme.palette
    Slab(text, onClick, palette.surface, palette.text, Modifier.fillMaxWidth())
}

/** Change and Skip lift, a tile each in a row; one over the other with large text. */
@Composable
private fun PlanActions(next: UpNext, actions: SessionActions, onChange: (Int) -> Unit) {
    val palette = BellcrushTheme.palette
    val notices = LocalNotices.current
    val undo = stringResource(Res.string.session_undo)
    val skipped = stringResource(Res.string.notice_block_skipped, liftName(next.set.exercise, next.set.double))
    val block = next.block
    val each = listOf(
        stringResource(Res.string.next_change) to { onChange(block) },
        stringResource(Res.string.next_skip) to {
            actions.onSkipBlock(block)
            notices.show(skipped, NoticeAction(undo) { actions.onUnskipBlock(block) })
        },
    )
    if (isLargeText()) {
        Column(verticalArrangement = Arrangement.spacedBy(Sizes.seam)) {
            each.forEach { (text, onClick) -> ActionTile(text, onClick) }
        }
        return
    }
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Sizes.seam)) {
        each.forEach { (text, onClick) ->
            Slab(
                text,
                onClick,
                palette.surface,
                palette.text,
                Modifier.weight(1f).fillMaxHeight(),
                padding = Spacing.space8,
            )
        }
    }
}
