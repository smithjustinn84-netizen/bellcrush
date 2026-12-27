package dev.justinsmith.lift.session

import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushIcons
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.BellcrushTheme
import dev.justinsmith.bellcrush.ui.JoinedText
import dev.justinsmith.bellcrush.ui.RowDivider
import dev.justinsmith.bellcrush.ui.SecondaryButton
import dev.justinsmith.bellcrush.ui.SheetColumns
import dev.justinsmith.bellcrush.ui.Sizes
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.TitledTile
import dev.justinsmith.bellcrush.ui.sheetIsSideways
import dev.justinsmith.lift.domain.Band
import dev.justinsmith.lift.domain.Block
import dev.justinsmith.lift.domain.BlockKind
import dev.justinsmith.lift.domain.Exercise
import dev.justinsmith.lift.domain.ExerciseFilters
import dev.justinsmith.lift.domain.PlanRow
import dev.justinsmith.lift.domain.SessionPlan
import dev.justinsmith.lift.domain.SupersetOffer
import dev.justinsmith.lift.domain.SupersetRest
import dev.justinsmith.lift.domain.bands
import dev.justinsmith.lift.domain.otherAbcProtocol
import dev.justinsmith.lift.domain.supersetOffer
import dev.justinsmith.lift.library.rememberPickerList
import dev.justinsmith.lift.programs.BlockChoices
import dev.justinsmith.lift.programs.BlockCounts
import dev.justinsmith.lift.programs.BlockLoad
import dev.justinsmith.lift.programs.SupersetPicker
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.block_done
import dev.justinsmith.lift.session.resources.density_rounds
import dev.justinsmith.lift.session.resources.plan_abc_as_many
import dev.justinsmith.lift.session.resources.plan_abc_on_the_minute
import dev.justinsmith.lift.session.resources.plan_block_title
import dev.justinsmith.lift.session.resources.plan_changed
import dev.justinsmith.lift.session.resources.plan_done_of
import dev.justinsmith.lift.session.resources.plan_hint
import dev.justinsmith.lift.session.resources.plan_skip_block
import dev.justinsmith.lift.session.resources.plan_skip_rest
import dev.justinsmith.lift.session.resources.plan_skipped
import dev.justinsmith.lift.session.resources.plan_unskip
import dev.justinsmith.lift.session.resources.session_plan_title
import dev.justinsmith.lift.ui.blockLine
import dev.justinsmith.lift.ui.demo.ExerciseThumb
import dev.justinsmith.lift.ui.demo.rep
import dev.justinsmith.lift.ui.liftName
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Block [changing] of today's plan (-1 for none) open to change. */
@Composable
internal fun PlanChanges(state: SessionUiState, actions: SessionActions, changing: Int, onChanging: (Int) -> Unit) {
    val row = state.plan.getOrNull(changing) ?: return
    PlanBlockSheet(
        row,
        canSwap = SessionPlan(state.plan.map { it.entry }).canSwap(changing, row.done),
        state,
        actions.onFilters,
        PlanBlockActions(
            onChange = { actions.onChangeBlock(changing, it) },
            onSwap = { actions.onSwapBlock(changing, it) },
            onSkip = { actions.onSkipBlock(changing) },
            onUnskip = { actions.onUnskipBlock(changing) },
            onPair = actions.onPairBlock,
            onJoin = actions.onJoinBlock,
            onSwitch = actions.onSwitchRest,
        ),
        superset = SessionPlan(state.plan.map { it.entry }).supersetOffer(changing),
        onDismiss = { onChanging(-1) },
    )
}

/** The choices a block of today's plan can be made of: the sheet's bells, bands and library. */
internal val SessionUiState.blockChoices: BlockChoices
    get() = BlockChoices(bells, bands, library, bar, dumbbells)

/**
 * Today's plan, under the set to do: each of the day's blocks with how many of its sets are done, those over quiet,
 * changed or skipped ones marked. A block with sets still to do, or skipped, opens on a tap to change for today.
 */
@Composable
internal fun TodaysPlan(state: SessionUiState, onOpen: (Int) -> Unit, modifier: Modifier = Modifier) {
    val palette = BellcrushTheme.palette
    TitledTile(stringResource(Res.string.session_plan_title), modifier) {
        state.plan.forEachIndexed { i, row ->
            if (i > 0) RowDivider()
            PlanBlockRow(row, state.bands, onOpen = if (row.open) ({ onOpen(i) }) else null)
        }
        if (state.plan.any { it.changed || it.entry.skipped }) {
            Text(
                stringResource(Res.string.plan_hint),
                style = BellcrushTheme.type.meta,
                color = palette.textDim,
                modifier = Modifier.padding(horizontal = Spacing.space16, vertical = Spacing.space12),
            )
        }
    }
}

/** A block of today's plan: its lift, what it asks for and how much of it is done. */
@Composable
private fun PlanBlockRow(row: PlanRow, bands: List<Band>, onOpen: (() -> Unit)?) {
    val palette = BellcrushTheme.palette
    val over = row.entry.skipped || row.done >= row.total
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.listRow)
            .then(if (onOpen == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onOpen))
            .padding(start = Spacing.space16, end = Spacing.space12)
            .padding(vertical = Spacing.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.space12),
    ) {
        row.block.exercise.rep?.let { ExerciseThumb(it) }
        Column(Modifier.weight(1f)) {
            Text(
                liftName(row.block.exercise, row.block.double),
                style = BellcrushTheme.type.label,
                color = if (over) palette.textDim else palette.text,
            )
            row.superset?.let { place ->
                JoinedText(
                    supersetLine(place, toNext = false),
                    style = BellcrushTheme.type.meta,
                    color = palette.accent,
                )
            }
            Text(blockLine(row.block, bands), style = BellcrushTheme.type.meta, color = palette.textDim)
            // None of a skipped one is planned any more: its tag says what became of it.
            if (!row.entry.skipped) {
                Text(row.doneText(), style = BellcrushTheme.type.meta, color = palette.textDim)
            }
        }
        PlanTag(row)
        if (onOpen != null) {
            Icon(BellcrushIcons.Chevron, null, tint = palette.textDim, modifier = Modifier.size(Sizes.icon))
        }
    }
}

