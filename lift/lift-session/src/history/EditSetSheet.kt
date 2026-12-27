package dev.justinsmith.lift.history

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.justinsmith.bellcrush.ui.AccentButton
import dev.justinsmith.bellcrush.ui.BellcrushSheet
import dev.justinsmith.bellcrush.ui.GroupLabel
import dev.justinsmith.bellcrush.ui.QuietTextButton
import dev.justinsmith.bellcrush.ui.SheetColumns
import dev.justinsmith.bellcrush.ui.Spacing
import dev.justinsmith.bellcrush.ui.sheetIsSideways
import dev.justinsmith.lift.domain.SetLog
import dev.justinsmith.lift.domain.Side
import dev.justinsmith.lift.domain.band
import dev.justinsmith.lift.domain.bands
import dev.justinsmith.lift.domain.weighedKg
import dev.justinsmith.lift.session.DraftStage
import dev.justinsmith.lift.session.ExerciseCard
import dev.justinsmith.lift.session.SetDraft
import dev.justinsmith.lift.session.WarmUpSwitch
import dev.justinsmith.lift.session.appliedTo
import dev.justinsmith.lift.session.changing
import dev.justinsmith.lift.session.clamped
import dev.justinsmith.lift.session.resources.Res
import dev.justinsmith.lift.session.resources.log_edit_remove
import dev.justinsmith.lift.session.resources.log_edit_save
import dev.justinsmith.lift.session.resources.log_edit_title
import dev.justinsmith.lift.session.resources.log_side
import dev.justinsmith.lift.ui.ChoiceRow
import dev.justinsmith.lift.ui.LoadPicker
import dev.justinsmith.lift.ui.sideName
import org.jetbrains.compose.resources.stringResource

/**
 * Sheet for correcting a logged [set] on a finished session's detail page: its load, reps (or seconds held),
 * and side. When [canRemove] is true (the session has more than one set), offers removing the set.
 */
@Composable
internal fun EditSetSheet(
    set: SetLog,
    state: LiftDetailUiState,
    canRemove: Boolean,
    onSave: (SetLog) -> Unit,
    onRemove: (SetLog) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(set.id) { mutableStateOf(SetDraft().changing(set).clamped(state.bar)) }
    val sideways = sheetIsSideways()
    val save = @Composable { hide: () -> Unit ->
        AccentButton(
            stringResource(Res.string.log_edit_save),
            onClick = {
                onSave(draft.appliedTo(set))
                hide()
            },
            modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.space8),
        )
    }
    BellcrushSheet(
        title = stringResource(Res.string.log_edit_title),
        onDismiss = onDismiss,
        foot = if (sideways) null else save,
    ) { hide ->
        val what: @Composable ColumnScope.() -> Unit = {
            DraftStage(draft, { change -> draft = change(draft).clamped(state.bar) })
            ExerciseCard(draft.exercise, onChange = null)
            LoadPicker(
                exercise = draft.exercise,
                double = draft.double,
                kg = draft.load.weighedKg,
                band = draft.band,
                bells = state.bells,
                bands = state.bands,
                onKg = { kg -> kg?.let { picked -> draft = draft.withKg(picked).clamped(state.bar) } },
                onBand = { band -> band?.let { draft = draft.copy(band = it) } },
                onDouble = { draft = draft.copy(double = !draft.double) },
                ownsBells = state.ownsBells,
                bar = state.bar,
                dumbbells = state.dumbbells,
            )
        }
        val howMuch: @Composable ColumnScope.() -> Unit = {
            if (draft.exercise.sided(draft.doubled)) {
                GroupLabel(stringResource(Res.string.log_side))
                ChoiceRow(Side.entries, draft.side, { sideName(it) }, { draft = draft.copy(side = it) })
            }
            WarmUpSwitch(draft.warmUp) { draft = draft.copy(warmUp = !draft.warmUp) }
            if (canRemove) {
                QuietTextButton(
                    stringResource(Res.string.log_edit_remove),
                    onClick = {
                        onRemove(set)
                        hide()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (sideways) save(hide)
        }
        SheetColumns(
            sideways,
            first = what,
            second = howMuch,
            modifier = Modifier.padding(vertical = Spacing.space8),
        )
    }
}
