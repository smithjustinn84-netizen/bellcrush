package dev.justinsmith.lift.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.tile
import dev.justinsmith.lift.domain.Doubles
import dev.justinsmith.lift.domain.Load
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.domain.sets
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.common_joined
import dev.justinsmith.lift.session.resources.exercise_editor_new
import dev.justinsmith.lift.session.resources.library_title
import dev.justinsmith.lift.session.resources.log_warm_up
import dev.justinsmith.lift.session.resources.next_free_title
import dev.justinsmith.lift.session.resources.session_log
import dev.justinsmith.lift.ui.Choice
import dev.justinsmith.lift.ui.doubleLabel
import dev.justinsmith.lift.ui.liftName
import dev.justinsmith.lift.ui.sideName
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/**
 * In a free session: the set to log next, composed on the spot from the sheet's draft and logged from the session's
 * foot, on the same stage as a planned one. Once logged it stays, the side flipped, for the next set.
 */
@Composable
internal fun draftBoard(state: SessionUiState, actions: SessionActions): SetBoard {
    val draft = state.draft
    // A warm-up switched on in the sheet is what Log set here logs too: said over the lift.
    val title = stringResource(Res.string.next_free_title)
    val side = draft.side.takeIf { draft.exercise.sided(draft.doubled) }
    return SetBoard(
        number = state.session?.sets.orEmpty().size + 1,
        eyebrow = if (draft.warmUp) {
            stringResource(Res.string.common_joined, title, stringResource(Res.string.log_warm_up))
        } else {
            title
        },
        name = liftName(draft.exercise, draft.doubled),
        load = draft.load,
        count = boardCount(if (draft.held) draft.seconds else draft.reps, draft.held, side) { step ->
            actions.onDraft {
                if (it.held) {
                    it.copy(seconds = it.seconds + step * SetDraft.SECONDS_STEP)
                } else {
                    it.copy(reps = it.reps + step)
                }
            }
        },
        loadStep = loadStep(draft.load, state, actions.onStepDraftLoad),
        bell = state.coach(draft.load),
        pile = state.session.pile(state.coach(Load.Mat)),
        note = boardNote(draft.load, state.bar, state.draftLastTime),
    )
}

/**
 * What goes with the set composed, under its board: the figure doing it with How to and Change (the library, as a
 * sheet), a hold to log as done without its clock, and the side of a one-sided lift with Two bells when the lift can be
 * doubled.
 */
@Composable
internal fun ColumnScope.DraftTiles(
    draft: SetDraft,
    actions: SessionActions,
    onChange: () -> Unit,
    celebrating: Long? = null,
) {
    FigureTile(
        draft.exercise,
        draft.doubled,
        actions.onOpenExercise,
        onChange = onChange,
        celebrating = celebrating,
    )
    if (draft.held) ActionTile(stringResource(Res.string.session_log), actions.onLog)
    DraftOptions(draft, actions)
}

/** The side of a one-sided lift, and Two bells when the lift can be doubled, on one wrapping row. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftOptions(draft: SetDraft, actions: SessionActions) {
    val sided = draft.exercise.sided(draft.doubled)
    val canDouble = draft.exercise.doubles == Doubles.Optional
    if (!sided && !canDouble) return
    FlowRow(
        Modifier.fillMaxWidth().tile().padding(Spacing.space16),
        horizontalArrangement = Arrangement.spacedBy(Spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Spacing.space8),
    ) {
        if (sided) {
            Side.entries.forEach { side ->
                Choice(
                    sideName(side),
                    selected = side == draft.side,
                    onClick = { actions.onDraft { it.copy(side = side) } },
                )
            }
        }
        if (canDouble) {
            Choice(
                doubleLabel(draft.exercise.equipment),
                selected = draft.double,
                onClick = { actions.onDraft { it.copy(double = !it.double) } },
                role = Role.Checkbox,
            )
        }
    }
}

/**
 * The library over the session, to pick the next set's lift; Add starts an exercise of the user's by the name
 * searched, and the card comes back with it picked.
 */
@Composable
internal fun ExercisePickerSheet(state: SessionUiState, actions: SessionActions, onDismiss: () -> Unit) {
    var adding by rememberSaveable { mutableStateOf<String?>(null) }
    BellcrushSheet(
        stringResource(if (adding == null) Res.string.library_title else Res.string.exercise_editor_new),
        onDismiss,
        list = if (adding == null) {
            exerciseChoiceList(state, actions, onPick = {}, onAdd = { adding = it }, closeOnPick = true)
        } else {
            null
        },
    ) { hide ->
        adding?.let { NewExercise(it, onSave = hide) }
    }
}