/** Skipped or Changed, beside a block of today's plan that is. */
@Composable
private fun PlanTag(row: PlanRow) {
    val palette = BellcrushTheme.palette
    when {
        row.entry.skipped -> Text(
            stringResource(Res.string.plan_skipped),
            style = BellcrushTheme.type.caption,
            color = palette.textDim,
        )

        row.changed -> Text(
            stringResource(Res.string.plan_changed),
            style = BellcrushTheme.type.caption,
            color = palette.accent,
        )
    }
}

/** What a block of today's plan can do: change, take another exercise, skip its rest, or come back. */
internal data class PlanBlockActions(
    val onChange: ((Block) -> Block) -> Unit,
    val onSwap: (Exercise) -> Unit,
    val onSkip: () -> Unit,
    val onUnskip: () -> Unit,
    /** Block [Int] in a superset resting by [SupersetRest], with the one after it when in none; null undoes it. */
    val onPair: (Int, SupersetRest?) -> Unit = { _, _ -> },
    /** Joins the block after block [Int]'s superset to it. */
    val onJoin: (Int) -> Unit = {},
    /** Block [Int]'s superset taking [Int] seconds between its blocks; null for none. */
    val onSwitch: (Int, Int?) -> Unit = { _, _ -> },
)

/**
 * Block [row] of today's plan, to change for today: its load, rounds (no fewer than are done) and reps; Change
 * swaps another exercise in for the sets still to do; Skip drops them. A skipped block can be brought back.
 */
@Composable
internal fun PlanBlockSheet(
    row: PlanRow,
    canSwap: Boolean,
    state: SessionUiState,
    onFilters: ((ExerciseFilters) -> ExerciseFilters) -> Unit,
    actions: PlanBlockActions,
    onDismiss: () -> Unit,
    superset: SupersetOffer? = null,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val sideways = sheetIsSideways()
    // The library is the sheet's whole list while it picks.
    val list = if (picking) {
        rememberPickerList(state.library, onFilters, selected = row.block.exercise, onPick = { e ->
            actions.onSwap(e)
            picking = false
        })
    } else {
        null
    }
    BellcrushSheet(stringResource(Res.string.plan_block_title), onDismiss = onDismiss, list = list) { hide ->
        if (row.entry.skipped) {
            Column(
                Modifier.padding(vertical = Spacing.space8),
                verticalArrangement = Arrangement.spacedBy(Spacing.space8),
            ) {
                Text(
                    liftName(row.block.exercise, row.block.double),
                    style = BellcrushTheme.type.section,
                    color = BellcrushTheme.palette.text,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    row.doneText(of = row.entry.copy(kept = null).plannedSets().size),
                    style = BellcrushTheme.type.meta,
                    color = BellcrushTheme.palette.textDim,
                )
                AccentButton(
                    stringResource(Res.string.plan_unskip),
                    {
                        actions.onUnskip()
                        hide()
                    },
                    Modifier.fillMaxWidth().padding(top = Spacing.space16),
                )
            }
            return@BellcrushSheet
        }
        // What the block is, then how much of it and the way out, side by side on a phone on its side.
        SheetColumns(
            sideways,
            first = {
                BlockLoad(row.block, state.blockChoices, actions.onChange, if (canSwap) ({ picking = true }) else null)
            },
            second = {
                BlockCounts(
                    row.block,
                    actions.onChange,
                    row.entry.roundsDone(row.done),
                    lockKind = row.done > 0,
                    rangeEditable = false,
                )
                OtherAbcProtocol(row, actions.onChange)
                superset?.let { offer ->
                    SupersetPicker(
                        offer,
                        { actions.onPair(offer.first, it) },
                        { actions.onJoin(offer.first) },
                        { actions.onSwitch(offer.first, it) },
                    )
                }
                AccentButton(
                    stringResource(Res.string.block_done),
                    onClick = hide,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.space16),
                )
                SecondaryButton(
                    stringResource(if (row.done > 0) Res.string.plan_skip_rest else Res.string.plan_skip_block),
                    {
                        actions.onSkip()
                        hide()
                    },
                    Modifier.fillMaxWidth(),
                )
            },
            modifier = Modifier.padding(vertical = Spacing.space8),
        )
    }
}

/**
 * The ABC either way: before its first round, the other protocol for the same minutes ("As many as you can", or
 * "On the minute" back), for today only. Nothing for any other block.
 */
@Composable
private fun OtherAbcProtocol(row: PlanRow, onChange: ((Block) -> Block) -> Unit) {
    val other = row.block.otherAbcProtocol()?.takeIf { row.done == 0 } ?: return
    SecondaryButton(
        stringResource(
            if (other.kind == BlockKind.Density) Res.string.plan_abc_as_many else Res.string.plan_abc_on_the_minute,
        ),
        { onChange { it.otherAbcProtocol() ?: it } },
        Modifier.fillMaxWidth().padding(top = Spacing.space8),
    )
}

/**
 * How much of [PlanRow]'s block is done: "2 of 3" ([of] its sets, by default those planned now), or a density
 * block's rounds, "12 rounds".
 */
@Composable
private fun PlanRow.doneText(of: Int = total): String =
    rounds?.let { pluralStringResource(Res.plurals.density_rounds, it, it) }
        ?: stringResource(Res.string.plan_done_of, done, of)
